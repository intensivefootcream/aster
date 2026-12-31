package io.github.intensivefootcream.aster;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.*;
import android.os.storage.*;
import android.provider.DocumentsContract;
import static android.provider.DocumentsContract.Document.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** The index lives in memory. Scans are shared across palette sessions and invalidated on scope changes. */
final class Files {
    static boolean allowed(){
        try{return Build.VERSION.SDK_INT>=30 && Environment.isExternalStorageManager();}
        catch(RuntimeException noVolume){return false;}
    }
    static Map<File,String> volumes(Context c){
        Map<File,String> roots=new LinkedHashMap<>();
        if(Build.VERSION.SDK_INT>=30){
            for(StorageVolume v:c.getSystemService(StorageManager.class).getStorageVolumes()){
                File root=v.getDirectory();
                if(root!=null && (Environment.MEDIA_MOUNTED.equals(v.getState())||Environment.MEDIA_MOUNTED_READ_ONLY.equals(v.getState())))
                    roots.put(root,v.isPrimary()?"Internal storage":v.getDescription(c));
            }
        }
        return roots;
    }
    static final class Doc {
        final String name,path,type;
        final Uri uri; final long bytes;
        Doc(String name,String path,String type,Uri uri,long bytes){this.bytes=bytes;this.name=name;this.path=path;this.type=type;this.uri=uri;}
    }
    static final class Folder {
        final String id,path;
        final Uri tree;
        Folder(Uri tree,String id,String path){this.tree=tree;this.id=id;this.path=path;}
    }
    static final class Entry {
        final String name,folded,path;
        final Uri uri;
        final String type;
        final long size;
        Entry(String n,String p,Uri u,String m,long size){this.size=size;name=n;folded=n.toLowerCase(Locale.ROOT);path=p;uri=u;type=m;}
        Doc doc(){
            if(uri!=null)return new Doc(name,path,type,uri,size);
            String filename=path+"/"+name;
            return new Doc(name,path,OpenFile.mime(filename),OpenFile.uri(filename),new File(filename).length());
        }
    }
    static final ExecutorService scanner=Executors.newSingleThreadExecutor();
    static final AtomicInteger ticket=new AtomicInteger();
    static volatile Files cache;
    static int folders(Context c){
        int n=0;
        for(UriPermission g:c.getContentResolver().getPersistedUriPermissions())
            if(g.isReadPermission()&&DocumentsContract.isTreeUri(g.getUri()))n++;
        return n;
    }
    static String scope(Context c){
        TreeSet<String> trees=new TreeSet<>();
        for(UriPermission g:c.getContentResolver().getPersistedUriPermissions())if(g.isReadPermission()&&DocumentsContract.isTreeUri(g.getUri()))trees.add(g.getUri().toString());
        return (allowed()?new TreeSet<>(volumes(c).keySet()).toString():"folders")+trees;
    }
    final ArrayList<Entry> docs=new ArrayList<>();
    final String scope;
    boolean partial;
    final int epoch;
    long finished;
    static void invalidate(){ticket.incrementAndGet();cache=null;}
    private boolean cancelled(){return epoch!=ticket.get();}
    Files(Context context,String scope,int epoch){
        this.scope=scope;this.epoch=epoch;
        if(allowed())for(File root:volumes(context).keySet())local(root);
        if(!cancelled())selected(context.getContentResolver());
        finished=SystemClock.elapsedRealtime();
    }
    boolean memoryLow(){
        if((docs.size()&1023)!=0)return false;
        Runtime rt=Runtime.getRuntime();
        return rt.totalMemory()-rt.freeMemory()>rt.maxMemory()*.72;
    }
    private void local(File root){
        ArrayDeque<File> pending=new ArrayDeque<>();pending.add(root);
        while(!pending.isEmpty()&&!cancelled()){
            File dir=pending.remove();
            String parent=dir.getPath();
            File[] files=dir.listFiles();
            if(files==null){partial=true;continue;}
            for(File f:files){
                if(cancelled())return;
                if(memoryLow()){partial=true;return;}
                if(f.isDirectory()){
                    if(dir.getName().equalsIgnoreCase("Android") && (f.getName().equalsIgnoreCase("data")||f.getName().equalsIgnoreCase("obb")))continue;
                    try{if(f.getPath().equals(f.getCanonicalPath()))pending.add(f);}catch(IOException e){partial=true;}
                }else if(f.isFile())docs.add(new Entry(f.getName(),parent,null,null,-1));
            }
        }
    }
    private void selected(ContentResolver cr){
        Queue<Folder> work=new ArrayDeque<>();
        Set<Uri> seen=new HashSet<>();
        for(UriPermission g:cr.getPersistedUriPermissions()){
            if(!g.isReadPermission()||!DocumentsContract.isTreeUri(g.getUri()))continue;
            Uri u=g.getUri();String id=DocumentsContract.getTreeDocumentId(u);
            if(allowed() && "com.android.externalstorage.documents".equals(u.getAuthority()))continue;
            work.add(new Folder(u,id,id.substring(id.lastIndexOf(':')+1)));
        }
        String[] cols={COLUMN_DOCUMENT_ID,COLUMN_DISPLAY_NAME,COLUMN_MIME_TYPE,COLUMN_SIZE};
        while(!work.isEmpty()&&!cancelled()){
            Folder f=work.remove();
            Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(f.tree,f.id);
            try(Cursor c=cr.query(children,cols,null,null,null)){
                if(c==null){partial=true;continue;}
                while(c.moveToNext()){
                    if(cancelled())return;
                    if(memoryLow()){partial=true;return;}
                    String id=c.getString(0),name=c.getString(1),mime=c.getString(2);
                    if(id==null||name==null||!seen.add(DocumentsContract.buildDocumentUri(f.tree.getAuthority(),id)))continue;
                    if(MIME_TYPE_DIR.equals(mime))work.add(new Folder(f.tree,id,f.path+"/"+name));
                    else docs.add(new Entry(name,f.path,DocumentsContract.buildDocumentUriUsingTree(f.tree,id),mime==null?"*/*":mime,c.getColumnCount()>3&&!c.isNull(3)?c.getLong(3):-1));
                }
            }catch(RuntimeException e){partial=true;}
        }
    }
    static class Matches {
        int total;
        final ArrayList<Doc> result=new ArrayList<>();
    }
    Matches search(String query,int limit){
        String ext="",q=query;
        if(q.startsWith("ext:")){
            int at=q.indexOf(' ');
            ext="."+(at<0?q.substring(4):q.substring(4,at)).replaceFirst("^\\.","");
            q=at<0?"":q.substring(at+1).trim();
        }
        ArrayList<Entry> exact=new ArrayList<>(),prefix=new ArrayList<>(),other=new ArrayList<>();
        Matches found=new Matches();
        for(Entry entry:docs){
            if(Thread.interrupted())return null;
            if(!entry.folded.endsWith(ext))continue;
            int pos=entry.folded.indexOf(q);
            if(pos<0 && !(q.indexOf('/')>=0 && (entry.path+"/"+entry.name).toLowerCase(Locale.ROOT).contains(q)))continue;
            found.total++;
            List<Entry> group=entry.folded.equals(q)?exact:pos==0?prefix:other;
            if(group.size()<limit)group.add(entry);
        }
        for(List<Entry> part:Arrays.asList(exact,prefix,other))for(Entry e:part){
            if(found.result.size()>=limit)return found;
            found.result.add(e.doc());
        }
        return found;
    }
}

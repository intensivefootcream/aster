package io.github.intensivefootcream.aster;

import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import static android.provider.DocumentsContract.Document.*;
import java.util.*;

final class Files {
    static final class Doc {
        String name,path,type;
        Uri uri;
        Doc(String name,String path,String type,Uri uri){this.name=name;this.path=path;this.type=type;this.uri=uri;}
    }
    static final class Folder {
        String id,path;
        Uri tree;
        Folder(Uri tree,String id,String path){this.tree=tree;this.id=id;this.path=path;}
    }
    final List<Doc> docs=new ArrayList<>();
    boolean partial;
    Files(ContentResolver cr,List<UriPermission> grants) {
        Queue<Folder> work=new ArrayDeque<>();
        Set<Uri> seen=new HashSet<>();
        for(UriPermission g:grants) {
            if(!g.isReadPermission() || !DocumentsContract.isTreeUri(g.getUri()))continue;
            Uri u=g.getUri();String id=DocumentsContract.getTreeDocumentId(u);
            work.add(new Folder(u,id,id.substring(id.lastIndexOf(':')+1)));
        }
        String[] cols={COLUMN_DOCUMENT_ID,COLUMN_DISPLAY_NAME,COLUMN_MIME_TYPE};
        while(!work.isEmpty() && !Thread.currentThread().isInterrupted()) {
            Folder f=work.remove();
            Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(f.tree,f.id);
            try(Cursor c=cr.query(children,cols,null,null,null)){
                if(c==null){partial=true;continue;}
                while(c.moveToNext()) {
                    if(seen.size()>=15000){partial=true;return;}
                    String id=c.getString(0),name=c.getString(1),mime=c.getString(2);
                    if(id==null||name==null||!seen.add(DocumentsContract.buildDocumentUri(f.tree.getAuthority(),id)))continue;
                    if(MIME_TYPE_DIR.equals(mime))work.add(new Folder(f.tree,id,f.path+"/"+name));
                    else docs.add(new Doc(name,f.path,mime==null?"*/*":mime,DocumentsContract.buildDocumentUriUsingTree(f.tree,id)));
                }
            }catch(RuntimeException e){partial=true;}
        }
        docs.sort(Comparator.comparing(d->d.name,String.CASE_INSENSITIVE_ORDER));
    }
}

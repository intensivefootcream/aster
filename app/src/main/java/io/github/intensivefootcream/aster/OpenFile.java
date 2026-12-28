package io.github.intensivefootcream.aster;

import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;
import java.io.*;
import java.util.*;

/** A one-file Android read grant is issued only when the user chooses Open or Share. */
public final class OpenFile extends ContentProvider {
    static final String AUTHORITY="io.github.intensivefootcream.aster.files";
    static Uri uri(String path){return new Uri.Builder().scheme("content").authority(AUTHORITY).path(path).build();}
    static String mime(String path){
        int dot=path.lastIndexOf('.');
        String t=dot<0?null:MimeTypeMap.getSingleton().getMimeTypeFromExtension(path.substring(dot+1).toLowerCase(Locale.ROOT));
        return t==null?"application/octet-stream":t;
    }
    private File checked(Uri u) throws FileNotFoundException {
        String path=u.getPath();
        if(AUTHORITY.equals(u.getAuthority())&&path!=null&&path.matches("/exports/[0-9a-f-]{36}[.](png|jpg)")){
            File out=new File(Pictures.folder(getContext()),u.getLastPathSegment());
            if(out.isFile()&&out.lastModified()>System.currentTimeMillis()-86400000L)return out;
            throw new FileNotFoundException("Export expired");
        }
        if(AUTHORITY.equals(u.getAuthority()) && path!=null && Files.allowed()){
            try{
                File f=new File(path).getCanonicalFile();
                if(f.isFile() && path.equals(f.getPath())){
                    for(File base:Files.volumes(getContext()).keySet()){
                        String prefix=base.getCanonicalPath()+"/";
                        if(!path.startsWith(prefix))continue;
                        String rel=path.substring(prefix.length()).toLowerCase(Locale.ROOT);
                        if(!rel.startsWith("android/data/")&&!rel.startsWith("android/obb/"))return f;
                    }
                }
            }catch(IOException ignored){}
        }
        throw new FileNotFoundException("File unavailable");
    }
    public boolean onCreate(){return true;}
    public String getType(Uri uri){return mime(String.valueOf(uri.getPath()));}
    public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
        if(!"r".equals(mode))throw new FileNotFoundException("Read only");
        return ParcelFileDescriptor.open(checked(uri),ParcelFileDescriptor.MODE_READ_ONLY);
    }
    public Cursor query(Uri uri,String[] columns,String selection,String[] args,String order){
        if(columns==null)columns=new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
        MatrixCursor c=new MatrixCursor(columns);
        try{
            File f=checked(uri);Object[] row=new Object[columns.length];
            for(int i=0;i<columns.length;i++){
                if(OpenableColumns.DISPLAY_NAME.equals(columns[i]))row[i]=f.getName();
                if(OpenableColumns.SIZE.equals(columns[i]))row[i]=f.length();
            }
            c.addRow(row);
        }catch(FileNotFoundException ignored){}
        return c;
    }
    public Uri insert(Uri uri,ContentValues values){throw new UnsupportedOperationException();}
    public int update(Uri uri,ContentValues values,String where,String[] args){throw new UnsupportedOperationException();}
    public int delete(Uri uri,String where,String[] args){throw new UnsupportedOperationException();}
}

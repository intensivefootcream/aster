package io.github.intensivefootcream.aster;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

final class Pictures {
    static final int PICK=172,EXPORT=173;
    final Palette a;
    boolean delay,shadow,pick;
    String ticket="";
    Studio active;
    File export;
    Pictures(Palette a){this.a=a;}
    void resume(){
        if(ticket.isEmpty())return;
        if(!ticket.equals(Snapshot.ticket)||Snapshot.pending==null){
            ticket="";a.toast("Screenshot expired. Take a new one.");return;
        }
        Bitmap b=Snapshot.pending;Snapshot.pending=null;Snapshot.ticket=ticket="";
        a.getSystemService(NotificationManager.class).cancel(Snapshot.NOTICE+1);
        show(b,Snapshot.framed,0);
        if(active!=null){
            active.fromCapture=true;
            if(Snapshot.picking)active.pick();
        }
    }
    void show(Bitmap image,boolean frame,long bytes){
        if(a.isFinishing()||a.isDestroyed()){image.recycle();return;}
        if(active!=null)active.dismiss();
        active=new Studio(a,image,frame,bytes);active.show();
    }
    void choose(){
        try{a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE),PICK);}
        catch(Exception e){a.toast("Install an Android document picker");}
    }
    void open(Uri uri){
        if(uri==null||!"content".equals(uri.getScheme())){a.toast("Select an image in Files");return;}
        a.toast("Opening image…");
        a.pool.execute(()->{
            try{
                long size=-1;
                try(android.content.res.AssetFileDescriptor fd=a.getContentResolver().openAssetFileDescriptor(uri,"r")){
                    if(fd!=null)size=fd.getLength();
                }catch(Exception ignored){}
                final long bytes=size;
                Bitmap b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(a.getContentResolver(),uri),(decoder,info,src)->{
                    int w=info.getSize().getWidth(),h=info.getSize().getHeight();double factor=Snapshot.scale(w,h);
                    decoder.setTargetSize(Math.max(1,(int)(w*factor)),Math.max(1,(int)(h*factor)));
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                });
                a.post(()->show(b,false,bytes));
            }catch(Exception|OutOfMemoryError ex){a.post(()->a.toast("Cannot open this image. Try a smaller PNG or JPEG."));}
        });
    }
    void setup(){
        boolean saved=a.prefs.contains(Tiny.KEY);
        LinearLayout form=a.form("Use your own TinyPNG developer key. The first 500 monthly compressions are free. Paid accounts may incur charges. Aster asks before sending each image.");
        EditText key=a.field(form,saved?"Enter a replacement API key":"TinyPNG API key","",true);
        key.setSaveEnabled(false);
        form.addView(a.organizer.button("Get a key ↗",false,()->a.systemPage(new Intent(Intent.ACTION_VIEW,Uri.parse("https://tinypng.com/developers")))),a.lp(-1,46,0));
        ScrollView sc=new ScrollView(a);sc.addView(form);
        AlertDialog.Builder plan=a.dialog("TinyPNG").setView(sc).setNegativeButton("Cancel",null).setPositiveButton("Save key",null);
        if(saved)plan.setNeutralButton("Remove",(d,i)->{a.prefs.edit().remove(Tiny.KEY).apply();a.toast("Key removed");});
        AlertDialog d=plan.create();d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);d.show();
        d.getButton(-1).setOnClickListener(v->{
            String value=a.val(key);
            if(!value.matches("[!-~]{12,160}")){key.setError("Paste your developer key");return;}
            try{
                a.prefs.edit().putString(Tiny.KEY,Connections.wrap(value,Tiny.API)).apply();
                key.setText("");d.dismiss();a.toast("TinyPNG key saved on this device");
            }catch(Exception e){a.toast("Could not protect this key");}
        });
    }
    void result(int request,int result,Intent data){
        if(request==Snapshot.REQUEST){
            if(result==Activity.RESULT_OK&&data!=null)Snapshot.accepted(a,data);
            return;
        }
        if(request==PICK){if(result==Activity.RESULT_OK&&data!=null)open(data.getData());return;}
        if(request==EXPORT){
            File file=export;export=null;
            if(file==null||result!=Activity.RESULT_OK||data==null||data.getData()==null)return;
            a.pool.execute(()->{
                try{write(a,file,data.getData());a.post(()->a.toast("Copy sent to the selected destination"));}
                catch(Exception e){a.post(()->a.toast("Destination unavailable. Try Save instead."));}
            });
        }
    }
    static File folder(Context a){return new File(a.getCacheDir(),"image-exports");}
    static File temp(Context a,String ext)throws IOException{
        File root=folder(a);if(!root.isDirectory()&&!root.mkdirs())throw new IOException("Storage unavailable");
        File[] list=root.listFiles();
        if(list!=null)for(File f:list)if(f.lastModified()<System.currentTimeMillis()-86400000L)f.delete();
        return new File(root,UUID.randomUUID()+"."+ext);
    }
    static void copy(InputStream in,OutputStream out,long limit)throws IOException{
        byte[] chunk=new byte[32768];int n;
        while((n=in.read(chunk))!=-1){if((limit-=n)<0)throw new IOException("Image too large");out.write(chunk,0,n);}
    }
    static void write(Context a,File file,Uri uri)throws Exception{
        try(InputStream in=new FileInputStream(file);OutputStream out=a.getContentResolver().openOutputStream(uri,"w")){
            if(out==null)throw new IOException();copy(in,out,64000000);
        }
    }
    static Uri save(Context a,File f)throws Exception{
        ContentResolver r=a.getContentResolver();ContentValues v=new ContentValues();
        v.put(MediaStore.Images.Media.DISPLAY_NAME,name(f));v.put(MediaStore.Images.Media.MIME_TYPE,OpenFile.mime(f.getName()));
        v.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/Aster");v.put(MediaStore.Images.Media.IS_PENDING,1);
        Uri u=r.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);
        if(u==null)throw new IOException();
        try{
            write(a,f,u);v.clear();v.put(MediaStore.Images.Media.IS_PENDING,0);
            if(r.update(u,v,null,null)<1)throw new IOException();return u;
        }catch(Exception e){r.delete(u,null,null);throw e;}
    }
    static String name(File f){return "Aster-"+System.currentTimeMillis()+(f.getName().endsWith(".jpg")?".jpg":".png");}
    void deliver(File f,String action){
        String mime=OpenFile.mime(f.getName());
        Uri u=OpenFile.uri("/exports/"+f.getName());
        try{
            if(action.equals("Upload")){
                export=f;
                a.startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).setType(mime)
                        .addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_TITLE,name(f)),EXPORT);
            }else if(action.equals("Copy")){
                a.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newUri(a.getContentResolver(),"Aster",u));
                a.toast("Image copied");
            }else{
                Intent send=new Intent(Intent.ACTION_SEND).setType(mime).putExtra(Intent.EXTRA_STREAM,u);
                send.setClipData(ClipData.newUri(a.getContentResolver(),"Aster",u));send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                a.startActivity(Intent.createChooser(send,"Share image"));
            }
        }catch(Exception e){export=null;a.toast("Cannot send this image. Try Save instead.");}
    }
}

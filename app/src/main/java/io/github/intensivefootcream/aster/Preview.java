package io.github.intensivefootcream.aster;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.media.ThumbnailUtils;
import android.os.*;
import android.util.Size;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static android.view.ViewGroup.LayoutParams.*;

final class Preview {
    static String kind(String name,String mime){
        int dot=name.lastIndexOf('.');
        if(dot>0&&name.length()-dot<11&&dot<name.length()-1)return name.substring(dot+1).toUpperCase(Locale.ROOT);
        return mime==null||mime.equals("application/octet-stream")||mime.equals("*/*")?"File":mime;
    }
    static String size(long n){
        if(n<0)return "Size unavailable";
        if(n<1024)return n+(n==1?" byte":" bytes");
        int idx=0;double v=n;
        while(v>=1024&&idx<4){v/=1024;idx++;}
        return String.format(Locale.ROOT,"%.1f %s",v,new String[]{"B","KB","MB","GB","TB"}[idx]);
    }
    static String details(Files.Doc doc){return kind(doc.name,doc.type)+"  ·  "+size(doc.bytes);}
    static void show(Palette a,Files.Doc doc){
        LinearLayout l=a.form(details(doc)+"\n"+doc.path);
        FrameLayout surface=new FrameLayout(a);
        surface.setBackground(a.bg(a.tint(a.fg,10),14,a.edge));
        l.addView(surface,a.lp(MATCH_PARENT,WRAP_CONTENT,0));
        TextView t=a.label("Loading preview…",14,a.fg,false);
        t.setSingleLine(false);t.setEllipsize(null);t.setMaxLines(120);t.setTextIsSelectable(true);
        t.setPadding(a.dp(16),a.dp(16),a.dp(16),a.dp(16));t.setLineSpacing(a.dp(3),1f);surface.addView(t);
        ScrollView scroll=new ScrollView(a);scroll.addView(l);
        AlertDialog d=a.dialog(doc.name).setView(scroll).setNegativeButton("Close",null)
            .setNeutralButton("Share",(dialog,id)->a.openDoc(doc,true)).setPositiveButton("Open",(dialog,id)->a.openDoc(doc,false)).create();
        d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        d.show();d.getWindow().setBackgroundDrawable(a.bg(a.base,20,a.edge));
        for(int i=-3;i<0;i++)d.getButton(i).setTextColor(a.accent);
        String ext=kind(doc.name,doc.type);
        boolean pdf=doc.type.equals("application/pdf")||ext.equals("PDF");
        if(pdf){new Page(a,d,t,surface,doc).bind();return;}
        a.pool.execute(()->{
            try{
                if(doc.type.startsWith("image/")||doc.type.startsWith("video/")){
                    Bitmap bitmap;
                    if(doc.uri.getAuthority().equals(OpenFile.AUTHORITY)){
                        File f=new File(doc.uri.getPath());
                        Size bounds=new Size(850,740);
                        bitmap=doc.type.startsWith("image/")?ThumbnailUtils.createImageThumbnail(f,bounds,null):ThumbnailUtils.createVideoThumbnail(f,bounds,null);
                    }else bitmap=a.getContentResolver().loadThumbnail(doc.uri,new Size(850,740),null);
                    if(bitmap==null)throw new IOException();
                    a.post(()->{if(d.isShowing())image(a,surface,bitmap);});
                }else if(doc.type.startsWith("text/")||ext.matches("TXT|CSV|TSV|MD|JSON|XML|LOG|INI|JS|JAVA|KT|CSS|PY|YAML|YML|SRT|HTML|SQL|TOML")){
                    String str;
                    try(InputStream in=a.getContentResolver().openInputStream(doc.uri)){
                        if(in==null)throw new IOException();
                        byte[] b=new byte[12289];int n=0,r;
                        while(n<b.length&&(r=in.read(b,n,b.length-n))>0)n+=r;
                        str=new String(b,0,Math.min(12288,n),StandardCharsets.UTF_8);
                        if(str.indexOf(0)>=0)throw new IOException();
                        if(n==0)str="Empty file";
                        else if(n>12288)str+="\n…";
                    }
                    String value=str;
                    a.post(()->{if(d.isShowing())t.setText(value);});
                }else a.post(()->t.setText("Open this "+ext+" file in a compatible app to view its contents."));
            }catch(Exception e){a.post(()->t.setText("Preview unavailable. Check access or open the original."));}
        });
    }
    static void image(Palette a,FrameLayout surface,Bitmap b){
        ImageView v=new ImageView(a);v.setImageBitmap(b);v.setScaleType(ImageView.ScaleType.FIT_CENTER);
        surface.removeAllViews();surface.addView(v,MATCH_PARENT,a.dp(Math.min(360,Math.max(145,a.maxHeight-195))));
    }
    // Render PDFs with a single read-only descriptor in a short-lived isolated process.
    static final class Page implements ServiceConnection {
        final Palette a;final Dialog dialog;final TextView t;final FrameLayout surface;final Files.Doc doc;
        boolean bound;
        final Runnable timeout=this::fail;
        Page(Palette a,Dialog d,TextView t,FrameLayout s,Files.Doc doc){this.a=a;dialog=d;this.t=t;surface=s;this.doc=doc;}
        void bind(){
            dialog.setOnDismissListener(d->end());
            try{bound=a.bindService(new Intent(a,PdfPage.class),this,Context.BIND_AUTO_CREATE);}
            catch(RuntimeException ignored){}
            if(bound)a.ui.postDelayed(timeout,12000);else fail();
        }
        void end(){
            a.ui.removeCallbacks(timeout);
            if(bound){bound=false;try{a.unbindService(this);}catch(RuntimeException ignored){}}
        }
        void fail(){end();t.setText("First page unavailable. Open the PDF to continue.");}
        public void onServiceDisconnected(ComponentName name){fail();}
        public void onServiceConnected(ComponentName name,IBinder binder){
            if(!bound)return;
            Messenger service=new Messenger(binder);
            Messenger result=new Messenger(new Handler(Looper.getMainLooper(),m->{
                if(!bound)return true;
                end();byte[] png=m.getData().getByteArray("page");
                Bitmap b=png==null?null:BitmapFactory.decodeByteArray(png,0,png.length);
                if(b==null)fail();else image(a,surface,b);
                return true;
            }));
            a.pool.execute(()->{
                try(ParcelFileDescriptor fd=a.getContentResolver().openFileDescriptor(doc.uri,"r")){
                    if(fd==null)throw new IOException();
                    Message m=Message.obtain();m.replyTo=result;m.getData().putParcelable("file",fd);service.send(m);
                }catch(Exception e){a.post(this::fail);}
            });
        }
    }
}

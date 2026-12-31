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
    final Palette a;
    final Files.Doc doc;
    final LinearLayout pane;
    final ScrollView scroll;
    Page page;
    java.util.concurrent.Future<?> loader;
    Preview(Palette a,Files.Doc doc){
        this.a=a;this.doc=doc;pane=a.bar(true);scroll=new ScrollView(a);Ui.scroll(a,scroll);
        pane.setBackground(a.bg(a.base,22,a.edge));pane.setClipToOutline(true);
    }
    boolean live(){return (a.preview==this||a.context.file==this)&&!a.isFinishing()&&!a.isDestroyed();}
    static void show(Palette a,Files.Doc doc){
        if(a.preview!=null){
            if(a.preview.doc.uri.equals(doc.uri))return;
            a.preview.detach();
        }
        for(int i=0;i<a.rows.size();i++)if(a.rows.get(i).doc==doc){a.focus=i;break;}
        Preview v=new Preview(a,doc);a.preview=v;
        if(a.prefs.getBoolean("protectPreview",true))a.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        a.host.addView(v.pane);v.content();a.resize();a.query.requestFocus();
    }
    void detach(){
        cancel();a.host.removeView(pane);a.preview=null;
    }
    void cancel(){
        if(page!=null)page.end();
        if(loader!=null)loader.cancel(true);
    }
    void close(){
        detach();a.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
        a.panel.setVisibility(View.VISIBLE);
        a.panel.setLayoutParams(new FrameLayout.LayoutParams(MATCH_PARENT,MATCH_PARENT));
        if(!a.isFinishing()&&!a.isDestroyed()){a.resize();a.query.requestFocus();}
    }
    void fit(WindowManager.LayoutParams attrs){
        int space=a.windowWidth-a.dp(26);
        boolean split=space>=a.dp(744);
        int gutter=split?a.dp(12):0;
        int left=split?Math.min(a.panelWidth,Math.round(space*.56f)):0;
        int right=split?Math.min(space-left-gutter,a.dp(440)):a.panelWidth;
        int width=left+gutter+right;
        int height=a.dp(a.maxHeight);
        // Keep the search field stationary where possible. Shift left only at the screen edge.
        int offset=split?Math.max(0,Math.min((right+gutter)/2,(space-width)/2)):0;
        a.panel.setVisibility(split?View.VISIBLE:View.INVISIBLE);
        FrameLayout.LayoutParams main=(FrameLayout.LayoutParams)a.panel.getLayoutParams();
        if(main.width!=(split?left:MATCH_PARENT)||main.gravity!=Gravity.LEFT){
            main.width=split?left:MATCH_PARENT;main.gravity=Gravity.LEFT;a.panel.setLayoutParams(main);
        }
        FrameLayout.LayoutParams side=(FrameLayout.LayoutParams)pane.getLayoutParams();
        if(side.width!=right||side.leftMargin!=left+gutter){
            side.width=right;side.height=MATCH_PARENT;side.leftMargin=left+gutter;side.gravity=Gravity.LEFT;pane.setLayoutParams(side);
        }
        if(attrs.width!=width||attrs.height!=height||attrs.x!=offset){
            attrs.x=offset;attrs.width=width;attrs.height=height;a.getWindow().setAttributes(attrs);
        }
    }
    TextView action(String label,boolean primary,Runnable task){
        TextView v=a.label(label,14,primary?(a.dark?0xff1a1529:Color.WHITE):a.accent,true);
        v.setGravity(Gravity.CENTER);v.setBackground(a.bg(primary?a.accent:a.tint(a.accent,24),11,0));
        a.click(v,label,task);
        return Keycaps.mark(v,label.equals("Close")?"Esc":label.equals("Share")?"Alt+S":label.equals("Edit")?"Alt+E":"Alt+O",true);
    }
    void content(){
        if(a.preview==this){
        LinearLayout header=a.bar(false);header.setPadding(a.dp(18),0,a.dp(16),0);
        ImageView icon=a.glyph(R.drawable.file,a.accent,7);
        icon.setBackground(a.bg(a.tint(a.accent,25),11,0));
        header.addView(icon,a.lp(34,34,0));a.gap(header,11);
        header.addView(a.label("File preview",16,a.fg,true),a.lp(0,46,1));
        TextView close=action("Close",false,this::close);close.setContentDescription("Close preview");
        header.addView(close,a.lp(68,40,0));pane.addView(header,a.lp(MATCH_PARENT,64,0));
        View line=new View(a);line.setBackgroundColor(a.edge);pane.addView(line,MATCH_PARENT,1);
        }
        LinearLayout l=a.bar(true);l.setGravity(Gravity.TOP);l.setPadding(a.dp(18),a.dp(18),a.dp(18),a.dp(12));
        TextView label=a.label(doc.name,19,a.fg,true);label.setSingleLine(false);label.setMaxLines(3);
        l.addView(label,a.lp(MATCH_PARENT,WRAP_CONTENT,0));a.gap(l,6);
        TextView meta=a.label(details(doc),13,a.color(1),true);
        meta.setPadding(a.dp(9),a.dp(5),a.dp(9),a.dp(5));
        meta.setBackground(a.bg(a.tint(a.color(1),20),8,0));l.addView(meta,a.lp(WRAP_CONTENT,WRAP_CONTENT,0));a.gap(l,9);
        TextView path=a.label(doc.path,13,a.muted,false);path.setSingleLine(false);path.setMaxLines(3);path.setTextIsSelectable(true);path.setLineSpacing(a.dp(2),1);l.addView(path);
        a.gap(l,16);
        FrameLayout surface=new FrameLayout(a);
        surface.setBackground(a.bg(a.tint(a.fg,11),15,a.edge));
        l.addView(surface,a.lp(MATCH_PARENT,WRAP_CONTENT,0));
        TextView t=a.label("Loading preview…",15,a.fg,false);
        ProgressBar spinner=new ProgressBar(a);Ui.loading(a,spinner);
        FrameLayout.LayoutParams center=new FrameLayout.LayoutParams(a.dp(19),a.dp(19),Gravity.CENTER_VERTICAL|Gravity.END);
        center.rightMargin=a.dp(15);surface.addView(spinner,center);
        t.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(android.text.Editable text){spinner.setVisibility(View.GONE);}
        });
        t.setSingleLine(false);t.setEllipsize(null);t.setMaxLines(Integer.MAX_VALUE);t.setTextIsSelectable(true);
        t.setPadding(a.dp(15),a.dp(15),a.dp(15),a.dp(15));t.setLineSpacing(a.dp(4),1f);surface.addView(t);
        scroll.addView(l);pane.addView(scroll,a.lp(MATCH_PARENT,0,1));
        pane.addView(Ui.rule(a),MATCH_PARENT,1);
        LinearLayout buttons=a.bar(false);buttons.setPadding(a.dp(16),a.dp(10),a.dp(16),a.dp(16));
        buttons.addView(action("Share",false,()->a.openDoc(doc,true)),a.lp(0,48,1));a.gap(buttons,10);
        if(doc.type.startsWith("image/")||kind(doc.name,doc.type).matches("PNG|JPG|JPEG|WEBP|AVIF|HEIC")){
            buttons.addView(action("Edit",false,()->a.pictures.open(doc.uri)),a.lp(0,48,1));a.gap(buttons,8);
        }
        buttons.addView(action("Open file",true,()->a.openDoc(doc,false)),a.lp(0,48,1));
        pane.addView(buttons,a.lp(MATCH_PARENT,74,0));
        String ext=kind(doc.name,doc.type);
        boolean pdf=doc.type.equals("application/pdf")||ext.equals("PDF");
        if(pdf){page=new Page(a,t,surface,doc);page.bind();return;}
        loader=a.pool.submit(()->{
            try{
                if(doc.type.startsWith("image/")||doc.type.startsWith("video/")){
                    Bitmap bitmap;
                    if(doc.uri.getAuthority().equals(OpenFile.AUTHORITY)){
                        File f=new File(doc.uri.getPath());
                        Size bounds=new Size(850,740);
                        bitmap=doc.type.startsWith("image/")?ThumbnailUtils.createImageThumbnail(f,bounds,null):ThumbnailUtils.createVideoThumbnail(f,bounds,null);
                    }else bitmap=a.getContentResolver().loadThumbnail(doc.uri,new Size(850,740),null);
                    if(bitmap==null)throw new IOException();
                    a.post(()->{if(live())image(a,surface,bitmap);});
                }else if(doc.type.startsWith("text/")||ext.matches("TXT|CSV|TSV|MD|JSON|XML|LOG|INI|JS|JAVA|KT|CSS|PY|YAML|YML|SRT|HTML|SQL|TOML")){
                    String str;
                    try(InputStream in=a.getContentResolver().openInputStream(doc.uri)){
                        if(in==null)throw new IOException();
                        byte[] b=new byte[12289];int n=0,r;
                        while(n<b.length&&(r=in.read(b,n,b.length-n))>0)n+=r;
                        str=new String(b,0,Math.min(12288,n),StandardCharsets.UTF_8);
                        if(str.indexOf(0)>=0)throw new IOException();
                        if(n==0)str="This file is empty.";
                        else if(n>12288)str+="\n\nPreview ends here. Open the file to read the rest.";
                    }
                    String value=str;
                    a.post(()->{if(live())t.setText(value);});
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
        final Palette a;final TextView t;final FrameLayout surface;final Files.Doc doc;
        boolean bound;
        final Runnable timeout=this::fail;
        Page(Palette a,TextView t,FrameLayout s,Files.Doc doc){this.a=a;this.t=t;surface=s;this.doc=doc;}
        void bind(){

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

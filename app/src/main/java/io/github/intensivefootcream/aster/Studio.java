package io.github.intensivefootcream.aster;

import android.app.*;
import android.content.*;
import android.view.inputmethod.InputMethodManager;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.io.*;
import static android.view.ViewGroup.LayoutParams.*;
import static android.view.KeyEvent.*;

/** Nondestructive edits. Rectangles are always in source pixels, including after a crop. */
final class Studio extends Dialog {
    static final class Edit {
        final String mode;final Rect box;
        Edit(String mode,Rect box){this.mode=mode;this.box=new Rect(box);}
    }
    final Palette a;
    final Bitmap image;
    final long original;
    final ArrayList<Edit> history=new ArrayList<>();
    final Rect crop=new Rect(),box=new Rect();
    final Map<String,TextView> controls=new LinkedHashMap<>();
    TextView status,guide;
    Board board;
    LinearLayout root;
    boolean shadow,busy,second,fromCapture;
    FrameLayout stage;
    ScrollView card;
    final Bitmap pixels=Bitmap.createBitmap(11,11,Bitmap.Config.ARGB_8888);
    final Canvas lens=new Canvas(pixels);
    int px,py;
    String hex="";
    String mode="";
    File result;
    Studio(Palette a,Bitmap b,boolean frame,long bytes){
        super(a,android.R.style.Theme_Material_NoActionBar);this.a=a;image=b;shadow=frame;original=bytes;
        crop.set(0,0,b.getWidth(),b.getHeight());setCanceledOnTouchOutside(false);
        setOnDismissListener(x->{if(a.pictures.active==this)a.pictures.active=null;});
    }
    LinearLayout line(){
        LinearLayout l=a.bar(false);root.addView(l,a.lp(MATCH_PARENT,49,0));return l;
    }
    void button(LinearLayout row,String name,String key,boolean hot,Runnable r){
        if(row.getChildCount()>0)a.gap(row,4);
        TextView t=a.organizer.button(name,hot,r);t.setTextSize(13);t.setPadding(0,0,0,0);
        t.setAutoSizeTextTypeUniformWithConfiguration(9,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        t.setTag(Keycaps.TAG,null);Keycaps.mark(t,key,true);controls.put(name,t);row.addView(t,a.lp(0,45,1));
    }
    protected void onCreate(Bundle b){
        super.onCreate(b);
        Window window=getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setDimAmount(.62f);
        window.setGravity(Gravity.CENTER);
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN|
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        a.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(a.query.getWindowToken(),0);
        // Measure the dialog's own window. The floating search palette can have
        // a different origin and size, particularly after returning from capture.
        stage=new FrameLayout(a){
            @Override protected void onMeasure(int ws,int hs){
                int width=MeasureSpec.getSize(ws)-getPaddingLeft()-getPaddingRight();
                int height=MeasureSpec.getSize(hs)-getPaddingTop()-getPaddingBottom();
                boolean shortView=height<a.dp(400);
                int gap=a.dp(shortView?10:18);
                ViewGroup.LayoutParams lp=card.getLayoutParams();
                lp.width=Math.max(1,Math.min(a.dp(960),width-2*gap));
                // Some narrow tablet windows draw a three-button bar inside the reported bounds.
                int limit=width<a.dp(570)&&height>width?height*3/4:a.dp(780);
                lp.height=Math.max(1,Math.min(Math.min(a.dp(780),limit),height-2*gap));
                guide.getLayoutParams().height=a.dp(shortView?32:48);
                super.onMeasure(ws,hs);
            }
        };
        if(Build.VERSION.SDK_INT>=30){
            window.setDecorFitsSystemWindows(false);
            stage.setOnApplyWindowInsetsListener((v,insets)->{
                Insets bars=insets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                Insets keyboard=insets.getInsets(WindowInsets.Type.ime());
                v.setPadding(bars.left,bars.top,bars.right,Math.max(bars.bottom,keyboard.bottom));
                return insets;
            });
        }
        card=new ScrollView(a);card.setFillViewport(true);card.setBackground(a.bg(a.base,19,a.edge));
        card.setClipToOutline(true);card.setOverScrollMode(View.OVER_SCROLL_IF_CONTENT_SCROLLS);
        stage.addView(card,new FrameLayout.LayoutParams(MATCH_PARENT,MATCH_PARENT,Gravity.CENTER));
        root=a.bar(true);root.setPadding(a.dp(12),a.dp(7),a.dp(12),a.dp(12));
        LinearLayout head=line();
        status=a.label("",13,a.fg,true);status.setSingleLine(false);status.setMaxLines(2);
        head.addView(status,a.lp(0,WRAP_CONTENT,5));
        button(head,"Color","Alt+I",false,this::pick);
        button(head,"Done","Ctrl+Enter",false,this::done);
        for(String name:new String[]{"Color","Done"}){
            TextView t=controls.get(name);
            t.setLayoutParams(a.lp(name.equals("Color")?74:86,44,0));
        }
        board=new Board();board.setMinimumHeight(a.dp(72));root.addView(board,a.lp(MATCH_PARENT,0,1));
        guide=a.label("",12,a.muted,false);guide.setSingleLine(false);guide.setMaxLines(3);
        guide.setGravity(Gravity.CENTER);root.addView(guide,a.lp(MATCH_PARENT,49,0));
        LinearLayout edits=line();
        button(edits,"Crop","Alt+C",false,()->select("Crop"));
        button(edits,"Mark","Alt+M",false,()->select("Mark"));
        button(edits,"Redact","Alt+R",false,()->select("Redact"));
        button(edits,"Shadow","Alt+W",false,()->{shadow=!shadow;changed();});
        button(edits,"Undo","Ctrl+Z",false,this::undo);
        LinearLayout actions=line();
        button(actions,"Shrink","Alt+T",false,this::shrink);
        button(actions,"Copy","Alt+Y",false,()->export("Copy"));
        button(actions,"Share","Alt+S",false,()->export("Share"));
        button(actions,"Upload","Alt+U",false,()->export("Upload"));
        button(actions,"Save","Ctrl+S",true,()->export("Save"));
        card.addView(root,new FrameLayout.LayoutParams(MATCH_PARENT,WRAP_CONTENT));
        setContentView(stage);window.setLayout(MATCH_PARENT,MATCH_PARENT);changed();
    }
    void resize(){
        if(stage!=null){stage.requestApplyInsets();stage.requestLayout();}
    }
    void done(){
        dismiss();
        if(fromCapture)a.finish();
    }
    void leave(){
        if(!mode.isEmpty()){mode="";refresh("");return;}
        done();
    }
    boolean picking(){return mode.equals("Color");}
    void pick(){
        if(picking()){
            a.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Color",hex));
            mode="";refresh("Copied   "+hex);return;
        }
        mode="Color";board.requestFocus();px=crop.centerX();py=crop.centerY();refresh("");
    }
    void sample(int x,int y){
        px=Math.max(crop.left,Math.min(x,crop.right-1));py=Math.max(crop.top,Math.min(y,crop.bottom-1));
        // Reuse a tiny composited tile. Redacted pixels stay black even in the loupe.
        pixels.eraseColor(Color.TRANSPARENT);lens.save();
        lens.translate(5+crop.left-border()-px,5+crop.top-border()-py);
        drawImage(lens,true);lens.restore();
        int rgb=pixels.getPixel(5,5);
        hex=String.format(Locale.ROOT,"#%06X",rgb&0xffffff);
        status.setText(hex);
        android.graphics.drawable.GradientDrawable chip=a.bg(rgb,6,a.muted);
        chip.setBounds(0,0,a.dp(19),a.dp(19));status.setCompoundDrawablePadding(a.dp(7));
        status.setCompoundDrawablesRelative(chip,null,null,null);
        guide.setText("RGB "+Color.red(rgb)+", "+Color.green(rgb)+", "+Color.blue(rgb)+
                (Color.alpha(rgb)==255?"":"   ·   Alpha "+Color.alpha(rgb))+"   ·   Drag or use arrows   ·   Enter copies HEX");
        board.invalidate();
    }
    @Override public void onBackPressed(){leave();}
    void changed(){result=null;refresh("");}
    void refresh(String message){
        status.setCompoundDrawablesRelative(null,null,null,null);
        controls.get("Color").setText(picking()?"Copy HEX":"Color");
        status.setText(message.isEmpty()?"Image   ·   "+crop.width()+" × "+crop.height()+(original>0?"   ·   "+Preview.size(original)+" original":""):message);
        guide.setText(mode.isEmpty()?"Save keeps a copy   ·   Done exits without saving":
            mode+"   ·   "+(second?"Bottom right":"Top left")+"   ·   Arrows move, Shift speeds up, Space switches corners. Enter applies.");
        for(String name:controls.keySet()){
            TextView t=controls.get(name);
            boolean on=mode.equals(name)||name.equals("Shadow")&&shadow;
            if(!name.equals("Save"))t.setBackground(a.bg(a.tint(a.accent,on?65:24),11,on?a.accent:0));
            boolean allowed=name.equals("Done")||!busy&&(mode.isEmpty()||Arrays.asList("Color","Undo","Mark","Crop","Redact").contains(name));
            t.setEnabled(allowed);t.setAlpha(allowed?1f:.38f);
            if(name.equals("Shadow"))t.setSelected(shadow);
            if(name.equals("Crop")||name.equals("Mark")||name.equals("Redact"))t.setText(mode.equals(name)?"Apply":name);
        }
        if(picking())sample(px,py);else board.invalidate();
    }
    void select(String next){
        if(next.equals(mode)){apply();return;}
        mode=next;second=false;box.set(crop);
        int part=next.equals("Crop")?10:3;
        box.inset(crop.width()/part,crop.height()/part);
        board.requestFocus();refresh("");
    }
    void apply(){
        if(box.isEmpty()||mode.isEmpty())return;
        if(history.size()>=100){a.toast("Save a copy before making more edits");return;}
        history.add(new Edit(mode,box));
        if(mode.equals("Crop"))crop.set(box);
        mode="";changed();
    }
    void undo(){
        if(!mode.isEmpty()){mode="";refresh("");return;}
        if(history.isEmpty()){a.toast("No edits to undo");return;}
        history.remove(history.size()-1);
        crop.set(0,0,image.getWidth(),image.getHeight());
        for(Edit e:history)if(e.mode.equals("Crop"))crop.set(e.box);
        changed();
    }
    void move(int x,int y){
        if(second){
            box.right=Math.max(box.left+1,Math.min(crop.right,box.right+x));
            box.bottom=Math.max(box.top+1,Math.min(crop.bottom,box.bottom+y));
        }else{
            box.left=Math.min(box.right-1,Math.max(crop.left,box.left+x));
            box.top=Math.min(box.bottom-1,Math.max(crop.top,box.top+y));
        }
        board.invalidate();
    }
    public boolean dispatchKeyEvent(KeyEvent e){
        int k=e.getKeyCode();
        if(k==KEYCODE_ESCAPE){if(Keys.first(e))leave();return true;}
        if(Keys.command(e)&&Keys.enter(k)){if(Keys.first(e))done();return true;}
        if(busy)return true;
        if(e.isAltPressed()||Keys.command(e)){if(Keycaps.press(root,e))return true;}
        if(!mode.isEmpty()&&board.hasFocus()){
            if(Keys.enter(k)){if(Keys.first(e)){if(picking())pick();else apply();}return true;}
            if(picking()&&(Keys.vertical(k)||k==KEYCODE_DPAD_LEFT||k==KEYCODE_DPAD_RIGHT)){
                int delta=e.isShiftPressed()?10:1;
                if(e.getAction()==ACTION_DOWN)sample(px+(k==KEYCODE_DPAD_LEFT?-delta:k==KEYCODE_DPAD_RIGHT?delta:0),
                        py+(k==KEYCODE_DPAD_UP?-delta:k==KEYCODE_DPAD_DOWN?delta:0));
                return true;
            }
            if(k==KEYCODE_SPACE){if(Keys.first(e)){second=!second;refresh("");}return true;}
            if(Keys.vertical(k)||k==KEYCODE_DPAD_LEFT||k==KEYCODE_DPAD_RIGHT){
                int step=e.isShiftPressed()?Math.max(4,Math.min(crop.width(),crop.height())/32):1;
                if(e.getAction()==ACTION_DOWN)move(k==KEYCODE_DPAD_LEFT?-step:k==KEYCODE_DPAD_RIGHT?step:0,
                        k==KEYCODE_DPAD_UP?-step:k==KEYCODE_DPAD_DOWN?step:0);
                return true;
            }
        }
        if(k==KEYCODE_TAB){
            if(e.getAction()==ACTION_DOWN)Keys.step(Keys.order(root),getCurrentFocus(),e.isShiftPressed());
            return true;
        }
        if(Keys.click(getCurrentFocus(),k,e))return true;
        return super.dispatchKeyEvent(e);
    }
    int border(){return shadow?Math.max(10,Math.min(crop.width(),crop.height())/12):0;}
    void drawImage(Canvas c,boolean preview){
        int b=border();Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        c.save();c.translate(b,b);
        RectF frame=new RectF(0,0,crop.width(),crop.height());
        if(shadow){
            p.setColor(0xff171822);
            if(!preview)p.setShadowLayer(b*.51f,0,b*.25f,0x99000000);
            c.drawRect(frame,p);p.clearShadowLayer();
        }
        c.clipRect(frame);c.drawBitmap(image,crop,frame,p);
        c.translate(-crop.left,-crop.top);
        for(Edit e:history)if(!e.mode.equals("Crop")){
            p.setColor(e.mode.equals("Redact")?Color.BLACK:0x88ffda45);c.drawRect(e.box,p);
        }
        c.restore();
    }
    Bitmap render(){
        int b=2*border();
        Bitmap out=Bitmap.createBitmap(crop.width()+b,crop.height()+b,Bitmap.Config.ARGB_8888);
        drawImage(new Canvas(out),false);return out;
    }
    final class Board extends View {
        float zoom,dx,dy;int x,y;
        Board(){super(a);setFocusable(true);setFocusableInTouchMode(true);setContentDescription("Image editing area");}
        protected void onDraw(Canvas c){
            int b=border();int w=crop.width()+b*2,h=crop.height()+b*2;
            if(getHeight()==0)return;
            zoom=Math.min((float)getWidth()/w,(float)getHeight()/h);
            dx=(getWidth()-zoom*w)/2;dy=(getHeight()-zoom*h)/2;
            Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(shadow?0xffaeb2cb:a.tint(a.fg,17));
            c.drawRoundRect(0,0,getWidth(),getHeight(),a.dp(12),a.dp(12),p);
            if(shadow){
                float x=dx+b*zoom,y=dy+b*zoom;
                for(int i=10;i>0;i--){
                    float r=b*zoom*.075f*i;p.setColor(0x0d000000);
                    c.drawRect(x-r,y-r+b*zoom*.2f,getWidth()-x+r,getHeight()-y+r+b*zoom*.2f,p);
                }
            }
            c.save();c.translate(dx,dy);c.scale(zoom,zoom);drawImage(c,true);
            if(picking()){
                c.restore();
                float sx=dx+zoom*(px-crop.left+b+.5f),sy=dy+zoom*(py-crop.top+b+.5f);
                float size=Math.min(a.dp(118),Math.min(getWidth()/3f,getHeight()*.82f));
                float left=sx>getWidth()/2f?a.dp(8):getWidth()-size-a.dp(8);
                float top=(getHeight()-size)/2;
                RectF area=new RectF(left,top,left+size,top+size);
                p.setStyle(Paint.Style.FILL);p.setColor(a.base);c.drawRect(area,p);
                p.setFilterBitmap(false);c.drawBitmap(pixels,null,area,p);
                p.setStyle(Paint.Style.STROKE);
                for(int pass=0;pass<2;pass++){
                    p.setColor(pass==0?Color.BLACK:Color.WHITE);p.setStrokeWidth(a.dp(pass==0?3:1));
                    c.drawCircle(sx,sy,a.dp(7),p);
                    c.drawRect(area,p);
                    float r=size/22f;c.drawRect(area.centerX()-r,area.centerY()-r,area.centerX()+r,area.centerY()+r,p);
                }
                return;
            }
            if(!mode.isEmpty()){
                c.translate(b-crop.left,b-crop.top);
                p.setColor(mode.equals("Redact")?Color.BLACK:mode.equals("Mark")?0x88ffda45:0x337ecfff);
                c.drawRect(box,p);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(a.dp(2)/zoom);p.setColor(0xff27dafa);c.drawRect(box,p);
                p.setStyle(Paint.Style.FILL);c.drawCircle(second?box.right:box.left,second?box.bottom:box.top,a.dp(5)/zoom,p);
            }
            c.restore();
        }
        public boolean onTouchEvent(MotionEvent e){
            if(mode.isEmpty()||busy||zoom<=0)return false;
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN){
                getParent().requestDisallowInterceptTouchEvent(true);requestFocus();
            }
            if(picking()){
                if(e.getActionMasked()!=MotionEvent.ACTION_CANCEL)
                    sample(crop.left+(int)Math.floor((e.getX()-dx)/zoom)-border(),
                           crop.top+(int)Math.floor((e.getY()-dy)/zoom)-border());
                return true;
            }
            int px=Math.max(crop.left,Math.min(crop.right,Math.round((e.getX()-dx)/zoom)+crop.left-border()));
            int py=Math.max(crop.top,Math.min(crop.bottom,Math.round((e.getY()-dy)/zoom)+crop.top-border()));
            if(e.getAction()==MotionEvent.ACTION_DOWN){x=px;y=py;requestFocus();return true;}
            if(e.getAction()==MotionEvent.ACTION_MOVE&&px!=x&&py!=y){
                box.set(Math.min(x,px),Math.min(y,py),Math.max(x,px),Math.max(y,py));invalidate();
            }
            return true;
        }
    }
    void shrink(){
        LinkedHashMap<String,Runnable> options=new LinkedHashMap<>();
        options.put("On device · JPEG 82% · white background",()->export("JPEG"));
        options.put("TinyPNG · send edited PNG",()->{
            if(!a.prefs.contains(Tiny.KEY)){a.pictures.setup();return;}
            a.dialog("Upload to TinyPNG?").setMessage("Only the current edited image is sent to Tinify. This uses your account quota. Paid plans can incur costs.")
                .setNegativeButton("Cancel",null).setPositiveButton("Compress",(d,i)->export("TinyPNG")).show();
        });
        options.put("TinyPNG key and account",a.pictures::setup);
        a.menu("Compress image",options);
    }
    File encode(boolean jpeg)throws Exception{
        Bitmap out=render();
        try{
            if(jpeg){
                Paint p=new Paint();p.setColor(Color.WHITE);p.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OVER));
                new Canvas(out).drawRect(0,0,out.getWidth(),out.getHeight(),p);out.setHasAlpha(false);
            }
            File f=Pictures.temp(a,jpeg?"jpg":"png");
            try(OutputStream stream=new FileOutputStream(f)){
                if(!out.compress(jpeg?Bitmap.CompressFormat.JPEG:Bitmap.CompressFormat.PNG,82,stream))throw new IOException();
            }
            return f;
        }finally{out.recycle();}
    }
    void export(String action){
        if(busy||!mode.isEmpty())return;
        busy=true;refresh(action.equals("TinyPNG")?"Compressing with TinyPNG…":"Preparing image…");
        a.pool.execute(()->{
            try{
                File out=result;String note="";
                if(action.equals("JPEG")||action.equals("TinyPNG")){
                    boolean tiny=action.equals("TinyPNG");
                    File png=encode(false);int used=-1;
                    if(tiny){
                        out=Pictures.temp(a,"png");used=Tiny.shrink(png,out,a.prefs.getString(Tiny.KEY,""));
                        BitmapFactory.Options opts=new BitmapFactory.Options();opts.inJustDecodeBounds=true;
                        BitmapFactory.decodeFile(out.getPath(),opts);
                        if(!"image/png".equals(opts.outMimeType)||opts.outWidth!=crop.width()+2*border()||opts.outHeight!=crop.height()+2*border())
                            throw new IOException("Invalid TinyPNG output");
                    }else out=encode(true);
                    long before=history.isEmpty()&&!shadow&&original>0?original:png.length();
                    note=action+"   ·   "+Preview.size(before)+" → "+Preview.size(out.length())+
                            (used>=0?"   ·   "+used+" this month":"")+(out.length()>=before?"   ·   larger":"");
                    png.delete();
                }else{
                    if(out==null)out=encode(false);
                    if(action.equals("Save")){Pictures.save(a,out);note="Saved   ·   Pictures/Aster   ·   "+Preview.size(out.length());}
                }
                final File f=out;final String message=note;
                a.post(()->{
                    busy=false;if(!isShowing())return;
                    result=f;refresh(message);
                    if(message.isEmpty())a.pictures.deliver(f,action);
                });
            }catch(Exception|OutOfMemoryError ex){
                String error=ex.getMessage();
                a.post(()->{busy=false;if(isShowing())refresh(action.equals("TinyPNG")&&error!=null&&error.contains("TinyPNG")?error:"Could not finish. Check storage or connection.");});
            }
        });
    }
}

package io.github.intensivefootcream.aster;

import android.app.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.*;
import android.widget.*;
import java.util.*;
import static android.view.KeyEvent.*;

/** A key label and its event target stay together, even inside a nested dialog.
 * Keep the actual text intact for selection, TalkBack and changing date labels. */
final class Keycaps extends Drawable {
    static final int TAG=R.id.aster_keycap;
    final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    final String key;
    final int color;
    final float scale;
    Keycaps(TextView v,String key){
        this.key=key;color=v.getCurrentTextColor();scale=v.getResources().getDisplayMetrics().density;
        ink.setTextSize(scale*11f);ink.setTypeface(Typeface.create("sans-serif-medium",0));
        setBounds(0,0,(int)Math.ceil(ink.measureText(key)+10*scale),Math.round(16*scale));
    }
    public void draw(Canvas c){
        Rect r=getBounds();float s=scale;
        ink.setColor(color);ink.setAlpha(26);
        c.drawRoundRect(0,0,r.width(),r.height(),4*s,4*s,ink);
        ink.setColor(color);ink.setAlpha(245);
        c.drawText(key,5*s,(r.height()-ink.descent()-ink.ascent())/2,ink);
    }
    public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    public void setAlpha(int a){}
    public void setColorFilter(ColorFilter f){}
    static String key(View v){Object o=v.getTag(TAG);return o instanceof String?(String)o:"";}
    static <T extends TextView>T mark(T v,String key,boolean below){
        if(key.equals(key(v)))return v;
        v.setTag(TAG,key);
        Keycaps cap=new Keycaps(v,key);Drawable[] icons=v.getCompoundDrawablesRelative();
        v.setCompoundDrawablePadding(Math.round(cap.scale*(below?1:6)));
        v.setCompoundDrawablesRelative(icons[0],null,below?null:cap,below?cap:null);
        // A tooltip can consume the touch event before it reaches a ListView.
        if(!below&&v.getPaddingEnd()==0){
            int pad=Math.round(cap.scale*8);
            v.setPaddingRelative(Math.max(v.getPaddingStart(),pad),v.getPaddingTop(),pad,v.getPaddingBottom());
        }
        if(android.os.Build.VERSION.SDK_INT>=30)v.setStateDescription(key);
        return v;
    }
    static void standard(Palette a,AlertDialog d,Button b,int id){
        String label=b.getText().toString();
        String key=label.matches("Done|Close|Cancel|Later|Back")?"Esc":id==-1?"Ctrl+Enter":
            label.equals("Settings")?"Alt+S":label.equals("Ask AI")?"Alt+A":label.equals("New task")?"Alt+T":
            label.equals("Copy all")?"Alt+C":id==-3?"Alt+N":"Alt+B";
        boolean stack=a.narrow||d.getButton(-3)!=null&&d.getButton(-3).getVisibility()==View.VISIBLE||label.length()>12;
        if(stack){
            b.setMinWidth(a.dp(68));b.setMinHeight(a.dp(54));
            b.setPadding(a.dp(9),a.dp(5),a.dp(9),a.dp(5));b.setTextSize(13);
        }
        mark(b,key,stack);
    }
    static String number(int index){return index<10?"Alt+"+((index+1)%10):"";}
    static int index(KeyEvent e){
        if(!e.hasModifiers(META_ALT_ON))return -1;
        int n=e.getKeyCode()-KEYCODE_0;return n>=0&&n<=9?(n+9)%10:-1;
    }
    static boolean match(String label,KeyEvent e){
        if(label.isEmpty())return false;
        int k=e.getKeyCode();
        if(label.equals("Esc"))return k==KEYCODE_ESCAPE;
        if(label.equals("Enter"))return Keys.enter(k)&&e.hasNoModifiers();
        if(!label.startsWith("Alt+")&&!label.startsWith("Ctrl+"))return false;
        if(label.startsWith("Alt+")?!e.hasModifiers(META_ALT_ON):!Keys.command(e)||e.isShiftPressed())return false;
        String suffix=label.substring(label.indexOf('+')+1);
        return suffix.equals("Enter")?Keys.enter(k):suffix.equals(".")?k==KEYCODE_PERIOD:
                k==KeyEvent.keyCodeFromString("KEYCODE_"+suffix);
    }
    static boolean press(View root,KeyEvent e){
        if(root==null||!root.isShown()||!root.isEnabled())return false;
        if(match(key(root),e)){
            if(Keys.first(e))root.performClick();
            return true;
        }
        if(root instanceof ViewGroup&&!(root instanceof ListView)&&!(root instanceof android.webkit.WebView)){
            ViewGroup group=(ViewGroup)root;
            for(int i=0;i<group.getChildCount();i++)if(press(group.getChildAt(i),e))return true;
        }
        return false;
    }
    static boolean dialog(AlertDialog d,KeyEvent e){
        ListView list=d.getListView();int index=index(e);
        if(list!=null&&list.isShown()&&index>=0&&index<list.getCount()){
            if(Keys.first(e)&&list.getAdapter().isEnabled(index)){
                list.setSelection(index);
                list.performItemClick(list.getChildAt(index-list.getFirstVisiblePosition()),index,list.getItemIdAtPosition(index));
            }
            return true;
        }
        return (e.isAltPressed()||Keys.command(e)||e.getKeyCode()==KEYCODE_ESCAPE)
                &&press(d.getWindow().getDecorView(),e);
    }
    static void extras(Palette a,AlertDialog d){
        View root=d.getWindow().getDecorView();
        ArrayList<View> buttons=Keys.order(root);
        Set<String> used=new HashSet<>();
        for(View v:buttons)used.add(key(v));
        int n=0;
        for(View v:buttons){
            if(!key(v).isEmpty()||!v.isClickable()||v instanceof EditText||v instanceof ListView)continue;
            while(n<10&&used.contains(number(n)))n++;
            if(n>=10)break;
            if(v instanceof TextView&&!((TextView)v).isTextSelectable()){
                TextView t=(TextView)v;
                String label=t.getText().toString();
                if(label.equals("Done")||label.equals("Cancel"))mark(t,"Esc",false);
                else mark(t,number(n++),a.narrow&&t.getLayoutParams().width==0);
            }else if(v instanceof LinearLayout&&((LinearLayout)v).getOrientation()==LinearLayout.HORIZONTAL){
                TextView cap=Ui.key(a,number(n++));v.setTag(TAG,cap.getText().toString());((LinearLayout)v).addView(cap);
            }
        }
    }
}

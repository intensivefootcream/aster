package io.github.intensivefootcream.aster;

import android.app.*;
import android.content.DialogInterface;
import android.graphics.Rect;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;
import static android.view.KeyEvent.*;

/** Compute traversal from the current view tree. Settings, filters and chat can replace controls. */
final class Keys {
    static boolean enter(int k){return k==KEYCODE_ENTER||k==KEYCODE_NUMPAD_ENTER||k==KEYCODE_DPAD_CENTER;}
    static boolean vertical(int k){return k==KEYCODE_DPAD_UP||k==KEYCODE_DPAD_DOWN;}
    static boolean first(KeyEvent e){return e.getAction()==ACTION_DOWN&&e.getRepeatCount()==0;}
    static boolean command(KeyEvent e){return (e.isCtrlPressed()||e.isMetaPressed())&&!e.isAltPressed();}
    static boolean page(int k){return k==KEYCODE_PAGE_UP||k==KEYCODE_PAGE_DOWN;}
    static void ring(Palette a,View v){
        v.setFocusable(true);
        GradientDrawable outline=a.bg(a.tint(a.accent,24),10,0);
        outline.setStroke(a.dp(2),a.accent);
        StateListDrawable state=new StateListDrawable();
        state.addState(new int[]{android.R.attr.state_focused},outline);
        state.addState(new int[]{android.R.attr.state_pressed},a.bg(a.tint(a.accent,60),10,0));
        state.addState(new int[]{android.R.attr.state_hovered},a.bg(a.tint(a.accent,20),10,0));
        v.setForeground(state);
    }
    static void collect(View v,ArrayList<View> out){
        if(v==null||v.getVisibility()!=View.VISIBLE||!v.isEnabled())return;
        if(v instanceof ListView){
            if(v.isFocusable()&&((ListView)v).getCount()>0)out.add(v);
            return;
        }
        if(v instanceof android.webkit.WebView){out.add(v);return;}
        if(v.isFocusable()&&(v instanceof EditText||v.isClickable()||v instanceof TextView&&((TextView)v).isTextSelectable())){
            out.add(v);return;
        }
        if(v instanceof ViewGroup){
            ViewGroup group=(ViewGroup)v;
            for(int i=0;i<group.getChildCount();i++)collect(group.getChildAt(i),out);
        }
    }
    static ArrayList<View> order(View... roots){
        ArrayList<View> list=new ArrayList<>();
        for(View root:roots)collect(root,list);
        return list;
    }
    static void focus(View v){
        if(v==null)return;
        if(!v.requestFocus())v.requestFocusFromTouch();
        if(v instanceof ListView){
            ListView l=(ListView)v;
            if(l.getSelectedItemPosition()<0)l.setSelection(Math.max(0,l.getCheckedItemPosition()));
        }else v.requestRectangleOnScreen(new Rect(0,0,v.getWidth(),v.getHeight()),true);
    }
    static void step(ArrayList<View> list,View current,boolean reverse){
        if(list.isEmpty())return;
        int n=list.size(),i=list.indexOf(current);
        focus(list.get(i<0?(reverse?n-1:0):(i+(reverse?-1:1)+n)%n));
    }
    static boolean click(View v,int k,KeyEvent e){
        if(v==null||!v.isEnabled()||v instanceof EditText||v instanceof ListView||v instanceof RainChart||
           v instanceof android.webkit.WebView||v instanceof TextView&&((TextView)v).isTextSelectable()||
           !v.isClickable()||!e.hasNoModifiers()||(!enter(k)&&k!=KEYCODE_SPACE))return false;
        if(first(e))v.performClick();
        return true;
    }
    static ScrollView scroll(View v){
        if(v instanceof ScrollView)return (ScrollView)v;
        if(v instanceof ViewGroup){
            ViewGroup parent=(ViewGroup)v;
            for(int i=0;i<parent.getChildCount();i++){
                View child=parent.getChildAt(i);
                if(child.getVisibility()!=View.VISIBLE)continue;
                ScrollView sc=scroll(child);
                if(sc!=null)return sc;
            }
        }
        return null;
    }
    static void read(ScrollView sc,int k){sc.scrollBy(0,(k==KEYCODE_PAGE_UP?-1:1)*sc.getHeight()*4/5);}
    static AlertDialog.Builder builder(Palette a,int style){
        return new AlertDialog.Builder(a,style){
            @Override public AlertDialog create(){
                AlertDialog dialog=super.create();
                bind(dialog,null);
                return dialog;
            }
        };
    }
    static void bind(AlertDialog d,DialogInterface.OnKeyListener special){
        d.setOnKeyListener((x,k,e)->{
            if(special!=null&&special.onKey(x,k,e))return true;
            if(k==KEYCODE_ESCAPE){if(first(e))d.cancel();return true;}
            View root=d.getWindow().getDecorView(),v=d.getCurrentFocus();
            if(k==KEYCODE_TAB){
                if(e.getAction()==ACTION_DOWN)step(order(root),v,e.isShiftPressed());
                return true;
            }
            Button ok=d.getButton(DialogInterface.BUTTON_POSITIVE);
            if(command(e)&&(enter(k)||k==KEYCODE_S)&&ok!=null&&ok.isShown()&&ok.isEnabled()){
                if(first(e))ok.performClick();
                return true;
            }
            ListView l=d.getListView();
            if(l!=null&&l.isShown()&&(v==l||v==null||vertical(k))){
                if(l.getCount()==0)return false;
                int pos=l.getSelectedItemPosition();
                if(vertical(k)){
                    if(e.getAction()==ACTION_DOWN){
                        focus(l);
                        l.setSelection(pos<0?(k==KEYCODE_DPAD_UP?l.getCount()-1:0):
                            (pos+l.getCount()+(k==KEYCODE_DPAD_UP?-1:1))%l.getCount());
                    }
                    return true;
                }
                if(enter(k)||k==KEYCODE_SPACE){
                    if(first(e)){
                        if(pos<0){focus(l);return true;}
                        l.performItemClick(l.getSelectedView(),pos,l.getItemIdAtPosition(pos));
                    }
                    return true;
                }
                if(page(k))return false;
            }
            if(page(k)&&!(v instanceof EditText&&e.isShiftPressed())){
                ScrollView sc=scroll(root);
                if(sc!=null){if(e.getAction()==ACTION_DOWN)read(sc,k);return true;}
            }
            if(v instanceof EditText){
                EditText field=(EditText)v;
                if((field.getInputType()&android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE)!=0||!e.hasNoModifiers())return false;
                if(enter(k)||vertical(k)){
                    if(first(e)){
                        ArrayList<View> list=order(root);
                        int idx=list.indexOf(v);
                        if(enter(k)&&ok!=null&&ok.isShown()&&ok.isEnabled()&&
                                list.subList(idx+1,list.size()).stream().noneMatch(w->w instanceof EditText))ok.performClick();
                        else step(list,v,k==KEYCODE_DPAD_UP);
                    }
                    return true;
                }
                return false;
            }
            if(vertical(k)&&e.hasNoModifiers()){
                if(e.getAction()==ACTION_DOWN)step(order(root),v,k==KEYCODE_DPAD_UP);
                return true;
            }
            if(enter(k)&&(v==null||v instanceof ScrollView)){
                if(first(e))step(order(root),v,false);
                return true;
            }
            return click(v,k,e);
        });
    }
}

package io.github.intensivefootcream.aster;

import android.app.*;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import java.util.Locale;
import static android.view.ViewGroup.LayoutParams.*;
import static io.github.intensivefootcream.aster.R.drawable.*;

/** Shared chrome for framework alerts, choice lists, and Aster editors.
 * Keep platform button callbacks, focus, cancellation and checked item semantics. */
final class Panels {
    static final int headingId=View.generateViewId();
    static AlertDialog.Builder builder(Palette a,String title){
        int style=a.dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert;
        LinearLayout header=a.bar(false);
        header.setPadding(a.dp(19),a.dp(17),a.dp(19),a.dp(12));
        String key=title.toLowerCase(Locale.ROOT);
        int icon=key.contains("welcome")?aster:key.contains("forecast")||key.contains("wind")||key.contains("weather")?weather:
            key.contains("clipboard")||key.contains("clip ")?copy:
            key.contains("link")?link:key.contains("folder")?folder:key.contains("file")?file:
            key.contains("remind")||key.contains("time")||key.contains("date")?clock:
            key.contains("calendar")||key.contains("event")?calendar:
            key.contains("keyboard")||key.contains("shortcut")||key.contains("action")?bolt:
            key.contains("task")||key.contains("note")?text:
            key.contains("ai ")||key.contains("chat")||key.contains("model")?ai:sliders;
        int hue=icon==weather?5:icon==clock?4:icon==calendar?2:icon==text||icon==copy?1:0;
        ImageView mark=a.glyph(icon,icon==aster?0:a.color(hue),icon==aster?0:7);mark.setBackground(a.bg(a.tint(a.color(hue),30),11,0));
        header.addView(mark,a.lp(34,34,0));a.gap(header,11);
        TextView heading=a.label(title,19,a.fg,true);
        heading.setId(headingId);heading.setAccessibilityHeading(true);heading.setSingleLine(false);heading.setMaxLines(3);heading.setAccessibilityPaneTitle(title);
        header.addView(heading,a.lp(0,WRAP_CONTENT,1));
        return new AlertDialog.Builder(a,style){
            @Override public AlertDialog create(){
                AlertDialog dialog=super.create();
                Keys.bind(dialog,null);
                Window w=dialog.getWindow();
                w.setDimAmount(.46f);
                GradientDrawable surface=a.bg(a.base,22,a.edge);
                surface.setColors(new int[]{a.shade,a.base,a.base,a.base});
                w.setBackgroundDrawable(surface);
                w.setLayout(Math.min(a.panelWidth,a.dp(496)),WRAP_CONTENT);
                dialog.setOnShowListener(x->decorate(a,dialog));
                return dialog;
            }
        }.setTitle(title).setCustomTitle(header);
    }
    static void decorate(Palette a,AlertDialog d){
        d.getWindow().getDecorView().setClipToOutline(true);
        ScrollView viewport=Keys.scroll(d.getWindow().getDecorView());
        if(viewport!=null)Ui.scroll(a,viewport);
        TextView message=d.findViewById(android.R.id.message);
        if(message!=null){
            message.setTextColor(a.fg);message.setTextSize(15);
            message.setLineSpacing(a.dp(3),1f);
        }
        for(int id:new int[]{DialogInterface.BUTTON_NEGATIVE,DialogInterface.BUTTON_NEUTRAL,DialogInterface.BUTTON_POSITIVE}){
            Button b=d.getButton(id);if(b==null||b.getVisibility()!=View.VISIBLE)continue;
            boolean primary=id==DialogInterface.BUTTON_POSITIVE;
            b.setAllCaps(false);b.setLetterSpacing(0);b.setTextSize(14);
            b.setTextColor(primary?(a.dark?0xff1a1529:0xffffffff):a.accent);
            b.setBackground(new InsetDrawable(a.bg(primary?a.accent:a.tint(a.accent,23),12,0),a.dp(3),a.dp(3),a.dp(3),a.dp(3)));
            b.setStateListAnimator(null);b.setElevation(0);b.setMinHeight(a.dp(49));b.setMinWidth(a.dp(78));
            b.setPadding(a.dp(15),a.dp(6),a.dp(15),a.dp(6));Keys.ring(a,b);Keycaps.standard(a,d,b,id);
        }
        Keycaps.extras(a,d);
        ListView list=d.getListView();
        if(list==null)return;
        list.setSelector(new ColorDrawable(0));list.setDivider(new ColorDrawable(0));list.setDividerHeight(a.dp(5));
        list.setPadding(a.dp(16),a.dp(4),a.dp(16),a.dp(12));list.setClipToPadding(true);
        list.setVerticalScrollBarEnabled(true);list.setScrollBarSize(a.dp(3));
        list.setVerticalScrollbarThumbDrawable(a.bg(a.tint(a.muted,135),2,0));
        if(list.getAdapter() instanceof Actions)return;
        list.setOnScrollListener(new AbsListView.OnScrollListener(){
            public void onScrollStateChanged(AbsListView v,int state){}
            public void onScroll(AbsListView v,int first,int count,int size){styleRows(a,list);}
        });
        styleRows(a,list);
    }
    // Give the ListView its final row geometry before the first measurement.
    // In particular, long clipboard and reminder menus must not relayout while scrolling.
    static final class Actions extends BaseAdapter {
        final Palette a;
        final String[] labels;
        Actions(Palette a,String[] labels){this.a=a;this.labels=labels;}
        public int getCount(){return labels.length;}
        public String getItem(int i){return labels[i];}
        public long getItemId(int i){return i;}
        public View getView(int i,View recycled,ViewGroup parent){
            TextView t=recycled instanceof TextView?(TextView)recycled:new TextView(a);
            if(!(t.getBackground() instanceof Choice)){
                t.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
                t.setLayoutParams(new AbsListView.LayoutParams(MATCH_PARENT,WRAP_CONTENT));
                styleRow(a,t);
            }
            t.setText(labels[i]);
            number(t,i);return t;
        }
    }
    static void number(TextView t,int i){
        if(i<10)Keycaps.mark(t,Keycaps.number(i),false);
        else if(!Keycaps.key(t).isEmpty()){
            t.setCompoundDrawables(null,null,null,null);t.setTag(Keycaps.TAG,null);if(android.os.Build.VERSION.SDK_INT>=30)t.setStateDescription(null);
        }
    }
    static final class Choice extends StateListDrawable {}
    static void styleRows(Palette a,ListView list){
        for(int i=0;i<list.getChildCount();i++){
            View v=list.getChildAt(i);
            if(!(v instanceof TextView))continue;
            number((TextView)v,list.getFirstVisiblePosition()+i);
            if(v.getBackground() instanceof Choice)continue;
            styleRow(a,(TextView)v);
        }
    }
    static void styleRow(Palette a,TextView t){
        t.setTextSize(15);t.setTextColor(a.fg);t.setTypeface(Typeface.create("sans-serif-medium",0));
        t.setSingleLine(false);t.setMaxLines(5);t.setMinHeight(a.dp(50));
        t.setPadding(a.dp(14),a.dp(11),a.dp(14),a.dp(11));
        StateListDrawable state=new Choice();
        GradientDrawable focus=a.bg(a.selected,13,a.accent);focus.setStroke(a.dp(2),a.accent);
        state.addState(new int[]{android.R.attr.state_selected},focus);
        state.addState(new int[]{android.R.attr.state_pressed},a.bg(a.tint(a.accent,65),13,0));
        state.addState(new int[]{android.R.attr.state_hovered},a.bg(a.tint(a.accent,35),13,0));
        state.addState(new int[]{android.R.attr.state_checked},a.bg(a.tint(a.accent,32),13,a.tint(a.accent,90)));
        state.addState(new int[]{},a.bg(a.tint(a.fg,11),13,a.edge));
        t.setBackground(state);
        if(t instanceof CheckedTextView)((CheckedTextView)t).setCheckMarkTintList(ColorStateList.valueOf(a.accent));
    }
}

package io.github.intensivefootcream.aster;

import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import static android.view.ViewGroup.LayoutParams.*;

/** Small shared controls, always resolved against the current Aster theme. */
final class Ui {
    private Ui(){}
    // Floating windows can be centred behind three-button navigation in portrait.
    // Use the stable frame, even when the IME is animating or system bars are hidden.
    static int dialogHeight(Palette a){
        float density=a.getResources().getDisplayMetrics().density;
        int h=a.getResources().getConfiguration().screenHeightDp;
        int w=a.getResources().getConfiguration().screenWidthDp;
        int available=h;
        if(android.os.Build.VERSION.SDK_INT>=30){
            WindowMetrics metrics=a.getWindowManager().getCurrentWindowMetrics();
            Rect bounds=metrics.getBounds();
            Insets bars=metrics.getWindowInsets().getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
            h=Math.round(bounds.height()/density);w=Math.round(bounds.width()/density);
            available=(int)((bounds.height()-bars.top-bars.bottom)/density);
        }
        int limit=available-(h<420?24:40);
        if(w<570&&w<h)limit=Math.min(limit,h*3/4);
        return Math.max(168,limit);
    }
    static void cursor(Palette a,EditText field){
        GradientDrawable caret=a.bg(a.accent,1,0);caret.setSize(a.dp(2),a.dp(20));
        field.setTextCursorDrawable(caret);
        field.setHighlightColor(a.tint(a.accent,78));
    }
    static void check(Palette a,CheckBox c){
        c.setButtonTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{a.color(1),a.muted}));
        c.setTextColor(a.fg);c.setTextSize(15);Keys.ring(a,c);
    }
    static View rule(Palette a){
        View line=new View(a);line.setBackgroundColor(a.edge);return line;
    }
    static TextView key(Palette a,String text){
        TextView t=a.label(text,12,a.fg,true);
        t.setGravity(Gravity.CENTER);t.setPadding(a.dp(7),a.dp(4),a.dp(7),a.dp(4));
        t.setBackground(a.bg(a.tint(a.fg,a.dark?15:10),7,a.tint(a.fg,38)));
        return t;
    }
    static LinearLayout shortcut(Palette a,String title,String key){
        LinearLayout row=a.bar(false);
        row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(a.dp(3),0,a.dp(3),0);
        if(!title.isEmpty())row.addView(a.label(title,13,a.muted,true));
        if(!title.isEmpty()&&!key.isEmpty())a.gap(row,7);
        if(!key.isEmpty())row.addView(key(a,key));
        return row;
    }
    static void summary(Palette a,LinearLayout content,String title,String hint){
        LinearLayout head=a.bar(false);
        TextView name=a.label(title,13,a.color(1),true);
        name.setSingleLine(false);name.setMaxLines(2);
        head.addView(name,a.lp(0,WRAP_CONTENT,1));
        if(!a.narrow){a.gap(head,8);head.addView(a.label(hint,12,a.muted,false));}
        content.addView(head);a.gap(content,12);
    }
    static void caption(Palette a,LinearLayout content,String title){
        TextView t=a.label(title,13,a.muted,true);t.setAccessibilityHeading(true);
        content.addView(t);a.gap(content,6);
    }
    static void mark(Palette a,TextView button,int resource){
        android.graphics.drawable.Drawable icon=a.getDrawable(resource).mutate();
        icon.setTint(a.accent);icon.setBounds(0,0,a.dp(18),a.dp(18));
        button.setCompoundDrawablesRelative(icon,null,null,null);
        button.setCompoundDrawablePadding(a.dp(9));button.setPadding(a.dp(13),0,a.dp(13),0);
    }
    static void scroll(Palette a,ScrollView view){
        view.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);
        view.setVerticalScrollBarEnabled(true);view.setScrollBarSize(a.dp(3));
        view.setVerticalScrollbarThumbDrawable(a.bg(a.tint(a.muted,130),2,0));
        view.setVerticalFadingEdgeEnabled(true);view.setFadingEdgeLength(a.dp(9));
    }
    static void loading(Palette a,ProgressBar p){
        p.setIndeterminate(true);
        p.setIndeterminateTintList(ColorStateList.valueOf(a.accent));
        p.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    /** The row is the one focusable, checkable control, including its whole label. */
    static final class SwitchMark extends View {
        final Palette a;
        final boolean on;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        SwitchMark(Palette a,boolean on){
            super(a);this.a=a;this.on=on;
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override protected void onDraw(Canvas c){
            float d=getHeight()/26f;
            p.setColor(on?a.accent:a.tint(a.muted,74));
            c.drawRoundRect(0,0,getWidth(),getHeight(),13*d,13*d,p);
            p.setColor(on?(a.dark?0xff231b34:Color.WHITE):a.fg);
            c.drawCircle(on?getWidth()-13*d:13*d,13*d,(on?10:8)*d,p);
        }
    }
    static void switchRow(Palette a,LinearLayout row,boolean on){
        row.addView(new SwitchMark(a,on),a.lp(45,26,0));
        row.setAccessibilityDelegate(new View.AccessibilityDelegate(){
            @Override public void onInitializeAccessibilityNodeInfo(View v,android.view.accessibility.AccessibilityNodeInfo node){
                super.onInitializeAccessibilityNodeInfo(v,node);
                node.setClassName("android.widget.Switch");node.setCheckable(true);node.setChecked(on);
            }
        });
    }
}

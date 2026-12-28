package io.github.intensivefootcream.aster;

import android.app.AlertDialog;
import android.content.Intent;
import android.view.*;
import android.widget.*;
import static android.view.ViewGroup.LayoutParams.*;
import static io.github.intensivefootcream.aster.R.drawable.*;

/** First app-icon launch only. Assistant, text selection and shared text go straight to work. */
final class Tour {
    final Palette a;
    final LinearLayout body;
    final AlertDialog dialog;
    int page;
    static boolean first(Palette a){
        // Initialise before setup writes defaults. A first share or assistant
        // invocation leaves the guide pending for the first ordinary launch.
        if(!a.prefs.contains("tourSeen")){
            // Older versions initialise the rate date on their first run. A
            // tile or other system component can write unrelated values sooner.
            boolean existing=a.prefs.contains("ecbDate");
            a.prefs.edit().putBoolean("tourSeen",existing).apply();
        }
        return Intent.ACTION_MAIN.equals(a.getIntent().getAction())&&!a.prefs.getBoolean("tourSeen",false);
    }
    Tour(Palette a){
        this.a=a;
        a.tour=this;
        body=a.bar(true);body.setPadding(a.dp(21),a.dp(12),a.dp(21),a.dp(19));
        dialog=a.organizer.card("Welcome to Aster",body);
        dialog.setOnDismissListener(d->{if(a.tour==this)a.tour=null;});
        dialog.setOnCancelListener(d->seen());
        Keys.bind(dialog,(d,key,e)->{
            if((key==KeyEvent.KEYCODE_DPAD_LEFT||key==KeyEvent.KEYCODE_DPAD_RIGHT)&&e.hasNoModifiers()){
                if(Keys.first(e)){
                    page=Math.max(0,Math.min(2,page+(key==KeyEvent.KEYCODE_DPAD_LEFT?-1:1)));draw();
                }
                return true;
            }
            if(key==KeyEvent.KEYCODE_ESCAPE){if(e.getAction()==KeyEvent.ACTION_UP)finish();return true;}
            return false;
        });
        draw();
    }
    void seen(){a.prefs.edit().putBoolean("tourSeen",true).apply();}
    void finish(){seen();dialog.dismiss();}
    void example(int icon,int hue,String query,String result){
        LinearLayout row=a.bar(false);
        row.setPadding(a.dp(12),a.dp(10),a.dp(12),a.dp(10));
        row.setBackground(a.bg(a.tint(a.color(hue),21),13,a.tint(a.color(hue),42)));
        row.addView(a.glyph(icon,a.color(hue),5),a.lp(34,34,0));a.gap(row,10);
        LinearLayout lines=a.bar(true);
        lines.addView(a.label(query,16,a.fg,true));a.gap(lines,4);
        TextView caption=a.label(result,13,a.muted,false);caption.setSingleLine(false);
        lines.addView(caption);row.addView(lines,a.lp(0,WRAP_CONTENT,1));body.addView(row);a.gap(body,8);
    }
    void draw(){
        body.removeAllViews();
        LinearLayout steps=a.bar(false);
        for(int i=0;i<3;i++){
            View v=new View(a);v.setBackground(a.bg(i<=page?a.accent:a.edge,3,0));
            steps.addView(v,a.lp(0,4,1));if(i<2)a.gap(steps,5);
        }
        body.addView(steps);a.gap(body,15);
        String[] names={"Start typing","Plan your day","Make it yours"};
        String[] tips={"Use ↑ and ↓ to move between cards and results. Press Enter to open, Esc to go back and F1 for shortcuts.",
            "Connect calendars and weather when you want them. You can already save a task or note on this device.",
            "Pin a favourite with Ctrl+P or long press. Minimal mode hides automatic suggestions while search is empty."};
        body.addView(a.label((page+1)+" / 3    "+names[page],17,a.accent,true));
        a.gap(body,7);
        TextView tip=a.label(tips[page],14,a.fg,false);tip.setSingleLine(false);tip.setLineSpacing(a.dp(2),1);
        body.addView(tip);a.gap(body,15);
        if(page==0){
            example(calc,1,"12 x 4","48   ·   Press Enter to copy the answer");
            example(folder,2,"f invoice","Find a file by name after granting access");
        }else if(page==1){
            example(calendar,0,"agenda","See the week   ·   Ctrl+G");
            example(weather,5,"wx","Check rain and cycling wind");
            example(clock,4,"t Call Alex","Enter saves   ·   Ctrl+Enter adds details");
        }else{
            example(sliders,0,"Settings   ·   Ctrl+,","Appearance, permissions and optional connections");
            example(star,1,"Explore at your pace","Replay this tour in Settings → Discover");
            CheckBox minimal=new CheckBox(a);Ui.check(a,minimal);
            minimal.setText("Minimal mode");minimal.setTextColor(a.fg);
            minimal.setChecked(a.prefs.getBoolean("minimalHome",false));
            minimal.setOnCheckedChangeListener((b,on)->{a.prefs.edit().putBoolean("minimalHome",on).apply();a.update();});
            body.addView(minimal,a.lp(MATCH_PARENT,46,0));
        }
        a.gap(body,8);
        LinearLayout buttons=a.bar(false);
        if(page>0){
            buttons.addView(Keycaps.mark(a.organizer.button("Back",false,()->{page--;draw();}),"Alt+B",a.narrow),a.lp(0,46,1));a.gap(buttons,7);
        }
        if(page<2){
            buttons.addView(Keycaps.mark(a.organizer.button("Skip",false,this::finish),"Esc",a.narrow),a.lp(0,46,1));a.gap(buttons,7);
        }
        TextView next=a.organizer.button(page==2?"Start searching":"Next",true,()->{
            if(page==2)finish();else{page++;draw();}
        });
        Keycaps.mark(next,"Alt+N",a.narrow);buttons.addView(next,a.lp(0,46,page==2?1.8f:1.2f));
        body.addView(buttons);
        next.requestFocus();
        body.post(()->{if(body.getParent() instanceof ScrollView)((ScrollView)body.getParent()).scrollTo(0,0);});
    }
}

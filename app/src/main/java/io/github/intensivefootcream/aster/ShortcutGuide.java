package io.github.intensivefootcream.aster;

import android.app.AlertDialog;
import android.view.*;
import android.widget.*;
import static android.view.KeyEvent.*;
import static android.view.ViewGroup.LayoutParams.*;

/** Small, browsable reference. Copy includes every section, even from a short window. */
final class ShortcutGuide {
    final Palette a;
    final String[] pages={"Home","Plan","Files","Chat","Tools"};
    final String[][] items={
        {"Move around","↑ ↓|Move between cards and results","← →|From an event, focus the date or +","Enter|Open, run or copy","Esc|Go back, clear search, then close",
         "Search","Tab|Next category","Shift+Tab|Previous category","Ctrl+1–4|Jump to a category","Ctrl+L|Select the search text","Ctrl+K|Actions for a result","Ctrl+P|Pin or unpin","Ctrl+Shift+V|Clipboard",
         "Panels","Alt+1–0|Choose a numbered action","Ctrl+Enter|Confirm the current dialog","F1|Keyboard shortcuts","F6|Cycle through Home controls","Tab|Next control in a panel","Space|Use a focused control","PgUp / PgDn|Scroll or jump through results","Ctrl+,|Settings","Ctrl+Tab|Next settings section","F6|Switch settings panes","← →|Switch settings panes on wide screens"},
        {"Tasks and notes","t Buy milk|Press Enter to save a short task","Enter|Complete or reopen a task","Ctrl+Z|Undo a local task toggle","Ctrl+Enter|Edit before saving, or edit a task","F2|Edit the selected task","Ctrl+T|Find tasks","Ctrl+N|Find notes","n Ideas|Start a note",
         "In the editor","Alt+T|New task from calendar details","Alt+A|Ask AI about the selected event","Alt+S|Settings in the forecast","Alt+X|Toggle Completed","Ctrl+D|Due date or event schedule","Ctrl+R|Choose a task reminder","Ctrl+K|More actions","Ctrl+S|Save","Ctrl+Enter|Save changes",
         "Your day","Ctrl+G|Calendar","Ctrl+E|New event","Ctrl+B|Daily brief","Ctrl+W|Weather","← →|Change forecast hour","Home / End|First or last forecast hour"},
        {"Find and preview","f report|Search for a filename","pv invoice|Preview a match","ext:pdf|Filter the Files tab by type","Ctrl+Enter|Preview a selected file","↑ ↓|Previous or next file","PgUp / PgDn|Scroll the preview","Esc|Close the preview","Ctrl+K|File actions"},
        {"Conversation","Ctrl+J|Open or resume chat","ai + Space|Start chat from search","ai question|Press Enter to send with a direct provider","Enter|Send a message","Shift+Enter|New line","Ctrl+N|New conversation",
         "Direct chat","Ctrl+K|Attach context","Ctrl+L|Focus the message field","Ctrl+S|Use the latest reply","Ctrl+.|Stop generation","Esc|Return to search"},
        {"Assistant and images","assist|Explore assistant commands","Ctrl+M|Speak and review","Ctrl+Shift+S|Capture screen or app","shot window|Capture with shadow","usage|Subscription readings and resets","color|Pick a screen color","compress|Edit or shrink an image","Alt+I|Pick a pixel, then Enter copies HEX","Ctrl+Enter|Exit the image editor without saving","Alt+T|Compression options in the editor","Type in search","aliases|Browse commands","12 x (9 + 1)|Calculate","240 + 15%|Add a percentage","sqrt(81)|Square root","sin(pi/2)|Sine in radians","10 km to miles|Convert units","100 EUR to DKK|Convert currency","time Istanbul|Local time","today + 3 weeks|Calculate a date",
         "Text and web","count hello|Count characters and words","upper text|Change to uppercase","case weekly update|Change text format","tr da Hello|Translate to Danish","extract notes|Extract key points","clean URL|Remove tracking parameters","g · gm · yt · wiki|Follow with a search",
         "Device","vol 40|Set volume","song|Identify music","awake|Stay Awake","lock|Lock screen"}
    };
    LinearLayout body;
    ScrollView scroll;
    final TextView[] tabs=new TextView[pages.length];
    int page;
    ShortcutGuide(Palette a){this.a=a;}
    String copyText(){
        StringBuilder text=new StringBuilder();
        for(int i=0;i<pages.length;i++){
            text.append(pages[i]).append("\n");
            for(String s:items[i])text.append(s.replace("|","    ")).append("\n");
            text.append("\n");
        }
        return text.toString();
    }
    void render(int index){
        page=(index+pages.length)%pages.length;
        for(int i=0;i<pages.length;i++){
            boolean active=i==page;
            tabs[i].setSelected(active);tabs[i].setTextColor(active?a.accent:a.muted);
            tabs[i].setBackground(a.bg(active?a.selected:0,12,active?a.tint(a.accent,80):0));
        }
        body.removeAllViews();LinearLayout group=null;
        for(String s:items[page]){
            int pos=s.indexOf('|');
            if(pos<0){
                TextView title=a.label(s,13,a.color(1),true);
                title.setAccessibilityHeading(true);title.setPadding(a.dp(4),a.dp(14),0,a.dp(8));
                body.addView(title);
                group=a.bar(true);group.setBackground(a.bg(a.tint(a.fg,9),15,a.edge));
                body.addView(group);continue;
            }
            if(group.getChildCount()>0)group.addView(rule(),MATCH_PARENT,1);
            LinearLayout row=a.bar(false);
            row.setMinimumHeight(a.dp(46));row.setPadding(a.dp(12),a.dp(7),a.dp(12),a.dp(7));
            TextView desc=a.label(s.substring(pos+1),14,a.fg,false);desc.setSingleLine(false);
            desc.setEllipsize(null);row.addView(desc,a.lp(0,WRAP_CONTENT,1));a.gap(row,10);
            TextView key=a.label(s.substring(0,pos),13,a.accent,true);key.setSingleLine(false);
            key.setMaxWidth(a.dp(a.narrow?112:178));key.setGravity(Gravity.CENTER);
            key.setPadding(a.dp(9),a.dp(5),a.dp(9),a.dp(5));
            key.setBackground(a.bg(a.tint(a.accent,21),8,a.tint(a.accent,65)));
            row.addView(key);group.addView(row);
        }
        scroll.scrollTo(0,0);
    }
    View rule(){View v=new View(a);v.setBackgroundColor(a.edge);return v;}
    AlertDialog show(){
        LinearLayout shell=a.bar(true),rail=a.bar(false);
        shell.setPadding(a.dp(16),a.dp(2),a.dp(16),a.dp(9));
        rail.setBackground(a.bg(a.tint(a.fg,10),14,0));rail.setPadding(a.dp(3),a.dp(3),a.dp(3),a.dp(3));
        for(int i=0;i<pages.length;i++){
            int n=i;TextView t=tabs[i]=a.label(pages[i],13,a.muted,true);t.setGravity(Gravity.CENTER);
            t.setAutoSizeTextTypeUniformWithConfiguration(10,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            Keycaps.mark(t,Keycaps.number(i),true);a.click(t,pages[i]+" shortcuts",()->render(n));rail.addView(t,a.lp(0,42,1));
        }
        shell.addView(rail);
        scroll=new ScrollView(a);Ui.scroll(a,scroll);body=a.bar(true);body.setPadding(0,a.dp(2),a.dp(5),a.dp(12));scroll.addView(body);scroll.setFocusable(false);
        shell.addView(scroll,a.lp(MATCH_PARENT,WRAP_CONTENT,1));render(0);
        AlertDialog d=a.dialog("Keyboard shortcuts").setView(shell).setNegativeButton("Copy all",(x,i)->a.copy(copyText()))
            .setPositiveButton("Done",null).create();
        Keys.bind(d,(x,k,e)->{
            if(k==KEYCODE_F1){if(Keys.first(e))d.dismiss();return true;}
            if(k==KEYCODE_DPAD_LEFT||k==KEYCODE_DPAD_RIGHT){
                if(e.getAction()==ACTION_DOWN){render(page+(k==KEYCODE_DPAD_RIGHT?1:-1));Keys.focus(tabs[page]);}
                return true;
            }
            if(Keys.vertical(k)){
                if(e.getAction()==ACTION_DOWN)scroll.scrollBy(0,(k==KEYCODE_DPAD_UP?-1:1)*a.dp(48));
                return true;
            }
            if(k==KEYCODE_MOVE_HOME||k==KEYCODE_MOVE_END){
                if(Keys.first(e))scroll.scrollTo(0,k==KEYCODE_MOVE_HOME?0:body.getHeight());
                return true;
            }
            return false;
        });
        d.show();
        d.getWindow().setLayout(Math.min(a.panelWidth,a.dp(550)),a.dp(Math.min(604,Math.min(Ui.dialogHeight(a),a.maxHeight))));
        return d;
    }
}

package io.github.intensivefootcream.aster;

import android.app.*;
import android.app.role.RoleManager;
import android.content.*;
import android.content.pm.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.content.ClipboardManager;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import static android.view.ViewGroup.LayoutParams.*;
import static io.github.intensivefootcream.aster.R.drawable.*;

public class Palette extends Activity {
    SharedPreferences prefs;
    Updates updates;
    Agenda agenda; LinearLayout horizon; Weather weatherPanel; LinearLayout sky,meter; Usage usage; Controls controls; Organizer organizer; boolean filling;
    FrameLayout host; Inline inline; Preview preview; int windowWidth;
    LinearLayout panel,tabs,foot;
    View footerRule;
    boolean roomForTitle;
    Tour tour;
    EditText query;
    TextView title,runLabel;
    ImageView clear;
    ListView list;
    Results adapter;
    int maxHeight,panelWidth,availableHeight;
    int fg,muted,edge,selected,accent,base,shade,focus,filter;
    boolean dark,narrow,scanning,refreshing;
    int homeTasks;
    String afterTasks="",taskHeader="";
    LinearLayout runButton;
    String note="";
    final Assistant companion=new Assistant(this);
    final Pictures pictures=new Pictures(this);
    final HomeKeys home=new HomeKeys(this);
    final Chat chat=new Chat(this);
    Connections.Rates rates;
    Files index;
    int generation;
    final ExecutorService pool=Executors.newFixedThreadPool(3);
    final Handler ui=new Handler(Looper.getMainLooper());
    final ArrayList<Row> rows=new ArrayList<>(),apps=new ArrayList<>(),commands=new ArrayList<>();
    final Map<String,String> links=new LinkedHashMap<>();
    final Set<String> pinned=new LinkedHashSet<>();
    final int[] hues={0xffbaa4ff,0xff65d7c6,0xff8abaff,0xffed9fc4,0xffffbf83,0xff81d6ef};
    final int[] inks={0xff6435c7,0xff087666,0xff225cb4,0xff9b3767,0xff985318,0xff0a728e};
    final String[] filters={"All","Apps","Files","Tools"};
    static class Row {
        String name,sub,action,id="",value="",prefix="";
        int icon,hue,rank;
        Runnable run,edit;
        Book.Item entry; ResolveInfo info; Files.Doc doc; int swatch;
        boolean hero;
        Row(String n,String s,String a,int icon,int hue,Runnable r){
            name=n;sub=s;action=a;this.icon=icon;this.hue=hue;run=r;
        }
        Row id(String k){id=k;return this;}
    }
    int dp(float d){return Math.round(getResources().getDisplayMetrics().density*d);}
    int color(int n){return (dark?hues:inks)[n];}
    int tint(int c,int a){return (c&0xffffff)|(a<<24);}
    LinearLayout bar(boolean vertical) {
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(vertical?LinearLayout.VERTICAL:LinearLayout.HORIZONTAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }
    LinearLayout.LayoutParams lp(int w,int h,float weight){
        return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h),weight);
    }
    GradientDrawable bg(int c,float radius,int border) {
        GradientDrawable b=new GradientDrawable(); b.setColor(c);b.setCornerRadius(dp(radius));
        if(border!=0)b.setStroke(Math.max(1,dp(.8f)),border); return b;
    }
    TextView label(String t,float size,int c,boolean bold){
        TextView v=new TextView(this);v.setText(t);v.setTextColor(c);v.setTextSize(size);
        v.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",Typeface.NORMAL));
        v.setGravity(Gravity.CENTER_VERTICAL);v.setIncludeFontPadding(false);
        v.setSingleLine(true);v.setEllipsize(TextUtils.TruncateAt.END);return v;
    }
    ImageView glyph(int id,int c,int pad){
        ImageView v=new ImageView(this);v.setImageResource(id);if(c!=0)v.setColorFilter(c);
        int p=dp(pad);v.setPadding(p,p,p,p);return v;
    }
    void click(View v,String hint,Runnable r){
        v.setContentDescription(hint);v.setTooltipText(hint);v.setOnClickListener(x->r.run());
        Keys.ring(this,v);
    }
    void gap(LinearLayout l,int n){l.addView(new View(this),lp(n,n,0));}
    View rule(){View v=new View(this);v.setBackgroundColor(edge);panel.addView(v,MATCH_PARENT,1);return v;}
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        prefs=getSharedPreferences("aster",MODE_PRIVATE);
        boolean welcome=Tour.first(this);
        usage=new Usage(this);updates=new Updates(this);controls=new Controls(this);weatherPanel=new Weather(this);organizer=new Organizer(this);agenda=new Agenda(this);
        pinned.addAll(prefs.getStringSet("pinned",Collections.emptySet()));
        colors();
        init(b);
        if(welcome)panel.post(()->{
            if(!isFinishing()&&!isDestroyed()&&tour==null&&Tour.first(this)&&raw().isEmpty()){
                Tour intro=new Tour(this);
                if(b!=null&&b.containsKey("tourPage")){intro.page=b.getInt("tourPage");intro.draw();}
            }
        });
    }
    void colors(){
        int mode=prefs.getInt("mode",1);
        dark=mode==1 || mode==2 || mode==0 && (getResources().getConfiguration().uiMode&48)==32;
        base=mode==2?Color.BLACK:dark?0xff191923:0xfffdfdff;
        shade=mode==2?Color.BLACK:dark?0xff29243e:0xfff1eeff;
        fg=dark?0xfff6f5ff:0xff201c32;muted=dark?0xffbbb9ce:0xff59546b;
        accent=color(0);edge=tint(fg,dark?29:32); selected=dark?0xff353251:0xffeae5ff;
    }
    final SharedPreferences.OnSharedPreferenceChangeListener observer=(store,key)->{
        if(Usage.STAMP.equals(key)){panel.post(this::resize);return;}
        if("url".equals(key)||"key".equals(key)||"plan".equals(key)||"model".equals(key)||"webProvider".equals(key)){
            if(chat.page!=null)chat.page.close();
            chat.reset();agenda.brief.cancel();agenda.brief.clear();
        }else if("tile".equals(key)){if(inSettings()&&this.preferences.page==8)redraw();}
        else if("rates".equals(key)||"ecbChecked".equals(key)){
            try{
                if(store.contains("rates"))rates=new Connections.Rates(store.getString("rates",""));
                note="";update();if(inSettings()&&this.preferences.page==3)redraw();
            }catch(Exception ignored){}
        }
    };
    void init(Bundle b){
        prefs.registerOnSharedPreferenceChangeListener(observer);
        try { rates=new Connections.Rates(prefs.contains("rates")?prefs.getString("rates",""):Connections.read(getResources().openRawResource(R.raw.ecb))); }
        catch(Exception ignored){}
        setup(); loadApps(); scan(); incoming(getIntent());
        if(rates!=null&&prefs.getString("ecbDate","").compareTo(rates.date)<0)prefs.edit().putString("ecbDate",rates.date).apply();
        RatesJob.schedule(this,prefs);
        if(b!=null && b.containsKey("prefsPage"))panel.post(()->settings(b.getInt("prefsPage")));
        else updates.onOpen();
    }
    void setup(){
        setFinishOnTouchOutside(true);
        panel=bar(true);
        GradientDrawable shape=bg(base,23,edge);
        shape.setColors(new int[]{shade,base,base,base});panel.setBackground(shape);panel.setClipToOutline(true);
        LinearLayout top=bar(false);top.setPadding(dp(16),dp(4),dp(6),dp(4));
        ImageView logo=glyph(aster,0,0);top.addView(logo,lp(40,40,0));gap(top,12);
        query=new EditText(this);
        Ui.cursor(this,query);query.setBackground(null);query.setTextColor(fg);query.setHintTextColor(muted);query.setTextSize(20);
        query.setSingleLine(true);query.setContentDescription("Search Aster");query.setPadding(0,0,0,0);
        query.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS|InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        query.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));
        query.setImeOptions(EditorInfo.IME_ACTION_GO|EditorInfo.IME_FLAG_NO_EXTRACT_UI|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        query.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        query.setFilters(new InputFilter[]{new InputFilter.LengthFilter(60000)});
        query.setOnEditorActionListener((v,a,e)->{if(e==null || e.getAction()==KeyEvent.ACTION_DOWN)activate();return true;});
        top.addView(query,lp(0,58,1));clear=glyph(cross,muted,13);click(clear,"Clear",()->set(""));top.addView(clear,lp(46,46,0));
        ImageView options=glyph(sliders,muted,12);click(options,"Settings  •  Ctrl+,",this::settings);top.addView(options,lp(48,48,0));
        panel.addView(top,lp(MATCH_PARENT,74,0));
        tabs=bar(false);tabs.setPadding(dp(14),0,dp(14),0);panel.addView(tabs,lp(MATCH_PARENT,48,0));
        gap(panel,6);rule();
        horizon=bar(true);panel.addView(horizon,lp(MATCH_PARENT,WRAP_CONTENT,0));
        sky=bar(true);sky.setPadding(dp(14),dp(10),dp(14),0);panel.addView(sky,lp(MATCH_PARENT,WRAP_CONTENT,0));
        meter=bar(true);meter.setPadding(dp(14),dp(10),dp(14),0);panel.addView(meter,lp(MATCH_PARENT,WRAP_CONTENT,0));
        title=label("",11.5f,muted,true);title.setAccessibilityHeading(true);title.setLetterSpacing(.09f);title.setPadding(dp(21),0,dp(14),0);
        panel.addView(title,lp(MATCH_PARENT,37,0));
        list=new ListView(this);list.setDivider(null);list.setSelector(new ColorDrawable(0));list.setVerticalScrollBarEnabled(true);
        list.setScrollBarStyle(View.SCROLLBARS_INSIDE_OVERLAY);list.setScrollBarSize(dp(3));
        list.setVerticalScrollbarThumbDrawable(bg(tint(muted,130),2,0));
        list.setVerticalFadingEdgeEnabled(true);list.setFadingEdgeLength(dp(9));
        list.setPadding(dp(14),0,dp(14),dp(10));list.setClipToPadding(true);
        list.setFocusable(false);list.setAdapter(adapter=new Results());list.setOnItemClickListener((p,v,i,id)->{focus=i;rows.get(i).run.run();});
        list.setOnItemLongClickListener((p,v,i,id)->{focus=i;actions();return true;});
        panel.addView(list,lp(MATCH_PARENT,0,1));footerRule=rule();
        foot=bar(false);foot.setPadding(dp(14),dp(6),dp(14),dp(10));foot.setBackgroundColor(tint(fg,5));
        panel.addView(foot,lp(MATCH_PARENT,64,0));host=new FrameLayout(this);host.addView(panel,MATCH_PARENT,MATCH_PARENT);setContentView(host);
        resize();
        query.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(Editable s){
                if(!filling&&s.length()>1&&s.charAt(s.length()-1)==' '&&aiSpace(s.toString().substring(0,s.length()-1))){
                    openAlias();return;
                }
                if(preview!=null)preview.close();organizer.undo=null;focus=0;update();list.setSelection(0);}
        });
        // Preserve the full list when a physical keyboard is present. A tap can still open the IME.
        keyboardMode();
        query.setOnClickListener(v->{
            if(!query.getShowSoftInputOnFocus()){
                query.setShowSoftInputOnFocus(true);
                getSystemService(InputMethodManager.class).showSoftInput(query,InputMethodManager.SHOW_IMPLICIT);
            }
        });
        query.requestFocus();
        panel.getViewTreeObserver().addOnGlobalLayoutListener(()->{
            Rect frame=new Rect();
            panel.getWindowVisibleDisplayFrame(frame);
            int next=frame.height();
            if(next>0 && Math.abs(next-availableHeight)>dp(3)){
                availableHeight=next;
                panel.post(this::resize);
            }
        });
    }
    void keyboardMode(){
        Configuration c=getResources().getConfiguration();
        boolean hardware=c.keyboard==Configuration.KEYBOARD_QWERTY &&
            c.hardKeyboardHidden!=Configuration.HARDKEYBOARDHIDDEN_YES;
        query.setShowSoftInputOnFocus(!hardware);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|
            (hardware?WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN:
                      WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE));
    }
    void resize(){
        Configuration c=getResources().getConfiguration();
        int w=c.screenWidthDp,h=c.screenHeightDp;
        if(Build.VERSION.SDK_INT>=30){
            Rect r=getWindowManager().getCurrentWindowMetrics().getBounds();
            float d=getResources().getDisplayMetrics().density;w=Math.round(r.width()/d);h=Math.round(r.height()/d);
        }
        if(availableHeight>0) h=Math.min(h,Math.round(availableHeight/getResources().getDisplayMetrics().density));
        windowWidth=dp(w);
        int width=Math.min(606,w-(w<460?20:44));
        // Keep a split preview's shortcut hints within the actual results column.
        int column=preview!=null&&w>=770?Math.min(width,Math.round((w-26)*.56f)):width;
        narrow=column<510||c.fontScale>1.18f;
        int height=Math.max(210,Math.min(usage.visible()?840:agenda.home()?716:574,h-56));
        if(h<340)height=Math.max(200,h-20);
        roomForTitle=h>=340;
        panel.getChildAt(0).getLayoutParams().height=dp(h<340?58:70);
        foot.getLayoutParams().height=dp(h<340?52:64);
        foot.setPadding(dp(width<390?10:14),dp(h<340?2:6),dp(width<390?10:14),dp(h<340?2:10));
        tabs.setVisibility(h<280?View.GONE:View.VISIBLE);
        panelWidth=dp(Math.max(210,width));maxHeight=height;
        if(pictures.active!=null)pictures.active.resize();
        WindowManager.LayoutParams attr=getWindow().getAttributes();
        attr.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;
        attr.y=dp(Math.max(6,(h-height)/3));
        if(c.keyboard==Configuration.KEYBOARD_NOKEYS)attr.y=Math.min(attr.y,dp(36));
        getWindow().setAttributes(attr);
        query.setTextSize(narrow?17:20);
        foot.removeAllViews();
        boolean tiny=width<340||c.fontScale>1.3f;
        LinearLayout help=Ui.shortcut(this,narrow?"":"Keys","F1");
        click(help,"Keyboard shortcuts",this::help);foot.addView(help,lp(WRAP_CONTENT,44,0));
        if(!narrow&&column>=560){
            gap(foot,12);foot.addView(label("↑ ↓  Move",12,muted,false));
        }
        foot.addView(new View(this),lp(0,1,1));
        if(!tiny){
            LinearLayout chatKey=Ui.shortcut(this,"Chat",narrow?"":"Ctrl J");
            click(chatKey,"Open chat  •  Ctrl+J",()->chat.open("",false));
            foot.addView(chatKey,lp(WRAP_CONTENT,44,0));gap(foot,narrow?10:13);
        }
        LinearLayout actions=Ui.shortcut(this,"Actions",narrow?"":"Ctrl K");click(actions,"Actions",this::actions);
        foot.addView(actions,lp(WRAP_CONTENT,44,0));gap(foot,narrow?9:14);
        LinearLayout go=runButton=bar(false);go.setPadding(dp(13),0,dp(10),0);go.setBackground(bg(accent,11,0));
        runLabel=label("Open",14,dark?0xff211934:Color.WHITE,true);runLabel.setMaxWidth(dp(narrow?78:110));go.addView(runLabel);gap(go,8);
        go.addView(glyph(arrow,runLabel.getCurrentTextColor(),0),lp(17,17,0));click(go,"Run selected action",this::activate);
        foot.addView(go,lp(WRAP_CONTENT,44,0));drawTabs();update();
    }
    @Override public void onConfigurationChanged(Configuration c){super.onConfigurationChanged(c);availableHeight=0;keyboardMode();panel.post(this::resize);redraw();}
    void drawTabs(){
        tabs.removeAllViews();
        for(int i=0;i<4;i++){
            int f=i;boolean on=i==filter;
            TextView t=label(filters[i],14,on?accent:muted,true);t.setGravity(Gravity.CENTER);t.setSelected(on);
            t.setAutoSizeTextTypeUniformWithConfiguration(11,14,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            t.setBackground(bg(on?tint(accent,dark?38:27):0,17,on?tint(accent,70):0));
            click(t,filters[i]+"  •  Ctrl+"+(i+1),()->choose(f));
            tabs.addView(t,lp(narrow?0:i==0?56:70,38,narrow?1:0));gap(tabs,4);
        }
        if(!narrow) {
            TextView t=label("Calendar    Ctrl G",13,accent,true);t.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
            click(t,"Open calendar",agenda::open);
            tabs.addView(t,lp(0,44,1));gap(tabs,7);
        }else{
            ImageView cal=glyph(calendar,accent,10);click(cal,"Calendar",agenda::open);tabs.addView(cal,lp(42,44,0));
        }
        query.setHint(new String[]{narrow?"Search or calculate…":"Search apps, files, events and more…","Search apps…","Search by filename…","Find a tool…"}[filter]);
    }
    void choose(int f){if(preview!=null)preview.close();filter=f;focus=0;drawTabs();update();list.setSelection(0);query.requestFocus();}
    boolean aiSpace(String word){
        return (filter==0||filter==3)&&inline==null&&query.hasFocus()&&!word.isEmpty()&&
            (word.equalsIgnoreCase("ai")||word.equalsIgnoreCase(prefs.getString("alias:tool:Ask AI","")));
    }
    void openAlias(){
        set(chat.direct()?"":"ai");chat.open("",false);
    }
    void set(String s){
        filling=true;
        try{choose(0);query.setText(s);query.setSelection(query.length());query.requestFocus();}finally{filling=false;}
    }
    String raw(){return query.getText().toString();}
    void incoming(Intent it){
        String action=it.getAction();
        if((Intent.ACTION_MAIN.equals(action)||Intent.ACTION_ASSIST.equals(action))&&Snapshot.pending!=null){
            pictures.ticket=Snapshot.ticket;panel.post(pictures::resume);
        }
        if("aster.SNAPSHOT".equals(action)){
            String token=it.getStringExtra("ticket");
            if(token!=null&&!token.isEmpty()&&token.equals(Snapshot.ticket)){
                pictures.ticket=token;panel.post(pictures::resume);
            }else toast("No pending screenshot");
            return;
        }
        if("aster.TASK".equals(action)){
            organizer.book.read();set("tasks");
            for(Book.Item i:organizer.book.items)if(i.task&&i.id.equals(it.getStringExtra("task"))){organizer.edit(i,i);break;}
            return;
        }
        CharSequence t=null;
        if(Intent.ACTION_SEND.equals(action)){
            t=it.getCharSequenceExtra(Intent.EXTRA_TEXT);
            Object stream=it.getParcelableExtra(Intent.EXTRA_STREAM);
            if(stream instanceof Uri&&it.getType()!=null&&it.getType().startsWith("image/")){
                Uri uri=(Uri)stream;
                if("content".equals(uri.getScheme())&&checkUriPermission(uri,android.os.Process.myPid(),android.os.Process.myUid(),Intent.FLAG_GRANT_READ_URI_PERMISSION)==PackageManager.PERMISSION_GRANTED)
                    pictures.open(uri);
                else toast("Share a readable image or use the image picker");
                return;
            }
            if(stream instanceof Uri&&"text/plain".equals(it.getType())){
                Uri uri=(Uri)stream;
                if("content".equals(uri.getScheme())&&checkUriPermission(uri,android.os.Process.myPid(),android.os.Process.myUid(),Intent.FLAG_GRANT_READ_URI_PERMISSION)==PackageManager.PERMISSION_GRANTED){
                    organizer.importText(uri);return;
                }
            }
        }
        if(Intent.ACTION_PROCESS_TEXT.equals(action))t=it.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT);
        String s=t==null?"":t.toString();
        if((Intent.ACTION_SEND.equals(action)||Intent.ACTION_PROCESS_TEXT.equals(action))&&usage.offerShared(s)){
            it.removeExtra(Intent.EXTRA_TEXT);it.removeExtra(Intent.EXTRA_PROCESS_TEXT);it.setClipData(null);
            return;
        }
        set(s.isEmpty()||Engine.web(s.trim())?s.trim():"count "+s);
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);if(inline!=null)inline.close();if(inSettings())preferences.dismiss();setIntent(i);incoming(i);if(tour!=null&&!Intent.ACTION_MAIN.equals(i.getAction()))tour.dialog.dismiss();else if(tour==null&&Tour.first(this))new Tour(this);}
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);
        if(focused&&pictures!=null&&!pictures.ticket.isEmpty())ui.post(pictures::resume);
    }
    @Override public void onDestroy(){if(usage!=null&&usage.shared!=null)usage.shared.dismiss();if(usage!=null&&usage.dashboard!=null)usage.dashboard.dismiss();if(pictures.active!=null)pictures.active.dismiss();if(tour!=null)tour.dialog.dismiss();agenda.stop();agenda.brief.cancel();if(preview!=null)preview.detach();if(inline!=null)inline.close();organizer.cloud.generation++;chat.reset();prefs.unregisterOnSharedPreferenceChangeListener(observer);if(inSettings())preferences.dismiss();pool.shutdownNow();ui.removeCallbacksAndMessages(null);super.onDestroy();}
    @Override public void onBackPressed(){if(preview!=null)preview.close();else if(inline!=null)inline.close();else super.onBackPressed();}
    @Override public boolean dispatchKeyEvent(KeyEvent e){
        if(e.getAction()!=KeyEvent.ACTION_DOWN)return super.dispatchKeyEvent(e);
        int k=e.getKeyCode();
        if((e.isAltPressed()||Keys.command(e))&&Keycaps.press(preview!=null?preview.pane:inline!=null?inline.root:null,e))return true;
        if(inline!=null){
            if(k==KeyEvent.KEYCODE_ESCAPE){if(Keys.first(e))inline.close();return true;}
            if(k==KeyEvent.KEYCODE_F1){if(Keys.first(e))help();return true;}
            if(k==KeyEvent.KEYCODE_F6&&inline.web!=null){
                if(inline.web.hasFocus())Keys.step(Keys.order(inline.bar),null,false);
                else inline.web.requestFocus();
                return true;
            }
            if(inline.web==null||!inline.web.hasFocus()){
                if(k==KeyEvent.KEYCODE_TAB){Keys.step(Keys.order(inline.root),getCurrentFocus(),e.isShiftPressed());return true;}
                if(Keys.click(getCurrentFocus(),k,e))return true;
            }
            if(chat.page!=null&&chat.shortcut(k,e))return true;
            // A newly restored composer may have focus before its first layout pass.
            if(chat.input!=null&&chat.input.hasFocus()&&chat.handleEnter(k,e))return true;
            if(chat.page!=null&&e.isCtrlPressed()&&k==KeyEvent.KEYCODE_N){if(e.getRepeatCount()==0)chat.newChat();return true;}
            return super.dispatchKeyEvent(e);
        }
        View current=getCurrentFocus();
        if(k==KeyEvent.KEYCODE_F1){if(Keys.first(e))help();return true;}
        if(k==KeyEvent.KEYCODE_F6||preview!=null&&k==KeyEvent.KEYCODE_TAB){
            ArrayList<View> controls=preview!=null?Keys.order(preview.pane):Keys.order(horizon,sky,meter,panel.getChildAt(0),tabs,foot);
            if(preview==null){controls.remove(query);controls.add(0,query);}
            Keys.step(controls,current,e.isShiftPressed());return true;
        }
        if(home.move(current,k,e))return true;
        if(current!=null&&current!=query&&current!=list){
            if(k==KeyEvent.KEYCODE_ESCAPE){if(preview!=null)preview.close();else Keys.focus(query);return true;}
            if(Keys.click(current,k,e))return true;
            if(home.active()&&(k==KeyEvent.KEYCODE_F2||Keys.command(e)&&(Keys.enter(k)||k==KeyEvent.KEYCODE_K||k==KeyEvent.KEYCODE_P))){
                if(Keys.first(e))current.performClick();
                return true;
            }
            if(k==KeyEvent.KEYCODE_TAB&&!e.isCtrlPressed()||Keys.vertical(k)&&preview==null){
                Keys.step(Keys.order(horizon,sky,meter,panel.getChildAt(0),tabs,foot),current,k==KeyEvent.KEYCODE_DPAD_UP||e.isShiftPressed());return true;
            }
            if(e.isPrintingKey()&&!e.isCtrlPressed()&&!e.isAltPressed()&&!e.isMetaPressed()){
                if(preview!=null)preview.close();
                query.requestFocus();
            }
        }
        if(k==KeyEvent.KEYCODE_SPACE&&e.hasNoModifiers()&&query.getSelectionStart()==query.length()&&aiSpace(raw())){
            if(e.getRepeatCount()==0)openAlias();return true;
        }
        if(Keys.command(e)) {
            if(e.getRepeatCount()>0&&(Keys.enter(k)||k==KeyEvent.KEYCODE_K||k==KeyEvent.KEYCODE_P||k==KeyEvent.KEYCODE_Z))return true;
            if(k>=KeyEvent.KEYCODE_1 && k<=KeyEvent.KEYCODE_4){choose(k-KeyEvent.KEYCODE_1);return true;}
            switch(k){
                case KeyEvent.KEYCODE_M: if(Keys.first(e))companion.voice();return true;
                case KeyEvent.KEYCODE_S: if(e.isShiftPressed()){if(Keys.first(e))companion.capture(false,false);return true;}break;
                case KeyEvent.KEYCODE_T: if(Keys.first(e))set("tasks ");return true;
                case KeyEvent.KEYCODE_N: if(Keys.first(e))set("notes ");return true;
                case KeyEvent.KEYCODE_B: if(Keys.first(e))agenda.brief.review();return true;
                case KeyEvent.KEYCODE_W: if(Keys.first(e))weatherPanel.show();return true;
                case KeyEvent.KEYCODE_E: if(Keys.first(e))agenda.create("");return true;
                case KeyEvent.KEYCODE_Z: if(organizer.undo!=null&&!e.isShiftPressed()){organizer.undoToggle();return true;}break;
                case KeyEvent.KEYCODE_G: if(e.getRepeatCount()==0)agenda.open();return true;
                case KeyEvent.KEYCODE_J: if(e.getRepeatCount()==0)chat.open("",false);return true;
                case KeyEvent.KEYCODE_V: if(e.isShiftPressed()){set("clip");return true;} break;
                case KeyEvent.KEYCODE_L: if(preview!=null)preview.close();query.requestFocus();query.selectAll();return true;
                case KeyEvent.KEYCODE_K: actions();return true;
                case KeyEvent.KEYCODE_ENTER:case KeyEvent.KEYCODE_NUMPAD_ENTER:
                    if(e.getRepeatCount()==0){
                        if(preview!=null)preview.close();
                        else if(!rows.isEmpty()&&rows.get(focus).edit!=null)rows.get(focus).edit.run();
                        else if(!rows.isEmpty()&&rows.get(focus).entry!=null)rows.get(focus).run.run();
                        else if(!rows.isEmpty()&&rows.get(focus).doc!=null)Preview.show(this,rows.get(focus).doc);
                    }
                    return true;
                case KeyEvent.KEYCODE_COMMA: settings();return true;
                case KeyEvent.KEYCODE_P: if(!rows.isEmpty())pinRow(rows.get(focus));return true;
            }
        }
        switch(k){
            case KeyEvent.KEYCODE_F2:
                if(Keys.first(e)&&!rows.isEmpty()){
                    Row r=rows.get(focus);
                    if(r.edit!=null)r.edit.run();else if(r.entry!=null)r.run.run();
                }return true;
            case KeyEvent.KEYCODE_TAB:choose((filter+(e.isShiftPressed()?3:1))%4);return true;
            case KeyEvent.KEYCODE_ESCAPE:
                if(!Keys.first(e))return true;
                if(preview!=null)preview.close();else if(!raw().isEmpty()||filter!=0)set("");else finish();return true;
            case KeyEvent.KEYCODE_PAGE_UP:case KeyEvent.KEYCODE_PAGE_DOWN:
                if(preview!=null){preview.scroll.smoothScrollBy(0,(k==KeyEvent.KEYCODE_PAGE_UP?-1:1)*preview.scroll.getHeight()*4/5);return true;}
                if(!rows.isEmpty()){
                    int jump=Math.max(1,list.getChildCount()-1);
                    selectRow(focus+(k==KeyEvent.KEYCODE_PAGE_UP?-jump:jump));
                }return true;
            case KeyEvent.KEYCODE_DPAD_DOWN:case KeyEvent.KEYCODE_DPAD_UP:
                if(rows.size()>0) {
                    focus=(focus+(k==KeyEvent.KEYCODE_DPAD_DOWN?1:rows.size()-1))%rows.size();
                    if(preview!=null){
                        if(rows.get(focus).doc!=null)Preview.show(this,rows.get(focus).doc);
                        else preview.close();
                    }
                    adapter.notifyDataSetChanged();footer();
                    if(focus<=list.getFirstVisiblePosition()||focus>=list.getLastVisiblePosition())list.setSelection(focus);
                } return true;
            case KeyEvent.KEYCODE_DPAD_CENTER:case KeyEvent.KEYCODE_ENTER:case KeyEvent.KEYCODE_NUMPAD_ENTER:
                if(Keys.first(e)){if(preview!=null)openDoc(preview.doc,false);else activate();}return true;
        }
        return super.dispatchKeyEvent(e);
    }
    void selectRow(int index){
        focus=Math.max(0,Math.min(index,rows.size()-1));
        footer();adapter.notifyDataSetChanged();
        if(focus<=list.getFirstVisiblePosition()||focus>=list.getLastVisiblePosition())list.setSelection(focus);
    }
    void activate(){
        if(home.current()!=null){home.current().performClick();return;}
        if(focus<0||focus>=rows.size())return;
        Row r=rows.get(focus);
        if(r.entry!=null&&r.entry.task){organizer.toggle(r.entry);return;}
        r.run.run();
    }
    void footer(){
        if(focus<0||focus>=rows.size())focus=0;
        if(homeTasks>0){
            String heading=focus>=homeTasks?afterTasks:taskHeader;
            if(focus<homeTasks&&!narrow&&!home.active())heading+="   ·   Enter to complete";
            title.setText(heading.toUpperCase(Locale.ROOT));
        }
        boolean waiting=!home.active()&&(rows.isEmpty()||"Wait".equals(rows.get(focus).action));
        String label=home.active()?home.action():waiting?"Searching…":rows.get(focus).action;
        runLabel.setText(label);runButton.setContentDescription(label+" · Enter");
        runButton.setEnabled(!waiting);runButton.setAlpha(waiting?.55f:1f);
    }
    final class Results extends BaseAdapter {
        public int getCount(){return rows.size();}
        public Row getItem(int i){return rows.get(i);}
        public long getItemId(int i){return i;}
        public View getView(int i,View old,ViewGroup parent){
            Row r=getItem(i);boolean on=i==focus&&!home.active();
            LinearLayout line=bar(false);int inset=prefs.getBoolean("dense",false)?4:7;
            line.setPadding(dp(11),dp(inset),dp(9),dp(inset));line.setMinimumHeight(dp(r.hero?83:inset==4?49:58));
            line.setBackground(bg(on?selected:0,13,on?tint(accent,138):0));
            int c=color(r.hue);
            ImageView icon;
            if(r.swatch!=0){icon=new ImageView(Palette.this);icon.setBackground(bg(r.swatch,11,edge));}else if(r.info!=null){
                icon=new ImageView(Palette.this);icon.setImageDrawable(r.info.loadIcon(getPackageManager()));
            }else{
                icon=glyph(r.icon,c,8);icon.setBackground(bg(tint(c,dark?33:26),11,0));
            }
            if("Wait".equals(r.action)){
                ProgressBar p=new ProgressBar(Palette.this);Ui.loading(Palette.this,p);
                p.setPadding(dp(7),dp(7),dp(7),dp(7));
                line.addView(p,lp(37,37,0));gap(line,13);
            }else if(r.entry!=null&&r.entry.task){
                CheckBox mark=new CheckBox(Palette.this);mark.setChecked(r.entry.done);mark.setFocusable(false);
                mark.setButtonTintList(android.content.res.ColorStateList.valueOf(color(1)));
                mark.setContentDescription((r.entry.done?"Reopen ":"Complete ")+r.name);
                mark.setOnClickListener(v->{mark.setChecked(r.entry.done);organizer.toggle(r.entry);});
                line.addView(mark,lp(44,44,0));gap(line,6);
            }else{line.addView(icon,lp(37,37,0));gap(line,13);}
            LinearLayout text=bar(true);
            TextView top=label(r.name,r.hero?(narrow?19:24):16,r.hero?c:fg,true);
            if(r.hero||r.entry!=null||r.doc!=null){top.setSingleLine(false);top.setMaxLines(2);}
            if(!r.hero&&!raw().isEmpty()){
                String term=raw().trim();
                if(r.doc!=null||r.entry!=null||r.info!=null){
                    String command=Command.key(term);
                    if(Command.names.containsKey(command)&&!Command.tail(term).isEmpty())term=Command.tail(term).trim();
                }
                if(term.length()>1&&term.length()<=80)for(int j=0;j<=r.name.length()-term.length();j++){
                    if(!r.name.regionMatches(true,j,term,0,term.length()))continue;
                    SpannableString match=new SpannableString(r.name);
                    match.setSpan(new android.text.style.ForegroundColorSpan(color(1)),j,j+term.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    top.setText(match);break;
                }
            }
            if(r.entry!=null&&r.entry.done){top.setPaintFlags(top.getPaintFlags()|Paint.STRIKE_THRU_TEXT_FLAG);top.setTextColor(muted);}
            text.addView(top,lp(MATCH_PARENT,WRAP_CONTENT,0));
            if(!r.sub.isEmpty()){
                gap(text,3);TextView subtitle=label(r.sub,12.5f,muted,false);
                if(r.doc!=null)subtitle.setEllipsize(TextUtils.TruncateAt.MIDDLE);
                else if(narrow&&!prefs.getBoolean("dense",false)){subtitle.setSingleLine(false);subtitle.setMaxLines(2);}
                text.addView(subtitle);
            }
            line.addView(text,lp(0,WRAP_CONTENT,1));gap(line,6);
            String alias=prefs.getString("alias:"+r.id,"");
            if(!alias.isEmpty()&&!narrow){
                TextView badge=label("  "+alias+"  ",12,accent,true);
                badge.setBackground(bg(tint(accent,30),7,0));line.addView(badge,lp(WRAP_CONTENT,24,0));gap(line,7);
            }
            if(r.doc!=null&&(!narrow||panelWidth>=dp(320))){
                TextView preview=label("Preview",12,accent,true);preview.setGravity(Gravity.CENTER);
                preview.setBackground(bg(tint(accent,27),10,0));click(preview,"Preview "+r.name,()->Preview.show(Palette.this,r.doc));preview.setFocusable(false);
                line.addView(preview,lp(69,42,0));gap(line,7);
            }
            if(on&&r.entry!=null&&r.entry.task&&!narrow){
                TextView pencil=label("Edit   F2",12,accent,true);pencil.setGravity(Gravity.CENTER);
                pencil.setBackground(bg(tint(accent,27),10,0));click(pencil,"Edit task",r.run);pencil.setFocusable(false);
                line.addView(pencil,lp(91,42,0));
            }else if(pinned.contains(r.id))line.addView(glyph(pin,accent,3),lp(22,22,0));
            else if(on&&!"Wait".equals(r.action))line.addView(glyph(arrow,accent,3),lp(25,25,0));
            else if(!narrow){TextView action=label(r.action,12,muted,false);line.addView(action);gap(line,6);}
            line.setSelected(on);
            if(i==homeTasks&&!afterTasks.isEmpty()&&focus<homeTasks){
                LinearLayout section=bar(true);
                TextView h=label(afterTasks.toUpperCase(Locale.ROOT),11.5f,muted,true);
                h.setAccessibilityHeading(true);h.setLetterSpacing(.09f);h.setPadding(dp(7),0,0,0);
                section.addView(h,lp(MATCH_PARENT,36,0));section.addView(line);return section;
            }
            return line;
        }
    }
    void loadApps(){
        pool.execute(()->{
            ArrayList<Row> tmp=new ArrayList<>();
            Intent main=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
            PackageManager pm=getPackageManager();
            for(ResolveInfo info:pm.queryIntentActivities(main,0)){
                if(!info.activityInfo.exported||getPackageName().equals(info.activityInfo.packageName))continue;
                ComponentName cmp=new ComponentName(info.activityInfo.packageName,info.activityInfo.name);
                Row r=new Row(info.loadLabel(pm).toString(),"Application","Open",box,0,
                        ()->launch(Intent.makeMainActivity(cmp)));
                r.id("app:"+cmp.flattenToString());r.info=info;tmp.add(r);
            }
            tmp.sort(Comparator.comparing(a->a.name,String.CASE_INSENSITIVE_ORDER));
            post(()->{apps.clear();apps.addAll(tmp);update();});
        });
    }
    void post(Runnable r){ui.post(()->{if(!isFinishing()&&!isDestroyed())r.run();});}
    Preferences preferences;
    Files.Matches matching;
    Future<?> lookup;
    String lastScope="",lastQuery="";
    boolean filePending;
    String permissionNote="";
    void scan(){scan(false);}
    void scan(boolean force){
        if(preview!=null)preview.close();
        String scope=Files.scope(this);
        if(force || !scope.equals(lastScope)) {
            if(force || Files.cache!=null && !Files.cache.scope.equals(scope))Files.invalidate();
            lastScope=scope;
        }
        int g=++generation;
        if(lookup!=null)lookup.cancel(true);
        index=null;matching=null;lastQuery="";filePending=false;
        if(!Files.allowed()&&Files.folders(this)==0){
            Files.invalidate();scanning=false;update();redraw();return;
        }
        Files data=Files.cache;
        if(data!=null&&data.scope.equals(scope)&&SystemClock.elapsedRealtime()-data.finished<300000L){
            index=data;scanning=false;update();redraw();return;
        }
        scanning=true;update();redraw();
        int epoch=Files.ticket.get();
        android.content.Context context=getApplicationContext();
        Files.scanner.execute(()->{
            if(epoch!=Files.ticket.get())return;
            try{
                Files fresh=Files.cache;
                if(fresh==null||!fresh.scope.equals(scope)||SystemClock.elapsedRealtime()-fresh.finished>=300000L)
                    fresh=new Files(context,scope,epoch);
                if(epoch!=Files.ticket.get()||!Files.scope(context).equals(scope)){
                    post(()->{if(generation==g)scan();});return;
                }
                Files.cache=fresh;Files ready=fresh;
                post(()->{if(generation==g){index=ready;scanning=false;update();redraw();}});
            }catch(RuntimeException e){
                post(()->{if(generation==g){permissionNote="Scan interrupted. Check access and try again.";scanning=false;update();redraw();}});
            }
        });
    }
    void fileRows(ArrayList<Row> hits,String q,boolean only,boolean preview){
        if(index==null||q.length()>300)return;
        String token=(only?"files":"all")+"|"+q;
        if(!lastQuery.equals(token)){
            if(lookup!=null)lookup.cancel(true);
            lastQuery=token;matching=null;filePending=true;
            Files source=index;int count=only?200:25;
            lookup=pool.submit(()->{
                Files.Matches found=source.search(q,count);
                if(found!=null)post(()->{if(lastQuery.equals(token)&&source==index){filePending=false;matching=found;update();}});
            });
        }
        if(matching==null)return;
        for(Files.Doc doc:matching.result){
            Row r=new Row(doc.name,Preview.details(doc)+"  ·  "+doc.path,preview?"Preview":"Open",file,2,()->{if(preview)Preview.show(this,doc);else openDoc(doc,false);});
            r.doc=doc;r.rank=Engine.score(doc.name,q);if(r.rank>6)r.rank=4;hits.add(r);
        }
    }
    void openDoc(Files.Doc doc,boolean share){
        Intent i;
        if(share)i=new Intent(Intent.ACTION_SEND).setType(doc.type).putExtra(Intent.EXTRA_STREAM,doc.uri);
        else i=new Intent(Intent.ACTION_VIEW).setDataAndType(doc.uri,doc.type);
        i.setClipData(ClipData.newRawUri(doc.name,doc.uri));i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        launch(share?Intent.createChooser(i,"Share "+doc.name):i);
    }
    boolean systemPage(Intent... choices){
        for(Intent i:choices)try{startActivity(i);return true;}catch(RuntimeException ignored){}
        toast("This device has no matching settings page. Follow the steps shown.");return false;
    }
    void deviceAccess(){
        if(Build.VERSION.SDK_INT<30){addFolder();return;}
        systemPage(new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,Uri.parse("package:"+getPackageName())),
            new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION),new Intent(Settings.ACTION_SETTINGS));
    }
    boolean assistantHeld(){
        RoleManager rm=getSystemService(RoleManager.class);
        try{
            if(rm!=null && rm.isRoleAvailable(RoleManager.ROLE_ASSISTANT)&&rm.isRoleHeld(RoleManager.ROLE_ASSISTANT))return true;
            String value=Settings.Secure.getString(getContentResolver(),"assistant");
            return value!=null&&value.startsWith(getPackageName()+"/");
        }catch(RuntimeException e){return false;}
    }
    void assistantSettings(){
        systemPage(new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),new Intent(Settings.ACTION_SETTINGS));
    }
    void requestAssistant(){
        RoleManager rm=getSystemService(RoleManager.class);
        if(!assistantHeld()&&rm!=null&&rm.isRoleAvailable(RoleManager.ROLE_ASSISTANT)){
            try{startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_ASSISTANT),68);return;}
            catch(RuntimeException ignored){}
        }
        assistantSettings();
    }
    void addTile(){
        if(Build.VERSION.SDK_INT>=33){
            try{getSystemService(StatusBarManager.class).requestAddTileService(new ComponentName(this,Tile.class),"Aster",Icon.createWithResource(this,star),getMainExecutor(),result->{
                boolean success=result==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED||result==StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED;
                if(success)prefs.edit().putBoolean("tile",true).apply();
                toast(success?"Tile added":"Use the Quick Settings tile editor to find Aster");
            });return;}catch(RuntimeException ignored){}
        }
        toast("Open Quick Settings, tap Edit and add Aster");
    }
    void addFolder(){
        try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),42);}
        catch(Exception e){toast("No folder picker available");}
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==UsageFiles.PICK||request==UsageFiles.PICK+1){
            if(result==RESULT_OK&&data!=null)usage.files.attach(request-UsageFiles.PICK,data.getData());
            return;
        }
        if(request>=Snapshot.REQUEST&&request<=Pictures.EXPORT){pictures.result(request,result,data);return;}
        if(request==Assistant.SPEAK){if(result==RESULT_OK&&data!=null)companion.heard(data);return;}
        if(request==81){if(result==RESULT_OK)organizer.cloud.google(data);return;}
        if(request==82){if(result==RESULT_OK&&data!=null)organizer.importText(data.getData());return;}
        if(request==73){
            if(result==RESULT_OK&&data!=null){toast("Stay Awake  ·  "+data.getStringExtra("message"));finish();}
            else{
                String detail=data==null?null:data.getStringExtra("message");
                toast(detail==null||detail.trim().isEmpty()?"Stay Awake did not accept the request":detail);
            }
            return;
        }
        if(request==68){
            if(!assistantHeld()&&result!=RESULT_OK){
                dialog("Choose Aster in Android").setMessage("Open Default apps, then tap Digital assistant app → Device assistance app → Aster. Samsung may label the second item Digital assistant app.")
                    .setPositiveButton("Open default apps",(d,i)->assistantSettings()).setNegativeButton("Later",null).show();
            }
            redraw();
        }
        if(request==42){
            if(result==RESULT_OK && data!=null && data.getData()!=null){
                try{
                    getContentResolver().takePersistableUriPermission(data.getData(),Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    permissionNote="Folder added";scan(true);
                    if(!inSettings()){set("");choose(2);}
                }catch(SecurityException e){permissionNote="Access was not granted. Choose another folder.";}
            }else permissionNote="No folder added. For the storage root or Downloads, use device access.";
            redraw();toast(permissionNote);
        }
    }
    void removeFolder(Uri u){
        try{getContentResolver().releasePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);}
        catch(RuntimeException ignored){}
        permissionNote="Folder access updated";scan(true);
    }
    void redraw(){if(inSettings())preferences.refresh();}
    boolean inSettings(){return preferences!=null && preferences.isShowing();}
    void settings(){settings(0);}
    void settings(int page){
        if(preview!=null)preview.close();
        if(inSettings()){preferences.go(page);return;}
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(query.getWindowToken(),0);
        preferences=new Preferences(this,page);
        preferences.setOnDismissListener(d->{if(!inSettings()&&!isFinishing())panel.setAlpha(1f);});
        panel.setAlpha(0f);preferences.show();if(!query.getShowSoftInputOnFocus())preferences.focusPage();
    }
    void applyTheme(int mode){
        String input=raw();int destination=filter;int pos=query.getSelectionStart();
        prefs.edit().putInt("mode",mode).apply();colors();
        adapter=null;setup();panel.setAlpha(0f);set(input);choose(destination);query.setSelection(Math.max(0,Math.min(pos,query.length())));
        redraw();
    }
    @Override public void onSaveInstanceState(Bundle b){
        if(tour!=null&&tour.dialog.isShowing())b.putInt("tourPage",tour.page);
        if(inSettings())b.putInt("prefsPage",preferences.page);
        super.onSaveInstanceState(b);
    }
    @Override protected void onPause(){ui.removeCallbacks(usage.tick);agenda.stop();weatherPanel.pause();super.onPause();}
    @Override public void onRequestPermissionsResult(int code,String[] names,int[] results){
        super.onRequestPermissionsResult(code,names,results);
        if(code==85||code==86){agenda.permission(code);return;}
        if(code==83||code==84){
            if(code==83&&!weatherPanel.allowed())toast("Location off · Choose a fixed city instead");
            if(code==84&&!Reminders.enabled(this))toast("Reminders need notification access");
            redraw();update();
        }
    }
    @Override protected void onResume(){
        super.onResume();
        if(organizer!=null){organizer.book.read();Reminders.sync(this,organizer.book);}
        if(weatherPanel!=null)weatherPanel.resume();
        agenda.resume();
        if(prefs==null)return;
        usage.files.read(false);
        if(!lastScope.equals(Files.scope(this)) || (index!=null&&SystemClock.elapsedRealtime()-index.finished>=300000L))scan();
        if(RatesJob.due(prefs))refresh(false);
        update();
        redraw();
    }
    void launch(Intent i){
        try{startActivity(i);finish();}catch(Exception e){toast("No available app for this action");}
    }
    void open(String url){
        if(!Engine.web(url)){toast("Check the web address");return;}
        launch(new Intent(Intent.ACTION_VIEW,Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE));
    }
    // No listener. Only read the current external clip after an explicit foreground action.
    ArrayList<String> savedClips;
    boolean clipError;
    String clipText(){
        if(!hasWindowFocus()){toast("Bring Aster to the front first");return null;}
        try{
            ClipData data=getSystemService(ClipboardManager.class).getPrimaryClip();
            if(data==null || data.getItemCount()==0){toast("Clipboard is empty");return null;}
            PersistableBundle extras=data.getDescription().getExtras();
            if(extras!=null && extras.getBoolean("android.content.extra.IS_SENSITIVE",false)){
                toast("Aster skips clips marked sensitive");return null;
            }
            ClipData.Item first=data.getItemAt(0);
            CharSequence item=first.getText();
            if((item==null||item.length()==0)&&first.getUri()!=null&&Engine.web(first.getUri().toString()))item=first.getUri().toString();
            if(item==null || item.length()==0){toast("Copy plain text first");return null;}
            if(item.length()>59000){toast("This clip is too long. Use a smaller selection.");return null;}
            return item.toString();
        }catch(RuntimeException e){toast("Cannot read the clipboard here");return null;}
    }
    void useClipboard(String prefix){
        String value=clipText();
        if(value==null||value.trim().isEmpty()){set(prefix);return;}
        if(prefix.equals("clean ")){
            String link=Command.linkInText(value);
            if(link==null){toast("No web link found. Paste a URL after clean.");set(prefix);return;}
            value=link;
        }else if(value.length()>5000){
            toast("Select up to 5,000 characters for translation");set(prefix);return;
        }
        set(prefix+value);
    }
    void readClip(){readClip(false);}
    void readClip(boolean sendMusic){
        String v=clipText();
        if(v==null)return;
        try{
            if(sendMusic){controls.sendSong(v);return;}
            LinkedHashMap<String,Runnable> m=new LinkedHashMap<>();
            m.put("Paste into search",()->set(v));
            if(v.length()<=8000)m.put("Save to encrypted clips",()->saveClip(v));
            m.put("Count words and characters",()->set("count "+v));
            if(Command.musicLink(v)!=null)m.put("Send to SongHop",()->controls.sendSong(v));
            if(Command.linkInText(v)!=null)m.put("Clean link",()->set("clean "+Command.linkInText(v)));
            m.put("View text",()->show("Clipboard",v));
            m.put("Google Translate",()->set("translate "+v));
            m.put("AI actions",()->Extras.writing(this,v));
            m.put("Save as note",()->organizer.edit(null,Book.Item.fresh(false,v)));
            m.put("Create task",()->organizer.edit(null,Book.Item.fresh(true,v)));
            menu("Clipboard   /   "+Engine.count(v),m);
        }catch(RuntimeException e){toast("Cannot read the clipboard here");}
    }
    void loadClips(){
        if(savedClips!=null)return;
        savedClips=new ArrayList<>();
        if(!prefs.contains("clips"))return;
        try{
            org.json.JSONArray items=new org.json.JSONArray(Connections.unwrap(prefs.getString("clips",""),"aster.local.clips.v1"));
            for(int i=0;i<items.length();i++)savedClips.add(items.getString(i));
        }catch(Exception e){savedClips.clear();clipError=true;}
    }
    void writeClips(ArrayList<String> next){
        try{
            if(next.isEmpty())prefs.edit().remove("clips").apply();
            else prefs.edit().putString("clips",Connections.wrap(new org.json.JSONArray(next).toString(),"aster.local.clips.v1")).apply();
            savedClips=next;clipError=false;set("clip");
        }catch(Exception e){toast("Could not save clips securely");}
    }
    void saveClip(String value){
        loadClips();
        if(clipError){toast("Cannot open saved clips. Clear them to start again.");return;}
        ArrayList<String> next=new ArrayList<>(savedClips);
        next.remove(value);next.add(0,value);
        while(next.size()>20)next.remove(next.size()-1);
        writeClips(next);
    }
    void clipMenu(String v){
        LinkedHashMap<String,Runnable> m=new LinkedHashMap<>();
        m.put("Copy and close",()->copy(v));
        m.put("View full text",()->show("Saved clip",v));
        m.put("Paste into search",()->set(v));
        m.put("Count text",()->set("count "+v));
        if(Command.musicLink(v)!=null)m.put("Send to SongHop",()->controls.sendSong(v));
            if(Command.linkInText(v)!=null)m.put("Clean link",()->set("clean "+Command.linkInText(v)));
        m.put("Google Translate",()->set("translate "+v));
        m.put("AI actions",()->Extras.writing(this,v));
        m.put("Delete clip",()->{
            ArrayList<String> next=new ArrayList<>(savedClips);next.remove(v);writeClips(next);
        });
        menu("Saved clip",m);
    }
    void clipboardRows(String filterText){
        loadClips();
        if(filterText.isEmpty())rows.add(new Row("Use current clipboard","Read text once  ·  Paste, count, clean or save","Read",copy,1,this::readClip));
        for(String v:savedClips){
            if(!v.toLowerCase(Locale.ROOT).contains(filterText))continue;
            Row r=new Row(v,"Saved clip  ·  Ctrl K for options","Copy",copy,0,()->copy(v));
            r.value=v;r.id="saved-clip";rows.add(r);
        }
        if(rows.isEmpty())rows.add(new Row("No saved clips match","Show all clips","Reset",search,0,()->set("clip")));
        if(filterText.isEmpty()){
            if(!savedClips.isEmpty()||clipError)rows.add(new Row("Clear saved clips",clipError?"The encrypted list could not be opened":savedClips.size()+" of 20 saved locally","Clear",cross,3,()->confirm("Delete all saved clips?",()->writeClips(new ArrayList<>()))));
            rows.add(new Row("Clear system clipboard","Leaves saved clips intact","Clear",cross,4,()->confirm("Clear Android’s current clipboard?",()->{
                try{getSystemService(ClipboardManager.class).clearPrimaryClip();toast("Clipboard cleared");}
                catch(RuntimeException e){toast("Could not clear the clipboard");}
            })));
        }
    }
    void copy(String s){
        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Aster",s));
        if(Build.VERSION.SDK_INT<33)toast("Copied");finish();
    }
    Toast feedback;
    void toast(String s){
        if(feedback!=null)feedback.cancel();
        feedback=Toast.makeText(this,s,Toast.LENGTH_SHORT);feedback.show();
    }
    void tool(String name,String hint,int icon,int hue,String prefix) {
        boolean clip=prefix.equals("clean ")||prefix.equals("tr ");
        Row command=new Row(name,hint,clip?"Read":"Use",icon,hue,()->{
            if(clip)useClipboard(prefix.equals("tr ")?"translate ":prefix);else if(prefix.equals("ai "))chat.open("",false);else set(prefix);
        }).id("tool:"+name);command.prefix=prefix;commands.add(command);
    }
    void buildCommands(){
        commands.clear();
        tool("Calculator","12 x (8 + 4)   ·   15% of 240",calc,0,"= ");
        tool("Convert currency","100 EUR to DKK   ·   ECB reference rates",money,1,"fx ");
        commands.add(new Row("Search files",index==null?"f name  ·  Internal storage, SD card or folders":"f name  ·  "+index.docs.size()+" filenames  ·  pv to preview","Open",folder,2,()->{set("");choose(2);}).id("files"));
        tool("Ask AI",(chat.used()?chat.name():"Chat")+"  ·  Ctrl+J  ·  "+Providers.description(this),ai,3,"ai ");
        tool("Count text","Words and characters, including spaces",text,4,"count ");
        tool("Clean link","Read a copied URL or type clean followed by a link",link,5,"clean ");
        commands.add(new Row("Clipboard","Use current text or search saved clips  ·  Ctrl Shift V","Open",copy,1,()->set("clip")).id("clipboard"));
        tool("Convert units","10 km to miles   ·   72 f to c",money,0,"unit ");
        tool("World clock","time Istanbul   ·   time New York",clock,1,"time ");
        commands.add(new Row("AI usage","usage   ·   ChatGPT and Claude reset times","Open",ai,1,usage::menu).id("usage"));
        companion.catalog();organizer.commands();agenda.commands();Extras.commands(this);controls.menu();
        tool("Uppercase","Transform text",text,2,"upper ");
        tool("Lowercase","Transform text",text,3,"lower ");
        tool("Search the web","g for Google   ·   yt for YouTube   ·   gm for Maps",globe,5,"g ");
        commands.add(new Row("New quicklink","Search a site using your own keyword","Create",bolt,4,()->entry(false)).id("quicklink"));
        commands.add(new Row("New snippet","Save reusable text to copy","Create",copy,3,()->entry(true)).id("snippet"));
        commands.add(new Row("Refresh rates",rateInfo(),"Refresh",money,1,this::refresh).id("rates"));
        commands.add(new Row("Updates","Automatic updates  ·  "+updates.modes[updates.mode()],"Open",bolt,1,()->settings(6)).id("updates"));
        commands.add(new Row("Permissions","Storage, assistant and update access","Open",sliders,2,()->settings(8)).id("permissions"));
        commands.add(new Row("Aster settings","Theme, AI, folders and shortcuts","Open",sliders,0,this::settings).id("settings"));
        String[] names={"Wi-Fi settings","Bluetooth settings","Display settings","System settings"};
        String[] intents={Settings.ACTION_WIFI_SETTINGS,Settings.ACTION_BLUETOOTH_SETTINGS,Settings.ACTION_DISPLAY_SETTINGS,Settings.ACTION_SETTINGS};
        for(int i=0;i<names.length;i++){String action=intents[i];commands.add(new Row(names[i],"Android settings","Open",sliders,2,()->launch(new Intent(action))).id(action));}
        links.clear();
        links.put("g","https://www.google.com/search?q={q}");links.put("yt","https://www.youtube.com/results?search_query={q}");
        links.put("gm","https://www.google.com/maps/search/?api=1&query={q}");links.put("wiki","https://en.wikipedia.org/wiki/Special:Search?search={q}");
        for(String k:new TreeSet<>(prefs.getAll().keySet())){
            if(k.startsWith("link:")){
                String alias=k.substring(5),template=prefs.getString(k,"");links.put(alias,template);
                commands.add(new Row(alias,"Quicklink  ·  "+Uri.parse(template).getHost(),"Use",bolt,1,()->set(alias+" ")).id(k));
            }else if(k.startsWith("snip:")){
                String v=Utility.expand(prefs.getString(k,""),java.time.LocalDateTime.now());Row r=new Row(k.substring(5),"Text snippet","Copy",copy,3,()->copy(v)).id(k);r.value=v;commands.add(r);
            }
        }
    }
    Row output(String v,String hint,int icon,int hue){
        Row r=new Row(v,hint,"Copy",icon,hue,()->copy(v));r.hero=true;r.value=v;rows.add(r);return r;
    }
    void suggest(String hint,String sample,int icon,int hue){
        rows.add(new Row(hint,sample,"Try",icon,hue,()->set(sample)));
    }
    String rateInfo(){return rates==null?"Fetch ECB reference rates":"ECB  ·  "+rates.date+(refreshing?"  ·  Updating…":"  ·  Reference rate");}
    void conversion(Engine.Conversion c){
        if(c.result!=null)output(c.result,c.label+" conversion",money,1);
        else {
            String result=rates==null?null:c.money(rates.values);
            if(result!=null) {
                try{
                    int places=Math.max(0,Currency.getInstance(c.to).getDefaultFractionDigits());
                    java.math.BigDecimal amount=new java.math.BigDecimal(result.split(" ")[0]);
                    java.math.BigDecimal rounded=amount.setScale(places,java.math.RoundingMode.HALF_UP);
                    if(rounded.signum()!=0 || amount.signum()==0)result=rounded.toPlainString()+" "+c.to;
                }catch(RuntimeException ignored){}
                output(result,rateInfo(),money,1);
            }
            rows.add(new Row(result==null?"Rate unavailable  ·  Refresh ECB":"Refresh rates",note.isEmpty()?rateInfo():note,"Refresh",money,1,this::refresh));
        }
    }
    void refresh(){refresh(true);}
    void refresh(boolean manual){
        if(refreshing)return;
        refreshing=true;note="";update();redraw();
        pool.execute(()->{
            try{
                Connections.Rates next=RatesJob.fetch(prefs,manual);
                post(()->{
                    if(next!=null&&(rates==null||next.date.compareTo(rates.date)>=0))rates=next;
                    refreshing=false;
                    if(manual&&rates!=null)toast("ECB rates dated "+rates.date);
                    update();redraw();
                });
            }catch(Exception e){post(()->{
                refreshing=false;note="ECB unavailable. Using saved rates.";if(manual)toast(note);update();redraw();
            });}
        });
    }
    void aiRows(String prompt){
        boolean blank=prompt.isEmpty(),direct=chat.direct(),web=chat.web();
        String action=!direct&&!web?"Set up":blank?"Open":web?"Copy":chat.active==null?"Send":"Draft";
        String label=!direct&&!web?"Choose AI provider":web?(blank?"Open web chat":"Copy & open web chat"):
            blank?chat.name():chat.active!=null?"Add to draft":chat.used()?"Send to this chat":"Send to "+Providers.label(this);
        String tip=web?"Web panel  ·  Paste the copied text there":!direct?Providers.description(this):
            blank?Providers.description(this)+"  ·  Ctrl+J":Providers.description(this)+(chat.used()?"  ·  Includes recent messages":"  ·  "+(ChatPlan.active(this)?"Plan limits apply":"API charges may apply"));
        rows.add(new Row(label,tip,action,ai,3,()->chat.open(prompt,!blank)));
        if(!blank){
            if(direct&&chat.active==null)rows.add(new Row("Edit in chat","Open as a draft without sending","Edit",text,1,()->chat.open(prompt,false)));
            rows.add(new Row("Share prompt…","Choose an app in Android","Share",ai,2,()->share(prompt)));
        }
        if(direct||web)rows.add(new Row("Choose AI provider",Providers.description(this),"Change",sliders,0,this::configure));
    }
    void share(String value){
        launch(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,value),"Share text"));
    }
    void inspect(String value) {
        if(value.isEmpty()){suggest("Paste a link after clean","clean https://example.org/page?utm_source=mail&id=7",link,5);return;}
        controls.offerSong(value);
        String cleaned=Engine.clean(value);
        if(cleaned==null){suggest("Enter a full http or https link","clean https://example.org/?utm_medium=social",link,5);return;}
        output(cleaned,value.equals(cleaned)?"No known removable trackers":"Clean link  ·  Copy without trackers",link,5);
        rows.add(new Row("Review link",cleaned,"View",search,0,()->show("Clean link",cleaned)));
        rows.add(new Row("Open in browser",Uri.parse(cleaned).getHost(),"Open",globe,2,()->open(cleaned)));
    }
    void textActions(String value){
        organizer.link(value);
        rows.add(new Row("Google Translate","Review text and choose a language","Review",globe,2,()->set("translate "+value)));
        rows.add(new Row("AI actions","Summarise, rewrite, reply, extract tasks or explain","Choose",ai,3,()->Extras.writing(this,value)));
    }
    boolean tools(String input){
        int space=input.indexOf(' ');
        String cmd=(space<0?"":input.substring(0,space)).toLowerCase(Locale.ROOT);
        String rest=input.substring(space+1);
        String s=input.trim();
        if(!links.containsKey(Command.key(s))&&!prefs.contains("snip:"+Command.key(s))&&companion.handle(s))return true;
        if(s.equalsIgnoreCase("usage link")){
            rows.add(new Row("Link usage files","Codex and Claude Code   ·   Local readings","Choose",ai,1,usage.files::menu));return true;
        }
        if(s.equalsIgnoreCase("usage claude")||s.equalsIgnoreCase("usage chatgpt")){
            int index=s.equalsIgnoreCase("usage claude")?1:0;
            rows.add(new Row(Usage.NAMES[index]+" usage","Subscription dashboard","Open",ai,1,()->usage.open(index)));return true;
        }
        if(s.equalsIgnoreCase("usage")||s.equalsIgnoreCase("ai usage")){
            rows.add(new Row("AI usage","ChatGPT and Claude   ·   Subscription windows","Open",ai,1,usage::menu));return true;
        }
        if(s.equalsIgnoreCase("clip") || s.equalsIgnoreCase("clipboard") || cmd.equals("clip") || cmd.equals("clipboard")){
            clipboardRows(space<0?"":rest.trim().toLowerCase(Locale.ROOT));return true;
        }
        if(s.equalsIgnoreCase("clean")||s.equalsIgnoreCase("clean link")){
            rows.add(new Row("Clean link from clipboard","Read once and preview the cleaned URL","Read",link,5,()->useClipboard("clean ")));
            rows.add(new Row("Enter a link manually","Type or paste a URL after clean","Type",text,0,()->set("clean ")));
            return true;
        }
        if(s.equalsIgnoreCase("ai")){aiRows("");return true;}
        if(!links.containsKey(Command.key(input))&&!prefs.contains("snip:"+Command.key(input))&&(agenda.handle(input)||organizer.handle(input)))return true;
        if(Extras.handle(this,input,cmd,rest))return true;
        if(links.containsKey(cmd)){
            String pattern=links.get(cmd);
            String url=pattern.replace("{q}",Uri.encode(rest.trim()));
            rows.add(new Row("Search "+Uri.parse(url).getHost(),rest.isEmpty()?"Type your search after "+cmd:rest,"Open",globe,5,()->open(url)));return true;
        }
        switch(cmd){
            case "ai":aiRows(rest.trim());return true;
            case "clean":inspect(rest.trim());return true;
            case "count":output(Engine.count(rest),"Unicode code points  ·  Spaces included",text,4);
                if(!rest.isEmpty()){
                    String compact=rest.replaceAll("[\\s\\p{Z}]+","");
                    int n=compact.codePointCount(0,compact.length());
                    output(n+" character"+(n==1?"":"s"),"Without whitespace",text,4);
                    controls.offerSong(rest);textActions(rest);
                }
                return true;
            case "upper":case "lower":
                if(rest.isEmpty())suggest("Add text after "+cmd,cmd+" Hello world",text,2);
                else output(cmd.equals("upper")?rest.toUpperCase(Locale.ROOT):rest.toLowerCase(Locale.ROOT),"Text transform",text,3);
                return true;
            case "time":
                String time=Engine.time(rest.trim());
                if(time==null){suggest("Enter a time zone city","time Copenhagen",clock,1);suggest("World clock","time New York",clock,2);}
                else output(time,"Current local time",clock,1);
                return true;
            case "fx":case "unit":
                Engine.Conversion cv=Engine.convert(rest.trim());
                if(cv!=null)conversion(cv);
                else suggest("Enter an amount and two units",cmd.equals("fx")?"100 EUR to DKK":"10 km to miles",money,1);
                return true;
        }
        if(Engine.web(s)){inspect(s);return true;}
        boolean eq=s.startsWith("=");
        String expression=eq?s.substring(1).trim():s;
        String result=Engine.calc(expression);
        if(result!=null){output(result,"Calculator  ·  "+expression,calc,0);return true;}
        if(eq){suggest("Enter a valid expression","12 x (8 + 4)",calc,0);suggest("Calculate a percentage","15% of 240",money,1);return true;}
        Engine.Conversion conversion=Engine.convert(s);
        if(conversion!=null){conversion(conversion);return true;}
        return false;
    }
    void update(){
        if(query==null || adapter==null)return;
        String input=raw();
        clear.setVisibility(input.isEmpty()?View.GONE:View.VISIBLE);
        rows.clear();buildCommands();
        String key=Command.key(input),tail=Command.tail(input);
        boolean main=filter==0||filter==3;
        String cmd=main?Command.names.getOrDefault(key,""):"";
        if(main&&!key.isEmpty()){
            for(Row r:commands)if(key.equals(prefs.getString("alias:"+r.id,""))){
                if("files".equals(r.id))cmd="f";
                else if(r.prefix.endsWith(" ")&&input.indexOf(' ')>=0){
                    input=r.prefix+tail;
                    cmd=Command.names.getOrDefault(Command.key(input),"");
                }
                break;
            }
        }
        boolean direct=cmd.equals("f")||cmd.equals("preview")||cmd.equals("app");
        int scope=direct?(cmd.equals("app")?1:2):filter;
        final String s=direct?tail:input.trim(),q=s.toLowerCase(Locale.ROOT);
        boolean minimal=scope==0&&q.isEmpty()&&prefs.getBoolean("minimalHome",false);
        homeTasks=0;afterTasks="";
        String header="Quick actions";
        boolean active=!direct&&main&&!s.isEmpty()&&(controls.command(cmd,tail)||tools(input));
        if(active){
            if(q.matches("(?s)clip(board)?( .*|$)"))header="Clipboard";
            else if(cmd.equals("tasks")||cmd.equals("notes"))header=cmd;
            else if(cmd.equals("agenda"))header="Agenda";
            else header=rows.size()==1?"Result":"Results";
        }
        else {
            ArrayList<Row> hits=new ArrayList<>();
            if(scope==0||scope==3){
                for(Row r:commands)if(!minimal||pinned.contains(r.id))hits.add(r);
            }
            if(scope==1||scope==0&&!q.isEmpty())hits.addAll(apps);
            if(scope==0&&q.isEmpty())for(Row a:apps)if(pinned.contains(a.id))hits.add(a);
            for(Row r:hits) {
                r.rank=Engine.score(r.name,q);
                if(!q.isEmpty()&&q.equals(prefs.getString("alias:"+r.id,"")))r.rank=-1;
                if(!q.isEmpty() && r.rank==99 && r.sub.toLowerCase(Locale.ROOT).contains(q))r.rank=6;
                if(r.id.equals("tool:Ask AI") && q.equals("ai"))r.rank=0;
            }
            hits.removeIf(r->r.rank==99);
            if(scope==0&&q.length()>=2){organizer.matches(hits,q,0,0);if(agenda.enabled())agenda.hits(hits,q,8);}
            if(scope==2||scope==0&&q.length()>=2){
                fileRows(hits,q,scope==2,cmd.equals("preview"));
            }
            hits.sort(Comparator.comparingInt((Row r)->r.rank).thenComparingInt(r->pinned.contains(r.id)?0:1));
            int upcoming=scope==0&&q.isEmpty()?organizer.home():0;
            homeTasks=upcoming>0?rows.size():0;
            if(homeTasks>0&&!hits.isEmpty())afterTasks=minimal?"Pinned":"Quick actions";
            rows.addAll(hits);
            if(upcoming>0)header=taskHeader=(upcoming>homeTasks?homeTasks+" of ":"")+upcoming+" open task"+(upcoming==1?"":"s");
            else if(!q.isEmpty())header="Matches";
            else if(scope==0 && !hits.isEmpty()&&pinned.contains(hits.get(0).id)) header=minimal?"Pinned":"Pinned first";
            else if(scope!=0)header=filters[scope];
            if(scope==2){
                header=scanning?"Scanning storage…":index==null?"File search":filePending?"Searching…":matching==null?"File search":
                    (matching.total>200?"First 200 of ":"")+matching.total+(matching.total==1?" match":" matches")+(index.partial?"  ·  Partial index":"");
                if(index!=null&&matching!=null&&!matching.result.isEmpty())header=(cmd.equals("preview")?"Preview  ·  ":"Files  ·  ")+header+"  ·  Ctrl+Enter";
                if(filePending||scanning)rows.add(new Row("Searching files…","Wait for matching filenames","Wait",search,0,()->{}));
                else if(index!=null&&matching!=null&&matching.total==0&&!q.isEmpty())rows.add(new Row("No matching files","Try a shorter name or rescan storage","Edit",search,0,()->query.selectAll()));
                if(!Files.allowed()&&Build.VERSION.SDK_INT>=30)
                    rows.add(new Row("Search device storage","Internal storage and mounted SD cards","Set up",folder,1,()->settings(1)));
                rows.add(new Row("Add a folder",Files.allowed()?"Optional  ·  Add another document provider":"Only search locations you choose","Choose",folder,2,this::addFolder));
                if(index!=null)rows.add(new Row("Rescan folders","Update the filename index","Scan",search,0,()->scan(true)));
            }
            if(scope==0 && !q.isEmpty()){
                if(q.length()<1900)rows.add(new Row("Search Google",s,"Search",globe,5,()->open(links.get("g").replace("{q}",Uri.encode(s)))));
                rows.add(new Row("Ask AI",chat.web()?"Copy and open web chat":"Open as a draft in chat",chat.web()?"Copy":"Draft",ai,3,()->chat.open(s,false)));
                textActions(s);
                rows.add(new Row("Count text",Engine.count(raw()),"Use",text,4,()->set("count "+raw())));
            }
            if(!minimal&&rows.isEmpty())rows.add(new Row("No matches","Clear to see everything","Clear",search,2,()->set("")));
        }
        focus=Math.max(0,Math.min(focus,rows.size()-1));
        String anchor=home.current()==null?null:(String)home.current().getTag();
        home.reset();
        agenda.render(horizon);
        weatherPanel.render(sky);usage.render();
        // An empty home has no selected action. Restore these views on the first keystroke.
        boolean empty=minimal&&rows.isEmpty();
        int bottom=empty?(sky.getVisibility()==View.VISIBLE||meter.getVisibility()==View.VISIBLE||horizon.getVisibility()==View.VISIBLE?16:10):0;
        panel.setPadding(0,0,0,dp(bottom));
        title.setVisibility(!empty&&roomForTitle?View.VISIBLE:View.GONE);
        list.setVisibility(empty?View.GONE:View.VISIBLE);
        foot.setVisibility(empty?View.GONE:View.VISIBLE);
        footerRule.setVisibility(foot.getVisibility());
        title.setText(header.toUpperCase(Locale.ROOT));
        int target;
        // Reserve room for results on small windows. Prefer a compact forecast
        // over a clipped card or a selected task hidden below the fold.
        if(horizon.getVisibility()==View.VISIBLE||sky.getVisibility()==View.VISIBLE||meter.getVisibility()==View.VISIBLE){
            int room=dp(maxHeight)-panel.getPaddingBottom()-dp(empty?130:232);
            int need=empty?0:dp(62);
            if(cardsHeight()+need>room&&sky.getVisibility()==View.VISIBLE){
                weatherPanel.render(sky,true);
            }
            if(cardsHeight()+need>room)meter.setVisibility(View.GONE);
            if(cardsHeight()+need>room)sky.setVisibility(View.GONE);
            if(cardsHeight()+need>room)horizon.setVisibility(View.GONE);
        }
        target=rows.size()>12&&homeTasks==0?dp(maxHeight):contentHeight();
        WindowManager.LayoutParams params=getWindow().getAttributes();
        if(inline!=null)target=dp(maxHeight);
        if(preview!=null)preview.fit(params);
        else if(params.height!=target||params.width!=panelWidth||params.x!=0){
            params.width=panelWidth;params.height=target;params.x=0;getWindow().setAttributes(params);
        }
        home.bind(anchor);
        footer();adapter.notifyDataSetChanged();
    }
    // The usual long list fills the window. A short home must include the actual
    // height of the agenda and weather, including wrapping on narrow screens.
    int cardsHeight(){
        int h=0;
        for(View v:new View[]{horizon,sky,meter})if(v.getVisibility()==View.VISIBLE){
            v.measure(View.MeasureSpec.makeMeasureSpec(panelWidth,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
            h+=v.getMeasuredHeight();
        }
        return h;
    }
    int contentHeight(){
        int width=View.MeasureSpec.makeMeasureSpec(panelWidth,View.MeasureSpec.EXACTLY);
        int free=View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED);
        int height=0;
        for(int i=0;i<panel.getChildCount();i++){
            View child=panel.getChildAt(i);
            if(child==list||child.getVisibility()==View.GONE)continue;
            int fixed=child.getLayoutParams().height;
            if(fixed>=0)height+=fixed;
            else{child.measure(width,free);height+=child.getMeasuredHeight();}
        }
        if(rows.isEmpty())height+=panel.getPaddingBottom();
        else{
            height+=list.getPaddingBottom();
            int rowWidth=View.MeasureSpec.makeMeasureSpec(panelWidth-list.getPaddingLeft()-list.getPaddingRight(),View.MeasureSpec.EXACTLY);
            for(int i=0;i<rows.size()&&height<dp(maxHeight);i++){
                View row=adapter.getView(i,null,list);
                row.measure(rowWidth,free);
                int next=height+row.getMeasuredHeight();
                // Keep the second heading with its first action. Scrolling still reaches both.
                if(i==homeTasks&&!afterTasks.isEmpty()&&next>dp(maxHeight)&&height>=dp(maxHeight-95))
                    return height;
                // Avoid ending a short list on half a row. A scrollbar signals more.
                if(next>dp(maxHeight)&&i>0&&height>dp(maxHeight-56))break;
                height=next;
            }
        }
        return Math.min(dp(maxHeight),height);
    }
    void pinRow(Row r){
        if(r.id.equals("saved-clip")){clipMenu(r.value);return;}
        if(r.id.isEmpty()){toast("Pin an app or a tool from the list");return;}
        if(!pinned.remove(r.id))pinned.add(r.id);
        prefs.edit().putStringSet("pinned",new HashSet<>(pinned)).apply();focus=0;update();list.setSelection(0);
    }
    void actions(){
        if(rows.isEmpty())return;
        Row r=rows.get(focus);
        if(r.id.equals("saved-clip")){clipMenu(r.value);return;}
        LinkedHashMap<String,Runnable> menu=new LinkedHashMap<>();
        if(r.entry!=null&&r.entry.task){
            menu.put(r.action+"    ↵",()->organizer.toggle(r.entry));
            menu.put("Edit task    Ctrl+Enter",r.run);
        }else menu.put(r.action+"    ↵",r.run);
        if(r.edit!=null)menu.put("Edit before saving    Ctrl+Enter",r.edit);
        if(r.entry!=null){
            Book.Item t=r.entry;
            menu.put("Share a copy…",()->organizer.share(t.plain()));
            menu.put("Ask AI about this",()->organizer.attach(t,""));
            if(!t.task)menu.put("Turn note into tasks",()->organizer.attach(t,"List one task per line. Include only stated owners and dates."));
            if(t.source==0)menu.put("Delete",()->confirm("Delete from Aster?",()->organizer.commit(t,Collections.emptyList())));
        }
        if(!r.value.isEmpty()){menu.put("View full text",()->show("Result",r.value));menu.put("Share…",()->share(r.value));menu.put("Google Translate",()->set("translate "+r.value));menu.put("AI actions",()->Extras.writing(this,r.value));}
        if(r.doc!=null){
            menu.put("Preview    Ctrl+Enter",()->Preview.show(this,r.doc));
            menu.put("Open externally",()->openDoc(r.doc,false));
            menu.put("Share file…",()->openDoc(r.doc,true));
            menu.put("Copy filename",()->copy(r.doc.name));
            menu.put("Copy folder path",()->copy(r.doc.path));
        }
        if(r.info!=null||r.id.startsWith("tool:")||r.id.equals("files"))menu.put("Set alias",()->alias(r));
        if(!r.id.isEmpty())menu.put((pinned.contains(r.id)?"Unpin":"Pin to top")+"    Ctrl P",()->pinRow(r));
        if(r.id.startsWith("link:")||r.id.startsWith("snip:"))menu.put("Delete saved item",()->confirm("Delete "+r.name+"?",()->{
            pinned.remove(r.id);prefs.edit().remove(r.id).putStringSet("pinned",new HashSet<>(pinned)).apply();update();
        }));
        if(r.info!=null)menu.put("App info",()->launch(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+r.info.activityInfo.packageName))));
        if(filter==2)menu.put("Add folder",this::addFolder);
        menu.put("Clipboard    Ctrl Shift V",()->set("clip"));
        menu.put("Aster settings    Ctrl ,",this::settings);menu.put("Keyboard shortcuts",this::help);
        menu("Actions",menu);
    }
    AlertDialog.Builder dialog(String name){
        return Panels.builder(this,name);
    }
    void menu(String name,LinkedHashMap<String,Runnable> actions){
        String[] names=actions.keySet().toArray(new String[0]);
        dialog(name).setNegativeButton("Cancel",null).setAdapter(new Panels.Actions(this,names),(d,i)->actions.get(names[i]).run()).show();
    }
    void confirm(String question,Runnable r){
        dialog(question).setNegativeButton("Cancel",null).setPositiveButton("Confirm",(d,i)->r.run()).show();
    }
    void show(String name,String s){
        ScrollView scroll=new ScrollView(this);Ui.scroll(this,scroll);
        TextView t=label(s,16,fg,false);t.setSingleLine(false);t.setEllipsize(null);t.setMaxLines(Integer.MAX_VALUE);
        t.setTextIsSelectable(true);t.setPadding(dp(20),dp(5),dp(20),dp(18));scroll.addView(t);
        dialog(name).setView(scroll).setPositiveButton("Copy",(d,i)->copy(s)).setNegativeButton("Close",null).show();
    }
    void alias(Row r){
        LinearLayout l=form("Type a short keyword to bring this result to the top. Leave it empty to remove the alias.");
        EditText input=field(l,"Example: cal",prefs.getString("alias:"+r.id,""),false);
        AlertDialog d=editor("Alias for "+r.name,l,false);
        d.getButton(-1).setOnClickListener(v->{
            String key=val(input).toLowerCase(Locale.ROOT);
            if(!key.isEmpty() && (!key.matches("[a-z][a-z0-9_-]{0,15}")||links.containsKey(key)||prefs.contains("snip:"+key)||Extras.reserved(key))){
                input.setError("Use a free keyword starting with a letter");return;
            }
            for(String n:prefs.getAll().keySet())if(n.startsWith("alias:")&&!n.equals("alias:"+r.id)&&!key.isEmpty()&&key.equals(prefs.getString(n,""))){
                input.setError("This alias is taken");return;
            }
            if(key.isEmpty())prefs.edit().remove("alias:"+r.id).apply();else prefs.edit().putString("alias:"+r.id,key).apply();
            d.dismiss();update();redraw();
        });
    }
    void help(){new ShortcutGuide(this).show();}
    LinearLayout form(String tip){
        LinearLayout l=bar(true);l.setPadding(dp(19),dp(5),dp(19),dp(17));
        if(tip.isEmpty())return l;
        TextView t=label(tip,14,muted,false);t.setSingleLine(false);t.setLineSpacing(dp(2),1);l.addView(t);gap(l,12);return l;
    }
    EditText field(LinearLayout l,String hint,String value,boolean password){
        EditText v=new EditText(this);
        Ui.cursor(this,v);v.setContentDescription(hint);v.setTextColor(fg);v.setHintTextColor(muted);v.setHint(hint);v.setSingleLine(true);v.setTextSize(15);
        v.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS|(password?InputType.TYPE_TEXT_VARIATION_PASSWORD:InputType.TYPE_TEXT_VARIATION_NORMAL));
        v.setText(value);v.setBackground(bg(tint(fg,12),12,edge));v.setPadding(dp(13),dp(10),dp(13),dp(10));
        Keys.ring(this,v);v.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        l.addView(v,lp(MATCH_PARENT,50,0));gap(l,9);return v;
    }
    AlertDialog editor(String name,LinearLayout form,boolean remove){
        ScrollView sc=new ScrollView(this);sc.addView(form);
        AlertDialog.Builder builder=dialog(name).setView(sc).setNegativeButton("Cancel",null).setPositiveButton("Save",null);
        if(remove)builder.setNeutralButton("Disconnect",(a,i)->{
            prefs.edit().remove("url").remove("model").remove("key").apply();update();redraw();});
        AlertDialog d=builder.create();d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);d.show();return d;
    }
    String val(EditText v){return v.getText().toString().trim();}
    void configure(){Providers.choose(this);}
    void customProvider(){
        String old=prefs.getString("url","");
        LinearLayout l=form("Use a trusted HTTPS Chat Completions endpoint. Enter the full URL, including /chat/completions. Your provider may charge for prompts. A changed URL requires a new key if authentication is needed.");
        EditText url=field(l,"Custom Chat Completions URL",old,false),model=field(l,"Model ID",prefs.getString("model",""),false);
        EditText key=field(l,old.isEmpty()?"Bearer key (optional)":"Blank keeps key for same URL","",true);
        AlertDialog d=editor("AI connection",l,!old.isEmpty());
        d.getButton(-1).setOnClickListener(v->{
            String next=val(url);
            if(!Connections.endpoint(next)||val(model).isEmpty()){toast("Use HTTPS without a query and specify the model");return;}
            try{
                String blob=val(key).isEmpty()&&old.equals(next)?prefs.getString("key",""):Connections.wrap(val(key),next);
                prefs.edit().remove("plan").remove("webProvider").putString("url",next).putString("model",val(model)).putString("key",blob).apply();
                d.dismiss();update();redraw();toast("AI connection saved");
            }catch(Exception e){toast("Cannot save the key securely");}
        });
    }
    void entry(boolean snippet){
        LinearLayout l=form(snippet?"Use a unique keyword to find this text. Stored locally without extra encryption. Do not save passwords.":"Use a unique keyword and an HTTPS URL with {q} where the search goes. Example: https://github.com/search?q={q}");
        EditText name=field(l,"Keyword", "",false),value=field(l,snippet?"Text to copy":"Search URL","",false);
        if(snippet){value.setSingleLine(false);value.setMaxLines(6);value.setLayoutParams(lp(MATCH_PARENT,120,0));}
        AlertDialog d=editor(snippet?"New snippet":"New quicklink",l,false);
        d.getButton(-1).setOnClickListener(v->{
            String k=val(name).toLowerCase(Locale.ROOT),data=val(value);
            if(prefs.getAll().entrySet().stream().anyMatch(e->e.getKey().startsWith("alias:")&&k.equals(e.getValue()))||Extras.reserved(k)||!k.matches("[a-z][a-z0-9_-]{0,20}")||links.containsKey(k)||prefs.contains("snip:"+k)||
                Arrays.asList("clip","clipboard","count","clean","time","ai","fx","unit","lower","upper").contains(k)){toast("Choose an unused keyword, starting with a letter");return;}
            if(data.isEmpty()||!snippet&&(!data.startsWith("https://")||!data.contains("{q}")||!Engine.web(data.replace("{q}","test"))||data.indexOf("{q}")<data.indexOf('/',8) || data.indexOf('/',8)<0)){
                toast(snippet?"Enter text":"Use an HTTPS search path with {q}");return;
            }
            prefs.edit().putString((snippet?"snip:":"link:")+k,data).apply();d.dismiss();if(inSettings()){update();redraw();toast("Saved "+k);}else set(k);
        });
    }
}

package io.github.intensivefootcream.aster;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.util.*;
import static android.view.ViewGroup.LayoutParams.*;
import static io.github.intensivefootcream.aster.R.drawable.*;

/** A stable parent window. Only editors and explicit confirmations appear above this view. */
final class Preferences extends Dialog {
    final Palette a;
    final SharedPreferences p;
    int page;
    final int[] sections={0,8,11,10,9,1,2,3,4,5,6,7};
    int position(){for(int i=0;i<sections.length;i++)if(page==sections[i])return i;return 0;}
    void focusPage(){
        ArrayList<View> options=Keys.order(body);
        if(!options.isEmpty())Keys.focus(options.get(0));
        else Keys.focus(nav.getChildAt(position()*2));
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e){
        int k=e.getKeyCode();
        if(root!=null&&e.getAction()==KeyEvent.ACTION_DOWN){
            View current=getCurrentFocus();
            if(e.isAltPressed()&&Keycaps.press(body,e))return true;
            if(k==KeyEvent.KEYCODE_F1){if(Keys.first(e))a.help();return true;}
            if(k==KeyEvent.KEYCODE_TAB&&Keys.command(e)){
                go(sections[(position()+sections.length+(e.isShiftPressed()?-1:1))%sections.length]);return true;
            }
            if(compact&&nav.hasFocus()&&e.hasNoModifiers()&&(k==KeyEvent.KEYCODE_DPAD_LEFT||k==KeyEvent.KEYCODE_DPAD_RIGHT)){
                Keys.step(Keys.order(nav),current,k==KeyEvent.KEYCODE_DPAD_LEFT);return true;
            }
            if(!compact&&e.hasNoModifiers()){
                if(k==KeyEvent.KEYCODE_DPAD_LEFT&&body.hasFocus()){Keys.focus(nav.getChildAt(position()*2));return true;}
                if(k==KeyEvent.KEYCODE_DPAD_RIGHT&&nav.hasFocus()){focusPage();return true;}
            }
            if(k==KeyEvent.KEYCODE_F6){
                if(nav.hasFocus())focusPage();else Keys.focus(nav.getChildAt(position()*2));return true;
            }
            if(k==KeyEvent.KEYCODE_TAB||Keys.vertical(k)){
                Keys.step(Keys.order(root),current,k==KeyEvent.KEYCODE_DPAD_UP||e.isShiftPressed());return true;
            }
            if(Keys.page(k)){Keys.read(scroll,k);return true;}
            if(Keys.click(current,k,e))return true;
        }
        return super.dispatchKeyEvent(e);
    }
    boolean compact;
    LinearLayout root,body,nav;
    ScrollView scroll;
    HorizontalScrollView strip;
    final String[] pages={"Appearance","File search","Launch & keys","Currency","AI & Translate","Shortcuts","Updates","Discover","Permissions","Notes & tasks","Weather","Calendar"};
    final int[] icons={star,folder,bolt,money,ai,link,sliders,box,pin,text,weather,calendar};
    final int[] colours={0,2,4,1,3,5,0,1,2,2,5,0};
    final String[] captions={"Preview a theme and apply it instantly.","Choose where Aster looks for filenames.","Choose how to open Aster on your device.","Use dated reference rates, even when offline.","Control where your text goes.","Customise your search bar without leaving Settings.","Choose how to receive new versions.","Try a command directly in the search bar.","Aster checks these settings again when you return from Android.","Local items are encrypted on this device. Choose what to share.","Choose your location, forecast source and cycling preferences.","See your next event and plan the rest of the day."};
    Preferences(Palette a,int page){
        super(a,android.R.style.Theme_Material_Dialog_NoActionBar);
        this.a=a;this.p=a.prefs;this.page=page;
        setCanceledOnTouchOutside(false);
    }
    int d(int n){return a.dp(n);}
    void pad(View v,int h,int vpad){v.setPadding(d(h),d(vpad),d(h),d(vpad));}
    void space(LinearLayout parent,int n){a.gap(parent,n);}
    void insert(LinearLayout parent,View child,int w,int h){parent.addView(child,a.lp(w,h,0));}
    void fill(LinearLayout parent,View child){insert(parent,child,MATCH_PARENT,WRAP_CONTENT);}
    TextView title(String value,float size,int colour){return a.label(value,size,colour,true);}
    TextView copyText(String value,float size){
        TextView t=a.label(value,size,a.muted,false);t.setSingleLine(false);t.setEllipsize(null);
        t.setLineSpacing(d(2),1);return t;
    }
    void select(View view,String desc,Runnable run){
        view.setOnClickListener(v->run.run());view.setFocusable(true);view.setClickable(true);
        if(desc!=null)view.setContentDescription(desc);
        StateListDrawable overlay=new StateListDrawable();
        overlay.addState(new int[]{android.R.attr.state_pressed},a.bg(a.tint(a.accent,62),12,0));
        overlay.addState(new int[]{android.R.attr.state_focused},a.bg(a.tint(a.accent,17),12,a.accent));
        overlay.addState(new int[]{android.R.attr.state_hovered},a.bg(a.tint(a.accent,24),12,0));
        view.setForeground(overlay);
    }
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));getWindow().setDimAmount(.42f);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        draw(0);
    }
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);
        if(focused&&(page==8||page==1||page==2||page==6)){
            if(!a.lastScope.equals(Files.scope(a)))a.scan();
            else refresh();
        }
    }
    @Override public boolean onKeyDown(int key,KeyEvent e){
        if(key==KeyEvent.KEYCODE_ESCAPE){dismiss();return true;}
        if(e.isCtrlPressed()&&key==KeyEvent.KEYCODE_0){go(9);return true;}
        if(e.isCtrlPressed()&&key>=KeyEvent.KEYCODE_1&&key<=KeyEvent.KEYCODE_9){int i=key-KeyEvent.KEYCODE_1;go(i==1?8:i>1?i-1:0);return true;}
        return super.onKeyDown(key,e);
    }
    void go(int n){page=n;draw(0);if(!root.isInTouchMode())focusPage();}
    void refresh(){
        if(!isShowing()||a.isFinishing())return;
        int offset=scroll==null?0:scroll.getScrollY();
        int index=Keys.order(root).indexOf(getCurrentFocus());
        draw(offset);
        ArrayList<View> next=Keys.order(root);
        if(index>=0&&index<next.size())Keys.focus(next.get(index));
    }
    void draw(int offset){
        number=0;
        int w=a.getResources().getConfiguration().screenWidthDp;
        if(Build.VERSION.SDK_INT>=30){
            Rect bounds=a.getWindowManager().getCurrentWindowMetrics().getBounds();
            float density=a.getResources().getDisplayMetrics().density;
            w=Math.round(bounds.width()/density);
        }
        int width=Math.min(866,Math.max(260,w-(w<570?16:56))),height=Math.min(642,Ui.dialogHeight(a));
        boolean portraitPhone=w<570&&w<a.getResources().getConfiguration().screenHeightDp;
        WindowManager.LayoutParams params=getWindow().getAttributes();
        params.gravity=portraitPhone?Gravity.TOP|Gravity.CENTER_HORIZONTAL:Gravity.CENTER;
        params.y=portraitPhone?d(16):0;
        getWindow().setAttributes(params);
        compact=width<690||height<435||a.getResources().getConfiguration().fontScale>1.3f;
        boolean shortWindow=height<400;
        int headerSize=shortWindow?52:64;
        int rowHeight=compact?43:Math.max(41,Math.min(49,(height-headerSize-24)/pages.length-3));
        root=a.bar(true);root.setBackground(a.bg(a.base,23,a.edge));root.setClipToOutline(true);
        LinearLayout header=a.bar(false);pad(header,18,0);insert(header,a.glyph(aster,0,0),35,35);space(header,11);
        header.addView(title("Settings",20,a.fg),a.lp(0,50,1));
        if(!compact){header.addView(a.label("Aster  "+a.updates.current,13,a.muted,true));space(header,16);}
        TextView done=title("Done",14,a.accent);done.setGravity(Gravity.CENTER);done.setBackground(a.bg(a.tint(a.accent,30),12,a.tint(a.accent,60)));
        Keycaps.mark(done,"Esc",true);select(done,"Done",this::dismiss);insert(header,done,76,42);insert(root,header,MATCH_PARENT,headerSize);
        View divider=new View(a);divider.setBackgroundColor(a.edge);root.addView(divider,MATCH_PARENT,1);
        LinearLayout main=a.bar(compact);root.addView(main,a.lp(MATCH_PARENT,0,1));
        nav=a.bar(!compact);nav.setGravity(Gravity.TOP);pad(nav,compact?10:12,compact?5:12);
        for(int i=0;i<pages.length;i++){
            int pos=sections[i];boolean current=page==pos;
            LinearLayout row=a.bar(false);pad(row,12,0);
            if(current)row.setBackground(a.bg(a.selected,12,a.tint(a.accent,55)));
            insert(row,a.glyph(icons[pos],current?a.accent:a.muted,1),20,20);space(row,10);
            row.addView(title(pages[pos],14,current?a.fg:a.muted),a.lp(compact?WRAP_CONTENT:0,rowHeight,compact?0:1));
            if(!compact&&current)insert(row,title("›",19,a.accent),12,32);
            select(row,pages[pos],()->go(pos));row.setSelected(current);insert(nav,row,compact?WRAP_CONTENT:MATCH_PARENT,rowHeight);space(nav,3);
        }
        if(compact){
            strip=new HorizontalScrollView(a);strip.setHorizontalScrollBarEnabled(false);strip.addView(nav);
            insert(main,strip,MATCH_PARENT,54);strip.post(()->{int item=position(); if(item*2<nav.getChildCount())strip.scrollTo(Math.max(0,nav.getChildAt(item*2).getLeft()-d(22)),0);});
        }else{
            LinearLayout rail=a.bar(true);rail.setBackgroundColor(a.tint(a.fg,5));
            ScrollView left=new ScrollView(a);left.addView(nav);Ui.scroll(a,left);left.post(()->{View selected=nav.getChildAt(position()*2);if(selected!=null)left.scrollTo(0,Math.max(0,selected.getBottom()+d(12)-left.getHeight()));});rail.addView(left,a.lp(MATCH_PARENT,0,1));
            insert(main,rail,211,MATCH_PARENT);
            View line=new View(a);line.setBackgroundColor(a.edge);main.addView(line,1,MATCH_PARENT);
        }
        scroll=new ScrollView(a);Ui.scroll(a,scroll);scroll.setFillViewport(false);body=a.bar(true);
        body.setGravity(Gravity.TOP);pad(body,compact?14:24,compact?12:20);
        scroll.addView(body);main.addView(scroll,a.lp(compact?MATCH_PARENT:0,compact?0:MATCH_PARENT,1));
        if(!shortWindow){
            TextView heading=title(pages[page],compact?20:23,a.fg);heading.setAccessibilityHeading(true);
            fill(body,heading);space(body,5);fill(body,copyText(captions[page],14));space(body,17);
        }
        switch(page){
            case 0:themes();break;case 1:files();break;case 2:launch();break;case 3:currency();break;
            case 4:ai();break;case 5:shortcuts();break;case 6:updates();break;case 7:discover();break;case 8:permissions();break;case 9:organizer();break;case 10:forecast();break;case 11:calendarSettings();break;
        }
        space(body,18);setContentView(root);getWindow().setLayout(d(width),d(height));
        ScrollView target=scroll;target.post(()->target.scrollTo(0,offset));
    }
    void section(String text){
        space(body,7);TextView t=title(text.toUpperCase(Locale.ROOT),11.5f,a.color(1));t.setAccessibilityHeading(true);t.setLetterSpacing(.09f);fill(body,t);space(body,9);
    }
    void note(String text){fill(body,copyText(text,13));space(body,12);}
    int number;
    void item(int icon,int hue,String caption,String subtitle,String action,Runnable run){
        int ink=a.color(hue);
        LinearLayout row=a.bar(false);pad(row,compact?11:14,12);row.setMinimumHeight(d(62));
        row.setBackground(a.bg(a.tint(a.fg,a.dark?11:6),15,a.tint(a.fg,a.dark?17:22)));
        ImageView symbol=a.glyph(icon,ink,8);symbol.setBackground(a.bg(a.tint(ink,29),11,0));
        if(!compact||a.getResources().getConfiguration().screenWidthDp>410){insert(row,symbol,35,35);space(row,12);}
        LinearLayout text=a.bar(true);TextView n=title(caption,15,a.fg);n.setSingleLine(false);n.setMaxLines(3);fill(text,n);
        if(!subtitle.isEmpty()){space(text,4);fill(text,copyText(subtitle,13));}
        row.addView(text,a.lp(0,WRAP_CONTENT,1));space(row,8);
        boolean toggle=run!=null&&(action.equals("On")||action.equals("Off")||action.equals("Show")||action.equals("Hide"));
        if(toggle)Ui.switchRow(a,row,action.equals("On")||action.equals("Hide"));
        else if(!action.isEmpty()){
            TextView c=title(action,13,run==null?a.muted:a.accent);c.setGravity(Gravity.CENTER);pad(c,10,5);c.setMaxWidth(d(compact?104:158));c.setSingleLine(false);c.setMaxLines(2);c.setMinHeight(d(36));if(run!=null)c.setBackground(a.bg(a.tint(a.accent,24),11,0));
            insert(row,c,WRAP_CONTENT,WRAP_CONTENT);
        }
        if(run!=null){
            if(number<10){
                String key=Keycaps.number(number++);
                row.setTag(Keycaps.TAG,key);
                if(compact){space(text,4);text.addView(a.label(key,11,a.accent,true));}
                else{space(row,8);row.addView(Ui.key(a,key));}
            }
            select(row,null,run);
        }
        fill(body,row);space(body,9);
    }
    void guide(String... steps){
        LinearLayout card=a.bar(true);pad(card,14,9);
        card.setBackground(a.bg(a.tint(a.accent,15),15,a.tint(a.accent,46)));
        for(int i=0;i<steps.length;i++){
            LinearLayout line=a.bar(false);pad(line,0,5);
            TextView number=title(""+(i+1),12,a.accent);number.setGravity(Gravity.CENTER);
            number.setBackground(a.bg(a.tint(a.accent,40),13,0));insert(line,number,25,25);space(line,11);
            TextView t=copyText(steps[i],13.5f);t.setTextColor(a.fg);line.addView(t,a.lp(0,WRAP_CONTENT,1));fill(card,line);
        }
        fill(body,card);space(body,13);
    }
    void themes(){
        String[] names={"System","Midnight","AMOLED","Light"};
        int mode=p.getInt("mode",1);
        int columns=compact&&(a.windowWidth<d(628)||a.getResources().getConfiguration().fontScale>1.3f)?2:4;
        for(int i=0;i<4;i+=columns){
            LinearLayout pair=a.bar(false);
            for(int j=i;j<i+columns;j++){
                int m=j;boolean on=mode==j;
                LinearLayout card=a.bar(true);pad(card,7,8);
                card.setBackground(a.bg(on?a.tint(a.accent,18):a.tint(a.fg,8),16,on?a.accent:a.edge));
                card.addView(new Sample(j),a.lp(MATCH_PARENT,columns==2?62:58,0));space(card,7);
                LinearLayout text=a.bar(false);pad(text,4,0);TextView name=title(names[j],13,a.fg);
                name.setAutoSizeTextTypeUniformWithConfiguration(10,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);
                text.addView(name,a.lp(0,24,1));
                TextView check=title(on?"✓":"",13,a.dark?0xff201c32:Color.WHITE);check.setGravity(Gravity.CENTER);
                check.setBackground(a.bg(on?a.accent:0,10,on?0:a.muted));insert(text,check,19,19);fill(card,text);
                String key=Keycaps.number(number++);card.setTag(Keycaps.TAG,key);
                card.addView(a.label(key,11,a.muted,false));
                select(card,names[j],()->{if(!on)a.applyTheme(m);});card.setSelected(on);
                pair.addView(card,a.lp(0,WRAP_CONTENT,1));if(j<i+columns-1)space(pair,9);
            }
            fill(body,pair);space(body,11);
        }
        note(new String[]{"Follows your device’s system appearance.","Soft violet highlights on a charcoal background.","Pure black surfaces for OLED screens.","A bright surface with deep violet controls."}[mode]);
        boolean minimal=p.getBoolean("minimalHome",false);
        item(search,1,"Minimal mode","Keep your pins, tasks, calendar and weather. Find other commands in Tools.",minimal?"On":"Off",()->{
            p.edit().putBoolean("minimalHome",!minimal).apply();a.update();refresh();
        });
        boolean side=p.getBoolean("contextPane",true);
        item(box,2,"Side preview","Show your day and preview selected results on wide screens. Minimal mode keeps one column.",side?"On":"Off",()->{
            p.edit().putBoolean("contextPane",!side).apply();a.update();refresh();
        });
        item(box,0,"Compact results","Reduce spacing between results.",p.getBoolean("dense",false)?"On":"Off",()->{
            p.edit().putBoolean("dense",!p.getBoolean("dense",false)).apply();a.update();refresh();
        });
    }
    final class Sample extends View {
        int mode;
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        Sample(int mode){super(a);this.mode=mode;}
        void rect(Canvas c,int colour,float x,float y,float w,float h,float r){
            paint.setColor(colour);c.drawRoundRect(x,y,x+w,y+h,r,r,paint);
        }
        void half(Canvas c,boolean light){
            int ink=light?0xff302949:0xffe6e1ff,tone=light?0xff6845d4:0xffb49aff;
            rect(c,light?0xffe9e3ff:mode==2?0xff15151d:0xff42366c,0,0,220,95,11);
            rect(c,light?0xffffffff:mode==2?0xff000000:0xff1b192a,18,10,184,76,10);
            rect(c,tone,29,20,10,10,4);rect(c,ink,46,23,67,4,2);rect(c,ink,181,23,9,3,2);
            rect(c,light?0xffeee8ff:mode==2?0xff211d30:0xff38324e,25,36,170,20,5);
            rect(c,tone,31,41,10,10,3);rect(c,ink,48,44,96,4,2);rect(c,0xff55cbb8,31,62,10,10,3);rect(c,ink,48,65,58,4,2);
        }
        @Override public void onDraw(Canvas c){
            c.scale(getWidth()/220f,getHeight()/95f);
            half(c,mode==3);if(mode==0){c.clipRect(110,0,220,95);half(c,true);}
        }
    }
    void files(){
        boolean allowed=Files.allowed();String count=a.scanning?"Scanning filenames…":a.index==null?"No folders indexed":
            a.index.docs.size()+" filenames"+(a.index.partial?"  ·  Partial scan":"");
        if(Build.VERSION.SDK_INT>=30){
            item(folder,1,"Device storage",allowed?count:"Search shared internal storage and all mounted SD cards.",allowed?"Allowed":"Enable",a::deviceAccess);
            if(!allowed){
                guide("Choose Enable to open Android’s All files access screen.","Turn on access for Aster, then return here. No folder selection is required.");
                note("Android grants broad read and write access. Aster only reads filenames and opens files you select. Private app folders remain protected.");
            }else{
                for(Map.Entry<java.io.File,String> v:Files.volumes(a).entrySet())
                    item(file,2,v.getValue(),v.getKey().getPath(),"Mounted",null);
                note("All mounted shared volumes are searched. A newly inserted SD card is included when you return to Aster.");
            }
        }
        if(a.index!=null||a.scanning)item(search,0,"Rescan files",count,"Scan",()->a.scan(true));
        if(!a.permissionNote.isEmpty())note(a.permissionNote);
        section("Optional folder access");
        item(plus,2,"Add a folder","Pick a subfolder, then tap Use this folder. Storage roots and Downloads can be blocked.","Choose",a::addFolder);
        for(UriPermission g:a.getContentResolver().getPersistedUriPermissions()){
            Uri u=g.getUri();if(!android.provider.DocumentsContract.isTreeUri(u))continue;
            item(folder,4,android.provider.DocumentsContract.getTreeDocumentId(u),"Remove this folder grant without deleting files.","Remove",()->a.removeFolder(u));
        }
        section("File previews");
        item(file,0,"Protect previews","Block screenshots and non-secure displays while a file is visible. Turn off if DeX hides your preview.",p.getBoolean("protectPreview",true)?"On":"Off",()->{
            p.edit().putBoolean("protectPreview",!p.getBoolean("protectPreview",true)).apply();refresh();
        });
        note("Type f report and press Ctrl+Enter or use pv report. Use ↑ and ↓ to browse, PgUp and PgDn to scroll, Esc to close.");
    }
    void permissions(){
        boolean all=Files.allowed(),held=a.assistantHeld(),install=a.getPackageManager().canRequestPackageInstalls();
        int n=Files.folders(a);
        section("Device access");
        if(Build.VERSION.SDK_INT>=30)
            item(folder,all?1:2,"All files access",all?"Granted  ·  Internal storage and mounted SD cards. Tap to manage.":"Off  ·  Enable to search shared internal storage and SD cards. Android grants read and write access.",all?"Granted":"Enable",a::deviceAccess);
        item(file,2,"Selected folders",n==0?(all?"Not needed for device storage.":"Optional alternative to all files access."):n+" saved folder grants. Review or remove them.",n==0?"Manage":""+n,()->go(1));
        section("Launch & installation");
        item(star,held?1:4,"Default digital assistant",held?"Aster is selected. Tap to change.":"Inactive  ·  Tap Digital assistant app twice, then select Aster.",held?"Active":"Choose",a::assistantSettings);
        item(box,2,"Quick Settings tile",p.getBoolean("tile",false)?"Last reported as added. Manage it in the tile editor.":"Optional shortcut. You can also add it from the tile editor.",p.getBoolean("tile",false)?"Added":"Add",p.getBoolean("tile",false)?null:a::addTile);
        item(sliders,install?1:0,"Install updates",install?"Allowed by Android. Only verified Aster releases qualify.":"Optional. Manual downloads still work without it.",install?"Granted":"Manage",a.updates::permission);
        boolean canLock=ScreenLock.active(a);
        item(lock,canLock?1:4,"Lock screen",canLock?"Lock only. Disable before uninstalling Aster.":"Optional device admin access for the lock command. Unlocking may require a PIN.",canLock?"Disable":"Enable",()->ScreenLock.manage(a));
        item(calendar,2,"Calendar",a.agenda.read()?(a.agenda.write()?"Read and write allowed":"Read allowed"):"Off · Connect device calendars","Manage",()->go(11));
        section("Weather and reminders");
        item(weather,5,"Approximate location",a.weatherPanel.allowed()?"Allowed while using Aster":"Optional · You can set a fixed city instead.","Weather",()->go(10));
        alerts();
        note("Internet access is built in. Aster reads clipboard text only on request.");
    }
    void launch(){
        boolean held=a.assistantHeld();
        item(star,1,"Digital assistant",held?"Aster is the active assistant.":"Open Android’s default apps to select Aster.",held?"Active":"Set up",a::assistantSettings);
        guide("Choose Digital assistant app in Default apps.","On Samsung, tap Digital assistant app again. Select Aster and confirm.","Return here to check the status. Try the assistant key on your keyboard.");
        if(!held)item(bolt,4,"Request assistant role","Use Android’s role prompt if available on this device.","Request",a::requestAssistant);
        item(box,2,"Quick Settings tile","Another way to open Aster. You can also pin the app to your DeX taskbar.","Add",a::addTile);
        boolean connected=a.controls.controller()!=null;
        item(coffee,4,"Stay Awake","Optional app that keeps your screen on while you read, present or cook."+
            (connected?" Try awake 30 for 30 minutes.":""),connected?"Try":a.controls.installed()?"Update":"Download",()->{
                if(connected){dismiss();a.set("awake");}else a.controls.downloadAwake();
            });
        item(sliders,0,"Keyboard guide","Tab to switch, Ctrl K for actions and Ctrl P to pin.","View",a::help);
        note("Samsung controls the global shortcuts available on your keyboard. Aster does not read the screen.");
    }
    void currency(){
        boolean on=RatesJob.enabled(p);
        item(clock,1,"Automatic ECB updates","Checks when you open Aster and periodically when connected.",on?"On":"Off",()->{
            p.edit().putBoolean("ecbAuto",!on).apply();RatesJob.schedule(a,p);
            if(!on)a.refresh(false);refresh();
        });
        String checked=p.contains("ecbChecked")?java.text.DateFormat.getDateTimeInstance(2,3).format(new Date(p.getLong("ecbChecked",0))):"Not checked yet";
        item(money,0,"ECB reference rates",a.rateInfo()+"\nLast check  ·  "+checked,a.refreshing?"Updating":"Refresh",a::refresh);
        if(!a.note.isEmpty())note(a.note);
        section("Try a conversion");
        example("100 EUR to DKK","Convert euros to Danish kroner",money,1);
        example("£50 to TRY","Convert pounds to Turkish lira",money,2);
        note("The ECB normally publishes on European working days. Weekends and holidays can show an earlier rate. Aster keeps the last successful rate for offline use.");
    }
    void ai(){
        item(ai,3,"AI provider",Providers.description(a),Providers.selected(a)<0?"Choose":"Change",a::configure);
        if(!p.getStringSet("planAccounts",Collections.emptySet()).isEmpty()){
            item(star,1,"ChatGPT accounts",ChatPlan.active(a)?p.getString("planName."+p.getString("plan",""),"ChatGPT"):"Pick a model, switch account or sign out.","Manage",()->ChatPlan.choose(a));
        }
        item(globe,2,"Google Translate","Default target  ·  "+Extras.language(p.getString("target","en")),"Change",()->Extras.languages(a));
        section("Writing actions");
        example("summary ","Summarise text into key points",ai,0);example("reply ","Draft a response without sending it",link,1);
        example("extract ","Extract actions, owners and deadlines",bolt,4);
        example("rewrite ","Rewrite for clarity",text,2);example("explain ","Explain in plain language",star,3);
        section("Chat");
        item(ai,0,"How Aster helps","Read the instructions included with each direct chat message.","View",()->a.show("Aster instructions",Conversation.GUIDE));
        note("Ctrl+J opens your conversation. Enter sends and Shift+Enter adds a line. Esc returns to search. New chat clears the conversation. Recent messages stay in memory while Aster is open and go to the active provider with each reply.");
        item(text,1,"Notes & tasks","Import text or connect a task list.","Open",()->go(9));
        item(sliders,2,"Clear web sessions","Remove website cookies and local web storage for Aster panels.","Clear",()->a.confirm("Clear web sessions?",()->{
            android.webkit.CookieManager.getInstance().removeAllCookies(null);
            android.webkit.WebStorage.getInstance().deleteAllData();a.toast("Web sessions cleared");
        }));
        note("Only send text you can share with your provider. Google Translate runs in this window. Google receives the selected text. Web panels have their own cookies and may restrict sign-in.");
    }
    void calendarSettings(){
        Agenda g=a.agenda;
        item(calendar,0,"Device calendars",g.enabled()?g.state():"Read the next seven days from calendars visible in your Android profile. This includes synced personal and shared calendars.",g.enabled()?"Choose":"Connect",g.enabled()?g::choose:g::connect);
        if(g.enabled()){
            item(plus,1,"New event","Choose a calendar, set a reminder or fill a draft with AI.","Create",()->{dismiss();g.create("");});
            item(clock,2,"Seven-day agenda","Ctrl+G or agenda · Type a title or place to search.","Open",()->{dismiss();g.open();});
            boolean home=p.getBoolean("agendaHome",true);
            item(calendar,5,"Upcoming events on Home","Show the next events from your selected calendars.",home?"Hide":"Show",()->{
                p.edit().putBoolean("agendaHome",!home).apply();if(home)g.brief.clear();a.resize();refresh();
            });
        }
        section("Daily brief");
        boolean show=p.getBoolean("briefShow",true);
        item(ai,0,"Daily brief on Home","Local by default. Check for overlaps, free time and due tasks. Hidden on short windows.",show?"Hide":"Show",()->{
            p.edit().putBoolean("briefShow",!show).apply();if(show)g.brief.clear();g.refresh();});
        item(ai,3,"Personalise with AI","Select event titles, tasks and individual notes. Inspect the text before sending. The result is encrypted on this device.","Review",()->{dismiss();g.brief.review();});
        section("Privacy");
        note("Aster requests write access only when saving a new event. The selected calendar can sync to its account. Aster never invites guests, changes existing events or sends your calendar to AI automatically.");
        if(g.enabled())item(cross,3,"Disconnect calendar","Clear Aster’s calendar selections and brief. Existing events stay intact.","Disconnect",g::disconnect);
        item(sliders,2,"Android permissions","Manage calendar access for Aster.","Manage",g::access);
    }
    void forecast(){
        Weather w=a.weatherPanel;
        item(weather,5,"Weather on Home",w.visible()?"Open the full forecast with Ctrl+W. Turning this off clears your saved area.":"Disabled. No weather requests.",w.visible()?"Hide":"Show",()->{
            boolean show=!w.visible();p.edit().putBoolean("wxShow",show).apply();
            if(!show){w.reset();w.place=w.point="";p.edit().remove("wxFixed").remove("wxEnabled").apply();}else w.resume();
            w.refresh();
        });
        item(globe,2,"Forecast provider",Weather.names[w.source()],"Change",w::provider);
        boolean landscape=p.getBoolean("wxLandscape",true);
        item(weather,5,"Weather landscape","Show the sky above the wide forecast using local sunlight and weather.",landscape?"On":"Off",()->{
            p.edit().putBoolean("wxLandscape",!landscape).apply();a.update();refresh();
        });
        item(weather,5,"Animate weather","Animate the sky and cycling cat briefly when the forecast appears.",w.motion()?"On":"Off",()->{
            p.edit().putBoolean("wxMotion",!w.motion()).apply();a.update();refresh();
        });
        item(bolt,4,"Cycling wind limit",w.limit()+" km/h sustained or "+(w.limit()*1.5)+" km/h gusts when available.","Change",w::threshold);
        section("Location");
        note("While Aster is open, your provider receives your IP address and coordinates rounded to two decimals.");
        item(pin,1,"Current location",w.manual()?"Switch from a fixed city to approximate location.":!w.status.isEmpty()?w.status:w.allowed()&&p.getBoolean("wxEnabled",false)?"On · approximate location":"Allow approximate location while using Aster.","Use",w::useDevice);
        item(globe,0,"Fixed city",w.manual()?w.place:"Search by city or enter latitude, longitude. No location permission needed.","Choose",w::city);
        section("Forecast data");
        note("Times use your device clock. Sunrise and sunset are calculated locally. Gusts depend on the provider.");
        item(link,2,w.credit(),"Hourly data adapted by Aster · CC BY 4.0","Source",()->a.open(w.source()==0?"https://www.met.no/en":"https://open-meteo.com/"));
        item(link,2,"CC BY 4.0","Creative Commons Attribution","Licence",()->a.open("https://creativecommons.org/licenses/by/4.0/"));
    }
    void alerts(){
        item(clock,1,"Reminder notifications",Reminders.enabled(a)?"Allowed · Local tasks can notify you.":"Off · Tasks still appear in Aster.",Reminders.enabled(a)?"Manage":"Allow",()->Reminders.enable(a));
        if(Build.VERSION.SDK_INT>=31)item(clock,4,"Alarms & reminders",Reminders.precise(a)?"Exact timing allowed.":"Approximate · Android may delay reminders.",Reminders.precise(a)?"Manage":"Allow",()->Reminders.timing(a));
    }
    void organizer(){
        Organizer o=a.organizer;CloudTasks c=o.cloud;
        item(text,2,"Notes","n title to capture  ·  notes to search","Open",()->{dismiss();a.set("notes ");});
        item(bolt,1,"Tasks","t title to capture  ·  tasks to search","Open",()->{dismiss();a.set("tasks ");});
        item(folder,4,"Import text file","Choose a UTF-8 text file, including an export from Samsung Notes.","Import",()->{dismiss();o.pickFile();});
        boolean home=p.getBoolean("homeTasks",true);
        item(bolt,1,"Tasks on Home","Show up to three open tasks, earliest reminders first.",home?"Hide":"Show",()->{p.edit().putBoolean("homeTasks",!home).apply();a.update();refresh();});
        note("Enter toggles completion. Tap the title or press Ctrl+Enter to edit. Save with Ctrl+S or Ctrl+Enter. A due date alone does not send an alert. Choose Remind me on a local task.");
        alerts();
        section("Task accounts");
        for(int i=1;i<=2;i++){int j=i;
            item(globe,i,CloudTasks.names[i],c.source==i?c.label():i==1?"Optional Google account and Tasks API access.":"Use a public app ID. Can include synced Samsung reminders.",c.source==i?"Manage":"Connect",()->c.connect(j));
        }
        if(c.source!=0||p.contains("tasks.client")||p.contains("tasks.google"))item(cross,3,"Disconnect task lists","Forget local connection details and cached tasks.","Clear",c::disconnect);
        note("One list at a time. Reconnect after closing Aster. Changes to a remote task go straight to its provider when you save.");
        section("Share a copy");
        note("Use Share in another app to send text to Aster. Use More in the editor to share a copy back. Available destinations depend on your apps. Copies stay separate.");
        for(int i=0;i<o.targets.length;i++){int j=i;
            if(a.getPackageManager().getLaunchIntentForPackage(o.packages[i])!=null)item(link,2,o.targets[i],"Open the installed app","Open",()->o.open(j));
        }
    }
    void shortcuts(){
        item(bolt,0,"Keyboard shortcuts","Browse shortcuts by activity. Press F1 anywhere in search, settings or chat.","View",a::help);
        item(bolt,0,"Command aliases","Type f report, pv invoice, a maps, vol 40 or song.","Explore",()->{dismiss();a.set("aliases");});
        item(plus,1,"New quicklink","Turn a site search into a short keyword.","Create",()->a.entry(false));
        item(copy,3,"New snippet","Reuse text with {date}, {time} and {tomorrow}.","Create",()->a.entry(true));
        section("Aliases");
        guide("Find an app or tool in the palette.","Press Ctrl K or long-press it and choose Set alias.","Type the alias in All to bring it to the top.");
        for(String key:new TreeSet<>(p.getAll().keySet())){
            if(!(key.startsWith("alias:")||key.startsWith("link:")||key.startsWith("snip:")))continue;
            String name=key.startsWith("alias:")?p.getString(key,""):key.substring(5);
            item(bolt,0,name,key.startsWith("alias:")?key.substring(6):key.startsWith("link:")?"Quicklink":"Snippet","Delete",()->a.confirm("Delete "+name+"?",()->{
                p.edit().remove(key).apply();a.pinned.remove(key);p.edit().putStringSet("pinned",new HashSet<>(a.pinned)).apply();a.update();refresh();
            }));
        }
    }
    void updates(){
        item(bolt,1,"Automatic updates","Current mode  ·  "+a.updates.modes[a.updates.mode()],"Change",a.updates::choose);
        item(search,0,"Check now","Look for a signed release on GitHub.","Check",()->a.updates.check(true));
        item(link,2,"Release notes","View the latest release on GitHub.","Open",()->a.systemPage(new Intent(Intent.ACTION_VIEW,Uri.parse(Updates.PAGE+"/latest"))));
        if(!a.getPackageManager().canRequestPackageInstalls())item(sliders,4,"Allow installation","Required for in-app installation. Android may still ask for confirmation.","Manage",a.updates::permission);
        note("Off leaves checks manual. Check daily asks before downloading. Auto-install verifies the signature before asking Android to install the update.");
    }
    void discover(){
        section("Assistant and images");
        example("assist","Voice, timers, calls, directions and drafts",bolt,0);
        example("shot","Take and edit a screenshot",camera,5);
        item(camera,1,"TinyPNG","Compress only when you confirm an upload.","API key",a.pictures::setup);
        item(aster,0,"Quick tour","Search, plan your day and choose a home layout.","Start",()->{dismiss();new Tour(a);});
        example("f ext:pdf","Search for PDFs without changing tabs",folder,2);
        example("ai ","Open or resume a conversation  ·  Ctrl+J",ai,3);
        example("pv ","Preview a file inside Aster",file,1);
        example("song","Send a copied music link to SongHop",song,3);
        example("vol 40","Set media volume to the nearest available step",volume,2);
        example("tr da Good morning","Translate into Danish",globe,2);
        example("case project status update","Copy as title, camel, snake or kebab case",text,0);
        example("today + 14 days","Calculate a date",clock,1);
        example("#65D7C6","Inspect a colour and copy RGB or HSL",box,3);
        example("encode café & tea","Encode a URL component",link,4);
        example("clip","Manage encrypted clips",copy,2);
        example("time Istanbul","Check the local time",clock,5);
        example("12 x (8 + 4)","Calculate with the keyboard",calc,1);
    }
    void example(String q,String desc,int icon,int hue){item(icon,hue,q,desc,"Try",()->{dismiss();a.set(q);});}
}

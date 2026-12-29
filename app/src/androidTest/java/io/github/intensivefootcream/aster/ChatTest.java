package io.github.intensivefootcream.aster;

import android.app.*;
import android.provider.CalendarContract;
import android.provider.CalendarContract.Calendars;
import android.provider.CalendarContract.Events;
import java.time.ZoneId;
import android.content.*;
import android.graphics.Bitmap;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.concurrent.atomic.*;
import java.util.function.BooleanSupplier;
import org.json.*;

/** Framework-only test APK. Uses synthetic text and a provider substitute, never a live account. */
public class ChatTest extends Instrumentation {
    Palette a;
    Chat chat;
    final AtomicInteger count=new AtomicInteger();
    volatile String problem;
    String layout;
    @Override public void onCreate(Bundle args){
        super.onCreate(args);layout=args==null?null:args.getString("layout");start();
    }
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);}
    void ui(Runnable r){
        AtomicReference<Throwable> fail=new AtomicReference<>();
        runOnMainSync(()->{try{r.run();}catch(Throwable e){fail.set(e);}});
        if(fail.get()!=null)throw new AssertionError(fail.get());
    }
    void until(BooleanSupplier ready,String label){
        AtomicBoolean done=new AtomicBoolean();
        for(int i=0;i<100;i++){
            ui(()->done.set(ready.getAsBoolean()));
            if(done.get())return;
            SystemClock.sleep(70);
        }
        throw new AssertionError(label+" / "+problem+" calls="+count.get());
    }
    void photo(String name)throws Exception{
        waitForIdleSync();SystemClock.sleep(800);
        Bitmap screen=getUiAutomation().takeScreenshot();
        try(FileOutputStream file=getTargetContext().openFileOutput(name+".png",0)){
            check(screen!=null&&screen.compress(Bitmap.CompressFormat.PNG,100,file),"screenshot");
        }
        screen.recycle();
    }
    String simulate(Dialogue d)throws Exception{
        try{
            JSONObject api=d.payload(false),plan=d.payload(true);
            JSONArray list=api.getJSONArray("messages"),in=plan.getJSONArray("input");
            check(!plan.getBoolean("store")&&plan.getBoolean("stream"),"Responses flags");
            check(plan.getString("instructions").contains("Android command palette"),"Aster guide");
            check(list.getJSONObject(0).getString("role").equals("system")&&list.getJSONObject(0).getString("content").equals(Conversation.GUIDE),"system");
            for(int j=0;j<in.length();j++)check(in.getJSONObject(j).toString().equals(list.getJSONObject(j+1).toString()),"same turns");
            int n=count.incrementAndGet();
            if(n==1){
                check(in.length()==1&&in.getJSONObject(0).getString("content").equals("How do I find my budget PDF?"),"first");
                d.progress.accept("Type f budget");SystemClock.sleep(180);
                return "Type f budget in Aster and select the PDF.";
            }
            if(n==2){
                check(in.length()==3&&in.getJSONObject(1).getString("role").equals("assistant"),"history");
                check(in.getJSONObject(1).getString("content").startsWith("Type f budget")&&in.getJSONObject(2).getString("content").equals("Can I preview it here?"),"follow-up");
                return "Yes. Press Ctrl+Enter to preview it beside your results. Use the arrow keys to browse other files.";
            }
            if(n==3)throw new IOException("Synthetic offline failure");
            if(n==4){check(in.length()==5,"Failed turn excluded");return "Retry succeeded";}
            if(n==5){SystemClock.sleep(700);return "Stale result";}
            throw new AssertionError("Unexpected call");
        }catch(AssertionError e){problem=e.getMessage();throw new IOException(e);}
    }
    void key(int code,int flags){
        long t=SystemClock.uptimeMillis();
        for(int action:new int[]{0,1})a.dispatchKeyEvent(new KeyEvent(t,t,action,code,0,flags));
    }
    void enter(String text){
        chat.input.setText(text);chat.input.setSelection(text.length());chat.input.requestFocus();
        key(KeyEvent.KEYCODE_ENTER,0);
    }
    void report(String value){
        Bundle data=new Bundle();data.putString("ASTER_CHECK",value);sendStatus(1,data);
    }
    void delivery()throws Exception{
        NotificationManager nm=a.getSystemService(NotificationManager.class);
        AtomicReference<Book.Item> pending=new AtomicReference<>();
        ui(()->{
            Book.Item due=Book.Item.fresh(true,"Test reminder").remind(System.currentTimeMillis()+6500);
            check(a.organizer.commit(null,java.util.Collections.singletonList(due)),"Schedule a reminder");
            pending.set(a.organizer.book.items.get(0));
        });
        String id=pending.get().id;
        boolean delivered=false;
        for(int i=0;i<80&&!delivered;i++){
            SystemClock.sleep(250);
            for(android.service.notification.StatusBarNotification n:nm.getActiveNotifications())
                if(id.equals(n.getTag())&&"Test reminder".equals(n.getNotification().extras.getString(Notification.EXTRA_TITLE)))delivered=true;
        }
        check(delivered,"AlarmManager did not post the notification");
        report("Delivered a timed notification via AlarmManager");
        ui(()->a.organizer.toggle(pending.get()));
        SystemClock.sleep(600);
        for(android.service.notification.StatusBarNotification n:nm.getActiveNotifications())check(!id.equals(n.getTag()),"Clear on completion");
        report("Cleared notification on completion");
    }
    // Real provider availability is informational. Synthetic parser checks above are mandatory.
    void checkLiveWeather(int provider){
        Weather w=a.weatherPanel;
        ui(()->{
            w.reset();a.prefs.edit().putInt("wxProvider",provider).putBoolean("wxFixed",true).apply();
            w.fetch("59.91,10.75","Oslo");
        });
        AtomicBoolean settled=new AtomicBoolean();
        for(int n=0;n<115&&!settled.get();n++){
            SystemClock.sleep(200);ui(()->settled.set(!w.busy));
        }
        ui(()->{
            report(w.credit()+" live sample · "+w.hours.size()+" hours · current interval "+(w.forecast().first()!=null)+" · "+w.status);
            w.reset();w.place=w.point="";a.prefs.edit().remove("wxFixed").remove("wxProvider").apply();
        });
    }
    // Synthetic local calendars, exclusively on the disposable Android emulator.
    long addCalendar(String display,int color){
        String account="aster-test@local.invalid";
        android.net.Uri uri=Calendars.CONTENT_URI.buildUpon().appendQueryParameter(CalendarContract.CALLER_IS_SYNCADAPTER,"true")
            .appendQueryParameter(Calendars.ACCOUNT_NAME,account).appendQueryParameter(Calendars.ACCOUNT_TYPE,CalendarContract.ACCOUNT_TYPE_LOCAL).build();
        ContentValues v=new ContentValues();
        v.put(Calendars.ACCOUNT_NAME,account);v.put(Calendars.ACCOUNT_TYPE,CalendarContract.ACCOUNT_TYPE_LOCAL);
        v.put(Calendars.OWNER_ACCOUNT,account);v.put(Calendars.NAME,display);v.put(Calendars.CALENDAR_DISPLAY_NAME,display);
        v.put(Calendars.CALENDAR_ACCESS_LEVEL,Calendars.CAL_ACCESS_OWNER);v.put(Calendars.VISIBLE,1);v.put(Calendars.SYNC_EVENTS,1);
        v.put(Calendars.CALENDAR_TIME_ZONE,ZoneId.systemDefault().getId());v.put(Calendars.CALENDAR_COLOR,color);
        v.put(Calendars.ALLOWED_REMINDERS,"0,1");
        return ContentUris.parseId(a.getContentResolver().insert(uri,v));
    }
    void fixture(long source,String title,String location,long start,int duration)throws Exception{
        ContentValues v=new ContentValues();v.put(Events.CALENDAR_ID,source);v.put(Events.TITLE,title);
        v.put(Events.DTSTART,start);v.put(Events.DTEND,start+60000L*duration);
        v.put(Events.EVENT_TIMEZONE,ZoneId.systemDefault().getId());
        v.put(Events.EVENT_LOCATION,location);v.put(Events.DESCRIPTION,"PRIVATE DETAILS");
        EventForm.insert(a.getContentResolver(),v,10);
    }
    void linkedUsage()throws Exception{
        long now=System.currentTimeMillis()/1000;
        String valid=new JSONObject().put("aster",1).put("at",now-124).put("source","codex")
            .put("windows",new JSONObject().put("300",new JSONArray().put(31).put(now+1260))
                .put("10080",new JSONArray().put(67).put(now+9600))).toString();
        UsageFiles.Sample sample=UsageFiles.parse(new ByteArrayInputStream(valid.getBytes("UTF-8")),0,now*1000);
        check(sample!=null&&sample.at==(now-124)*1000&&sample.windows[1].used==67,"Read both local windows");
        check(UsageFiles.parse(new ByteArrayInputStream(valid.getBytes("UTF-8")),1,now*1000)==null,"Reject wrong provider");
        check(UsageFiles.parse(new ByteArrayInputStream(valid.getBytes("UTF-8")),0,(now+10000)*1000)==null,"Reject expired data");
        check(UsageFiles.parse(new ByteArrayInputStream(new byte[2050]),0,now*1000)==null,"Reject oversized file");
        ui(()->{
            check(a.usage.files.apply(0,sample),"Apply linked sample");
            check(!a.usage.files.apply(0,sample),"Preserve timestamp on re-read");
            check(a.usage.age(0,now*1000).equals("2m ago"),"Preserve original sample age");
            check(a.usage.logo(0).getDrawable()!=null&&a.usage.logo(1).getDrawable()!=null,"Bundled provider marks");
            a.usage.toggle(false);
        });
        report("Verified provider logos, original timestamps, mismatched and expired readings");
    }
    void browserShares(){
        ui(()->{
            check(!a.usage.offerShared(UsageDashboard.URL[0]),"A shared URL cannot update Home");
            check(!a.usage.offerShared("Weekly 25%"),"Missing used or left");
            a.incoming(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,"Weekly 37% used Resets in 3d"));
            check(a.usage.shared!=null&&!a.usage.ready(0)&&!a.usage.ready(1),"Sharing requires confirmation");
            a.usage.shared.cancel();
            check(!a.usage.ready(0)&&!a.usage.ready(1),"Cancel share");
            a.incoming(new Intent(Intent.ACTION_PROCESS_TEXT).setType("text/plain").putExtra(Intent.EXTRA_PROCESS_TEXT,"Current session 35% used Resets in 1h"));
            a.usage.shared.getButton(DialogInterface.BUTTON_NEUTRAL).performClick();
        });
        until(()->a.usage.ready(1),"Claude share");
        ui(()->{
            check(!a.usage.ready(0)&&a.prefs.getInt(Usage.key(1,0),-1)==35,"Explicit Claude destination");
            a.incoming(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,"Weekly 74% remaining"));
            a.usage.shared.getButton(DialogInterface.BUTTON_POSITIVE).performClick();
        });
        until(()->a.usage.ready(0),"ChatGPT share");
        ui(()->{
            check(a.prefs.getInt(Usage.key(0,1),-1)==26,"ChatGPT shared percentage");
            a.usage.toggle(false);Keys.focus(a.query);
        });
        report("Verified browser share confirmation, cancel and both providers without assistant access");
    }
    void dashboards(){
        check(UsageAssist.browser("com.android.chrome",UsageDashboard.CODEX)==0,"Chrome usage page");
        check(UsageAssist.browser("com.sec.android.app.sbrowser",UsageDashboard.URL[1])==1,"Samsung usage page");
        check(UsageAssist.browser("other.app",UsageDashboard.URL[0])<0,"Ignore other apps");
        for(String url:new String[]{"https://chatgpt.com/settings/usage-extra","https://claude.ai/chat",
            "https://auth.openai.com/settings/usage","http://chatgpt.com/settings/usage",
            "https://claude.ai@chatgpt.com/settings/usage","https://claude.ai.example.org/settings/usage"})
            check(UsageDashboard.provider(url)<0,"Reject "+url);
        AtomicReference<UsageDashboard> ref=new AtomicReference<>();
        AtomicInteger loads=new AtomicInteger();
        AtomicReference<String> destination=new AtomicReference<>();
        check(Browser.google(android.net.Uri.parse("https://accounts.google.com/o/oauth2/auth")),"Google handoff");
        check(!Browser.google(android.net.Uri.parse("https://accounts.google.com.evil.example/")),"Ignore lookalike");
        check(!Browser.providerPage("https://chatgpt.com/settings/usage?code=private"),"Never forward state from web pages");
        Intent browser=Browser.page(UsageDashboard.URL[1],"com.android.chrome");
        check(browser.getDataString().equals(UsageDashboard.URL[1])&&"com.android.chrome".equals(browser.getPackage())
            &&browser.hasCategory(Intent.CATEGORY_BROWSABLE)&&browser.getExtras()==null,"Explicit full browser intent");
        ui(()->{
            UsageDashboard d=new UsageDashboard(a,2){
                boolean launch(String target){destination.set(target);return true;}
                void load(android.webkit.WebView w,String url){
                    // Serve an offline HTTPS response so WebView commits a real document URL.
                    android.webkit.WebViewClient original=w.getWebViewClient();
                    w.setWebViewClient(new android.webkit.WebViewClient(){
                        public android.webkit.WebResourceResponse shouldInterceptRequest(android.webkit.WebView v,android.webkit.WebResourceRequest request){
                            String data=provider(url)==0?"5-hour limit 77% remaining Resets in 1h":"Weekly limits 19% used";
                            String html="<html><body>"+data+"</body></html>";
                            return new android.webkit.WebResourceResponse("text/html","UTF-8",new ByteArrayInputStream(html.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
                        }
                        public void onPageStarted(android.webkit.WebView v,String address,Bitmap icon){original.onPageStarted(v,address,icon);}
                        public void onPageFinished(android.webkit.WebView v,String address){original.onPageFinished(v,address);}
                    });
                    loads.incrementAndGet();super.load(w,url);
                }
            };
            ref.set(d);d.show();
        });
        UsageDashboard d=ref.get();
        until(()->loads.get()==2&&d.panes[0].note.getText().toString().startsWith("Select")&&
            d.panes[1].note.getText().toString().startsWith("Select"),"Load both local dashboards");
        ui(()->check(!a.usage.ready(0)&&!a.usage.ready(1),"Navigation alone saves nothing"));
        for(int i=0;i<2;i++){
            int index=i;
            AtomicBoolean selected=new AtomicBoolean();
            ui(()->{
                chord(d,KeyEvent.KEYCODE_1+index,KeyEvent.META_ALT_ON);
                check(d.mode==index&&d.panes[index].column.isShown(),"Show fixture "+index);
            });
            waitForIdleSync();
            ui(()->{
                check(UsageDashboard.provider(d.panes[index].web.getUrl())==index,"Committed usage URL "+index);
                d.panes[index].web.evaluateJavascript("window.getSelection().selectAllChildren(document.body);location.href === "+
                    JSONObject.quote(d.panes[index].web.getUrl())+" && String(window.getSelection())",
                    value->selected.set(value!=null&&value.contains("%")));
            });
            until(selected::get,"Fixture selection");
            ui(()->chord(d,KeyEvent.KEYCODE_ENTER,KeyEvent.META_CTRL_ON));
            until(()->{
                if(a.usage.ready(index))return true;
                String hint=d.panes[index].note.getText().toString();
                check(!hint.contains("unchanged")&&!hint.contains("No selection"),"Dashboard "+index+" "+hint);
                return false;
            },"Transfer selected limits "+index);
            report("Dashboard "+index+" saved");
        }
        ui(()->{
            check(!UsageAssist.enabled(a)&&a.usage.visible(),"Save independent of assistant");
            check(a.prefs.getInt(Usage.key(0,0),-1)==23&&a.prefs.getInt(Usage.key(1,1),-1)==19,"Correct dashboard totals");
            long stamp=a.prefs.getLong(Usage.STAMP,0);
            check(!Usage.store(a,1,"Sign in",true)&&a.prefs.getLong(Usage.STAMP,0)==stamp&&a.usage.ready(1),"No false refresh");
            chord(d,KeyEvent.KEYCODE_3,KeyEvent.META_ALT_ON);
            chord(d,KeyEvent.KEYCODE_R,KeyEvent.META_CTRL_ON);
            check(loads.get()==4,"Reload both");
            chord(d,KeyEvent.KEYCODE_G,KeyEvent.META_ALT_ON);
            check(d.panes[0].outside&&d.panes[0].web==null&&UsageDashboard.URL[0].equals(destination.get()),"ChatGPT browser shortcut");
            chord(d,KeyEvent.KEYCODE_D,KeyEvent.META_ALT_ON);
            check(d.panes[1].outside&&UsageDashboard.URL[1].equals(destination.get()),"Claude browser shortcut");
            check(a.prefs.getLong(Usage.STAMP,0)==stamp,"Opening browser never claims a refresh");
            d.panes[1].save();
            check(d.panes[1].web!=null&&!d.panes[1].outside,"Switch back to embedded");
            destination.set(null);
        });
        until(()->d.panes[1].web!=null&&d.panes[1].web.isShown()&&d.panes[1].web.hasWindowFocus()
            &&d.panes[1].note.getText().toString().startsWith("Select"),"Visible dashboard");
        ui(()->{
            android.webkit.WebView w=d.panes[1].web;
            check(w.getSettings().supportMultipleWindows()&&!w.getSettings().getJavaScriptCanOpenWindowsAutomatically(),"Gesture-only popups");
            android.webkit.WebChromeClient client=w.getWebChromeClient();
            check(!client.onCreateWindow(w,false,false,null),"Reject script popup");
        });
        waitForIdleSync();
        ui(()->{
            check(destination.get()==null,"No browser launched by script");
            android.webkit.WebView w=d.panes[1].web;
            check(!w.getWebChromeClient().onCreateWindow(w,false,true,null),"No child WebView");
        });
        until(()->UsageDashboard.URL[1].equals(destination.get()),"Gesture opens provider in browser");
        report("Verified browser shortcuts, gesture popup handoff and script popup rejection");
        ui(()->{
            a.prefs.edit().remove("usageOutside.0").remove("usageOutside.1").apply();
            chord(d,KeyEvent.KEYCODE_ESCAPE,0);
            check(!d.isShowing(),"Close dashboard");
            a.usage.toggle(false);Keys.focus(a.query);
        });
        report("Verified both dashboard selections, shortcuts, refresh and origin checks with local fixtures");
    }
    void agenda()throws Exception{
        long work=addCalendar("Work",0xffa999ff),studio=addCalendar("Studio",0xff5ce4c7);
        long date=System.currentTimeMillis()/900000*900000+1800000;
        fixture(work,"Design review","Studio 4",date,45);
        fixture(studio,"Coffee with Alex","Harbour Café",date+5400000,30);
        ui(()->a.agenda.connect());
        until(()->a.agenda.loaded,"load calendars");
        ui(()->{
            check(a.agenda.slots.size()==2&&a.agenda.editable().size()==2,"read two calendars · "+a.agenda.state()+" "+a.agenda.slots.size());
            check(a.agenda.brief.context(true,true,java.util.Collections.emptyList()).indexOf("PRIVATE DETAILS")<0,"hide private fields");
            check(!a.agenda.brief.context(false,false,java.util.Collections.emptyList()).contains("Alex"),"summary deselection");
            a.set("harbour");check(a.rows.stream().anyMatch(x->x.name.equals("Coffee with Alex")),"search by place");a.set("");
        });
        photo("agendaHome");
        ui(()->{
            a.prefs.edit().putBoolean("minimalHome",true).apply();a.update();
            check(a.rows.size()==2&&a.rows.stream().allMatch(r->r.entry!=null&&r.entry.task),"Minimal keeps both tasks");
            check(a.horizon.getVisibility()==View.VISIBLE&&a.sky.getVisibility()==View.VISIBLE,"Keep calendar and weather");
        });
        photo("minimalDay");
        ui(()->{
            check(!Usage.save(a,"com.openai.chatgpt","Weekly 9% used"),"No collection without opt-in");
            a.prefs.edit().putBoolean(Usage.SHOW,true).putBoolean(UsageAssist.ENABLED,true).apply();
            check(!Usage.save(a,"com.example.other","Weekly 9% used"),"Ignore unrelated apps");
            UsageAssist.Collector c=new UsageAssist.Collector();
            for(String part:new String[]{"Usage","5-hour limit","72% left","Resets in 2h 14m","Weekly","44% remaining","Resets in 3d 5h"})c.label(part);
            check(c.heading&&Usage.save(a,"com.openai.chatgpt",c.data.toString()),"OpenAI usage sample");
            check(Usage.save(a,"com.anthropic.claude","Current session 64% used Resets in 42m Weekly limits 16% used Resets in 5d 1h"),"Claude usage sample");
            a.resize();
        });
        photo("usageHome");
        ui(()->{
            check(a.meter.isShown()&&a.sky.isShown()&&a.horizon.isShown(),"Usage keeps both other cards");
            check(a.meter.getHeight()>0&&a.list.getHeight()>a.dp(43),"Usage leaves room for tasks");
            Keys.focus(a.query);a.selectRow(0);key(KeyEvent.KEYCODE_DPAD_UP,0);check(a.meter.hasFocus(),"Up to usage");
            a.update();check(a.meter.hasFocus(),"Preserve usage selection");
            key(KeyEvent.KEYCODE_DPAD_UP,0);check(a.sky.hasFocus(),"Usage to forecast");
            Keys.focus(a.query);a.usage.toggle(false);check(!a.usage.ready(0)&&!a.usage.ready(1),"Clear readings");
        });
        report("Verified usage parsing, opt-in, two provider card, arrows and clearing");
        linkedUsage();
        browserShares();
        dashboards();
        ui(()->{a.prefs.edit().putBoolean("homeTasks",false).apply();a.update();});
        photo("quietDay");
        ui(()->{
            check(a.sky.isShown()&&a.horizon.isShown()&&a.rows.isEmpty(),"Quiet day cards");
            check(a.panel.getHeight()-a.sky.getBottom()>=a.dp(14),"Bottom card needs breathing room");
            Keys.focus(a.query);key(KeyEvent.KEYCODE_DPAD_DOWN,0);
            check(a.home.events.get(0).hasFocus(),"Down from empty Home enters first event");
            key(KeyEvent.KEYCODE_DPAD_RIGHT,0);check(a.home.add.hasFocus(),"Right for new event");
            key(KeyEvent.KEYCODE_DPAD_LEFT,0);check(a.home.events.get(0).hasFocus(),"Return to event");
            key(KeyEvent.KEYCODE_ESCAPE,0);check(a.query.hasFocus(),"Escape returns to search");
            key(KeyEvent.KEYCODE_DPAD_UP,0);check(a.sky.hasFocus(),"Up to weather");
            a.update();check(a.sky.hasFocus(),"Weather retains focus on refresh");
            key(KeyEvent.KEYCODE_DPAD_DOWN,0);check(a.query.hasFocus(),"Down to search");
            a.prefs.edit().remove("homeTasks").apply();a.update();
        });
        waitForIdleSync();
        ui(()->{
            check(a.list.getHeight()>=a.list.getChildAt(0).getHeight()*2-2,"Tasks fit under cards");
            a.selectRow(0);key(KeyEvent.KEYCODE_DPAD_UP,0);check(a.sky.hasFocus(),"Up from first task");
            key(KeyEvent.KEYCODE_DPAD_DOWN,0);check(a.query.hasFocus()&&a.focus==0,"Back to first task");
            a.prefs.edit().remove("minimalHome").apply();a.update();
        });
        waitForIdleSync();
        ui(()->{
            check(a.homeTasks==2&&!a.afterTasks.isEmpty(),"Actions follow tasks");
            a.selectRow(a.homeTasks);
            check(!a.title.getText().toString().contains("ENTER TO COMPLETE"),"Correct action hint beyond tasks");
            a.selectRow(0);
        });
        report("Verified arrow navigation across tasks, weather and agenda");
        ui(()->{key(KeyEvent.KEYCODE_G,KeyEvent.META_CTRL_ON);check("agenda".equals(a.raw()),"Ctrl G");});
        photo("week");
        ui(()->{
            a.prefs.edit().putStringSet("calIds",java.util.Collections.singleton(""+work)).apply();a.agenda.load();
        });
        until(()->a.agenda.slots.size()==1,"calendar filter");
        AtomicReference<AlertDialog> details=new AtomicReference<>();
        ui(()->details.set(a.agenda.details(a.agenda.slots.get(0))));
        photo("eventDetails");
        ui(()->{
            check(Keycaps.key(details.get().getButton(-3)).equals("Alt+T"),"New task label");
            check(Keycaps.key(details.get().getButton(-2)).equals("Alt+A"),"Ask AI label");
            chord(details.get(),KeyEvent.KEYCODE_ESCAPE,0);
        });
        until(()->!details.get().isShowing(),"Dismiss details");
        AtomicReference<EventForm> editor=new AtomicReference<>();
        ui(()->{
            check(a.agenda.slots.get(0).title.equals("Design review"),"calendar selection");
            a.set("event Team workshop");EventForm f=new EventForm(a.agenda,"Team workshop");editor.set(f);
            f.place.setText("Room 2");f.detail.setText("Review the prototype and agree on next steps.");f.alert=15;f.render();
        });
        photo("eventForm");
        ui(()->{
            EventForm f=editor.get();
            check(Keycaps.key(f.saveButton).equals("Ctrl+S"),"Save key on button");
            chord(f.d,KeyEvent.KEYCODE_S,KeyEvent.META_CTRL_ON);
        });
        until(()->a.agenda.slots.stream().anyMatch(x->x.title.equals("Team workshop")),"event persisted and reloaded");
        long id=a.agenda.slots.stream().filter(x->x.title.equals("Team workshop")).findFirst().get().id;
        try(android.database.Cursor c=a.getContentResolver().query(CalendarContract.Reminders.CONTENT_URI,new String[]{"minutes"},"event_id = ?",new String[]{""+id},null)){
            check(c.moveToFirst()&&c.getInt(0)==15,"event reminder");
        }
        check(new EventForm.Draft("{title:'Meeting',start:'2027-01-02T09:00',end:'2027-01-02T10:00',alertMinutes:15}").alert==15,"draft parsed");
        boolean rejected=false;try{new EventForm.Draft("{title:'Work',start:'2027-01-02T11:00',end:'2027-01-02T10:00'}");}
        catch(Exception expected){rejected=true;}check(rejected,"invalid times rejected");
        AtomicBoolean replied=new AtomicBoolean();
        ui(()->{
            a.chat.transport=d->{check(d.input.length==1&&!d.input[0].contains("PRIVATE DETAILS"),"isolated brief data");
                check(d.payload(true).getString("instructions").equals("Test brief"),"brief instructions");
                return "Two hours available. Start with the workshop.";};
            a.agenda.brief.request("Test brief",a.agenda.brief.context(true,true,java.util.Collections.emptyList()),reply->replied.set(reply.startsWith("Two hours")));
        });
        until(()->replied.get(),"isolated AI completion");
        ui(()->{a.agenda.disconnect();a.set("");});
        report("Verified two Android calendars, filtering, search, editor, insert, reminder, AI isolation and draft validation");
    }
    void layouts()throws Exception{
        Context ctx=getTargetContext();
        a=(Palette)startActivitySync(new Intent(ctx,Palette.class).setAction(Intent.ACTION_ASSIST).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        boolean phone="phone".equals(layout);
        ui(()->{
            a.prefs.edit().putBoolean("minimalHome",true).putBoolean("homeTasks",false)
                    .putBoolean("wxShow",true).remove("agendaEnabled").apply();
            Weather w=a.weatherPanel;
            w.hours.clear();w.point="55.68,12.57";w.place="Copenhagen";w.fetched=System.currentTimeMillis();
            long base=System.currentTimeMillis()/3600000*3600;
            for(int i=0;i<24;i++)w.hours.add(new Forecast.Hour(base+i*3600,5,21,39,
                    i<5?.8:0,i<5?70:5,i<5?"Rain":"Cloudy").humidity(80));
            a.set(phone?"":"12x4");a.update();
        });
        photo(phone?"phoneHome":"shortResult");
        ui(()->{
            if(!phone)check(a.list.getHeight()>0&&a.list.isShown(),"Result in short window");
            a.settings(0);
        });
        photo(layout+"Settings");
        ui(()->{
            View root=a.preferences.root;
            int[] xy=new int[2];root.getLocationOnScreen(xy);
            check(root.getWidth()>0&&root.getHeight()>0,"Visible settings");
            if(phone){
                int h=a.getWindowManager().getCurrentWindowMetrics().getBounds().height();
                check(xy[1]+root.getHeight()<=h-a.dp(64),"Settings clear of navigation");
            }
        });
        ui(()->{a.preferences.dismiss();a.organizer.edit(null,Book.Item.fresh(true,"Plan the next design review"));});
        photo(layout+"Editor");
        ui(()->{
            Bitmap sample=Bitmap.createBitmap(640,360,Bitmap.Config.ARGB_8888);
            sample.eraseColor(0xff136b69);
            android.graphics.Canvas c=new android.graphics.Canvas(sample);
            android.graphics.Paint ink=new android.graphics.Paint();
            ink.setColor(0xff8bf1dc);c.drawRect(320,0,640,180,ink);
            ink.setColor(0xff283357);c.drawRect(320,180,640,360,ink);
            ink.setColor(0xffb3a5ff);c.drawRect(0,180,320,360,ink);
            a.pictures.show(sample,false,0);
            a.pictures.active.pick();
        });
        photo(layout+"Studio");
        ui(()->{
            Studio st=a.pictures.active;
            studioBounds(st);
            check("#283357".equals(st.hex),"Center color");
            chord(st,KeyEvent.KEYCODE_ESCAPE,0);
            check(st.isShowing()&&!st.picking(),"Escape cancels tool");
            st.controls.get("Done").performClick();
            check(!st.isShowing(),"Done exits directly");
            a.finish();
        });
    }
    void studioBounds(Studio st){
        android.graphics.Rect bounds=a.getWindowManager().getCurrentWindowMetrics().getBounds();
        android.graphics.Insets bars=a.getWindowManager().getCurrentWindowMetrics().getWindowInsets()
                .getInsetsIgnoringVisibility(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
        int[] xy=new int[2];st.card.getLocationOnScreen(xy);
        int above=xy[1]-bars.top,below=bounds.height()-bars.bottom-xy[1]-st.card.getHeight();
        check(above>=a.dp(6)&&below>=a.dp(6)&&Math.abs(above-below)<=a.dp(4),
            "Centered image editor / top "+above+" bottom "+below);
        for(TextView t:st.controls.values()){
            android.graphics.Rect visible=new android.graphics.Rect();
            check(t.getLocalVisibleRect(visible)&&visible.height()>=t.getHeight()-1&&visible.width()>=t.getWidth()-1,
                "Fully visible "+t.getText());
        }
        if(bounds.width()<a.dp(570)&&bounds.width()<bounds.height())
            check(st.card.getHeight()<=bounds.height()*3/4,"Extra room for phone navigation");
        check(st.board.getHeight()>=a.dp(60),"Editing area visible");
    }
    void chord(Dialog d,int k,int flags){
        long t=SystemClock.uptimeMillis();
        for(int action:new int[]{0,1})d.dispatchKeyEvent(new KeyEvent(t,t,action,k,0,flags));
    }
    void imageAndAssistant()throws Exception{
        ui(()->{
            check(Assistant.hour(12,0,"am")==0&&Assistant.hour(12,0,"pm")==12&&Assistant.hour(13,0,"pm")==-1,"12-hour alarms");
            check(Assistant.hour(23,60,null)==-1&&Assistant.seconds(25,"hours")==-1,"Reject invalid time");
            check(Tiny.output("https://api.tinify.com/output/abc-123")&&!Tiny.output("https://wrong.invalid/output/test")
                &&!Tiny.output("https://api.tinify.com/output/../../evil"),"Confine TinyPNG downloads");
            a.set("timer 15 minutes tea");check(a.rows.get(0).name.startsWith("Timer"),"Timer intent preview");
            a.set("wake me up at 6:45 pm");check(a.rows.get(0).name.contains("18:45"),"Evening alarm");
            a.set("remind me in 5 minutes to check the oven");check(a.rows.get(0).name.equals("check the oven"),"Local reminder preview");
            a.set("sms 12345678 On my way");check(a.rows.get(0).sub.equals("On my way"),"Message draft");
            a.set("directions to Studio 4");check(a.rows.get(0).name.contains("Studio 4"),"Destination");
            a.companion.heard(new Intent().putStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS,
                new java.util.ArrayList<>(java.util.Arrays.asList("Set a timer for 10 minutes."))));
            check(a.rows.get(0).name.startsWith("Timer"),"Voice transcript preview");
            a.set("assist");
        });
        photo("assistantTools");
        ui(()->a.set("shot"));photo("captureOptions");
        ui(()->{
            Bitmap sample=Bitmap.createBitmap(1000,540,Bitmap.Config.ARGB_8888);
            android.graphics.Canvas c=new android.graphics.Canvas(sample);
            c.drawColor(0xff211d35);android.graphics.Paint paint=new android.graphics.Paint(1);
            paint.setTextSize(26);paint.setColor(0xff80e2d5);c.drawText("DESIGN REVIEW",75,98,paint);
            paint.setTextSize(53);paint.setColor(0xfff6f3ff);c.drawText("Studio workshop",75,190,paint);
            paint.setTextSize(34);c.drawText("Thursday    09:30 – 10:15",75,300,paint);
            c.drawText("Guest access     472 512",75,405,paint);
            a.pictures.show(sample,true,0);
        });
        waitForIdleSync();
        ui(()->{
            Studio st=a.pictures.active;
            chord(st,KeyEvent.KEYCODE_C,KeyEvent.META_ALT_ON);check(st.mode.equals("Crop"),"Alt+C");
            st.box.set(20,25,940,510);st.apply();check(st.crop.width()==920,"Crop");
            chord(st,KeyEvent.KEYCODE_Z,KeyEvent.META_CTRL_ON);check(st.crop.width()==1000,"Undo");
            st.select("Mark");st.box.set(63,261,477,313);st.apply();
            st.select("Redact");st.box.set(300,365,520,416);st.apply();
            Bitmap b=st.render();int pad=st.border();
            check(b.getPixel(pad+369,pad+395)==android.graphics.Color.BLACK&&b.getWidth()>1000,"Opaque redaction and shadow");b.recycle();
        });
        photo("imageEditor");
        ui(()->{
            Studio st=a.pictures.active;studioBounds(st);
            chord(st,KeyEvent.KEYCODE_I,KeyEvent.META_ALT_ON);
            check(st.picking(),"Alt+I color picker");
            st.sample(370,395);check("#000000".equals(st.hex),"Picker respects redaction");
            st.sample(20,25);check("#211D35".equals(st.hex),"Exact HEX");
            chord(st,KeyEvent.KEYCODE_DPAD_RIGHT,0);
            chord(st,KeyEvent.KEYCODE_DPAD_DOWN,KeyEvent.META_SHIFT_ON);
            check(st.px==21&&st.py==35,"One and ten pixel steps");
            st.sample(65,262);
        });
        photo("colorPicker");
        ui(()->{
            Studio st=a.pictures.active;
            String value=st.hex;chord(st,KeyEvent.KEYCODE_ENTER,0);
            check(!st.picking()&&st.isShowing(),"Copy keeps the editor open");
            ClipData clip=a.getSystemService(ClipboardManager.class).getPrimaryClip();
            check(clip!=null&&value.contentEquals(clip.getItemAt(0).getText()),"Copied HEX");
        });
        ui(()->a.pictures.active.export("JPEG"));
        until(()->!a.pictures.active.busy,"JPEG worker");
        ui(()->{
            Studio st=a.pictures.active;check(st.result!=null&&st.result.length()>0,"JPEG file");
            check(android.graphics.BitmapFactory.decodeFile(st.result.getPath())!=null,"Decode JPEG");
            chord(st,KeyEvent.KEYCODE_ENTER,KeyEvent.META_CTRL_ON);
            check(!st.isShowing(),"Ctrl+Enter closes without confirmation");
            a.set("color");check(a.rows.get(0).name.contains("screen color"),"Color command");
            a.set("");
        });
        report("Verified centered toolbar, picker, clipboard HEX, Ctrl+Enter, assistant command previews, image editor keys, crop, redaction, undo, shadow and JPEG");
    }
    void verify()throws Exception{
        Context ctx=getTargetContext();
        a=(Palette)startActivitySync(new Intent(ctx,Palette.class).setAction(Intent.ACTION_ASSIST).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        chat=a.chat;
        AtomicReference<Tour> guide=new AtomicReference<>();
        ui(()->{
            check(!Tour.first(a),"Assistant stays clear");
            Tour tour=new Tour(a);guide.set(tour);tour.page=1;tour.draw();tour.page=2;tour.draw();
        });
        photo("tourHome");
        ui(()->{
            guide.get().dialog.dismiss();a.set("awake");
            check(a.rows.get(0).name.equals("Get Stay Awake"),"Missing companion offers download");
        });
        photo("getAwake");
        imageAndAssistant();
        ShortcutGuide keys=new ShortcutGuide(a);
        AtomicReference<AlertDialog> how=new AtomicReference<>();
        ui(()->how.set(keys.show()));
        photo("keyboardGuide");
        ui(()->{
            check(keys.scroll.getHeight()>a.dp(100),"Shortcut guide has readable content");
            how.get().dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_DPAD_RIGHT));
            check(keys.page==1,"Arrow to Plan shortcuts");
            how.get().dismiss();
        });
        ui(()->a.set(""));
        ui(()->{
            check(a.rows.stream().anyMatch(r->r.name.equals("Calculator")),"Default home");
            int full=a.getWindow().getAttributes().height;
            a.prefs.edit().putBoolean("minimalHome",true).apply();a.update();
            check(a.rows.isEmpty()&&a.title.getVisibility()==View.GONE&&a.foot.getVisibility()==View.GONE,"Quiet home");
            check(a.getWindow().getAttributes().height<full,"Palette shrinks");
            a.activate();
            a.choose(3);
            check(a.rows.stream().anyMatch(r->r.name.equals("Convert currency")),"Tools stays available");
            a.choose(0);a.set("calculator");
            Palette.Row calc=a.rows.stream().filter(r->r.id.equals("tool:Calculator")).findFirst().get();
            a.pinRow(calc);a.set("");
            check(a.rows.size()==1&&a.rows.get(0).id.equals(calc.id),"Only manual pin appears");
            a.pinRow(a.rows.get(0));check(a.rows.isEmpty(),"Unpin last item");
            a.set("12x4");check(a.rows.get(0).name.equals("48"),"Instant calculation");
            a.set("");a.prefs.edit().remove("minimalHome").apply();a.update();
            check(a.rows.size()>1&&a.foot.getVisibility()==View.VISIBLE,"Restore home");
        });
        report("Verified Minimal mode, tools, typing, pinning and empty home");
        ui(()->{
            chat.transport=this::simulate;
            a.prefs.edit().putString("url","https://example.invalid/chat/completions").putString("model","Test conversation").apply();
            a.set("ai");key(KeyEvent.KEYCODE_SPACE,0);
            check(chat.page!=null&&a.raw().isEmpty(),"Space opens chat");
            key(KeyEvent.KEYCODE_ESCAPE,0);
            a.prefs.edit().putString("alias:tool:Ask AI","ask").apply();
            a.set("ask");a.query.append(" ");
            check(chat.page!=null&&a.raw().isEmpty(),"IME and custom AI alias");
            check(chat.page!=null&&chat.input.hasFocus()&&count.get()==0,"Empty chat");
        });
        Book.Item g=CloudTasks.parse(1,new JSONObject().put("id","abc").put("title","Call").put("due","2027-01-02T00:00:00Z").put("status","completed"));
        check(g.done&&g.date.equals("2027-01-02"),"Google task");
        JSONObject delta=CloudTasks.patch(g,g.values("Call","",g.date,false));
        check(delta.length()==1&&delta.getString("status").equals("needsAction"),"Reopen without overwriting fields");
        Book.Item ms=CloudTasks.parse(2,new JSONObject().put("id","d").put("title","Book").put("body",new JSONObject().put("content","notes")));
        JSONObject update=CloudTasks.patch(ms,ms.values("Book","notes","2027-01-02",true));
        check(update.getJSONObject("dueDateTime").getString("timeZone").equals("UTC")&&update.getString("status").equals("completed")&&!update.has("body"),"To Do patch");
        photo("chatHome");
        ui(()->{
            key(KeyEvent.KEYCODE_ESCAPE,0);
            a.set("ai How do I find my budget PDF?");key(KeyEvent.KEYCODE_ENTER,0);
        });
        until(()->chat.history.turns.size()==1,"direct send");
        ui(()->{
            check(chat.input.hasFocus(),"Focus after reply");
            enter("Can I preview it here?");
        });
        until(()->chat.history.turns.size()==2,"follow-up");
        photo("chat");
        ui(()->{
            chat.input.setText("Keep my draft");chat.input.setSelection(chat.input.length());
            key(KeyEvent.KEYCODE_ENTER,KeyEvent.META_SHIFT_ON);
            check(chat.input.getText().toString().endsWith("\n")&&chat.active==null,"Shift+Enter");
            key(KeyEvent.KEYCODE_ESCAPE,0);
            check(a.inline==null&&a.raw().isEmpty(),"search");
            key(KeyEvent.KEYCODE_J,KeyEvent.META_CTRL_ON);
            check(chat.input.getText().toString().equals("Keep my draft\n"),"draft");
            enter("Test failure");
            check(chat.active!=null,"Immediate keyboard send on resume");
        });
        until(()->!chat.error.isEmpty(),"offline");
        ui(()->{check(chat.history.turns.size()==2,"failure isolation");chat.start(chat.pending);});
        until(()->chat.history.turns.size()==3,"retry");
        ui(()->enter("Please stop"));
        until(()->count.get()==5,"started");
        ui(()->chat.send.performClick());
        SystemClock.sleep(1000);
        ui(()->{
            check(chat.active==null&&chat.history.turns.size()==3,"stop");
            a.prefs.edit().putString("model","Changed").apply();
            check(!chat.used()&&a.inline==null,"context isolation");
            try{
                Book b=a.organizer.book;
                Book.Item t=Book.Item.fresh(false,"Weekly review\nOrder a sample");
                b.change(null,java.util.Collections.singletonList(t));
                check(!b.loaded.contains("Weekly review"),"Encrypted storage");
                Book b2=new Book(a);
                check(b2.items.get(0).matches("sample"),"Body search after reload");
                b.change(b.items.get(0),java.util.Collections.singletonList(b.items.get(0).values("Plan","Changed","",false)));
                check(new Book(a).items.get(0).body.equals("Changed"),"Save edits");
                boolean stale=false;
                try{b2.change(null,java.util.Collections.singletonList(t));}catch(Exception e){stale=true;}
                check(stale,"Reject stale writes");
                JSONObject met=new JSONObject("{properties:{timeseries:[{time:'2026-09-10T12:00:00Z',data:{instant:{details:{air_temperature:10,relative_humidity:80,wind_speed:6,wind_speed_of_gust:11}},next_1_hours:{details:{precipitation_amount:0.6},summary:{symbol_code:'rain'}}}}]}}");
                Forecast.Hour hour=Weather.parse(0,met).get(0);
                check(Math.round(hour.apparent)==5,"MET shade estimate");
                check(hour.wet()&&hour.windy(25)&&Math.round(hour.wind)==22,"MET wind and rain");
                JSONObject om=new JSONObject("{hourly:{time:[3600,7200],temperature_2m:[12,13],apparent_temperature:[7,9],wind_speed_10m:[8,9],precipitation:[0,1],precipitation_probability:[0,70],wind_gusts_10m:[2,40],weather_code:[0,61]}}");
                Forecast.Hour next=Weather.parse(1,om).get(0);
                check(next.apparent==7,"Open-Meteo apparent hour");
                check(next.time==3600&&next.mm==1&&next.gust==40&&next.wind==8,"Open-Meteo preceding hour");
                long base=System.currentTimeMillis()/3600000*3600;
                Weather w=a.weatherPanel;
                w.point="55.68,12.57";w.place="Copenhagen";w.fetched=System.currentTimeMillis();
                double[] sample={.4,.85,1.3,.6,.1,0,0,0,.2,.4,0,0};
                double[] temperatures={11,10,9,8,7.5,8,9,10,11,12,13,14};
                double[] winds={18,22,17,14,12,10,9,13,15,12,10,8};
                for(int i=0;i<24;i++){
                    double mm=i<sample.length?sample[i]:0;
                    int at=Math.min(i,11);
                    w.hours.add(new Forecast.Hour(base+i*3600,temperatures[at],winds[at],i<2?39:winds[at]+12,mm,mm>0?70:5,mm>0?"Rain":"Cloudy").humidity(80));
                }
                long alarm=System.currentTimeMillis()+1800000;
                Book.Item call=Book.Item.fresh(true,"Call Alex").remind(alarm);
                b.change(null,java.util.Arrays.asList(Book.Item.fresh(true,"Review the workshop agenda"),call));
                check(new Book(a).items.get(1).alarm==alarm,"Persist alarm");
                a.set("");check(a.rows.get(0).name.equals("Call Alex"),"Upcoming first");
                Reminders.sync(a,b);
            }catch(Exception e){throw new AssertionError(e);}
        });
        photo("today");
        AtomicReference<AlertDialog> forecast=new AtomicReference<>();
        ui(()->{
            Weather w=a.weatherPanel;Forecast f=w.forecast();
            TextView result=new TextView(a);
            RainChart chart=new RainChart(a,f,f.timeline(w.hours),result);
            chart.select(2);check(result.getText().toString().contains("1.3 mm"),"Read selected bar");
            chart.onKeyDown(KeyEvent.KEYCODE_DPAD_RIGHT,null);
            check(result.getText().toString().contains("0.6 mm"),"Keyboard chart navigation");
            a.prefs.edit().putBoolean("wxMotion",false).apply();
            check(!w.motion(),"Disable animations");a.prefs.edit().remove("wxMotion").apply();
            Outlook graph=new Outlook(a,f,f.timeline(w.hours),result);
            graph.onKeyDown(KeyEvent.KEYCODE_DPAD_RIGHT,null);
            check(graph.selected==1&&graph.slots[1].mm==.85,"Shared forecast cursor");
            forecast.set(w.details());
        });
        photo("forecastDetails");
        ui(()->{
            AlertDialog dialog=forecast.get();
            check("Alt+S".equals(Keycaps.key(dialog.getButton(-2))),"Forecast settings label");
            chord(dialog,KeyEvent.KEYCODE_S,KeyEvent.META_ALT_ON);
        });
        until(()->a.inSettings()&&a.preferences.page==10,"Forecast settings shortcut");
        ui(()->a.preferences.dismiss());
        report("Verified companion discovery, tour replay, weather motion preference and hourly precipitation controls");
        agenda();
        ui(()->{
            try{
                a.activate();
                check(a.organizer.book.items.get(0).done&&a.organizer.book.items.get(0).alarm==0,"Remove reminder on completion");
                a.set("notes plan");a.activate();
            }catch(Exception e){throw new AssertionError(e);}
        });
        photo("noteEdit");
        delivery();
        checkLiveWeather(0);checkLiveWeather(1);
        ui(()->{
            a.finish();
        });
        check(problem==null,"payload");
    }
    @Override public void onStart(){
        Bundle out=new Bundle();
        try{if(layout==null)verify();else layouts();out.putString("result","ASTER_CHAT_OK");finish(Activity.RESULT_OK,out);}
        catch(Throwable e){out.putString("result",android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,out);}
    }
}

package io.github.intensivefootcream.aster;

import android.app.*;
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
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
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
    void verify()throws Exception{
        Context ctx=getTargetContext();
        a=(Palette)startActivitySync(new Intent(ctx,Palette.class).setAction(Intent.ACTION_ASSIST).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        chat=a.chat;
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
                JSONObject met=new JSONObject("{properties:{timeseries:[{time:'2026-09-10T12:00:00Z',data:{instant:{details:{air_temperature:10,wind_speed:6,wind_speed_of_gust:11}},next_1_hours:{details:{precipitation_amount:0.6},summary:{symbol_code:'rain'}}}}]}}");
                Forecast.Hour hour=Weather.parse(0,met).get(0);
                check(hour.wet()&&hour.windy(25)&&Math.round(hour.wind)==22,"MET wind and rain");
                JSONObject om=new JSONObject("{hourly:{time:[3600,7200],temperature_2m:[12,13],wind_speed_10m:[8,9],precipitation:[0,1],precipitation_probability:[0,70],wind_gusts_10m:[2,40],weather_code:[0,61]}}");
                Forecast.Hour next=Weather.parse(1,om).get(0);
                check(next.time==3600&&next.mm==1&&next.gust==40&&next.wind==8,"Open-Meteo preceding hour");
                long base=System.currentTimeMillis()/3600000*3600;
                Weather w=a.weatherPanel;
                w.place="Copenhagen";w.fetched=System.currentTimeMillis();
                for(int i=0;i<24;i++)w.hours.add(new Forecast.Hour(base+i*3600,11,18,i<2?39:28,i==0?.4:0,i==0?70:5,i==0?"Rain":"Cloudy"));
                long alarm=System.currentTimeMillis()+1800000;
                Book.Item call=Book.Item.fresh(true,"Call Alex").remind(alarm);
                b.change(null,java.util.Arrays.asList(Book.Item.fresh(true,"Review the workshop agenda"),call));
                check(new Book(a).items.get(1).alarm==alarm,"Persist alarm");
                a.set("");check(a.rows.get(0).name.equals("Call Alex"),"Upcoming first");
                Reminders.sync(a,b);
            }catch(Exception e){throw new AssertionError(e);}
        });
        photo("today");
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
        try{verify();out.putString("result","ASTER_CHAT_OK");finish(Activity.RESULT_OK,out);}
        catch(Throwable e){out.putString("result",android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,out);}
    }
}

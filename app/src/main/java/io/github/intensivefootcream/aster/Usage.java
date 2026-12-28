package io.github.intensivefootcream.aster;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.service.voice.VoiceInteractionService;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import static android.view.ViewGroup.LayoutParams.*;

final class Usage {
    static final String[] PACKAGES={"com.openai.chatgpt","com.anthropic.claude"};
    static final String[] NAMES={"ChatGPT","Claude"};
    static final String SHOW="showUsage",STAMP="usageUpdated";
    final Palette a;
    final SharedPreferences p;
    Usage(Palette a){this.a=a;p=a.prefs;}
    static int provider(String pkg){return Arrays.asList(PACKAGES).indexOf(pkg);}
    static String key(int provider,int window){return "meter."+provider+"."+window;}
    static boolean save(Context c,String pkg,String text){
        int i=provider(pkg);
        if(i<0||!UsageAssist.enabled(c))return false;
        ZonedDateTime now=ZonedDateTime.now();
        Allowance.Reading[] readings=Allowance.parse(text,now);
        if(readings[0]==null&&readings[1]==null)return false;
        SharedPreferences.Editor edit=c.getSharedPreferences("aster",0).edit();
        long stamp=now.toInstant().toEpochMilli();
        for(int w=0;w<2;w++){
            String k=key(i,w);Allowance.Reading r=readings[w];
            // Replace both windows together so a different account cannot inherit an old limit.
            if(r==null)edit.remove(k).remove(k+".time");
            else edit.putInt(k,r.used).putLong(k+".time",r.reset);
        }
        edit.putLong("meter."+i,stamp).putLong(STAMP,stamp).apply();
        return true;
    }
    boolean visible(){return p.getBoolean(SHOW,false);}
    void clear(){
        SharedPreferences.Editor e=p.edit();
        for(String k:p.getAll().keySet())if(k.startsWith("meter.")||k.equals(STAMP))e.remove(k);
        e.apply();a.resize();
    }
    void toggle(boolean on){
        p.edit().putBoolean(UsageAssist.ENABLED,on).putBoolean(SHOW,on).apply();
        UsageAssist.policy(a);
        if(!on)clear();
        a.set("");a.resize();a.redraw();
    }
    void launch(int i){
        Intent intent=a.getPackageManager().getLaunchIntentForPackage(PACKAGES[i]);
        if(intent==null){a.toast("Open "+NAMES[i]+" on this device");return;}
        try{a.startActivity(intent);}catch(Exception e){a.toast("Could not open "+NAMES[i]);}
    }
    void menu(){
        boolean enabled=UsageAssist.enabled(a);
        boolean active=VoiceInteractionService.isActiveService(a,new ComponentName(a,UsageAssist.class));
        if(!enabled){
            a.dialog("AI usage on Home").setMessage(Build.VERSION.SDK_INT<31?
                "Usage readings require Android 12 or later.":
                "Choose Aster as your digital assistant and allow screen text. Open Settings → Usage in ChatGPT or Claude, then invoke Aster with your assistant gesture or key.\n\nAndroid can provide the current screen text. Aster checks only these two apps and keeps percentages, reset times and reading times locally. No screenshots, passwords or message history are saved.\n\nRefresh by invoking Aster on Usage again. Opening the icon alone cannot refresh it.")
                .setNegativeButton("Cancel",null).setPositiveButton(Build.VERSION.SDK_INT>=31?"Enable":"Done",(d,i)->{
                    if(Build.VERSION.SDK_INT<31)return;
                    toggle(true);
                    if(!active)a.assistantSettings();
                }).show();
            return;
        }
        LinkedHashMap<String,Runnable> items=new LinkedHashMap<>();
        if(!active)items.put("Choose Aster as digital assistant",a::assistantSettings);
        for(int i=0;i<2;i++){
            int index=i;
            items.put("Open "+NAMES[i]+"   ·   "+age(i,System.currentTimeMillis()),()->launch(index));
        }
        items.put("Readings and reset times",this::details);
        items.put(visible()?"Hide on Home":"Show on Home",()->{
            p.edit().putBoolean(SHOW,!visible()).apply();a.resize();a.redraw();
        });
        items.put("Assistant settings",a::assistantSettings);
        items.put("Turn off and clear readings",()->toggle(false));
        a.menu("AI usage",items);
    }
    void details(){
        StringBuilder text=new StringBuilder("Open Settings → Usage in the provider app, then invoke Aster. Only readable English labels are supported. These are last seen values, not background readings.\n");
        DateTimeFormatter fmt=DateTimeFormatter.ofPattern("EEE d MMM, HH:mm",Locale.getDefault());
        long now=System.currentTimeMillis();
        for(int i=0;i<2;i++){
            text.append("\n").append(NAMES[i]).append("   ·   ").append(age(i,now)).append("\n");
            for(int w=0;w<2;w++){
                String k=key(i,w);if(!p.contains(k))continue;
                long reset=p.getLong(k+".time",0);
                text.append(w==0?"5 hours":"Weekly").append("   ·   ").append(p.getInt(k,0)).append("% used   ·   ");
                text.append(reset==0?"Reset time unavailable":(reset<=now?"Expired ":"Resets ")+fmt.format(Instant.ofEpochMilli(reset).atZone(ZoneId.systemDefault()))).append("\n");
            }
        }
        a.dialog("Subscription readings").setMessage(text).setPositiveButton("Done",null).show();
    }
    String age(int i,long now){
        long time=p.getLong("meter."+i,0);
        if(time==0)return "No reading";
        long min=Math.max(0,now-time)/60000;
        return min==0?"Just now":min<60?min+"m ago":min<1440?min/60+"h ago":min/1440+"d ago";
    }
    boolean ready(int i){return p.contains("meter."+i);}
    final Runnable tick=new Runnable(){
        public void run(){
            if(!a.meter.isShown())return;
            View v=a.meter.getChildAt(0);
            if(v instanceof Strip){((Strip)v).bind();a.ui.postDelayed(this,15000);}
        }
    };
    void render(){
        a.ui.removeCallbacks(tick);
        LinearLayout l=a.meter;l.removeAllViews();l.setVisibility(View.GONE);
        if(!visible()||a.filter!=0||!a.raw().isEmpty()||a.maxHeight<338)return;
        l.setVisibility(View.VISIBLE);
        Strip strip=new Strip();l.addView(strip,a.lp(MATCH_PARENT,WRAP_CONTENT,0));
        a.home.usage=strip;strip.setTag("usage");
        a.click(strip,"AI usage",this::menu);strip.bind();
        a.ui.postDelayed(tick,30000);
    }
    final class Strip extends LinearLayout {
        Strip(){super(a);setOrientation(VERTICAL);
            setPadding(a.dp(13),a.dp(10),a.dp(13),a.dp(11));
            setBackground(a.bg(a.tint(a.accent,a.dark?17:12),17,a.tint(a.accent,50)));
        }
        TextView label(String text,float size,int ink,boolean bold){
            TextView t=a.label(text,size,ink,bold);
            t.setAutoSizeTextTypeUniformWithConfiguration(9,Math.round(size),1,android.util.TypedValue.COMPLEX_UNIT_SP);
            t.setMaxLines(1);return t;
        }
        void bind(){
            removeAllViews();
            long now=System.currentTimeMillis();
            StringBuilder desc=new StringBuilder("AI usage. ");
            LinearLayout row=a.bar(false);addView(row);
            if(!ready(0)&&!ready(1)){
                row.addView(a.glyph(R.drawable.ai,a.accent,3),a.lp(26,26,0));a.gap(row,10);
                LinearLayout lines=a.bar(true);
                lines.addView(a.label("AI usage   ·   ChatGPT and Claude",13,a.fg,true));
                TextView hint=a.label("Invoke Aster on Settings → Usage to sync",12,a.muted,false);
                hint.setSingleLine(false);lines.addView(hint);
                row.addView(lines,a.lp(0,WRAP_CONTENT,1));row.addView(a.label("›",19,a.accent,true));
                setContentDescription("Set up usage readings for ChatGPT and Claude");return;
            }
            for(int i=0;i<2;i++){
                if(i==1&&ready(0)&&ready(1)){
                    a.gap(row,13);View rule=new View(a);rule.setBackgroundColor(a.edge);row.addView(rule,new LayoutParams(1,MATCH_PARENT));a.gap(row,13);
                }
                if(!ready(i))continue;
                int hue=a.color(i==0?1:4);
                LinearLayout group=a.bar(true),name=a.bar(false);
                row.addView(group,a.lp(0,WRAP_CONTENT,1));group.addView(name);
                View dot=new View(a);dot.setBackground(a.bg(hue,4,0));name.addView(dot,a.lp(7,7,0));a.gap(name,6);
                name.addView(label(NAMES[i],14,a.fg,true),a.lp(0,19,1));
                TextView ageLabel=label(age(i,now),11,a.muted,false);
                ageLabel.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
                name.addView(ageLabel,a.lp(55,18,0));
                desc.append(NAMES[i]+" "+age(i,now)+". ");
                for(int w=0;w<2;w++){
                    String k=key(i,w);
                    if(!p.contains(k))continue;
                    long reset=p.getLong(k+".time",0);
                    boolean stale=reset>0?reset<=now:now-p.getLong("meter."+i,0)>=(w==0?5:168)*3600000L;
                    int used=p.getInt(k,0);
                    String time=stale?"Refresh":Allowance.left(reset,now);
                    String caption=(w==0?"5h":"Week")+(stale?"":"   "+(100-used)+"% left");
                    desc.append(caption+"   "+time+". ");
                    LinearLayout numbers=a.bar(false);a.gap(group,5);group.addView(numbers);
                    numbers.addView(label(caption,12,a.fg,true),a.lp(0,17,1));
                    TextView timer=label(time,12,stale?a.muted:hue,true);
                    timer.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
                    numbers.addView(timer,a.lp(51,17,0));
                    a.gap(group,3);
                    int color=100-used<=15?a.color(3):hue;
                    group.addView(new View(a){
                        Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
                        protected void onDraw(Canvas c){
                            float h=getHeight(),r=h/2f;
                            ink.setColor(a.tint(hue,42));c.drawRoundRect(0,0,getWidth(),h,r,r,ink);
                            if(!stale&&used<100){
                                ink.setColor(color);c.drawRoundRect(0,0,getWidth()*(100-used)/100f,h,r,r,ink);
                            }
                        }
                    },a.lp(MATCH_PARENT,5,0));
                }
            }
            setContentDescription(desc.toString());
        }
    }
}

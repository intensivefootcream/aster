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
    final UsageFiles files;
    Usage(Palette a){this.a=a;p=a.prefs;files=new UsageFiles(this);}
    ImageView logo(int i){
        ImageView mark=new ImageView(a);
        mark.setImageResource(i==1?R.drawable.claude:a.dark?R.drawable.chatgpt_white:R.drawable.chatgpt_black);
        mark.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        mark.setScaleType(ImageView.ScaleType.FIT_CENTER);return mark;
    }
    static int provider(String pkg){return Arrays.asList(PACKAGES).indexOf(pkg);}
    static String key(int provider,int window){return "meter."+provider+"."+window;}
    static boolean save(Context c,String pkg,String text){
        int i=provider(pkg);
        if(i<0||!UsageAssist.enabled(c))return false;
        return store(c,i,text,false);
    }
    static boolean store(Context c,int i,String text,boolean selection){
        if(i<0||i>1||text==null||text.length()>12000)return false;
        ZonedDateTime now=ZonedDateTime.now();
        Allowance.Reading[] readings=Allowance.parse(text,now);
        if(readings[0]==null&&readings[1]==null)return false;
        commit(c,i,readings,now.toInstant().toEpochMilli(),selection,selection?"Selection":"Assistant");
        return true;
    }
    static void commit(Context c,int i,Allowance.Reading[] readings,long stamp,boolean selection,String source){
        SharedPreferences.Editor edit=c.getSharedPreferences("aster",0).edit();
        for(int w=0;w<2;w++){
            String k=key(i,w);Allowance.Reading r=readings[w];
            // Replace both windows together so a different account cannot inherit an old limit.
            if(r==null)edit.remove(k).remove(k+".time");
            else edit.putInt(k,r.used).putLong(k+".time",r.reset);
        }
        if(selection)edit.putBoolean(SHOW,true);
        edit.putString("meter."+i+".source",source).putLong("meter."+i,stamp).putLong(STAMP,System.currentTimeMillis()).apply();
    }
    // A browser share does not prove which account it came from. Always ask before writing.
    AlertDialog shared;
    boolean offerShared(String text){
        if(text==null||text.length()>12000||!text.contains("%"))return false;
        ZonedDateTime now=ZonedDateTime.now();
        long stamp=now.toInstant().toEpochMilli();
        Allowance.Reading[] values=Allowance.parse(text,now);
        if(values[0]==null&&values[1]==null)return false;
        StringBuilder preview=new StringBuilder("Choose the provider for this selection. Its previous Home reading will be replaced.\n");
        for(int w=0;w<2;w++){
            Allowance.Reading r=values[w];if(r==null)continue;
            preview.append(w==0?"\n5 hours":"\nWeekly").append("   ·   ").append(100-r.used).append("% left");
            if(r.reset>0)preview.append("   ·   ").append(Allowance.left(r.reset,stamp));
        }
        if(dashboard!=null)dashboard.dismiss();
        if(shared!=null)shared.dismiss();
        shared=a.dialog("Save usage to Home?").setMessage(preview)
            .setNegativeButton("Cancel",null)
            .setNeutralButton("Claude",(x,i)->confirmShared(1,values,stamp))
            .setPositiveButton("ChatGPT",(x,i)->confirmShared(0,values,stamp)).create();
        shared.setOnDismissListener(x->{if(shared==x)shared=null;});
        shared.show();
        return true;
    }
    void confirmShared(int index,Allowance.Reading[] values,long stamp){
        if(p.getLong("meter."+index,0)>stamp){a.toast("A newer reading is already on Home.");return;}
        commit(a,index,values,stamp,true,"Shared text");
        a.set("");a.resize();a.toast(NAMES[index]+" usage saved to Home");
    }
    boolean visible(){return p.getBoolean(SHOW,false);}
    void clear(){
        files.disconnect(0);files.disconnect(1);
        SharedPreferences.Editor e=p.edit();
        for(String k:p.getAll().keySet())if(k.startsWith("meter.")||k.equals(STAMP))e.remove(k);
        e.apply();a.resize();
    }
    void toggle(boolean on){
        p.edit().putBoolean(UsageAssist.ENABLED,on).putBoolean("usageBrowser",on).putBoolean(SHOW,on).apply();
        UsageAssist.policy(a);
        if(!on)clear();
        a.set("");a.resize();a.redraw();
    }
    void launch(int i){
        Intent intent=a.getPackageManager().getLaunchIntentForPackage(PACKAGES[i]);
        if(intent==null){a.toast("Open "+NAMES[i]+" on this device");return;}
        try{a.startActivity(intent);}catch(Exception e){a.toast("Could not open "+NAMES[i]);}
    }
    void menu(){open(p.getInt("usagePanel",2));}
    UsageDashboard dashboard;
    void open(int mode){
        if(dashboard!=null&&dashboard.isShowing())return;
        dashboard=new UsageDashboard(a,mode);
        dashboard.setOnDismissListener(x->{if(dashboard==x)dashboard=null;});
        dashboard.show();
    }
    void manage(){
        LinkedHashMap<String,Runnable> items=new LinkedHashMap<>();
        items.put("Link local usage files",files::menu);
        items.put("Last readings and reset times",this::details);
        items.put(visible()?"Hide on Home":"Show on Home",()->{
            p.edit().putBoolean(SHOW,!visible()).apply();a.resize();a.redraw();
        });
        if(Build.VERSION.SDK_INT>=31){
            if(!UsageAssist.enabled(a))items.put("Enable assistant reader",this::enable);
            else{
                items.put("Assistant settings",a::assistantSettings);
                boolean browsers=p.getBoolean("usageBrowser",false);
                items.put((browsers?"Disable":"Allow")+" Chrome and Samsung Internet usage pages",
                    ()->p.edit().putBoolean("usageBrowser",!browsers).apply());
                items.put("Disable assistant reader",()->{
                    p.edit().putBoolean(UsageAssist.ENABLED,false).apply();UsageAssist.policy(a);
                });
                for(int i=0;i<2;i++){
                    int index=i;
                    items.put("Open "+NAMES[i]+" app",()->launch(index));
                }
            }
        }
        items.put("Turn off and clear readings",()->toggle(false));
        a.menu("AI usage on Home",items);
    }
    void enable(){
        a.dialog("Assistant reader").setMessage("Allow Android to share screen text when you invoke Aster. Aster checks usage labels in ChatGPT, Claude and Chrome and Samsung Internet on their usage pages. It saves percentages, deadlines and reading times on this device.\n\nChoose Aster as your digital assistant. With Usage visible, press the assistant key to refresh Home.")
            .setNegativeButton("Cancel",null).setPositiveButton("Enable",(d,i)->{
                toggle(true);
                if(!VoiceInteractionService.isActiveService(a,new ComponentName(a,UsageAssist.class)))a.assistantSettings();
            }).show();
    }
    void details(){
        StringBuilder text=new StringBuilder("Select the English usage labels and percentages on a dashboard, then choose Save to Home. Readings are snapshots.\n");
        DateTimeFormatter fmt=DateTimeFormatter.ofPattern("EEE d MMM, HH:mm",Locale.getDefault());
        long now=System.currentTimeMillis();
        for(int i=0;i<2;i++){
            text.append("\n").append(NAMES[i]).append("   ·   ").append(p.getString("meter."+i+".source","")).append("   ·   ").append(age(i,now)).append("\n");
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
            files.read(false);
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
                row.addView(logo(0),a.lp(20,20,0));a.gap(row,6);row.addView(logo(1),a.lp(20,20,0));a.gap(row,10);
                LinearLayout lines=a.bar(true);
                lines.addView(a.label("AI usage   ·   ChatGPT and Claude",13,a.fg,true));
                TextView hint=a.label("Open dashboards to update Home",12,a.muted,false);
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
                name.addView(logo(i),a.lp(18,18,0));a.gap(name,6);
                String brand=i==0&&"Codex".equals(p.getString("meter.0.source",""))?"Codex":NAMES[i];
                name.addView(label(brand,14,a.fg,true),a.lp(0,19,1));
                TextView ageLabel=label(age(i,now),11,a.muted,false);
                ageLabel.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);
                name.addView(ageLabel,a.lp(55,18,0));
                desc.append(brand+" "+age(i,now)+". ");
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

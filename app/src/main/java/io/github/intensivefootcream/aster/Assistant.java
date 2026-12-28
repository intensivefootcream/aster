package io.github.intensivefootcream.aster;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.provider.AlarmClock;
import android.provider.Settings;
import android.speech.RecognizerIntent;
import android.view.*;
import java.util.*;
import java.util.regex.*;
import static io.github.intensivefootcream.aster.R.drawable.*;

/** Local interpretation only. Voice and text both end at a row the user must activate. */
final class Assistant {
    static final int SPEAK=174;
    final Palette a;
    Assistant(Palette a){this.a=a;}
    void add(String name,String hint,int icon,String action,Runnable run){
        a.rows.add(new Palette.Row(name,hint,action,icon,icon==clock?4:icon==camera?5:1,run));
    }
    void example(String q,String label,int icon){add(label,q,icon,"Try",()->a.set(q));}
    void voice(){
        Intent i=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true).putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1)
            .putExtra(RecognizerIntent.EXTRA_PROMPT,"Say a command. Review it in Aster before running.");
        try{a.startActivityForResult(i,SPEAK);}catch(Exception e){a.toast("No speech recognizer available. Type a command instead.");}
    }
    void heard(Intent data){
        ArrayList<String> words=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if(words!=null&&!words.isEmpty()&&words.get(0)!=null){
            String phrase=words.get(0).trim().replaceFirst("[.!?]$","");
            if(phrase.length()>500){a.toast("Try a shorter voice command");return;}
            a.set(phrase);a.query.requestFocus();a.query.selectAll();
        }
    }
    void catalog(){
        a.commands.add(new Palette.Row("Screenshot","shot   ·   Ctrl+Shift+S   ·   Capture and edit","Choose",camera,5,()->a.set("shot")).id("shot"));
        a.commands.add(new Palette.Row("Color picker","color   ·   Sample a screen pixel and copy its HEX value","Pick",camera,1,()->Snapshot.request(a,false,false,true)).id("color"));
        a.commands.add(new Palette.Row("Compress or edit image","compress   ·   Local JPEG or TinyPNG","Pick",camera,2,a.pictures::choose).id("compress"));
        a.commands.add(new Palette.Row("Assistant actions","assist   ·   Voice, timers, reminders and directions","Open",bolt,0,()->a.set("assist")).id("assist"));
        a.commands.add(new Palette.Row("Voice input","Ctrl+M   ·   Review the transcript before running","Speak",volume,3,this::voice).id("voice"));
    }
    void capture(boolean frame,boolean delay){Snapshot.request(a,delay,frame,false);}
    void shots(boolean shadow){
        String hint=Build.VERSION.SDK_INT>=34?"Choose an app or the full display in Android":"Full screen · crop to a window in the editor";
        add(shadow?"Capture with window shadow":"Take a screenshot",hint,camera,"Capture",()->capture(shadow,false));
        if(!shadow)add("Window with shadow","Choose one app if offered · shadow is editable",box,"Capture",()->capture(true,false));
        add("Capture after 3 seconds","Delay starts after Android approval",clock,"Capture",()->capture(shadow,true));
        add("Pick a screen color","Magnify and copy a HEX value",camera,"Pick",()->Snapshot.request(a,false,false,true));
        add("Edit an existing image","Crop, highlight, redact, compress or share",file,"Pick",a.pictures::choose);
        add("TinyPNG key","Optional · only used after upload confirmation",sliders,"Set up",a.pictures::setup);
    }
    void directory(){
        add("Speak a command","Ctrl+M   ·   Android speech service may use the network",volume,"Speak",this::voice);
        example("timer 15 minutes tea","Start a timer",clock);example("alarm 07:30","Set an alarm",clock);
        example("remind me in 20 minutes to call Alex","Schedule a reminder",clock);
        example("directions to Copenhagen Central Station","Get directions",globe);
        example("call ","Open the dialler",link);example("sms ","Draft a text message",text);
        example("email ","Draft an email",text);example("open ","Find an app",box);
        example("battery","Check battery and charging",bolt);example("shot","Take a screenshot",camera);
        example("wifi","Internet controls",sliders);example("wx","Weather",weather);
        example("agenda","My calendar",calendar);
        add("Default assistant","Review Android’s assistant selection",sliders,"Settings",a::assistantSettings);
    }
    static final Pattern DURATION=Pattern.compile("(?i)^(?:set (?:a )?|start (?:a )?)?(timer(?: for)?|remind me in) +(\\d{1,5}) *(seconds?|secs?|s|minutes?|mins?|m|hours?|hrs?|h)\\b(?: +(?:to +)?(.*))?$");
    static final Pattern ALARM=Pattern.compile("(?i)^(?:(?:set (?:an? )?)?alarm(?: for| at)?|wake me (?:up )?at) +(\\d{1,2})(?::(\\d{2}))?(?: *(am|pm)\\b)?(?: +(.*))?$");
    static int seconds(int n,String unit){
        String u=unit.toLowerCase(Locale.ROOT);
        long value=(long)n*(u.startsWith("h")?3600:u.startsWith("m")?60:1);
        return value>0&&value<=86400?(int)value:-1;
    }
    static int hour(int h,int min,String suffix){
        if(min<0||min>59)return -1;
        if(suffix==null)return h>=0&&h<24?h:-1;
        return h>0&&h<=12?h%12+("pm".equalsIgnoreCase(suffix)?12:0):-1;
    }
    void request(String title,String summary,int icon,Intent intent){
        add(title,summary,icon,"Open",()->a.launch(intent));
    }
    boolean handle(String s){
        String lower=s.toLowerCase(Locale.ROOT),cmd=Command.key(s),arg=Command.tail(s);
        if(lower.equals("assist")||lower.equals("assistant actions")){directory();return true;}
        if(lower.matches("(?:take (?:a )?)?(?:shot|screenshot)(?: window)?")){
            shots(lower.endsWith("window"));return true;
        }
        if(lower.matches("colou?r( picker)?|eyedropper")){
            add("Pick a screen color","Move with arrows or drag  ·  Enter copies HEX",camera,"Pick",()->Snapshot.request(a,false,false,true));
            add("Choose an image","Use Alt+I in the editor",file,"Pick",a.pictures::choose);
            return true;
        }
        if(lower.equals("compress")||lower.equals("tinypng")||lower.equals("edit image")){
            add("Choose an image","Pick a file, then use Shrink  ·  Alt+T",camera,"Pick",a.pictures::choose);
            add("TinyPNG key",a.prefs.contains(Tiny.KEY)?"Key saved · replace or remove":"Set up your personal developer key",sliders,"Settings",a.pictures::setup);
            return true;
        }
        if(lower.equals("voice")||lower.equals("speak")){
            add("Speak a command","Android speech service may use the network · review before running",volume,"Speak",this::voice);return true;
        }
        if(lower.startsWith("open ")&&!arg.isEmpty()){add("Find app   ·   "+arg,"Review matching installed apps",box,"Find",()->a.set("app "+arg));return true;}
        if(lower.equals("battery")||lower.matches("(what is|what's) (my |the )?battery( level)?\\??")){
            BatteryManager b=a.getSystemService(BatteryManager.class);int charge=b.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
            request("Battery"+(charge>=0&&charge<=100?"   ·   "+charge+"%":""),b.isCharging()?"Charging":"On battery power",bolt,new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS));return true;
        }
        if(lower.matches("wifi|wi-fi|internet settings")){
            request("Internet controls","Android connection settings",sliders,new Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY));return true;
        }
        if(lower.equals("alarms")){request("View alarms","Open Clock",clock,new Intent(AlarmClock.ACTION_SHOW_ALARMS));return true;}
        Matcher m=DURATION.matcher(s);
        if(m.matches()){
            int sec=seconds(Integer.parseInt(m.group(2)),m.group(3));
            String label=m.group(4)==null?"":m.group(4).trim();
            if(sec<1){example("timer 10m","Choose a duration between 1 second and 24 hours",clock);return true;}
            if(m.group(1).equalsIgnoreCase("remind me in")){
                String title=label.isEmpty()?"Reminder":label;
                add(title,"In "+m.group(2)+" "+m.group(3)+"  ·  Check the time and save",clock,"Review",()->
                    a.organizer.edit(null,Book.Item.fresh(true,title).remind(System.currentTimeMillis()+sec*1000L)));
            }else{
                Intent i=new Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH,sec)
                        .putExtra(AlarmClock.EXTRA_SKIP_UI,false).putExtra(AlarmClock.EXTRA_MESSAGE,label);
                request("Timer   ·   "+m.group(2)+" "+m.group(3),label.isEmpty()?"Open Clock":label,clock,i);
            }
            return true;
        }
        m=ALARM.matcher(s);
        if(m.matches()){
            int minute=m.group(2)==null?0:Integer.parseInt(m.group(2));
            int h=hour(Integer.parseInt(m.group(1)),minute,m.group(3));
            if(h<0){example("alarm 07:30","Check the alarm time",clock);return true;}
            String label=m.group(4)==null?"":m.group(4);
            request(String.format(Locale.ROOT,"Alarm   ·   %02d:%02d",h,minute),label.isEmpty()?"Open Clock":label,clock,
                new Intent(AlarmClock.ACTION_SET_ALARM).putExtra(AlarmClock.EXTRA_HOUR,h).putExtra(AlarmClock.EXTRA_MINUTES,minute)
                    .putExtra(AlarmClock.EXTRA_MESSAGE,label).putExtra(AlarmClock.EXTRA_SKIP_UI,false));
            return true;
        }
        if(cmd.equals("timer")||cmd.equals("alarm")){
            if(cmd.equals("timer"))example("timer 10m","Type a duration and optional label",clock);
            else example("alarm 07:30","Type a time and optional label",clock);
            return true;
        }
        if(cmd.equals("directions")||cmd.equals("map")||cmd.equals("navigate")){
            String target=arg.replaceFirst("(?i)^to +","");
            if(target.isEmpty()){example("map ","Enter a destination",globe);return true;}
            String q=Uri.encode(target);
            if(!cmd.equals("map"))request("Directions to "+target,"Open in Maps",globe,new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.google.com/maps/dir/?api=1&destination="+q)));
            request("Find "+target,"Choose a map app",globe,new Intent(Intent.ACTION_VIEW,Uri.parse("geo:0,0?q="+q)));return true;
        }
        if(cmd.equals("call")||cmd.equals("dial")){
            String number=arg.replaceAll("[ ()-]","");
            if(!number.matches("[+]?\\d{2,18}"))example("call ","Enter a phone number",link);
            else request("Dial "+number,"Review in the phone app",link,new Intent(Intent.ACTION_DIAL,Uri.fromParts("tel",number,null)));
            return true;
        }
        if(cmd.equals("sms")||cmd.equals("email")){
            String dest=arg.split(" ",2)[0];boolean mail=cmd.equals("email");
            if(mail?!dest.matches("[^@\\s?#]+@[^@\\s?#]+"):!dest.matches("[+]?\\d{2,18}")){
                example(cmd+" ",mail?"Enter an email address, then your text":"Enter a number, then your text",text);return true;
            }
            String body=Command.tail(arg);
            Intent i=new Intent(Intent.ACTION_SENDTO,Uri.fromParts(mail?"mailto":"smsto",dest,null));
            if(mail)i.putExtra(Intent.EXTRA_TEXT,body);else i.putExtra("sms_body",body);
            request("Draft to "+dest,body.isEmpty()?"Review before sending":body,text,i);return true;
        }
        return false;
    }
}

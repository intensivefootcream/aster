package io.github.intensivefootcream.aster;

import android.app.*;
import android.content.*;
import android.media.AudioManager;
import android.net.Uri;
import java.util.*;
import static android.media.AudioManager.*;
import static io.github.intensivefootcream.aster.R.drawable.*;

final class Controls {
    static final String AWAKE="app.stayawake";
    final Palette a;
    final AudioManager audio;
    Controls(Palette a){this.a=a;audio=a.getSystemService(AudioManager.class);}
    void add(String name,String hint,String action,int icon,int hue,Runnable r){
        a.rows.add(new Palette.Row(name,hint,action,icon,hue,r));
    }
    void menu(){
        a.tool("Media volume","vol 40  ·  vol +10  ·  mute",volume,2,"vol ");
        a.tool("Stay Awake","Keep the screen on   ·   Optional app   ·   awake 30",coffee,4,"awake ");
        a.tool("Send to SongHop","song + Enter for a copied link",song,3,"song ");
        a.tool("Lock screen","lock  ·  Requires Android approval",lock,5,"lock");
        a.commands.add(new Palette.Row("Command aliases","Type f, pv, vol, awake or song","Show",bolt,1,()->a.set("aliases")).id("aliases"));
    }
    boolean command(String cmd,String arg){
        String lower=arg.toLowerCase(Locale.ROOT);
        switch(cmd){
            case "vol": sound(lower);break;
            case "mute":case "unmute": if(!arg.isEmpty())return false;sound(cmd);break;
            case "awake": awake(lower);break;
            case "song":
                if(arg.isEmpty())add("Send copied link to SongHop","Read one clipboard item and send only its music link","Send",song,3,()->a.readClip(true));
                else if(!offerSong(arg))add("Paste a supported music link","Spotify, Apple Music, YouTube, TIDAL and more","Edit",song,3,()->a.query.selectAll());
                add("Open SongHop","Conversion preferences and supported services","Open",song,0,()->openApp("app.songhop","songhop"));break;
            case "lock":
                if(!lower.isEmpty()&&!lower.equals("screen"))return false;
                boolean active=ScreenLock.active(a);
                add(active?"Lock device now":"Enable screen locking",active?"May require a PIN, pattern or password to unlock":"Approve lock-only access in Android, then run lock again",active?"Lock":"Set up",lock,5,()->ScreenLock.lock(a));
                add("Manage permissions","Disable lock access before uninstalling","Open",sliders,0,()->a.settings(8));break;
            case "help":
                for(String[] pair:new String[][]{{"assist","Voice, timers, messages and directions"},{"shot","Screenshot or single app"},{"compress","TinyPNG and local image tools"},{"f ","Search files by name or use ext:pdf"},{"pv ","Preview a file inside Aster"},{"a ","Search installed apps"},{"vol ","Change media volume"},{"awake ","Control Stay Awake"},{"song ","Send a music link to SongHop"},{"lock","Lock this device"},{"clip ","Find saved clips"},{"clean","Clean a copied link"},{"tr da","Translate clipboard to Danish"},{"ai ","Open chat with Space or Ctrl+J"},{"n ","Write a note"},{"t ","Add a task"},{"notes ","Search local notes"},{"tasks ","Search open and completed tasks"},{"gtasks ","Google Tasks"},{"msdo ","Microsoft To Do"},{"keep ","Share with Google Keep"},{"snote ","Share with Samsung Notes"},{"remind ","Samsung Reminder"}})
                    add(pair[0].trim(),pair[1],"Try",bolt,0,()->a.set(pair[0]));
                add("Edit aliases","Pick an app or command and use Ctrl K","Open",sliders,1,()->a.settings(5));break;
            default:return false;
        }
        return true;
    }
    void sound(String arg){
        if(audio==null||audio.isVolumeFixed()){add("Fixed volume","Use the controls on your audio device","Settings",volume,4,()->a.systemPage(new Intent(android.provider.Settings.ACTION_SOUND_SETTINGS)));return;}
        int min=audio.getStreamMinVolume(STREAM_MUSIC),max=audio.getStreamMaxVolume(STREAM_MUSIC),now=audio.getStreamVolume(STREAM_MUSIC);
        boolean muted=audio.isStreamMute(STREAM_MUSIC);
        String current="Media  ·  "+(muted?"Muted":Math.round(now*100f/Math.max(1,max))+"%")+"  ·  "+now+" / "+max;
        int target=Command.level(arg,now,min,max);
        boolean toggle=arg.equals("mute")||arg.equals("unmute");
        if(toggle)mute(arg.equals("mute"),current);
        else if(target>=0)adjust(target,max,current);
        else if(!arg.isEmpty())add("Choose 0 to 100, up, down or mute",current,"Edit",volume,4,()->a.set("vol "));
        if(!toggle)mute(!muted,current);
        if(now<max)adjust(now+1,max,"Volume up one step");
        if(now>min)adjust(now-1,max,"Volume down one step");
        if(arg.isEmpty())for(int value:new int[]{25,50,75})adjust(Command.level(""+value,now,min,max),max,"Media preset");
    }
    void mute(boolean off,String info){
        add(off?"Mute media":"Unmute media",info,"Apply",volume,2,()->change(()->audio.adjustStreamVolume(STREAM_MUSIC,off?ADJUST_MUTE:ADJUST_UNMUTE,FLAG_SHOW_UI)));
    }
    void adjust(int level,int max,String hint){
        add("Set media volume to "+Math.round(level*100f/Math.max(1,max))+"%",hint+"  →  "+level+" / "+max,"Apply",volume,1,
            ()->change(()->audio.setStreamVolume(STREAM_MUSIC,level,FLAG_SHOW_UI)));
    }
    void change(Runnable r){
        try{r.run();a.finish();}catch(RuntimeException e){a.toast("Android or your audio device blocked this change");}
    }
    void openApp(String pkg,String repo){
        Intent i=a.getPackageManager().getLaunchIntentForPackage(pkg);
        if(i!=null)a.launch(i);else install(repo);
    }
    void install(String repo){
        a.dialog("App unavailable").setMessage("Open the official "+repo+" release on GitHub?").setPositiveButton("View release",(d,w)->a.open("https://github.com/intensivefootcream/"+repo+"/releases/latest")).setNegativeButton("Cancel",null).show();
    }
    boolean offerSong(String value){
        String url=Command.musicLink(value);
        if(url==null)return false;
        add("Send to SongHop",url,"Send",song,3,()->sendSong(url));return true;
    }
    void sendSong(String value){
        String url=Command.musicLink(value);
        if(url==null){a.toast("Copy a supported music link first");return;}
        Intent i=new Intent(Intent.ACTION_SEND).setClassName("app.songhop","app.songhop.ShareActivity")
                .setType("text/plain").putExtra(Intent.EXTRA_TEXT,url);
        try{a.startActivity(i);a.finish();}catch(RuntimeException e){install("songhop");}
    }
    String controller(){
        for(String pkg:new String[]{AWAKE}){
            try{
                if(a.getPackageManager().getActivityInfo(new ComponentName(pkg,AWAKE+".AsterControl"),0).enabled)return pkg;
            }catch(Exception ignored){}
        }
        return null;
    }
    boolean installed(){return a.getPackageManager().getLaunchIntentForPackage(AWAKE)!=null;}
    void downloadAwake(){
        String releases="https://github.com/intensivefootcream/stay-awake/releases/";
        a.dialog("Stay Awake").setMessage("Keep the screen from dimming or sleeping while you read or present. This optional app works on its own. With version 1.3, type awake 30 in Aster for a 30-minute session.\n\nDownload the 1.3 pre-release from GitHub and open the APK to install it. Android will ask for confirmation.")
            .setPositiveButton("Download APK",(d,i)->a.open(releases+"download/v1.3/StayAwake.apk"))
            .setNeutralButton("Details",(d,i)->a.open(releases+"tag/v1.3")).setNegativeButton("Cancel",null).show();
    }
    void awake(String arg){
        String pkg=controller();
        if(pkg==null){
            boolean present=installed();
            if(present)add("Open Stay Awake","Tap its switch to keep the screen on","Open",coffee,4,()->openApp(AWAKE,"stay-awake"));
            add(present?"Update Stay Awake":"Get Stay Awake","Keep your screen on for reading or presentations","Download",coffee,4,this::downloadAwake);
            return;
        }
        int minutes=Command.minutes(arg);
        String name="Stay Awake";
        if(arg.isEmpty()){
            for(String s:new String[]{"toggle","on","30","off","status"})awakeRow(pkg,name,s,Command.minutes(s));
            add("Open "+name,"Manage duration and permissions","Open",coffee,4,()->openApp(pkg,"stay-awake"));
        }else if(minutes>0||Arrays.asList("on","off","toggle","status").contains(arg))awakeRow(pkg,name,arg,minutes);
        else add("Use on, off, toggle, status or a duration","Try awake 30 or awake 2h  ·  Maximum 24 hours","Edit",coffee,4,()->a.set("awake "));
    }
    void awakeRow(String pkg,String name,String arg,int minutes){
        String text=minutes>0?"Keep awake for "+minutes+" min":arg.equals("status")?"Check Stay Awake status":arg.equals("toggle")?"Toggle Stay Awake":"Turn Stay Awake "+arg;
        add(text,name,"Run",coffee,4,()->{
            Intent i=new Intent().setClassName(pkg,AWAKE+".AsterControl").putExtra("command",minutes>0?"on":arg);
            if(minutes>0)i.putExtra("minutes",minutes);
            try{a.startActivityForResult(i,73);}catch(RuntimeException e){a.toast("Open Stay Awake to check setup");}
        });
    }
}

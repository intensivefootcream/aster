package io.github.intensivefootcream.aster;

import android.content.*;
import android.net.Uri;
import java.io.*;
import java.util.LinkedHashMap;
import org.json.*;

/** User-picked local documents only. No account session, broad filesystem grant or network service. */
final class UsageFiles {
    static final int PICK=143;
    static final String[] SOURCE={"codex","claude"};
    final Usage usage;
    final Palette a;
    int generation;
    boolean running;
    UsageFiles(Usage u){usage=u;a=u.a;}
    String key(int i){return "usageDocument."+i;}
    String link(int i){return usage.p.getString(key(i),"");}
    boolean linked(){return !link(0).isEmpty()||!link(1).isEmpty();}
    void menu(){
        LinkedHashMap<String,Runnable> items=new LinkedHashMap<>();
        for(int i=0;i<2;i++){
            int index=i;
            String name=i==0?"Codex":"Claude Code";
            items.put((link(i).isEmpty()?"Link ":"Replace ")+name+" reading",()->pick(index));
            if(!link(i).isEmpty())items.put("Disconnect "+name,()->{
                disconnect(index);a.toast(name+" disconnected. Last reading kept.");
            });
        }
        if(linked())items.put("Check linked files",()->read(true));
        items.put("Setup guide ↗",()->a.open("https://github.com/intensivefootcream/aster/blob/main/docs/Usage.md"));
        a.menu("Local usage files",items);
    }
    void pick(int index){
        String source=index==0?"Codex can refresh every 15 minutes while its helper runs.":
            "Claude Code reports limits after a response. An idle session won’t refresh them.";
        a.dialog("Link "+SOURCE[index]+" usage").setMessage(source+"\n\nChoose aster-"+SOURCE[index]+
            ".json created by the optional Linux helper. Aster reads only this document on opening and while the Home card is visible. Use a local file you trust.")
            .setNegativeButton("Cancel",null).setPositiveButton("Choose file",(d,w)->{
                try{a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*")
                    .putExtra(Intent.EXTRA_LOCAL_ONLY,true).addCategory(Intent.CATEGORY_OPENABLE)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),PICK+index);}
                catch(RuntimeException e){a.toast("File picker unavailable");}
            }).show();
    }
    void disconnect(int i){
        generation++;
        String uri=link(i);
        usage.p.edit().remove(key(i)).apply();
        if(!uri.isEmpty()&&!uri.equals(link(1-i)))try{
            a.getContentResolver().releasePersistableUriPermission(Uri.parse(uri),Intent.FLAG_GRANT_READ_URI_PERMISSION);
        }catch(RuntimeException ignored){}
    }
    void attach(int i,Uri uri){
        if(uri==null||!"content".equals(uri.getScheme())||uri.toString().equals(link(1-i))){
            a.toast("Choose the matching local usage file");return;
        }
        int ticket=++generation;
        a.pool.execute(()->{
            Sample sample=load(uri,i);
            a.post(()->{
                if(ticket!=generation)return;
                if(sample==null){a.toast("No current "+SOURCE[i]+" reading. Check the helper output.");return;}
                try{a.getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}
                catch(SecurityException e){a.toast("Choose a local file with persistent access");return;}
                if(!link(i).equals(uri.toString()))disconnect(i);
                usage.p.edit().putString(key(i),uri.toString()).putBoolean(Usage.SHOW,true).apply();
                boolean saved=apply(i,sample);
                a.toast(saved?"Linked and updated "+Usage.NAMES[i]:"Linked. Waiting for a newer reading.");
                a.set("");a.resize();
            });
        });
    }
    void read(boolean explicit){
        if(running||!linked())return;
        running=true;
        int ticket=generation;
        String[] uris={link(0),link(1)};
        a.pool.execute(()->{
            Sample[] values=new Sample[2];
            for(int i=0;i<2;i++)if(!uris[i].isEmpty())values[i]=load(Uri.parse(uris[i]),i);
            a.post(()->{
                running=false;
                if(ticket!=generation)return;
                StringBuilder status=new StringBuilder();
                for(int i=0;i<2;i++)if(!uris[i].isEmpty()){
                    boolean fresh=apply(i,values[i]);
                    if(status.length()>0)status.append("   ·   ");
                    status.append(Usage.NAMES[i]).append(values[i]==null?" unavailable":fresh?" updated":" unchanged");
                }
                if(explicit)a.toast(status.toString());
            });
        });
    }
    boolean apply(int i,Sample sample){
        if(sample==null||sample.at<=usage.p.getLong("meter."+i,0))return false;
        Usage.commit(a,i,sample.windows,sample.at,false,i==0?"Codex":"Claude Code");
        return true;
    }
    Sample load(Uri uri,int index){
        try(InputStream in=a.getContentResolver().openInputStream(uri)){
            return parse(in,index,System.currentTimeMillis());
        }catch(Exception e){return null;}
    }
    static final class Sample{
        final Allowance.Reading[] windows=new Allowance.Reading[2];
        long at;
    }
    static long integer(Object value)throws JSONException{
        if(!(value instanceof Integer||value instanceof Long))throw new JSONException("Expected integer");
        return ((Number)value).longValue();
    }
    static Sample parse(InputStream in,int i,long now)throws Exception{
        byte[] buf=new byte[2049];int n=0,r;
        while(n<buf.length&&(r=in.read(buf,n,buf.length-n))>0)n+=r;
        if(n==buf.length||n==0)return null;
        JSONTokener t=new JSONTokener(new String(buf,0,n,"UTF-8"));
        JSONObject obj=(JSONObject)t.nextValue();
        if(t.nextClean()!=0||obj.length()!=4||integer(obj.get("aster"))!=1||!SOURCE[i].equals(obj.get("source")))return null;
        long at=integer(obj.get("at"));
        if(at<=now/1000-604800||at>now/1000+60)return null;
        Sample sample=new Sample();sample.at=at*1000;
        JSONObject data=obj.getJSONObject("windows");
        int found=0;
        for(int w=0;w<2;w++){
            int duration=w==0?300:10080;
            String key=""+duration;
            if(!data.has(key))continue;
            found++;
            JSONArray pair=data.getJSONArray(key);
            long used=integer(pair.get(0)),reset=integer(pair.get(1));
            if(pair.length()!=2||used<0||used>100||reset<=at||reset>at+duration*60L+300)return null;
            if(reset>now/1000)sample.windows[w]=new Allowance.Reading((int)used,reset*1000);
        }
        return found!=data.length()||sample.windows[0]==null&&sample.windows[1]==null?null:sample;
    }
}

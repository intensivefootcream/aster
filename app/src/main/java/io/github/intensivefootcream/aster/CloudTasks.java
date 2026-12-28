package io.github.intensivefootcream.aster;

import android.accounts.*;
import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;
import io.github.intensivefootcream.aster.Book.Item;

/** Explicit foreground task list access. No automatic uploads or developer-owned credentials. */
final class CloudTasks {
    static final String[] names={"Aster","Google Tasks","Microsoft To Do"};
    static final String G="https://tasks.googleapis.com/tasks/v1/",M="https://graph.microsoft.com/v1.0/me/todo/lists";
    static final String ID="https://login.microsoftonline.com/common/oauth2/v2.0/";
    static final String SCOPE="oauth2:https://www.googleapis.com/auth/tasks";
    final Organizer org;
    final Palette a;
    int source;
    String listName="",listId="",token="",googleKey="";
    int login;
    volatile int generation;
    boolean writing;
    Account account;
    final ArrayList<Item> items=new ArrayList<>();
    final HashMap<String,String> versions=new HashMap<>();
    CloudTasks(Organizer org){this.org=org;a=org.a;}
    String label(){return names[source]+"  ·  "+listName;}
    void clear(){
        generation++;items.clear();versions.clear();source=0;account=null;listName=listId=token=googleKey="";
        a.update();a.redraw();
    }
    void disconnect(){
        if(writing){a.toast("Wait for the save to finish");return;}
        clear();a.prefs.edit().remove("tasks.google").remove("tasks.client").apply();
        a.toast("Local connection details removed. Manage granted access with your provider.");
    }
    void connect(int provider){
        if(writing){a.toast("Wait for the save to finish");return;}
        if(provider==source&&!token.isEmpty()){
            LinkedHashMap<String,Runnable> menu=new LinkedHashMap<>();
            menu.put("Refresh tasks",()->load(listId,listName));menu.put("Switch list",this::lists);
            menu.put("Change account",()->{clear();setup(provider);});menu.put("Disconnect",this::disconnect);
            a.menu(label(),menu);return;
        }
        setup(provider);
    }
    void setup(int provider){
        boolean g=provider==1;
        String old=a.prefs.getString(g?"tasks.google":"tasks.client","");
        LinearLayout l=a.form(g?"Choose a Google account and approve Tasks access. Google may require an Android OAuth registration for Aster and a Google Cloud project with the Tasks API enabled.":"Use your Microsoft public app registration with delegated Tasks.ReadWrite. To see Samsung reminders, enable Microsoft To Do sync in Reminder first. Aster will give you a sign-in code.");
        EditText key=a.field(l,g?(old.isEmpty()?"Tasks API key (optional)":"Blank keeps your saved API key"):"Application (client) ID",g?"":old,g);
        TextView tip=a.label("How to connect  ↗",15,a.accent,true);l.addView(tip,a.lp(-1,46,0));
        Keys.ring(a,tip);tip.setOnClickListener(v->a.systemPage(new Intent(Intent.ACTION_VIEW,Uri.parse("https://github.com/intensivefootcream/aster/blob/main/docs/Connections.md"))));
        AlertDialog d=a.dialog(names[provider]).setView(l).setNegativeButton("Cancel",null).setPositiveButton("Connect",null).create();
        d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);d.show();
        d.getButton(-1).setOnClickListener(v->{
            String id=a.val(key);
            if(!g&&!id.matches("(?i)[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}")){key.setError("Enter the public client ID");return;}
            if(g&&!id.matches("[A-Za-z0-9_-]*")){key.setError("Enter a valid API key");return;}
            if(!g&&id.isEmpty())return;
            d.dismiss();clear();login=provider;
            try{
                if(g){
                    googleKey=id.isEmpty()?Connections.unwrap(old,"tasks.google"):id;
                    if(!id.isEmpty())a.prefs.edit().putString("tasks.google",Connections.wrap(id,"tasks.google")).apply();
                    a.startActivityForResult(AccountManager.newChooseAccountIntent(null,null,new String[]{"com.google"},null,null,null,null),81);
                }else{a.prefs.edit().putString("tasks.client",id).apply();device(id);}
            }catch(Exception e){a.toast("Account setup is unavailable on this device. Use local tasks or share a copy.");}
        });
    }
    void google(Intent data){
        if(data==null||login!=1)return;
        String name=data.getStringExtra(AccountManager.KEY_ACCOUNT_NAME);
        if(name==null||!"com.google".equals(data.getStringExtra(AccountManager.KEY_ACCOUNT_TYPE)))return;
        account=new Account(name,"com.google");int g=generation;
        try{
            AccountManager.get(a).getAuthToken(account,SCOPE,null,a,f->{
                if(g!=generation||a.isDestroyed())return;
                try{
                    String bearer=f.getResult().getString(AccountManager.KEY_AUTHTOKEN);
                    if(bearer==null||bearer.isEmpty())throw new IOException();
                    token=bearer;lists();
                }catch(Exception e){error("Google didn’t grant Tasks access. Check your Android client registration, consent and Google Play services.");}
            },a.ui);
        }catch(Exception e){error("Google account access is unavailable on this device.");}
    }
    void device(String id){
        int g=generation;a.toast("Requesting a Microsoft sign-in code…");
        a.pool.execute(()->{
            try{
                JSONObject code=request(ID+"devicecode","POST",ChatPlan.form("client_id",id,"scope","https://graph.microsoft.com/Tasks.ReadWrite"),"","","");
                String shown=code.getString("user_code"),secret=code.getString("device_code");
                int interval=Math.max(5,code.optInt("interval",5));
                long deadline=SystemClock.elapsedRealtime()+Math.min(code.optInt("expires_in",900),900)*1000L;
                final AlertDialog[] dialog=new AlertDialog[1];
                a.post(()->{
                    if(generation!=g)return;
                    AlertDialog d=a.dialog("Connect Microsoft To Do").setMessage("Enter this code at microsoft.com/devicelogin\n\n"+shown+"\n\nApprove only your own app and Tasks permission. Return here after signing in.")
                        .setNegativeButton("Cancel",(x,i)->clear()).setPositiveButton("Sign in",null).create();
                    d.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);d.setCancelable(false);Keys.bind(d,(x,k,e)->{if(k!=KeyEvent.KEYCODE_ESCAPE)return false;if(Keys.first(e))d.getButton(-2).performClick();return true;});d.show();dialog[0]=d;
                    d.getButton(-1).setOnClickListener(v->a.systemPage(new Intent(Intent.ACTION_VIEW,Uri.parse("https://microsoft.com/devicelogin"))));
                });
                try{
                    while(g==generation&&SystemClock.elapsedRealtime()<deadline){
                        Thread.sleep(interval*1000L);if(g!=generation)return;
                        JSONObject res=request(ID+"token","POST",ChatPlan.form("client_id",id,"grant_type","urn:ietf:params:oauth:grant-type:device_code","device_code",secret),"","","");
                        String issue=res.optString("error");
                        if(issue.equals("authorization_pending"))continue;
                        if(issue.equals("slow_down")){interval+=5;continue;}
                        String bearer=res.getString("access_token");
                        a.post(()->{if(generation==g){token=bearer;lists();}});return;
                    }
                    throw new IOException();
                }finally{a.post(()->{if(dialog[0]!=null)dialog[0].dismiss();});}
            }catch(Exception e){a.post(()->{if(g==generation)error("Microsoft sign-in expired or was declined. Check your public client ID and Tasks.ReadWrite permission.");});}
        });
    }
    JSONObject request(String url,String method,String body,String bearer,String key,String tag)throws Exception{
        if(!url.startsWith(G)&&!url.startsWith(M)&&!url.startsWith(ID))throw new IOException();
        HttpsURLConnection c=(HttpsURLConnection)new URL(url).openConnection();
        c.setInstanceFollowRedirects(false);c.setConnectTimeout(12000);c.setReadTimeout(25000);c.setUseCaches(false);
        try{
            c.setRequestMethod(method);
            if(!bearer.isEmpty())c.setRequestProperty("Authorization","Bearer "+bearer);
            if(!key.isEmpty()&&url.startsWith(G)){
                byte[] cert=a.getPackageManager().getPackageInfo(a.getPackageName(),android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES)
                    .signingInfo.getApkContentsSigners()[0].toByteArray();
                StringBuilder hex=new StringBuilder();
                for(byte b:java.security.MessageDigest.getInstance("SHA-1").digest(cert))hex.append(String.format(Locale.ROOT,"%02X",b&255));
                c.setRequestProperty("X-Android-Package",a.getPackageName());
                c.setRequestProperty("X-Android-Cert",hex.toString());
                c.setRequestProperty("X-Goog-Api-Key",key);
            }
            if(!tag.isEmpty())c.setRequestProperty("If-Match",tag);
            if(body!=null){
                c.setDoOutput(true);c.setRequestProperty("Content-Type",url.startsWith(ID)?"application/x-www-form-urlencoded":"application/json");
                try(OutputStream out=c.getOutputStream()){out.write(body.getBytes(StandardCharsets.UTF_8));}
            }
            int status=c.getResponseCode();
            if(status==400&&url.equals(ID+"token"))return new JSONObject(Connections.read(c.getErrorStream()));
            if(status<200||status>299)throw new Connections.HttpFailure(status);
            return new JSONObject(Connections.read(c.getInputStream(),4*1048576));
        }finally{c.disconnect();}
    }
    void error(String msg){
        a.dialog("Task connection").setMessage(msg).setPositiveButton("OK",null).show();
    }
    void trouble(Exception e){
        int status=e instanceof Connections.HttpFailure?((Connections.HttpFailure)e).status:0;
        if(status==401){
            if(account!=null)try{AccountManager.get(a).invalidateAuthToken("com.google",token);}catch(Exception ignored){}
            token="";
        }
        error(status==401?"Session expired. Connect your account again.":status==403?"Access denied. Check app registration, API access and account consent.":
            status==412?"This task changed elsewhere. Refresh your list and try again.":"Couldn’t confirm the request"+(status>0?" (HTTP "+status+")":"")+". Refresh before retrying to avoid duplicate tasks.");
    }
    static String base(int p,String id){
        return p==1?G+"lists/"+Uri.encode(id)+"/tasks":M+"/"+Uri.encode(id)+"/tasks";
    }
    void lists(){load("","");}
    void load(String id,String name){
        final int p=login,g=++generation;String access=token,key=googleKey;
        boolean select=id.isEmpty();
        a.toast(select?"Loading lists…":"Loading tasks…");
        a.pool.execute(()->{
            try{
                LinkedHashMap<String,Runnable> options=new LinkedHashMap<>();
                ArrayList<Item> fresh=new ArrayList<>();HashMap<String,String> tags=new HashMap<>();
                String first=select?(p==1?G+"users/@me/lists?maxResults=100":M+"?$top=100"):base(p,id)+(p==1?"?maxResults=100&showHidden=true&showCompleted=true":"?$top=100");
                String next=first;
                for(int n=0;n<10&&!next.isEmpty()&&g==generation;n++){
                    JSONObject res=request(next,"GET",null,access,key,"");
                    JSONArray arr=res.optJSONArray(p==1?"items":"value");
                    if(arr!=null)for(int i=0;i<arr.length();i++){
                        JSONObject entry=arr.getJSONObject(i);
                        String rid=entry.getString("id");
                        if(select){
                            String title=entry.getString(p==1?"title":"displayName");
                            String label=title;int k=1;while(options.containsKey(label))label=title+" ("+(++k)+")";
                            options.put(label,()->{if(g==generation)load(rid,title);});
                        }else{
                            fresh.add(parse(p,entry));tags.put(rid,entry.optString(p==1?"etag":"@odata.etag"));
                        }
                    }
                    String page=res.optString("nextPageToken");
                    next=p==1?(page.isEmpty()?"":first+"&pageToken="+Uri.encode(page)):res.optString("@odata.nextLink");
                    if(!next.isEmpty()&&!next.startsWith(p==1?G:M))throw new IOException();
                }
                boolean partial=!next.isEmpty();
                a.post(()->{
                    if(g!=generation)return;
                    if(partial)a.toast("Only the first ten pages are shown");
                    if(select){
                        if(options.isEmpty())error("Create a list in "+names[p]+" first.");else a.menu("Choose a list",options);
                    }else{
                        source=p;listName=name;listId=id;items.clear();items.addAll(fresh);versions.clear();versions.putAll(tags);
                        if(a.inSettings())a.preferences.dismiss();
                        if(a.inline==null)a.set(p==1?"gtasks ":"msdo ");else a.update();
                    }
                });
            }catch(Exception e){a.post(()->{if(g==generation)trouble(e);});}
        });
    }
    static Item parse(int p,JSONObject json)throws Exception{
        String date=json.optString("due"),body=json.optString("notes");
        if(p==2){
            JSONObject b=json.optJSONObject("body"),day=json.optJSONObject("dueDateTime");
            body=b==null?"":b.optString("content");date=day==null?"":day.optString("dateTime");
        }
        return new Item(json.getString("id"),json.getString("title"),body,date.length()>=10?date.substring(0,10):"",true,"completed".equals(json.optString("status")),p);
    }
    static JSONObject patch(Item old,Item item)throws Exception{
        boolean g=item.source==1;JSONObject out=new JSONObject();
        if(old==null||!item.title.equals(old.title))out.put("title",item.title);
        if(old==null||!item.body.equals(old.body))out.put(g?"notes":"body",g?item.body:new JSONObject().put("contentType","text").put("content",item.body));
        if((old==null&&item.done)||(old!=null&&old.done!=item.done))
            out.put("status",item.done?"completed":g?"needsAction":"notStarted");
        if(old==null?!item.date.isEmpty():!old.date.equals(item.date))
            out.put(g?"due":"dueDateTime",item.date.isEmpty()?JSONObject.NULL:g?item.date+"T00:00:00.000Z":new JSONObject().put("dateTime",item.date+"T00:00:00").put("timeZone","UTC"));
        return out;
    }
    void write(Item old,Item item,AlertDialog d,LinearLayout buttons){
        if(writing)return;
        if(source!=item.source||token.isEmpty()||old!=null&&!items.contains(old)){a.toast("Reconnect and open this task again");return;}
        int g=generation;String url=base(source,listId)+(old==null?"":"/"+Uri.encode(item.id)),access=token,key=googleKey,etag=versions.getOrDefault(item.id,"");
        writing=true;if(d!=null)d.setCancelable(false);if(buttons!=null)for(int i=0;i<buttons.getChildCount();i++)buttons.getChildAt(i).setEnabled(false);
        a.pool.execute(()->{
            try{
                JSONObject payload=patch(old,item);
                JSONObject result=payload.length()==0?null:request(url,old==null?"POST":"PATCH",payload.toString(),access,key,etag);
                Item saved=result==null?item:parse(item.source,result);
                a.post(()->{
                    writing=false;if(d!=null)d.dismiss();if(g!=generation)return;
                    if(old!=null)items.remove(old);items.add(0,saved);
                    if(result!=null)versions.put(saved.id,result.optString(source==1?"etag":"@odata.etag"));
                    a.update();if(a.inline==null&&old!=null&&!a.raw().isEmpty()&&a.rows.stream().anyMatch(r->r.entry==saved))a.organizer.select(saved);a.toast("Saved to "+label());
                });
            }catch(Exception e){a.post(()->{
                writing=false;if(d!=null)d.setCancelable(true);if(buttons!=null)for(int i=0;i<buttons.getChildCount();i++)buttons.getChildAt(i).setEnabled(true);
                if(g==generation)trouble(e);
            });}
        });
    }
}

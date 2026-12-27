package io.github.intensivefootcream.aster;

import org.json.*;
import java.util.function.Consumer;
import javax.net.ssl.HttpsURLConnection;
import java.io.InterruptedIOException;

/** One immutable outgoing transcript per send. Cancellation also guards queued UI work. */
final class Dialogue {
    final String[] input;
    final String model,account,url,key;
    final Consumer<String> progress;
    volatile HttpsURLConnection connection;
    volatile boolean stopped;
    Dialogue(android.content.SharedPreferences prefs,String[] input,Consumer<String> progress){
        this.input=input;this.progress=progress;
        model=prefs.getString("model","");account=prefs.getString("plan","");
        url=prefs.getString("url","");key=prefs.getString("key","");
    }
    JSONObject payload(boolean plan)throws JSONException{
        JSONArray list=new JSONArray();
        JSONObject body=new JSONObject().put("model",model);
        if(plan)body.put("instructions",Conversation.GUIDE).put("stream",true).put("store",false);
        else list.put(message("system",Conversation.GUIDE));
        for(int i=0;i<input.length;i++)list.put(message(i%2==0?"user":"assistant",input[i]));
        return body.put(plan?"input":"messages",list);
    }
    static JSONObject message(String role,String text)throws JSONException{
        return new JSONObject().put("role",role).put("content",text);
    }
    void attach(HttpsURLConnection c)throws InterruptedIOException{
        connection=c;
        if(stopped){c.disconnect();throw new InterruptedIOException();}
    }
    void stop(){
        stopped=true;
        HttpsURLConnection c=connection;
        if(c!=null)new Thread(c::disconnect,"Aster cancel").start();
    }
}

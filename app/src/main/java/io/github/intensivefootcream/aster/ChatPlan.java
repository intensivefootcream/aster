package io.github.intensivefootcream.aster;

import android.content.*;
import android.net.Uri;
import android.util.Base64;
import org.json.*;
import java.util.*;
import java.net.*;
import java.io.*;
import java.security.*;
import java.security.spec.RSAPublicKeySpec;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;

/** Official public-client ChatGPT plan flow. Browser authorization, PKCE and loopback only. */
final class ChatPlan {
    static final String AUTH="https://auth.openai.com", API="https://api.openai.com/v1";
    static final String ACCOUNTS=AUTH+"/api/accounts/", START="dynamic_agent_client", SCOPE="chatgpt.tokens.use.direct";
    static final int FLAGS=Base64.URL_SAFE|Base64.NO_WRAP|Base64.NO_PADDING;
    static final class Problem extends IOException {Problem(String message){super(message);}}
    static boolean active(Palette a){return a.prefs.contains("plan");}
    static boolean busy;
    static void usage(Palette a){a.systemPage(new Intent(Intent.ACTION_VIEW,Uri.parse("https://chatgpt.com/settings/usage")));}
    static void choose(Palette a){
        SharedPreferences p=a.prefs;
        LinkedHashMap<String,Runnable> menu=new LinkedHashMap<>();
        for(String id:new TreeSet<>(p.getStringSet("planAccounts",Collections.emptySet()))){
            String name=p.getString("planName."+id,"ChatGPT");
            boolean current=id.equals(p.getString("plan",""));
            menu.put((current?"✓  ":"")+name+"  ·  "+id.substring(Math.max(0,id.length()-6)),()->{
                LinkedHashMap<String,Runnable> ops=new LinkedHashMap<>();
                if(p.contains("tokens."+id)){
                    ops.put("Choose model & use this account",()->models(a,id));
                    ops.put("Sign out",()->logout(a,id));
                }
                ops.put("Sign in again",()->login(a,id));a.menu(name,ops);
            });
        }
        menu.put("Continue with ChatGPT",()->login(a,""));
        menu.put("Manage usage  ↗",()->usage(a));
        a.menu("ChatGPT accounts",menu);
    }
    static void login(Palette a,String previous){
        if(busy){a.toast("Finish the current sign-in or wait for it to expire");return;}
        busy=true;
        SharedPreferences p=a.prefs;
        if(!p.contains("hostId"))p.edit().putString("hostId","urn:uuid:"+UUID.randomUUID()).apply();
        a.toast("Approve plan access in your browser, then return to Aster");
        a.pool.execute(()->{
            try(ServerSocket listener=new ServerSocket(0,4,InetAddress.getByName("127.0.0.1"))){
                String redirect="http://127.0.0.1:"+listener.getLocalPort()+"/auth/callback";
                String state=random(),nonce=random(),verifier=random();
                String challenge=Base64.encodeToString(MessageDigest.getInstance("SHA-256").digest(verifier.getBytes(StandardCharsets.US_ASCII)),FLAGS);
                Uri.Builder url=Uri.parse(ACCOUNTS+"authorize").buildUpon()
                        .appendQueryParameter("client_id",previous.isEmpty()?START:previous)
                        .appendQueryParameter("ext_agent_host_id",p.getString("hostId",""))
                        .appendQueryParameter("response_type","code").appendQueryParameter("redirect_uri",redirect)
                        .appendQueryParameter("scope","openid profile email offline_access resource.invoke "+SCOPE)
                        .appendQueryParameter("resource",API).appendQueryParameter("state",state).appendQueryParameter("nonce",nonce)
                        .appendQueryParameter("code_challenge_method","S256").appendQueryParameter("code_challenge",challenge);
                if(previous.isEmpty())url.appendQueryParameter("agent_name_hint","Aster");
                a.post(()->{if(!a.systemPage(new Intent(Intent.ACTION_VIEW,url.build()).addCategory(Intent.CATEGORY_BROWSABLE)))try{listener.close();}catch(IOException ignored){}});
                Uri result=receive(listener,state);
                String id=result.getQueryParameter("client_id");
                if(id==null)id=previous;
                if(id.equals(START)||!id.matches("[A-Za-z0-9._~-]{4,256}")||(!previous.isEmpty()&&!id.equals(previous)))
                    throw new Problem("Registration was incomplete. Try again.");
                String code=result.getQueryParameter("code");if(code==null||code.isEmpty())throw new Problem("Sign-in was cancelled.");
                JSONObject tokens=exchange(form("grant_type","authorization_code","client_id",id,"code",code,"code_verifier",verifier,"redirect_uri",redirect,"resource",API));
                JSONObject claims=identity(tokens.getString("id_token"),id,nonce);
                String sub=claims.getString("sub");
                if(sub.isEmpty()||!p.getString("planUser."+id,sub).equals(sub))throw new Problem("Wrong account. Add a new ChatGPT account instead.");
                validate(tokens,null);
                Set<String> ids=new HashSet<>(p.getStringSet("planAccounts",Collections.emptySet()));ids.add(id);
                p.edit().putStringSet("planAccounts",ids).putString("planUser."+id,sub)
                        .putString("planName."+id,claims.optString("email","ChatGPT"))
                        .putString("tokens."+id,seal(id,tokens)).commit();
                String resolved=id;a.post(()->{busy=false;models(a,resolved);});
            }catch(Exception e){a.post(()->{busy=false;a.dialog("Sign-in incomplete").setMessage(reason(e)).setPositiveButton("OK",null).show();});}
            finally{busy=false;}
        });
    }
    static String random(){byte[] b=new byte[32];new SecureRandom().nextBytes(b);return Base64.encodeToString(b,FLAGS);}
    static Uri receive(ServerSocket listener,String state)throws Exception{
        long until=android.os.SystemClock.elapsedRealtime()+240000;
        listener.setSoTimeout(1200);
        while(android.os.SystemClock.elapsedRealtime()<until&&!Thread.currentThread().isInterrupted()){
            try(Socket socket=listener.accept()){
                socket.setSoTimeout(2000);
                InputStream in=socket.getInputStream();StringBuilder first=new StringBuilder();int last=0;
                for(int i=0;i<16384;i++){int c=in.read();if(c<0||c==10)break;if(c!=13)first.append((char)c);last=c;}
                if(last!=13||!first.toString().startsWith("GET /auth/callback?"))continue;
                Uri u=Uri.parse("http://127.0.0.1"+first.toString().split(" ")[1]);
                if(!state.equals(u.getQueryParameter("state"))||u.getQueryParameters("state").size()!=1)continue;
                String response="HTTP/1.1 200 OK\r\nContent-Type: text/plain; charset=utf-8\r\nCache-Control: no-store\r\nReferrer-Policy: no-referrer\r\nConnection: close\r\n\r\nReturn to Aster to finish connecting your ChatGPT account. You may close this tab.";
                socket.getOutputStream().write(response.getBytes(StandardCharsets.UTF_8));
                if(u.getQueryParameter("error")!=null)throw new Problem("ChatGPT plan access was declined or is unavailable for this account.");
                return u;
            }catch(SocketTimeoutException ignored){}
        }
        throw new Problem("Sign-in timed out. Start again in AI settings.");
    }
    static JSONObject identity(String token,String client,String nonce)throws Exception{
        String[] parts=token.split("\\.",-1);if(parts.length!=3)throw new IOException();
        JSONObject header=decode(parts[0]);
        if(!"RS256".equals(header.getString("alg")))throw new IOException();
        JSONArray keys=new JSONObject(Connections.fetch(AUTH+"/.well-known/jwks.json",null,"")).getJSONArray("keys");
        boolean ok=false;
        for(int i=0;i<keys.length();i++){
            JSONObject k=keys.getJSONObject(i);
            if(!"RSA".equals(k.optString("kty"))||!header.getString("kid").equals(k.optString("kid"))||!"sig".equals(k.optString("use","sig")))continue;
            Signature sig=Signature.getInstance("SHA256withRSA");
            sig.initVerify(KeyFactory.getInstance("RSA").generatePublic(new RSAPublicKeySpec(new BigInteger(1,Base64.decode(k.getString("n"),FLAGS)),new BigInteger(1,Base64.decode(k.getString("e"),FLAGS)))));
            sig.update((parts[0]+"."+parts[1]).getBytes(StandardCharsets.US_ASCII));
            ok=sig.verify(Base64.decode(parts[2],FLAGS));break;
        }
        if(!ok)throw new Problem("Could not verify the OpenAI sign-in. Please try again.");
        JSONObject c=decode(parts[1]);long now=System.currentTimeMillis()/1000;
        JSONArray list=c.optJSONArray("aud");boolean aud=client.equals(c.optString("aud"));
        if(list!=null)for(int i=0;i<list.length();i++)aud|=client.equals(list.optString(i));
        if(!aud||!AUTH.equals(c.getString("iss"))||!nonce.equals(c.getString("nonce"))||c.getLong("exp")<=now||
           c.optLong("nbf",0)>now+60||c.optLong("iat",0)>now+60||!client.equals(c.optString("azp",list!=null&&list.length()>1?"":client)))throw new IOException();
        return c;
    }
    static JSONObject decode(String s)throws Exception{return new JSONObject(new String(Base64.decode(s,FLAGS),StandardCharsets.UTF_8));}
    static String form(String... fields){
        Uri.Builder b=new Uri.Builder();for(int i=0;i<fields.length;i+=2)b.appendQueryParameter(fields[i],fields[i+1]);return b.build().getEncodedQuery();
    }
    static String seal(String id,JSONObject tokens)throws Exception{return Connections.wrap(tokens.toString(),"aster.plan."+id);}
    static JSONObject stored(SharedPreferences p,String id)throws Exception{
        return new JSONObject(Connections.unwrap(p.getString("tokens."+id,""),"aster.plan."+id));
    }
    static void validate(JSONObject token,JSONObject old)throws Exception{
        if(!token.has("scope")&&old!=null)token.put("scope",old.getString("scope"));
        if(!token.has("refresh_token")&&old!=null)token.put("refresh_token",old.getString("refresh_token"));
        if(!Arrays.asList(token.optString("scope").split("\\s+")).contains(SCOPE))
            throw new Problem("ChatGPT plan access was not approved. Choose an eligible account and allow plan usage.");
        if(!"Bearer".equalsIgnoreCase(token.getString("token_type"))||token.getString("access_token").isEmpty()||token.getString("refresh_token").isEmpty()||token.getLong("expires_in")<=0)throw new IOException();
        token.put("until",System.currentTimeMillis()+1000L*token.getLong("expires_in"));
        token.remove("id_token");
    }
    static JSONObject exchange(String body)throws Exception{
        HttpsURLConnection c=request(ACCOUNTS+"oauth/token",body,"","application/x-www-form-urlencoded");
        try{return new JSONObject(Connections.read(c.getInputStream()));}finally{c.disconnect();}
    }
    static synchronized String access(SharedPreferences p,String id)throws Exception{
        JSONObject t=stored(p,id);
        if(t.getLong("until")<System.currentTimeMillis()+90000){
            JSONObject next=exchange(form("grant_type","refresh_token","client_id",id,"refresh_token",t.getString("refresh_token"),"resource",API));
            validate(next,t);p.edit().putString("tokens."+id,seal(id,next)).commit();t=next;
        }
        return t.getString("access_token");
    }
    static HttpsURLConnection request(String url,String body,String key,String mime)throws Exception{
        return request(url,body,key,mime,null);
    }
    static HttpsURLConnection request(String url,String body,String key,String mime,Dialogue chat)throws Exception{
        HttpsURLConnection c=(HttpsURLConnection)new URL(url).openConnection();
        if(chat!=null)chat.attach(c);
        c.setConnectTimeout(12000);c.setReadTimeout(65000);c.setUseCaches(false);c.setInstanceFollowRedirects(false);
        try{
            if(!key.isEmpty())c.setRequestProperty("Authorization","Bearer "+key);
            if(body!=null){
                c.setDoOutput(true);c.setRequestMethod("POST");c.setRequestProperty("Content-Type",mime);
                try(OutputStream out=c.getOutputStream()){out.write(body.getBytes(StandardCharsets.UTF_8));}
            }
            int code=c.getResponseCode();
            if(code==429)throw new Problem("Usage limit reached. Check your ChatGPT usage settings or try later.");
            if(code==401||code==403)throw new Problem("OpenAI denied access. Reconnect in ChatGPT accounts.");
            if(code!=200)throw new Problem("OpenAI returned "+code+". Check plan availability and try signing in again.");
            return c;
        }catch(Exception e){c.disconnect();throw e;}
    }
    static String reason(Exception e){return e instanceof Problem?e.getMessage():"Could not connect securely. Check internet access, the date and time, and your ChatGPT account.";}
    static String modelIssue(Exception e){
        if(e instanceof Connections.HttpFailure){
            int code=((Connections.HttpFailure)e).status;
            if(code==401)return "ChatGPT rejected the saved session (401). Sign in again to renew it.";
            if(code==403)return "ChatGPT denied model access (403). Check plan and workspace permissions.";
            if(code==429)return "ChatGPT asked Aster to wait (429). Retry later or check your plan limits.";
            return "The model service returned HTTP "+code+". Try again later.";
        }
        if(e instanceof Problem)return e.getMessage();
        if(e instanceof javax.net.ssl.SSLException)return "Android could not verify the connection to OpenAI. Check your network and system clock.";
        if(e instanceof UnknownHostException || e instanceof SocketTimeoutException)return "OpenAI did not respond. Check your connection and retry.";
        if(e instanceof GeneralSecurityException)return "Aster could not read the saved session. Please sign in again.";
        if(e instanceof JSONException)return "The model list or saved session has an unexpected format. Retry or sign in again.";
        return "Aster could not load your ChatGPT models. Retry or sign in again.";
    }
    static void models(Palette a,String id){
        SharedPreferences p=a.prefs;
        a.pool.execute(()->{
            try{
                JSONObject catalog=new JSONObject(Connections.fetch(API+"/models",null,access(p,id)));
                JSONArray list=catalog.getJSONArray("models");
                LinkedHashMap<String,Runnable> menu=new LinkedHashMap<>();
                for(int i=0;i<list.length();i++){
                    JSONObject model=list.optJSONObject(i);if(model==null||!"list".equals(model.optString("visibility"))||model.optString("slug","").isEmpty())continue;
                    String slug=model.getString("slug"),display=model.optString("display_name",slug);
                    menu.put(menu.containsKey(display)?display+" · "+slug:display,()->{
                        if(!p.contains("tokens."+id))return;
                        p.edit().remove("url").remove("key").remove("webProvider").putString("plan",id).putString("model",slug).apply();
                        a.update();a.redraw();
                        if(!p.getBoolean("planWelcome",false)){
                            p.edit().putBoolean("planWelcome",true).apply();
                            a.dialog("ChatGPT connected").setMessage("Prompts you send from Aster use your ChatGPT plan. Manage usage and limits in ChatGPT settings. Your ChatGPT history stays separate.")
                                .setPositiveButton("Done",null).setNeutralButton("Manage usage",(d,w)->usage(a)).show();
                        }else a.toast("Using ChatGPT · "+display);
                    });
                }
                if(menu.isEmpty())throw new Problem("No models available for this ChatGPT plan.");
                a.post(()->a.menu("Use your ChatGPT plan",menu));
            }catch(Exception e){a.post(()->a.dialog("Couldn’t load models").setMessage(modelIssue(e))
                .setPositiveButton("Retry",(d,w)->models(a,id)).setNeutralButton("Sign in again",(d,w)->login(a,id))
                .setNegativeButton("Cancel",null).show());}
        });
    }
    static void logout(Palette a,String id){
        SharedPreferences p=a.prefs;
        if(id.equals(p.getString("plan","")))Providers.clear(a);
        new Thread(()->{
            boolean confirmed=false;
            synchronized(ChatPlan.class){
                try{
                    String token=stored(p,id).getString("refresh_token");
                    for(int i=0;i<2&&!confirmed;i++)try{
                        HttpsURLConnection c=request(ACCOUNTS+"oauth/revoke",form("token",token,"token_type_hint","refresh_token","client_id",id),"","application/x-www-form-urlencoded");
                        c.disconnect();confirmed=true;
                    }catch(Exception e){Thread.sleep(750);}
                }catch(Exception ignored){}
                finally{p.edit().remove("tokens."+id).commit();}
            }
            String text=confirmed?"Signed out":"Signed out locally. Confirm revocation in ChatGPT settings.";
            a.post(()->{a.toast(text);a.redraw();});
        },"ChatGPT sign out").start();
    }
    static String ask(SharedPreferences p,Dialogue chat)throws Exception{
        HttpsURLConnection c=request(API+"/responses",chat.payload(true).toString(),access(p,chat.account),"application/json",chat);
        long last=0;
        try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))){
            String line;StringBuilder answer=new StringBuilder();
            while((line=r.readLine())!=null){
                if(chat.stopped)throw new InterruptedIOException();
                if(!line.startsWith("data:"))continue;
                String raw=line.substring(5).trim();if(raw.isEmpty()||raw.equals("[DONE]"))continue;
                JSONObject event=new JSONObject(raw);String type=event.optString("type");
                if(type.equals("response.output_text.delta")||type.equals("response.refusal.delta"))answer.append(event.optString("delta"));
                if(answer.length()>1000000)throw new Problem("Reply too long. Ask for a shorter answer.");
                long now=android.os.SystemClock.elapsedRealtime();
                if(answer.length()>0&&now-last>=90){last=now;chat.progress.accept(answer.toString());}
                if(type.equals("response.completed")){
                    if(answer.length()==0)throw new Problem("No text returned. Try a different model.");
                    return answer.toString().trim();
                }
                if(type.equals("response.incomplete")||type.equals("error")||type.equals("response.failed"))
                    throw new Problem(raw.contains("usage_limit")||raw.contains("usage_unavailable")?"Check your ChatGPT plan allowance in Manage usage.":"The model could not finish this request. Try a shorter prompt.");
            }
            throw new Problem("Response interrupted. Please try again.");
        }finally{c.disconnect();}
    }
}

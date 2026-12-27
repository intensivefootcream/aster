package io.github.intensivefootcream.aster;

import android.util.Base64;
import android.security.keystore.*;
import android.util.*;
import org.json.*;
import org.xmlpull.v1.XmlPullParser;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import javax.net.ssl.HttpsURLConnection;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.*;

final class Connections {
    static final String FEED="https://www.ecb.europa.eu/stats/eurofxref/eurofxref-daily.xml";
    static final class Rates {
        final Map<String,Double> values=new HashMap<>();
        String date;
        Rates(String xml) throws Exception {
            XmlPullParser x=Xml.newPullParser();
            x.setInput(new StringReader(xml));
            values.put("EUR",1.0);
            while (x.next()!=XmlPullParser.END_DOCUMENT) {
                if (x.getEventType()!=XmlPullParser.START_TAG || !x.getName().equals("Cube"))continue;
                String code=x.getAttributeValue(null,"currency"), day=x.getAttributeValue(null,"time");
                if(day!=null)date=day;
                if(code!=null) {
                    double v=Double.parseDouble(x.getAttributeValue(null,"rate"));
                    if(Double.isFinite(v)&&v>0)values.put(code,v);
                }
            }
            if(values.size()<10 || date==null || !date.matches("\\d{4}-\\d{2}-\\d{2}"))throw new IOException();
        }
    }
    static String read(InputStream is) throws IOException {
        return read(is,1048576);
    }
    static String read(InputStream is,int limit) throws IOException {
        try(InputStream s=is;ByteArrayOutputStream b=new ByteArrayOutputStream()) {
            byte[] buf=new byte[4096]; int k;
            while((k=s.read(buf))!=-1) {
                if(b.size()+k>limit)throw new IOException();
                b.write(buf,0,k);
            }
            return b.toString("UTF-8");
        }
    }
    static boolean endpoint(String s) {
        return Engine.web(s) && s.startsWith("https://") && !s.contains("#") && !s.contains("?");
    }
    static String fetch(String url,String body,String key) throws Exception {
        if(!endpoint(url)) throw new IOException();
        HttpsURLConnection c=(HttpsURLConnection)new URL(url).openConnection();
        c.setConnectTimeout(10000); c.setReadTimeout(45000);
        c.setInstanceFollowRedirects(false);c.setUseCaches(false);
        try {
            // GET /models and POST requests both need credentials. Never forward them on redirects.
            if(!key.isEmpty())c.setRequestProperty("Authorization","Bearer "+key);
            if(body!=null) {
                c.setRequestMethod("POST");c.setDoOutput(true);
                c.setRequestProperty("Content-Type","application/json; charset=utf-8");
                byte[] payload=body.getBytes(StandardCharsets.UTF_8);
                c.setFixedLengthStreamingMode(payload.length);
                try(OutputStream out=c.getOutputStream()){out.write(payload);}
            }
            int status=c.getResponseCode();
            if(status!=200)throw new HttpFailure(status);
            return read(c.getInputStream(),url.equals("https://api.openai.com/v1/models")?12*1048576:1048576);
        } finally {c.disconnect();}
    }
    static class HttpFailure extends IOException {
        final int status;
        HttpFailure(int status){super("HTTP "+status);this.status=status;}
    }
    static SecretKey secret() throws Exception {
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        String alias="aster.ai";
        if(ks.containsAlias(alias))return (SecretKey)ks.getKey(alias,null);
        KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");
        g.init(new KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256).build());
        return g.generateKey();
    }
    static String wrap(String key,String url) throws Exception {
        if(key.isEmpty())return "";
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE,secret());
        c.updateAAD(url.getBytes(StandardCharsets.UTF_8));
        return Base64.encodeToString(c.getIV(),2)+"."+Base64.encodeToString(c.doFinal(key.getBytes(StandardCharsets.UTF_8)),2);
    }
    static String unwrap(String blob,String url) throws Exception {
        if(blob.isEmpty())return "";
        String[] parts=blob.split("\\.");
        Cipher c=Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.DECRYPT_MODE,secret(),new GCMParameterSpec(128,Base64.decode(parts[0],2)));
        c.updateAAD(url.getBytes(StandardCharsets.UTF_8));
        return new String(c.doFinal(Base64.decode(parts[1],2)),StandardCharsets.UTF_8);
    }
    static String ask(String prompt,String url,String model,String encrypted) throws Exception {
        JSONObject msg=new JSONObject().put("role","user").put("content",prompt);
        JSONObject request=new JSONObject().put("model",model).put("messages",new JSONArray().put(msg));
        JSONObject answer=new JSONObject(fetch(url,request.toString(),unwrap(encrypted,url)));
        String result=answer.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content").trim();
        if(result.isEmpty() || result.equals("null"))throw new IOException();
        return result;
    }
}

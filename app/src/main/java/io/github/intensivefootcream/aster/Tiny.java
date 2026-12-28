package io.github.intensivefootcream.aster;

import android.util.Base64;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;

/** Tinify's HTTPS API. Never follow redirects with credentials or trust a foreign output URL. */
final class Tiny {
    static final String API="https://api.tinify.com/shrink",KEY="tinySecret";
    static boolean output(String s){
        return s!=null&&s.matches("https://api\\.tinify\\.com/output/[a-zA-Z0-9_-]{1,256}");
    }
    static HttpsURLConnection connect(String address,String key)throws Exception{
        if(!API.equals(address)&&!output(address))throw new IOException("Unexpected TinyPNG address");
        HttpsURLConnection c=(HttpsURLConnection)new URL(address).openConnection();
        c.setInstanceFollowRedirects(false);c.setUseCaches(false);
        c.setConnectTimeout(12000);c.setReadTimeout(45000);
        c.setRequestProperty("Authorization","Basic "+Base64.encodeToString(("api:"+key).getBytes(StandardCharsets.UTF_8),Base64.NO_WRAP));
        return c;
    }
    static int shrink(File source,File target,String token)throws Exception{
        String key=Connections.unwrap(token,API);
        if(key.isEmpty())throw new IOException("Set up your TinyPNG key");
        HttpsURLConnection c=connect(API,key);
        int count;String address;
        try{
            c.setRequestMethod("POST");c.setDoOutput(true);c.setFixedLengthStreamingMode(source.length());
            c.setRequestProperty("Content-Type","image/png");
            try(OutputStream out=c.getOutputStream();InputStream in=new FileInputStream(source)){Pictures.copy(in,out,64000000);}
            int code=c.getResponseCode();
            if(code==401||code==403)throw new IOException("TinyPNG rejected the key. Check your account.");
            if(code==429)throw new IOException("TinyPNG limit reached. Use local compression.");
            if(code!=201)throw new IOException("TinyPNG declined this image (HTTP "+code+")");
            count=c.getHeaderFieldInt("Compression-Count",-1);
            address=c.getHeaderField("Location");
            if(!output(address))throw new IOException("Invalid TinyPNG result");
        }finally{c.disconnect();}
        c=connect(address,key);
        try{
            if(c.getResponseCode()!=200)throw new IOException("Could not retrieve compressed image");
            try(InputStream in=c.getInputStream();FileOutputStream out=new FileOutputStream(target)){Pictures.copy(in,out,64000000);}
        }finally{c.disconnect();}
        return count;
    }
}

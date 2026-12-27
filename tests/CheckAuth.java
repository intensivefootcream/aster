package io.github.intensivefootcream.aster;
import java.net.*;
import java.io.*;
import java.security.cert.Certificate;
import javax.net.ssl.HttpsURLConnection;

/** A fake HTTPS transport intercepts all URL requests in this test JVM. */
public class CheckAuth {
    static Fake last;
    static final class Fake extends HttpsURLConnection {
        Fake(URL url){super(url);}
        public void connect(){}
        public void disconnect(){}
        public boolean usingProxy(){return false;}
        public String getCipherSuite(){return "test";}
        public Certificate[] getLocalCertificates(){return null;}
        public Certificate[] getServerCertificates(){return null;}
        public int getResponseCode(){return 200;}
        public InputStream getInputStream(){return new ByteArrayInputStream(new byte[0]);}
        public OutputStream getOutputStream(){return new ByteArrayOutputStream();}
    }
    static void check(boolean b){if(!b)throw new AssertionError("Unexpected request configuration");}
    public static void main(String[] args)throws Exception{
        URL.setURLStreamHandlerFactory(protocol->new URLStreamHandler(){
            protected URLConnection openConnection(URL u){return last=new Fake(u);}
        });
        Connections.fetch("https://api.openai.com/v1/models",null,"test-only");
        check("Bearer test-only".equals(last.getRequestProperty("Authorization")));
        check("GET".equals(last.getRequestMethod())&&!last.getDoOutput());
        check(!last.getInstanceFollowRedirects());
        Connections.fetch(Connections.FEED,null,"");
        check(last.getRequestProperty("Authorization")==null);
        Connections.fetch("https://api.openai.com/v1/chat/completions","{}","test-only");
        check("Bearer test-only".equals(last.getRequestProperty("Authorization"))&&"POST".equals(last.getRequestMethod()));
        System.out.println("5 HTTPS request checks passed");
    }
}

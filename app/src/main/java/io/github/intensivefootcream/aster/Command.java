package io.github.intensivefootcream.aster;

import java.net.URI;
import java.util.*;
import java.util.regex.*;

final class Command {
    static final Map<String,String> names=new HashMap<>();
    static {
        add("f","f file files find"); add("preview","pv preview");
        add("app","a app apps"); add("vol","v vol volume");
        add("mute","mute");add("unmute","unmute");add("lock","lock");
        add("awake","awake sa");add("song","song songhop sh");add("help","aliases commands");
    }
    static void add(String command,String words){for(String name:words.split(" "))names.put(name,command);}
    static String key(String raw){
        int i=raw.indexOf(' ');return (i<0?raw:raw.substring(0,i)).toLowerCase(Locale.ROOT);
    }
    static String tail(String s){int i=s.indexOf(' ');return i<0?"":s.substring(i+1).trim();}
    static int minutes(String text){
        Matcher m=Pattern.compile("^(\\d{1,4}) *(m|min|minutes?|h|hours?)?$").matcher(text);
        if(!m.matches())return -1;
        int n=Integer.parseInt(m.group(1));
        if(m.group(2)!=null&&m.group(2).startsWith("h"))n*=60;
        return n>=1&&n<=1440?n:-1;
    }
    static int level(String arg,int now,int min,int max){
        if(arg.equals("up")||arg.equals("+"))return Math.min(max,now+1);
        if(arg.equals("down")||arg.equals("-"))return Math.max(min,now-1);
        if(!arg.matches("[+-]?\\d{1,3}%?"))return -1;
        int n=Integer.parseInt(arg.replace("%",""));
        if(Math.abs(n)>100)return -1;
        boolean relative=arg.startsWith("+")||arg.startsWith("-");
        int delta=Math.round(n*(max-min)/100f);
        return Math.max(min,Math.min(max,(relative?now:min)+delta));
    }
    static final Set<String> music=new HashSet<>(Arrays.asList(("open.spotify.com spotify.link spoti.fi spotify.app.link music.apple.com apple.co itunes.apple.com music.youtube.com youtube.com youtu.be m.youtube.com music.app.goo.gl tidal.com listen.tidal.com tidal.link deezer.com link.deezer.com deezer.page.link dzr.page.link soundcloud.com on.soundcloud.com m.soundcloud.com music.amazon.com music.amazon.co.uk music.amazon.de music.amazon.fr music.amazon.it music.amazon.es music.amazon.in music.amazon.co.jp amzn.to qobuz.com open.qobuz.com play.qobuz.com song.link album.link odesli.co lnk.to").split(" ")));
    static String linkInText(String raw){
        String whole=raw.trim();
        if(Engine.web(whole))return whole;
        Matcher m=Pattern.compile("(?i)https?://[^\\s<>\"\\u0000-\\u001f]+").matcher(raw);
        while(m.find()){
            String link=m.group().replaceFirst("[.!?,;\\]]+$","");
            if(link.endsWith(")")&&!link.contains("("))link=link.substring(0,link.length()-1);
            if(Engine.web(link))return link;
        }
        return null;
    }
    static String musicLink(String raw){
        Matcher m=Pattern.compile("(?i)https?://[^\\s<>\"\\u0000-\\u001f]+").matcher(raw);
        while(m.find()){
            String s=m.group().replaceFirst("[.!?,;)\\]]+$","");
            if(s.length()>4096||!Engine.web(s))continue;
            URI u=URI.create(s);
            String host=u.getHost().toLowerCase(Locale.ROOT).replaceFirst("^www\\.","");
            if((music.contains(host)||host.endsWith(".lnk.to"))&&u.getPort()<0&&u.getPath().length()>1)return s;
        }
        return null;
    }
    static String[] taskLines(String text){
        LinkedHashSet<String> out=new LinkedHashSet<>();
        for(String raw:text.split("\\r?\\n")){
            String line=raw.trim().replaceFirst("^(?:[-*•] |[0-9]+[.)] +)?(?:\\[[ xX]\\] *)?","").trim();
            if(!line.isEmpty()&&!line.startsWith("#")&&!line.endsWith(":"))out.add(line);
        }
        return out.toArray(new String[0]);
    }
}

package io.github.intensivefootcream.aster;

import java.time.*;
import java.util.*;
import java.util.regex.*;
import java.nio.charset.StandardCharsets;

final class Utility {
    static String expand(String s,LocalDateTime now){
        return s.replace("{date}",now.toLocalDate().toString()).replace("{time}",now.toLocalTime().withSecond(0).withNano(0).toString())
                .replace("{tomorrow}",now.toLocalDate().plusDays(1).toString());
    }
    static String date(String text,LocalDate today){
        if(text.length()>64)return null;
        Matcher m=Pattern.compile("(?i)^(today|tomorrow|yesterday|\\d{4}-\\d{2}-\\d{2})(?:\\s*([+-])\\s*(\\d{1,5})\\s*(days?|weeks?|months?|years?))?$").matcher(text);
        if(!m.matches())return null;
        try{
            String start=m.group(1).toLowerCase(Locale.ROOT);
            LocalDate d=start.equals("today")?today:start.equals("tomorrow")?today.plusDays(1):start.equals("yesterday")?today.minusDays(1):LocalDate.parse(start);
            if(m.group(2)==null)return d.toString();
            int n=(m.group(2).equals("-")?-1:1)*Integer.parseInt(m.group(3));
            switch(Character.toLowerCase(m.group(4).charAt(0))){
                case 'w':return d.plusWeeks(n).toString();case 'm':return d.plusMonths(n).toString();
                case 'y':return d.plusYears(n).toString();default:return d.plusDays(n).toString();
            }
        }catch(DateTimeException e){return null;}
    }
    static String[] cases(String s){
        String words=s.replaceAll("([\\p{Ll}\\d])(\\p{Lu})","$1 $2").replaceAll("[^\\p{L}\\p{M}\\p{N}]+"," ").trim().toLowerCase(Locale.ROOT);
        if(words.isEmpty())return new String[0];
        StringBuilder title=new StringBuilder(),camel=new StringBuilder();
        for(String word:words.split(" ")){
            String next=word.substring(0,1).toUpperCase(Locale.ROOT)+word.substring(1);
            if(title.length()>0)title.append(" ");
            title.append(next);camel.append(camel.length()==0?word:next);
        }
        return new String[]{title.toString(),camel.toString(),words.replace(' ','_'),words.replace(' ','-'),words.toUpperCase(Locale.ROOT),words};
    }
    static String[] colours(String text){
        if(!text.matches("#(?:[0-9a-fA-F]{3}|[0-9a-fA-F]{6})"))return null;
        String hex=text.substring(1).toUpperCase(Locale.ROOT);
        if(hex.length()==3)hex=hex.replaceAll("(.)","$1$1");
        int x=Integer.parseInt(hex,16);
        int red=x>>16,green=(x>>8)&255,blue=x&255;
        double r=red/255d,g=green/255d,b=blue/255d,hi=Math.max(r,Math.max(g,b)),lo=Math.min(r,Math.min(g,b)),d=hi-lo,l=(hi+lo)/2;
        double h=d==0?0:60*(hi==r?(g-b)/d:hi==g?(b-r)/d+2:(r-g)/d+4);
        double sat=d==0?0:d/(1-Math.abs(2*l-1));
        return new String[]{"#"+hex,"rgb("+red+", "+green+", "+blue+")","hsl("+(Math.round(h+360)%360)+", "+Math.round(sat*100)+"%, "+Math.round(l*100)+"%)"};
    }
}

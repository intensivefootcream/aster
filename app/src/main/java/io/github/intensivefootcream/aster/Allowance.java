package io.github.intensivefootcream.aster;

import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.regex.*;

/** Parse only labelled allowance windows. Never infer usage from message counts. */
final class Allowance {
    static final Pattern WINDOW=Pattern.compile("(?<!in )\\b(current session|(?:5|five)[ -]?hour(?:s)?|5h|7d|weekly(?: limits?)?|(?:7|seven)[ -]?day(?:s)?|this week|extra usage|usage credits|fable only|opus only|sonnet only)\\b");
    static final Pattern PERCENT=Pattern.compile("(?<![.\\d-])(100|[1-9]?\\d)(?:\\.(\\d+))?\\s*%\\s*(used|spent|consumed|remaining|left|available)?");
    static final Pattern SPAN=Pattern.compile("(\\d{1,4})\\s*(days?|d|hours?|hrs?|h|minutes?|mins?|m|seconds?|secs?|s)\\b");
    static final Pattern CLOCK=Pattern.compile("(?<![\\d:])(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?\\b");
    static final Pattern DATE=Pattern.compile("\\b(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]* (\\d{1,2})\\b");
    static final String[] DAYS={"mon","tue","wed","thu","fri","sat","sun"};
    static final class Reading {
        final int used;
        final long reset;
        Reading(int used,long reset){this.used=used;this.reset=reset;}
    }
    static String clean(String s){
        return s.toLowerCase(Locale.ROOT).replaceAll("[\\s\\p{Z}]+"," ").replace('‑','-').replace('–','-').replace('−','-').replace(" %","%").trim();
    }
    static Reading[] parse(String raw,ZonedDateTime now){
        Reading[] out=new Reading[2];
        String s=clean(raw);
        Matcher m=WINDOW.matcher(s);
        int start=0,which=-1;
        while(m.find()){
            if(which>=0&&out[which]==null)out[which]=read(s.substring(start,m.start()),now,which);
            String key=m.group();
            which=key.matches("current session|5.*|five.*")?0:key.matches("weekly.*|this week|7.*|seven.*")?1:-1;
            start=m.end();
        }
        if(which>=0&&out[which]==null)out[which]=read(s.substring(start),now,which);
        return out;
    }
    static Reading read(String s,ZonedDateTime now,int which){
        Matcher p=PERCENT.matcher(s);
        if(!p.find())return null;
        double percent=Double.parseDouble(p.group(1)+(p.group(2)==null?"":"."+p.group(2)));
        String unit=p.group(3);
        if(unit==null){
            String before=s.substring(0,p.start()).trim();
            if(before.matches(".*(remaining|left|available)[: ]*"))unit="left";
            else if(before.matches(".*(used|spent|consumed)[: ]*"))unit="used";
        }
        if(unit==null||percent>100||p.find())return null;
        int used=(int)Math.round(unit.matches("remaining|left|available")?100-percent:percent);
        String rest=PERCENT.matcher(s).replaceAll(" ");
        long reset=0;
        Matcher label=Pattern.compile("\\b(?:resets?|refreshes?|renews?)\\b").matcher(rest);
        if(label.find())try{
            reset=deadline(rest.substring(label.end()).trim(),now);
            long delta=reset-now.toInstant().toEpochMilli();
            if(delta<=0||delta>(which==0?301:10141)*60000L)reset=0;
        }catch(DateTimeException|NumberFormatException ignored){}
        return new Reading(used,reset);
    }
    static long deadline(String text,ZonedDateTime now){
        Matcher timer=Pattern.compile("^in (\\d{1,3}):(\\d{2})(?::(\\d{2}))?\\b").matcher(text);
        if(timer.find()){
            int m=Integer.parseInt(timer.group(2)),s=timer.group(3)==null?0:Integer.parseInt(timer.group(3));
            if(m>59||s>59)return 0;
            return now.plusHours(Integer.parseInt(timer.group(1))).plusMinutes(m).plusSeconds(s).toInstant().toEpochMilli();
        }
        Matcher span=SPAN.matcher(text);long seconds=0;
        while(span.find()){
            char unit=span.group(2).charAt(0);
            seconds+=Long.parseLong(span.group(1))*(unit=='d'?86400L:unit=='h'?3600L:unit=='m'?60L:1L);
        }
        if(seconds>0)return now.plusSeconds(seconds).toInstant().toEpochMilli();
        if(text.matches(".*\\b(utc|gmt|pst|pdt|est|edt)\\b.*"))return 0;
        LocalDate day=now.toLocalDate();boolean fixed=false;
        Matcher date=DATE.matcher(text);
        if(date.find()){
            int month="janfebmaraprmayjunjulaugsepoctnovdec".indexOf(date.group(1))/3+1;
            day=LocalDate.of(day.getYear(),month,Integer.parseInt(date.group(2)));
            if(day.isBefore(now.toLocalDate()))day=day.plusYears(1);
            text=text.substring(0,date.start())+" "+text.substring(date.end());fixed=true;
        }else if(text.contains("tomorrow")){day=day.plusDays(1);fixed=true;}
        else for(int i=0;i<7;i++)if(text.matches(".*\\b"+DAYS[i]+"[a-z]*\\b.*")){
            day=day.with(TemporalAdjusters.nextOrSame(DayOfWeek.of(i+1)));fixed=true;break;
        }
        Matcher clock=CLOCK.matcher(text);
        while(clock.find()){
            if(clock.group(2)==null&&clock.group(3)==null)continue;
            int hour=Integer.parseInt(clock.group(1)),minute=clock.group(2)==null?0:Integer.parseInt(clock.group(2));
            if(clock.group(3)!=null){
                if(hour<1||hour>12)return 0;
                hour=hour%12+("pm".equals(clock.group(3))?12:0);
            }
            ZonedDateTime dt=day.atTime(hour,minute).atZone(now.getZone());
            if(!dt.isAfter(now)&&!fixed&&!text.contains("today"))dt=dt.plusDays(1);
            return dt.toInstant().toEpochMilli();
        }
        return 0;
    }
    static String left(long reset,long now){
        if(reset==0)return "No time";
        if(reset<=now)return "Refresh";
        long min=(reset-now+59999)/60000;
        return min>=1440?min/1440+"d "+(min%1440)/60+"h":min>=60?min/60+"h "+min%60+"m":min+"m";
    }
}

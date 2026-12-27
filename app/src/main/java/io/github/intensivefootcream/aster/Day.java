package io.github.intensivefootcream.aster;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** One expanded CalendarContract occurrence. All-day dates are UTC calendar dates, never local instants. */
final class Day {
    static final DateTimeFormatter CLOCK=DateTimeFormatter.ofPattern("HH:mm",Locale.US);
    static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("EEE d MMM",Locale.ENGLISH);
    static final class Slot {
        final long id,calendar,start,end;
        final String title,place,source;
        final boolean all,busy;
        final int color;
        Slot(long id,long calendar,long start,long end,String title,String place,String source,boolean all,boolean busy,int color){
            this.id=id;this.calendar=calendar;this.start=start;this.end=end;this.title=title;this.place=place;this.source=source;
            this.all=all;this.busy=busy;this.color=color;
        }
        LocalDateTime at(long millis){return LocalDateTime.ofInstant(Instant.ofEpochMilli(millis),all?ZoneOffset.UTC:ZoneId.systemDefault());}
        LocalDate first(){return at(start).toLocalDate();}
        LocalDate last(){return at(Math.max(start,end-1)).toLocalDate();}
        boolean today(LocalDate d){return !first().isAfter(d)&&!last().isBefore(d);}
        boolean open(long now,LocalDate d){return all?!last().isBefore(d):end>now;}
        String range(){
            if(all)return "All day"+(!last().equals(first())?" through "+DATE.format(last()):"");
            return CLOCK.format(at(start))+"–"+(at(end).toLocalDate().equals(first())?"":DATE.format(at(end))+" ")+CLOCK.format(at(end));
        }
        String info(){return DATE.format(first())+"  ·  "+range()+"  ·  "+(place.isEmpty()?source:place);}
        String badge(long now){
            if(all)return "All day";
            if(start<=now)return "Now";
            long min=(start-now+59999)/60000;
            if(min<60)return "In "+min+" min";
            if(min<360)return "In "+min/60+"h"+(min%60==0?"":" "+min%60+"m");
            return CLOCK.format(at(start));
        }
    }
    static String clean(String s,int max){
        if(s==null)return "";
        String t=s.replaceAll("[\\p{Cntrl}\\s]+"," ").trim();
        return t.length()<=max?t:t.substring(0,max-1)+"…";
    }
    static List<Slot> next(List<Slot> events,long now,LocalDate day){
        ArrayList<Slot> result=new ArrayList<>();
        for(Slot x:events)if(x.open(now,day))result.add(x);
        result.sort(Comparator.comparing((Slot x)->x.first().isBefore(day)?day:x.first())
            .thenComparing(x->x.all).thenComparingLong(x->x.start));
        return result;
    }
    static boolean overlap(Slot e,long from,long until){return e.busy&&!e.all&&e.start<until&&e.end>from;}
    static String local(List<Slot> items,long now,LocalDate day,int due,int late,boolean connected){
        int count=0;long last=0,gap=0;String conflict="",free="";
        for(Slot e:items){
            if(!e.open(now,day)||!e.today(day)||e.all||!e.busy)continue;
            count++;
            if(last>e.start&&conflict.isEmpty())conflict=CLOCK.format(e.at(Math.max(now,e.start)));
            long space=(e.start-Math.max(now,last))/60000;
            if(space>=30&&gap==0){gap=space;free=CLOCK.format(e.at(e.start));}
            last=Math.max(last,e.end);
        }
        String first=!connected?"Calendar is off.":count==0?"No timed commitments left today.":count==1?"One timed commitment left today.":count+" timed commitments left today.";
        String second=!conflict.isEmpty()?"Events overlap at "+conflict+".":
            late>0?late+(late==1?" task is":" tasks are")+" overdue.":
            due>0?due+(due==1?" task is":" tasks are")+" due today.":
            gap>=30&&gap<=180?"You have a "+gap+" min gap before "+free+".":"No tasks due today.";
        return first+" "+second;
    }
}

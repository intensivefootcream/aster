package io.github.intensivefootcream.aster;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Predicate;

/** Hours represent [time, time+3600). All conversions are from UTC instants. */
final class Forecast {
    static final class Hour {
        long time; double temp,wind,gust,mm,chance; String sky;
        Hour(long t,double temp,double wind,double gust,double mm,double chance,String sky){
            time=t;this.temp=temp;this.wind=wind;this.gust=gust;this.mm=mm;this.chance=chance;this.sky=sky;
        }
        double apparent=Double.NaN;
        Hour feels(double c){apparent=c;return this;}
        // Shade apparent temperature. Wind is stored in km/h, the equation takes m/s.
        Hour humidity(double rh){
            if(!Double.isFinite(rh)||rh<0||rh>100)return this;
            double vapour=rh*.06105*Math.exp(17.27*temp/(237.7+temp));
            return feels(temp+.33*vapour-.70*wind/3.6-4);
        }
        String feelsLike(){return Double.isFinite(apparent)?"Feels like "+Math.round(apparent)+"°":"";}
        boolean wet(){return mm>=.1||chance>=50;}
        boolean windy(int limit){return wind>=limit||gust>=limit*1.5;}
        String windReadout(){
            return "Wind "+Math.round(wind)+(gust<0?"":"  ·  Gusts "+Math.round(gust))+" km/h";
        }
        String effort(int limit){
            if(wind>=limit)return "Strong wind";
            if(gust>=limit*1.5)return "Strong gusts";
            if(wind<6)return "Light wind";
            return wind<limit*.65?"Gentle breeze":"Breezy";
        }
        String speed(){return Math.round(wind)+(gust>=0?" / "+Math.round(gust):"")+" km/h";}
    }
    final ArrayList<Hour> hours=new ArrayList<>();
    final ZoneId zone;
    final long now,end;
    int limit;
    Forecast(List<Hour> input,Instant clock,ZoneId zone,int limit){
        this.zone=zone;this.limit=limit;
        now=clock.getEpochSecond();
        end=clock.atZone(zone).toLocalDate().plusDays(1).atStartOfDay(zone).toEpochSecond();
        for(Hour h:input)if(h.time+3600>now&&h.time<end)hours.add(h);
    }
    Hour first(){return hours.isEmpty()||hours.get(0).time>now?null:hours.get(0);}
    String time(long sec){return DateTimeFormatter.ofPattern("HH:mm").format(Instant.ofEpochSecond(sec).atZone(zone));}
    String windows(Predicate<Hour> condition){
        String result="";int n=0;
        for(int i=0;i<hours.size();i++){
            Hour start=hours.get(i);if(!condition.test(start))continue;
            while(i+1<hours.size()&&hours.get(i+1).time==hours.get(i).time+3600&&condition.test(hours.get(i+1)))i++;
            long until=hours.get(i).time+3600;
            if(++n>2)return result+" + more";
            result+=(n==1?"":", ")+(start.time<=now?"now":time(start.time))+"–"+(until>=end?"00:00":time(until));
        }
        return result;
    }
    // Keep an actual time slot for unavailable hours. Never squeeze a gap out of the chart.
    Hour[] timeline(List<Hour> data){
        Hour[] slots=new Hour[12];
        Hour start=first();
        if(start!=null)for(Hour x:data){
            long seconds=x.time-start.time;
            if(seconds>=0&&seconds<slots.length*3600&&seconds%3600==0)slots[(int)(seconds/3600)]=x;
        }
        return slots;
    }
    boolean partial(){
        long t=now;
        for(Hour h:hours){if(h.time>t)return true;t=h.time+3600;}
        return t<end;
    }
    String rain(){
        String periods=windows(Hour::wet);
        if(periods.isEmpty())return partial()?"Rain · partial forecast":"No rain expected today";
        boolean snow=false,rain=false,mixed=false;
        for(Hour h:hours)if(h.wet()){
            if(h.sky.equals("Snow"))snow=true;
            else if(h.sky.equals("Sleet"))mixed=true;
            else rain=true;
        }
        return (mixed||snow&&rain?"Rain / snow":snow?"Snow":"Rain")+"  "+periods;
    }
    String bike(){
        String periods=windows(h->h.windy(limit));
        if(periods.isEmpty())return partial()?"Bike · partial wind data":"Bike · below wind limit";
        return "Bike · strong wind  "+periods;
    }
}

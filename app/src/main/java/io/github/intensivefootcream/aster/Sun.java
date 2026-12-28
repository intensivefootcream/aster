package io.github.intensivefootcream.aster;

import java.time.*;
import static java.lang.Math.*;

/** Apparent upper-limb rise/set on a flat horizon. Solve within a device-local day,
 * including days with an offset change and locations across the date line. */
final class Sun {
    long rise=-1,set=-1;
    boolean above;
    static Sun today(String grid,Forecast forecast){
        try{
            String[] parts=grid.split(",");
            if(parts.length!=2)return null;
            double lat=Double.parseDouble(parts[0]),lon=Double.parseDouble(parts[1]);
            if(!(abs(lat)<=90&&abs(lon)<=180))return null;
            return new Sun(lat,lon,Instant.ofEpochSecond(forecast.now).atZone(forecast.zone).toLocalDate(),forecast.zone);
        }catch(NumberFormatException e){return null;}
    }
    Sun(double lat,double lon,LocalDate day,ZoneId zone){
        long start=day.atStartOfDay(zone).toEpochSecond(),end=day.plusDays(1).atStartOfDay(zone).toEpochSecond();
        double north=sin(toRadians(lat)),east=cos(toRadians(lat));
        boolean previous=above=up(start,north,east,lon);
        for(long t=start;t<end;t+=600){
            long right=min(end,t+600),left=t;
            boolean next=up(right,north,east,lon);
            if(next==previous)continue;
            while(right-left>1){
                long mid=(left+right)/2;
                if(up(mid,north,east,lon)==previous)left=mid;else right=mid;
            }
            if(next)rise=right;else set=right;
            previous=next;
        }
    }
    // Low-order solar longitude, obliquity and Greenwich sidereal angle (degrees).
    static boolean up(long sec,double north,double east,double lon){
        double days=sec/86400.0-10957.5;
        double g=toRadians(357.529+.98560028*days);
        double lambda=toRadians(280.459+.98564736*days+1.915*sin(g)+.020*sin(2*g));
        double eps=toRadians(23.439-.00000036*days);
        double dec=asin(sin(eps)*sin(lambda));
        double ha=toRadians(280.46061837+360.98564736629*days+lon)-atan2(cos(eps)*sin(lambda),cos(lambda));
        return north*sin(dec)+east*cos(dec)*cos(ha)>=sin(toRadians(-.833));
    }
    String time(Forecast f,long t){return t<0?"—":f.time((t+30)/60*60);}
    String polar(){return above?"Midnight sun":"Polar night";}
    String describe(Forecast f){
        return rise<0&&set<0?polar():"Sunrise "+time(f,rise)+" · Sunset "+time(f,set);
    }
}

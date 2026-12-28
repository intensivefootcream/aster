package io.github.intensivefootcream.aster;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.location.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import android.net.Uri;
import android.provider.Settings;
import java.net.*;
import java.time.*;
import java.util.*;
import org.json.*;
import static android.view.ViewGroup.LayoutParams.*;
import static io.github.intensivefootcream.aster.R.drawable.*;
import io.github.intensivefootcream.aster.Forecast.Hour;

/** Foreground-only location, one rounded grid point, no shared API key. */
final class Weather {
    final Palette a;
    final SharedPreferences p;
    static final String[] names={"MET Norway (Yr forecast data)","Open-Meteo"};
    static final String PERMISSION=Manifest.permission.ACCESS_COARSE_LOCATION;
    ArrayList<Hour> hours=new ArrayList<>();
    String status="",place="",point="";
    long fetched,expires,checked,nextTry;
    int generation;
    boolean busy,foreground;
    CancellationSignal cancel;
    LocationListener legacy;
    final Runnable tick=this::tick;
    void tick(){if(foreground){resume();a.update();}}
    Weather(Palette a){this.a=a;p=a.prefs;read();}
    boolean visible(){return p.getBoolean("wxShow",true);}
    int source(){return p.getInt("wxProvider",0);}
    int limit(){return p.getInt("wxLimit",25);}
    boolean manual(){return p.getBoolean("wxFixed",false);}
    boolean allowed(){return a.checkSelfPermission(PERMISSION)==0;}
    String credit(){return source()==0?"MET Norway":"Open-Meteo";}
    Forecast forecast(){return new Forecast(hours,Instant.now(),ZoneId.systemDefault(),limit());}
    static String metSky(String s){
        if(s.contains("thunder"))return "Thunder";
        if(s.contains("snow"))return "Snow";
        if(s.contains("sleet"))return "Sleet";
        if(s.contains("rain"))return "Rain";
        if(s.contains("partly"))return "Partly cloudy";
        if(s.contains("cloudy"))return "Cloudy";
        if(s.contains("fog"))return "Fog";
        if(s.contains("clear"))return "Clear";
        return s.contains("fair")?"Fair":"";
    }
    static String wmo(int code){
        if(code<0)return "";
        if(code>=95)return "Thunder";
        if(code>=85||code>=70&&code<80)return "Snow";
        if(code>=50)return "Rain";
        return code>=40?"Fog":code==0?"Clear":code==3?"Cloudy":"Partly cloudy";
    }
    static ArrayList<Hour> parse(int provider,JSONObject root)throws Exception{
        ArrayList<Hour> h=new ArrayList<>();
        if(provider==0){
            JSONArray list=root.getJSONObject("properties").getJSONArray("timeseries");
            for(int i=0;i<list.length()&&h.size()<60;i++){
                JSONObject step=list.getJSONObject(i),data=step.getJSONObject("data"),next=data.optJSONObject("next_1_hours");
                if(next==null)continue;
                JSONObject d=data.getJSONObject("instant").getJSONObject("details"),n=next.getJSONObject("details");
                h.add(new Hour(Instant.parse(step.getString("time")).getEpochSecond(),d.getDouble("air_temperature"),
                    d.getDouble("wind_speed")*3.6,d.optDouble("wind_speed_of_gust",-1)*3.6,n.getDouble("precipitation_amount"),
                    n.optDouble("probability_of_precipitation",-1),metSky(next.getJSONObject("summary").optString("symbol_code"))));
            }
        }else{
            JSONObject data=root.getJSONObject("hourly");JSONArray times=data.getJSONArray("time");
            // Open-Meteo reports accumulated precipitation and maximum gust for the preceding hour.
            for(int i=0;i+1<times.length();i++){
                double temp=data.getJSONArray("temperature_2m").optDouble(i),wind=data.getJSONArray("wind_speed_10m").optDouble(i),
                    mm=data.getJSONArray("precipitation").optDouble(i+1);
                if(!Double.isFinite(temp)||!Double.isFinite(wind)||!Double.isFinite(mm))continue;
                h.add(new Hour(times.getLong(i),temp,wind,data.getJSONArray("wind_gusts_10m").optDouble(i+1,-1),mm,
                    data.getJSONArray("precipitation_probability").optDouble(i+1,-1),wmo(data.getJSONArray("weather_code").optInt(i+1,-1))));
            }
        }
        if(h.isEmpty())throw new JSONException("No hours");
        return h;
    }
    void read(){
        try{
            String saved=p.getString("wxData","");if(saved.isEmpty())return;
            JSONObject o=new JSONObject(Connections.unwrap(saved,"weather"));
            if(o.getInt("provider")!=source())return;
            JSONArray list=o.getJSONArray("hours");
            for(int i=0;i<list.length();i++){
                JSONArray j=list.getJSONArray(i);hours.add(new Hour(j.getLong(0),j.getDouble(1),j.getDouble(2),j.getDouble(3),j.getDouble(4),j.getDouble(5),j.getString(6)));
            }
            place=o.getString("place");point=o.getString("grid");fetched=o.getLong("time");expires=o.getLong("expires");
        }catch(Exception e){hours.clear();status="Set location again";}
    }
    void persist(){
        try{
            JSONArray list=new JSONArray();
            for(Hour h:hours)list.put(new JSONArray().put(h.time).put(h.temp).put(h.wind).put(h.gust).put(h.mm).put(h.chance).put(h.sky));
            String data=new JSONObject().put("provider",source()).put("place",place).put("grid",point).put("time",fetched)
                .put("expires",expires).put("hours",list).toString();
            p.edit().putString("wxData",Connections.wrap(data,"weather")).apply();
        }catch(Exception e){status="Couldn’t cache weather";}
    }
    void stopLocation(){
        if(cancel!=null)cancel.cancel();cancel=null;
        if(legacy!=null)try{a.getSystemService(LocationManager.class).removeUpdates(legacy);}catch(Exception ignored){}
        legacy=null;
    }
    void reset(){
        generation++;stopLocation();busy=false;nextTry=checked=fetched=expires=0;hours.clear();status="";
        p.edit().remove("wxData").apply();
    }
    void pause(){
        foreground=false;a.ui.removeCallbacks(tick);
        if(legacy!=null||cancel!=null){stopLocation();generation++;busy=false;}
    }
    void resume(){
        foreground=true;a.ui.removeCallbacks(tick);a.ui.postDelayed(tick,60000);
        if(!visible()||busy||System.currentTimeMillis()<nextTry)return;
        if(manual()){
            if(!point.isEmpty()&&System.currentTimeMillis()>=expires)fetch(point,place);
        }else if(allowed()&&p.getBoolean("wxEnabled",false)){
            if(System.currentTimeMillis()-checked>=600000||System.currentTimeMillis()>=expires)locate();
        }else if(!point.isEmpty()){reset();point=place="";}
    }
    void useDevice(){
        reset();point=place="";
        p.edit().putBoolean("wxFixed",false).putBoolean("wxShow",true).putBoolean("wxEnabled",true).apply();
        if(!allowed()){
            if(p.getBoolean("wxAsked",false)&&!a.shouldShowRequestPermissionRationale(PERMISSION))
                a.systemPage(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+a.getPackageName())));
            else{p.edit().putBoolean("wxAsked",true).apply();a.requestPermissions(new String[]{PERMISSION},83);}
        }else if(!a.getSystemService(LocationManager.class).isLocationEnabled())a.systemPage(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
        else resume();
        refresh();
    }
    void refresh(){a.update();if(a.inSettings()&&a.preferences.page==10)a.redraw();}
    void problem(String message){
        busy=false;status=message;nextTry=System.currentTimeMillis()+180000;refresh();
    }
    void locate(){
        LocationManager l=a.getSystemService(LocationManager.class);
        if(l==null||!l.isLocationEnabled()){problem("Turn on device location");return;}
        int token=++generation;busy=true;status="Finding your area…";
        try{
            Location best=null;String provider=null;
            for(String name:new String[]{"fused","network","passive"}){
                if(!l.getAllProviders().contains(name)||!l.isProviderEnabled(name))continue;
                Location last=l.getLastKnownLocation(name);
                if(last!=null&&(best==null||best.getElapsedRealtimeNanos()<last.getElapsedRealtimeNanos()))best=last;
                if(provider==null&&!"passive".equals(name))provider=name;
            }
            if(best!=null&&SystemClock.elapsedRealtimeNanos()-best.getElapsedRealtimeNanos()<900000000000L){located(token,best);return;}
            if(provider==null){problem("No location fix · choose a city");return;}
            if(Build.VERSION.SDK_INT>=30){
                cancel=new CancellationSignal();
                l.getCurrentLocation(provider,cancel,a.getMainExecutor(),pos->located(token,pos));
            }else{
                legacy=new LocationListener(){
                    public void onLocationChanged(Location pos){located(token,pos);}
                    public void onStatusChanged(String x,int s,Bundle b){}
                    public void onProviderEnabled(String name){}
                    public void onProviderDisabled(String name){}
                };
                l.requestSingleUpdate(provider,legacy,Looper.getMainLooper());
            }
            a.ui.postDelayed(()->{if(token==generation&&(cancel!=null||legacy!=null))located(token,null);},15000);
        }catch(Exception e){stopLocation();problem("Location unavailable · choose a city");}
    }
    static String grid(double lat,double lon){return String.format(Locale.US,"%.2f,%.2f",lat,lon);}
    void located(int token,Location pos){
        if(token!=generation)return;
        stopLocation();generation++;
        if(pos==null){problem("No location fix · choose a city");return;}
        checked=System.currentTimeMillis();
        fetch(grid(pos.getLatitude(),pos.getLongitude()),"Near you");
    }
    void fetch(String grid,String area){
        if(point.equals(grid)&&System.currentTimeMillis()<expires){busy=false;status="";refresh();return;}
        if(!grid.equals(point)){hours.clear();fetched=expires=0;point=grid;place=area;persist();}
        int token=++generation,provider=source();busy=true;status="Updating forecast…";refresh();
        a.pool.execute(()->{
            try{
                String[] xy=grid.split(",");
                String url=provider==0?"https://api.met.no/weatherapi/locationforecast/2.0/complete?lat="+xy[0]+"&lon="+xy[1]:
                    "https://api.open-meteo.com/v1/forecast?latitude="+xy[0]+"&longitude="+xy[1]+"&forecast_days=3&timeformat=unixtime&wind_speed_unit=kmh&hourly=temperature_2m,wind_speed_10m,wind_gusts_10m,precipitation,precipitation_probability,weather_code";
                HttpURLConnection con=(HttpURLConnection)new URL(url).openConnection();
                con.setRequestProperty("User-Agent","AsterAndroid/1.10 https://github.com/intensivefootcream/aster");
                con.setConnectTimeout(9000);con.setReadTimeout(12000);con.setInstanceFollowRedirects(false);
                try{
                    if(con.getResponseCode()!=200)throw new java.io.IOException();
                    ArrayList<Hour> data=parse(provider,new JSONObject(Connections.read(con.getInputStream(),2097152)));
                    long time=System.currentTimeMillis(),expiry=Math.max(time+1800000,con.getExpiration());
                    a.post(()->{if(token==generation){hours=data;busy=false;status="";fetched=time;expires=expiry;persist();refresh();}});
                }finally{con.disconnect();}
            }catch(Exception e){a.post(()->{if(token==generation)problem("Forecast unavailable · retry later");});}
        });
    }
    void city(){
        LinearLayout l=a.form("Android looks up the city you enter. Only the rounded coordinates go to "+credit()+". Times use your device clock.");
        EditText v=a.field(l,"City and country, or latitude, longitude","",false);
        a.dialog("Fixed location").setView(l).setNegativeButton("Cancel",null).setPositiveButton("Find",(x,i)->{
            String search=a.val(v);if(search.isEmpty())return;
            int token=++generation;stopLocation();busy=true;
            a.pool.execute(()->{
                LinkedHashMap<String,Runnable> result=new LinkedHashMap<>();
                try{
                    String[] xy=search.split(",");
                    if(xy.length==2)try{
                        double y=Double.parseDouble(xy[0]),z=Double.parseDouble(xy[1]);
                        if(Math.abs(y)<=90&&Math.abs(z)<=180)result.put(grid(y,z),()->fixed(grid(y,z),"Fixed location"));
                    }catch(Exception ignored){}
                    if(result.isEmpty()){
                        List<Address> matches=new Geocoder(a).getFromLocationName(search,5);
                        if(matches!=null)for(Address m:matches){
                            if(!m.hasLatitude()||!m.hasLongitude())continue;
                            String point=grid(m.getLatitude(),m.getLongitude());
                            String name=m.getLocality()!=null?m.getLocality():m.getFeatureName()!=null?m.getFeatureName():search;
                            result.put(name+(m.getCountryCode()!=null?", "+m.getCountryCode():"")+" · "+point,()->fixed(point,name));
                        }
                    }
                }catch(Exception ignored){}
                a.post(()->{if(generation!=token)return;busy=false;
                    if(result.isEmpty())a.toast("City not found. Try latitude, longitude.");
                    else a.menu("Choose location",result);});
            });
        }).show();
    }
    void fixed(String grid,String name){
        reset();point=grid;place=name;
        p.edit().putBoolean("wxShow",true).putBoolean("wxFixed",true).apply();
        persist();resume();refresh();
    }
    void provider(){
        a.dialog("Weather provider").setSingleChoiceItems(names,source(),(d,i)->{
            d.dismiss();if(i==source())return;
            reset();p.edit().putInt("wxProvider",i).apply();persist();resume();refresh();
        }).show();
    }
    void threshold(){
        LinkedHashMap<String,Runnable> m=new LinkedHashMap<>();
        for(int n:new int[]{15,20,25,30,35,40})
            m.put(n+" km/h   ·   gusts "+(n*1.5)+" km/h",()->{p.edit().putInt("wxLimit",n).apply();refresh();});
        a.menu("Flag strong cycling wind from",m);
    }
    boolean motion(){return p.getBoolean("wxMotion",true);}
    String location(){return place.isEmpty()?"Local forecast":place;}
    String origin(Forecast f){
        return ((!status.isEmpty()&&!busy||System.currentTimeMillis()-fetched>7200000)?"Cached · ":"")+credit()+"  ·  "+f.time(fetched/1000);
    }
    TextView wrap(String s,int size,int color){
        TextView t=a.label(s,size,color,false);t.setSingleLine(false);t.setEllipsize(null);return t;
    }
    LinearLayout overview(Forecast report,boolean narrow){
        Hour h=report.first();
        LinearLayout row=a.bar(false);
        row.addView(new SkyIcon(a,h.sky,motion()),a.lp(44,44,0));a.gap(row,7);
        row.addView(a.label(Math.round(h.temp)+"°",23,a.fg,true));a.gap(row,10);
        LinearLayout info=a.bar(true);
        info.addView(a.label(location()+(h.sky.isEmpty()?"":"  ·  "+h.sky),14,a.fg,true));
        a.gap(info,3);info.addView(a.label(origin(report),11.5f,a.muted,false));
        row.addView(info,a.lp(0,WRAP_CONTENT,1));
        if(!narrow){
            a.gap(row,10);
            LinearLayout lines=a.bar(true);
            lines.addView(a.label(report.rain(),13,a.fg,true));a.gap(lines,3);
            boolean windy=report.bike().contains("strong wind");
            TextView wind=a.label(windy?report.bike():("Bike   ·   "+h.speed()),12.5f,windy?a.color(4):a.color(1),true);
            if(!windy&&report.partial())wind.setText("Wind   ·   "+h.speed()+"   ·   Partial");
            lines.addView(wind);
            if(windy)lines.addView(a.label(h.speed()+" now",11.5f,a.muted,false));
            row.addView(lines,a.lp(0,WRAP_CONTENT,1.15f));
        }
        return row;
    }
    android.app.AlertDialog details(){
        Forecast report=forecast();Hour h=report.first();
        if(h==null||!visible()){a.settings(10);return null;}
        LinearLayout l=a.bar(true);l.setPadding(a.dp(20),a.dp(10),a.dp(20),a.dp(18));
        l.addView(overview(report,true));a.gap(l,13);
        l.addView(wrap(report.rain(),15,a.fg));a.gap(l,6);
        l.addView(wrap(report.bike(),14,report.bike().contains("strong wind")?a.color(4):a.color(1)));
        a.gap(l,5);l.addView(wrap("Wind now   "+h.speed()+(h.gust>=0?"  ·  sustained / gust":"  ·  sustained"),13,a.muted));
        if(!status.isEmpty())l.addView(wrap(status,13,a.muted));
        a.gap(l,18);
        l.addView(a.label("Precipitation   ·   Next 12 hours",14,a.fg,true));
        a.gap(l,8);
        TextView reading=wrap("",14,a.fg);reading.setMinLines(2);reading.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        RainChart chart=new RainChart(a,report,report.timeline(hours),reading);
        l.addView(chart,a.lp(MATCH_PARENT,92,0));a.gap(l,9);l.addView(reading);
        l.addView(wrap("Tap a bar or use ← →. Bars show mm per hour. A dot marks a chance of 50% or more. × means no data.",12,a.muted));
        a.gap(l,12);
        android.app.AlertDialog d=a.organizer.card("Today’s forecast",l);chart.requestFocus();
        LinearLayout actions=a.bar(false);
        actions.addView(a.organizer.button("Settings",false,()->{d.dismiss();a.settings(10);}),a.lp(0,46,1));a.gap(actions,7);
        actions.addView(a.organizer.button("Done",true,d::dismiss),a.lp(0,46,1));l.addView(actions);
        a.gap(l,18);
        l.addView(a.label("Hourly forecast   ·   Today",14,a.fg,true));a.gap(l,5);
        for(Hour x:report.hours){
            TextView hour=wrap(report.time(x.time)+"   "+Math.round(x.temp)+"°   "+x.mm+" mm"+
                (x.chance>=0?"  ("+Math.round(x.chance)+"%)":"")+"   ·   "+x.speed(),13,x.wet()?a.color(5):a.fg);
            hour.setPadding(0,a.dp(7),0,a.dp(7));l.addView(hour);
        }
        a.gap(l,10);
        l.addView(wrap("Device time · °C. Rain is flagged from 0.1 mm or 50% chance. Your wind limit is "+limit()+
            " km/h or gusts of "+(limit()*1.5)+" km/h if available. Conditions vary by route. Forecast from "+credit()+" · CC BY 4.0.",12,a.muted));
        return d;
    }
    void show(){details();}
    void render(LinearLayout view){render(view,false);}
    void render(LinearLayout view,boolean compact){
        view.removeAllViews();
        if(!visible()||a.filter!=0||!a.raw().isEmpty()||a.maxHeight<320){view.setVisibility(View.GONE);return;}
        view.setVisibility(View.VISIBLE);
        LinearLayout card=a.bar(true);
        card.setBackground(a.bg(a.tint(a.color(5),a.dark?18:13),17,a.tint(a.color(5),45)));
        card.setPadding(a.dp(12),a.dp(11),a.dp(12),a.dp(12));
        view.addView(card,a.lp(MATCH_PARENT,WRAP_CONTENT,0));
        Forecast report=forecast();Hour h=report.first();
        LinearLayout lines=a.bar(true);
        String label;
        if(h==null&&status.isEmpty()&&p.getBoolean("minimalHome",false)){
            view.setVisibility(View.GONE);return;
        }
        if(h==null){
            LinearLayout row=a.bar(false);
            row.addView(a.glyph(weather,a.color(5),4),a.lp(34,34,0));a.gap(row,10);
            label=status.isEmpty()?"Set up local weather":status;
            lines.addView(a.label(label,14,a.fg,true));
            lines.addView(a.label("Today’s rain and wind for cycling",12,a.muted,false));
            row.addView(lines,a.lp(0,WRAP_CONTENT,1));row.addView(a.glyph(sliders,a.color(5),3),a.lp(22,22,0));card.addView(row);
        }else{
            boolean small=a.narrow||a.maxHeight<460;
            card.addView(overview(report,small));
            if(small){
                a.gap(card,4);
                TextView conditions=a.label(report.rain()+"   ·   "+report.bike(),12,a.fg,true);
                conditions.setSingleLine(false);conditions.setMaxLines(2);card.addView(conditions);
            }
            if(!compact&&a.maxHeight>=460){
                a.gap(card,9);
                LinearLayout strip=a.bar(false);
                if(!a.narrow){
                    LinearLayout caption=a.bar(true);
                    caption.addView(a.label("12 hours",12,a.color(5),true));a.gap(caption,3);
                    caption.addView(a.label("mm / h",11,a.muted,false));
                    strip.addView(caption,a.lp(64,WRAP_CONTENT,0));
                }
                strip.addView(new RainChart(a,report,report.timeline(hours),null),a.lp(0,50,1));
                card.addView(strip);
            }
            label=location()+" "+Math.round(h.temp)+"°C "+h.sky+" · "+origin(report)+" · "+report.rain()+" · "+report.bike()+" · "+h.speed();
        }
        a.click(card,label+" · Weather details and settings",this::show);
    }
}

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
                    n.optDouble("probability_of_precipitation",-1),metSky(next.getJSONObject("summary").optString("symbol_code"))).humidity(d.optDouble("relative_humidity")));
            }
        }else{
            JSONObject data=root.getJSONObject("hourly");JSONArray times=data.getJSONArray("time"),feels=data.optJSONArray("apparent_temperature");
            // Open-Meteo reports accumulated precipitation and maximum gust for the preceding hour.
            for(int i=0;i+1<times.length();i++){
                double temp=data.getJSONArray("temperature_2m").optDouble(i),wind=data.getJSONArray("wind_speed_10m").optDouble(i),
                    mm=data.getJSONArray("precipitation").optDouble(i+1);
                if(!Double.isFinite(temp)||!Double.isFinite(wind)||!Double.isFinite(mm))continue;
                h.add(new Hour(times.getLong(i),temp,wind,data.getJSONArray("wind_gusts_10m").optDouble(i+1,-1),mm,
                    data.getJSONArray("precipitation_probability").optDouble(i+1,-1),wmo(data.getJSONArray("weather_code").optInt(i+1,-1))).feels(feels==null?Double.NaN:feels.optDouble(i)));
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
                JSONArray j=list.getJSONArray(i);hours.add(new Hour(j.getLong(0),j.getDouble(1),j.getDouble(2),j.getDouble(3),j.getDouble(4),j.getDouble(5),j.getString(6)).feels(j.optDouble(7)));
            }
            place=o.getString("place");point=o.getString("grid");fetched=o.getLong("time");expires=o.getLong("expires");
        }catch(Exception e){hours.clear();status="Set location again";}
    }
    void persist(){
        try{
            JSONArray list=new JSONArray();
            for(Hour h:hours)list.put(new JSONArray().put(h.time).put(h.temp).put(h.wind).put(h.gust).put(h.mm).put(h.chance).put(h.sky).put(Double.isFinite(h.apparent)?(Object)h.apparent:JSONObject.NULL));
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
                    "https://api.open-meteo.com/v1/forecast?latitude="+xy[0]+"&longitude="+xy[1]+"&forecast_days=3&timeformat=unixtime&wind_speed_unit=kmh&hourly=temperature_2m,apparent_temperature,wind_speed_10m,wind_gusts_10m,precipitation,precipitation_probability,weather_code";
                HttpURLConnection con=(HttpURLConnection)new URL(url).openConnection();
                con.setRequestProperty("User-Agent","AsterAndroid/1.13 https://github.com/intensivefootcream/aster");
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
    LinearLayout sunTimes(Forecast f,Sun sun){
        LinearLayout l=a.bar(false);
        if(sun.rise<0&&sun.set<0){l.addView(a.label(sun.polar(),12,a.muted,false));return l;}
        l.setContentDescription(sun.describe(f));
        for(boolean rise:new boolean[]{true,false}){
            if(!rise)a.gap(l,11);
            l.addView(new HorizonIcon(a,rise),a.lp(17,17,0));a.gap(l,4);
            l.addView(a.label(sun.time(f,rise?sun.rise:sun.set),12,a.fg,true));
        }
        return l;
    }
    LinearLayout current(Forecast f,Sun sun,boolean full){
        Hour h=f.first();
        LinearLayout row=a.bar(false),temp=a.bar(true),degrees=a.bar(false);
        temp.setGravity(Gravity.CENTER_HORIZONTAL);
        degrees.addView(new SkyIcon(a,h.sky,motion()),a.lp(34,34,0));a.gap(degrees,3);
        degrees.addView(a.label(Math.round(h.temp)+"°",23,a.fg,true));
        temp.addView(degrees);
        if(!h.feelsLike().isEmpty())temp.addView(a.label(h.feelsLike(),12,a.muted,true));
        row.addView(temp);a.gap(row,12);
        LinearLayout info=a.bar(true);
        TextView name=a.label(location()+(h.sky.isEmpty()?"":"  ·  "+h.sky),14,a.fg,true);
        name.setSingleLine(false);name.setMaxLines(2);info.addView(name);
        if(sun!=null){a.gap(info,2);info.addView(sunTimes(f,sun));}
        a.gap(info,2);TextView credit=a.label(origin(f),11.5f,a.muted,false);
        credit.setSingleLine(false);credit.setMaxLines(2);info.addView(credit);
        row.addView(info,a.lp(0,WRAP_CONTENT,1));
        if(!full){
            a.gap(row,10);
            row.addView(outside(f,false),a.lp(0,WRAP_CONTENT,1.48f));
        }
        return row;
    }
    LinearLayout outside(Forecast f,boolean full){
        LinearLayout row=a.bar(false),lines=a.bar(true);
        Hour h=f.first();boolean strong=!f.windows(x->x.windy(f.limit)).isEmpty();
        String wind=strong?"Strong wind  "+f.windows(x->x.windy(f.limit)):f.partial()?"Partial wind data":"Below wind limit";
        String rain=f.rain();
        TextView rainText=a.label(rain,13,a.fg,true);
        TextView windText=a.label(wind,12.5f,strong?a.color(4):a.color(1),true);
        if(!full){
            windText.setSingleLine(false);rainText.setSingleLine(false);
            windText.setMaxLines(2);rainText.setMaxLines(2);
        }else{
            windText.setText(f.bike());
            windText.setSingleLine(false);rainText.setSingleLine(false);
        }
        lines.addView(rainText);a.gap(lines,2);lines.addView(windText);a.gap(lines,1);
        lines.addView(a.label(h.speed()+(h.gust>=0?"  ·  wind / gust":"  ·  wind"),11.5f,a.muted,false));
        row.addView(lines,a.lp(0,WRAP_CONTENT,1));a.gap(row,4);
        row.addView(new Breeze(a,h,motion()),a.lp(full?64:53,full?52:45,0));
        return row;
    }
    android.app.AlertDialog details(){
        Forecast report=forecast();Hour h=report.first();
        if(h==null||!visible()){a.settings(10);return null;}
        LinearLayout l=a.bar(true);l.setPadding(a.dp(18),a.dp(5),a.dp(18),a.dp(18));
        Sun sun=Sun.today(point,report);
        boolean small=a.panelWidth<a.dp(550)||a.getResources().getConfiguration().fontScale>1.1f;
        l.addView(current(report,sun,small));
        if(small){a.gap(l,9);l.addView(outside(report,true));}
        if(!status.isEmpty())l.addView(wrap(status,13,a.muted));
        a.gap(l,15);
        LinearLayout plots=a.bar(true);
        plots.setBackground(a.bg(a.tint(a.color(2),14),16,a.edge));
        LinearLayout head=a.bar(false);head.setPadding(a.dp(12),a.dp(12),a.dp(12),a.dp(3));
        TextView reading=wrap("",14,a.fg);reading.setMaxLines(2);
        reading.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        head.addView(reading,a.lp(0,WRAP_CONTENT,1));
        head.addView(a.label("12 hours    ←  →",12,a.accent,true));
        plots.addView(head);
        Outlook chart=new Outlook(a,report,report.timeline(hours),reading);
        plots.addView(chart,a.lp(MATCH_PARENT,Math.round(262*chart.scale),0));
        l.addView(plots);a.gap(l,8);
        l.addView(wrap("Dashed lines show feels like and gusts. A dot means a precipitation chance of 50% or more.",12,a.muted));
        a.gap(l,12);
        a.gap(l,5);
        Ui.caption(a,l,"Hourly forecast   ·   Today");
        LinearLayout table=a.bar(true);
        table.setBackground(a.bg(a.tint(a.fg,9),14,a.edge));
        table.setPadding(a.dp(10),a.dp(6),a.dp(10),a.dp(6));
        table.addView(hourRow(report,null));
        for(Hour x:report.hours)table.addView(hourRow(report,x));
        l.addView(table);a.gap(l,10);
        l.addView(wrap("Times follow your device. Temperatures in °C, precipitation in mm and wind / gusts in km/h. Cycling limit "+limit()+
            " km/h or gusts of "+(limit()*1.5)+" km/h. "+(source()==0?"Feels like is estimated in shade from humidity and wind. ":"")+
            "Sun times are estimates for a flat horizon. Forecast from "+credit()+" · CC BY 4.0.",12,a.muted));
        ScrollView scroll=new ScrollView(a);Ui.scroll(a,scroll);scroll.addView(l);
        AlertDialog d=a.dialog("Today’s forecast").setView(scroll)
            .setNegativeButton("Settings",(x,i)->a.settings(10)).setPositiveButton("Done",null).show();
        int safeHeight=a.getResources().getConfiguration().screenHeightDp-94;
        d.getWindow().setLayout(Math.min(a.panelWidth,a.dp(560)),a.dp(Math.min(642,Math.max(195,safeHeight))));
        Keys.focus(chart);
        return d;
    }
    LinearLayout hourRow(Forecast f,Hour h){
        LinearLayout row=a.bar(false);
        String[] cells=h==null?new String[]{"Time","Air","Feels","mm","Wind / gust"}:
            new String[]{f.time(h.time),Math.round(h.temp)+"°",Double.isFinite(h.apparent)?Math.round(h.apparent)+"°":"—",
                String.format(Locale.US,"%.1f",h.mm),Math.round(h.wind)+(h.gust<0?"":" / "+Math.round(h.gust))};
        for(int i=0;i<cells.length;i++){
            int ink=h==null?a.muted:i==3&&h.wet()?a.color(5):i==4&&h.windy(f.limit)?a.color(4):a.fg;
            TextView t=a.label(cells[i],h==null?11:13,ink,h!=null&&i==0);
            t.setGravity(Gravity.CENTER_VERTICAL|(i==0?Gravity.START:Gravity.END));
            t.setSingleLine(false);t.setPadding(0,a.dp(8),0,a.dp(8));
            row.addView(t,a.lp(0,WRAP_CONTENT,i==4?1.7f:i==0?1.2f:1));
        }
        return row;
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
            if(busy){
                ProgressBar progress=new ProgressBar(a);Ui.loading(a,progress);
                progress.setPadding(a.dp(5),a.dp(5),a.dp(5),a.dp(5));
                row.addView(progress,a.lp(34,34,0));
            }else row.addView(a.glyph(weather,a.color(5),4),a.lp(34,34,0));
            a.gap(row,10);
            label=status.isEmpty()?"Set up local weather":status;
            TextView notice=a.label(label,14,a.fg,true);notice.setSingleLine(false);notice.setMaxLines(2);
            lines.addView(notice);a.gap(lines,3);
            String prompt=busy?"Checking the forecast…":status.isEmpty()?"Choose a city or use your location":"Open weather settings";
            TextView detail=a.label(prompt,12,a.muted,false);detail.setSingleLine(false);lines.addView(detail);
            row.addView(lines,a.lp(0,WRAP_CONTENT,1));row.addView(a.glyph(sliders,a.color(5),3),a.lp(22,22,0));card.addView(row);
        }else{
            boolean small=a.panelWidth<a.dp(550)||a.getResources().getConfiguration().fontScale>1.1f;
            Sun sun=Sun.today(point,report);
            card.addView(current(report,sun,small));
            if(small&&!compact){a.gap(card,8);card.addView(outside(report,true));}
            else if(small){
                a.gap(card,5);
                TextView wind=a.label("Wind   "+h.speed(),12,h.windy(report.limit)?a.color(4):a.color(1),true);
                card.addView(wind);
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
            label=location()+" "+Math.round(h.temp)+"°C "+h.sky+" · "+h.feelsLike()+" · "+(sun==null?"":sun.describe(report)+" · ")+origin(report)+" · "+report.rain()+" · "+report.bike()+" · "+h.speed();
        }
        a.home.weather=card;card.setTag("weather");
        a.click(card,label+" · Weather details and settings",this::show);
    }
}

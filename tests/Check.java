package io.github.intensivefootcream.aster;
import java.util.*;
import java.time.*;

public class Check {
    static int checks;
    static void same(Object x,Object y){
        if(!Objects.equals(x,y))throw new AssertionError("Expected "+x+", got "+y+" at check "+(checks+1));
        checks++;
    }
    public static void main(String[] args) {
        String[][] math={{"3x4","12"},{"12 X 4","48"},{"3×(2 + 5)","21"},{"3,5x2","7"},{"−8÷2","-4"},{"2^3^2","512"},
            {"-2^2","-4"},{"2x-4","-8"},{"3 + 5 * 2","13"},{"15% of 240","36"},{"200+25%","250"},{"240 - 25%","180"},
            {"0.1 + 0.2","0.3"},{"sqrt(9) + abs(-6)","9"},{"sin(pi/2)","1"},{"2/0",null},{"(2+3",null},{"x",null},
            {"1e6",null},{"..",null},{"sin(2) + bad(0)",null},{"1 2",null},{"1+)",null},{"sqrt(-1)",null},{"0x2","0"}};
        for(String[] pair:math)same(pair[1],Engine.calc(pair[0]));
        String[][] units={{"10km to miles","6.213711922373 mi"},{"1 m in cm","100 cm"},{"32 f to c","0 °C"},
            {"0 C to F","32 °F"},{"24 h to day","1 day"},{"27 m2 to sqm","27 m²"},{"10 x 3 kg to g","30000 g"},
            {"1 kg to lb","2.204622621849 lb"},{"5 ft to in","60 in"},{"100 km/h to kph","100 km/h"}};
        for(String[] p:units)same(p[1],Engine.convert(p[0]).result);
        same(null,Engine.convert("2 km to hours"));same(null,Engine.convert("1 DKK to kg"));
        Map<String,Double> rates=new HashMap<>();rates.put("EUR",1d);rates.put("DKK",7.5);rates.put("USD",1.25);
        same("750 DKK",Engine.convert("100 EUR to DKK").money(rates));
        same("125 USD",Engine.convert("750 dkk usd").money(rates));
        same(null,Engine.convert("100 EUR to TRY").money(rates));
        same("750 DKK",Engine.convert("€100 to DKK").money(rates));
        same("750 DKK",Engine.convert("100€ in dkk").money(rates));
        same("750 DKK",Engine.convert("$125 to DKK").money(rates));
        same("100 EUR",Engine.convert("750 DKK to €").money(rates));
        same("https://a.org/?id=4",Engine.clean("https://www.google.com/url?q=https%3A%2F%2Fa.org%2F%3Fid%3D4%26utm_source%3Dx"));
        same("https://www.google.com/url?q=javascript%3Avoid",Engine.clean("https://www.google.com/url?q=javascript%3Avoid"));
        String[][] urls={{"https://a.org/?utm_medium=ads&b=c%20d#ok","https://a.org/?b=c%20d#ok"},
            {"https://a.org/?a&UTM_Source=v&a=1","https://a.org/?a&a=1"},{"https://youtu.be/id?si=2","https://youtu.be/id"},
            {"https://a.org/?sig=a&utm_x=3","https://a.org/?sig=a&utm_x=3"},{"https://a.org/?si=a&gclid=3","https://a.org/?si=a"},
            {"https://a.org/?ref=important&fbclid=z","https://a.org/?ref=important"},{"file:///etc/hosts",null},{"javascript:alert(1)",null}};
        for(String[] p:urls)same(p[1],Engine.clean(p[0]));
        same("2 words  ·  7 characters",Engine.count("Hej 🌟 A"));
        same("2 words  ·  10 characters",Engine.count("don't stop"));
        same(4,Engine.score("Google Maps","gm"));
        same(0,Engine.score("Browser","browser"));
        same(null,Engine.time("nonexistent"));
        same(true,Engine.time("Istanbul").contains("Istanbul"));
        same(true,Engine.newer("1.10","1.9"));
        same(false,Engine.newer("1.1","1.1.0"));
        same(false,Engine.newer("1.0","1.1"));
        same(false,Engine.newer("2.0-beta","1.1"));
        same(true,Engine.newer("2.0.1","2.0"));
        same(false,Engine.newer("10.1234567","1.1"));
        java.time.LocalDate start=java.time.LocalDate.parse("2024-02-28");
        same("2024-02-29",Utility.date("tomorrow",start));
        same("2024-02-27",Utility.date("yesterday",start));
        same("2024-03-13",Utility.date("today + 14 days",start));
        same("2024-02-29",Utility.date("2024-01-31 + 1 month",start));
        same("2024-02-14",Utility.date("today - 2 weeks",start));
        same(null,Utility.date("2025-02-29",start));
        same(null,Utility.date("today + 2 minutes",start));
        same("2024-02-28 09:05 2024-02-29",Utility.expand("{date} {time} {tomorrow}",start.atTime(9,5,20)));
        same("projectStatus",Utility.cases("project-status")[1]);
        same("project_update",Utility.cases("projectUpdate")[2]);
        same("smørrebrød-og-øl",Utility.cases("Smørrebrød Og Øl")[3]);
        same("#FF8800",Utility.colours("#f80")[0]);
        same("rgb(255, 0, 0)",Utility.colours("#ff0000")[1]);
        same("hsl(120, 100%, 50%)",Utility.colours("#0f0")[2]);
        same(null,Utility.colours("#ffff"));
        same("f",Command.names.get(Command.key("F invoices")));
        same("preview",Command.names.get(Command.key("pv contract.pdf")));
        same("ext:pdf budget",Command.tail("f  ext:pdf budget "));
        same("",Command.tail("sh"));
        same(6,Command.level("40%",7,0,15));
        same(8,Command.level("+10",6,0,20));
        same(3,Command.level("-50",13,0,20));
        same(1,Command.level("down",1,1,20));
        same(-1,Command.level("101",1,1,20));
        same(-1,Command.level("broken",1,1,20));
        same(120,Command.minutes("2h"));
        same(30,Command.minutes("30 min"));
        same(-1,Command.minutes("1441"));
        same(null,Command.musicLink("https://open.spotify.com.example.com/track/test"));
        same(null,Command.musicLink("https://someone@open.spotify.com/track/test"));
        same("https://music.apple.com/dk/song/123",Command.musicLink("Read https://example.com/ then https://music.apple.com/dk/song/123."));
        same("https://youtu.be/abc?si=1",Command.musicLink("https://youtu.be/abc?si=1"));
        same("https://example.org/?utm_ref=x",Command.linkInText("See https://example.org/?utm_ref=x now"));
        same("https://example.org/a",Command.linkInText("Visit (https://example.org/a)."));
        same(null,Command.linkInText("no URL here"));
        same(null,Command.linkInText("javascript:alert(1)"));
        same("https://example.org/a(b)",Command.linkInText("https://example.org/a(b)"));
        Conversation c=new Conversation();
        same("[hello]",Arrays.toString(c.input("hello")));
        c.add("hello","Hi!");
        String[] outgoing=c.input("again");
        same("[hello, Hi!, again]",Arrays.toString(outgoing));
        c.add("again","Welcome back.");
        same("[hello, Hi!, again]",Arrays.toString(outgoing));
        same(5,c.input("another").length);
        same(1,c.input("x".repeat(60000)).length);
        same(3,c.input("x".repeat(59982)).length);
        c.clear();same(1,c.input("new").length);
        for(int i=0;i<15;i++)c.add("q"+i,"a"+i);
        same(12,c.turns.size());same("q3",c.input("last")[0]);
        same(true,c.shortened);c.clear();same(false,c.shortened);
        c.add("old","A".repeat(60000));c.add("q","a");
        same("[q, a, follow]",Arrays.toString(c.input("follow")));
        same(true,Conversation.GUIDE.contains("Aster"));
        same(true,Conversation.GUIDE.contains("no tools"));
        same("[Call Alex, Book tickets, Prepare slides]",Arrays.toString(Command.taskLines("Actions:\n- [ ] Call Alex\n• Book tickets\n1. Prepare slides\n- Call Alex")));
        same("[Email team]",Arrays.toString(Command.taskLines("# Today\r\n* Email team")));
        same(0,Command.taskLines("   ").length);
        Instant at=Instant.parse("2026-02-11T19:24:00Z");
        ZoneId zone=ZoneId.of("Europe/Copenhagen");
        long hourStart=Instant.parse("2026-02-11T19:00:00Z").getEpochSecond();
        Sun winter=new Sun(55.68,12.57,LocalDate.of(2026,12,28),zone);
        same(true,Math.abs(winter.rise-Instant.parse("2026-12-28T07:39:00Z").getEpochSecond())<240);
        same(true,Math.abs(winter.set-Instant.parse("2026-12-28T14:46:00Z").getEpochSecond())<240);
        Sun north=new Sun(69.65,18.96,LocalDate.of(2026,6,21),zone);
        same(true,north.rise<0&&north.set<0&&north.above);
        same("Polar night",new Sun(69.65,18.96,LocalDate.of(2026,12,21),zone).polar());
        Forecast.Hour cold=new Forecast.Hour(0,5,21,39,0,0,"Cloudy");
        same("",cold.humidity(Double.NaN).feelsLike());same("Feels like -1°",cold.humidity(80).feelsLike());
        List<Forecast.Hour> data=new ArrayList<>();
        for(int i=-1;i<=5;i++)data.add(new Forecast.Hour(hourStart+i*3600,9,i==3?25:10,i==2?38:-1,i==1||i==4?.1:0,i==0?50:5,"Cloudy"));
        Forecast f=new Forecast(data,at,zone,25);
        same(true,Engine.newer("1.10","1.9"));
        Forecast.Hour[] nextHours=f.timeline(data);
        same(12,nextHours.length);
        same(hourStart,nextHours[0].time);
        same(hourStart+4*3600,nextHours[4].time);
        same(true,nextHours[6]==null);
        same(true,f.timeline(Arrays.asList(data.get(1),data.get(3)))[1]==null);
        same(true,new Forecast(Collections.emptyList(),at,zone,25).timeline(data)[0]==null);
        same(4,f.hours.size());same(hourStart,f.first().time);same("Rain  now–22:00",f.rain());
        same("Bike · strong wind  22:00–00:00",f.bike());same("Bike · below wind limit",new Forecast(data,at,zone,30).bike());
        same("No rain expected today",new Forecast(data,at.plusSeconds(7200),zone,30).rain());
        same("Rain · partial forecast",new Forecast(Collections.emptyList(),at,zone,25).rain());
        same(23L,new Forecast(data,Instant.parse("2026-03-28T23:00:00Z"),zone,25).end/3600-Instant.parse("2026-03-28T23:00:00Z").getEpochSecond()/3600);
        same(25L,new Forecast(data,Instant.parse("2026-10-24T22:00:00Z"),zone,25).end/3600-Instant.parse("2026-10-24T22:00:00Z").getEpochSecond()/3600);
        TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"));
        long noon=Instant.parse("2026-03-08T19:00:00Z").toEpochMilli();
        LocalDate march=LocalDate.of(2026,3,8);
        Day.Slot full=new Day.Slot(1,1,Instant.parse("2026-03-08T00:00:00Z").toEpochMilli(),
            Instant.parse("2026-03-09T00:00:00Z").toEpochMilli(),"Holiday","","Work",true,true,0);
        same(march,full.first());same(march,full.last());same(true,full.open(noon,march));
        Day.Slot call=new Day.Slot(2,1,noon,noon+3600000,"Review","","Work",false,true,0);
        Day.Slot sync=new Day.Slot(3,1,noon+1800000,noon+5400000,"Sync","","Work",false,true,0);
        same("12:00–13:00",call.range());
        same("In 30 min",sync.badge(noon));
        same(false,Day.overlap(call,noon+3600000,noon+3700000));
        same(true,Day.overlap(call,sync.start,sync.end));
        same(false,Day.overlap(full,sync.start,sync.end));
        same(call,Day.next(Arrays.asList(full,sync,call),noon,march).get(0));
        same(1,Day.next(Arrays.asList(full,sync,call),noon+5400000,march).size());
        same("2 timed commitments left today. Events overlap at 12:30.",Day.local(Arrays.asList(call,sync),noon,march,2,0,true));
        same("One timed commitment left today. 1 task is overdue.",Day.local(Arrays.asList(call),noon,march,0,1,true));
        same("Strong gusts",new Forecast.Hour(0,10,14,39,0,0,"").effort(25));
        same("Strong wind",new Forecast.Hour(0,10,25,30,0,0,"").effort(25));
        same("Wind 7 km/h",new Forecast.Hour(0,10,7,-1,0,0,"").windReadout());
        System.out.println(checks+" checks passed");
    }
}

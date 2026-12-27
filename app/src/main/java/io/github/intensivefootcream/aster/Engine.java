package io.github.intensivefootcream.aster;

import java.math.*;
import java.util.*;
import java.util.regex.*;
import java.net.*;
import java.time.*;
import java.time.format.DateTimeFormatter;

final class Engine {
    static boolean newer(String candidate,String current){
        if(!candidate.matches("[0-9]{1,6}\\.[0-9]{1,6}(\\.[0-9]{1,6})?") ||
           !current.matches("[0-9]{1,6}\\.[0-9]{1,6}(\\.[0-9]{1,6})?"))return false;
        String[] x=candidate.split("\\."),y=current.split("\\.");
        for(int i=0;i<3;i++){
            int a=i<x.length?Integer.parseInt(x[i]):0,b=i<y.length?Integer.parseInt(y[i]):0;
            if(a!=b)return a>b;
        }
        return false;
    }
    static String fmt(double v) {
        if (!Double.isFinite(v)) throw new IllegalArgumentException("Outside range");
        BigDecimal b = BigDecimal.valueOf(v).round(new MathContext(13)).stripTrailingZeros();
        return b.scale() < -14 || b.scale() > 19 ? b.toString() : b.toPlainString();
    }

    // Recursive descent. Postfix percentages are fractions. Direct +/- N% uses the left operand.
    static final class MathInput {
        final String s;
        int i;
        MathInput(String input) {
            if (input.length() > 240) throw new IllegalArgumentException();
            s = input.toLowerCase(Locale.ROOT).replace('×','*').replace('÷','/').replace('−','-')
                .replace('π','p').replace(',','.').replaceAll("(?<=\\d)\\s*x\\s*(?=[\\d(.+-])","*");
        }
        void space() { while (i<s.length() && Character.isWhitespace(s.charAt(i))) i++; }
        boolean eat(char ch) { space(); if (i<s.length() && ch==s.charAt(i)) { i++; return true; } return false; }
        double parse() {
            double v=add(); space();
            if (i!=s.length() || !Double.isFinite(v)) throw new IllegalArgumentException();
            return v;
        }
        double add() {
            double v=mul();
            for (;;) {
                boolean plus=eat('+');
                if (!plus && !eat('-')) return v;
                int start=i;
                double n=mul();
                if (s.substring(start,i).trim().matches("[0-9.]+\\s*%")) n*=v;
                v+=plus?n:-n;
            }
        }
        double mul() {
            double v=power();
            while(true) {
                if (eat('*')||eat('x')) v*=power();
                else if (eat('/')) v/=power();
                else return v;
            }
        }
        double power() {
            if (eat('-')) return -power();
            if (eat('+')) return power();
            double v=atom();
            if(eat('%')) v/=100;
            return eat('^')?Math.pow(v,power()):v;
        }
        double group() {
            double n=add(); if(!eat(')')) throw new IllegalArgumentException(); return n;
        }
        double atom() {
            if (eat('(')) return group();
            int start=i;
            while(i<s.length() && (Character.isDigit(s.charAt(i)) || s.charAt(i)=='.')) i++;
            if(i!=start) return Double.parseDouble(s.substring(start,i));
            while(i<s.length() && Character.isLetter(s.charAt(i))) i++;
            String name=s.substring(start,i);
            if(name.equals("p") || name.equals("pi")) return Math.PI;
            if(name.equals("e")) return Math.E;
            if(!eat('(')) throw new IllegalArgumentException();
            double n=group();
            switch(name) {
                case "sqrt":return Math.sqrt(n);
                case "abs":return Math.abs(n);
                case "sin":return Math.sin(n);
                case "cos":return Math.cos(n);
                case "tan":return Math.tan(n);
                case "log":return Math.log10(n);
                case "ln":return Math.log(n);
                case "round":return Math.rint(n);
                default:throw new IllegalArgumentException();
            }
        }
    }
    static String calc(String s) {
        try {
            if (s.length()>240 || !s.matches(".*[0-9π].*") && !s.equals("pi")) return null;
            Matcher of=Pattern.compile("(?i)^([\\d.,]+)\\s*%\\s*of\\s*(.+)$").matcher(s);
            if(of.matches()) s=of.group(1)+"%*("+of.group(2)+")";
            return fmt(new MathInput(s).parse());
        } catch (RuntimeException e) {return null;}
    }

    static final class Unit {
        String group,label;
        double scale,offset;
        Unit(String g,String names,double k,double off) {
            group=g;scale=k;offset=off;label=names.split(" ")[0];
            for(String name:names.split(" ")) units.put(name.toLowerCase(Locale.ROOT),this);
        }
    }
    static final Map<String,Unit> units=new HashMap<>();
    static void unit(String g,String names,double scale) {new Unit(g,names,scale,0);}
    static {
        unit("Length","m meter meters metre metres",1);unit("Length","km kilometer kilometers kilometre kilometres",1000);
        unit("Length","cm",.01);unit("Length","mm",.001);unit("Length","mi mile miles",1609.344);
        unit("Length","ft foot feet",.3048);unit("Length","in inch inches",.0254);unit("Length","yd yard yards",.9144);
        unit("Mass","kg kilo kilos kilograms",1);unit("Mass","g grams",.001);unit("Mass","mg",.000001);
        unit("Mass","lb lbs pound pounds",.45359237);unit("Mass","oz ounces",.028349523125);
        unit("Volume","L liter liters litre litres",1);unit("Volume","mL",.001);unit("Volume","gal gallons",3.785411784);
        unit("Time","s sec seconds",1);unit("Time","min minute minutes",60);unit("Time","h hr hour hours",3600);
        unit("Time","day days",86400);unit("Time","week weeks",604800);
        unit("Speed","mph",1.609344);unit("Speed","km/h kph",1);unit("Speed","m/s",3.6);
        unit("Data","MB",1);unit("Data","GB",1000);unit("Data","TB",1e6);unit("Data","KB",.001);
        unit("Area","m² m2 sqm",1);unit("Area","ft² ft2 sqft",.09290304);
        new Unit("Temperature","°C c celsius",1,0);new Unit("Temperature","°F f fahrenheit",5d/9,-32*5d/9);
        new Unit("Temperature","K kelvin",1,-273.15);
    }
    static final Pattern CONVERT=Pattern.compile("(?i)^([+\\-\\d.,*/() %x×]+?)\\s*([a-z°²2/]+)\\s+(?:(?:to|in|as)\\s+)?([a-z°²2/]+)$");
    static final class Conversion {
        String from,to,label,result; double amount;
        Conversion(String src,String dst,double n) {from=src;to=dst;amount=n;}
        String money(Map<String,Double> rates) {
            if(!rates.containsKey(from)||!rates.containsKey(to))return null;
            return fmt(amount/rates.get(from)*rates.get(to))+" "+to;
        }
    }
    static Conversion convert(String s) {
        if (s.length()>240) return null;
        s=s.toLowerCase(Locale.ROOT).replace("€"," eur ").replace("$"," usd ").replace("£"," gbp ").replace("₺"," try ").trim();
        s=s.replaceFirst("^(eur|usd|gbp|try)\\s*([+\\-\\d.,]+)\\s+", "$2 $1 ");
        Matcher m=CONVERT.matcher(s);
        if(!m.matches()) return null;
        try {
            double n=new MathInput(m.group(1)).parse();
            String a=m.group(2), b=m.group(3);
            Unit u=units.get(a),v=units.get(b);
            Conversion c=new Conversion(a.toUpperCase(Locale.ROOT),b.toUpperCase(Locale.ROOT),n);
            if(u!=null && v!=null && u.group.equals(v.group)) {
                c.label=u.group;
                double x=(n*u.scale+u.offset-v.offset)/v.scale;
                if(Math.abs(x)<1e-12 && u.group.equals("Temperature")) x=0;
                c.result=fmt(x)+" "+v.label;
            } else {
                Currency.getInstance(c.from); Currency.getInstance(c.to);
            }
            return c;
        } catch (RuntimeException e) {return null;}
    }
    static final Pattern TRACK=Pattern.compile("(?i)(utm_.*|fbclid|gclid|dclid|gbraid|wbraid|msclkid|mc_cid|mc_eid|igshid|igsh|twclid|ttclid|yclid|srsltid|_hsenc|_hsmi|mkt_tok|vero_id)");
    static boolean web(String s) {
        try {URI u=URI.create(s);return u.getHost()!=null && u.getUserInfo()==null &&
            ("https".equalsIgnoreCase(u.getScheme())||"http".equalsIgnoreCase(u.getScheme()));}
        catch(Exception e){return false;}
    }
    static String clean(String s) {
        return clean(s,true);
    }
    static String clean(String s,boolean unwrap) {
        if(!web(s))return null;
        URI u=URI.create(s);
        String query=u.getRawQuery();
        if(query==null || query.matches("(?i).*(?:^|&)(?:x-amz-signature|x-goog-signature|signature|sig)=.*"))return s;
        List<String> keep=new ArrayList<>();
        String host=u.getHost().toLowerCase(Locale.ROOT);
        for(String item:query.split("&",-1)) {
            String key=item.split("=",2)[0];
            try {key=URLDecoder.decode(key,"UTF-8");} catch(Exception ignored){}
            if(unwrap && (host.equals("www.google.com") || host.equals("google.com")) &&
                    "/url".equals(u.getPath()) && (key.equals("url") || key.equals("q")) && item.contains("=")){
                try {
                    String target=URLDecoder.decode(item.substring(item.indexOf('=')+1),"UTF-8");
                    if(web(target))return clean(target,false);
                }catch(Exception ignored){}
            }
            if(TRACK.matcher(key).matches())continue;
            if(key.equals("si") && (host.equals("youtu.be") || host.equals("youtube.com") || host.endsWith(".youtube.com") || host.equals("open.spotify.com")))continue;
            keep.add(item);
        }
        return s.substring(0,s.indexOf('?'))+(keep.isEmpty()?"":"?"+String.join("&",keep))+
            (u.getRawFragment()==null?"":"#"+u.getRawFragment());
    }
    static String count(String s) {
        int n=0;
        Matcher m=Pattern.compile("[\\p{L}\\p{N}][\\p{L}\\p{M}\\p{N}]*(?:['’\\-][\\p{L}\\p{M}\\p{N}]+)*").matcher(s);
        while(m.find())n++;
        int c=s.codePointCount(0,s.length());
        return n+" word"+(n==1?"":"s")+"  ·  "+c+" character"+(c==1?"":"s");
    }
    static String time(String q) {
        String key=q.toLowerCase(Locale.ROOT).replace(" ","_");
        if(key.isEmpty()||key.length()>80)return null;
        for(String id:ZoneId.getAvailableZoneIds()) if(id.toLowerCase(Locale.ROOT).endsWith("/"+key) || id.equalsIgnoreCase(key)) {
            return ZonedDateTime.now(ZoneId.of(id)).format(DateTimeFormatter.ofPattern("HH:mm  ·  EEE, d MMM",Locale.ENGLISH))+"  ·  "+id;
        }
        return null;
    }
    static int score(String name,String q) {
        String a=name.toLowerCase(Locale.ROOT);
        if(q.isEmpty())return 5;
        if(a.equals(q))return 0;
        if(a.startsWith(q))return 1;
        if(a.contains(" "+q))return 2;
        if(a.contains(q))return 3;
        if(q.length()>=2 && q.length()<=6) {
            StringBuilder b=new StringBuilder();
            for(int i=0;i<name.length();i++) if(i==0||name.charAt(i-1)==' '||Character.isUpperCase(name.charAt(i)))b.append(a.charAt(i));
            if(b.toString().startsWith(q))return 4;
        }
        return 99;
    }
}

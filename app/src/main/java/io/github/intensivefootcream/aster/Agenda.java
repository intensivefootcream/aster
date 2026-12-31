package io.github.intensivefootcream.aster;

import android.app.*;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.provider.CalendarContract;
import android.provider.CalendarContract.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.util.*;
import static android.view.ViewGroup.LayoutParams.*;
import static io.github.intensivefootcream.aster.R.drawable.*;
import io.github.intensivefootcream.aster.Day.Slot;

final class Agenda {
    static final String READ="android.permission.READ_CALENDAR",WRITE="android.permission.WRITE_CALENDAR";
    static final List<String> words=Arrays.asList("cal","calendar","agenda","events","event","brief","plan");
    final Palette a;
    final SharedPreferences p;
    final Brief brief;
    static final class Source {
        final long id;final String name;final int color;final boolean writable,visible,alarm;
        Source(long id,String name,int color,boolean writable,boolean visible,boolean alarm){
            this.id=id;this.name=name;this.color=color;this.writable=writable;this.visible=visible;this.alarm=alarm;
        }
    }
    List<Source> sources=new ArrayList<>();
    List<Slot> slots=new ArrayList<>();
    String problem="";
    boolean observing,loading,resumed,loaded;
    int version;
    EventForm pending;
    final ContentObserver observer;
    final Runnable reload=this::load;
    final Runnable tick=this::tick;
    Agenda(Palette a){
        this.a=a;p=a.prefs;brief=new Brief(this);
        observer=new ContentObserver(a.ui){
            @Override public void onChange(boolean self){if(resumed){a.ui.removeCallbacks(reload);a.ui.postDelayed(reload,450);}}
        };
    }
    boolean read(){return a.checkSelfPermission(READ)==0;}
    boolean write(){return a.checkSelfPermission(WRITE)==0;}
    boolean enabled(){return p.getBoolean("agendaEnabled",false)&&read();}
    boolean home(){return enabled()&&p.getBoolean("agendaHome",true);}
    void connect(){
        p.edit().putBoolean("agendaEnabled",true).putBoolean("agendaHome",true).apply();
        if(read()){load();return;}
        if(p.getBoolean("askedRead",false)&&!a.shouldShowRequestPermissionRationale(READ))access();
        else{p.edit().putBoolean("askedRead",true).apply();a.requestPermissions(new String[]{READ},85);}
    }
    void access(){a.systemPage(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+a.getPackageName())));}
    void disconnect(){p.edit().remove("agendaEnabled").remove("calIds").remove("calDefault").apply();brief.clear();load();}
    void permission(int code){
        if(code==86){
            EventForm form=pending;pending=null;
            if(form!=null&&form.d.isShowing()){
                if(write())form.save();else a.toast("Allow calendar editing to save. Your draft is still here.");
            }
        }else if(!read())a.toast("Calendar access is off");
        load();
    }
    void stop(){
        resumed=false;a.ui.removeCallbacks(reload);a.ui.removeCallbacks(tick);unregister();
    }
    void unregister(){if(observing){a.getContentResolver().unregisterContentObserver(observer);observing=false;}}
    void resume(){resumed=true;load();}
    void tick(){if(resumed&&enabled()){a.update();load();}}
    void load(){
        a.ui.removeCallbacks(reload);a.ui.removeCallbacks(tick);
        int seq=++version;
        if(!enabled()){
            unregister();loading=loaded=false;sources.clear();slots.clear();problem="";
            if(p.getBoolean("agendaEnabled",false)&&!read())brief.clear();
            refresh();return;
        }
        if(resumed&&!observing)try{
            a.getContentResolver().registerContentObserver(CalendarContract.CONTENT_URI,true,observer);observing=true;
        }catch(Exception ignored){}
        if(resumed)a.ui.postDelayed(tick,60000);
        loading=true;
        Set<String> selected=p.getStringSet("calIds",null);
        a.pool.execute(()->{
            ArrayList<Source> calendars=new ArrayList<>();ArrayList<Slot> data=new ArrayList<>();
            String problem="";
            try{
                ContentResolver r=a.getContentResolver();
                try(Cursor c=r.query(Calendars.CONTENT_URI,new String[]{Calendars._ID,Calendars.CALENDAR_DISPLAY_NAME,Calendars.CALENDAR_COLOR,
                        Calendars.CALENDAR_ACCESS_LEVEL,Calendars.VISIBLE,Calendars.ALLOWED_REMINDERS},null,null,Calendars.CALENDAR_DISPLAY_NAME+" ASC")){
                    if(c==null)throw new IllegalStateException();
                    while(c.moveToNext()){
                        int rights=c.getInt(3);if(rights<Calendars.CAL_ACCESS_READ)continue;
                        String name=Day.clean(c.getString(1),90);if(name.isEmpty())name="Calendar "+c.getLong(0);
                        boolean alarm=c.isNull(5)||Arrays.asList(c.getString(5).split(",")).contains("1");
                        calendars.add(new Source(c.getLong(0),name,c.getInt(2),rights>=Calendars.CAL_ACCESS_CONTRIBUTOR,c.getInt(4)!=0,alarm));
                    }
                }
                Map<Long,Source> active=new LinkedHashMap<>();
                for(Source s:calendars)if(s.visible&&(selected==null||selected.contains(""+s.id)))active.put(s.id,s);
                if(!active.isEmpty())query(r,active,data);
            }catch(Exception e){problem="Calendar unavailable · check permissions and sync";data.clear();}
            String error=problem;
            a.post(()->{if(seq!=version||!enabled())return;
                sources=calendars;slots=data;loading=false;loaded=true;this.problem=error;refresh();});
        });
    }
    void refresh(){if(a.horizon!=null)a.resize();else a.update();if(a.inSettings()&&(a.preferences.page==11||a.preferences.page==8))a.redraw();}
    static long midnight(LocalDate day){return day.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();}
    static void query(ContentResolver r,Map<Long,Source> active,List<Slot> data){
        LocalDate today=LocalDate.now(),until=today.plusDays(7);
        Uri.Builder u=Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(u,midnight(today.minusDays(1)));ContentUris.appendId(u,midnight(until.plusDays(1)));
        StringBuilder ids=new StringBuilder();for(long id:active.keySet()){if(ids.length()>0)ids.append(',');ids.append(id);}
        String[] fields={Instances.EVENT_ID,Instances.CALENDAR_ID,Instances.BEGIN,Instances.END,Instances.TITLE,
            Instances.EVENT_LOCATION,Instances.ALL_DAY,Instances.STATUS,Instances.SELF_ATTENDEE_STATUS,Instances.AVAILABILITY};
        try(Cursor c=r.query(u.build(),fields,Instances.CALENDAR_ID+" IN ("+ids+")",null,Instances.BEGIN+" ASC")){
            if(c==null)throw new IllegalStateException();
            while(c.moveToNext()){
                Source s=active.get(c.getLong(1));
                if(s==null||c.getInt(7)==Events.STATUS_CANCELED||c.getInt(8)==Attendees.ATTENDEE_STATUS_DECLINED)continue;
                String name=Day.clean(c.getString(4),250);
                Slot item=new Slot(c.getLong(0),s.id,c.getLong(2),c.getLong(3),name.isEmpty()?"Untitled event":name,
                    Day.clean(c.getString(5),160),s.name,c.getInt(6)!=0,c.getInt(9)!=Events.AVAILABILITY_FREE,s.color);
                if(item.first().isBefore(until)&&!item.last().isBefore(today))data.add(item);
            }
        }
    }
    boolean chosen(Source s){Set<String> ids=p.getStringSet("calIds",null);return s.visible&&(ids==null||ids.contains(""+s.id));}
    List<Source> editable(){
        ArrayList<Source> list=new ArrayList<>();for(Source s:sources)if(chosen(s)&&s.writable)list.add(s);return list;
    }
    int count(){int n=0;for(Source s:sources)if(chosen(s))n++;return n;}
    String state(){
        return !enabled()?"Connect calendars":!loaded?"Reading calendars…":!problem.isEmpty()?problem:
            sources.isEmpty()?"No calendars synced on this device":count()==0?"Choose visible calendars":count()+" selected";
    }
    void choose(){
        ArrayList<Source> list=new ArrayList<>();
        for(Source s:sources)if(s.visible)list.add(s);
        if(list.isEmpty()){a.show("No visible calendars","Enable calendar sync on this device and make at least one calendar visible in your calendar app.");return;}
        String[] names=new String[list.size()];boolean[] checks=new boolean[list.size()];
        for(int i=0;i<names.length;i++){Source s=list.get(i);names[i]=s.name+(s.writable?"":"  ·  Read only");checks[i]=chosen(s);}
        a.dialog("Show calendars").setMultiChoiceItems(names,checks,(d,i,on)->checks[i]=on)
            .setPositiveButton("Apply",(d,b)->{
                Set<String> ids=new HashSet<>();for(int i=0;i<checks.length;i++)if(checks[i])ids.add(""+list.get(i).id);
                p.edit().putStringSet("calIds",ids).apply();slots.clear();brief.clear();load();refresh();
            }).setNegativeButton("Cancel",null).show();
    }
    void open(){if(enabled())a.set("agenda");else a.settings(11);}
    void create(String seed){
        if(!enabled()){a.settings(11);return;}
        if(editable().isEmpty()){a.show("Choose a writable calendar",loading?"Try again when your calendars finish loading.":"Make a writable calendar visible in Android and select it under Settings → Calendar.");return;}
        new EventForm(this,seed);
    }
    android.app.AlertDialog details(Slot e){
        LinearLayout l=a.form("");
        TextView heading=a.label(e.title,20,a.fg,true);heading.setSingleLine(false);
        heading.setEllipsize(null);heading.setAccessibilityHeading(true);l.addView(heading);a.gap(l,14);
        info(l,calendar,0,Day.DATE.format(e.first())+" "+e.first().getYear()+"   ·   "+e.range());
        if(!e.place.isEmpty())info(l,pin,4,e.place);
        info(l,clock,1,e.source+"   ·   "+(e.busy?"Busy":"Free"));
        ScrollView scroll=new ScrollView(a);scroll.addView(l);
        return a.dialog("Calendar event").setView(scroll).setPositiveButton("Done",null)
            .setNegativeButton("Ask AI",(d,i)->attach(e))
            .setNeutralButton("New task",(d,i)->a.organizer.edit(null,Book.Item.fresh(true,e.title))).show();
    }
    void info(LinearLayout l,int icon,int hue,String value){
        LinearLayout row=a.bar(false);
        row.setPadding(0,a.dp(8),0,a.dp(8));
        row.addView(a.glyph(icon,a.color(hue),2),a.lp(23,23,0));a.gap(row,10);
        TextView text=a.label(value,15,a.fg,false);text.setSingleLine(false);text.setTextIsSelectable(true);
        row.addView(text,a.lp(0,WRAP_CONTENT,1));l.addView(row);
    }
    void attach(Slot e){
        if(!a.chat.direct()){a.toast("Connect a direct AI provider first");return;}
        a.chat.open("Help me prepare for this event.\n\n"+e.title+"\n"+e.info(),false);
    }
    void pick(String term){
        LinkedHashMap<String,Runnable> m=new LinkedHashMap<>();
        for(Slot e:slots)if(matches(e,term))m.put(e.title+"\n"+e.info(),()->attach(e));
        if(m.isEmpty()){a.toast("No matches · Check Settings → Calendar");return;}
        a.menu("Choose an event to add to chat",m);
    }
    boolean matches(Slot e,String term){return (e.title+" "+e.place+" "+e.source).toLowerCase(Locale.ROOT).contains(term.toLowerCase(Locale.ROOT));}
    void commands(){
        a.commands.add(new Palette.Row("Calendar","This week  ·  agenda","View",calendar,2,this::open).id("agenda"));
        a.tool("New event","event followed by a title or a description",calendar,1,"event ");
        a.commands.add(new Palette.Row("Daily brief","Review today and choose context for AI","View",ai,0,brief::review).id("brief"));
    }
    void hits(List<Palette.Row> out,String term,int max){
        int count=0;
        for(Slot e:slots)if(matches(e,term)){
            Palette.Row r=new Palette.Row(e.title,e.info(),"Details",calendar,2,()->details(e));
            r.event=e;r.rank=e.title.equalsIgnoreCase(term)?0:1;out.add(r);
            if(++count>=max)break;
        }
    }
    boolean handle(String input){
        String key=Command.key(input),s=Command.tail(input);if(!words.contains(key))return false;
        if(key.equals("brief")){a.rows.add(new Palette.Row("Daily brief",brief.local(),"Review",ai,0,brief::review));return true;}
        if(!enabled()){a.rows.add(new Palette.Row("Connect calendar","Choose Android calendars for your agenda","Set up",calendar,2,()->a.settings(11)));return true;}
        if(key.equals("event")||key.equals("plan")){
            a.rows.add(new Palette.Row(s.isEmpty()?"New event":s,"Review date and time or use Fill with AI","Create",plus,1,()->create(s)));
            return true;
        }
        hits(a.rows,s,120);
        if(a.rows.isEmpty())a.rows.add(new Palette.Row(state().contains("selected")?"No upcoming matches":state(),"Next seven days","Settings",calendar,2,()->a.settings(11)));
        a.rows.add(new Palette.Row("New event","Create in a selected calendar","Create",plus,1,()->create(s)));
        a.rows.add(new Palette.Row("Calendar settings","Select calendars and home layout","Open",sliders,0,()->a.settings(11)));
        return true;
    }
    TextView center(String name,float size,int ink){
        TextView t=a.label(name,size,ink,true);t.setGravity(Gravity.CENTER);return t;
    }
    void render(LinearLayout host){
        host.removeAllViews();host.setVisibility(View.GONE);
        if(!a.raw().isEmpty()||a.filter!=0||a.maxHeight<365)return;
        boolean calendarShown=home();
        if(!calendarShown&&(a.maxHeight<525||!brief.available()))return;
        host.setVisibility(View.VISIBLE);host.setPadding(a.dp(14),a.dp(10),a.dp(14),0);
        LinearLayout card=a.bar(true);
        android.graphics.drawable.GradientDrawable surface=a.bg(a.tint(a.accent,24),17,a.tint(a.accent,58));
        surface.setOrientation(android.graphics.drawable.GradientDrawable.Orientation.TL_BR);
        surface.setColors(new int[]{a.tint(a.accent,35),a.tint(a.color(2),13),a.tint(a.color(1),15)});
        card.setBackground(surface);card.setPadding(a.dp(12),a.dp(10),a.dp(12),a.dp(10));
        host.addView(card,a.lp(MATCH_PARENT,WRAP_CONTENT,0));
        long now=System.currentTimeMillis();LocalDate day=LocalDate.now();
        boolean shortView=a.maxHeight<525;
        if(calendarShown){
            LinearLayout lane=a.bar(false);
            LinearLayout date=a.bar(true);date.setGravity(Gravity.CENTER);
            date.setBackground(a.bg(a.tint(a.accent,31),13,0));
            date.addView(center(day.getDayOfWeek().getDisplayName(java.time.format.TextStyle.SHORT,Locale.ENGLISH).toUpperCase(Locale.ROOT),11,a.accent),a.lp(MATCH_PARENT,17,0));
            date.addView(center(""+day.getDayOfMonth(),23,a.fg),a.lp(MATCH_PARENT,26,0));
            a.home.date=date;date.setTag("date");
            a.click(date,"Open seven-day agenda",this::open);
            lane.addView(date,a.lp((a.narrow||a.context.active)?44:54,53,0));a.gap(lane,(a.narrow||a.context.active)?8:13);
            LinearLayout upcoming=a.bar(true);
            List<Slot> list=Day.next(slots,now,day);
            if(list.isEmpty()){
                TextView empty=a.label(!loaded||!problem.isEmpty()||count()==0?state():"Your week is clear",15,a.fg,true);
                upcoming.addView(empty,a.lp(MATCH_PARENT,24,0));
                upcoming.addView(a.label(count()==0?"Select calendars":"Open agenda",13,a.accent,false),a.lp(MATCH_PARENT,22,0));
                a.home.events.add(upcoming);upcoming.setTag("empty");
                a.click(upcoming,"Calendar",()->{if(count()==0)a.settings(11);else open();});
            }
            int amount=Math.min(list.size(),shortView||(a.narrow||a.context.active)?1:2);
            for(int i=0;i<amount;i++){
                Slot e=list.get(i);boolean today=e.today(day);
                String badge=today?e.badge(now):e.first().equals(day.plusDays(1))?"Tomorrow":Day.DATE.format(e.first());
                LinearLayout row=a.bar(false);
                int ink=e.color==0?a.color(2):e.color|0xff000000;
                View marker=new View(a);marker.setBackground(a.bg(ink,3,0));row.addView(marker,a.lp(4,i==0?34:27,0));a.gap(row,9);
                LinearLayout label=a.bar(true);
                TextView event=a.label(e.title,i==0?16:14,a.fg,true);
                if((a.narrow||a.context.active)){event.setSingleLine(false);event.setMaxLines(2);}
                label.addView(event);
                String sub=e.range().equals(badge)?e.place:e.range()+(e.place.isEmpty()?"":"   ·   "+e.place);
                if((a.narrow||a.context.active)){
                    String when=today?e.range():badge+"   ·   "+e.range();
                    a.gap(label,4);TextView time=a.label(when,12,a.color(1),true);
                    time.setSingleLine(false);time.setMaxLines(2);label.addView(time);
                }else if(i==0&&!sub.isEmpty()){a.gap(label,3);label.addView(a.label(sub,12,a.muted,false));}
                row.addView(label,a.lp(0,WRAP_CONTENT,1));a.gap(row,5);
                if(i>0)badge=today?e.range():badge+"  "+(e.all?"":Day.CLOCK.format(e.at(e.start)));
                TextView chip=center("  "+badge+"  ",12,i==0?a.color(1):a.muted);
                if(i==0)chip.setBackground(a.bg(a.tint(a.color(1),26),9,0));
                if(!(a.narrow||a.context.active))row.addView(chip,a.lp(WRAP_CONTENT,26,0));
                a.home.events.add(row);row.setTag("event:"+e.id+":"+e.start);
                a.click(row,e.title+" · "+e.info(),()->details(e));
                row.setMinimumHeight(a.dp(i==0?48:42));upcoming.addView(row,a.lp(MATCH_PARENT,WRAP_CONTENT,0));
            }
            lane.addView(upcoming,a.lp(0,WRAP_CONTENT,1));a.gap(lane,5);
            ImageView add=a.glyph(plus,a.accent,10);add.setBackground(a.bg(a.tint(a.accent,24),12,0));a.home.add=add;add.setTag("add");
            a.click(add,"Add event",()->create(""));
            lane.addView(add,a.lp(44,44,0));card.addView(lane);
        }
        if(!shortView&&p.getBoolean("briefShow",true)&&brief.available()){
            if(calendarShown){a.gap(card,8);View line=new View(a);line.setBackgroundColor(a.edge);card.addView(line,MATCH_PARENT,1);}
            LinearLayout strip=a.bar(false);strip.setPadding(a.dp(3),a.dp(8),a.dp(3),a.dp(2));
            String summary=brief.current();
            strip.addView(a.glyph(ai,a.accent,1),a.lp(19,19,0));a.gap(strip,8);
            TextView txt=a.label(summary,13,a.fg,false);txt.setSingleLine(false);txt.setMaxLines((a.narrow||a.context.active)?3:2);txt.setEllipsize(android.text.TextUtils.TruncateAt.END);txt.setLineSpacing(a.dp(2),1);
            strip.addView(txt,a.lp(0,WRAP_CONTENT,1));a.gap(strip,6);
            strip.addView(center(brief.generated()?"AI  ›":"Brief  ›",12,a.accent));
            a.home.brief=strip;strip.setTag("brief");
            strip.setMinimumHeight(a.dp(39));a.click(strip,"Daily brief · "+summary,brief::review);card.addView(strip);
        }
    }
}

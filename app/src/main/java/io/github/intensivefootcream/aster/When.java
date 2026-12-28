package io.github.intensivefootcream.aster;

import android.app.AlertDialog;
import android.widget.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.function.*;

/** Text entry for keyboard users, including overnight events. */
final class When {
    static final DateTimeFormatter CLOCK=DateTimeFormatter.ofPattern("HH:mm",java.util.Locale.ROOT);
    static void reminder(Palette a,LocalDate day,Consumer<Long> use){
        LocalDateTime soon=LocalDateTime.now().plusHours(1);
        LocalDateTime start=day.isAfter(soon.toLocalDate())?day.atTime(9,0):soon;
        edit(a,"Reminder",start,null,true,(time,unused)->use.accept(time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()));
    }
    static void edit(Palette a,String heading,LocalDateTime start,LocalDateTime end,boolean reminder,BiConsumer<LocalDateTime,LocalDateTime> use){
        boolean timed=reminder||end!=null;
        LinearLayout l=a.form("YYYY-MM-DD"+(timed?"   ·   HH:mm (24-hour)":"")+"   ·   Tab moves   ·   Ctrl+S applies");
        EditText day=field(a,l,"Date",start.toLocalDate().toString());
        EditText time=timed?field(a,l,reminder?"Time":"Start time",CLOCK.format(start)):null;
        EditText until=end!=null?field(a,l,"End time",CLOCK.format(end)):null;
        EditText last=end!=null?field(a,l,"End date (blank for same day)",end.toLocalDate().equals(start.toLocalDate())?"":end.toLocalDate().toString()):null;
        ScrollView scroll=new ScrollView(a);scroll.addView(l);
        AlertDialog d=a.dialog(heading).setView(scroll).setNegativeButton("Cancel",null).setPositiveButton("Apply",null).show();
        day.requestFocus();day.selectAll();
        d.getButton(-1).setOnClickListener(v->{
            EditText field=day;
            try{
                LocalDate date=LocalDate.parse(a.val(day));
                if(date.getYear()<1970||date.getYear()>2100)throw new DateTimeException("Invalid year");
                field=time;
                LocalDateTime from=date.atTime(timed?LocalTime.parse(a.val(time)):start.toLocalTime());
                LocalDateTime to=null;
                if(end!=null){
                    field=last;
                    LocalDate finish=a.val(last).isEmpty()?date:LocalDate.parse(a.val(last));
                    field=until;to=finish.atTime(LocalTime.parse(a.val(until)));
                    if(!to.isAfter(from)||finish.getYear()>2100){invalid(until,"End must follow start. Check the end date.");return;}
                }
                if(reminder&&!from.isAfter(LocalDateTime.now())){invalid(time,"Choose a future time");return;}
                d.dismiss();use.accept(from,to);
            }catch(DateTimeException ex){invalid(field,field==day||field==last?"Use YYYY-MM-DD (1970–2100)":"Use HH:mm (00:00–23:59)");}
        });
    }
    static EditText field(Palette a,LinearLayout l,String label,String value){
        l.addView(a.label(label,13,a.muted,true));a.gap(l,5);
        EditText field=a.field(l,label,value,false);field.setSelectAllOnFocus(true);return field;
    }
    static void invalid(EditText field,String error){field.requestFocus();field.selectAll();field.setError(error);}
}

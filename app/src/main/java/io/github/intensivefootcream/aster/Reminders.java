package io.github.intensivefootcream.aster;

import android.app.*;
import android.content.*;
import android.os.Build;
import android.provider.Settings;
import android.net.Uri;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import io.github.intensivefootcream.aster.Book.Item;

/** One upcoming alarm per app, regardless of task count. Titles stay in Book. */
public final class Reminders extends BroadcastReceiver {
    static final String CHANNEL="task-reminders";
    static final int FLAGS=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
    static String when(long ms){
        ZonedDateTime z=Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault());
        LocalDate day=z.toLocalDate(),now=LocalDate.now();
        return (day.equals(now)?"Today":day.equals(now.plusDays(1))?"Tomorrow":day.format(DateTimeFormatter.ofPattern("d MMM")))+" "+z.format(DateTimeFormatter.ofPattern("HH:mm"));
    }
    static boolean precise(Context c){
        return Build.VERSION.SDK_INT<31||c.getSystemService(AlarmManager.class).canScheduleExactAlarms();
    }
    static boolean enabled(Context c){
        NotificationManager n=c.getSystemService(NotificationManager.class);
        NotificationChannel ch=n.getNotificationChannel(CHANNEL);
        return n.areNotificationsEnabled()&&(ch==null||ch.getImportance()!=NotificationManager.IMPORTANCE_NONE);
    }
    static void enable(Palette a){
        if(Build.VERSION.SDK_INT>=33&&a.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0&&
            (!a.prefs.getBoolean("askedNotify",false)||a.shouldShowRequestPermissionRationale("android.permission.POST_NOTIFICATIONS"))){
            a.prefs.edit().putBoolean("askedNotify",true).apply();
            a.requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},84);
        }else a.systemPage(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,a.getPackageName()));
    }
    static void timing(Palette a){
        if(Build.VERSION.SDK_INT>=31)a.systemPage(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+a.getPackageName())));
    }
    @Override public void onReceive(Context c,Intent intent){
        if(Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction()))
            TrackerCleanup.run(c,c.getSharedPreferences("aster",0));
        sync(c,new Book(c));
    }
    static void sync(Context c,Book b){
        if(b.failed)return;
        long now=System.currentTimeMillis(),next=Long.MAX_VALUE;
        SharedPreferences sent=c.getSharedPreferences("alerts",0);
        SharedPreferences.Editor edit=sent.edit();
        Set<String> old=new HashSet<>(sent.getAll().keySet());
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        for(Item t:b.items){
            if(t.alarm<=0)continue;
            if(sent.getLong(t.id,0)==t.alarm){old.remove(t.id);continue;}
            if(t.alarm>now){next=Math.min(next,t.alarm);continue;}
            if(!enabled(c))continue;
            nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Task reminders",NotificationManager.IMPORTANCE_HIGH));
            Intent open=new Intent(c,Palette.class).setAction("aster.TASK").setData(Uri.parse("aster:task/"+t.id)).putExtra("task",t.id);
            Notification n=new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.star).setWhen(t.alarm)
                .setContentTitle(t.title).setContentText("Task reminder · "+when(t.alarm)).setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(PendingIntent.getActivity(c,0,open,FLAGS)).setAutoCancel(true).setCategory(Notification.CATEGORY_REMINDER).build();
            try{nm.notify(t.id,1,n);edit.putLong(t.id,t.alarm);old.remove(t.id);}catch(SecurityException ignored){}
        }
        for(String id:old){nm.cancel(id,1);edit.remove(id);}
        edit.apply();
        AlarmManager am=c.getSystemService(AlarmManager.class);
        PendingIntent alarm=PendingIntent.getBroadcast(c,0,new Intent(c,Reminders.class),FLAGS);
        if(next==Long.MAX_VALUE){am.cancel(alarm);return;}
        if(precise(c))try{am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,alarm);return;}catch(SecurityException ignored){}
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,alarm);
    }
}

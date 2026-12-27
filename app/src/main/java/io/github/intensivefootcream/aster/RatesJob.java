package io.github.intensivefootcream.aster;

import android.app.job.*;
import android.content.*;
import java.util.concurrent.TimeUnit;
import java.time.*;

public final class RatesJob extends JobService {
    private static final int ID=1525;
    private static final ZoneId EUROPE=ZoneId.of("Europe/Paris");
    private Thread worker;
    static boolean enabled(SharedPreferences p){return p.getBoolean("ecbAuto",true);}
    static void schedule(Context context,SharedPreferences prefs){
        JobScheduler js=context.getSystemService(JobScheduler.class);
        if(js==null)return;
        if(!enabled(prefs)){js.cancel(ID);return;}
        if(js.getPendingJob(ID)==null) {
            try{
                js.schedule(new JobInfo.Builder(ID,new ComponentName(context,RatesJob.class))
                    .setPeriodic(TimeUnit.HOURS.toMillis(12)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build());
            }catch(RuntimeException ignored){} // the foreground check remains available
        }
    }
    static boolean due(SharedPreferences p){
        if(!enabled(p))return false;
        long now=System.currentTimeMillis(),last=p.getLong("ecbChecked",0),attempt=p.getLong("ecbAttempt",0);
        if(now>=attempt && now-attempt<900000L)return false;
        ZonedDateTime here=Instant.ofEpochMilli(now).atZone(EUROPE);
        long cutoff=here.withHour(16).withMinute(15).withSecond(0).withNano(0).toInstant().toEpochMilli();
        return last>now || now-last>=43200000L || (last<cutoff && now>=cutoff);
    }
    static synchronized Connections.Rates fetch(SharedPreferences p,boolean manual) throws Exception {
        if(!manual&&!due(p))return null;
        p.edit().putLong("ecbAttempt",System.currentTimeMillis()).apply();
        String data=Connections.fetch(Connections.FEED,null,"");
        Connections.Rates next=new Connections.Rates(data);
        if(!manual&&!enabled(p))return null;
        SharedPreferences.Editor edit=p.edit().putLong("ecbChecked",System.currentTimeMillis());
        if(next.date.compareTo(p.getString("ecbDate",""))>=0)
            edit.putString("rates",data).putString("ecbDate",next.date);
        edit.apply();
        return next;
    }
    @Override public boolean onStartJob(JobParameters params){
        SharedPreferences p=getSharedPreferences("aster",MODE_PRIVATE);
        if(!due(p))return false;
        worker=new Thread(()->{
            try{fetch(p,false);}catch(Exception ignored){}
            if(!Thread.currentThread().isInterrupted())jobFinished(params,false);
        },"ECB refresh");
        worker.start();return true;
    }
    @Override public boolean onStopJob(JobParameters params){
        if(worker!=null)worker.interrupt();
        return false;
    }
}

package io.github.intensivefootcream.aster;

import android.app.*;
import android.content.*;
import android.content.pm.ServiceInfo;
import android.graphics.*;
import android.hardware.display.*;
import android.media.*;
import android.media.projection.*;
import android.os.*;
import android.view.*;
import java.util.UUID;

/** One consent, one virtual display, one in-memory image. No audio or recording. */
public final class Snapshot extends Service {
    static final int REQUEST=171,NOTICE=443;
    static final String CHANNEL="single_frame";
    static Bitmap pending;
    static String ticket="";
    static void request(Palette a,boolean delay,boolean shadow,boolean pick){
        MediaProjectionManager m=a.getSystemService(MediaProjectionManager.class);
        try{
            a.pictures.pick=pick;a.pictures.delay=delay;a.pictures.shadow=shadow;
            a.startActivityForResult(m.createScreenCaptureIntent(),REQUEST);
        }catch(Exception e){a.toast("Screen capture is unavailable here");}
    }
    static void accepted(Palette a,Intent grant){
        Window w=a.getWindow();WindowManager.LayoutParams layout=w.getAttributes();
        float dim=layout.dimAmount,alpha=layout.alpha;
        int original=layout.flags;
        Runnable restore=()->{
            if(a.isDestroyed())return;
            WindowManager.LayoutParams l=w.getAttributes();
            l.dimAmount=dim;l.alpha=alpha;l.flags=(l.flags&~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)|
                    (original&WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
            w.setAttributes(l);
        };
        Rect bounds=new Rect();int dpi=a.getResources().getConfiguration().densityDpi;
        if(Build.VERSION.SDK_INT>=30)bounds.set(a.getWindowManager().getMaximumWindowMetrics().getBounds());
        else {
            Point size=new Point();a.getWindowManager().getDefaultDisplay().getRealSize(size);
            bounds.set(0,0,size.x,size.y);
        }
        layout.alpha=0;layout.dimAmount=0;layout.flags|=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;w.setAttributes(layout);
        a.ui.postDelayed(restore,14000);
        ResultReceiver callback=new ResultReceiver(a.ui){
            protected void onReceiveResult(int code,Bundle bundle){
                a.ui.removeCallbacks(restore);restore.run();
                if(a.isDestroyed()||a.isFinishing())return;
                if(code==1){
                    a.pictures.ticket=bundle.getString("ticket","");
                    if(a.hasWindowFocus())a.pictures.resume();
                }else a.toast(bundle.getString("error","Capture stopped"));
            }
        };
        try{
            a.startForegroundService(new Intent(a,Snapshot.class).putExtra("grant",grant)
                .putExtra("callback",callback).putExtra("delay",a.pictures.delay)
                .putExtra("pick",a.pictures.pick).putExtra("shadow",a.pictures.shadow).putExtra("w",bounds.width())
                .putExtra("h",bounds.height()).putExtra("dpi",dpi));
        }catch(Exception e){a.ui.removeCallbacks(restore);restore.run();a.toast("Could not start capture");}
    }
    static boolean framed,picking;
    static void clear(){
        if(pending!=null)pending.recycle();pending=null;ticket="";
    }
    final Handler main=new Handler(Looper.getMainLooper());
    MediaProjection projection;
    VirtualDisplay display;
    ImageReader reader;
    Image latest;
    ResultReceiver callback;
    int width,height,dpi;
    long after;
    boolean ended,shadow,pick;
    public IBinder onBind(Intent intent){return null;}
    public int onStartCommand(Intent intent,int flags,int id){
        if(intent==null){stopSelf();return START_NOT_STICKY;}
        ResultReceiver reply=intent.getParcelableExtra("callback");
        if(callback!=null){reply.send(0,new Bundle());return START_NOT_STICKY;}
        callback=reply;pick=intent.getBooleanExtra("pick",false);shadow=intent.getBooleanExtra("shadow",false);
        try{
            NotificationManager nm=getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel(CHANNEL,"Screenshot",NotificationManager.IMPORTANCE_LOW));
            Notification n=new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.star)
                .setContentTitle("Aster · Taking one screenshot").setOngoing(true).build();
            startForeground(NOTICE,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
            Intent grant=intent.getParcelableExtra("grant");
            projection=getSystemService(MediaProjectionManager.class).getMediaProjection(Activity.RESULT_OK,grant);
            dpi=intent.getIntExtra("dpi",320);
            projection.registerCallback(new MediaProjection.Callback(){
                public void onStop(){finish(null,"Capture ended");}
                public void onCapturedContentResize(int w,int h){
                    if(!ended&&display!=null)try{surface(w,h);}catch(Exception|OutOfMemoryError e){finish(null,"Window size unsupported");}
                }
            },main);
            after=SystemClock.uptimeMillis()+(intent.getBooleanExtra("delay",false)?3300:520);
            surface(intent.getIntExtra("w",0),intent.getIntExtra("h",0));
            display=projection.createVirtualDisplay("Aster screenshot",width,height,dpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader.getSurface(),null,main);
            main.postDelayed(()->finish(null,"Capture timed out. Try opening the target first."),10000);
        }catch(Exception|OutOfMemoryError e){finish(null,"Unable to capture. Check screen sharing permissions.");}
        return START_NOT_STICKY;
    }
    static double scale(int w,int h){
        long pixels=Math.min(12000000,Runtime.getRuntime().maxMemory()/26);
        return Math.min(1,Math.min(6000d/Math.max(w,h),Math.sqrt(pixels/((double)w*h))));
    }
    void surface(int w,int h){
        if(w<=0||h<=0)throw new IllegalArgumentException();
        double factor=scale(w,h);int x=Math.max(1,(int)(factor*w)),y=Math.max(1,(int)(factor*h));
        if(x==width&&y==height)return;
        width=x;height=y;
        ImageReader old=reader;
        main.removeCallbacks(sample);
        if(latest!=null){latest.close();latest=null;}
        reader=ImageReader.newInstance(x,y,PixelFormat.RGBA_8888,3);
        if(display!=null){
            display.resize(x,y,dpi);display.setSurface(reader.getSurface());
            after=Math.max(after,SystemClock.uptimeMillis()+200);
        }
        if(old!=null)old.close();
        // Keep only the newest frame even for a static display.
        reader.setOnImageAvailableListener(r->{
            if(r!=reader||ended)return;
            try{
                Image next=r.acquireLatestImage();
                if(next==null)return;
                if(latest!=null)latest.close();
                latest=next;
                if(!main.hasCallbacks(sample))main.postAtTime(sample,after);
            }catch(RuntimeException e){finish(null,"Capture interrupted");}
        },main);
    }
    final Runnable sample=()->{
        if(ended||reader==null)return;
        try(Image frame=latest){
            latest=null;
            if(frame==null)return;
            Image.Plane p=frame.getPlanes()[0];int stride=p.getRowStride();
            if(p.getPixelStride()!=4)throw new IllegalStateException();
            Bitmap b=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
            java.nio.ByteBuffer src=p.getBuffer();
            if(stride==width*4)b.copyPixelsFromBuffer(src);
            else{
                Bitmap line=Bitmap.createBitmap(width,1,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
                for(int y=0;y<height;y++){
                    src.position(y*stride);line.copyPixelsFromBuffer(src);c.drawBitmap(line,0,y,null);
                }
                line.recycle();
            }
            main.post(()->finish(b,""));
        }catch(Exception|OutOfMemoryError error){finish(null,"Could not read the screen. Try a smaller window.");}
    };
    void release(){
        if(latest!=null){latest.close();latest=null;}
        if(display!=null){display.release();display=null;}
        if(reader!=null){reader.close();reader=null;}
        if(projection!=null){projection.stop();projection=null;}
    }
    void finish(Bitmap b,String error){
        if(ended)return;
        ended=true;main.removeCallbacksAndMessages(null);release();
        stopForeground(STOP_FOREGROUND_REMOVE);
        Bundle data=new Bundle();data.putString("error",error);
        if(b!=null){
            clear();pending=b;framed=shadow;picking=pick;ticket=UUID.randomUUID().toString();
            String id=ticket;data.putString("ticket",id);
            Intent open=new Intent(this,Palette.class).setAction("aster.SNAPSHOT").putExtra("ticket",id)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_SINGLE_TOP);
            PendingIntent pi=PendingIntent.getActivity(this,NOTICE,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            Notification notice=new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.star)
                .setContentTitle("Screenshot ready").setContentText("Return to Aster within 5 minutes to edit")
                .setContentIntent(pi).setAutoCancel(true).setTimeoutAfter(300000).build();
            try{getSystemService(NotificationManager.class).notify(NOTICE+1,notice);}catch(RuntimeException ignored){}
            new Handler(Looper.getMainLooper()).postDelayed(()->{if(ticket.equals(id))clear();},300000);
        }
        callback.send(b==null?0:1,data);stopSelf();
    }
    public void onDestroy(){ended=true;main.removeCallbacksAndMessages(null);release();super.onDestroy();}
}

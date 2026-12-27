package io.github.intensivefootcream.aster;

import android.graphics.*;
import android.view.*;
import android.widget.TextView;
import java.util.Locale;
import io.github.intensivefootcream.aster.Forecast.Hour;

/** Home is a passive sparkline. The full forecast allows selecting an hour. */
final class RainChart extends View {
    final Palette a;
    final Forecast report;
    final Hour[] slots;
    final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    final String[] labels=new String[12];
    final int blue;
    final TextView readout;
    final float scale;
    int selected;
    RainChart(Palette a,Forecast report,Hour[] slots,TextView output){
        super(a);this.a=a;this.report=report;this.slots=slots;readout=output;
        blue=a.dark?0xff71dbff:0xff006d96;
        float peak=1;
        for(int i=0;i<slots.length;i++){
            Hour h=slots[i];
            if(h!=null)peak=Math.max(peak,(float)h.mm);
            labels[i]=i==0?"Now":report.time(epoch(i));
        }
        scale=peak;
        paint.setTextAlign(Paint.Align.CENTER);
        if(readout!=null){
            setFocusable(true);setClickable(true);
            setContentDescription("Hourly precipitation. Use left and right arrows to select an hour.");
            select(0);
        }else setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    long epoch(int i){return slots[0].time+i*3600L;}
    String details(int i){
        Hour h=slots[i];
        String prefix=report.time(epoch(i))+(epoch(i)>=report.end?" tomorrow":"");
        if(h==null)return prefix+"  ·  No data";
        return prefix+"   "+Math.round(h.temp)+"°  "+h.sky+"   ·   "+String.format(Locale.US,"%.1f mm",h.mm)+
            (h.chance>=0?"  ("+Math.round(h.chance)+"%)":"")+"   ·   "+h.speed();
    }
    void select(int i){
        selected=Math.max(0,Math.min(slots.length-1,i));
        readout.setText(details(selected));invalidate();
    }
    @Override public boolean onKeyDown(int k,KeyEvent e){
        if(readout!=null&&(k==KeyEvent.KEYCODE_DPAD_LEFT||k==KeyEvent.KEYCODE_DPAD_RIGHT)){
            select(selected+(k==KeyEvent.KEYCODE_DPAD_LEFT?-1:1));return true;
        }
        return super.onKeyDown(k,e);
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        if(readout==null)return false;
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN||action==MotionEvent.ACTION_MOVE||action==MotionEvent.ACTION_UP)
            select((int)(e.getX()*slots.length/Math.max(1,getWidth())));
        if(action==MotionEvent.ACTION_UP)performClick();
        return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
    @Override protected void onDraw(Canvas c){
        float step=getWidth()/12f,base=getHeight()-a.dp(17),r=a.dp(2.8f);
        float half=Math.min(step*.34f,a.dp(11));
        int stride=step<a.dp(30)?3:2;
        paint.setTextSize(a.dp(10.5f));
        for(int i=0;i<slots.length;i++){
            float mid=(i+.5f)*step;
            if(readout!=null&&i==selected){
                paint.setColor(a.tint(blue,38));c.drawRoundRect(i*step,0,(i+1)*step,base+3,r,r,paint);
            }
            Hour h=slots[i];
            if(h==null){
                paint.setColor(a.muted);c.drawText("×",mid,base,paint);
            }else{
                float height=h.mm>0?Math.max(a.dp(4),(base-a.dp(7))*(float)h.mm/scale):a.dp(2);
                paint.setColor(h.mm>0?blue:a.tint(a.muted,85));
                c.drawRoundRect(mid-half,base-height,mid+half,base,r,r,paint);
                if(h.chance>=50){
                    paint.setColor(blue);c.drawCircle(mid,base-height-a.dp(4),a.dp(1.65f),paint);
                }
            }
            if(i%stride==0){
                paint.setColor(i==0?blue:a.muted);
                c.drawText(labels[i],Math.max(a.dp(15),mid),getHeight()-a.dp(2),paint);
            }
        }
    }
}

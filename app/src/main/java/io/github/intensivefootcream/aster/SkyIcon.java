package io.github.intensivefootcream.aster;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

/** A short, silent loop drawn in a 48-unit square. Idle and hidden cards cost no frames. */
final class SkyIcon extends View {
    final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    final String sky;
    final int cloud,blue,sun;
    final boolean animate;
    long start;
    SkyIcon(Palette a,String sky,boolean motion){
        super(a);this.sky=sky;
        cloud=a.dark?0xffd0e1fc:0xff748db9;
        blue=a.dark?0xff68daff:0xff08769f;
        sun=a.dark?0xffffca65:0xffdf8b15;
        animate=motion&&ValueAnimator.areAnimatorsEnabled();
        ink.setStrokeCap(Paint.Cap.ROUND);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();start=SystemClock.uptimeMillis();}
    @Override protected void onDraw(Canvas c){
        float size=Math.min(getWidth(),getHeight());
        c.save();c.translate((getWidth()-size)/2,(getHeight()-size)/2);c.scale(size/48,size/48);
        long age=SystemClock.uptimeMillis()-start;
        boolean moving=animate&&age<4800&&isShown()&&hasWindowFocus();
        float t=moving?(age%2400)/2400f:0;
        float drift=(float)Math.sin(t*2*Math.PI);
        boolean clear=sky.equals("Clear")||sky.equals("Fair");
        if(clear||sky.equals("Partly cloudy")){
            c.save();c.translate(clear?24:31,clear?24:16);c.rotate(45*t);
            ink.setColor(sun);ink.setStrokeWidth(2.6f);float r=clear?10:7;
            c.drawCircle(0,0,r,ink);
            for(int i=0;i<8;i++){c.drawLine(0,r+4,0,r+7,ink);c.rotate(45);}
            c.restore();
        }
        if(!clear){
            boolean fog=sky.equals("Fog"),plain=sky.equals("Cloudy")||sky.equals("Partly cloudy")||sky.isEmpty();
            c.save();c.translate(1.7f*drift,plain?5:0);
            ink.setColor(cloud);
            c.drawCircle(13,22,8,ink);c.drawCircle(23,16,10,ink);c.drawCircle(34,22,8,ink);
            c.drawRect(13,21,34,30,ink);c.restore();
            ink.setStrokeWidth(2.6f);
            if(fog){
                c.drawLine(7+3*drift,35,34+3*drift,35,ink);
                c.drawLine(15-3*drift,41,40-3*drift,41,ink);
            }else if(sky.equals("Thunder")){
                ink.setColor(sun);ink.setStrokeWidth(3.6f);
                c.drawLine(26,27,19,36,ink);c.drawLine(19,36,27,36,ink);c.drawLine(27,36,21,45,ink);
            }else if(!plain){
                for(int i=0;i<3;i++){
                    float f=(t*3+i*.35f+.16f)%1,x=15+i*10-3*f,y=32+10*f;
                    boolean snow=sky.equals("Snow")||sky.equals("Sleet")&&i==1;
                    ink.setColor(snow?cloud:blue);
                    ink.setAlpha((int)(255*Math.min(1,Math.min(f,1-f)*6)));
                    if(snow)c.drawCircle(x+drift,y,2,ink);else c.drawLine(x,y,x-1.6f,y+4,ink);
                }
            }
        }
        c.restore();
        if(moving)postInvalidateDelayed(50);
    }
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)invalidate();}
}

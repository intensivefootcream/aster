package io.github.intensivefootcream.aster;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;

/** A tiny commuter. Only the sustained wind drives the cadence and scarf. */
final class Breeze extends View {
    final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path ears=new Path();
    final int tire,frame,scarf,fur,sky;
    final float speed;
    final boolean animate;
    long start;
    Breeze(Palette a,Forecast.Hour h,boolean motion){
        super(a);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        tire=a.dark?0xffd0ccef:0xff484361;frame=a.color(1);scarf=a.color(3);
        sky=a.color(5);fur=a.dark?0xffffca84:0xffe3994a;
        speed=Math.min(1,(float)h.wind/32);
        animate=motion&&ValueAnimator.areAnimatorsEnabled();
        ink.setStrokeCap(Paint.Cap.ROUND);ink.setStrokeJoin(Paint.Join.ROUND);
        ears.moveTo(23,12);ears.lineTo(22,4);ears.lineTo(29,8);
        ears.lineTo(34,8);ears.lineTo(40,4);ears.lineTo(39,13);ears.close();
    }
    void pen(int color,float width){ink.setStyle(Paint.Style.STROKE);ink.setStrokeWidth(width);ink.setColor(color);}
    void fill(int color){ink.setStyle(Paint.Style.FILL);ink.setColor(color);}
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();start=SystemClock.uptimeMillis();}
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus)invalidate();}
    @Override protected void onDraw(Canvas c){
        float s=Math.min(getWidth()/64f,getHeight()/52f);
        c.save();c.translate((getWidth()-64*s)/2,(getHeight()-52*s)/2);c.scale(s,s);
        long age=SystemClock.uptimeMillis()-start;
        boolean moving=animate&&age<5600&&isShown()&&hasWindowFocus();
        float t=moving?age/5600f:0;
        float turn=t*(4+Math.round(5*speed)),phase=(float)(turn*Math.PI*2);
        float wobble=(float)Math.sin(phase),pedal=(float)Math.cos(phase);
        if(speed>.04f){
            for(int j=0;j<3;j++){
                float f=(turn+j*.37f)%1,x=14-11*f,y=11+8*j;
                pen(sky,1.8f);ink.setAlpha((int)(210*Math.min(1,Math.min(f,1-f)*6)));
                c.drawLine(x,y,x+4+5*speed,y,ink);
            }
        }
        for(int x=17;x<=47;x+=30){
            pen(tire,2.4f);c.drawCircle(x,39,9,ink);
            pen(frame,2.8f);c.drawArc(x-9,30,x+9,48,turn*360+40,65,false,ink);
        }
        pen(frame,2.5f);
        c.drawLine(17,39,26,27,ink);c.drawLine(17,39,31,39,ink);c.drawLine(31,39,42,27,ink);
        c.drawLine(26,27,42,27,ink);c.drawLine(42,27,47,39,ink);c.drawLine(26,27,31,39,ink);
        pen(tire,2.5f);c.drawLine(42,27,42,22,ink);c.drawLine(40,22,45,22,ink);
        c.save();c.translate(0,wobble*.75f);
        pen(fur,3.2f);c.drawLine(26,26,20,25-wobble,ink);c.drawLine(20,25-wobble,17,21-wobble,ink);
        pen(frame,10);c.drawLine(27,25,30,19,ink);
        pen(fur,3.4f);c.drawLine(31,20,40,23,ink);
        pen(scarf,3.3f);c.drawLine(28,18,19,19+3*speed*wobble,ink);c.drawLine(19,19+3*speed*wobble,11,24-8*speed-2*wobble,ink);
        fill(fur);c.drawPath(ears,ink);c.drawOval(21,6,41,20,ink);
        fill(0xff352039);c.drawCircle(30,12,1.45f,ink);c.drawCircle(37,12,1.45f,ink);
        pen(0xff532e38,1.25f);c.drawArc(32,13,35,16,10,160,false,ink);
        pen(scarf,3);c.drawLine(25,19,34,19,ink);
        c.restore();
        float px=31+4*pedal,py=39+4*wobble;
        pen(tire,2);c.drawLine(31,39,px,py,ink);
        pen(fur,3.6f);c.drawLine(27,26,35+pedal*2,30+wobble*2,ink);c.drawLine(35+pedal*2,30+wobble*2,px,py,ink);
        pen(scarf,3);c.drawLine(px-1,py,px+3,py,ink);
        c.restore();
        if(moving)postInvalidateDelayed(50);
    }
}

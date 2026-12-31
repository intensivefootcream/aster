package io.github.intensivefootcream.aster;

import android.animation.ValueAnimator;
import android.graphics.*;
import android.view.View;

/** A stylised lakeshore. The forecast grid sets the light independently of the app theme. */
final class Landscape extends View {
    final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    final Path shape=new Path();
    final boolean night,twilight,snow,rain,overcast;
    final int top,haze,far,mid,near,water;
    final boolean motion;
    float phase;
    ValueAnimator animator;
    Landscape(Palette a,Forecast.Hour h,Sun sun,long now,boolean animate){
        super(a);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        boolean up=sun.above;
        if(sun.rise>=0&&sun.rise<=now)up=true;
        if(sun.set>=0&&sun.set<=now&&(sun.rise<sun.set||sun.rise>now))up=false;
        night=!up;
        twilight=sun.rise>=0&&Math.abs(now-sun.rise)<2400||sun.set>=0&&Math.abs(now-sun.set)<2400;
        snow="Snow".equals(h.sky);
        rain=!snow&&(h.mm>=.1||h.sky.matches("Rain|Sleet|Thunder"));
        overcast=rain||snow||h.sky.matches("Cloudy|Fog");
        int[] colors=overcast?(night?new int[]{0xff22243e,0xff796d8b,0xff524964,0xff383859,0xff171934,0xff474864}:
            new int[]{0xff7790ad,0xffdee4eb,0xff90a5bb,0xff526d88,0xff233957,0xff96b1c8}):
            twilight?new int[]{0xff83659f,0xffffbf89,0xffbf7989,0xff76537d,0xff322541,0xffdd91a1}:
            night?new int[]{0xff171638,0xff7961b0,0xff59488d,0xff302e69,0xff121434,0xff383874}:
            new int[]{0xff68bcdc,0xffffebbc,0xff8fc1c2,0xff358b98,0xff133e51,0xff75c6ca};
        top=colors[0];haze=colors[1];far=colors[2];mid=colors[3];near=colors[4];water=colors[5];
        motion=animate&&ValueAnimator.areAnimatorsEnabled();
    }
    @Override protected void onAttachedToWindow(){
        super.onAttachedToWindow();
        if(!motion)return;
        animator=ValueAnimator.ofFloat(0,1);animator.setDuration(6400);
        animator.addUpdateListener(v->{phase=(float)v.getAnimatedValue();invalidate();});animator.start();
    }
    @Override protected void onDetachedFromWindow(){
        if(animator!=null)animator.cancel();super.onDetachedFromWindow();
    }
    void pine(Canvas c,float x,float y,float height,int color){
        ink.setColor(color);
        for(int i=1;i<=3;i++){
            float r=height*(.07f+i*.042f),b=y-height+height*i/3;
            shape.reset();shape.moveTo(x-r,b);shape.lineTo(x,b-height*.44f);shape.lineTo(x+r,b);shape.close();c.drawPath(shape,ink);
        }
    }
    void ridge(Canvas c,int color,float... xy){
        shape.reset();shape.moveTo(0,73);
        for(int i=0;i<xy.length;i+=2)shape.lineTo(xy[i],xy[i+1]);
        shape.lineTo(400,73);shape.close();ink.setColor(color);c.drawPath(shape,ink);
    }
    @Override protected void onDraw(Canvas c){
        float s=getHeight()/100f,w=getWidth()/s;
        c.save();c.scale(s,s);
        shape.reset();shape.addRoundRect(0,0,w,100,11,11,Path.Direction.CW);c.clipPath(shape);
        c.translate((w-400)/2,0);
        ink.setShader(new LinearGradient(0,0,0,69,top,haze,Shader.TileMode.CLAMP));
        c.drawRect(-60,0,460,100,ink);ink.setShader(null);
        if(night&&!overcast){
            ink.setColor(0xaafff7e5);
            for(int i=0;i<41;i++)c.drawCircle((i*97)%395,4+(i*i*7)%41,i%4==0?.86f:.45f,ink);
        }
        float y=twilight?54:27;
        ink.setColor(overcast?0x34ffffff:0x26fff4c2);c.drawCircle(253,y,25,ink);
        ink.setColor(overcast?0x80fff7ec:0xffffedb8);c.drawCircle(253,y,13,ink);
        if(night&&!twilight&&!overcast){ink.setColor(0xff463776);c.drawCircle(248,y-4,11,ink);}
        ink.setColor(overcast?0x88dde4ed:0x40ffffff);
        for(int i=0;i<(overcast?16:6);i++){
            float x=(i*79)%365-14+phase*12,b=9+i*19%34;
            c.drawRoundRect(x,b,x+30+i%4*11,b+(overcast?7:2),4,4,ink);
        }
        ridge(c,far,0,18,44,36,92,16,130,44,156,32,214,56,253,47,286,54,332,30,400,38);
        ridge(c,mid,0,40,47,48,98,36,162,63,218,58,264,67,326,44,362,49,400,26);
        ink.setShader(new LinearGradient(0,69,0,100,water,mid,Shader.TileMode.CLAMP));c.drawRect(0,69,400,100,ink);ink.setShader(null);
        for(int i=0;i<47;i++){
            float x=i*71%396+3*(float)Math.sin(6.28*phase+i),b=70+(i*17)%28;
            ink.setColor(i%2==0?0x4affffff:0x2603153f);c.drawRoundRect(x,b,x+i%17+4,b+1,.5f,.5f,ink);
        }
        ink.setColor(overcast?0x32ffffff:0x99ffe5ae);
        for(int i=0;i<8;i++){
            float r=3+i%3*3+2*(float)Math.cos(i+phase*6.28);
            c.drawRoundRect(253-r,71+i*3,253+r,72+i*3,1,1,ink);
        }
        ink.setColor(near);c.drawOval(-40,63,172,78,ink);c.drawOval(304,63,445,76,ink);
        for(int i=0;i<18;i++)pine(c,6+i*5,70,12+(i*23)%40,near);
        for(int i=0;i<17;i++)pine(c,319+i*5,70,(i*7)%22+7+i,near);
        ink.setColor(0xffc15e48);c.drawRect(103,56,133,70,ink);ink.setColor(near);c.drawRect(126,46,129,56,ink);
        shape.reset();shape.moveTo(99,57);shape.lineTo(109,46);shape.lineTo(127,46);shape.lineTo(137,57);shape.close();
        ink.setColor(snow?Color.WHITE:near);c.drawPath(shape,ink);
        ink.setColor(0xffffd78d);c.drawRect(108,60,112,65,ink);c.drawRect(123,60,128,65,ink);
        ink.setColor(near);c.drawRect(115,61,120,70,ink);c.drawOval(302,89,480,127,ink);c.drawOval(-51,89,123,128,ink);
        for(int i=0;i<7;i++)pine(c,351+i*8,97,11+i*i,near);
        if(rain||snow){
            ink.setColor(0xaaffffff);ink.setStrokeWidth(1);
            for(int i=0;i<100;i++){
                float b=(i*43+phase*(snow?42:170))%107,x=i*113%408;
                if(snow)c.drawCircle(x+phase*6,b,1.1f,ink);else c.drawLine(x,b,x-2,b+6,ink);
            }
        }
        c.restore();
    }
}

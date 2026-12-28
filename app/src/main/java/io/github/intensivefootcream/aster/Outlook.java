package io.github.intensivefootcream.aster;

import android.graphics.*;
import android.view.*;
import android.widget.TextView;
import java.util.Locale;
import static java.lang.Math.*;
import io.github.intensivefootcream.aster.Forecast.Hour;

/** A single time cursor across three independently scaled plots. Missing hours break lines. */
final class Outlook extends View {
    final Palette a;
    final Forecast report;
    final Hour[] slots;
    final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    final TextView readout;
    final String[] times=new String[12];
    final int[] colors;
    final float[] min={Float.MAX_VALUE,0,0},max={-Float.MAX_VALUE,1,1};
    final float[][] data=new float[5][12];
    final String[][] labels=new String[6][12];
    final DashPathEffect dash;
    final Path area=new Path();
    final Shader[] wash=new Shader[3];
    final String[] upper=new String[3],lower=new String[3];
    final float scale;
    float start,step;
    int selected;
    Outlook(Palette a,Forecast report,Hour[] slots,TextView readout){
        super(a);this.a=a;this.report=report;this.slots=slots;this.readout=readout;
        scale=min(1.25f,getResources().getConfiguration().fontScale);
        colors=new int[]{a.color(4),a.color(5),a.color(1)};
        dash=new DashPathEffect(new float[]{a.dp(4),a.dp(4)},0);
        ink.setStrokeCap(Paint.Cap.ROUND);ink.setStrokeJoin(Paint.Join.ROUND);
        for(int i=0;i<12;i++){
            Hour h=slots[i];
            times[i]=i==0?"Now":report.time(epoch(i));
            for(float[] d:data)d[i]=Float.NaN;
            if(h==null)continue;
            data[0][i]=(float)h.temp;data[1][i]=(float)h.mm;data[2][i]=(float)h.wind;
            data[3][i]=(float)h.apparent;if(h.gust>=0)data[4][i]=(float)h.gust;
            for(int j=0;j<data.length;j++)if(Float.isFinite(data[j][i])){
                int row=j==3?0:j==4?2:j;
                min[row]=min(min[row],data[j][i]);max[row]=max(max[row],data[j][i]);
            }
            labels[0][i]=round(h.temp)+"°";
            labels[1][i]=String.format(Locale.US,"%.1f mm",h.mm);
            labels[2][i]=round(h.wind)+" km/h";
            labels[3][i]=h.feelsLike();
            labels[4][i]=h.chance>=0?round(h.chance)+"% chance":"";
            labels[5][i]=h.gust>=0?"Gusts "+round(h.gust):"";
        }
        min[0]=(float)floor(min[0])-1;max[0]=(float)ceil(max[0])+1;
        for(int i=0;i<3;i++){
            upper[i]=i==1?String.format(Locale.US,"%.1f",max[i]):round(max[i])+(i==0?"°":"");
            lower[i]=round(min[i])+(i==0?"°":"");
        }
        Keys.ring(a,this);setClickable(true);select(0);
    }
    long epoch(int i){return slots[0].time+i*3600L;}
    void select(int i){
        selected=max(0,min(i,11));
        Hour h=slots[selected];
        String time=(selected==0?"Now":report.time(epoch(selected)))+(epoch(selected)>=report.end?" tomorrow":"");
        String desc=time+"   ·   "+(h==null?"No data":h.sky.isEmpty()?"Forecast":h.sky);
        readout.setText(desc);
        setContentDescription(desc+(h==null?"":", "+labels[0][selected]+" "+h.feelsLike()+", "+labels[1][selected]+" "+labels[4][selected]+", wind "+h.speed())+". Left and right change the hour.");
        invalidate();
    }
    @Override public boolean onKeyDown(int k,KeyEvent e){
        if(k==KeyEvent.KEYCODE_DPAD_LEFT||k==KeyEvent.KEYCODE_DPAD_RIGHT){select(selected+(k==KeyEvent.KEYCODE_DPAD_LEFT?-1:1));return true;}
        if(k==KeyEvent.KEYCODE_MOVE_HOME||k==KeyEvent.KEYCODE_MOVE_END){select(k==KeyEvent.KEYCODE_MOVE_HOME?0:11);return true;}
        return super.onKeyDown(k,e);
    }
    float downX,downY;
    @Override public boolean onTouchEvent(MotionEvent e){
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_DOWN){downX=e.getX();downY=e.getY();}
        if(action==MotionEvent.ACTION_MOVE&&abs(e.getX()-downX)>abs(e.getY()-downY))getParent().requestDisallowInterceptTouchEvent(true);
        if(action==MotionEvent.ACTION_UP)performClick();
        if(action!=MotionEvent.ACTION_CANCEL&&e.getX()>=start&&step>0)select((int)((e.getX()-start)/step));
        return true;
    }
    @Override public boolean performClick(){super.performClick();return true;}
    float x(int i){return start+(i+.5f)*step;}
    float y(int r,int series,int i,float base,float h){return base-h*(data[series][i]-min[r])/(max[r]-min[r]);}
    void text(Canvas c,String s,float x,float y,float sp,int color,float width){
        ink.setColor(color);ink.setTextSize(a.dp(sp*scale));
        float w=ink.measureText(s);
        if(w>width)ink.setTextSize(ink.getTextSize()*width/w);
        c.drawText(s,x,y,ink);
    }
    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
        float top=a.dp(26*scale),height=(h-top)/3;
        for(int r:new int[]{0,2}){
            wash[r]=new LinearGradient(0,top+(r+.16f)*height,0,top+(r+.84f)*height,
                a.tint(colors[r],57),a.tint(colors[r],0),Shader.TileMode.CLAMP);
        }
    }
    void shade(Canvas c,int r,float floor,float h){
        if(wash[r]==null)return;
        area.reset();
        for(int i=0;i<12;i++){
            if(!Float.isFinite(data[r][i]))continue;
            if(i==0||!Float.isFinite(data[r][i-1]))area.moveTo(x(i),floor);
            area.lineTo(x(i),y(r,r,i,floor,h));
            if(i==11||!Float.isFinite(data[r][i+1])){area.lineTo(x(i),floor);area.close();}
        }
        ink.setColor(colors[r]);ink.setShader(wash[r]);c.drawPath(area,ink);ink.setShader(null);
    }
    void curve(Canvas c,int r,int series,float floor,float h,boolean secondary){
        int tone=secondary?a.muted:colors[r];
        ink.setStrokeWidth(a.dp(secondary?1.5f:2.4f));
        ink.setPathEffect(secondary?dash:null);
        for(int i=0;i<12;i++){
            if(!Float.isFinite(data[series][i]))continue;
            float y=y(r,series,i,floor,h);
            ink.setColor(tone);
            if(i>0&&Float.isFinite(data[series][i-1]))c.drawLine(x(i-1),y(r,series,i-1,floor,h),x(i),y,ink);
            if(i==selected){ink.setColor(a.base);c.drawCircle(x(i),y,a.dp(5),ink);ink.setColor(tone);}
            c.drawCircle(x(i),y,a.dp(i==selected?3.5f:secondary?1:1.75f),ink);
        }
        ink.setPathEffect(null);
    }
    @Override protected void onDraw(Canvas c){
        start=min(getWidth()*.39f,a.dp(110*scale));step=(getWidth()-start-a.dp(getWidth()>a.dp(370)?38:9))/12;
        float top=a.dp(26*scale),height=(getHeight()-top)/3;
        ink.setColor(a.tint(a.accent,31));
        c.drawRoundRect(start+selected*step,top,x(selected)+step/2,getHeight()-a.dp(7),a.dp(8),a.dp(8),ink);
        ink.setTextAlign(Paint.Align.CENTER);
        int stride=step<a.dp(15)?4:step<a.dp(24)?3:2;
        for(int i=0;i<12;i+=stride){
            float mid=max(start+a.dp(9),x(i));
            text(c,times[i],mid,a.dp(17*scale),11,i==selected?a.accent:a.muted,step*stride-2);
        }
        ink.setTextAlign(Paint.Align.LEFT);
        for(int i=0;i<12;i++)if(slots[i]==null){
            for(int r=0;r<3;r++)text(c,"×",x(i)-a.dp(3),top+height*(r+.5f),11,a.muted,step);
        }
        for(int r=0;r<3;r++){
            float mid=top+(r+.5f)*height,floor=mid+height*.31f,h=height*.62f;
            int color=colors[r];
            float left=a.dp(10),width=start-left-a.dp(4);
            text(c,r==0?"Temperature":r==1?"Precipitation":"Wind",left,mid-height*.20f,12,a.muted,width);
            text(c,slots[selected]==null?"—":labels[r][selected],left,mid+height*.08f,17,color,width);
            if(slots[selected]!=null)text(c,labels[r+3][selected],left,mid+height*.31f,11.5f,a.muted,width);
            if(getWidth()>a.dp(370)){
                ink.setTextAlign(Paint.Align.RIGHT);
                text(c,upper[r],getWidth()-a.dp(9),floor-h+a.dp(4),10.5f,a.muted,a.dp(25));
                text(c,lower[r],getWidth()-a.dp(9),floor+a.dp(4),10.5f,a.muted,a.dp(25));
                ink.setTextAlign(Paint.Align.LEFT);
            }
            ink.setColor(a.edge);ink.setStrokeWidth(1);
            c.drawLine(start,floor,x(11)+step/2,floor,ink);
            if(r!=1){
                shade(c,r,floor,h);curve(c,r,r==0?3:4,floor,h,true);curve(c,r,r,floor,h,false);
            }else{
                float w=min(step*.30f,a.dp(9));
                for(int i=0;i<12;i++){
                    if(slots[i]==null)continue;
                    float y=min(floor-a.dp(slots[i].mm>0?4:2),y(1,1,i,floor,h));
                    ink.setColor(slots[i].mm>0?color:a.tint(a.muted,95));
                    c.drawRoundRect(x(i)-w,y,x(i)+w,floor,w/2,w/2,ink);
                    if(slots[i].chance>=50){ink.setColor(color);c.drawCircle(x(i),y-a.dp(4),a.dp(1.8f),ink);}
                }
            }
        }
    }
}

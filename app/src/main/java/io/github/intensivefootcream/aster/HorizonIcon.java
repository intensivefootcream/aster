package io.github.intensivefootcream.aster;
import android.graphics.*;
import android.view.View;

final class HorizonIcon extends View {
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final boolean rising;
    HorizonIcon(Palette a,boolean rising){
        super(a);this.rising=rising;
        p.setColor(a.color(rising?4:3));p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.9f);p.setStrokeCap(Paint.Cap.ROUND);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    @Override protected void onDraw(Canvas c){
        float s=Math.min(getWidth(),getHeight())/24f;
        c.save();c.scale(s,s);
        c.drawLine(2,19,22,19,p);c.drawArc(6,13,18,25,180,180,false,p);
        c.drawLine(3,11,5,13,p);c.drawLine(19,13,21,11,p);
        c.drawLine(12,2,12,10,p);
        int y=rising?2:10,b=rising?5:7;
        c.drawLine(9,b,12,y,p);c.drawLine(15,b,12,y,p);c.restore();
    }
}

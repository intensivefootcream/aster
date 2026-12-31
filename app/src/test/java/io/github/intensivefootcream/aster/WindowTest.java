package io.github.intensivefootcream.aster;

import android.app.Application;
import android.content.pm.*;
import android.graphics.*;
import android.os.Looper;
import android.view.*;
import android.widget.*;
import java.util.concurrent.TimeUnit;
import java.io.*;
import java.time.*;
import org.junit.*;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Real Activity decor including the area above search. Samsung shell decorations require device testing. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,qualifiers="w2048dp-h1152dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class WindowTest {
    ActivityController<Palette> activity;
    Palette a;
    void start(int mode){
        Application app=RuntimeEnvironment.getApplication();
        app.getSharedPreferences("aster",0).edit().clear().putBoolean("tourSeen",true)
            .putBoolean("wxMotion",false).putBoolean("ecbAuto",false).putInt("mode",mode).commit();
        activity=Robolectric.buildActivity(Palette.class).setup();
        a=activity.get();
        idle(100);
    }
    void idle(int ms){Shadows.shadowOf(Looper.getMainLooper()).idleFor(ms,TimeUnit.MILLISECONDS);}
    @After public void close(){if(activity!=null)activity.pause().stop().destroy();}
    void fixtures(){
        Weather w=a.weatherPanel;
        w.point="55.68,12.57";w.place="Copenhagen";
        w.fetched=System.currentTimeMillis();
        long hour=w.fetched/3600000*3600;
        for(int i=0;i<24;i++)w.hours.add(new Forecast.Hour(hour+i*3600,9,13,21,i==3?.6:i==4?.3:0,0,"Partly cloudy").feels(7));
        a.organizer.book.items.add(new Book.Item("one","Review the integration plan","Check dates with Finance before the steering meeting.",LocalDate.now().toString(),true,false,0));
        a.organizer.book.items.add(new Book.Item("two","Collect the parcel","","",true,false,0));
        a.organizer.book.items.add(new Book.Item("three","Workshop notes","Confirm the agenda with the team.\nBook a room for Thursday.","",false,false,0));
        Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Agenda.READ);
        a.prefs.edit().putBoolean("agendaEnabled",true).apply();
        a.agenda.loaded=true;
        a.agenda.sources.add(new Agenda.Source(1,"Work",Color.CYAN,true,true,true));
        a.agenda.slots.add(new Day.Slot(5,1,w.fetched+1800000,w.fetched+3600000,"Design review","Studio 3","Work",false,true,Color.CYAN));
        a.resize();
    }
    void key(int code){a.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN,code));}
    void render(String name,boolean split)throws Exception{
        Window win=a.getWindow();View decor=win.getDecorView();
        Rect bounds=a.getWindowManager().getCurrentWindowMetrics().getBounds();
        for(int i=0;i<4;i++){
            idle(40);
            WindowManager.LayoutParams p=win.getAttributes();
            decor.measure(View.MeasureSpec.makeMeasureSpec(p.width,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(p.height,View.MeasureSpec.EXACTLY));
            decor.layout(0,0,p.width,p.height);
        }
        int width=decor.getWidth(),height=decor.getHeight();
        assertTrue("Floating",win.isFloating());
        assertTrue(win.hasFeature(Window.FEATURE_NO_TITLE));
        assertFalse(win.hasFeature(Window.FEATURE_ACTION_BAR));assertNull(a.getActionBar());
        assertTrue(width>0&&width<bounds.width());assertTrue(height>0&&height<bounds.height());
        int[] q=new int[2];a.query.getLocationInWindow(q);
        assertTrue("Extra row above search, y="+q[1],q[1]>=0&&q[1]<=a.dp(12));
        assertSame(a.panel.getChildAt(0),a.query.getParent());
        assertEquals(split,a.context.active);
        assertEquals(split,a.context.root.isShown());
        if(split){
            assertTrue(a.panel.getRight()<a.context.root.getLeft());
            assertEquals(width,a.context.root.getRight());
            assertEquals(a.panel.getTop(),a.context.root.getTop());
        }
        assertTrue("Footer below window",a.foot.getBottom()<=height);
        assertTrue("No result area",a.list.getHeight()>a.dp(40));
        Bitmap bitmap=Bitmap.createBitmap(bounds.width(),bounds.height(),Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(bitmap);canvas.drawColor(0xff42465a);
        int x=(bounds.width()-width)/2+win.getAttributes().x,y=win.getAttributes().y;
        assertTrue(x>=0&&x+width<=bounds.width()&&y>=0&&y+height<=bounds.height());
        canvas.translate(x,y);decor.draw(canvas);
        assertNotEquals("Blank render",0xff42465a,bitmap.getPixel(x+width/4,y+a.dp(20)));
        File dir=new File("build/windows");dir.mkdirs();
        try(OutputStream out=new FileOutputStream(new File(dir,name+".png"))){
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,out));
        }
        bitmap.recycle();
    }
    @Test public void wide()throws Exception{
        start(1);render("setup",true);fixtures();render("wide",true);
        assertTrue(a.sky.isShown());assertTrue(a.horizon.isShown());
        a.set("100 EUR to DKK");render("currency",true);
        assertNotNull(a.context.selected.exchange);assertTrue(a.query.hasFocus());
        key(KeyEvent.KEYCODE_DPAD_DOWN);assertEquals("Refresh",a.context.selected.action);
        key(KeyEvent.KEYCODE_DPAD_UP);assertNotNull(a.context.selected.exchange);
        key(KeyEvent.KEYCODE_DPAD_RIGHT);idle(40);assertTrue("selection="+a.query.getSelectionStart()+" query="+a.query.hasFocus()+" current="+a.host.findFocus()+" targets="+Keys.order(a.context.root),a.context.root.hasFocus());
        key(KeyEvent.KEYCODE_DPAD_LEFT);assertTrue(a.query.hasFocus());
        a.set("Workshop notes");assertNotNull(a.context.selected.entry);render("note",true);
        a.set("integration plan");assertTrue(a.context.selected.entry.task);render("task",true);
        a.set("Design review");assertNotNull(a.context.selected.event);render("event",true);
        a.set("https://example.org/report?utm_source=mail&id=7");assertEquals("https://example.org/report?id=7",a.context.selected.name);
        render("link",true);
        a.set("12 x 49,95");assertEquals("599.4",a.context.selected.name);render("math",true);
        a.set("");a.prefs.edit().putBoolean("minimalHome",true).apply();a.update();render("minimal",false);
        a.prefs.edit().putBoolean("minimalHome",false).putBoolean("contextPane",false).apply();
        a.update();render("single",false);assertSame(a.panel,a.sky.getParent());
    }
    @Test @Config(qualifiers="w1280dp-h800dp-land-mdpi")
    public void filesAndApps()throws Exception{
        start(1);
        ResolveInfo info=new ResolveInfo();info.activityInfo=new ActivityInfo();
        info.activityInfo.name="Example";info.activityInfo.packageName="org.example.demo";
        info.activityInfo.applicationInfo=new ApplicationInfo(a.getApplicationInfo());
        Palette.Row app=new Palette.Row("Example","Application","Open",R.drawable.box,0,()->fail("Opening on focus")).id("app:example");
        app.info=info;
        a.apps.clear();a.apps.add(app);a.set("a Example");
        assertSame(app,a.context.selected);render("app",true);
        Files.Doc doc=new Files.Doc("Minutes.txt","Documents","text/plain",
            android.net.Uri.parse("content://org.example.demo/notes"),48);
        Palette.Row file=new Palette.Row(doc.name,"Documents","Open",R.drawable.file,1,()->fail("Opening on focus"));
        file.doc=doc;
        a.rows.add(0,file);a.selectRow(0);
        idle(50);assertNull(a.context.file);
        a.selectRow(1);idle(280);assertNull(a.context.file);
        a.selectRow(0);idle(280);assertNotNull(a.context.file);
        assertTrue((a.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE)!=0);
        assertTrue(a.query.hasFocus());
        Preview.show(a,doc);assertFalse(a.context.active);assertNotNull(a.preview);
        a.preview.close();a.set("12 x 4");idle(280);
        assertNull(a.context.file);
        assertEquals(0,a.getWindow().getAttributes().flags&WindowManager.LayoutParams.FLAG_SECURE);
        assertEquals("48",a.context.selected.name);
    }
    @Test @Config(qualifiers="w1120dp-h680dp-land-mdpi")
    public void light()throws Exception{start(3);fixtures();render("light",true);}
    @Test @Config(qualifiers="w390dp-h844dp-port-mdpi")
    public void phone()throws Exception{start(2);fixtures();render("phone",false);a.set("100 EUR to DKK");render("phone-search",false);}
    @Test @Config(qualifiers="w1280dp-h800dp-land-mdpi")
    public void black()throws Exception{start(2);fixtures();render("black",true);}
    @Test @Config(qualifiers="w930dp-h540dp-land-mdpi")
    public void narrow()throws Exception{start(0);fixtures();render("narrow",false);}
}

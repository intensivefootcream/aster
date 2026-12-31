package io.github.intensivefootcream.aster;

import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.provider.CalendarContract.Attendees;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import java.util.*;
import static android.view.ViewGroup.LayoutParams.*;
import static android.view.KeyEvent.*;
import static android.view.WindowManager.LayoutParams.FLAG_SECURE;

/** A companion to the result list. It never owns the search field or changes its Enter action. */
final class ContextPane {
    final Palette a;
    final FrameLayout root;
    final ScrollView scroll;
    final LinearLayout day,detail;
    final int homeIndex;
    boolean active,home,protectedFile;
    Palette.Row selected;
    Preview file;
    int serial;
    Runnable pending;
    ContextPane(Palette palette){
        a=palette;
        homeIndex=a.panel.indexOfChild(a.horizon);
        root=new FrameLayout(a);
        root.setBackground(a.bg(a.base,23,a.edge));root.setClipToOutline(true);
        root.setVisibility(View.GONE);
        a.host.addView(root);
        scroll=new ScrollView(a);Ui.scroll(a,scroll);
        day=a.bar(true);day.setGravity(Gravity.TOP);day.setPadding(0,a.dp(5),0,a.dp(15));
        detail=a.bar(true);detail.setGravity(Gravity.TOP);
        int p=a.dp(24);detail.setPadding(p,p,p,p);
        root.addView(scroll,MATCH_PARENT,MATCH_PARENT);
    }
    void arrange(){
        boolean wide=a.windowWidth>=a.dp(1024)&&a.maxHeight>=440&&a.getResources().getConfiguration().fontScale<=1.35f;
        boolean next=wide && a.inline==null && a.preview==null && !a.prefs.getBoolean("minimalHome",false)
            && a.prefs.getBoolean("contextPane",true);
        boolean today=next&&a.filter==0&&a.raw().isEmpty();
        if(today!=home){
            home=today;
            for(View v:new View[]{a.horizon,a.sky})((ViewGroup)v.getParent()).removeView(v);
            if(home){
                day.addView(a.horizon);day.addView(a.sky);
            }else{
                a.panel.addView(a.horizon,homeIndex);a.panel.addView(a.sky,homeIndex+1);
            }
        }
        active=next;
        root.setVisibility(active?View.VISIBLE:View.GONE);
        if(!active||home){
            stop();
            if(home)show(day);
        }
        if(!active&&a.preview==null&&a.panel.getLayoutParams().width!=MATCH_PARENT)
            a.panel.setLayoutParams(new FrameLayout.LayoutParams(MATCH_PARENT,MATCH_PARENT));
    }
    void fit(WindowManager.LayoutParams params,int contentHeight){
        int space=a.windowWidth-a.dp(36),gap=a.dp(12);
        int left=a.panelWidth,right=Math.min(a.dp(438),space-left-gap);
        FrameLayout.LayoutParams main=(FrameLayout.LayoutParams)a.panel.getLayoutParams();
        if(main.width!=left||main.gravity!=Gravity.LEFT){
            main.width=left;main.gravity=Gravity.LEFT;a.panel.setLayoutParams(main);
        }
        FrameLayout.LayoutParams side=(FrameLayout.LayoutParams)root.getLayoutParams();
        if(side.width!=right||side.leftMargin!=left+gap){
            side.width=right;side.leftMargin=left+gap;side.gravity=Gravity.LEFT;root.setLayoutParams(side);
        }
        int width=left+gap+right,height=Math.min(a.dp(Math.min(574,a.maxHeight)),Math.max(contentHeight,a.dp(404)));
        if(!a.rows.isEmpty()&&a.rows.get(a.focus).doc!=null)height=a.dp(Math.min(574,a.maxHeight));
        if(params.width!=width||params.height!=height||params.x!=0){
            params.width=width;params.height=height;params.x=0;a.getWindow().setAttributes(params);
        }
    }
    void stop(){
        serial++;selected=null;
        if(pending!=null){a.ui.removeCallbacks(pending);pending=null;}
        if(file!=null){file.cancel();root.removeView(file.pane);file=null;}
        if(protectedFile&&a.preview==null)a.getWindow().clearFlags(FLAG_SECURE);
        protectedFile=false;
    }
    void show(LinearLayout view){
        scroll.setVisibility(View.VISIBLE);
        if(view.getParent()!=scroll){
            scroll.removeAllViews();scroll.addView(view,MATCH_PARENT,WRAP_CONTENT);
        }
        scroll.scrollTo(0,0);
    }
    void follow(){
        if(!active)return;
        if(home){
            while(day.getChildCount()>2)day.removeViewAt(2);
            if(a.sky.getVisibility()!=View.VISIBLE||a.weatherPanel.forecast().first()==null){
                LinearLayout shortcuts=a.bar(true);
                int p=a.dp(22);shortcuts.setPadding(p,p,p,p);
                TextView hint=a.label("QUICK START",12,a.muted,true);hint.setLetterSpacing(.1f);shortcuts.addView(hint);
                a.gap(shortcuts,10);
                for(String[] pair:new String[][]{{"t","New task"},{"n","New note"},{"ai","Ask AI"},{"f","Find a file"},{"tr","Translate"}}){
                    String key=pair[0];TextView v=a.label(pair[1]+"     ·     "+key,15,a.accent,true);
                    v.setMinHeight(a.dp(48));a.click(v,pair[1],()->{if(key.equals("ai"))a.chat.open("",false);else a.set(key+" ");});
                    shortcuts.addView(v);shortcuts.addView(Ui.rule(a),MATCH_PARENT,1);
                }
                day.addView(shortcuts);
            }
            return;
        }
        Palette.Row r=a.rows.isEmpty()?null:a.rows.get(a.focus);
        if(selected==r&&r!=null)return;
        stop();selected=r;show(detail);detail.removeAllViews();
        if(r==null){text("No selection",18,a.muted,true);return;}
        int token=serial;
        if(r.doc!=null){
            heading("File");text(r.name,21,a.fg,true);body(Preview.details(r.doc));
            pending=()->{
                if(token!=serial||a.isFinishing()||a.isDestroyed())return;
                file=new Preview(a,r.doc);
                if(a.prefs.getBoolean("protectPreview",true)){protectedFile=true;a.getWindow().addFlags(FLAG_SECURE);}
                scroll.setVisibility(View.GONE);root.addView(file.pane,MATCH_PARENT,MATCH_PARENT);file.content();
            };
            a.ui.postDelayed(pending,210);return;
        }
        if(r.info!=null){
            String pkg=r.info.activityInfo.packageName;
            ImageView icon=new ImageView(a);icon.setImageDrawable(r.info.loadIcon(a.getPackageManager()));
            detail.addView(icon,a.lp(60,60,0));a.gap(detail,18);
            text(r.name,25,a.fg,true);body(pkg);
            String alias=a.prefs.getString("alias:"+r.id,"");
            if(!alias.isEmpty())body("Alias   "+alias);
            button("Open",r.run,true);
            button(a.pinned.contains(r.id)?"Unpin   ·   Ctrl P":"Pin to top   ·   Ctrl P",()->a.pinRow(r),false);
            button("App info",()->a.systemPage(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+pkg))),false);
        }else if(r.entry!=null){
            Book.Item b=r.entry;
            heading(b.task?(b.done?"Completed":"Task"):"Note");
            text(b.title.isEmpty()?r.name:b.title,23,a.fg,true);
            if(!b.date.isEmpty())body("Due   "+b.date);
            if(b.alarm>0)body("Reminder   "+Reminders.when(b.alarm));
            if(!b.body.isEmpty())body(b.body);
            button("Edit   ·   F2",r.run,true);
            if(b.task)button(b.done?"Reopen":"Complete",()->a.organizer.toggle(b),false);
            else button("Copy note",()->a.copy(b.plain()),false);
        }else if(r.event!=null){
            Day.Slot e=r.event;
            heading("Calendar");text(e.title,23,a.fg,true);
            body(Day.DATE.format(e.first())+"   ·   "+e.range());
            if(!e.place.isEmpty())body(e.place);
            body(e.source+"   ·   "+(e.busy?"Busy":"Free"));
            TextView guests=text("",14,a.muted,false);guests.setVisibility(View.GONE);
            pending=()->a.pool.execute(()->attendees(e,token,guests));a.ui.postDelayed(pending,240);
            button("Event details",r.run,true);
            button("New task",()->a.organizer.edit(null,Book.Item.fresh(true,e.title)),false);
        }else if(r.hero){
            heading(r.exchange!=null?"Exchange rate":r.original!=null?"Clean link":r.icon==R.drawable.calc?"Calculation":"Result");
            text(r.name,r.name.length()>32?18:32,a.accent,true);
            body(r.sub);
            if(r.exchange!=null&&a.rates!=null){
                Engine.Conversion c=r.exchange;
                Map<String,Double> values=a.rates.values;
                body("1 "+c.from+"  =  "+rate(values.get(c.to)/values.get(c.from))+" "+c.to);
                body("1 "+c.to+"  =  "+rate(values.get(c.from)/values.get(c.to))+" "+c.from);
                button("Copy amount",()->a.copy(r.name.split(" ")[0]),false);
            }
            if(r.original!=null&&!r.original.equals(r.name)){
                Uri before=Uri.parse(r.original),after=Uri.parse(r.name);
                Set<String> removed=new LinkedHashSet<>(before.getQueryParameterNames());
                removed.removeAll(after.getQueryParameterNames());
                if(!removed.isEmpty())body("Removed   "+String.join(", ",removed));
                if(!Objects.equals(before.getHost(),after.getHost()))body("Destination   "+after.getHost());
            }
            button("Copy result",r.run,true);
            if(r.icon==R.drawable.calc)button("Continue calculating",()->a.set("= "+r.name+" "),false);
        }else{
            heading(r.id.startsWith("tool:")?"Tool":"Selection");
            text(r.name,23,a.fg,true);
            if(!r.sub.isEmpty())body(r.sub);
            if(!r.prefix.trim().isEmpty())body("Type   "+r.prefix.trim()+"   then Space");
            if(!"Wait".equals(r.action))button(r.action,r.run,true);
            if(!r.id.isEmpty())button("Actions   ·   Ctrl K",a::actions,false);
        }
    }
    void attendees(Day.Slot e,int token,TextView target){
        LinkedHashSet<String> names=new LinkedHashSet<>();
        try(Cursor c=Attendees.query(a.getContentResolver(),e.id,new String[]{Attendees.ATTENDEE_NAME})){
            while(c!=null&&names.size()<6&&c.moveToNext()){
                String name=Day.clean(c.getString(0),64);
                if(!name.isEmpty())names.add(name);
            }
        }catch(RuntimeException ignored){return;}
        if(!names.isEmpty())a.post(()->{if(token==serial&&a.agenda.enabled()){
            target.setText("Guests   "+String.join(", ",names));target.setVisibility(View.VISIBLE);
        }});
    }
    String rate(double n){return java.math.BigDecimal.valueOf(n).round(new java.math.MathContext(6)).stripTrailingZeros().toPlainString();}
    void heading(String s){
        TextView v=text(s.toUpperCase(Locale.ROOT),12,a.color(1),true);
        v.setLetterSpacing(.1f);v.setAccessibilityHeading(true);a.gap(detail,8);
    }
    void body(String s){text(s,15,a.muted,false);}
    TextView text(String s,int size,int color,boolean bold){
        TextView v=a.label(s,size,color,bold);v.setSingleLine(false);v.setMaxLines(14);v.setLineSpacing(a.dp(3),1f);
        detail.addView(v,a.lp(MATCH_PARENT,WRAP_CONTENT,0));a.gap(detail,12);return v;
    }
    void button(String label,Runnable job,boolean primary){
        TextView v=a.label(label,15,primary?(a.dark?0xff211934:Color.WHITE):a.accent,true);
        v.setGravity(Gravity.CENTER);v.setBackground(a.bg(primary?a.accent:a.tint(a.accent,24),13,0));
        a.click(v,label,job);detail.addView(v,a.lp(MATCH_PARENT,48,0));a.gap(detail,9);
    }
    boolean keys(View current,int key,KeyEvent e){
        if(!active||!e.hasNoModifiers())return false;
        if(!home&&Keys.page(key)){
            ScrollView s=file==null?scroll:file.scroll;
            if(s.canScrollVertically(key==KEYCODE_PAGE_UP?-1:1)){
                s.smoothScrollBy(0,(key==KEYCODE_PAGE_UP?-1:1)*s.getHeight()*4/5);return true;
            }
        }
        if(root.hasFocus()&&key==KEYCODE_DPAD_LEFT&&!a.home.active()){Keys.focus(a.query);return true;}
        if(a.query.hasFocus()&&key==KEYCODE_DPAD_RIGHT&&a.query.getSelectionStart()==a.query.length()
                &&a.query.getSelectionEnd()==a.query.length()){
            ArrayList<View> buttons=Keys.order(root);
            if(!buttons.isEmpty()){
                View v=buttons.get(0);v.setFocusableInTouchMode(true);Keys.focus(v);
                if(!v.hasFocus())v.post(()->{if(v.isShown()&&(a.query.hasFocus()||a.host.findFocus()==null))Keys.focus(v);});
                return true;
            }
        }
        return false;
    }
}

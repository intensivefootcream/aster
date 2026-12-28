package io.github.intensivefootcream.aster;

import android.view.View;
import android.view.KeyEvent;
import java.util.ArrayList;
import static android.view.KeyEvent.*;

/** The result list has a virtual selection while search owns text input.
 * The cards above it use real focus. Keep their place when a forecast refreshes. */
final class HomeKeys {
    final Palette a;
    View date,add,brief,weather,usage;
    final ArrayList<View> events=new ArrayList<>(2);
    int eventIndex;
    HomeKeys(Palette a){this.a=a;}
    boolean active(){return a.horizon.hasFocus()||a.sky.hasFocus()||a.meter.hasFocus();}
    View current(){return active()?a.getCurrentFocus():null;}
    String action(){
        View v=current();
        if(v==null)return "";
        return v==date?"Calendar":v==add?"New event":v==brief?"Brief":v==weather?"Weather":v==usage?"Usage":"Details";
    }
    void reset(){date=add=brief=weather=usage=null;events.clear();}
    ArrayList<View> lane(){
        ArrayList<View> cards=new ArrayList<>();
        if(a.horizon.getVisibility()==View.VISIBLE){
            cards.addAll(events);
            if(brief!=null)cards.add(brief);
        }
        if(a.sky.getVisibility()==View.VISIBLE&&weather!=null)cards.add(weather);
        if(a.meter.getVisibility()==View.VISIBLE&&usage!=null)cards.add(usage);
        return cards;
    }
    void bind(String saved){
        for(View v:Keys.order(a.horizon,a.sky,a.meter)){
            v.setOnFocusChangeListener((control,on)->{
                if(on&&events.contains(control))eventIndex=events.indexOf(control);
                a.footer();a.adapter.notifyDataSetChanged();
            });
            if(saved!=null&&saved.equals(v.getTag()))Keys.focus(v);
        }
        if(saved!=null&&!active())Keys.focus(a.query);
    }
    boolean move(View v,int k,KeyEvent e){
        boolean vertical=Keys.vertical(k);
        if(!e.hasNoModifiers()||a.preview!=null||a.filter!=0||!a.raw().isEmpty()||
           (!vertical&&k!=KEYCODE_DPAD_LEFT&&k!=KEYCODE_DPAD_RIGHT))return false;
        boolean search=v==null||v==a.query||v==a.list;
        if(search&&!vertical||!search&&!active())return false;
        ArrayList<View> cards=lane();
        if(cards.isEmpty())return false;
        int n=cards.size(),delta=k==KEYCODE_DPAD_UP?-1:1;
        if(search){
            int next=a.focus+delta;
            if(next>=0&&next<a.rows.size())return false;
            Keys.focus(cards.get(delta<0?n-1:0));return true;
        }
        boolean side=v==date||v==add;
        int row=Math.min(eventIndex,events.size()-1);
        if(!vertical){
            if(events.contains(v))Keys.focus(k==KEYCODE_DPAD_LEFT?date:add);
            else if(side&&row>=0)Keys.focus(events.get(row));
            return true;
        }
        int next=(side?row:cards.indexOf(v))+delta;
        if(next>=0&&next<n)Keys.focus(cards.get(next));
        else if(a.rows.isEmpty())Keys.focus(a.query);
        else{Keys.focus(a.query);a.selectRow(delta>0?0:a.rows.size()-1);}
        return true;
    }
}

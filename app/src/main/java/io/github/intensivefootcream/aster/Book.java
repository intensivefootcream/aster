package io.github.intensivefootcream.aster;

import android.content.*;
import java.util.*;
import java.time.LocalDate;
import org.json.*;

/** Encrypted, version-checked local snapshots. Remote lists stay separate and in memory. */
final class Book {
    static final class Item {
        final String id,title,body,date;
        final boolean task,done;
        final int source;
        final long alarm;
        Item(String id,String t,String b,String date,boolean task,boolean done,int source){
            this(id,t,b,date,task,done,source,0);
        }
        Item(String id,String t,String b,String date,boolean task,boolean done,int source,long when){
            alarm=task&&!done&&source==0?when:0;
            this.id=id;title=t;body=b;this.date=date;this.task=task;this.done=done;this.source=source;
        }
        static Item fresh(boolean task,String text){
            String[] lines=text.trim().split("\n",2);
            boolean longTitle=lines[0].length()>140;
            return new Item("",longTitle?"":lines[0],longTitle?text:lines.length>1?lines[1]:"","",task,false,0);
        }
        Item values(String title,String body,String due,boolean done){
            return new Item(id,title,body,due,task,done,source,alarm);
        }
        Item remind(long when){return new Item(id,title,body,date,task,done,source,when);}
        Item remote(int provider){return new Item("",title,body,date,true,done,provider);}
        String plain(){return title+(body.isEmpty()?"":"\n"+body)+(date.isEmpty()?"":"\nDue "+date)+(done?"\nCompleted":"");}
        boolean matches(String term){
            return term.isEmpty()||title.toLowerCase(Locale.ROOT).contains(term)||body.toLowerCase(Locale.ROOT).contains(term)||date.contains(term);
        }
        String info(){
            String state=task?(done?"Done":date.isEmpty()?"Open task":(date.compareTo(LocalDate.now().toString())<0?"Overdue · ":"Due ")+date):"Note";
            if(alarm>0)state=Reminders.when(alarm)+"  ·  "+state;
            return state+"  ·  "+CloudTasks.names[source]+(body.isEmpty()?"":"  ·  "+body.replace('\n',' '));
        }
    }
    final SharedPreferences storage;
    static final String AAD="aster.notebook.v1";
    String loaded;
    ArrayList<Item> items=new ArrayList<>();
    boolean failed;
    Book(Context a){storage=a.getSharedPreferences("notebook",0);read();}
    void read(){
        String value=storage.getString("entries","");
        if(value.equals(loaded))return;
        ArrayList<Item> fresh=new ArrayList<>();
        try{
            if(!value.isEmpty()){
                JSONArray list=new JSONArray(Connections.unwrap(value,AAD));
                for(int i=0;i<list.length();i++){
                    JSONArray j=list.getJSONArray(i);
                    fresh.add(new Item(j.getString(0),j.getString(1),j.getString(2),j.getString(3),j.getBoolean(4),j.getBoolean(5),0,j.optLong(6,0)));
                }
            }
            items=fresh;loaded=value;failed=false;
        }catch(Exception e){failed=true;items.clear();}
    }
    boolean change(Item before,List<Item> add)throws Exception{
        synchronized(Book.class){
            if(failed||!storage.getString("entries","").equals(loaded))throw new Exception("Reopen Aster to reload your changes.");
            ArrayList<Item> next=new ArrayList<>(items);
            if(before!=null&&!next.remove(before))throw new Exception("This item changed. Open the latest copy.");
            int pos=0;
            for(Item t:add){
                if(t.source!=0||t.title.trim().isEmpty())throw new Exception("Enter a title.");
                next.add(pos++,new Item(t.id.isEmpty()?UUID.randomUUID().toString():t.id,t.title,t.body,t.date,t.task,t.done,0,t.alarm));
            }
            JSONArray list=new JSONArray();
            for(Item t:next)list.put(new JSONArray().put(t.id).put(t.title).put(t.body).put(t.date).put(t.task).put(t.done).put(t.alarm));
            String data=list.toString();
            if(data.length()>1000000||next.size()>1500)throw new Exception("Storage limit reached. Export older items before adding more.");
            String value=Connections.wrap(data,AAD);
            if(!storage.edit().putString("entries",value).commit())throw new Exception("Couldn’t save. Check device storage.");
            items=next;loaded=value;return true;
        }
    }
}

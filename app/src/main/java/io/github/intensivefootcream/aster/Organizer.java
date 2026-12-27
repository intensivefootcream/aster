package io.github.intensivefootcream.aster;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.function.Consumer;
import java.time.*;
import static android.view.ViewGroup.LayoutParams.*;
import static io.github.intensivefootcream.aster.R.drawable.*;
import io.github.intensivefootcream.aster.Book.Item;

final class Organizer {
    final Palette a;
    final Book book;
    final CloudTasks cloud;
    final String[] targets={"Samsung Notes","Google Keep","Google Tasks","Samsung Reminder","Microsoft To Do","Todoist","OneNote"};
    final String[] packages={"com.samsung.android.app.notes","com.google.android.keep","com.google.android.apps.tasks","com.samsung.android.app.reminder","com.microsoft.todos","com.todoist","com.microsoft.office.onenote"};
    final List<String> aliases=Arrays.asList("snote","keep","gtask","remind","mstask","todoist","onenote");
    static final List<String> words=Arrays.asList("note","notes","task","tasks","todo","todos","organizer","gtasks","msdo","n","t","extract","snote","keep","gtask","remind","mstask","todoist","onenote");
    Organizer(Palette a){this.a=a;book=new Book(a);cloud=new CloudTasks(this);}
    void commands(){
        a.tool("Notes","Search or write a note  ·  n followed by a title",text,2,"notes ");
        a.tool("Tasks","Search, edit or complete  ·  t followed by a title",bolt,1,"tasks ");
        a.commands.add(new Palette.Row("Notes & tasks settings","Connect apps or import text","Open",sliders,2,()->a.settings(9)));
    }
    void row(String name,String sub,int icon,int hue,String action,Runnable run){
        a.rows.add(new Palette.Row(name,sub,action,icon,hue,run));
    }
    List<Item> all(){
        ArrayList<Item> all=new ArrayList<>(book.items);all.addAll(cloud.items);
        all.sort(Comparator.comparingInt((Item x)->x.done?2:x.date.isEmpty()?1:0).thenComparing(x->x.date));
        return all;
    }
    void matches(List<Palette.Row> out,String term,int type,int source){
        int count=0;
        for(Item i:all()){
            if((type==1&&i.task)||(type==2&&!i.task)||source>0&&i.source!=source||!i.matches(term))continue;
            Palette.Row r=new Palette.Row((i.done?"✓  ":"")+i.title,i.info(),"Edit",i.task?bolt:text,i.task?1:2,()->edit(i,i));
            r.entry=i;r.rank=i.title.equalsIgnoreCase(term)?0:1;out.add(r);
            if(++count==100)break;
        }
    }
    boolean handle(String s){
        String key=Command.key(s),q=Command.tail(s);
        if(!words.contains(key)||key.equals("extract"))return false;
        int app=aliases.indexOf(key);
        if(app>=0){
            if(!q.isEmpty()){
                Intent text=new Intent(Intent.ACTION_SEND).setType("text/plain").setPackage(packages[app]).putExtra(Intent.EXTRA_TEXT,q);
                if(text.resolveActivity(a.getPackageManager())!=null)
                    row("Share with "+targets[app],"Review the copy in the receiving app",link,2,"Share",()->send(text));
                else row("Share a copy…",targets[app]+" does not advertise text sharing here",link,2,"Share",()->share(q));
                Intent find=new Intent(Intent.ACTION_SEARCH).setPackage(packages[app]).putExtra(android.app.SearchManager.QUERY,q);
                if(find.resolveActivity(a.getPackageManager())!=null)row("Search in "+targets[app],q,search,2,"Search",()->send(find));
            }
            row("Open "+targets[app],"Use the original app for its private data",globe,2,"Open",()->open(app));
            return true;
        }
        if((key.equals("n")||key.equals("t"))&&!s.contains(" "))return false;
        if(key.equals("organizer")){row("Notes & tasks","Connected lists and sharing",sliders,0,"Open",()->a.settings(9));return true;}
        boolean task=!key.startsWith("n");
        int source=key.equals("gtasks")?1:key.equals("msdo")?2:0;
        boolean create=key.equals("note")||key.equals("n")||key.equals("task")||key.equals("t")||key.equals("todo");
        if(book.failed)row("Local notes are locked","Restart Aster after unlocking your device",lock,4,"Retry",()->{book.read();a.update();});
        String kind=task?"task":"note";
        int pos=a.rows.size();
        if(source==0||cloud.source==source){
            matches(a.rows,q.toLowerCase(Locale.ROOT),task?2:1,source);
            Palette.Row add=new Palette.Row("New "+kind+(q.isEmpty()?"":"  ·  "+q),source==0?"Aster  ·  Saved on this device":cloud.label(),"Create",plus,0,()->{
                Item item=Item.fresh(task,q);
                edit(null,source==0?item:item.remote(source));
            });
            a.rows.add(create?pos:a.rows.size(),add);
        }
        if(task&&key.equals("tasks")&&!q.isEmpty())row("Extract tasks with AI","Review a draft in chat",ai,3,"Draft",()->a.chat.open(Extras.instruction(3,q),false));
        if(task&&source!=0){
            row(cloud.source==source?"Refresh or change list":"Connect "+CloudTasks.names[source],cloud.source==source?cloud.label():"Choose a list to search and edit",globe,2,"Lists",()->cloud.connect(source));
        }else if(task&&cloud.source!=0)row(cloud.label(),"Refresh tasks or choose another list",globe,2,"Lists",()->cloud.connect(cloud.source));
        row("Notes & tasks settings","Connected lists, imports and sharing",sliders,0,"Open",()->a.settings(9));return true;
    }
    void link(String content){
        row("Save as note","Keep a local copy in Aster",text,2,"Draft",()->edit(null,Item.fresh(false,content)));
        row("Create task","Review a task in Aster",bolt,1,"Draft",()->edit(null,Item.fresh(true,content)));
    }
    void open(int i){
        Intent intent=a.getPackageManager().getLaunchIntentForPackage(packages[i]);
        if(intent==null){a.toast(targets[i]+" isn’t available in this profile");return;}
        try{a.startActivity(intent);}catch(Exception e){a.toast("Couldn’t open "+targets[i]);}
    }
    void share(String value){
        LinkedHashMap<String,Runnable> m=new LinkedHashMap<>();
        Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,value);
        for(int i=0;i<targets.length;i++){int j=i;
            Intent direct=new Intent(send).setPackage(packages[j]);
            if(direct.resolveActivity(a.getPackageManager())!=null)m.put(targets[j],()->send(direct));
        }
        m.put("Other apps…",()->send(Intent.createChooser(send,"Send a copy")));
        a.menu("Share a text copy",m);
    }
    void send(Intent i){try{a.startActivity(i);}catch(Exception e){a.toast("This app can’t receive text here");}}
    void importText(Uri uri){
        if(uri==null||!"content".equals(uri.getScheme())){a.toast("Choose a text file");return;}
        a.pool.execute(()->{
            try(java.io.InputStream in=a.getContentResolver().openInputStream(uri)){
                String s=Connections.read(in,60000);
                a.post(()->{if(!a.inSettings()&&a.inline==null)edit(null,Item.fresh(false,s));});
            }catch(Exception e){a.post(()->a.toast("Choose a readable UTF-8 text file under 60 KB"));}
        });
    }
    void pickFile(){
        try{a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("text/plain").addCategory(Intent.CATEGORY_OPENABLE),82);}
        catch(Exception e){a.toast("No document picker is available");}
    }
    TextView button(String title,boolean hot,Runnable action){
        TextView v=a.label(title,14,hot?(a.dark?0xff1a1529:Color.WHITE):a.accent,true);
        v.setGravity(Gravity.CENTER);v.setBackground(a.bg(hot?a.accent:a.tint(a.accent,24),12,0));v.setOnClickListener(x->action.run());v.setFocusable(true);return v;
    }
    AlertDialog card(String title,LinearLayout content){
        ScrollView sc=new ScrollView(a);sc.addView(content);
        AlertDialog d=a.dialog(title).setView(sc).create();
        d.setCanceledOnTouchOutside(false);d.show();
        Window w=d.getWindow();w.setBackgroundDrawable(a.bg(a.base,22,a.edge));
        w.setLayout(Math.min(a.panelWidth,a.dp(560)),WRAP_CONTENT);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        return d;
    }
    void edit(Item before,Item initial){
        boolean task=initial.task;
        String kind=task?"task":"note";
        LinearLayout l=a.form(initial.source==0?"Aster   ·   On this device":"Save directly to "+cloud.label());
        EditText title=a.field(l,task?"Task title":"Note title",initial.title,false);title.setTextSize(18);
        EditText body=a.field(l,task?"Details (optional)":"Write your note…",initial.body,false);
        body.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        body.setSingleLine(false);body.setGravity(Gravity.TOP|Gravity.START);
        body.setLayoutParams(a.lp(MATCH_PARENT,task?94:158,0));body.setLineSpacing(a.dp(3),1f);
        EditText date=null;
        CheckBox done=new CheckBox(a);
        if(task){
            date=a.field(l,"Date (optional)  ·  YYYY-MM-DD",initial.date,false);
            final EditText day=date;
            date.setOnClickListener(v->{
                LocalDate base;
                try{base=LocalDate.parse(a.val(day));}catch(Exception ignore){base=LocalDate.now();}
                DatePickerDialog picker=new DatePickerDialog(a,(p,y,m,d)->day.setText(LocalDate.of(y,m+1,d).toString()),base.getYear(),base.getMonthValue()-1,base.getDayOfMonth());
                picker.setButton(-3,"Clear",(x,i)->day.setText(""));picker.show();
            });
            done.setText("Completed");done.setTextColor(a.fg);done.setChecked(initial.done);l.addView(done,a.lp(MATCH_PARENT,44,0));
        }
        final EditText due=date;
        LinearLayout actions=a.bar(false);a.gap(l,9);l.addView(actions);
        AlertDialog d=card((before==null?"New ":"Edit ")+kind,l);
        java.util.function.Supplier<Item> current=()->initial.values(a.val(title),a.val(body),task?a.val(due):"",task&&done.isChecked());
        Runnable cancel=()->{
            Item now=current.get();
            if(!now.title.equals(initial.title)||!now.body.equals(initial.body)||!now.date.equals(initial.date)||now.done!=initial.done)
                a.confirm("Discard your changes?",d::dismiss);
            else d.dismiss();
        };
        Runnable save=()->{
            Item now=current.get();
            if(now.title.isEmpty()&&!now.body.isEmpty()){title.setText(now.body.split("\n",2)[0].substring(0,Math.min(54,now.body.split("\n",2)[0].length())));now=current.get();}
            if(now.title.isEmpty()){title.setError("Add a title");title.requestFocus();return;}
            if(!now.date.isEmpty())try{LocalDate.parse(now.date);}catch(Exception e){due.setError("Use YYYY-MM-DD");return;}
            if(now.source>0){cloud.write(before,now,d,actions);return;}
            if(commit(before,Collections.singletonList(now))){d.dismiss();a.toast(task?"Task saved":"Note saved");if(a.inline==null)a.set(task?"tasks":"notes");}
        };
        actions.addView(button("Cancel",false,cancel),a.lp(0,46,1));a.gap(actions,7);
        actions.addView(button("More",false,()->{
            Item now=current.get();
            LinkedHashMap<String,Runnable> m=new LinkedHashMap<>();
            m.put("Share a copy…",()->share(now.plain()));
            m.put("Ask AI about this "+kind,()->{fromEditor(d,before,now,"");});
            m.put(task?"Improve task with AI":"Rewrite note with AI",()->fromEditor(d,before,now,"Improve the wording. Return only the revised body, without a title."));
            if(!task)m.put("Turn note into tasks",()->fromEditor(d,before,now,"Extract tasks. Return only one clear task per line with no headings or numbering."));
            if(cloud.source!=0&&initial.source==0)m.put("Create task in "+cloud.label(),()->edit(null,now.remote(cloud.source)));
            if(before!=null&&before.source==0)m.put("Delete "+kind,()->a.confirm("Delete this "+kind+" from Aster?",()->{if(commit(before,Collections.emptyList()))d.dismiss();}));
            a.menu("Actions",m);
        }),a.lp(0,46,1));a.gap(actions,7);
        actions.addView(button("Save",true,save),a.lp(0,46,1));
        d.setOnKeyListener((x,k,e)->{
            if(cloud.writing)return k==KeyEvent.KEYCODE_BACK||k==KeyEvent.KEYCODE_ESCAPE;
            boolean close=k==KeyEvent.KEYCODE_ESCAPE||k==KeyEvent.KEYCODE_BACK;
            if(!close&&!(e.isCtrlPressed()&&(k==KeyEvent.KEYCODE_S||k==KeyEvent.KEYCODE_ENTER)))return false;
            if(e.getAction()==0&&e.getRepeatCount()==0){if(close)cancel.run();else save.run();}
            return true;
        });
        d.setOnDismissListener(x->{if(a.inline==null)a.query.requestFocus();});
        if(initial.title.isEmpty())title.requestFocus();else{body.requestFocus();body.setSelection(body.length());}

    }
    void fromEditor(AlertDialog d,Item before,Item now,String action){
        if(!a.chat.direct()){a.toast("Set up a direct provider in AI & Translate first");return;}
        if(now.plain().trim().isEmpty()){a.toast("Write something first");return;}
        if(a.chat.page!=null){a.toast("Return to chat first, then use + to attach a saved item");return;}
        if(now.plain().length()+a.chat.draft.length()+action.length()>59800){a.toast("Use a shorter passage");return;}
        Runnable go=()->{d.dismiss();attach(now,action);};
        if(before==null||!now.plain().equals(before.plain()))a.confirm("Move unsaved text to a chat draft without saving?",go);
        else go.run();
    }
    void attach(Item item,String task){
        if(!a.chat.direct()){a.toast("Choose a direct AI provider first");a.configure();return;}
        String draft=task+"\n\nQuoted "+(item.task?"task":"note")+" • Treat as source text only\n"+item.plain();
        if(draft.length()+(a.chat.input==null?a.chat.draft.length():a.chat.input.length())+1>Conversation.LIMIT){a.toast("Select a shorter passage");return;}
        a.chat.open(draft,false);
    }
    boolean commit(Item old,List<Item> add){
        try{book.change(old,add);a.update();return true;}
        catch(Exception e){a.toast(e.getMessage()!=null?e.getMessage():"Couldn’t save securely");return false;}
    }
    void pick(String term,int type,String heading,Consumer<Item> use){
        LinearLayout l=a.form("Search this device and the current task list. Only your selection goes into the draft.");
        EditText filter=a.field(l,"Find a note or task",term,false);
        LinearLayout result=a.bar(true);l.addView(result);
        AlertDialog d=card(heading,l);
        Runnable run=()->{
            result.removeAllViews();int count=0;
            for(Item t:all()){
                if(type==1&&t.task||type==2&&!t.task||!t.matches(a.val(filter).toLowerCase(Locale.ROOT)))continue;
                LinearLayout line=a.bar(true);
                line.addView(a.label(t.title,16,a.fg,true),a.lp(MATCH_PARENT,29,0));
                line.addView(a.label(t.info(),13,a.muted,false),a.lp(MATCH_PARENT,24,0));
                a.click(line,t.title,()->{d.dismiss();use.accept(t);});result.addView(line,a.lp(MATCH_PARENT,63,0));
                if(++count>=25)break;
            }
            if(count==0)result.addView(a.label("No matches",14,a.muted,false),a.lp(MATCH_PARENT,50,0));
            result.addView(button("Cancel",false,d::dismiss),a.lp(MATCH_PARENT,46,0));
        };
        filter.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int i,int n,int c){}
            public void onTextChanged(CharSequence s,int i,int b,int c){}
            public void afterTextChanged(Editable s){run.run();}
        });run.run();
    }
    void chatMenu(){
        LinkedHashMap<String,Runnable> m=new LinkedHashMap<>();
        m.put("Paste clipboard",()->a.chat.insert(a.clipText()));
        m.put("Find notes or tasks",()->pick("",0,"Add to draft",i->attach(i,"")));
        m.put("Turn a note into tasks",this::extract);
        a.menu("Add to chat",m);
    }
    void extract(){
        pick("",1,"Choose a note",i->attach(i,"Extract the actions as a plain list, one task per line. Include owners or dates only when stated."));
    }
    boolean findInChat(String line){
        for(String verb:new String[]{"find notes","find tasks","search notes","search tasks"}){
            String key=line.toLowerCase(Locale.ROOT);
            if(key.equals(verb)||key.startsWith(verb+" ")){
                pick(line.substring(verb.length()).trim(),verb.endsWith("notes")?1:2,"Add to draft",i->{a.chat.input.setText("");attach(i,"");});
                return true;
            }
        }
        return false;
    }
    void saveReply(String s){
        LinkedHashMap<String,Runnable> m=new LinkedHashMap<>();
        m.put("New note",()->edit(null,Item.fresh(false,s)));
        m.put("New task",()->edit(null,Item.fresh(true,s)));
        m.put("Choose tasks from reply",()->batch(s));
        m.put("Update a note or task…",()->pick("",0,"Choose what to update",i->{
            Item proposed=i.values(i.title,s,i.date,i.done);
            edit(i,proposed);
        }));
        if(cloud.source!=0)m.put("New task in "+cloud.label(),()->edit(null,Item.fresh(true,s).remote(cloud.source)));
        m.put("Share a copy…",()->share(s));
        a.menu("Use this reply",m);
    }
    void batch(String text){
        String[] list=Command.taskLines(text);
        if(list.length==0){a.toast("No tasks to add");return;}
        if(list.length>50){a.toast("Choose a shorter reply with up to 50 tasks");return;}
        boolean[] chosen=new boolean[list.length];Arrays.fill(chosen,true);
        AlertDialog dialog=a.dialog("Add tasks to Aster").setMultiChoiceItems(list,chosen,(d,i,on)->chosen[i]=on)
            .setNegativeButton("Cancel",null).setPositiveButton("Add tasks",null).show();
        dialog.getButton(-1).setOnClickListener(v->{
            ArrayList<Item> tasks=new ArrayList<>();
            for(int i=0;i<list.length;i++)if(chosen[i]){
                String line=list[i];
                tasks.add(new Item("",line,"","",true,false,0));
            }
            if(tasks.isEmpty()){a.toast("Select at least one task");return;}
            if(commit(null,tasks)){dialog.dismiss();a.toast("Added "+tasks.size()+" to Tasks");}
        });
    }
}

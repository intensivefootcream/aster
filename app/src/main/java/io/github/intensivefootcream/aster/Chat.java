package io.github.intensivefootcream.aster;

import android.content.*;
import android.graphics.Color;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import static android.view.ViewGroup.LayoutParams.*;

/** One live conversation. Its view can be detached while the user searches. */
final class Chat {
    final Palette a;
    final Conversation history=new Conversation();
    Inline page;
    LinearLayout thread;
    ScrollView scroll;
    EditText input;
    TextView send,stream,hint;
    String draft="",pending="",partial="",error="";
    Dialogue active;
    interface Transport { String reply(Dialogue d) throws Exception; }
    Transport transport;
    Chat(Palette a){
        this.a=a;
        transport=d->d.account.isEmpty()?Connections.ask(d):ChatPlan.ask(a.prefs,d);
    }
    boolean direct(){return ChatPlan.active(a)||a.prefs.contains("url");}
    boolean web(){return a.prefs.contains("webProvider");}
    boolean used(){return active!=null||!history.turns.isEmpty()||!draft.isEmpty()||!pending.isEmpty();}
    String name(){return active!=null?"AI is replying…":used()?"Resume chat":"Ask AI";}
    void open(String text,boolean submit){
        if(a.preview!=null)a.preview.close();
        if(web()){
            int pos=a.prefs.getInt("webProvider",-1);
            if(pos<0||pos>=Providers.sites.length)return;
            if(!text.isEmpty()){
                a.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("AI prompt",text));
                a.toast("Copied. Paste into "+Providers.names[pos]+".");
            }
            new Inline(a,Providers.names[pos]).site(Providers.sites[pos],Providers.names[pos]);
            return;
        }
        if(!direct()){
            if(!text.isEmpty())a.set("ai "+text);
            a.configure();return;
        }
        if(text.isEmpty()&&a.raw().trim().equalsIgnoreCase("ai"))a.set("");
        if(page==null)mount();
        if(!text.isEmpty()){
            if(submit&&active==null){
                // A sent palette command must not be sent again when returning with Esc.
                a.set("");input.requestFocus();start(text);
            }else{
                insert(text);if(active!=null)a.toast("Draft added. Send when the reply is ready.");
            }
        }
        focus();
    }
    void focus(){
        if(input==null)return;
        input.requestFocus();
        if(a.query.getShowSoftInputOnFocus()){
            EditText field=input;
            field.post(()->{if(field==input)a.getSystemService(InputMethodManager.class).showSoftInput(field,InputMethodManager.SHOW_IMPLICIT);});
        }
    }
    void insert(String s){
        if(s==null||s.trim().isEmpty())return;
        if(input.length()+s.length()+(input.length()==0?0:1)>Conversation.LIMIT){a.toast("Use a shorter message");return;}
        if(input.length()>0)input.append("\n");
        input.append(s);input.setSelection(input.length());focus();
    }
    void detach(){
        if(input!=null)draft=input.getText().toString();
        page=null;input=null;thread=null;scroll=null;send=null;stream=null;hint=null;
    }
    void reset(){
        Dialogue old=active;active=null;if(old!=null)old.stop();
        history.clear();pending=partial=error=draft="";
        if(input!=null){input.setText("");render();focus();}
    }
    void newChat(){
        if(!used()&&input.length()==0){focus();return;}
        a.confirm("Clear this conversation and start a new chat?",()->{reset();a.update();});
    }
    void mount(){
        page=new Inline(a,Providers.description(a));
        page.bar.addView(page.button("New chat",this::newChat));
        LinearLayout box=a.bar(true);
        page.body.addView(box,MATCH_PARENT,MATCH_PARENT);
        scroll=new ScrollView(a);Ui.scroll(a,scroll);
        thread=a.bar(true);thread.setGravity(Gravity.TOP);
        thread.setPadding(a.dp(19),a.dp(17),a.dp(19),a.dp(14));
        scroll.addView(thread);box.addView(scroll,a.lp(MATCH_PARENT,0,1));

        LinearLayout composer=a.bar(false);
        composer.setPadding(a.dp(5),a.dp(6),a.dp(7),a.dp(6));
        composer.setBackground(a.bg(a.shade,17,a.tint(a.accent,104)));
        LinearLayout.LayoutParams cp=a.lp(MATCH_PARENT,WRAP_CONTENT,0);
        cp.setMargins(a.dp(16),a.dp(8),a.dp(16),a.dp(a.maxHeight<280?14:3));
        box.addView(composer,cp);
        ImageView paste=a.glyph(R.drawable.plus,a.accent,10);
        a.click(paste,"Add a note, task or clipboard text",a.organizer::chatMenu);
        composer.addView(paste,a.lp(40,44,0));
        input=new EditText(a);
        Ui.cursor(a,input);input.setContentDescription("Message");
        input.setOnFocusChangeListener((v,focused)->composer.setBackground(a.bg(a.shade,17,focused?a.accent:a.edge)));
        input.setBackground(null);input.setTextSize(16);input.setTextColor(a.fg);input.setHintTextColor(a.muted);
        input.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_MULTI_LINE|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING|EditorInfo.IME_ACTION_SEND);
        input.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        input.setSaveEnabled(false);input.setSingleLine(false);input.setMaxLines(a.maxHeight<350?2:5);
        input.setMinHeight(a.dp(44));input.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
        input.setPadding(a.dp(6),a.dp(7),a.dp(10),a.dp(7));
        input.setText(draft);input.setSelection(input.length());
        input.setOnKeyListener((v,k,e)->handleEnter(k,e));
        input.setOnEditorActionListener((v,id,e)->{
            if(id==EditorInfo.IME_ACTION_SEND){submit();return true;}return false;
        });
        composer.addView(input,a.lp(0,WRAP_CONTENT,1));
        send=page.button("Send",()->{if(active==null)submit();else stop();});
        send.setPadding(0,0,0,0);composer.addView(send,a.lp(70,44,0));
        hint=a.label("",12,a.muted,false);hint.setGravity(Gravity.CENTER);
        box.addView(hint,a.lp(MATCH_PARENT,a.maxHeight<280?0:37,0));
        render();
    }
    TextView text(String s,int size,int ink,boolean bold){
        TextView v=a.label(s,size,ink,bold);v.setSingleLine(false);v.setEllipsize(null);
        v.setMaxLines(Integer.MAX_VALUE);v.setLineSpacing(a.dp(3),1f);return v;
    }
    void welcome(){
        a.gap(thread,a.maxHeight<460?0:12);
        if(a.maxHeight>435){thread.addView(a.glyph(R.drawable.aster,0,0),a.lp(44,44,0));a.gap(thread,13);}
        thread.addView(text("What are you working on?",22,a.fg,true));a.gap(thread,6);
        thread.addView(text("Recent messages go to "+Providers.label(a)+". "+(ChatPlan.active(a)?"Your plan limits apply.":"API charges may apply."),14,a.muted,false));
        a.gap(thread,17);
        starter("Find my way around Aster","Show me three useful Aster commands for my daily work.",R.drawable.bolt,0);
        starter("Improve a draft","Make this clearer while keeping my tone.\n\n",R.drawable.text,1);
        starter("Turn notes into tasks","Extract tasks, owners and deadlines from these notes.\n\n",R.drawable.clock,2);
    }
    void starter(String title,String prompt,int icon,int hue){
        LinearLayout l=a.bar(false);l.setBackground(a.bg(a.tint(a.fg,10),12,a.edge));l.setPadding(a.dp(11),0,a.dp(14),0);
        ImageView mark=a.glyph(icon,a.color(hue),6);mark.setBackground(a.bg(a.tint(a.color(hue),28),10,0));
        l.addView(mark,a.lp(32,32,0));a.gap(l,12);
        l.addView(a.label(title,15,a.fg,true),a.lp(0,48,1));String key=Keycaps.number(hue);l.setTag(Keycaps.TAG,key);l.addView(Ui.key(a,key));
        a.click(l,title,()->{if(icon==R.drawable.clock&&!a.organizer.book.items.isEmpty()&&a.organizer.book.items.stream().anyMatch(t->!t.task))a.organizer.extract();else insert(prompt);});thread.addView(l,a.lp(MATCH_PARENT,54,0));a.gap(thread,8);
    }
    void user(String s){
        for(int i=0;i<Extras.keys.length;i++){
            String head=Extras.instruction(i,"");
            if(s.startsWith(head)){s=Extras.titles[i]+"\n"+s.substring(head.length());break;}
        }
        TextView v=text(s,16,a.fg,false);v.setTextIsSelectable(true);
        v.setPadding(a.dp(15),a.dp(10),a.dp(15),a.dp(10));
        v.setBackground(a.bg(a.selected,16,a.tint(a.accent,45)));
        LinearLayout.LayoutParams p=a.lp(WRAP_CONTENT,WRAP_CONTENT,0);
        p.gravity=Gravity.END;p.leftMargin=a.dp(a.narrow?22:52);thread.addView(v,p);a.gap(thread,14);
    }
    int replyIndex;
    TextView reply(String s,boolean live){
        LinearLayout head=a.bar(false);
        if(live){
            ProgressBar indicator=new ProgressBar(a);Ui.loading(a,indicator);head.addView(indicator,a.lp(18,18,0));
        }else head.addView(a.glyph(R.drawable.ai,a.accent,1),a.lp(20,20,0));
        a.gap(head,8);
        head.addView(a.label(Providers.label(a),14,a.accent,true),a.lp(0,38,1));
        if(!live){
            int index=replyIndex--;
            TextView save=page.button("Save",()->a.organizer.saveReply(s));
            save.setContentDescription("Save reply as event, note or tasks");head.addView(save,a.lp(68,42,0));a.gap(head,6);
            TextView copy=page.button("Copy",()->{
                a.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Aster",s));
                if(android.os.Build.VERSION.SDK_INT<33)a.toast("Copied");
            });
            save.setPadding(0,0,0,0);copy.setPadding(0,0,0,0);
            Keycaps.mark(save,index==0?"Ctrl+S":index<=5?Keycaps.number(2*index-2):"Enter",true);
            Keycaps.mark(copy,index==0?"Alt+C":index<=5?Keycaps.number(2*index-1):"Enter",true);
            copy.setContentDescription("Copy reply");head.addView(copy,a.lp(68,42,0));
        }
        thread.addView(head);a.gap(thread,7);
        TextView v=text(s,16,a.fg,false);v.setTextIsSelectable(!live);
        v.setLineSpacing(a.dp(4),1.04f);
        v.setHighlightColor(a.tint(a.accent,67));
        thread.addView(v,a.lp(MATCH_PARENT,WRAP_CONTENT,0));a.gap(thread,18);
        return v;
    }
    void bottom(){
        ScrollView view=scroll;
        view.post(()->{if(view==scroll)view.scrollTo(0,thread.getHeight());});
    }
    void render(){
        if(page==null)return;
        boolean busy=active!=null;
        thread.removeAllViews();stream=null;
        if(history.shortened)thread.addView(text("Only recent messages are kept.",13,a.muted,false));
        replyIndex=history.turns.size()-1;
        for(Conversation.Turn t:history.turns){user(t.user);reply(t.reply,false);}
        if(!pending.isEmpty()){
            user(pending);
            if(busy)stream=reply(partial.isEmpty()?"Thinking…":partial,true);
            else{
                TextView problem=text(error,14,a.color(4),false);
                problem.setBackground(a.bg(a.tint(a.color(4),16),13,a.tint(a.color(4),50)));
                problem.setPadding(a.dp(14),a.dp(12),a.dp(14),a.dp(12));
                problem.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
                thread.addView(problem);a.gap(thread,9);
                LinearLayout actions=a.bar(false);
                actions.addView(page.button("Retry",()->start(pending)));a.gap(actions,7);
                actions.addView(page.button("Edit",()->{String old=pending;pending=error="";insert(old);render();}));a.gap(actions,7);
                actions.addView(page.button("Settings",()->{page.close();a.settings(4);}));
                thread.addView(actions);
            }
        }else if(history.turns.isEmpty())welcome();
        input.setHint(history.turns.isEmpty()&&!busy?"Message "+Providers.label(a):"Ask a follow-up…");
        send.setText(busy?"Stop":"Send");Keycaps.mark(send,busy?"Ctrl+.":"Enter",true);
        send.setBackground(a.bg(busy?a.selected:a.accent,12,0));send.setTextColor(busy?a.accent:a.dark?0xff1a1529:Color.WHITE);
        hint.setText(busy?"Ctrl+. stops the reply   ·   Your draft stays here":a.narrow?"Enter send   ·   Shift+Enter new line":"Enter send    ·    Shift+Enter new line    ·    Ctrl+K add    ·    F1 keys");
        hint.setAutoSizeTextTypeUniformWithConfiguration(10,12,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        if(used())bottom();else scroll.scrollTo(0,0);
    }
    boolean shortcut(int k,KeyEvent e){
        if(Keys.page(k)&&!e.isShiftPressed()){Keys.read(scroll,k);return true;}
        if(k==KeyEvent.KEYCODE_F6){if(input.hasFocus())Keys.step(Keys.order(page.bar),null,false);else focus();return true;}
        if(!Keys.command(e))return false;
        switch(k){
            case KeyEvent.KEYCODE_L:focus();return true;
            case KeyEvent.KEYCODE_K:if(Keys.first(e))a.organizer.chatMenu();return true;
            case KeyEvent.KEYCODE_PERIOD:if(Keys.first(e))stop();return true;
            case KeyEvent.KEYCODE_S:
                if(Keys.first(e)){
                    if(history.turns.isEmpty())a.toast("No finished reply yet");
                    else a.organizer.saveReply(history.turns.get(history.turns.size()-1).reply);
                }return true;
            default:return false;
        }
    }
    boolean handleEnter(int key,KeyEvent e){
        if(key!=KeyEvent.KEYCODE_ENTER&&key!=KeyEvent.KEYCODE_NUMPAD_ENTER)return false;
        if(e.getAction()==KeyEvent.ACTION_DOWN&&e.getRepeatCount()==0){
            if(e.isShiftPressed()){
                int i=Math.max(0,input.getSelectionStart()),j=Math.max(0,input.getSelectionEnd());
                input.getText().replace(Math.min(i,j),Math.max(i,j),"\n");
            }else submit();
        }
        return true;
    }
    void submit(){
        if(active!=null){a.toast("Wait for the reply or press Stop");return;}
        String s=a.val(input);
        if(s.isEmpty()){focus();return;}
        if(s.length()>Conversation.LIMIT){a.toast("Use up to 60,000 characters");return;}
        if(a.organizer.findInChat(s))return;
        input.setText("");draft="";start(s);focus();
    }
    void stop(){
        Dialogue d=active;if(d==null)return;
        active=null;d.stop();partial="";error="Stopped. This exchange won’t be used as context.";render();a.update();
    }
    void progress(String s){
        partial=s;
        if(stream==null)return;
        boolean follow=!scroll.canScrollVertically(1);
        stream.setText(s);if(follow)bottom();
    }
    void start(String prompt){
        if(active!=null||prompt.isEmpty())return;
        if(prompt.length()>Conversation.LIMIT){insert(prompt);a.toast("Use a shorter message");return;}
        String[] outgoing=history.input(prompt);
        if(outgoing.length<2*history.turns.size()+1)a.toast("Only the most recent messages fit in this request");
        partial=error="";pending=prompt;
        Dialogue d=new Dialogue(a.prefs,outgoing,s->a.post(()->{
            if(active!=null&&active.input==outgoing)progress(s);
        }));
        active=d;render();a.update();
        a.pool.execute(()->{
            try{
                if(d.stopped)return;
                String response=transport.reply(d);
                a.post(()->{
                    if(active!=d)return;
                    boolean preserve=scroll!=null&&scroll.canScrollVertically(1);
                    int y=preserve?scroll.getScrollY():0;
                    active=null;history.add(prompt,response);pending=partial="";
                    render();a.update();
                    if(preserve){
                        ScrollView same=scroll;
                        same.post(()->{if(scroll==same)same.scrollTo(0,y);});
                    }
                    if(page==null)a.toast("Reply ready · Ctrl+J to resume");
                });
            }catch(Exception e){
                a.post(()->{
                    if(active!=d)return;
                    active=null;partial="";
                    error=e instanceof ChatPlan.Problem?e.getMessage():e instanceof Connections.HttpFailure?
                        "Provider returned "+e.getMessage()+". Check your model, account and limits.":"Couldn’t get a reply. Check your connection or AI settings.";
                    render();a.update();if(page==null)a.toast("Chat needs attention · Ctrl+J");
                });
            }
        });
    }
}

package io.github.intensivefootcream.aster;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.text.InputType;
import android.graphics.drawable.RippleDrawable;
import android.content.res.ColorStateList;
import android.view.*;
import android.widget.*;
import java.util.*;
import static android.view.ViewGroup.LayoutParams.*;

final class Providers {
    static final String[] names={"ChatGPT","Claude","Gemini","DeepSeek","Mistral"};
    static final String[] sites={"https://chatgpt.com/","https://claude.ai/new","https://gemini.google.com/app","https://chat.deepseek.com/","https://chat.mistral.ai/"};
    static final String[] services={"https://api.openai.com/v1/chat/completions","https://api.anthropic.com/v1/chat/completions",
        "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions","https://api.deepseek.com/chat/completions","https://api.mistral.ai/v1/chat/completions"};
    static final String[] models={"gpt-4.1-mini","claude-haiku-4-5","gemini-flash-latest","deepseek-flash","mistral-small-latest"};
    static final String[] keys={"https://platform.openai.com/api-keys","https://platform.claude.com/settings/keys","https://aistudio.google.com/apikey","https://platform.deepseek.com/api_keys","https://console.mistral.ai/api-keys/"};
    static int selected(Palette a){
        if(ChatPlan.active(a))return 0;
        if(a.prefs.contains("webProvider"))return a.prefs.getInt("webProvider",0);
        return Arrays.asList(services).indexOf(a.prefs.getString("url",""));
    }
    static String label(Palette a){
        int i=selected(a);
        return i>=0?names[i]:a.prefs.contains("url")?"Custom AI":"Choose a provider";
    }
    static String description(Palette a){
        if(ChatPlan.active(a))return "ChatGPT plan  ·  "+a.prefs.getString("model","");
        if(a.prefs.contains("webProvider"))return label(a)+"  ·  Web panel";
        if(a.prefs.contains("url"))return label(a)+"  ·  "+a.prefs.getString("model","");
        return "Choose ChatGPT, Claude, Gemini, DeepSeek or Mistral.";
    }
    static void choose(Palette a){
        LinearLayout l=a.form("Choose a provider. Use your ChatGPT plan or a personal API key for direct answers. Web panels stay in Aster and may require pasting.");
        ScrollView scroll=new ScrollView(a);scroll.addView(l);
        AlertDialog.Builder b=a.dialog("AI provider").setView(scroll).setNegativeButton("Cancel",null);
        if(ChatPlan.active(a))b.setNeutralButton("Accounts",(d,i)->ChatPlan.choose(a));
        else if(a.prefs.contains("url")||a.prefs.contains("webProvider"))b.setNeutralButton("Disconnect",(d,i)->clear(a));
        AlertDialog dialog=b.create();
        for(int i=0;i<=names.length;i++){
            int pos=i;boolean custom=i==names.length;
            String name=custom?"Custom connection":names[i];
            int ink=a.color(new int[]{1,4,0,2,3,5}[pos]);
            LinearLayout row=a.bar(false);row.setPadding(a.dp(11),a.dp(7),a.dp(11),a.dp(7));
            boolean current=custom?selected(a)<0&&a.prefs.contains("url"):selected(a)==i;
            row.setBackground(a.bg(current?a.selected:a.tint(a.fg,10),13,current?a.accent:a.edge));
            TextView mark=a.label(custom?"…":name.substring(0,1),16,ink,true);mark.setGravity(Gravity.CENTER);
            mark.setBackground(a.bg(a.tint(ink,35),10,0));row.addView(mark,a.lp(34,34,0));a.gap(row,11);
            row.addView(a.label(name,16,a.fg,true),a.lp(0,40,1));row.addView(a.label(current?"Selected":"›",14,a.muted,false));
            row.setForeground(new RippleDrawable(ColorStateList.valueOf(a.tint(a.accent,50)),null,a.bg(Color.WHITE,13,0)));
            row.setFocusable(true);row.setOnClickListener(v->{dialog.dismiss();if(custom)a.customProvider();else mode(a,pos);});
            l.addView(row,a.lp(MATCH_PARENT,WRAP_CONTENT,0));a.gap(l,6);
        }
        dialog.show();
        dialog.getWindow().setBackgroundDrawable(a.bg(a.base,21,a.edge));
        dialog.getButton(-2).setTextColor(a.accent);
    }
    static void clear(Palette a){
        a.prefs.edit().remove("plan").remove("url").remove("model").remove("key").remove("webProvider").apply();
        a.answer="";a.update();a.redraw();
    }
    static void mode(Palette a,int i){
        LinearLayout l=a.form(i==0?"Direct replies use your eligible ChatGPT plan. No API key needed. The first approval uses your browser.":"A personal API key gives you answers directly inside Aster. Provider charges may apply.");
        AlertDialog d=a.dialog(names[i]).setView(l).setNegativeButton("Cancel",null).create();
        if(i==0)option(a,l,d,"Continue with ChatGPT",()->{
            if(a.prefs.getStringSet("planAccounts",Collections.emptySet()).isEmpty())ChatPlan.login(a,"");else ChatPlan.choose(a);
        });
        option(a,l,d,"Use an API key",()->api(a,i));
        option(a,l,d,"Use web panel in Aster",()->{
            a.prefs.edit().remove("plan").remove("url").remove("model").remove("key").putInt("webProvider",i).apply();
            a.answer="";a.update();a.redraw();a.toast(names[i]+" selected");
        });
        TextView tip=a.label("Web panels need a manual paste. Some services block embedded sign-in. Switching providers replaces the current API key.",13,a.muted,false);
        tip.setSingleLine(false);tip.setEllipsize(null);l.addView(tip);
        d.show();d.getWindow().setBackgroundDrawable(a.bg(a.base,20,a.edge));
    }
    static void option(Palette a,LinearLayout l,AlertDialog d,String name,Runnable action){
        TextView t=a.label(name,15,a.fg,true);t.setGravity(Gravity.CENTER);
        t.setBackground(a.bg(a.selected,12,a.edge));t.setFocusable(true);t.setOnClickListener(v->{d.dismiss();action.run();});l.addView(t,a.lp(MATCH_PARENT,50,0));a.gap(l,9);
    }
    static void api(Palette a,int i){
        boolean existing=services[i].equals(a.prefs.getString("url",""));
        LinearLayout l=a.form("Paste your "+(i==0?"OpenAI":names[i])+" API key. The address and a suggested model are filled in for you. You can change the model if needed.");
        EditText token=a.field(l,existing?"Blank keeps the saved key":"API key","",true);
        TextView get=a.label("Get an API key  ↗",14,a.accent,true);get.setOnClickListener(v->a.systemPage(new Intent(Intent.ACTION_VIEW,Uri.parse(keys[i]))));
        l.addView(get,a.lp(MATCH_PARENT,44,0));l.addView(a.label("Model",13,a.muted,true));
        EditText model=a.field(l,"Model",existing?a.prefs.getString("model",models[i]):models[i],false);
        AlertDialog d=a.editor(names[i]+" in Aster",l,false);
        d.getButton(-1).setOnClickListener(v->{
            String key=a.val(token),name=a.val(model);
            if(key.isEmpty()&&(!existing||a.prefs.getString("key","").isEmpty())){token.setError("Enter your API key");return;}
            if(name.isEmpty()){model.setError("Choose a model");return;}
            try{
                String blob=key.isEmpty()?a.prefs.getString("key",""):Connections.wrap(key,services[i]);
                a.prefs.edit().remove("plan").remove("webProvider").putString("url",services[i]).putString("model",name).putString("key",blob).apply();
                a.answer="";d.dismiss();a.update();a.redraw();a.toast(names[i]+" saved");
            }catch(Exception e){a.toast("Could not save your key securely");}
        });
    }
    static void review(Palette a,String prompt){
        if(!ChatPlan.active(a)&&!a.prefs.contains("webProvider")&&!a.prefs.contains("url")){
            a.set("ai "+prompt);choose(a);return;
        }
        new Inline(a,description(a)).review(prompt);
    }
}

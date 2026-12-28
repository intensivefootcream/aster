package io.github.intensivefootcream.aster;

import android.app.assist.AssistStructure;
import android.content.*;
import android.os.*;
import android.service.voice.*;
import android.view.View;

/** Android binds this component only as the selected assistant. No hotword,
 * screenshot, input automation, accessibility service or polling. */
public final class UsageAssist extends VoiceInteractionService {
    static final String ENABLED="usageAssist";
    static boolean enabled(Context context){
        return context.getSharedPreferences("aster",0).getBoolean(ENABLED,false);
    }
    static void policy(Context c){
        if(live!=null)try{live.setDisabledShowContext(VoiceInteractionSession.SHOW_WITH_SCREENSHOT|
            (enabled(c)?0:VoiceInteractionSession.SHOW_WITH_ASSIST));}catch(RuntimeException ignored){}
    }
    static UsageAssist live;
    public void onReady(){super.onReady();live=this;policy(this);}
    public void onShutdown(){live=null;super.onShutdown();}
    public static final class Sessions extends VoiceInteractionSessionService {
        public VoiceInteractionSession onNewSession(Bundle args){return new Session(this);}
    }
    static int browser(String pkg,String url){
        if(!"com.android.chrome".equals(pkg)&&!"com.sec.android.app.sbrowser".equals(pkg))return -1;
        return UsageDashboard.provider(url);
    }
    static final class Session extends VoiceInteractionSession {
        Session(Context c){super(c);}
        public void onPrepareShow(Bundle args,int flags){
            super.onPrepareShow(args,flags);setUiEnabled(false);
        }
        public void onShow(Bundle args,int flags){
            super.onShow(args,flags);
            Intent i=new Intent(getContext(),Palette.class).setAction(Intent.ACTION_ASSIST);
            try{startAssistantActivity(i);}catch(RuntimeException e){
                try{getContext().startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}catch(RuntimeException ignored){hide();}
            }
        }
        public void onHandleAssist(AssistState state){
            if(!enabled(getContext())||state.getIndex()!=0)return;
            try{
                AssistStructure tree=state.getAssistStructure();
                if(tree==null||tree.getActivityComponent()==null)return;
                String pkg=tree.getActivityComponent().getPackageName();
                int index=Usage.provider(pkg);
                boolean web=index<0;
                if(web){
                    if(!getContext().getSharedPreferences("aster",0).getBoolean("usageBrowser",false))return;
                    android.app.assist.AssistContent content=state.getAssistContent();
                    if(content==null||content.getWebUri()==null)return;
                    index=browser(pkg,content.getWebUri().toString());
                    if(index<0)return;
                }
                for(int i=0;i<Math.min(4,tree.getWindowNodeCount());i++){
                    Collector c=new Collector();c.web=web;
                    c.visit(tree.getWindowNodeAt(i).getRootViewNode(),0);
                    if((web||c.heading)&&!c.editor&&c.data.length()>0&&
                        Usage.save(getContext(),Usage.PACKAGES[index],c.data.toString())){
                        feedback(Usage.NAMES[index]+" usage updated");return;
                    }
                }
                if(web)feedback("Usage labels unavailable. Home unchanged.");
            }catch(RuntimeException ignored){/* A secure or incomplete window supplies no reading. */}
        }
    }
    static void feedback(String msg){
        if(live!=null)android.widget.Toast.makeText(live,msg,android.widget.Toast.LENGTH_SHORT).show();
    }
    // Only keep short, usage-related labels in memory for this invocation.
    static final class Collector {
        int count;boolean heading,editor,web;
        final StringBuilder data=new StringBuilder();
        void visit(AssistStructure.ViewNode n,int depth){
            if(n==null||depth>42||++count>450||n.getVisibility()!=View.VISIBLE||editor)return;
            if(n.getInputType()!=0||n.getClassName()!=null&&n.getClassName().endsWith("EditText")){
                // A browser has an editable address bar even on a read-only page.
                if(!web)editor=true;
                return;
            }
            CharSequence t=n.getText();
            label(t==null||t.length()==0?n.getContentDescription():t);
            for(int i=0;i<n.getChildCount()&&count<450&&!editor;i++)visit(n.getChildAt(i),depth+1);
        }
        void label(CharSequence t){
            if(t==null||t.length()==0||t.length()>260||data.length()>1800)return;
            String s=Allowance.clean(t.toString());
            if(s.matches("(?:plan |your |ai |subscription |account |chatgpt |claude )?usage(?: limits?| & limits| and limits| overview| dashboard)?|plan limits|limits and usage"))heading=true;
            if(s.matches(".*(%|limit|usage|session|reset|refresh|renew|hours?|week|5h|7d|fable|opus|sonnet).*")||
               s.matches("[0-9 :.,apmhd-]+")||s.matches("(mon|tue|wed|thu|fri|sat|sun|jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec).*")||s.matches("(remaining|used|left|available)"))data.append(s).append(' ');
        }
    }
}

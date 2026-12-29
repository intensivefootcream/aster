package io.github.intensivefootcream.aster;

import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Insets;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.webkit.*;
import android.widget.*;
import java.net.URI;
import org.json.*;
import static android.view.KeyEvent.*;
import static android.view.ViewGroup.LayoutParams.*;

/** Foreground account pages. A selection transfer is always an explicit user action. */
class UsageDashboard extends Dialog {
    static final String[] URL={"https://chatgpt.com/settings/usage","https://claude.ai/settings/usage"};
    static final String CODEX="https://chatgpt.com/codex/settings/usage";
    final Palette a;
    final Pane[] panes=new Pane[2];
    LinearLayout root,body;
    TextView both;
    int mode,active;
    boolean closed;
    UsageDashboard(Palette a,int mode){
        super(a,android.R.style.Theme_Material_NoActionBar);this.a=a;this.mode=mode;
    }
    static String host(String url){
        try{
            URI u=new URI(url);
            if("https".equals(u.getScheme())&&u.getRawUserInfo()==null&&u.getPort()==-1&&u.getHost()!=null)return u.getHost();
        }catch(Exception ignored){}
        return "";
    }
    static boolean trusted(int i,String url){
        String h=host(url);
        return i==0?h.equals("chatgpt.com")||h.equals("auth.openai.com")||h.equals("auth0.openai.com"):
            h.equals("claude.ai")||h.equals("auth.claude.com");
    }
    static int provider(String url){
        String h=host(url);
        if(h.isEmpty())return -1;
        URI u=URI.create(url);
        String p=u.getRawPath().replaceFirst("/$","");
        if(h.equals("claude.ai")&&p.equals("/settings/usage"))return 1;
        if(h.equals("chatgpt.com")&&(p.equals("/settings/usage")||p.equals("/codex/settings/usage")||
            p.isEmpty()&&"settings/usage".equalsIgnoreCase(u.getRawFragment())))return 0;
        return -1;
    }
    TextView button(LinearLayout row,String name,String key,Runnable action){
        if(row.getChildCount()>0)a.gap(row,5);
        TextView t=a.organizer.button(name,false,action);t.setPadding(0,0,0,0);
        t.setAutoSizeTextTypeUniformWithConfiguration(9,13,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        t.setTag(Keycaps.TAG,null);Keycaps.mark(t,key,true);row.addView(t,a.lp(0,43,1));return t;
    }
    protected void onCreate(Bundle b){
        super.onCreate(b);
        Window win=getWindow();
        win.addFlags(WindowManager.LayoutParams.FLAG_SECURE|WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        win.setDimAmount(.65f);win.setBackgroundDrawableResource(android.R.color.transparent);
        win.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        a.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(a.query.getWindowToken(),0);
        FrameLayout stage=new FrameLayout(a){
            protected void onMeasure(int ws,int hs){
                int width=MeasureSpec.getSize(ws)-getPaddingLeft()-getPaddingRight();
                int height=MeasureSpec.getSize(hs)-getPaddingTop()-getPaddingBottom();
                ViewGroup.LayoutParams lp=root.getLayoutParams();
                lp.width=Math.max(1,Math.min(width-a.dp(12),a.dp(1230)));
                lp.height=Math.max(1,Math.min(height-a.dp(12),a.dp(960)));
                boolean wide=width>=a.dp(760);
                both.setVisibility(wide?View.VISIBLE:View.GONE);
                if(!wide&&mode==2)display(active,false);
                for(Pane pane:panes)pane.actions.setVisibility(height<a.dp(310)?View.GONE:View.VISIBLE);
                super.onMeasure(ws,hs);
            }
        };
        if(Build.VERSION.SDK_INT>=30){
            win.setDecorFitsSystemWindows(false);
            stage.setOnApplyWindowInsetsListener((v,insets)->{
                Insets bars=insets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                v.setPadding(bars.left,bars.top,bars.right,Math.max(bars.bottom,insets.getInsets(WindowInsets.Type.ime()).bottom));
                return insets;
            });
        }
        root=a.bar(true);root.setBackground(a.bg(a.base,20,a.edge));
        int pad=a.dp(10);root.setPadding(pad,pad,pad,pad);
        stage.addView(root,new FrameLayout.LayoutParams(MATCH_PARENT,MATCH_PARENT,Gravity.CENTER));
        LinearLayout row=a.bar(false);root.addView(row);
        button(row,"ChatGPT","Alt+1",()->display(0,true));
        button(row,"Claude","Alt+2",()->display(1,true));
        both=button(row,"Both","Alt+3",()->display(2,true));
        button(row,"Close","Esc",this::dismiss);
        body=a.bar(false);root.addView(body,a.lp(MATCH_PARENT,0,1));
        for(int i=0;i<2;i++){panes[i]=new Pane(i);body.addView(panes[i].column,a.lp(0,MATCH_PARENT,1));}
        row=a.bar(false);root.addView(row);
        button(row,"Refresh","Ctrl+R",this::refresh);
        button(row,"Link files","Alt+L",()->{dismiss();a.usage.files.menu();});
        button(row,"Home options","Alt+H",()->{dismiss();a.usage.manage();});
        if(mode==2&&a.getResources().getConfiguration().screenWidthDp<760)mode=0;
        display(mode,false);
        setContentView(stage);win.setLayout(MATCH_PARENT,MATCH_PARENT);
    }
    void display(int m,boolean remember){
        if(m==2&&both.getVisibility()==View.GONE)return;
        mode=m;
        if(m!=2)active=m;
        if(remember)a.prefs.edit().putInt("usagePanel",m).apply();
        for(Pane pane:panes){
            boolean show=m==2||m==pane.index;
            pane.column.setVisibility(show?View.VISIBLE:View.GONE);
            if(show&&pane.web==null&&!pane.started)pane.start();
        }
        if(remember&&panes[active].web!=null)Keys.focus(panes[active].web);
    }
    void refresh(){a.usage.files.read(true);for(Pane pane:panes)if(pane.column.isShown())pane.refresh();}
    boolean launch(String target){return Browser.open(a,target);}
    void load(WebView w,String url){w.loadUrl(url);}
    public void dismiss(){
        if(!closed){
            closed=true;
            for(Pane p:panes)if(p!=null&&p.web!=null){
                p.column.removeView(p.web);p.web.stopLoading();p.web.destroy();p.web=null;
            }
        }
        super.dismiss();
    }
    public boolean dispatchKeyEvent(KeyEvent e){
        int k=e.getKeyCode();
        if(Keys.first(e)){
            if(k==KEYCODE_ESCAPE){dismiss();return true;}
            if(e.isAltPressed()&&k>=KEYCODE_1&&k<=KEYCODE_3){display(k-KEYCODE_1,true);return true;}
            if(e.hasModifiers(META_ALT_ON)&&(k==KEYCODE_G||k==KEYCODE_D)){
                int i=k==KEYCODE_G?0:1;
                if(!panes[i].column.isShown())display(i,false);
                panes[i].browser();return true;
            }
            if(e.isAltPressed()&&k==KEYCODE_L){dismiss();a.usage.files.menu();return true;}
            if(e.isAltPressed()&&k==KEYCODE_H){dismiss();a.usage.manage();return true;}
            if(Keys.command(e)&&k==KEYCODE_R){refresh();return true;}
            if(mode!=2)active=mode;
            else for(Pane p:panes)if(p.column.hasFocus())active=p.index;
            if(Keys.command(e)&&Keys.enter(k)){panes[active].save();return true;}
            if(e.isAltPressed()&&k==KEYCODE_I){panes[active].help();return true;}
            if(e.isAltPressed()&&k==KEYCODE_B){panes[active].browser();return true;}
            if(e.isAltPressed()&&k==KEYCODE_C&&panes[0].column.isShown()){panes[0].switchPage();return true;}
            if(k==KEYCODE_TAB&&!(getCurrentFocus() instanceof WebView)){
                Keys.step(Keys.order(root),getCurrentFocus(),e.isShiftPressed());return true;
            }
        }
        return super.dispatchKeyEvent(e);
    }
    final class Pane {
        final int index;
        final LinearLayout column=a.bar(true),actions=a.bar(false);
        final TextView title=a.label("",13,a.accent,true),note=a.label("",12,a.muted,false);
        WebView web;
        String target;
        boolean started,failed;
        boolean outside;
        final TextView signIn;
        final TextView save;
        final ScrollView guide=new ScrollView(a);
        int generation;
        Pane(int i){
            index=i;target=URL[i];int pad=a.dp(4);column.setPadding(pad,0,pad,pad);
            LinearLayout header=a.bar(false);
            header.addView(a.usage.logo(i),a.lp(22,22,0));a.gap(header,8);
            header.addView(title,a.lp(0,36,1));title.setText(host(target));title.setTextColor(a.fg);
            signIn=a.organizer.button("Browser sign-in ↗",true,this::browser);
            signIn.setTextSize(13);signIn.setPadding(a.dp(8),0,a.dp(8),0);
            signIn.setTag(Keycaps.TAG,null);Keycaps.mark(signIn,i==0?"Alt+G":"Alt+D",true);
            header.addView(signIn,a.lp(138,44,0));column.addView(header,a.lp(MATCH_PARENT,54,0));
            TextView detail=a.label("Using Google?\n\nChoose Browser sign-in, then Continue with Google on the provider’s site. Sign-in stays in that browser.\n\nTo update Home, select the usage labels, percentages and reset times. Choose Share → Aster and confirm the provider.",15,a.fg,false);
            detail.setSingleLine(false);detail.setLineSpacing(a.dp(4),1);detail.setPadding(a.dp(18),a.dp(18),a.dp(18),a.dp(18));
            guide.setBackground(a.bg(a.tint(a.accent,14),14,a.edge));guide.addView(detail);
            guide.setVisibility(View.GONE);column.addView(guide,a.lp(MATCH_PARENT,0,1));
            note.setSingleLine(false);note.setMaxLines(2);note.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
            column.addView(note,a.lp(MATCH_PARENT,41,0));
            column.addView(actions);
            save=button(actions,"Save to Home","Ctrl+Enter",this::save);
            if(i==0)button(actions,"Plan / Codex","Alt+C",this::switchPage);
            button(actions,"Help","Alt+I",this::help);
        }
        void switchPage(){
            target=target.equals(CODEX)?URL[0]:CODEX;
            if(outside)browser();else refresh();
        }
        void help(){
            a.dialog(Usage.NAMES[index]+" sign-in").setMessage("For Google, start in your browser. The browser has its own cookies. To update Home, share the selected limit text with Aster. A shared link alone has no figures.\n\nFor other sign-in methods, try the embedded page. Select usage labels and percentages there and press Ctrl+Enter.")
                .setPositiveButton("Done",null).setNeutralButton("Browser",(d,i)->browser()).show();
        }
        void browser(){
            if(closed||!column.isShown())return;
            active=index;
            if(!launch(target))return;
            a.prefs.edit().putBoolean("usageOutside."+index,true).apply();
            showGuide();
        }
        void showGuide(){
            generation++;outside=true;started=true;
            if(web!=null){web.stopLoading();column.removeView(web);web.destroy();web=null;}
            guide.setVisibility(View.VISIBLE);
            title.setText(host(target));save.setText("Use in Aster");
            note.setText("Browser session   ·   Home: "+a.usage.age(index,System.currentTimeMillis()));
        }
        void start(){
            started=true;
            if(a.prefs.getBoolean("usageOutside."+index,false)){showGuide();return;}
            outside=false;guide.setVisibility(View.GONE);save.setText("Save to Home");
            try{
                web=new WebView(a);
                WebSettings s=web.getSettings();
                s.setAllowContentAccess(false);s.setAllowFileAccess(false);s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
                s.setSupportMultipleWindows(true);s.setJavaScriptCanOpenWindowsAutomatically(false);
                web.setWebChromeClient(new Browser.Popups(this::browser));
                s.setJavaScriptEnabled(true);s.setDomStorageEnabled(true);s.setCacheMode(WebSettings.LOAD_NO_CACHE);
                CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
                web.setWebViewClient(new WebViewClient(){
                    public boolean shouldOverrideUrlLoading(WebView w,WebResourceRequest r){
                        if(!r.isForMainFrame()||trusted(index,r.getUrl().toString()))return false;
                        if(Browser.google(r.getUrl())&&w.isShown()&&w.hasWindowFocus())
                            w.post(()->{if(!closed&&w==web&&w.isShown())browser();});
                        else note.setText("For Google or another sign-in window, use Browser sign-in.");
                        return true;
                    }
                    public void onPageStarted(WebView w,String url,Bitmap icon){
                        generation++;failed=false;
                        if(!trusted(index,url)){w.stopLoading();failed=true;note.setText("Unsupported page. Try Browser.");return;}
                        title.setText(host(url));note.setText("Loading…");
                    }
                    public void onPageFinished(WebView w,String url){
                        if(closed||w!=web||failed||!trusted(index,url))return;
                        title.setText(host(url)+"   ·   Home: "+a.usage.age(index,System.currentTimeMillis()));
                        note.setText(provider(url)==index?"Select the usage labels and percentages, then save to Home.":
                            "For Google, choose Browser sign-in above.");
                    }
                    public void onReceivedError(WebView w,WebResourceRequest r,WebResourceError e){
                        if(r.isForMainFrame()){failed=true;note.setText("Couldn’t load the page. Check your connection and refresh.");}
                    }
                    public void onReceivedHttpError(WebView w,WebResourceRequest r,WebResourceResponse e){
                        if(r.isForMainFrame()){failed=true;note.setText("Page unavailable ("+e.getStatusCode()+"). Try Browser.");}
                    }
                    public boolean onRenderProcessGone(WebView w,RenderProcessGoneDetail d){
                        column.removeView(w);w.destroy();web=null;failed=true;started=false;
                        note.setText("Web view closed. Refresh to retry.");return true;
                    }
                });
                web.setOnFocusChangeListener((v,f)->{if(f)active=index;});
                column.addView(web,1,a.lp(MATCH_PARENT,0,1));
                refresh();
            }catch(RuntimeException e){note.setText("Android WebView unavailable. Use Browser.");}
        }
        void refresh(){
            generation++;
            if(outside){showGuide();return;}
            if(web!=null){web.stopLoading();load(web,target);}
            else if(!started)start();
        }
        void save(){
            if(outside){
                a.prefs.edit().remove("usageOutside."+index).apply();
                start();return;
            }
            if(web==null||failed||provider(web.getUrl())!=index){
                note.setText("Open the signed-in Usage page first. Home unchanged.");return;
            }
            int serial=generation;
            // Bind the user selection to the committed document, including SPA navigations.
            String url=web.getUrl();
            web.evaluateJavascript("location.href === "+JSONObject.quote(url)+
                " ? String(window.getSelection()).slice(0,12001) : ''",json->{
                if(closed||web==null||serial!=generation||failed||!url.equals(web.getUrl()))return;
                String text="";
                try{Object value=new JSONTokener(json).nextValue();if(value instanceof String)text=(String)value;}
                catch(Exception ignored){}
                if(text.trim().isEmpty()){
                    note.setText("No selection. Select usage labels and percentages first.");return;
                }
                if(!Usage.store(a,index,text,true)){
                    note.setText("Select the window and % used or left. Home unchanged.");return;
                }
                title.setText(host(url)+"   ·   Saved to Home");
                String result="";
                for(int w=0;w<2;w++){
                    String k=Usage.key(index,w);
                    if(a.prefs.contains(k))result+=(w==0?"5h":"Weekly")+"   "+(100-a.prefs.getInt(k,0))+"% left    ";
                }
                note.setText(result);a.resize();
            });
        }
    }
}

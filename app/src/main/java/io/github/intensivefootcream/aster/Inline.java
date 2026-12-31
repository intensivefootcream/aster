package io.github.intensivefootcream.aster;

import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.view.*;
import android.view.inputmethod.*;
import android.webkit.*;
import android.widget.*;
import java.util.*;
import static android.view.ViewGroup.LayoutParams.*;

/** Content swaps in the palette's existing window. Provider sign-in can continue in a full browser. No JavaScript bridge. */
final class Inline {
    final Palette a;
    final LinearLayout root,bar;
    final TextView title;
    final FrameLayout body;
    WebView web;
    ProgressBar progress;
    boolean closed;
    Inline(Palette a,String heading){
        this.a=a;
        if(a.inline!=null)a.inline.close();
        a.inline=this;a.context.arrange();
        a.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(a.query.getWindowToken(),0);
        root=a.bar(true);root.setBackground(a.bg(a.base,22,a.edge));root.setClipToOutline(true);
        bar=a.bar(false);bar.setPadding(a.dp(16),a.dp(8),a.dp(16),a.dp(8));
        TextView back=button("‹  Back",this::close);back.setContentDescription("Back to search");bar.addView(back);a.gap(bar,12);
        title=a.label(heading,15,a.fg,true);title.setAccessibilityHeading(true);
        title.setSingleLine(false);title.setMaxLines(2);bar.addView(title,a.lp(0,48,1));a.gap(bar,8);
        root.addView(bar,a.lp(MATCH_PARENT,64,0));
        View line=new View(a);line.setBackgroundColor(a.edge);root.addView(line,MATCH_PARENT,1);
        body=new FrameLayout(a);root.addView(body,a.lp(MATCH_PARENT,0,1));
        a.panel.setVisibility(View.INVISIBLE);
        a.host.addView(root,MATCH_PARENT,MATCH_PARENT);a.getWindow().setLayout(a.panelWidth,a.dp(a.maxHeight));
    }
    TextView button(String s,Runnable action){
        TextView t=a.label(s,14,a.accent,true);t.setGravity(Gravity.CENTER);t.setPadding(a.dp(13),0,a.dp(13),0);
        t.setMinHeight(a.dp(42));t.setBackground(a.bg(a.tint(a.accent,24),11,0));t.setOnClickListener(v->action.run());Keys.ring(a,t);
        String key=s.contains("Back")?"Esc":s.equals("New chat")?"Ctrl+N":s.equals("Retry")?"Alt+R":s.equals("Browser ↗")?"Alt+B":s.equals("Edit")?"Alt+E":s.equals("Settings")?"Alt+S":"";
        if(!key.isEmpty())Keycaps.mark(t,key,true);
        return t;
    }
    void close(){
        if(closed)return;closed=true;a.inline=null;
        if(a.chat.page==this)a.chat.detach();
        if(web!=null){web.stopLoading();body.removeView(web);web.destroy();web=null;}
        a.host.removeView(root);a.panel.setVisibility(View.VISIBLE);
        if(!a.isFinishing()&&!a.isDestroyed()){a.update();a.query.requestFocus();a.query.setSelection(a.query.length());}
    }
    TextView message(String value){
        body.removeAllViews();if(progress!=null)progress.setVisibility(View.GONE);
        ScrollView scroll=new ScrollView(a);Ui.scroll(a,scroll);TextView text=a.label(value,16,a.fg,false);
        text.setSingleLine(false);text.setMaxLines(Integer.MAX_VALUE);text.setEllipsize(null);
        text.setLineSpacing(a.dp(5),1);text.setTextIsSelectable(true);
        text.setPadding(a.dp(22),a.dp(20),a.dp(22),a.dp(20));scroll.addView(text);
        body.addView(scroll,MATCH_PARENT,MATCH_PARENT);return text;
    }
    void site(String url,String label){
        title.setText(label);
        final String origin=Uri.parse(url).getHost();
        final boolean external=Browser.providerPage(url);
        Runnable browser=()->{
            if(!closed&&Browser.open(a,url))a.toast("Continue with Google in the browser. Your sign-in stays there.");
        };
        if(external)bar.addView(button("Browser ↗",browser));
        Set<String> hosts=new HashSet<>();hosts.add(origin);
        if("translate.google.com".equals(origin))hosts.add("consent.google.com");
        if("chatgpt.com".equals(origin))hosts.add("auth.openai.com");
        if("claude.ai".equals(origin))hosts.add("platform.claude.com");
        try{
            progress=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);
            progress.setMax(100);progress.setProgressTintList(android.content.res.ColorStateList.valueOf(a.accent));
            progress.setContentDescription("Loading "+label);
            root.addView(progress,2,a.lp(MATCH_PARENT,3,0));
            web=new WebView(a);
            web.setWebChromeClient(new Browser.Popups(external?browser:null){
                @Override public void onProgressChanged(WebView view,int n){
                    if(closed||view!=web)return;
                    progress.setVisibility(n<100&&view.getParent()!=null?View.VISIBLE:View.GONE);
                    progress.setProgress(n);
                }
            });
            WebSettings w=web.getSettings();
            w.setAllowFileAccess(false);w.setAllowContentAccess(false);w.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
            w.setDomStorageEnabled(true);w.setJavaScriptEnabled(true);w.setJavaScriptCanOpenWindowsAutomatically(false);
            w.setSupportMultipleWindows(external);w.setCacheMode(WebSettings.LOAD_NO_CACHE);
            web.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
            CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
            web.setWebViewClient(new WebViewClient(){
                boolean allowed(Uri uri){
                    return "https".equals(uri.getScheme())&&hosts.contains(uri.getHost())&&uri.getUserInfo()==null&&(uri.getPort()==-1||uri.getPort()==443);
                }
                @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest request){
                    if(!request.isForMainFrame())return !"https".equals(request.getUrl().getScheme());
                    if(allowed(request.getUrl()))return false;
                    if(external&&Browser.google(request.getUrl())&&v.hasWindowFocus())v.post(browser);
                    else a.toast(external?"Choose Browser for external sign-in.":"This site needs an external sign-in.");
                    return true;
                }
                @Override public void onPageStarted(WebView v,String target,Bitmap b){
                    if(closed)return;
                    Uri uri=Uri.parse(target);
                    if(!allowed(uri)){v.stopLoading();message("Page unavailable inside Aster.");return;}
                    title.setText(label+"  ·  "+uri.getHost());
                }
                @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){
                    if(!closed&&r.isForMainFrame())message("Could not load "+label+". Check the connection and Android System WebView. Your search is still available with Back.");
                }
                @Override public boolean onRenderProcessGone(WebView v,RenderProcessGoneDetail detail){
                    if(!closed){body.removeView(v);v.destroy();web=null;message("The web panel closed. Press Back to try again.");}return true;
                }
            });
            TextView retry=button("Retry",()->{
                if(web==null){close();new Inline(a,label).site(url,label);return;}
                body.removeAllViews();body.addView(web,MATCH_PARENT,MATCH_PARENT);web.loadUrl(url);web.requestFocus();
            });
            if(external){
                retry.setPadding(a.dp(6),0,a.dp(6),0);
                for(int i=0;i<bar.getChildCount();i++){
                    View child=bar.getChildAt(i);
                    if(child instanceof TextView&&child!=title){
                        child.setPadding(a.dp(5),0,a.dp(5),0);((TextView)child).setTextSize(12);
                    }
                }
                a.gap(bar,4);
            }
            bar.addView(retry);
            body.removeAllViews();body.addView(web,MATCH_PARENT,MATCH_PARENT);web.loadUrl(url);web.requestFocus();
        }catch(RuntimeException e){message("Enable Android System WebView to use "+label+" here.");}
    }
}

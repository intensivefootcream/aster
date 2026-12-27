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

/** Content swaps in the palette's existing window. No external intent or JavaScript bridge. */
final class Inline {
    final Palette a;
    final LinearLayout root,bar;
    final TextView title;
    final FrameLayout body;
    WebView web;
    boolean closed;
    Inline(Palette a,String heading){
        this.a=a;
        if(a.inline!=null)a.inline.close();
        a.inline=this;
        a.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(a.query.getWindowToken(),0);
        root=a.bar(true);root.setBackground(a.bg(a.base,22,a.edge));root.setClipToOutline(true);
        bar=a.bar(false);bar.setPadding(a.dp(11),a.dp(5),a.dp(11),a.dp(5));
        bar.addView(button("‹  Back",this::close));a.gap(bar,10);
        title=a.label(heading,15,a.fg,true);bar.addView(title,a.lp(0,48,1));
        root.addView(bar,a.lp(MATCH_PARENT,58,0));
        View line=new View(a);line.setBackgroundColor(a.edge);root.addView(line,MATCH_PARENT,1);
        body=new FrameLayout(a);root.addView(body,a.lp(MATCH_PARENT,0,1));
        a.panel.setVisibility(View.INVISIBLE);
        a.host.addView(root,MATCH_PARENT,MATCH_PARENT);a.getWindow().setLayout(a.panelWidth,a.dp(a.maxHeight));
    }
    TextView button(String s,Runnable action){
        TextView t=a.label(s,14,a.accent,true);t.setGravity(Gravity.CENTER);t.setPadding(a.dp(13),0,a.dp(13),0);
        t.setMinHeight(a.dp(42));t.setBackground(a.bg(a.tint(a.accent,24),11,0));t.setOnClickListener(v->action.run());t.setFocusable(true);return t;
    }
    void close(){
        if(closed)return;closed=true;a.inline=null;
        if(web!=null){web.stopLoading();body.removeView(web);web.destroy();web=null;}
        a.host.removeView(root);a.panel.setVisibility(View.VISIBLE);
        if(!a.isFinishing()&&!a.isDestroyed()){a.update();a.query.requestFocus();a.query.setSelection(a.query.length());}
    }
    TextView message(String value){
        body.removeAllViews();ScrollView scroll=new ScrollView(a);TextView text=a.label(value,16,a.fg,false);
        text.setSingleLine(false);text.setMaxLines(Integer.MAX_VALUE);text.setEllipsize(null);
        text.setLineSpacing(a.dp(5),1);text.setTextIsSelectable(true);
        text.setPadding(a.dp(22),a.dp(20),a.dp(22),a.dp(20));scroll.addView(text);
        body.addView(scroll,MATCH_PARENT,MATCH_PARENT);return text;
    }
    void answer(String value){
        message(value);
        bar.addView(button("Copy",()->{
            a.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Aster",value));a.toast("Copied");
        }));
    }
    void review(String prompt){
        LinearLayout l=a.bar(true);int p=a.dp(18);l.setPadding(p,p,p,p);
        boolean site=a.prefs.contains("webProvider");
        TextView note=a.label(site?"Use the built-in web panel. Aster copies this prompt so you can paste it there. Some sites restrict embedded sign-in.":"Review the text below. Only this prompt goes to "+Providers.label(a)+". "+(ChatPlan.active(a)?"Your ChatGPT plan limits apply.":"API charges may apply."),14,a.muted,false);
        note.setSingleLine(false);note.setEllipsize(null);l.addView(note);a.gap(l,14);
        EditText edit=a.field(l,"Ask a question",prompt,false);
        edit.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE|android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        edit.setSingleLine(false);edit.setGravity(Gravity.START|Gravity.TOP);edit.setLayoutParams(a.lp(MATCH_PARENT,0,1));edit.setSelection(edit.length());
        Runnable run=()->{
            String value=a.val(edit);if(value.isEmpty()){edit.setError("Enter a prompt");return;}
            if(site){
                int pos=a.prefs.getInt("webProvider",-1);if(pos<0)return;
                a.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("AI prompt",value));
                site(Providers.sites[pos],Providers.names[pos]);
            }else a.ask(value);
        };
        LinearLayout actions=a.bar(false);
        actions.addView(a.label("Ctrl + Enter",13,a.muted,false),a.lp(0,46,1));
        actions.addView(button(site?"Copy & view here":"Send",run));l.addView(actions);
        edit.setOnKeyListener((v,k,e)->{if(k==KeyEvent.KEYCODE_ENTER&&e.isCtrlPressed()){if(e.getAction()==0&&e.getRepeatCount()==0)run.run();return true;}return false;});
        body.addView(l,MATCH_PARENT,MATCH_PARENT);edit.requestFocus();
    }
    void site(String url,String label){
        title.setText(label);
        final String origin=Uri.parse(url).getHost();
        Set<String> hosts=new HashSet<>();hosts.add(origin);
        if("translate.google.com".equals(origin))hosts.add("consent.google.com");
        if("chatgpt.com".equals(origin))hosts.add("auth.openai.com");
        if("claude.ai".equals(origin))hosts.add("platform.claude.com");
        try{
            web=new WebView(a);
            WebSettings w=web.getSettings();
            w.setAllowFileAccess(false);w.setAllowContentAccess(false);w.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
            w.setDomStorageEnabled(true);w.setJavaScriptEnabled(true);w.setJavaScriptCanOpenWindowsAutomatically(false);
            w.setSupportMultipleWindows(false);w.setCacheMode(WebSettings.LOAD_NO_CACHE);
            web.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS);
            CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
            web.setWebViewClient(new WebViewClient(){
                boolean allowed(Uri uri){
                    return "https".equals(uri.getScheme())&&hosts.contains(uri.getHost())&&uri.getUserInfo()==null&&(uri.getPort()==-1||uri.getPort()==443);
                }
                @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest request){
                    if(!request.isForMainFrame())return !"https".equals(request.getUrl().getScheme());
                    if(allowed(request.getUrl()))return false;
                    a.toast("This site needs an external sign-in. Use a direct connection in AI settings.");return true;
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
            bar.addView(button("Retry",()->{if(web!=null){body.removeAllViews();body.addView(web,MATCH_PARENT,MATCH_PARENT);web.loadUrl(url);}}));
            body.removeAllViews();body.addView(web,MATCH_PARENT,MATCH_PARENT);web.loadUrl(url);web.requestFocus();
        }catch(RuntimeException e){message("Enable Android System WebView to use "+label+" here.");}
    }
}

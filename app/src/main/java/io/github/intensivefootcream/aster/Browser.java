package io.github.intensivefootcream.aster;

import android.content.Intent;
import android.content.pm.*;
import android.net.Uri;
import android.os.Message;
import android.webkit.*;
import java.util.*;

/** Restart on a fixed first-party page. Never forward a popup URL, cookie or OAuth state. */
final class Browser {
    static boolean google(Uri u){
        return u!=null&&"https".equals(u.getScheme())&&"accounts.google.com".equals(u.getHost())
            &&u.getUserInfo()==null&&(u.getPort()==-1||u.getPort()==443);
    }
    static boolean providerPage(String url){
        return UsageDashboard.URL[0].equals(url)||UsageDashboard.URL[1].equals(url)||
            UsageDashboard.CODEX.equals(url)||Providers.sites[0].equals(url)||Providers.sites[1].equals(url);
    }
    static Intent page(String url,String pkg){
        if(!providerPage(url)||pkg==null||pkg.isEmpty())throw new IllegalArgumentException();
        return new Intent(Intent.ACTION_VIEW,Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE).setPackage(pkg);
    }
    static boolean open(Palette a,String url){
        if(!providerPage(url)||a.isFinishing()||a.isDestroyed())return false;
        // A generic HTTPS probe avoids routing the login back to the ChatGPT or Claude app.
        PackageManager pm=a.getPackageManager();
        Intent probe=new Intent(Intent.ACTION_VIEW,Uri.parse("https://example.invalid/")).addCategory(Intent.CATEGORY_BROWSABLE);
        Set<String> browsers=new LinkedHashSet<>();
        ResolveInfo chosen=pm.resolveActivity(probe,PackageManager.MATCH_DEFAULT_ONLY);
        List<ResolveInfo> available=pm.queryIntentActivities(probe,PackageManager.MATCH_DEFAULT_ONLY);
        if(chosen!=null&&chosen.activityInfo!=null){
            String resolved=chosen.activityInfo.packageName;
            for(ResolveInfo info:available)if(info.activityInfo!=null&&resolved.equals(info.activityInfo.packageName))browsers.add(resolved);
        }
        browsers.add("com.android.chrome");browsers.add("com.sec.android.app.sbrowser");
        for(ResolveInfo info:available)if(info.activityInfo!=null)browsers.add(info.activityInfo.packageName);
        for(String pkg:browsers){
            if(a.getPackageName().equals(pkg)||Usage.provider(pkg)>=0)continue;
            try{a.startActivity(page(url,pkg));return true;}catch(RuntimeException ignored){}
        }
        a.toast("Enable a web browser such as Chrome or Samsung Internet.");return false;
    }
    static class Popups extends WebChromeClient {
        final Runnable open;
        Popups(Runnable open){this.open=open;}
        @Override public boolean onCreateWindow(WebView view,boolean dialog,boolean gesture,Message result){
            // Deny the new WebView, including script-driven windows. Open only on a user gesture.
            if(gesture&&open!=null&&view.isShown()&&view.hasWindowFocus())view.post(()->{
                if(view.isShown()&&view.hasWindowFocus())open.run();
            });
            return false;
        }
    }
}

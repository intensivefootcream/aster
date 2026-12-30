package io.github.intensivefootcream.aster;

import android.content.*;
import android.net.Uri;
import android.provider.DocumentsContract;
import java.util.*;

/** Retire the 1.17–1.20 subscription card on upgrade or first launch after sideloading. */
final class TrackerCleanup {
    static void run(Context c, SharedPreferences prefs){
        if(prefs.getBoolean("cleanedSubscriptionCard",false))return;
        SharedPreferences.Editor edit=prefs.edit();
        for(int i=0;i<2;i++){
            String key="usageDocument."+i;
            String value=prefs.getString(key,"");
            if(!value.isEmpty()){
                Uri uri=Uri.parse(value);
                if("content".equals(uri.getScheme())&&!DocumentsContract.isTreeUri(uri)){
                    try{c.getContentResolver().releasePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}
                    catch(SecurityException ignored){/* Already revoked or provider removed. */}
                }
            }
            edit.remove(key).remove("usageOutside."+i);
        }
        for(String key:prefs.getAll().keySet())if(key.startsWith("meter."))edit.remove(key);
        for(String key:new String[]{"usageUpdated","usageAssist","usageBrowser","usagePanel","showUsage","alias:usage"})
            edit.remove(key);
        Set<String> pins=new HashSet<>(prefs.getStringSet("pinned",Collections.emptySet()));
        if(pins.remove("usage"))edit.putStringSet("pinned",pins);
        edit.putBoolean("cleanedSubscriptionCard",true).apply();
    }
}

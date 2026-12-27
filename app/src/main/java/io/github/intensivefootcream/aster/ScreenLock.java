package io.github.intensivefootcream.aster;

import android.app.admin.*;
import android.content.*;

public final class ScreenLock extends DeviceAdminReceiver {
    static ComponentName component(Context a){return new ComponentName(a,ScreenLock.class);}
    static boolean active(Context a){
        DevicePolicyManager manager=a.getSystemService(DevicePolicyManager.class);
        return manager!=null&&manager.isAdminActive(component(a));
    }
    static void manage(Palette a){
        DevicePolicyManager manager=a.getSystemService(DevicePolicyManager.class);
        if(manager==null||!a.getPackageManager().hasSystemFeature("android.software.device_admin")){
            a.toast("Device administration unavailable");return;
        }
        if(active(a)){
            a.confirm("Disable Aster’s lock permission?",()->{
                try{manager.removeActiveAdmin(component(a));a.ui.postDelayed(()->{a.update();a.redraw();},900);}
                catch(RuntimeException e){a.toast("Remove Aster in Device admin apps");}
            });
        }else a.systemPage(new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN,component(a))
            .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,"Allows only the lock command. Unlocking may require a PIN, pattern or password. Disable here before uninstalling."));
    }
    static void lock(Palette a){
        if(!active(a)){manage(a);return;}
        try{a.getSystemService(DevicePolicyManager.class).lockNow();a.finish();}
        catch(RuntimeException e){a.toast("Android blocked screen locking");}
    }
}

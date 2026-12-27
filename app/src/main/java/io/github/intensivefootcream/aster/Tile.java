package io.github.intensivefootcream.aster;

import android.app.PendingIntent;
import android.content.Intent;
import android.service.quicksettings.TileService;
import android.os.Build;

public class Tile extends TileService {
    @Override public void onTileAdded(){super.onTileAdded();getSharedPreferences("aster",MODE_PRIVATE).edit().putBoolean("tile",true).apply();}
    @Override public void onTileRemoved(){super.onTileRemoved();getSharedPreferences("aster",MODE_PRIVATE).edit().putBoolean("tile",false).apply();}
    @Override public void onStartListening(){super.onStartListening();getSharedPreferences("aster",MODE_PRIVATE).edit().putBoolean("tile",true).apply();}
    @Override public void onClick() {
        Intent i=new Intent(this,Palette.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        if(Build.VERSION.SDK_INT>=34) startActivityAndCollapse(PendingIntent.getActivity(this,1,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
        else startActivityAndCollapse(i);
    }
}

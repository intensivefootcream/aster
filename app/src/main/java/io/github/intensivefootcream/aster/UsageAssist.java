package io.github.intensivefootcream.aster;

import android.content.*;
import android.os.*;
import android.service.voice.*;

/** Keep the installed component name so the system assistant selection survives upgrades.
 * The assistant shortcut only opens the palette. No screen text or screenshots. */
public final class UsageAssist extends VoiceInteractionService {
    public void onReady(){
        super.onReady();
        setDisabledShowContext(VoiceInteractionSession.SHOW_WITH_ASSIST|VoiceInteractionSession.SHOW_WITH_SCREENSHOT);
    }
    public static final class Sessions extends VoiceInteractionSessionService {
        public VoiceInteractionSession onNewSession(Bundle args){return new Session(this);}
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
    }
}

package com.gathin.tvhome;

import android.content.Context;
import android.media.AudioManager;

/** Optional platform feedback follows the TV's system sound settings. */
final class SoundEffects {
    private static AudioManager audio;
    private static boolean enabled;

    static void init(Context ctx){
        audio=ctx.getApplicationContext().getSystemService(AudioManager.class);
        enabled=!"off".equals(ctx.getSharedPreferences("sound_prefs",0).getString("sound_theme","system"));
    }
    static boolean enabled(){return enabled;}
    static void setEnabled(Context ctx,boolean value){
        enabled=value;
        ctx.getSharedPreferences("sound_prefs",0).edit().putString("sound_theme",value?"system":"off").apply();
        if(value)playSelect();
    }
    static void playNav(){play(AudioManager.FX_FOCUS_NAVIGATION_DOWN);}
    static void playSelect(){play(AudioManager.FX_KEY_CLICK);}
    private static void play(int effect){
        if(enabled && audio!=null)audio.playSoundEffect(effect);
    }
    static void release(){audio=null;}
}

package com.gathin.tvhome;

import android.app.Application;
import android.content.Context;

/** Fail closed before setup, including when a receiver starts the process before Home. */
public final class GlassApplication extends Application {
    private static volatile boolean connected;
    @Override public void onCreate() {
        super.onCreate();
        connected=getSharedPreferences("services",0).getBoolean("online",false);
    }
    static boolean online(){return connected;}
    static void setOnline(Context ctx,boolean enabled){
        connected=enabled;
        ctx.getSharedPreferences("services",0).edit().putBoolean("online",enabled).apply();
        if(!enabled) LocalUploadServer.stop();
    }
    static void requireOnline() throws java.io.IOException {
        if(!connected) throw new java.io.IOException("Online services are disabled");
    }
    static boolean available(Context ctx) {
        if(connected)return true;
        android.widget.Toast.makeText(ctx,DeckStyle.tr(AppLanguage.getLanguage(ctx),
                "Enable online services in Settings","Aktifkan servis dalam talian di Tetapan",
                "Aktifkan layanan daring di Pengaturan"),android.widget.Toast.LENGTH_SHORT).show();
        return false;
    }
}

package com.gathin.tvhome;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

/**
 * Handles location configuration broadcasts (e.g. from AI assistant scripts or adb):
 * adb shell am broadcast -a com.gathin.tvhome.SET_LOCATION -p com.gathin.tvhome --es query "Putrajaya"
 * adb shell am broadcast -a com.gathin.tvhome.SET_LOCATION -p com.gathin.tvhome --es station_id "CA17W"
 * adb shell am broadcast -a com.gathin.tvhome.SET_LOCATION -p com.gathin.tvhome --ef lat 2.9158 --ef lon 101.6909
 */
public class LocationBroadcastReceiver extends BroadcastReceiver {
    private static final String TAG = "TvHome.LocationReceiver";
    public static final String ACTION_SET_LOCATION = "com.gathin.tvhome.SET_LOCATION";
    public static final String ACTION_SET_WEATHER = "com.gathin.tvhome.SET_WEATHER";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();

        if (ACTION_SET_WEATHER.equals(action)) {
            String cond = intent.getStringExtra("condition");
            if (cond == null) cond = intent.getStringExtra("weather");
            if (cond != null && cond.length() > 64) return;
            MainActivity main = MainActivity.getInstance();
            if (main != null) {
                final String finalCond = cond;
                main.runOnUiThread(() -> {
                    main.setTestWeatherOverride(finalCond);
                    Toast.makeText(context, "🌧️ Weather Input: " + (finalCond != null ? finalCond : "Auto"), Toast.LENGTH_SHORT).show();
                });
            }
            return;
        }

        if (!ACTION_SET_LOCATION.equals(action)) return;

        String query = intent.getStringExtra("query");
        if (query == null) query = intent.getStringExtra("location");
        if (query == null) query = intent.getStringExtra("station_name");

        String stationId = intent.getStringExtra("station_id");
        if (stationId == null) stationId = intent.getStringExtra("id");

        if ((query != null && query.length() > 128) || (stationId != null && stationId.length() > 64)) return;
        double lat = coordinate(intent, "lat", "latitude");
        double lon = coordinate(intent, "lon", "longitude");
        boolean coordinates = Math.abs(lat) <= 90 && Math.abs(lon) <= 180;

        AppLocationManager.Station matched = null;
        if (stationId != null && !stationId.trim().isEmpty()) {
            matched = AppLocationManager.findStationByQuery(stationId);
        }

        if (matched == null && query != null && !query.trim().isEmpty()) {
            matched = AppLocationManager.findStationByQuery(query);
        }

        if (matched == null && coordinates) {
            matched = AppLocationManager.findNearestStation(lat, lon);
        }

        if (matched != null) {
            PrayerTimes.clearManualZone(context);
            AppLocationManager.setStation(context, matched);
            final String name = matched.getDisplayName();
            new Handler(Looper.getMainLooper()).post(() -> {
                Toast.makeText(context, "📍 Lokasi TV: " + name, Toast.LENGTH_LONG).show();
            });
        } else if (coordinates) {
            PrayerTimes.clearManualZone(context);
            String customName = query != null ? query : "Lokasi Tersuai";
            AppLocationManager.setCustomLocation(context, "CUSTOM", customName, customName, lat, lon);
            new Handler(Looper.getMainLooper()).post(() -> {
                Toast.makeText(context, "📍 Lokasi TV: " + customName, Toast.LENGTH_LONG).show();
            });
        } else {
            Log.w(TAG, "No matching station found");
            return;
        }

        MainActivity main = MainActivity.getInstance();
        if (main != null) {
            main.runOnUiThread(main::refreshLocationDependentData);
        }
    }

    private static double coordinate(Intent intent, String key, String alias) {
        if (intent.getExtras() == null) return Double.NaN;
        Object value = intent.getExtras().get(intent.hasExtra(key) ? key : alias);
        if (value instanceof Number) return ((Number) value).doubleValue();
        if (value instanceof String) {
            try { return Double.parseDouble((String) value); }
            catch (NumberFormatException ignored) { }
        }
        return Double.NaN;
    }
}

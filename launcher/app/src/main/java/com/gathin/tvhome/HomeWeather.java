package com.gathin.tvhome;

import android.content.Context;

/** Compact projection of the same observations used by WeatherActivity. */
final class HomeWeather {
    /** What the line says: the weather part, the API part and its colour; either part may be empty. */
    static final class Line {
        final String weather, api;
        final int apiColor, icon;

        Line(String weather, String api, int apiColor, int icon) {
            this.weather = weather;
            this.api = api;
            this.apiColor = apiColor;
            this.icon = icon;
        }
    }

    private HomeWeather() {}


    static Line last(Context ctx){
        return WeatherAirQuality.homeLine(ctx);
    }

    /** The sky as a small vector symbol (not an emoji: the colour emoji font alone costs Home megabytes). */
    static int icon(int code, boolean day) {
        if (code == 0) return day ? R.drawable.wx_sun : R.drawable.wx_moon;
        if (code == 1 || code == 2) return day ? R.drawable.wx_partly : R.drawable.wx_partly_night;
        if (code == 3) return R.drawable.wx_cloud;
        if (code == 45 || code == 48) return R.drawable.wx_fog;
        if (code >= 51 && code <= 57) return R.drawable.wx_drizzle;
        if (code >= 61 && code <= 67) return R.drawable.wx_rain;
        if (code >= 80 && code <= 82) return R.drawable.wx_rain;
        if (code >= 95) return R.drawable.wx_storm;
        return R.drawable.wx_cloud;
    }

}

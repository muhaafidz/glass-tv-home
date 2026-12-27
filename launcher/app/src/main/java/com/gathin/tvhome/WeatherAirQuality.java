package com.gathin.tvhome;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Live weather and air pollutant index (API / IPU) for Malaysia.
 * Fetches official ground-station Air Pollutant Index from Jabatan Alam Sekitar (JAS) Malaysia MyEQMS/APIMS,
 * paired with detailed 7-day and hourly weather forecasts from Open-Meteo.
 * Supports Putrajaya and all official monitoring stations across Malaysia.
 */
final class WeatherAirQuality {
    private static final String TAG = "TvHome.Weather";
    private static final String PREFS_NAME = "weather_aqi_cache";
    private static final String KEY_WEATHER_JSON = "weather_json";
    private static final String KEY_AQI_JSON = "aqi_json";
    private static final String KEY_TEMP = "temp";
    private static final String KEY_CODE = "weather_code";
    private static final String KEY_AQI = "aqi";
    private static final String KEY_AQI_STATUS = "aqi_status";
    private static final String KEY_AQI_PARAM = "aqi_param";
    private static final String KEY_AQI_STATION_PLACE = "aqi_place";
    private static final String KEY_AQI_DATETIME = "aqi_datetime";
    private static final String KEY_AQI_IS_JAS = "aqi_is_jas";
    private static final String KEY_LAST_UPDATE = "valid_weather_at", AIR_AT="valid_air_at";
    private static final java.util.concurrent.atomic.AtomicBoolean busy=new java.util.concurrent.atomic.AtomicBoolean();
    static boolean fresh(SharedPreferences p,String key){
        return ReadingPolicy.fresh(p.getLong(key,0),System.currentTimeMillis(),REFRESH_INTERVAL_MS);
    }
    static void clear(Context ctx){
        ctx.getSharedPreferences(PREFS_NAME,0).edit().clear().apply();
    }
    static boolean stale(Context ctx){
        return !fresh(ctx.getSharedPreferences(PREFS_NAME,0),KEY_LAST_UPDATE);
    }
    static boolean airFresh(Context ctx){
        return fresh(ctx.getSharedPreferences(PREFS_NAME,0),AIR_AT);
    }
    private static final long REFRESH_INTERVAL_MS = 30L * 60 * 1000; // 30 minutes

    // Severe weather warning alert keys
    private static final String KEY_ALERT_ACTIVE = "alert_active";
    private static final String KEY_ALERT_TITLE = "alert_title";
    private static final String KEY_ALERT_FULL_TITLE = "alert_full_title";
    private static final String KEY_ALERT_TIME_SPAN = "alert_time_span";
    private static final String KEY_ALERT_DETAILS = "alert_details";
    private static final String KEY_ALERT_INSTRUCTION = "alert_instruction";
    private static final String KEY_ALERT_SOURCE = "alert_source";
    private static final String KEY_ALERT_TIMESTAMP = "alert_timestamp";

    static class WeatherAlert {
        final boolean active;
        final String title;
        final String fullTitle;
        final String timeSpan;
        final String details;
        final String instruction;
        final String source;
        final long timestamp;

        WeatherAlert(boolean active, String title, String fullTitle, String timeSpan,
                     String details, String instruction, String source, long timestamp) {
            this.active = active;
            this.title = title != null ? title : "";
            this.fullTitle = fullTitle != null ? fullTitle : this.title;
            this.timeSpan = timeSpan != null ? timeSpan : "";
            this.details = details != null ? details : "";
            this.instruction = instruction != null ? instruction : "";
            this.source = source != null ? source : "MET Malaysia";
            this.timestamp = timestamp;
        }
    }

    static class HourlyItem {
        final String time;
        final String icon;
        final int temp;
        final int rainChance;

        HourlyItem(String time, String icon, int temp, int rainChance) {
            this.time = time;
            this.icon = icon;
            this.temp = temp;
            this.rainChance = rainChance;
        }
    }

    static class DailyItem {
        final String day;
        final String icon;
        final int maxTemp;
        final int minTemp;
        final int rainChance;
        final int code;
        final List<HourlyItem> hourly;

        DailyItem(String day, String icon, int maxTemp, int minTemp, int rainChance) {
            this(day, icon, maxTemp, minTemp, rainChance, 2, new ArrayList<>());
        }

        DailyItem(String day, String icon, int maxTemp, int minTemp, int rainChance, int code, List<HourlyItem> hourly) {
            this.day = day;
            this.icon = icon;
            this.maxTemp = maxTemp;
            this.minTemp = minTemp;
            this.rainChance = rainChance;
            this.code = code;
            this.hourly = hourly != null ? hourly : new ArrayList<>();
        }
    }

    static class FullWeather {
        final String location;
        final String stationId;
        final String stationPlace;
        final boolean isJasSource;
        final int temp;
        final int apparentTemp;
        final String condition;
        final String icon;
        final int highTemp;
        final int lowTemp;
        final int humidity;
        final int windSpeed, gusts, direction;
        final int uvIndex;
        final int rainChanceToday;
        final String sunrise;
        final String sunset;
        final int aqi;
        final String aqiStatus;
        final int aqiColor;
        final String aqiParam;
        final double pm25;
        final double pm10;
        final int pressure;
        final String updatedTime;
        final List<HourlyItem> hourly;
        final List<DailyItem> daily;

        FullWeather(String location, String stationId, String stationPlace, boolean isJasSource,
                    int temp, int apparentTemp, String condition, String icon,
                    int highTemp, int lowTemp, int humidity, int windSpeed, int gusts, int direction, int uvIndex,
                    int rainChanceToday, String sunrise, String sunset, int aqi,
                    String aqiStatus, int aqiColor, String aqiParam, double pm25, double pm10,
                    int pressure, String updatedTime, List<HourlyItem> hourly, List<DailyItem> daily) {
            this.location = location;
            this.stationId = stationId;
            this.stationPlace = stationPlace;
            this.isJasSource = isJasSource;
            this.temp = temp;
            this.apparentTemp = apparentTemp;
            this.condition = condition;
            this.icon = icon;
            this.highTemp = highTemp;
            this.lowTemp = lowTemp;
            this.humidity = humidity;
            this.windSpeed = windSpeed; this.gusts=gusts; this.direction=direction;
            this.uvIndex = uvIndex;
            this.rainChanceToday = rainChanceToday;
            this.sunrise = sunrise;
            this.sunset = sunset;
            this.aqi = aqi;
            this.aqiStatus = aqiStatus;
            this.aqiColor = aqiColor;
            this.aqiParam = aqiParam;
            this.pm25 = pm25;
            this.pm10 = pm10;
            this.pressure = pressure;
            this.updatedTime = updatedTime;
            this.hourly = hourly;
            this.daily = daily;
        }
    }

    private WeatherAirQuality() {
    }

    /** Forces an immediate background sync regardless of cache freshness. */
    static void sync(Context context, Runnable onUpdated) {
        syncInternal(context, onUpdated, true);
    }

    /** Fetches weather and air quality in background if due (30-min cache). */
    static void syncIfDue(Context context, Runnable onUpdated) {
        boolean force = false;
        syncInternal(context, onUpdated, force);
    }

    private static void syncInternal(Context context, Runnable onUpdated, boolean force) {
        if(!GlassApplication.online())return;
        if(!force){
            SharedPreferences cache=context.getSharedPreferences(PREFS_NAME,0);
            if(ReadingPolicy.fresh(cache.getLong("last_attempt",0),System.currentTimeMillis(),60000)
                    || (fresh(cache,KEY_LAST_UPDATE) && fresh(cache,AIR_AT)))return;
        }
        if(!busy.compareAndSet(false,true)){
            if(force)new Handler(Looper.getMainLooper()).postDelayed(()->syncInternal(context,onUpdated,true),2000);
            return;
        }
        new Thread(() -> {
            try {
                SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                long last = prefs.getLong("last_attempt",0);
                long now = System.currentTimeMillis();
                if (!force && (ReadingPolicy.fresh(last,now,60000) || (fresh(prefs,KEY_LAST_UPDATE) && fresh(prefs,AIR_AT)))) {
                    return; // Cache is still fresh
                }

                prefs.edit().putLong("last_attempt",now).apply();
                double lat = AppLocationManager.getLatitude(context);
                double lon = AppLocationManager.getLongitude(context);
                String stationId = AppLocationManager.getStationId(context);
                String defaultPlace = AppLocationManager.getStationPlace(context);

                // 1. Fetch Complete Weather Forecast (Open-Meteo)
                String weatherUrl = String.format(Locale.ROOT,
                        "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,rain,weather_code,wind_speed_10m,wind_gusts_10m,wind_direction_10m,surface_pressure&hourly=temperature_2m,precipitation_probability,weather_code&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset,uv_index_max&timezone=Asia%%2FKuala_Lumpur&forecast_days=7",
                        lat, lon);
                JSONObject wJson = fetchJson(weatherUrl);

                JSONObject current=wJson==null?null:wJson.optJSONObject("current");
                if(current==null || !ReadingPolicy.weather(current.optDouble("temperature_2m"),current.optInt("weather_code",-1))) wJson=null;
                int temp = 0;
                int code = -1; // Partly cloudy
                if (wJson != null && wJson.has("current")) {
                    JSONObject curr = wJson.getJSONObject("current");
                    temp = (int) Math.round(curr.getDouble("temperature_2m"));
                    code = curr.optInt("weather_code", 2);
                    boolean day = curr.optInt("is_day", 1) == 1;
                    double precip = curr.optDouble("precipitation", 0.0);
                    double rain = curr.optDouble("rain", 0.0);
                    // Tropical Calibration: Filter false daytime drizzle when actual rain < 0.5mm
                    if (day && code >= 51 && code <= 55 && precip < 0.5 && rain < 0.4) {
                        code = 2; // Partly sunny / Sebahagian Cerah
                        curr.put("weather_code", code);
                    }
                }

                // 2. Fetch Official Air Quality from Jabatan Alam Sekitar Malaysia (APIMS)
                String jasUrl = "https://eqms.doe.gov.my/api3/publicportalapims/currentapicurrentlocation?stationid=" + stationId;
                JSONObject jasJson = fetchJson(jasUrl);

                boolean isMalay = AppLanguage.LANG_MS.equals(AppLanguage.getLanguage(context))
                || AppLanguage.LANG_ID.equals(AppLanguage.getLanguage(context))
                || Locale.getDefault().getLanguage().startsWith("ms")
                || Locale.getDefault().getLanguage().startsWith("in")
                || Locale.getDefault().getLanguage().startsWith("id");
                int aqi = -1;
                String aqiStatus = "Moderate";
                String aqiParam = "PM2.5";
                String aqiPlace = defaultPlace;
                String aqiDateTime = "";
                boolean isJas = false;

                if (jasJson != null && jasJson.has("data")) {
                    JSONArray arr = jasJson.optJSONArray("data");
                    if (arr != null && arr.length() > 0) {
                        JSONObject st = arr.getJSONObject(0);
                        aqi = st.optInt("API", -1);
                        aqiStatus = st.optString("CLASS", getAqiStatus(aqi, isMalay));
                        aqiParam = st.optString("PARAM_SELECTED", "PM2.5");
                        aqiPlace = st.optString("PLACE", defaultPlace);
                        aqiDateTime = st.optString("DATETIME", "");
                        isJas = aqi>=0;
                        Log.i(TAG, "APIMS sync successful: IPU=" + aqi + " (" + aqiStatus + ")");
                    }
                }

                // Fallback to Open-Meteo Air Quality if JAS Malaysia endpoint is temporarily down
                JSONObject fallbackAqiJson = null;
                if (!isJas) {
                    Log.w(TAG, "JAS Malaysia unreachable, falling back to Open-Meteo Air Quality");
                    String aqiUrl = String.format(Locale.ROOT,
                            "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=%.4f&longitude=%.4f&current=pm2_5,pm10,us_aqi",
                            lat, lon);
                    fallbackAqiJson = fetchJson(aqiUrl);
                    if (fallbackAqiJson != null && fallbackAqiJson.optJSONObject("current")!=null) {
                        JSONObject curr = fallbackAqiJson.getJSONObject("current");
                        aqi = curr.optInt("us_aqi",-1);
                        aqiStatus = getAqiStatus(aqi, isMalay);
                    }
                }

                // 3. Fetch Official Weather Warnings from MET Malaysia (api.data.gov.my)
                boolean alertActive = false;
                String alertTitle = "";
                String alertFullTitle = "";
                String alertTimeSpan = "";
                String alertDetails = "";
                String alertInstruction = "";
                String alertSource = "MET Malaysia";

                String warnUrl = "https://api.data.gov.my/weather/warning/";
                boolean alertsValid=false;
                String warnText = fetchJsonText(warnUrl);
                if (warnText != null && warnText.trim().startsWith("[")) {
                    try {
                        JSONArray warnArr = new JSONArray(warnText);
                        alertsValid=true;
                        for (int i = 0; i < warnArr.length(); i++) {
                            JSONObject wItem = warnArr.getJSONObject(i);
                            JSONObject wIssue = wItem.optJSONObject("warning_issue");
                            String titleBm = wIssue != null ? wIssue.optString("title_bm", "") : "";
                            String titleEn = wIssue != null ? wIssue.optString("title_en", "") : "";

                            if (titleBm.equalsIgnoreCase("Tiada Nasihat") || titleBm.equalsIgnoreCase("Tiada Amaran")
                                    || titleBm.toLowerCase(Locale.ROOT).contains("tiada")) {
                                continue;
                            }

                            String validTo = wItem.optString("valid_to", "");
                            if (!validTo.isEmpty() && !validTo.equals("null")) {
                                try {
                                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT);
                                    Date exp = sdf.parse(validTo);
                                    if (exp != null && exp.getTime() < System.currentTimeMillis()) {
                                        continue; // Expired
                                    }
                                } catch (Exception ignored) {}
                            }

                            String textBm = wItem.optString("text_bm", "");
                            String headingBm = wItem.optString("heading_bm", titleBm);
                            String instBm = wItem.optString("instruction_bm", "");

                            boolean hasThunderstormInText = textBm.toUpperCase(Locale.ROOT).contains("AMARAN RIBUT PETIR")
                                    || textBm.toUpperCase(Locale.ROOT).contains("RIBUT PETIR");

                            String chosenTitle = isMalay ? (titleBm.isEmpty() ? headingBm : titleBm)
                                    : (titleEn.isEmpty() ? wItem.optString("heading_en", titleBm) : titleEn);

                            if (hasThunderstormInText && !chosenTitle.toLowerCase(Locale.ROOT).contains("ribut petir")) {
                                alertTitle = (isMalay ? "Amaran Ribut Petir · " : "Thunderstorm Warning · ") + chosenTitle;
                            } else {
                                alertTitle = chosenTitle;
                            }

                            alertFullTitle = chosenTitle;
                            alertDetails = isMalay ? textBm : wItem.optString("text_en", textBm);
                            alertInstruction = isMalay ? instBm : wItem.optString("instruction_en", instBm);

                            if (!validTo.isEmpty() && !validTo.equals("null")) {
                                try {
                                    SimpleDateFormat sdfIn = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT);
                                    SimpleDateFormat sdfOut = new SimpleDateFormat("h:mm a, d MMM", Locale.US);
                                    Date exp = sdfIn.parse(validTo);
                                    if (exp != null) {
                                        String formatted = sdfOut.format(exp);
                                        if (isMalay) {
                                            formatted = formatted.replace("AM", "PG").replace("PM", "PTG");
                                        }
                                        alertTimeSpan = (isMalay ? "Sah sehingga: " : "Valid until: ") + formatted;
                                    }
                                } catch (Exception ignored) {}
                            }

                            alertActive = true;
                            alertSource = "MET Malaysia";
                            break;
                        }
                    } catch (Exception e) {
                        Log.w(TAG, "Failed parsing MET warnings: " + e.getMessage());
                    }
                }

                // 4. Fallback / Prediction: Check Open-Meteo hourly for incoming heavy rain / thunderstorm ("before heavy raining")
                if (!alertActive && wJson != null && wJson.has("hourly")) {
                    try {
                        JSONObject hourly = wJson.getJSONObject("hourly");
                        JSONArray hCodes = hourly.optJSONArray("weather_code");
                        JSONArray hRains = hourly.optJSONArray("precipitation_probability");

                        Calendar cal = Calendar.getInstance();
                        int curHour = cal.get(Calendar.HOUR_OF_DAY);

                        for (int offset = 1; offset <= 4; offset++) {
                            int checkHour = (curHour + offset) % 24;
                            int codeAtHour = hCodes != null ? hCodes.optInt(checkHour, -1) : -1;
                            int rainProbAtHour = hRains != null ? hRains.optInt(checkHour, 0) : 0;

                            boolean isThunderstorm = (codeAtHour >= 95 && codeAtHour <= 99);
                            boolean isHeavyRain = (codeAtHour >= 65 && codeAtHour <= 67) || codeAtHour == 82;
                            boolean isImminentRain = rainProbAtHour >= 75 && (codeAtHour >= 51 || codeAtHour >= 61);

                            if (isThunderstorm || isHeavyRain || isImminentRain) {
                                String timeStr = formatHourDisplay(checkHour, isMalay);
                                if (isThunderstorm) {
                                    alertTitle = isMalay ? ("Amaran Ribut Petir Dijangka (" + timeStr + ")")
                                            : ("Thunderstorm Warning Expected (" + timeStr + ")");
                                    alertDetails = isMalay ? ("Ramalan menjangkakan ribut petir berserta hujan lebat sekitar jam " + timeStr + ".")
                                            : ("Forecast expects thunderstorms with heavy rainfall around " + timeStr + ".");
                                    alertInstruction = isMalay ? "Waspada kilat petir dan angin kencang di luar premis."
                                            : "Be cautious of lightning strikes and strong winds outdoors.";
                                } else if (isHeavyRain) {
                                    alertTitle = isMalay ? ("Amaran Hujan Lebat Dijangka (" + timeStr + ")")
                                            : ("Heavy Rain Warning Expected (" + timeStr + ")");
                                    alertDetails = isMalay ? ("Ramalan cuaca menjangkakan hujan lebat sekitar jam " + timeStr + " (kebarangkalian " + rainProbAtHour + "%).")
                                            : ("Weather forecast predicts heavy rain around " + timeStr + " (" + rainProbAtHour + "% probability).");
                                    alertInstruction = isMalay ? "Sedia payung dan berhati-hati jalan raya licin."
                                            : "Prepare umbrellas and drive carefully on wet roads.";
                                } else {
                                    alertTitle = isMalay ? ("Kebarangkalian Hujan Tinggi (" + rainProbAtHour + "% pada " + timeStr + ")")
                                            : ("High Rain Chance (" + rainProbAtHour + "% at " + timeStr + ")");
                                    alertDetails = isMalay ? ("Kebarangkalian hujan meningkat sehingga " + rainProbAtHour + "% pada jam " + timeStr + ".")
                                            : ("Precipitation probability increases to " + rainProbAtHour + "% at " + timeStr + ".");
                                    alertInstruction = isMalay ? "Bawa payung jika keluar." : "Take an umbrella when going out.";
                                }
                                alertFullTitle = alertTitle;
                                alertTimeSpan = isMalay ? ("Jangkaan: Jam " + timeStr) : ("Expected: " + timeStr);
                                alertSource = "Open-Meteo";
                                alertActive = true;
                                break;
                            }
                        }
                    } catch (Exception e) {
                        Log.w(TAG, "Failed checking hourly heavy rain: " + e.getMessage());
                    }
                }

                // 5. Check if current weather code is thunderstorm / heavy rain
                if (!alertActive) {
                    if (code >= 95) {
                        alertTitle = isMalay ? "Amaran Ribut Petir Semasa" : "Current Thunderstorm Warning";
                        alertFullTitle = alertTitle;
                        alertDetails = isMalay ? "Ribut petir dan hujan lebat sedang dikesan di kawasan anda."
                                : "Thunderstorm and heavy rain currently detected in your area.";
                        alertInstruction = isMalay ? "Kekal di dalam bangunan dan elakkan aktiviti luar."
                                : "Stay indoors and avoid open outdoor areas.";
                        alertSource = "Open-Meteo";
                        alertActive = true;
                    } else if (code == 65 || code == 82) {
                        alertTitle = isMalay ? "Amaran Hujan Lebat Semasa" : "Current Heavy Rain Warning";
                        alertFullTitle = alertTitle;
                        alertDetails = isMalay ? "Hujan lebat sedang turun di kawasan anda." : "Heavy rain currently falling in your area.";
                        alertInstruction = isMalay ? "Pandu berhati-hati jika berada di jalan raya." : "Drive safely on wet roads.";
                        alertSource = "Open-Meteo";
                        alertActive = true;
                    }
                }

                if(!GlassApplication.online() || lat!=AppLocationManager.getLatitude(context)
                        || lon!=AppLocationManager.getLongitude(context))return;
                SharedPreferences.Editor edit = prefs.edit();
                if(wJson!=null) edit.putString(KEY_WEATHER_JSON,wJson.toString())
                        .putBoolean("daylight",current.optInt("is_day",1)==1).putInt(KEY_TEMP,temp).putInt(KEY_CODE,code).putLong(KEY_LAST_UPDATE,now);
                if(aqi>=0){
                    if(fallbackAqiJson!=null) edit.putString(KEY_AQI_JSON,fallbackAqiJson.toString());
                    else edit.remove(KEY_AQI_JSON);
                    edit.putLong(AIR_AT,now).putInt(KEY_AQI,aqi).putString(KEY_AQI_STATUS,aqiStatus)
                        .putString(KEY_AQI_PARAM,aqiParam).putString(KEY_AQI_STATION_PLACE,aqiPlace)
                        .putString(KEY_AQI_DATETIME,aqiDateTime).putBoolean(KEY_AQI_IS_JAS,isJas);
                }
                if(alertsValid || alertActive) edit.putBoolean(KEY_ALERT_ACTIVE,alertActive)
                    .putString(KEY_ALERT_TITLE,alertTitle).putString(KEY_ALERT_FULL_TITLE,alertFullTitle)
                    .putString(KEY_ALERT_TIME_SPAN,alertTimeSpan).putString(KEY_ALERT_DETAILS,alertDetails)
                    .putString(KEY_ALERT_INSTRUCTION,alertInstruction).putString(KEY_ALERT_SOURCE,alertSource)
                    .putLong(KEY_ALERT_TIMESTAMP,now);
                edit.apply();
                Log.i(TAG, "Finished weather refresh (JAS=" + isJas + ", IPU=" + aqi + ")");

                if (onUpdated != null) {
                    new Handler(Looper.getMainLooper()).post(onUpdated);
                }
            } catch (Exception e) {
                Log.w(TAG, "Weather/AQI sync error: " + e.getMessage());
            } finally { busy.set(false); }
        }, "weather-aqi-sync").start();
    }

    /** Formats a clean Spannable UI string for the Home screen: "⛅ 29° Cerah  •  IPU 112 Tidak Sihat" */
    static HomeWeather.Line homeLine(Context ctx){
        SharedPreferences p=ctx.getSharedPreferences(PREFS_NAME,0);
        boolean weather=fresh(p,KEY_LAST_UPDATE),air=fresh(p,AIR_AT);
        boolean ms=!"en".equals(AppLanguage.getLanguage(ctx));
        int code=p.getInt(KEY_CODE,0),aqi=p.getInt(KEY_AQI,-1);
        String sky=weather?p.getInt(KEY_TEMP,0)+"°  "+getWeatherCondition(code,ms):"";
        String index=air?(p.getBoolean(KEY_AQI_IS_JAS,false)?(ms?"IPU ":"API "):"US AQI ")+aqi:"";
        return new HomeWeather.Line(sky,index,getAqiColor(aqi),weather?HomeWeather.icon(code,p.getBoolean("daylight",true)):0);
    }

    static CharSequence getFormatted(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        int temp = prefs.getInt(KEY_TEMP, 0);
        int code = prefs.getInt(KEY_CODE, 2);
        int aqi = prefs.getInt(KEY_AQI, -1);

        boolean isMalay = AppLanguage.LANG_MS.equals(AppLanguage.getLanguage(context))
                || AppLanguage.LANG_ID.equals(AppLanguage.getLanguage(context))
                || Locale.getDefault().getLanguage().startsWith("ms")
                || Locale.getDefault().getLanguage().startsWith("in")
                || Locale.getDefault().getLanguage().startsWith("id");

        String icon = getWeatherIcon(code);
        String condition = getWeatherCondition(code, isMalay);

        String aqiStatus = prefs.getString(KEY_AQI_STATUS, getAqiStatus(aqi, isMalay));
        // Translate status if Malay
        if (isMalay) {
            aqiStatus = translateAqiStatus(aqiStatus);
        }
        int aqiColor = getAqiColor(aqi);

        SpannableStringBuilder sb = new SpannableStringBuilder();

        boolean weatherOk=fresh(prefs,KEY_LAST_UPDATE),airOk=fresh(prefs,AIR_AT);
        if(!weatherOk && !airOk)return "—";
        if(!weatherOk)return (isMalay?"IPU ":"API ")+aqi+" "+aqiStatus;
        // Weather: e.g. "⛅ 29° Cerah"
        int startWeather = sb.length();
        sb.append(icon).append(" ").append(String.valueOf(temp)).append("° ").append(condition);
        sb.setSpan(new ForegroundColorSpan(0xFFFFFFFF), startWeather, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new StyleSpan(Typeface.BOLD), startWeather, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        if(!airOk)return sb;
        // Separator: "  •  "
        int startDot = sb.length();
        sb.append("  •  ");
        sb.setSpan(new ForegroundColorSpan(Design.ink(0x80)), startDot, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        // Air Quality: "IPU 112 Tidak Sihat"
        int startAqi = sb.length();
        String prefix = isMalay ? "IPU " : "API ";
        sb.append(prefix).append(String.valueOf(aqi)).append(" ").append(aqiStatus);
        sb.setSpan(new ForegroundColorSpan(aqiColor), startAqi, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sb.setSpan(new StyleSpan(Typeface.BOLD), startAqi, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        return sb;
    }

    /** Returns full weather model for WeatherActivity dashboard. */
    static FullWeather getFullWeather(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if(!prefs.contains(KEY_LAST_UPDATE))return null;
        String wStr = prefs.getString(KEY_WEATHER_JSON, null);
        String aStr = prefs.getString(KEY_AQI_JSON, null);

        int temp = prefs.getInt(KEY_TEMP, 0);
        int apparentTemp = -999;
        int code = prefs.getInt(KEY_CODE, 2);
        int highTemp = -999;
        int lowTemp = -999;
        int humidity = -1;
        int windSpeed = -1, gusts=-1, direction=-1;
        int uvIndex = -1;
        int rainChanceToday = -1;
        int pressure = -1;
        String sunrise = "—";
        String sunset = "—";

        List<HourlyItem> hourly = new ArrayList<>();
        List<DailyItem> daily = new ArrayList<>();

        if (wStr != null) {
            try {
                JSONObject wJson = new JSONObject(wStr);

                if (wJson.has("current")) {
                    JSONObject curr = wJson.getJSONObject("current");
                    temp = (int) Math.round(curr.optDouble("temperature_2m", temp));
                    apparentTemp = (int) Math.round(curr.optDouble("apparent_temperature", apparentTemp));
                    code = curr.optInt("weather_code", code);
                    boolean day = curr.optInt("is_day", 1) == 1;
                    double precip = curr.optDouble("precipitation", 0.0);
                    double rain = curr.optDouble("rain", 0.0);
                    // Tropical Calibration: Filter false daytime drizzle when actual rain < 0.5mm
                    if (day && code >= 51 && code <= 55 && precip < 0.5 && rain < 0.4) {
                        code = 2; // Partly sunny / Sebahagian Cerah
                    }
                    humidity = (int) Math.round(curr.optDouble("relative_humidity_2m", humidity));
                    windSpeed = (int) Math.round(curr.optDouble("wind_speed_10m", windSpeed));
                    gusts=curr.optInt("wind_gusts_10m",-1);
                    direction=curr.optInt("wind_direction_10m",-1);
                    if (curr.has("surface_pressure")) {
                        pressure = (int) Math.round(curr.optDouble("surface_pressure", pressure));
                    }
                }

                JSONObject hJson = wJson.optJSONObject("hourly");
                JSONArray hTimes = hJson != null ? hJson.optJSONArray("time") : null;
                JSONArray hTemps = hJson != null ? hJson.optJSONArray("temperature_2m") : null;
                JSONArray hRains = hJson != null ? hJson.optJSONArray("precipitation_probability") : null;
                JSONArray hCodes = hJson != null ? hJson.optJSONArray("weather_code") : null;

                if (wJson.has("daily")) {
                    JSONObject d = wJson.getJSONObject("daily");
                    JSONArray maxTemps = d.optJSONArray("temperature_2m_max");
                    JSONArray minTemps = d.optJSONArray("temperature_2m_min");
                    JSONArray rains = d.optJSONArray("precipitation_probability_max");
                    JSONArray uvs = d.optJSONArray("uv_index_max");
                    JSONArray sunrises = d.optJSONArray("sunrise");
                    JSONArray sunsets = d.optJSONArray("sunset");
                    JSONArray days = d.optJSONArray("time");
                    JSONArray dailyCodes = d.optJSONArray("weather_code");

                    if (maxTemps != null && maxTemps.length() > 0) highTemp = (int) Math.round(maxTemps.optDouble(0, highTemp));
                    if (minTemps != null && minTemps.length() > 0) lowTemp = (int) Math.round(minTemps.optDouble(0, lowTemp));
                    if (rains != null && rains.length() > 0) rainChanceToday = rains.optInt(0, rainChanceToday);
                    if (uvs != null && uvs.length() > 0) uvIndex = (int) Math.round(uvs.optDouble(0, uvIndex));
                    if (sunrises != null && sunrises.length() > 0) sunrise = formatSunTime(sunrises.optString(0, sunrise));
                    if (sunsets != null && sunsets.length() > 0) sunset = formatSunTime(sunsets.optString(0, sunset));

                    // Parse 7 days with their 8-point hourly curves (Google Weather style: every 3h)
                    if (days != null) {
                        int len = Math.min(7, days.length());
                        for (int i = 0; i < len; i++) {
                            if(maxTemps==null || minTemps==null || rains==null || dailyCodes==null ||
                                    maxTemps.isNull(i) || minTemps.isNull(i) || rains.isNull(i) || dailyCodes.isNull(i)) break;
                            String dayStr = days.optString(i, "");
                            String dayLabel = i == 0 ? formatTodayLabel(context) : formatDayName(dayStr, context);
                            int c = dailyCodes.getInt(i);
                            int mx = (int)Math.round(maxTemps.getDouble(i));
                            int mn = (int)Math.round(minTemps.getDouble(i));
                            int r = rains.getInt(i);

                            List<HourlyItem> dayHourly = new ArrayList<>();
                            if (hTimes != null && hTemps != null) {
                                int dayStartIdx = i * 24;
                                for (int step = 0; step < 8; step++) {
                                    int hIdx = dayStartIdx + (step * 3);
                                    if (hIdx < hTimes.length() && !hTemps.isNull(hIdx) && hCodes!=null && !hCodes.isNull(hIdx) && hRains!=null && !hRains.isNull(hIdx)) {
                                        int hour = step * 3;
                                        String label = formatHourLabel(hour);
                                        int t = (int) Math.round(hTemps.getDouble(hIdx));
                                        int hc = hCodes.getInt(hIdx);
                                        int hr = hRains.getInt(hIdx);
                                        dayHourly.add(new HourlyItem(label, getWeatherIcon(hc), t, hr));
                                    }
                                }
                            }
                            daily.add(new DailyItem(dayLabel, getWeatherIcon(c), mx, mn, r, c, dayHourly));
                        }
                    }
                }

                if (hTimes != null && hTemps != null) {
                    Calendar nowCal = Calendar.getInstance();
                    int currentHour = nowCal.get(Calendar.HOUR_OF_DAY);
                    int count = 0;
                    for (int i = 0; i < hTimes.length() && count < 12; i++) {
                        if(hTemps.isNull(i) || hCodes==null || hCodes.isNull(i) || hRains==null || hRains.isNull(i)) continue;
                        String tStr = hTimes.optString(i, "");
                        if (tStr.contains("T")) {
                            int hour = Integer.parseInt(tStr.substring(tStr.indexOf('T') + 1, tStr.indexOf(':')));
                            if (count > 0 || hour >= currentHour) {
                                String label = count == 0 ? "Now" : formatHourLabel(hour);
                                int t = (int) Math.round(hTemps.getDouble(i));
                                int c = hCodes.getInt(i);
                                int r = hRains.getInt(i);
                                hourly.add(new HourlyItem(label, getWeatherIcon(c), t, r));
                                count++;
                            }
                        }
                    }
                }
            } catch (Exception e) {
                Log.w(TAG, "Failed parsing weather json: " + e.getMessage());
            }
        }

        // Air Quality
        int aqi = prefs.getInt(KEY_AQI, -1);
        boolean isJas = prefs.getBoolean(KEY_AQI_IS_JAS, true);
        String aqiStatus = prefs.getString(KEY_AQI_STATUS, "Sederhana");
        String aqiParam = prefs.getString(KEY_AQI_PARAM, "PM2.5");
        String stationPlace = prefs.getString(KEY_AQI_STATION_PLACE, AppLocationManager.getStationPlace(context));
        String stationId = AppLocationManager.getStationId(context);
        String locationName = AppLocationManager.getLocationName(context).toUpperCase(Locale.ROOT);

        double pm25 = Double.NaN;
        double pm10 = Double.NaN;

        boolean isMalay = AppLanguage.LANG_MS.equals(AppLanguage.getLanguage(context))
                || AppLanguage.LANG_ID.equals(AppLanguage.getLanguage(context))
                || Locale.getDefault().getLanguage().startsWith("ms")
                || Locale.getDefault().getLanguage().startsWith("in")
                || Locale.getDefault().getLanguage().startsWith("id");
        if (isMalay) {
            aqiStatus = translateAqiStatus(aqiStatus);
        }
        int aqiColor = getAqiColor(aqi);

        String updated = ReadingPolicy.stamp(prefs.getLong(KEY_LAST_UPDATE,0));

        return new FullWeather(locationName, stationId, stationPlace, isJas, temp, apparentTemp,
                getWeatherCondition(code, isMalay), getWeatherIcon(code),
                highTemp, lowTemp, humidity, windSpeed, gusts, direction, uvIndex, rainChanceToday,
                sunrise, sunset, aqi, aqiStatus, aqiColor, aqiParam, pm25, pm10,
                pressure, updated, hourly, daily);
    }

    private static String translateAqiStatus(String status) {
        if (status == null) return "Sederhana";
        String s = status.toLowerCase(Locale.ROOT);
        if (s.contains("good") || s.contains("baik")) return "Baik";
        if (s.contains("moderate") || s.contains("sederhana")) return "Sederhana";
        if (s.contains("very unhealthy") || s.contains("sangat")) return "Sangat Tidak Sihat";
        if (s.contains("unhealthy") || s.contains("tidak sihat")) return "Tidak Sihat";
        if (s.contains("hazardous") || s.contains("bahaya")) return "Berbahaya";
        return status;
    }

    private static String formatSunTime(String isoTime) {
        try {
            if (isoTime.contains("T")) {
                String[] parts = isoTime.substring(isoTime.indexOf('T') + 1).split(":");
                int h = Integer.parseInt(parts[0]);
                int m = Integer.parseInt(parts[1]);
                String ampm = h < 12 ? "AM" : "PM";
                int hh = h % 12 == 0 ? 12 : h % 12;
                return String.format(Locale.ROOT, "%d:%02d %s", hh, m, ampm);
            }
        } catch (Exception ignored) {
        }
        return "6:54 AM";
    }

    private static String formatTodayLabel(Context context) {
        boolean isMalay = AppLanguage.LANG_MS.equals(AppLanguage.getLanguage(context))
                || AppLanguage.LANG_ID.equals(AppLanguage.getLanguage(context))
                || Locale.getDefault().getLanguage().startsWith("ms")
                || Locale.getDefault().getLanguage().startsWith("in")
                || Locale.getDefault().getLanguage().startsWith("id");
        boolean isPt = Locale.getDefault().getLanguage().startsWith("pt");
        if (isMalay) return "Hari ini";
        if (isPt) return "Hoje";
        return "Today";
    }

    private static String formatDayName(String ymd, Context context) {
        try {
            SimpleDateFormat inFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
            Date d = inFmt.parse(ymd);
            if (d != null) {
                boolean isMalay = AppLanguage.LANG_MS.equals(AppLanguage.getLanguage(context))
                        || AppLanguage.LANG_ID.equals(AppLanguage.getLanguage(context))
                        || Locale.getDefault().getLanguage().startsWith("ms")
                        || Locale.getDefault().getLanguage().startsWith("in")
                        || Locale.getDefault().getLanguage().startsWith("id");

                Calendar cal = Calendar.getInstance();
                cal.setTime(d);
                int dayOfWeek = cal.get(Calendar.DAY_OF_WEEK);
                if (isMalay) {
                    switch (dayOfWeek) {
                        case Calendar.SUNDAY: return "Ahad";
                        case Calendar.MONDAY: return "Isnin";
                        case Calendar.TUESDAY: return "Selasa";
                        case Calendar.WEDNESDAY: return "Rabu";
                        case Calendar.THURSDAY: return "Khamis";
                        case Calendar.FRIDAY: return "Jumaat";
                        case Calendar.SATURDAY: return "Sabtu";
                    }
                }

                SimpleDateFormat outFmt = new SimpleDateFormat("EEEE", Locale.getDefault());
                String name = outFmt.format(d);
                if (name != null && name.length() > 0) {
                    return Character.toUpperCase(name.charAt(0)) + name.substring(1);
                }
            }
        } catch (Exception ignored) {
        }
        return ymd;
    }

    private static String formatHourLabel(int hour24) {
        String ampm = hour24 < 12 ? "AM" : "PM";
        int hh = hour24 % 12 == 0 ? 12 : hour24 % 12;
        return hh + " " + ampm;
    }

    private static String getWeatherCondition(int code, boolean isMalay) {
        switch (code) {
            case 0:
                return isMalay ? "Cerah" : "Clear sky";
            case 1:
                return isMalay ? "Cerah Berawan" : "Mainly clear";
            case 2:
                return isMalay ? "Sebahagiannya mendung" : "Mostly cloudy";
            case 3:
                return isMalay ? "Mendung" : "Overcast";
            case 45:
            case 48:
                return isMalay ? "Berkabus / Jerebu" : "Fog / Haze";
            case 51:
            case 53:
            case 55:
            case 56:
            case 57:
                return isMalay ? "Gerimis" : "Drizzle";
            case 61:
            case 63:
            case 65:
                return isMalay ? "Hujan" : "Rain";
            case 80:
            case 81:
            case 82:
                return isMalay ? "Hujan Lebat" : "Heavy rain";
            case 95:
            case 96:
            case 99:
                return isMalay ? "Ribut Petir" : "Thunderstorm";
            default:
                return isMalay ? "Cerah" : "Fair";
        }
    }

    private static String getWeatherIcon(int code) {
        switch (code) {
            case 0:
                return "☀️";
            case 1:
            case 2:
                return "⛅";
            case 3:
                return "☁️";
            case 45:
            case 48:
                return "🌫️";
            case 51:
            case 53:
            case 55:
                return "🌦️";
            case 61:
            case 63:
            case 65:
                return "🌧️";
            case 80:
            case 81:
            case 82:
                return "⛈️";
            case 95:
            case 96:
            case 99:
                return "⚡";
            default:
                return "⛅";
        }
    }

    private static String getAqiStatus(int aqi, boolean isMalay) {
        if (aqi <= 50) return isMalay ? "Baik" : "Good";
        if (aqi <= 100) return isMalay ? "Sederhana" : "Moderate";
        if (aqi <= 200) return isMalay ? "Tidak Sihat" : "Unhealthy";
        if (aqi <= 300) return isMalay ? "Sangat Tidak Sihat" : "Very Unhealthy";
        return isMalay ? "Berbahaya" : "Hazardous";
    }

    private static int getAqiColor(int aqi) {
        if (aqi <= 50) return 0xFF4ADE80;  // Green (Baik)
        if (aqi <= 100) return 0xFF38BDF8; // Sky Blue (Sederhana)
        if (aqi <= 200) return 0xFFFB923C; // Orange (Tidak Sihat)
        if (aqi <= 300) return 0xFFEF4444; // Red (Sangat Tidak Sihat)
        return 0xFF991B1B;                 // Maroon (Berbahaya)
    }

    static WeatherAlert getLastAlert(Context context) {
        if (context == null) return null;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        boolean active = prefs.getBoolean(KEY_ALERT_ACTIVE, false);
        String title = prefs.getString(KEY_ALERT_TITLE, "");
        if (!fresh(prefs,KEY_ALERT_TIMESTAMP) || !active || title.isEmpty()) {
            return null;
        }
        String fullTitle = prefs.getString(KEY_ALERT_FULL_TITLE, title);
        String timeSpan = prefs.getString(KEY_ALERT_TIME_SPAN, "");
        String details = prefs.getString(KEY_ALERT_DETAILS, "");
        String instruction = prefs.getString(KEY_ALERT_INSTRUCTION, "");
        String source = prefs.getString(KEY_ALERT_SOURCE, "MET Malaysia");
        long timestamp = prefs.getLong(KEY_ALERT_TIMESTAMP, 0);
        return new WeatherAlert(active, title, fullTitle, timeSpan, details, instruction, source, timestamp);
    }

    static WeatherAlert getTestAlert(Context context) {
        boolean isMalay = context == null || AppLanguage.LANG_MS.equals(AppLanguage.getLanguage(context))
                || AppLanguage.LANG_ID.equals(AppLanguage.getLanguage(context))
                || Locale.getDefault().getLanguage().startsWith("ms")
                || Locale.getDefault().getLanguage().startsWith("in")
                || Locale.getDefault().getLanguage().startsWith("id");
        return new WeatherAlert(
                true,
                isMalay ? "Amaran Ribut Petir · Amaran Angin Kencang dan Laut Bergelora"
                        : "Thunderstorm Warning · Strong Winds & Rough Seas Warning",
                isMalay ? "Amaran Ribut Petir & Angin Kencang" : "Thunderstorm & Strong Winds Warning",
                isMalay ? "Sah sehingga: 2:00 PTG (3 Nov 2026)" : "Valid until: 2:00 PM (3 Nov 2026)",
                isMalay ? "Ribut petir, hujan lebat dan angin kencang dijangka berlaku di beberapa kawasan perairan dan daratan."
                        : "Thunderstorms, heavy rain and strong winds are expected over land and coastal waters.",
                isMalay ? "Keadaan angin kencang dan laut bergelora ini adalah berbahaya kepada bot-bot kecil. Sila ambil langkah berjaga-jaga."
                        : "Conditions of strong winds and rough seas are dangerous to small vessels. Please take necessary precautions.",
                "MET Malaysia",
                System.currentTimeMillis()
        );
    }

    private static String formatHourDisplay(int hour24, boolean isMalay) {
        int h12 = hour24 % 12;
        if (h12 == 0) h12 = 12;
        String period;
        if (hour24 < 12) {
            period = isMalay ? "PG" : "AM";
        } else if (hour24 < 14) {
            period = isMalay ? "TGH" : "PM";
        } else if (hour24 < 19) {
            period = isMalay ? "PTG" : "PM";
        } else {
            period = isMalay ? "MLM" : "PM";
        }
        return h12 + ":00 " + period;
    }

    static String fetchJsonText(String urlStr) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            GlassApplication.requireOnline();
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(6000);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
            conn.setRequestProperty("Accept", "application/json, text/plain, */*");
            if (conn.getResponseCode() == 200) {
                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();
                return sb.toString();
            }
        } catch (Exception e) {
            Log.w(TAG, "Weather request failed: " + e.getClass().getSimpleName());
        } finally {
            if (conn != null) conn.disconnect();
        }
        return null;
    }

    private static JSONObject fetchJson(String urlStr) {
        String text = fetchJsonText(urlStr);
        if (text != null && !text.isEmpty()) {
            try {
                return new JSONObject(text);
            } catch (Exception e) {
                Log.w(TAG, "fetchJson parse error for " + urlStr + ": " + e.getMessage());
            }
        }
        return null;
    }
}

package com.example.stylemate.logic;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

public class UserPrefs {
    private static final String PREFS_NAME = "stylemate_prefs";
    private static final String KEY_CITY = "city";
    private static final String KEY_USE_LIVE_WEATHER = "use_live_weather";
    private static final String KEY_MANUAL_TEMP = "manual_temp";
    private static final String KEY_MANUAL_RAIN = "manual_rain";
    private static final String KEY_STYLE_KEYWORDS = "style_keywords";
    private static final String KEY_REMINDER_ENABLED = "reminder_enabled";
    private static final String KEY_REMINDER_HOUR = "reminder_hour";
    private static final String KEY_REMINDER_MINUTE = "reminder_minute";
    private static final String KEY_LAST_OCCASION = "last_occasion";
    private static final String KEY_LAST_TEMP = "last_temp";
    private static final String KEY_LAST_RAIN = "last_rain";
    private static final String KEY_HAS_LAST_WEATHER = "has_last_weather";
    private static final String KEY_INDOOR_AC = "indoor_ac_mode";
    private static final String KEY_PACKING_TRIP = "packing_trip_type";

    private final SharedPreferences prefs;

    public UserPrefs(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public String getCity() {
        return prefs.getString(KEY_CITY, "Macao");
    }

    public void setCity(String city) {
        prefs.edit().putString(KEY_CITY, city == null || city.trim().isEmpty() ? "Macao" : city.trim()).apply();
    }

    public boolean isUseLiveWeather() {
        return prefs.getBoolean(KEY_USE_LIVE_WEATHER, true);
    }

    public void setUseLiveWeather(boolean useLive) {
        prefs.edit().putBoolean(KEY_USE_LIVE_WEATHER, useLive).apply();
    }

    public int getManualTempC() {
        return prefs.getInt(KEY_MANUAL_TEMP, 20);
    }

    public void setManualTempC(int tempC) {
        prefs.edit().putInt(KEY_MANUAL_TEMP, tempC).apply();
    }

    public boolean isManualRaining() {
        return prefs.getBoolean(KEY_MANUAL_RAIN, false);
    }

    public void setManualRaining(boolean raining) {
        prefs.edit().putBoolean(KEY_MANUAL_RAIN, raining).apply();
    }

    public String getStyleKeywordsRaw() {
        return prefs.getString(KEY_STYLE_KEYWORDS, "minimal, commute, comfortable");
    }

    public void setStyleKeywordsRaw(String raw) {
        prefs.edit().putString(KEY_STYLE_KEYWORDS, raw == null ? "" : raw.trim()).apply();
    }

    public List<String> getStyleKeywordList() {
        List<String> list = new ArrayList<>();
        String raw = getStyleKeywordsRaw();
        if (raw.isEmpty()) return list;
        for (String part : raw.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) list.add(trimmed);
        }
        return list;
    }

    public boolean isReminderEnabled() {
        return prefs.getBoolean(KEY_REMINDER_ENABLED, false);
    }

    public void setReminderEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_REMINDER_ENABLED, enabled).apply();
    }

    public int getReminderHour() {
        return prefs.getInt(KEY_REMINDER_HOUR, 8);
    }

    public int getReminderMinute() {
        return prefs.getInt(KEY_REMINDER_MINUTE, 0);
    }

    public void setReminderTime(int hour, int minute) {
        prefs.edit()
                .putInt(KEY_REMINDER_HOUR, hour)
                .putInt(KEY_REMINDER_MINUTE, minute)
                .apply();
    }

    public String getLastOccasion() {
        return prefs.getString(KEY_LAST_OCCASION, "COMMUTE");
    }

    public void setLastOccasion(String occasion) {
        prefs.edit().putString(KEY_LAST_OCCASION, occasion).apply();
    }

    public void saveLastWeather(double tempC, boolean raining) {
        prefs.edit()
                .putInt(KEY_LAST_TEMP, (int) Math.round(tempC))
                .putBoolean(KEY_LAST_RAIN, raining)
                .putBoolean(KEY_HAS_LAST_WEATHER, true)
                .apply();
    }

    public int getActiveTempC() {
        if (isUseLiveWeather() && prefs.getBoolean(KEY_HAS_LAST_WEATHER, false)) {
            return prefs.getInt(KEY_LAST_TEMP, getManualTempC());
        }
        return getManualTempC();
    }

    public boolean isActiveRaining() {
        if (isUseLiveWeather() && prefs.getBoolean(KEY_HAS_LAST_WEATHER, false)) {
            return prefs.getBoolean(KEY_LAST_RAIN, isManualRaining());
        }
        return isManualRaining();
    }

    public boolean isIndoorAcMode() {
        return prefs.getBoolean(KEY_INDOOR_AC, false);
    }

    public void setIndoorAcMode(boolean enabled) {
        prefs.edit().putBoolean(KEY_INDOOR_AC, enabled).apply();
    }

    public String getPackingTripType() {
        return prefs.getString(KEY_PACKING_TRIP, "2-Day Zhuhai / HK Weekend");
    }

    public void setPackingTripType(String tripType) {
        prefs.edit().putString(KEY_PACKING_TRIP, tripType).apply();
    }
}

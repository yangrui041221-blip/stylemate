package com.example.stylemate.logic;

import com.example.stylemate.model.DayForecast;
import com.example.stylemate.model.WeatherInfo;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Fetches free, no-key weather data from Open-Meteo and falls back cleanly
 * to manual or baseline settings whenever the device is offline.
 */
public class WeatherClient {
    private static final int TIMEOUT_MS = 6000;
    private static final Set<Integer> WET_CODES = new HashSet<>(Arrays.asList(
            51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 71, 73, 75, 77, 80, 81, 82, 85, 86, 95, 96, 99
    ));

    public static WeatherInfo fetchByCity(String city, double fallbackTempC, boolean fallbackRain) {
        String safeCity = (city == null || city.trim().isEmpty()) ? "Macao" : city.trim();
        try {
            String encoded = URLEncoder.encode(safeCity, "UTF-8");
            String geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name="
                    + encoded + "&count=1&language=en&format=json";
            JSONObject geoJson = getJson(geoUrl);
            JSONArray results = geoJson.optJSONArray("results");
            if (results == null || results.length() == 0) {
                return new WeatherInfo(safeCity, fallbackTempC, fallbackRain,
                        WeatherInfo.SOURCE_FALLBACK,
                        "City not found online; using saved weather values.");
            }
            JSONObject match = results.getJSONObject(0);
            double lat = match.getDouble("latitude");
            double lon = match.getDouble("longitude");
            String resolvedName = match.optString("name", safeCity);
            String country = match.optString("country", "");
            String displayCity = country.isEmpty() || country.equalsIgnoreCase(resolvedName)
                    ? resolvedName : (resolvedName + ", " + country);

            return fetchForecast(displayCity, lat, lon, WeatherInfo.SOURCE_LIVE,
                    "Live weather from Open-Meteo");
        } catch (Exception e) {
            return new WeatherInfo(safeCity, fallbackTempC, fallbackRain,
                    WeatherInfo.SOURCE_FALLBACK,
                    "Offline fallback (could not reach Open-Meteo)");
        }
    }

    public static WeatherInfo fetchByCoordinates(double lat, double lon, String label,
                                                 double fallbackTempC, boolean fallbackRain) {
        String cityLabel = (label == null || label.isEmpty()) ? "Current Location" : label;
        try {
            return fetchForecast(cityLabel, lat, lon, WeatherInfo.SOURCE_GPS,
                    String.format(Locale.US, "GPS weather (%.2f, %.2f) via Open-Meteo", lat, lon));
        } catch (Exception e) {
            return new WeatherInfo(cityLabel, fallbackTempC, fallbackRain,
                    WeatherInfo.SOURCE_FALLBACK,
                    "GPS detected, but weather server unreachable; using saved values.");
        }
    }

    private static WeatherInfo fetchForecast(String city, double lat, double lon,
                                             String source, String note) throws Exception {
        String url = "https://api.open-meteo.com/v1/forecast?latitude=" + lat
                + "&longitude=" + lon
                + "&current=temperature_2m,precipitation,rain,showers,weather_code"
                + "&timezone=auto&forecast_days=1";
        JSONObject forecast = getJson(url);
        JSONObject current = forecast.getJSONObject("current");
        double tempC = Math.round(current.getDouble("temperature_2m") * 10.0) / 10.0;
        double precipitation = current.optDouble("precipitation", 0.0);
        double rain = current.optDouble("rain", 0.0);
        double showers = current.optDouble("showers", 0.0);
        int code = current.optInt("weather_code", 0);
        boolean isRaining = precipitation > 0.0 || rain > 0.0 || showers > 0.0 || WET_CODES.contains(code);

        return new WeatherInfo(city, tempC, isRaining, source, note);
    }

    public static List<DayForecast> fetchThreeDayForecast(String city, double fallbackTempC, boolean fallbackRain) {
        String safeCity = (city == null || city.trim().isEmpty()) ? "Macao" : city.trim();
        String[] defaultOccasions = {"COMMUTE", "EVERYDAY", "WEEKEND"};
        try {
            String encoded = URLEncoder.encode(safeCity, "UTF-8");
            String geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name="
                    + encoded + "&count=1&language=en&format=json";
            JSONObject geoJson = getJson(geoUrl);
            JSONArray results = geoJson.optJSONArray("results");
            if (results == null || results.length() == 0) {
                return buildFallbackForecast(fallbackTempC, fallbackRain, defaultOccasions);
            }
            JSONObject match = results.getJSONObject(0);
            double lat = match.getDouble("latitude");
            double lon = match.getDouble("longitude");

            String url = "https://api.open-meteo.com/v1/forecast?latitude=" + lat
                    + "&longitude=" + lon
                    + "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max,weather_code"
                    + "&timezone=auto&forecast_days=3";
            JSONObject json = getJson(url);
            JSONObject daily = json.getJSONObject("daily");
            JSONArray times = daily.getJSONArray("time");
            JSONArray maxTemps = daily.getJSONArray("temperature_2m_max");
            JSONArray minTemps = daily.getJSONArray("temperature_2m_min");
            JSONArray rainProbs = daily.optJSONArray("precipitation_probability_max");
            JSONArray codes = daily.optJSONArray("weather_code");

            List<DayForecast> days = new ArrayList<>();
            String[] prefixes = {"Today", "Tomorrow", "Day 3"};
            int count = Math.min(3, times.length());
            for (int i = 0; i < count; i++) {
                String rawDate = times.optString(i, "");
                String shortDate = rawDate.length() >= 10 ? rawDate.substring(5) : rawDate;
                String label = prefixes[i] + (shortDate.isEmpty() ? "" : " (" + shortDate + ")");
                double minT = Math.round(minTemps.getDouble(i));
                double maxT = Math.round(maxTemps.getDouble(i));
                int prob = rainProbs != null ? rainProbs.optInt(i, 0) : 0;
                int code = codes != null ? codes.optInt(i, 0) : 0;
                boolean wet = prob >= 45 || WET_CODES.contains(code);
                days.add(new DayForecast(label, minT, maxT, prob, wet, defaultOccasions[i]));
            }
            if (!days.isEmpty()) {
                return days;
            }
        } catch (Exception ignored) {
        }
        return buildFallbackForecast(fallbackTempC, fallbackRain, defaultOccasions);
    }

    public static List<DayForecast> buildFallbackForecast(double baseTempC, boolean baseRain, String[] occasions) {
        List<DayForecast> list = new ArrayList<>();
        double t = Math.round(baseTempC);
        list.add(new DayForecast("Today (Offline)", t - 2, t + 2, baseRain ? 70 : 15, baseRain, occasions[0]));
        list.add(new DayForecast("Tomorrow (Est.)", t - 3, t + 1, 30, false, occasions[1]));
        list.add(new DayForecast("Day 3 (Est.)", t - 1, t + 3, baseRain ? 55 : 20, baseRain, occasions[2]));
        return list;
    }

    private static JSONObject getJson(String urlStr) throws Exception {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(TIMEOUT_MS);
            conn.setReadTimeout(TIMEOUT_MS);
            conn.setRequestProperty("Accept", "application/json");

            int status = conn.getResponseCode();
            if (status < 200 || status >= 300) {
                throw new Exception("HTTP " + status);
            }
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            reader.close();
            return new JSONObject(sb.toString());
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
    }
}

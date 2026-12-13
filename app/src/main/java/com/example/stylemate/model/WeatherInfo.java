package com.example.stylemate.model;

public class WeatherInfo {
    public static final String SOURCE_LIVE = "live";
    public static final String SOURCE_GPS = "gps";
    public static final String SOURCE_MANUAL = "manual";
    public static final String SOURCE_FALLBACK = "fallback";

    private String city;
    private double temperatureC;
    private boolean raining;
    private String source;
    private String summary;
    private String note;

    public WeatherInfo(String city, double temperatureC, boolean raining, String source, String note) {
        this.city = city;
        this.temperatureC = temperatureC;
        this.raining = raining;
        this.source = source;
        this.note = note;
        this.summary = buildSummary(temperatureC, raining);
    }

    public static String buildSummary(double temperatureC, boolean raining) {
        if (raining && temperatureC <= 14.0) {
            return "Cool and rainy — bring a warm outer layer and easy-care shoes.";
        }
        if (raining) {
            return "Rain expected — darker bottoms and water-friendly shoes are safer.";
        }
        if (temperatureC >= 27.0) {
            return "Warm and humid — lighter breathable fabrics work best today.";
        }
        if (temperatureC <= 14.0) {
            return "Chilly outside — layering with a knit or coat is recommended.";
        }
        return "Mild weather — comfortable for smart layering or indoor AC.";
    }

    public String getCity() {
        return city;
    }

    public double getTemperatureC() {
        return temperatureC;
    }

    public boolean isRaining() {
        return raining;
    }

    public String getSource() {
        return source;
    }

    public String getSummary() {
        return summary;
    }

    public String getNote() {
        return note;
    }
}

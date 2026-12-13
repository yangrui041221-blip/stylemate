package com.example.stylemate.model;

public class WearLogEntry {
    private long id;
    private String outfitTitle;
    private String occasion;
    private String garmentIdsCsv;
    private double temperatureC;
    private boolean raining;
    private long wornAt;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getOutfitTitle() {
        return outfitTitle;
    }

    public void setOutfitTitle(String outfitTitle) {
        this.outfitTitle = outfitTitle;
    }

    public String getOccasion() {
        return occasion;
    }

    public void setOccasion(String occasion) {
        this.occasion = occasion;
    }

    public String getGarmentIdsCsv() {
        return garmentIdsCsv;
    }

    public void setGarmentIdsCsv(String garmentIdsCsv) {
        this.garmentIdsCsv = garmentIdsCsv;
    }

    public double getTemperatureC() {
        return temperatureC;
    }

    public void setTemperatureC(double temperatureC) {
        this.temperatureC = temperatureC;
    }

    public boolean isRaining() {
        return raining;
    }

    public void setRaining(boolean raining) {
        this.raining = raining;
    }

    public long getWornAt() {
        return wornAt;
    }

    public void setWornAt(long wornAt) {
        this.wornAt = wornAt;
    }
}

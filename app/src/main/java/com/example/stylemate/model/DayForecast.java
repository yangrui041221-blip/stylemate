package com.example.stylemate.model;

public class DayForecast {
    private String dateLabel;
    private double minTempC;
    private double maxTempC;
    private int rainProbPercent;
    private boolean raining;
    private String occasion;
    private OutfitRecommendation plannedOutfit;

    public DayForecast(String dateLabel, double minTempC, double maxTempC,
                       int rainProbPercent, boolean raining, String occasion) {
        this.dateLabel = dateLabel;
        this.minTempC = minTempC;
        this.maxTempC = maxTempC;
        this.rainProbPercent = rainProbPercent;
        this.raining = raining;
        this.occasion = occasion;
    }

    public String getDateLabel() {
        return dateLabel;
    }

    public double getMinTempC() {
        return minTempC;
    }

    public double getMaxTempC() {
        return maxTempC;
    }

    public double getAvgTempC() {
        return (minTempC + maxTempC) / 2.0;
    }

    public int getRainProbPercent() {
        return rainProbPercent;
    }

    public boolean isRaining() {
        return raining;
    }

    public String getOccasion() {
        return occasion;
    }

    public void setOccasion(String occasion) {
        this.occasion = occasion;
    }

    public OutfitRecommendation getPlannedOutfit() {
        return plannedOutfit;
    }

    public void setPlannedOutfit(OutfitRecommendation plannedOutfit) {
        this.plannedOutfit = plannedOutfit;
    }
}

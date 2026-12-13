package com.example.stylemate.model;

import java.util.ArrayList;
import java.util.List;

public class OutfitRecommendation {
    private String outfitKey;
    private String title;
    private String occasion;
    private int score;
    private String summary;
    private String stylingTip;
    private List<Garment> garments;
    private List<String> reasons;
    private boolean liked;
    private boolean disliked;
    private boolean saved;

    public OutfitRecommendation() {
        this.garments = new ArrayList<>();
        this.reasons = new ArrayList<>();
    }

    public String getOutfitKey() {
        return outfitKey;
    }

    public void setOutfitKey(String outfitKey) {
        this.outfitKey = outfitKey;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getOccasion() {
        return occasion;
    }

    public void setOccasion(String occasion) {
        this.occasion = occasion;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getStylingTip() {
        return stylingTip;
    }

    public void setStylingTip(String stylingTip) {
        this.stylingTip = stylingTip;
    }

    public List<Garment> getGarments() {
        return garments;
    }

    public void setGarments(List<Garment> garments) {
        this.garments = garments;
    }

    public List<String> getReasons() {
        return reasons;
    }

    public void setReasons(List<String> reasons) {
        this.reasons = reasons;
    }

    public boolean isLiked() {
        return liked;
    }

    public void setLiked(boolean liked) {
        this.liked = liked;
    }

    public boolean isDisliked() {
        return disliked;
    }

    public void setDisliked(boolean disliked) {
        this.disliked = disliked;
    }

    public boolean isSaved() {
        return saved;
    }

    public void setSaved(boolean saved) {
        this.saved = saved;
    }

    public String buildGarmentIdsCsv() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < garments.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(garments.get(i).getId());
        }
        return sb.toString();
    }

    public String buildShareText(WeatherInfo weather) {
        StringBuilder sb = new StringBuilder();
        sb.append("StyleMate Outfit — ").append(title).append("\n");
        sb.append("Occasion: ").append(occasion)
                .append(" | Match Score: ").append(score).append("/100\n");
        if (weather != null) {
            sb.append("Weather: ").append(weather.getCity())
                    .append(" ").append(Math.round(weather.getTemperatureC())).append("°C")
                    .append(weather.isRaining() ? " (Rain)" : " (Dry)").append("\n");
        }
        sb.append("Pieces:\n");
        for (Garment g : garments) {
            sb.append("- ").append(g.getName())
                    .append(" (").append(g.getColor()).append(", ")
                    .append(Garment.formatCategoryLabel(g.getCategory())).append(")\n");
        }
        if (stylingTip != null && !stylingTip.isEmpty()) {
            sb.append("Tip: ").append(stylingTip);
        }
        return sb.toString();
    }
}

package com.example.stylemate.model;

import java.util.Locale;

import java.util.ArrayList;
import java.util.List;

public class Garment {
    public static final String CAT_TOP = "TOP";
    public static final String CAT_BOTTOM = "BOTTOM";
    public static final String CAT_OUTERWEAR = "OUTERWEAR";
    public static final String CAT_DRESS = "DRESS";
    public static final String CAT_SHOES = "SHOES";
    public static final String CAT_ACCESSORY = "ACCESSORY";

    public static final String[] ALL_CATEGORIES = {
            CAT_TOP, CAT_BOTTOM, CAT_OUTERWEAR, CAT_DRESS, CAT_SHOES, CAT_ACCESSORY
    };

    public static final String[] ALL_SEASONS = {
            "SPRING", "SUMMER", "AUTUMN", "WINTER", "ALL_SEASON"
    };

    public static final String[] ALL_COLORS = {
            "Black", "White", "Cream", "Beige", "Sand", "Charcoal", "Gray",
            "Navy", "Blue", "Brown", "Camel", "Burgundy", "Red", "Olive",
            "Sage", "Green", "Pink", "Silver", "Gold"
    };

    private long id;
    private String code;
    private String name;
    private String category;
    private String color;
    private String colorHex;
    private String season;
    private int warmth;
    private String material;
    private String tags;
    private String notes;
    private String imagePath;
    private int wearCount;
    private long lastWornAt;
    private boolean favorite;
    private boolean inLaundry;
    private long createdAt;

    public Garment() {
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public String getColorHex() {
        return colorHex;
    }

    public void setColorHex(String colorHex) {
        this.colorHex = colorHex;
    }

    public String getSeason() {
        return season;
    }

    public void setSeason(String season) {
        this.season = season;
    }

    public int getWarmth() {
        return warmth;
    }

    public void setWarmth(int warmth) {
        this.warmth = warmth;
    }

    public String getMaterial() {
        return material;
    }

    public void setMaterial(String material) {
        this.material = material;
    }

    public String getTags() {
        return tags;
    }

    public void setTags(String tags) {
        this.tags = tags;
    }

    public List<String> getTagList() {
        List<String> result = new ArrayList<>();
        if (tags == null || tags.trim().isEmpty()) {
            return result;
        }
        String[] parts = tags.split(",");
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public int getWearCount() {
        return wearCount;
    }

    public void setWearCount(int wearCount) {
        this.wearCount = wearCount;
    }

    public long getLastWornAt() {
        return lastWornAt;
    }

    public void setLastWornAt(long lastWornAt) {
        this.lastWornAt = lastWornAt;
    }

    public boolean isFavorite() {
        return favorite;
    }

    public void setFavorite(boolean favorite) {
        this.favorite = favorite;
    }

    public boolean isInLaundry() {
        return inLaundry;
    }

    public void setInLaundry(boolean inLaundry) {
        this.inLaundry = inLaundry;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public int getDaysSinceLastWorn(long nowMillis) {
        if (lastWornAt <= 0L) {
            return 60;
        }
        long diff = Math.max(0L, nowMillis - lastWornAt);
        return (int) (diff / (24L * 60L * 60L * 1000L));
    }

    public static String formatCategoryLabel(String category) {
        if (CAT_TOP.equals(category)) return "Top";
        if (CAT_BOTTOM.equals(category)) return "Bottom";
        if (CAT_OUTERWEAR.equals(category)) return "Outerwear";
        if (CAT_DRESS.equals(category)) return "Dress";
        if (CAT_SHOES.equals(category)) return "Shoes";
        if (CAT_ACCESSORY.equals(category)) return "Accessory";
        return category == null ? "" : category;
    }

    public static String formatSeasonLabel(String season) {
        if ("ALL_SEASON".equals(season)) return "All Season";
        if (season == null || season.isEmpty()) return "";
        return season.substring(0, 1).toUpperCase(Locale.US)
                + season.substring(1).toLowerCase(Locale.US);
    }

    public static String defaultHexForColor(String color) {
        if (color == null) return "#888888";
        switch (color) {
            case "Black": return "#1F2124";
            case "White": return "#F6F5F0";
            case "Cream": return "#EDE0CD";
            case "Beige": return "#D8C5A8";
            case "Sand": return "#C9B393";
            case "Charcoal": return "#3B4046";
            case "Gray": return "#8E949B";
            case "Navy": return "#23344D";
            case "Blue": return "#5B84B1";
            case "Brown": return "#6F4E37";
            case "Camel": return "#C19A6B";
            case "Burgundy": return "#6D2434";
            case "Red": return "#B23A3A";
            case "Olive": return "#6B7448";
            case "Sage": return "#8FA693";
            case "Green": return "#3F704D";
            case "Pink": return "#D9A3AE";
            case "Silver": return "#BFC5CC";
            case "Gold": return "#C8A45D";
            default: return "#888888";
        }
    }
}

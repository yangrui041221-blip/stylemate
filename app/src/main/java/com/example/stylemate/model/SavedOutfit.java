package com.example.stylemate.model;

import java.util.ArrayList;
import java.util.List;

public class SavedOutfit {
    private long id;
    private String outfitKey;
    private String title;
    private String occasion;
    private String garmentIdsCsv;
    private int score;
    private String note;
    private long createdAt;
    private List<Garment> garments = new ArrayList<>();

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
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

    public String getGarmentIdsCsv() {
        return garmentIdsCsv;
    }

    public void setGarmentIdsCsv(String garmentIdsCsv) {
        this.garmentIdsCsv = garmentIdsCsv;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public List<Garment> getGarments() {
        return garments;
    }

    public void setGarments(List<Garment> garments) {
        this.garments = garments;
    }
}

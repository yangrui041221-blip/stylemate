package com.example.stylemate.model;

public class PackingItem {
    private long id;
    private String label;
    private String category;
    private String tripType;
    private boolean checked;
    private long garmentId;

    public PackingItem() {
    }

    public PackingItem(String label, String category, String tripType, long garmentId) {
        this.label = label;
        this.category = category;
        this.tripType = tripType;
        this.garmentId = garmentId;
        this.checked = false;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getTripType() {
        return tripType;
    }

    public void setTripType(String tripType) {
        this.tripType = tripType;
    }

    public boolean isChecked() {
        return checked;
    }

    public void setChecked(boolean checked) {
        this.checked = checked;
    }

    public long getGarmentId() {
        return garmentId;
    }

    public void setGarmentId(long garmentId) {
        this.garmentId = garmentId;
    }
}

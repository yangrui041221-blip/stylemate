package com.example.stylemate.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.text.TextUtils;

import com.example.stylemate.model.Garment;
import com.example.stylemate.model.OutfitRecommendation;
import com.example.stylemate.model.PackingItem;
import com.example.stylemate.model.SavedOutfit;
import com.example.stylemate.model.WearLogEntry;
import com.example.stylemate.model.WeatherInfo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class WardrobeDao {
    public static final String FEEDBACK_LIKED = "LIKED";
    public static final String FEEDBACK_DISLIKED = "DISLIKED";

    public static final String FILTER_LAUNDRY = "LAUNDRY";

    private static final String[] GARMENT_COLUMNS = {
            "_id", "code", "name", "category", "color", "color_hex", "season",
            "warmth", "material", "tags", "notes", "image_path", "wear_count",
            "last_worn_at", "is_favorite", "created_at", "in_laundry"
    };

    private final StyleMateDbHelper dbHelper;

    public WardrobeDao(Context context) {
        this.dbHelper = StyleMateDbHelper.getInstance(context);
    }

    public List<Garment> getAllGarments() {
        return queryGarments(null, null);
    }

    public List<Garment> searchGarments(String category, String keyword) {
        List<String> whereParts = new ArrayList<>();
        List<String> args = new ArrayList<>();

        if (FILTER_LAUNDRY.equals(category)) {
            whereParts.add("in_laundry = 1");
        } else if (category != null && !category.isEmpty() && !"ALL".equals(category)) {
            whereParts.add("category = ?");
            args.add(category);
        }

        if (keyword != null && !keyword.trim().isEmpty()) {
            String pattern = "%" + keyword.trim() + "%";
            whereParts.add("(name LIKE ? OR color LIKE ? OR tags LIKE ? OR material LIKE ?)");
            args.add(pattern);
            args.add(pattern);
            args.add(pattern);
            args.add(pattern);
        }

        String selection = whereParts.isEmpty() ? null : TextUtils.join(" AND ", whereParts);
        String[] selectionArgs = args.isEmpty() ? null : args.toArray(new String[0]);
        return queryGarments(selection, selectionArgs);
    }

    public Garment getGarmentById(long id) {
        List<Garment> list = queryGarments("_id = ?", new String[]{String.valueOf(id)});
        return list.isEmpty() ? null : list.get(0);
    }

    public long insertGarment(Garment g) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        String code = g.getCode();
        if (code == null || code.isEmpty()) {
            code = "user-" + System.currentTimeMillis();
        }
        cv.put("code", code);
        cv.put("name", g.getName());
        cv.put("category", g.getCategory());
        cv.put("color", g.getColor());
        cv.put("color_hex", g.getColorHex() != null ? g.getColorHex() : Garment.defaultHexForColor(g.getColor()));
        cv.put("season", g.getSeason());
        cv.put("warmth", g.getWarmth());
        cv.put("material", g.getMaterial());
        cv.put("tags", g.getTags());
        cv.put("notes", g.getNotes());
        cv.put("image_path", g.getImagePath());
        cv.put("wear_count", g.getWearCount());
        cv.put("last_worn_at", g.getLastWornAt());
        cv.put("is_favorite", g.isFavorite() ? 1 : 0);
        cv.put("in_laundry", g.isInLaundry() ? 1 : 0);
        cv.put("created_at", System.currentTimeMillis());
        return db.insert(StyleMateDbHelper.TABLE_GARMENTS, null, cv);
    }

    public int updateGarmentDetails(long id, String name, int warmth, String notes, boolean favorite) {
        return updateGarmentDetails(id, name, warmth, notes, favorite, false);
    }

    public int updateGarmentDetails(long id, String name, int warmth, String notes,
                                    boolean favorite, boolean inLaundry) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("name", name);
        cv.put("warmth", warmth);
        cv.put("notes", notes);
        cv.put("is_favorite", favorite ? 1 : 0);
        cv.put("in_laundry", inLaundry ? 1 : 0);
        return db.update(StyleMateDbHelper.TABLE_GARMENTS, cv, "_id = ?",
                new String[]{String.valueOf(id)});
    }

    public void setGarmentLaundry(long id, boolean inLaundry) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("in_laundry", inLaundry ? 1 : 0);
        db.update(StyleMateDbHelper.TABLE_GARMENTS, cv, "_id = ?",
                new String[]{String.valueOf(id)});
    }

    public void setGarmentsLaundry(List<Long> ids, boolean inLaundry) {
        if (ids == null || ids.isEmpty()) return;
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put("in_laundry", inLaundry ? 1 : 0);
            for (Long id : ids) {
                if (id != null) {
                    db.update(StyleMateDbHelper.TABLE_GARMENTS, cv, "_id = ?",
                            new String[]{String.valueOf(id)});
                }
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public List<Long> clearAllLaundryAndReturnIds() {
        List<Long> dirtyIds = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        Cursor c = db.query(StyleMateDbHelper.TABLE_GARMENTS,
                new String[]{"_id"}, "in_laundry = 1", null, null, null, null);
        try {
            while (c.moveToNext()) {
                dirtyIds.add(c.getLong(0));
            }
        } finally {
            c.close();
        }
        if (!dirtyIds.isEmpty()) {
            ContentValues cv = new ContentValues();
            cv.put("in_laundry", 0);
            db.update(StyleMateDbHelper.TABLE_GARMENTS, cv, "in_laundry = 1", null);
        }
        return dirtyIds;
    }

    public List<PackingItem> getPackingItems() {
        List<PackingItem> items = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.query(StyleMateDbHelper.TABLE_PACKING,
                new String[]{"_id", "label", "category", "trip_type", "is_checked", "garment_id"},
                null, null, null, null, "_id ASC");
        try {
            while (c.moveToNext()) {
                PackingItem item = new PackingItem();
                item.setId(c.getLong(0));
                item.setLabel(c.getString(1));
                item.setCategory(c.getString(2));
                item.setTripType(c.getString(3));
                item.setChecked(c.getInt(4) == 1);
                item.setGarmentId(c.getLong(5));
                items.add(item);
            }
        } finally {
            c.close();
        }
        return items;
    }

    public long addPackingItem(String label, String category, String tripType, long garmentId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("label", label);
        cv.put("category", category);
        cv.put("trip_type", tripType);
        cv.put("is_checked", 0);
        cv.put("garment_id", garmentId);
        cv.put("created_at", System.currentTimeMillis());
        return db.insert(StyleMateDbHelper.TABLE_PACKING, null, cv);
    }

    public void setPackingItemChecked(long id, boolean checked) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("is_checked", checked ? 1 : 0);
        db.update(StyleMateDbHelper.TABLE_PACKING, cv, "_id = ?",
                new String[]{String.valueOf(id)});
    }

    public void deletePackingItem(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(StyleMateDbHelper.TABLE_PACKING, "_id = ?",
                new String[]{String.valueOf(id)});
    }

    public void replacePackingList(String tripType, List<PackingItem> items) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        db.beginTransaction();
        try {
            db.delete(StyleMateDbHelper.TABLE_PACKING, null, null);
            for (int i = 0; i < items.size(); i++) {
                PackingItem item = items.get(i);
                ContentValues cv = new ContentValues();
                cv.put("label", item.getLabel());
                cv.put("category", item.getCategory());
                cv.put("trip_type", tripType);
                cv.put("is_checked", item.isChecked() ? 1 : 0);
                cv.put("garment_id", item.getGarmentId());
                cv.put("created_at", now + i);
                db.insert(StyleMateDbHelper.TABLE_PACKING, null, cv);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public void markGarmentWorn(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        db.execSQL("UPDATE " + StyleMateDbHelper.TABLE_GARMENTS
                        + " SET wear_count = wear_count + 1, last_worn_at = ? WHERE _id = ?",
                new Object[]{now, id});
    }

    public int deleteGarment(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(StyleMateDbHelper.TABLE_GARMENTS, "_id = ?",
                new String[]{String.valueOf(id)});
    }

    public Map<String, String> getFeedbackMap() {
        Map<String, String> map = new HashMap<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.query(StyleMateDbHelper.TABLE_FEEDBACK,
                new String[]{"outfit_key", "status"},
                null, null, null, null, null);
        try {
            while (c.moveToNext()) {
                map.put(c.getString(0), c.getString(1));
            }
        } finally {
            c.close();
        }
        return map;
    }

    public void setOutfitFeedback(String outfitKey, String status) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        if (status == null) {
            db.delete(StyleMateDbHelper.TABLE_FEEDBACK, "outfit_key = ?", new String[]{outfitKey});
            return;
        }
        ContentValues cv = new ContentValues();
        cv.put("outfit_key", outfitKey);
        cv.put("status", status);
        cv.put("updated_at", System.currentTimeMillis());
        db.insertWithOnConflict(StyleMateDbHelper.TABLE_FEEDBACK, null, cv,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    public Set<String> getSavedOutfitKeys() {
        Set<String> keys = new HashSet<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.query(StyleMateDbHelper.TABLE_SAVED_OUTFITS,
                new String[]{"outfit_key"}, null, null, null, null, null);
        try {
            while (c.moveToNext()) {
                keys.add(c.getString(0));
            }
        } finally {
            c.close();
        }
        return keys;
    }

    public long saveOutfit(OutfitRecommendation outfit) {
        return saveOutfitRaw(
                outfit.getOutfitKey(),
                outfit.getTitle(),
                outfit.getOccasion(),
                outfit.buildGarmentIdsCsv(),
                outfit.getScore(),
                outfit.getStylingTip()
        );
    }

    public long saveOutfitRaw(String outfitKey, String title, String occasion,
                              String garmentIdsCsv, int score, String note) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("outfit_key", outfitKey);
        cv.put("title", title);
        cv.put("occasion", occasion);
        cv.put("garment_ids", garmentIdsCsv);
        cv.put("score", score);
        cv.put("note", note == null ? "" : note);
        cv.put("created_at", System.currentTimeMillis());
        return db.insertWithOnConflict(StyleMateDbHelper.TABLE_SAVED_OUTFITS, null, cv,
                SQLiteDatabase.CONFLICT_REPLACE);
    }

    public int deleteSavedOutfitByKey(String outfitKey) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(StyleMateDbHelper.TABLE_SAVED_OUTFITS, "outfit_key = ?",
                new String[]{outfitKey});
    }

    public int deleteSavedOutfitById(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(StyleMateDbHelper.TABLE_SAVED_OUTFITS, "_id = ?",
                new String[]{String.valueOf(id)});
    }

    public List<SavedOutfit> getSavedOutfits() {
        List<SavedOutfit> result = new ArrayList<>();
        Map<Long, Garment> garmentMap = getGarmentMapById();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.query(StyleMateDbHelper.TABLE_SAVED_OUTFITS,
                new String[]{"_id", "outfit_key", "title", "occasion", "garment_ids", "score", "note", "created_at"},
                null, null, null, null, "created_at DESC");
        try {
            while (c.moveToNext()) {
                SavedOutfit outfit = new SavedOutfit();
                outfit.setId(c.getLong(0));
                outfit.setOutfitKey(c.getString(1));
                outfit.setTitle(c.getString(2));
                outfit.setOccasion(c.getString(3));
                String idsCsv = c.getString(4);
                outfit.setGarmentIdsCsv(idsCsv);
                outfit.setScore(c.getInt(5));
                outfit.setNote(c.getString(6));
                outfit.setCreatedAt(c.getLong(7));
                outfit.setGarments(resolveGarmentsFromCsv(idsCsv, garmentMap));
                result.add(outfit);
            }
        } finally {
            c.close();
        }
        return result;
    }

    public void logOutfitWorn(String title, String occasion, List<Garment> garments, WeatherInfo weather) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        long now = System.currentTimeMillis();
        StringBuilder ids = new StringBuilder();
        db.beginTransaction();
        try {
            for (int i = 0; i < garments.size(); i++) {
                Garment g = garments.get(i);
                if (i > 0) ids.append(",");
                ids.append(g.getId());
                db.execSQL("UPDATE " + StyleMateDbHelper.TABLE_GARMENTS
                                + " SET wear_count = wear_count + 1, last_worn_at = ? WHERE _id = ?",
                        new Object[]{now, g.getId()});
            }

            ContentValues cv = new ContentValues();
            cv.put("outfit_title", title);
            cv.put("occasion", occasion);
            cv.put("garment_ids", ids.toString());
            cv.put("temperature_c", weather != null ? weather.getTemperatureC() : 20.0);
            cv.put("is_raining", (weather != null && weather.isRaining()) ? 1 : 0);
            cv.put("worn_at", now);
            db.insert(StyleMateDbHelper.TABLE_WEAR_LOG, null, cv);
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public List<WearLogEntry> getRecentWearLogs(int limit) {
        List<WearLogEntry> logs = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.query(StyleMateDbHelper.TABLE_WEAR_LOG,
                new String[]{"_id", "outfit_title", "occasion", "garment_ids", "temperature_c", "is_raining", "worn_at"},
                null, null, null, null, "worn_at DESC", String.valueOf(limit));
        try {
            while (c.moveToNext()) {
                WearLogEntry entry = new WearLogEntry();
                entry.setId(c.getLong(0));
                entry.setOutfitTitle(c.getString(1));
                entry.setOccasion(c.getString(2));
                entry.setGarmentIdsCsv(c.getString(3));
                entry.setTemperatureC(c.getDouble(4));
                entry.setRaining(c.getInt(5) == 1);
                entry.setWornAt(c.getLong(6));
                logs.add(entry);
            }
        } finally {
            c.close();
        }
        return logs;
    }

    private List<Garment> queryGarments(String selection, String[] selectionArgs) {
        List<Garment> garments = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor c = db.query(StyleMateDbHelper.TABLE_GARMENTS,
                GARMENT_COLUMNS, selection, selectionArgs, null, null,
                "is_favorite DESC, created_at DESC");
        try {
            while (c.moveToNext()) {
                garments.add(readGarment(c));
            }
        } finally {
            c.close();
        }
        return garments;
    }

    private Map<Long, Garment> getGarmentMapById() {
        Map<Long, Garment> map = new HashMap<>();
        for (Garment g : getAllGarments()) {
            map.put(g.getId(), g);
        }
        return map;
    }

    private List<Garment> resolveGarmentsFromCsv(String csv, Map<Long, Garment> map) {
        List<Garment> list = new ArrayList<>();
        if (csv == null || csv.trim().isEmpty()) return list;
        String[] parts = csv.split(",");
        for (String part : parts) {
            try {
                long gid = Long.parseLong(part.trim());
                Garment g = map.get(gid);
                if (g != null) list.add(g);
            } catch (NumberFormatException ignored) {
            }
        }
        return list;
    }

    private Garment readGarment(Cursor c) {
        Garment g = new Garment();
        g.setId(c.getLong(0));
        g.setCode(c.getString(1));
        g.setName(c.getString(2));
        g.setCategory(c.getString(3));
        g.setColor(c.getString(4));
        g.setColorHex(c.getString(5));
        g.setSeason(c.getString(6));
        g.setWarmth(c.getInt(7));
        g.setMaterial(c.getString(8));
        g.setTags(c.getString(9));
        g.setNotes(c.getString(10));
        g.setImagePath(c.getString(11));
        g.setWearCount(c.getInt(12));
        g.setLastWornAt(c.getLong(13));
        g.setFavorite(c.getInt(14) == 1);
        g.setCreatedAt(c.getLong(15));
        g.setInLaundry(c.getInt(16) == 1);
        return g;
    }
}

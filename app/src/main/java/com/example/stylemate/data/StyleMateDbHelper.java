package com.example.stylemate.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class StyleMateDbHelper extends SQLiteOpenHelper {
    private static final String TAG = "StyleMateDbHelper";
    public static final String DB_NAME = "stylemate.db";
    public static final int DB_VERSION = 2;

    public static final String TABLE_GARMENTS = "garments";
    public static final String TABLE_SAVED_OUTFITS = "saved_outfits";
    public static final String TABLE_FEEDBACK = "outfit_feedback";
    public static final String TABLE_WEAR_LOG = "wear_log";
    public static final String TABLE_PACKING = "packing_items";

    private static StyleMateDbHelper instance;
    private final Context appContext;

    public static synchronized StyleMateDbHelper getInstance(Context context) {
        if (instance == null) {
            instance = new StyleMateDbHelper(context.getApplicationContext());
        }
        return instance;
    }

    private StyleMateDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
        this.appContext = context.getApplicationContext();
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_GARMENTS + " ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "code TEXT UNIQUE, "
                + "name TEXT NOT NULL, "
                + "category TEXT NOT NULL, "
                + "color TEXT NOT NULL, "
                + "color_hex TEXT, "
                + "season TEXT NOT NULL, "
                + "warmth INTEGER NOT NULL, "
                + "material TEXT, "
                + "tags TEXT, "
                + "notes TEXT, "
                + "image_path TEXT NOT NULL, "
                + "wear_count INTEGER NOT NULL DEFAULT 0, "
                + "last_worn_at INTEGER NOT NULL DEFAULT 0, "
                + "is_favorite INTEGER NOT NULL DEFAULT 0, "
                + "in_laundry INTEGER NOT NULL DEFAULT 0, "
                + "created_at INTEGER NOT NULL"
                + ");");

        db.execSQL("CREATE TABLE " + TABLE_SAVED_OUTFITS + " ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "outfit_key TEXT UNIQUE, "
                + "title TEXT NOT NULL, "
                + "occasion TEXT NOT NULL, "
                + "garment_ids TEXT NOT NULL, "
                + "score INTEGER NOT NULL, "
                + "note TEXT, "
                + "created_at INTEGER NOT NULL"
                + ");");

        db.execSQL("CREATE TABLE " + TABLE_FEEDBACK + " ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "outfit_key TEXT UNIQUE, "
                + "status TEXT NOT NULL, "
                + "updated_at INTEGER NOT NULL"
                + ");");

        db.execSQL("CREATE TABLE " + TABLE_WEAR_LOG + " ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "outfit_title TEXT NOT NULL, "
                + "occasion TEXT NOT NULL, "
                + "garment_ids TEXT NOT NULL, "
                + "temperature_c REAL NOT NULL, "
                + "is_raining INTEGER NOT NULL DEFAULT 0, "
                + "worn_at INTEGER NOT NULL"
                + ");");

        db.execSQL("CREATE INDEX idx_garments_category ON " + TABLE_GARMENTS + "(category);");
        db.execSQL("CREATE INDEX idx_wear_log_time ON " + TABLE_WEAR_LOG + "(worn_at DESC);");
        createPackingTable(db);

        seedInitialWardrobe(db);
        seedDefaultPackingItems(db);
    }

    private void createPackingTable(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_PACKING + " ("
                + "_id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "label TEXT NOT NULL, "
                + "category TEXT NOT NULL, "
                + "trip_type TEXT NOT NULL, "
                + "is_checked INTEGER NOT NULL DEFAULT 0, "
                + "garment_id INTEGER NOT NULL DEFAULT 0, "
                + "created_at INTEGER NOT NULL"
                + ");");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + TABLE_GARMENTS
                    + " ADD COLUMN in_laundry INTEGER NOT NULL DEFAULT 0;");
            createPackingTable(db);
            seedDefaultPackingItems(db);
        }
    }

    private void seedDefaultPackingItems(SQLiteDatabase db) {
        String[][] defaults = {
                {"Sky stripe shirt (Top)", "Clothing"},
                {"Charcoal box tee (Top)", "Clothing"},
                {"Indigo straight jeans (Bottom)", "Clothing"},
                {"Beige trench coat (Rain / AC Layer)", "Outerwear"},
                {"White canvas sneakers (Shoes)", "Footwear"},
                {"Foldable umbrella & MUST student card", "Essentials"}
        };
        long now = System.currentTimeMillis();
        for (int i = 0; i < defaults.length; i++) {
            ContentValues cv = new ContentValues();
            cv.put("label", defaults[i][0]);
            cv.put("category", defaults[i][1]);
            cv.put("trip_type", "2-Day Zhuhai / HK Weekend");
            cv.put("is_checked", i == 0 ? 1 : 0);
            cv.put("garment_id", 0);
            cv.put("created_at", now + i);
            db.insert(TABLE_PACKING, null, cv);
        }
    }

    private void seedInitialWardrobe(SQLiteDatabase db) {
        long now = System.currentTimeMillis();
        long dayMs = 24L * 60L * 60L * 1000L;

        try (InputStream is = appContext.getAssets().open("seed_garments.json");
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }

            JSONArray array = new JSONArray(sb.toString());
            db.beginTransaction();
            try {
                for (int i = 0; i < array.length(); i++) {
                    JSONObject item = array.getJSONObject(i);
                    int daysAgo = item.optInt("lastWornDaysAgo", 30);
                    int wearCount = item.optInt("wearCount", 0);
                    long lastWorn = wearCount > 0 ? (now - daysAgo * dayMs) : 0L;

                    ContentValues cv = new ContentValues();
                    cv.put("code", item.getString("code"));
                    cv.put("name", item.getString("name"));
                    cv.put("category", item.getString("category"));
                    cv.put("color", item.getString("color"));
                    cv.put("color_hex", item.optString("colorHex", "#888888"));
                    cv.put("season", item.optString("season", "ALL_SEASON"));
                    cv.put("warmth", item.optInt("warmth", 2));
                    cv.put("material", item.optString("material", "Cotton"));
                    cv.put("tags", item.optString("tags", ""));
                    cv.put("notes", item.optString("notes", ""));
                    cv.put("image_path", item.getString("imagePath"));
                    cv.put("wear_count", wearCount);
                    cv.put("last_worn_at", lastWorn);
                    cv.put("is_favorite", i < 4 ? 1 : 0);
                    cv.put("in_laundry", 0);
                    cv.put("created_at", now - (array.length() - i) * 3600000L);
                    db.insert(TABLE_GARMENTS, null, cv);
                }

                // Seed two initial wear logs so the history screen is immediately useful
                ContentValues log1 = new ContentValues();
                log1.put("outfit_title", "Sky stripe shirt + Navy tailored trousers");
                log1.put("occasion", "COMMUTE");
                log1.put("garment_ids", "1,10,20,28");
                log1.put("temperature_c", 20.5);
                log1.put("is_raining", 0);
                log1.put("worn_at", now - 2 * dayMs);
                db.insert(TABLE_WEAR_LOG, null, log1);

                ContentValues log2 = new ContentValues();
                log2.put("outfit_title", "Charcoal box tee + Indigo straight jeans");
                log2.put("occasion", "WEEKEND");
                log2.put("garment_ids", "3,11,29");
                log2.put("temperature_c", 23.0);
                log2.put("is_raining", 1);
                log2.put("worn_at", now - 5 * dayMs);
                db.insert(TABLE_WEAR_LOG, null, log2);

                db.setTransactionSuccessful();
            } finally {
                db.endTransaction();
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to seed initial wardrobe", e);
        }
    }
}

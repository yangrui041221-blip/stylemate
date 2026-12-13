# StyleMate (Android)

**CS210 Mobile Application Development — Final Group Project (Group 6)**  
Members: Yang Rui (`1230035639`), Peng Ranjun (`1230024861`)  
**Demo Video & Installable APK**: [GitHub Release v1.1](https://github.com/yangrui041221-blip/stylemate/releases/tag/v1.1)

StyleMate is a native Android wardrobe manager and daily outfit recommendation app built in Java with Android Studio. It helps students organize their clothes locally in SQLite and choose practical outfits for Macao's changing weather and different daily occasions.

## Main Features

- **Weather-Aware Daily Recommendations (`TodayFragment`)**
  - Fetches live temperature and rain conditions via the free [Open-Meteo](https://open-meteo.com/) API (no API key required) using either a configured city (default: `Macao`) or device GPS coordinates (`LocationManager`), falling back cleanly to manual temperature/rain controls when offline.
  - Includes a **Classroom AC Layering** toggle (`Block O / Library`) that pairs breathable outfits with a light removable outer layer even on warm Macao days.
  - Multi-factor scoring engine (`OutfitRecommender`) evaluates clean garments (automatically excluding items currently in the dorm laundry basket) by temperature/season suitability, rain practicality, indoor AC layering, color harmony, occasion tags, garment rotation, and user feedback (`Like`, `Save`, `Skip`).
  - Supports logging an outfit as worn (`Wear Today`) with a one-tap `Snackbar` action (`To Laundry`) and sharing outfit details via an implicit `ACTION_SEND` Intent.

- **Local Digital Wardrobe & Dorm Laundry Basket (`WardrobeFragment`, `AddGarmentActivity`, `GarmentDetailActivity`)**
  - Stores all garments in a local SQLite database (`StyleMateDbHelper` v2 with non-destructive `ALTER TABLE` migration, `WardrobeDao`), pre-seeded on first launch with 36 categorized garment items across six categories (`TOP`, `BOTTOM`, `OUTERWEAR`, `DRESS`, `SHOES`, `ACCESSORY`).
  - Supports real-time search, category filter chips, an **In Laundry** status badge & filter chip, and a **Wash All Clean** action with `Snackbar` `UNDO` after dorm laundry day.
  - Supports adding new garments via gallery picker or camera (`FileProvider`), editing notes/warmth/favorites/laundry status, tracking wear counts, and deleting items.

- **3-Day Forecast Planner & Trip Packing Checklist (`PlannerFragment`)**
  - Pulls a 3-day daily forecast from Open-Meteo and builds a **non-repeating 3-day outfit plan** across changeable campus occasions (`Commute`, `Everyday`, `Weekend`, `Date`, `Sport`).
  - Generates an interactive SQLite **Trip & Campus Packing Checklist** (`packing_items` table) for presets like `2-Day Zhuhai / HK Weekend`, `3-Day Rainy Campus / Trip`, and `Gym & Campus Class Bag` using clean wardrobe items plus essentials, with `CheckBox` progress tracking, custom item entry, and `ACTION_SEND` sharing.

- **Saved Looks, Custom Builder & Wear Statistics (`SavedAndStatsFragment`, `MixOutfitActivity`)**
  - Uses `TabLayout` + `ViewPager2` to separate saved looks from wardrobe overview statistics (total items, dormant items unworn for 30+ days, most worn garment, and recent wear history).
  - Includes a Custom Outfit Builder (`MixOutfitActivity`) that evaluates live compatibility scores as garments are combined.

- **Daily Outfit Reminder Service (`OutfitReminderService`, `SettingsActivity`)**
  - Background started `Service` computes the top outfit for the configured city/weather on a worker thread and posts an Android notification with a `PendingIntent` back to `MainActivity`.
  - Configurable reminder time via `AlarmManager` and an instant test notification button in Preferences.

## Project Structure

```text
app/src/main/java/com/example/stylemate/
├── model/      Garment, WeatherInfo, OutfitRecommendation, DayForecast, PackingItem, SavedOutfit, WearLogEntry
├── data/       StyleMateDbHelper (5 SQLite tables, DB v2 migration), WardrobeDao
├── logic/      OutfitRecommender, WeatherClient, ImageLoader, UserPrefs
├── service/    OutfitReminderService, ReminderReceiver
└── ui/         MainActivity, TodayFragment, WardrobeFragment, PlannerFragment,
                SavedAndStatsFragment, SavedOutfitsPageFragment, StatsPageFragment,
                GarmentDetailActivity, AddGarmentActivity, MixOutfitActivity,
                SettingsActivity, adapter/*
```

## Build & Test

1. Open the `StyleMate` directory in **Android Studio** (JDK 17, compileSdk 35, minSdk 23, targetSdk 34).
2. Run unit tests and build the debug APK:
   ```bash
   ./gradlew testDebugUnitTest assembleDebug
   ```
3. The generated APK is located at `app/build/outputs/apk/debug/app-debug.apk` (also copied to `output/apk/CS210_Group6_StyleMate.apk`).

## Acknowledgements

- Weather data provided by [Open-Meteo](https://open-meteo.com/) (free public API, no credentials required).
- Garment reference catalog adapted from the team's earlier StyleMate web prototype (`yangrui041221-blip/stylemate`).

package com.example.stylemate.service;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import com.example.stylemate.R;
import com.example.stylemate.data.WardrobeDao;
import com.example.stylemate.logic.OutfitRecommender;
import com.example.stylemate.logic.UserPrefs;
import com.example.stylemate.logic.WeatherClient;
import com.example.stylemate.model.Garment;
import com.example.stylemate.model.OutfitRecommendation;
import com.example.stylemate.model.WeatherInfo;
import com.example.stylemate.ui.MainActivity;

import java.util.Calendar;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Started Service that computes a quick weather-based outfit pick on a worker thread
 * and posts a notification with a PendingIntent back to MainActivity.
 */
public class OutfitReminderService extends Service {
    private static final String TAG = "OutfitReminderService";
    public static final String CHANNEL_ID = "stylemate_daily_outfit";
    public static final int NOTIFICATION_ID = 1001;
    private static final int ALARM_REQUEST_CODE = 2001;

    private ExecutorService worker;

    @Override
    public void onCreate() {
        super.onCreate();
        worker = Executors.newSingleThreadExecutor();
        ensureChannel(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, final int startId) {
        worker.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    postDailyOutfitNotification(OutfitReminderService.this);
                } catch (Exception e) {
                    Log.e(TAG, "Reminder failed", e);
                } finally {
                    stopSelf(startId);
                }
            }
        });
        return START_NOT_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (worker != null) {
            worker.shutdownNow();
        }
    }

    public static void postDailyOutfitNotification(Context context) {
        Context appCtx = context.getApplicationContext();
        ensureChannel(appCtx);

        UserPrefs prefs = new UserPrefs(appCtx);
        WeatherInfo weather;
        if (prefs.isUseLiveWeather()) {
            weather = WeatherClient.fetchByCity(
                    prefs.getCity(), prefs.getManualTempC(), prefs.isManualRaining());
        } else {
            weather = new WeatherInfo(
                    prefs.getCity(),
                    prefs.getManualTempC(),
                    prefs.isManualRaining(),
                    WeatherInfo.SOURCE_MANUAL,
                    "Manual weather"
            );
        }

        WardrobeDao dao = new WardrobeDao(appCtx);
        List<Garment> garments = dao.getAllGarments();
        Map<String, String> feedback = dao.getFeedbackMap();
        Set<String> saved = dao.getSavedOutfitKeys();
        String occasion = prefs.getLastOccasion();

        List<OutfitRecommendation> picks = OutfitRecommender.recommend(
                garments, occasion, weather, feedback, saved,
                prefs.getStyleKeywordList(), 1, prefs.isIndoorAcMode());

        String title = appCtx.getString(R.string.notif_title_prefix) + " · " + weather.getCity()
                + " (" + Math.round(weather.getTemperatureC()) + "°C"
                + (weather.isRaining() ? ", Rain)" : ")");
        String body;
        if (!picks.isEmpty()) {
            OutfitRecommendation top = picks.get(0);
            body = top.getTitle() + " (Match " + top.getScore() + "/100). " + weather.getSummary();
        } else {
            body = weather.getSummary();
        }

        Intent openApp = new Intent(appCtx, MainActivity.class);
        openApp.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int piFlags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pendingIntent = PendingIntent.getActivity(appCtx, 0, openApp, piFlags);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(appCtx, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_nav_today)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true);

        NotificationManager nm = (NotificationManager) appCtx.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(NOTIFICATION_ID, builder.build());
            Log.i(TAG, "Posted daily outfit notification: " + title + " -> " + body);
        }
    }

    public static void ensureChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notif_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            channel.setDescription(context.getString(R.string.notif_channel_desc));
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.createNotificationChannel(channel);
            }
        }
    }

    public static void scheduleDailyReminder(Context context, int hour, int minute) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        PendingIntent pi = buildAlarmPendingIntent(context);
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, hour);
        cal.set(Calendar.MINUTE, minute);
        cal.set(Calendar.SECOND, 0);
        if (cal.getTimeInMillis() <= System.currentTimeMillis()) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        am.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.getTimeInMillis(),
                AlarmManager.INTERVAL_DAY,
                pi
        );
    }

    public static void cancelDailyReminder(Context context) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        am.cancel(buildAlarmPendingIntent(context));
    }

    private static PendingIntent buildAlarmPendingIntent(Context context) {
        Intent intent = new Intent(context, ReminderReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(context, ALARM_REQUEST_CODE, intent, flags);
    }
}

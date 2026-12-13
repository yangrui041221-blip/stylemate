package com.example.stylemate.service;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public class ReminderReceiver extends BroadcastReceiver {
    private static final String TAG = "ReminderReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        Intent serviceIntent = new Intent(context, OutfitReminderService.class);
        try {
            context.startService(serviceIntent);
        } catch (IllegalStateException e) {
            // Android 8+ blocks startService() when the app is in the background
            final PendingResult pending = goAsync();
            final Context appCtx = context.getApplicationContext();
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        OutfitReminderService.postDailyOutfitNotification(appCtx);
                    } catch (Exception ex) {
                        Log.e(TAG, "Background reminder failed", ex);
                    } finally {
                        pending.finish();
                    }
                }
            }).start();
        }
    }
}

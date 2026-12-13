package com.example.stylemate.ui;

import android.Manifest;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.stylemate.R;
import com.example.stylemate.logic.UserPrefs;
import com.example.stylemate.service.OutfitReminderService;

import java.util.Locale;

public class SettingsActivity extends AppCompatActivity {

    private static final int REQ_POST_NOTIF_TEST = 501;
    private static final int REQ_POST_NOTIF_SAVE = 502;

    private UserPrefs prefs;
    private EditText etCity;
    private EditText etKeywords;
    private SwitchCompat switchLiveWeather;
    private SwitchCompat switchReminder;
    private TextView tvReminderTime;
    private int selectedHour;
    private int selectedMinute;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        Toolbar toolbar = findViewById(R.id.toolbarSettings);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        prefs = new UserPrefs(this);
        etCity = findViewById(R.id.etSettingsCity);
        etKeywords = findViewById(R.id.etSettingsKeywords);
        switchLiveWeather = findViewById(R.id.switchSettingsLiveWeather);
        switchReminder = findViewById(R.id.switchDailyReminder);
        tvReminderTime = findViewById(R.id.tvReminderTime);
        Button btnPickTime = findViewById(R.id.btnPickReminderTime);
        Button btnTestNotif = findViewById(R.id.btnSendTestReminder);
        Button btnSave = findViewById(R.id.btnSaveSettings);

        etCity.setText(prefs.getCity());
        etKeywords.setText(prefs.getStyleKeywordsRaw());
        switchLiveWeather.setChecked(prefs.isUseLiveWeather());
        switchReminder.setChecked(prefs.isReminderEnabled());
        selectedHour = prefs.getReminderHour();
        selectedMinute = prefs.getReminderMinute();
        updateReminderLabel();

        btnPickTime.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new TimePickerDialog(SettingsActivity.this, new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker view, int hourOfDay, int minute) {
                        selectedHour = hourOfDay;
                        selectedMinute = minute;
                        updateReminderLabel();
                    }
                }, selectedHour, selectedMinute, true).show();
            }
        });

        btnTestNotif.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                savePrefsOnly();
                triggerReminderService();
            }
        });

        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                savePrefsOnly();
                if (switchReminder.isChecked()) {
                    if (needsNotificationPermission()) {
                        ActivityCompat.requestPermissions(
                                SettingsActivity.this,
                                new String[]{Manifest.permission.POST_NOTIFICATIONS},
                                REQ_POST_NOTIF_SAVE);
                        return;
                    }
                    OutfitReminderService.scheduleDailyReminder(
                            SettingsActivity.this, selectedHour, selectedMinute);
                } else {
                    OutfitReminderService.cancelDailyReminder(SettingsActivity.this);
                }
                Toast.makeText(SettingsActivity.this, "Preferences saved", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void savePrefsOnly() {
        prefs.setCity(etCity.getText().toString().trim());
        prefs.setStyleKeywordsRaw(etKeywords.getText().toString().trim());
        prefs.setUseLiveWeather(switchLiveWeather.isChecked());
        prefs.setReminderEnabled(switchReminder.isChecked());
        prefs.setReminderTime(selectedHour, selectedMinute);
    }

    private boolean needsNotificationPermission() {
        return Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED;
    }

    private void triggerReminderService() {
        if (needsNotificationPermission()) {
            ActivityCompat.requestPermissions(
                    this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_POST_NOTIF_TEST);
            return;
        }
        startService(new Intent(this, OutfitReminderService.class));
        Toast.makeText(this, "Daily outfit reminder notification sent!", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        boolean granted = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
        if (requestCode == REQ_POST_NOTIF_TEST) {
            if (granted) {
                triggerReminderService();
            } else {
                Toast.makeText(this, "Notification permission denied.", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == REQ_POST_NOTIF_SAVE) {
            if (granted) {
                OutfitReminderService.scheduleDailyReminder(this, selectedHour, selectedMinute);
                Toast.makeText(this, "Preferences saved", Toast.LENGTH_SHORT).show();
                finish();
            } else {
                switchReminder.setChecked(false);
                prefs.setReminderEnabled(false);
                OutfitReminderService.cancelDailyReminder(this);
                Toast.makeText(this, "Notification permission denied; daily reminder disabled.", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void updateReminderLabel() {
        tvReminderTime.setText(String.format(Locale.US, "Reminder time: %02d:%02d",
                selectedHour, selectedMinute));
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}

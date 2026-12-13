package com.example.stylemate.ui;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stylemate.R;
import com.example.stylemate.data.WardrobeDao;
import com.example.stylemate.logic.OutfitRecommender;
import com.example.stylemate.logic.UserPrefs;
import com.example.stylemate.logic.WeatherClient;
import com.example.stylemate.model.Garment;
import com.example.stylemate.model.OutfitRecommendation;
import com.example.stylemate.model.WeatherInfo;
import com.example.stylemate.ui.adapter.OutfitAdapter;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class TodayFragment extends Fragment implements OutfitAdapter.OnOutfitActionListener {

    private static final int REQ_LOCATION_PERM = 301;
    private static final int MIN_TEMP_C = 5;

    private TextView tvWeatherCity;
    private TextView tvWeatherTemp;
    private TextView tvWeatherSummary;
    private TextView tvWeatherSource;
    private View manualWeatherPanel;
    private TextView tvManualTempValue;
    private SeekBar seekManualTemp;
    private SwitchCompat switchManualRain;
    private SwitchCompat switchIndoorAc;
    private TextView tvLaundryHint;
    private ProgressBar progressBar;
    private TextView tvEmpty;

    private OutfitAdapter adapter;
    private UserPrefs prefs;
    private WardrobeDao dao;

    private String currentOccasion = "COMMUTE";
    private WeatherInfo currentWeather;
    private String loadedCity = null;
    private boolean loadedUseLiveWeather = true;
    private Double gpsLat = null;
    private Double gpsLon = null;
    private int loadRequestSeq = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_today, container, false);

        prefs = new UserPrefs(requireContext());
        dao = new WardrobeDao(requireContext());
        currentOccasion = prefs.getLastOccasion();

        tvWeatherCity = root.findViewById(R.id.tvWeatherCity);
        tvWeatherTemp = root.findViewById(R.id.tvWeatherTemp);
        tvWeatherSummary = root.findViewById(R.id.tvWeatherSummary);
        tvWeatherSource = root.findViewById(R.id.tvWeatherSource);
        manualWeatherPanel = root.findViewById(R.id.manualWeatherPanel);
        tvManualTempValue = root.findViewById(R.id.tvManualTempValue);
        seekManualTemp = root.findViewById(R.id.seekManualTemp);
        switchManualRain = root.findViewById(R.id.switchManualRain);
        switchIndoorAc = root.findViewById(R.id.switchIndoorAc);
        tvLaundryHint = root.findViewById(R.id.tvLaundryHint);
        progressBar = root.findViewById(R.id.progressToday);
        tvEmpty = root.findViewById(R.id.tvTodayEmpty);

        ImageButton btnGps = root.findViewById(R.id.btnUseGps);
        ImageButton btnRefresh = root.findViewById(R.id.btnRefreshWeather);
        Button btnToggleManual = root.findViewById(R.id.btnToggleManual);
        Button btnApplyManual = root.findViewById(R.id.btnApplyManualWeather);

        int savedTemp = prefs.getManualTempC();
        seekManualTemp.setProgress(Math.max(0, Math.min(30, savedTemp - MIN_TEMP_C)));
        tvManualTempValue.setText("Temp: " + savedTemp + "°C");
        switchManualRain.setChecked(prefs.isManualRaining());
        switchIndoorAc.setChecked(prefs.isIndoorAcMode());

        switchIndoorAc.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                prefs.setIndoorAcMode(isChecked);
                loadDailyRecommendations(false);
            }
        });

        seekManualTemp.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvManualTempValue.setText("Temp: " + (MIN_TEMP_C + progress) + "°C");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        btnToggleManual.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean show = manualWeatherPanel.getVisibility() != View.VISIBLE;
                manualWeatherPanel.setVisibility(show ? View.VISIBLE : View.GONE);
            }
        });

        btnApplyManual.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int temp = MIN_TEMP_C + seekManualTemp.getProgress();
                boolean rain = switchManualRain.isChecked();
                prefs.setUseLiveWeather(false);
                loadedUseLiveWeather = false;
                prefs.setManualTempC(temp);
                prefs.setManualRaining(rain);
                gpsLat = null;
                gpsLon = null;
                manualWeatherPanel.setVisibility(View.GONE);
                loadDailyRecommendations(false);
            }
        });

        btnRefresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.setUseLiveWeather(true);
                loadedUseLiveWeather = true;
                gpsLat = null;
                gpsLon = null;
                loadDailyRecommendations(true);
            }
        });

        btnGps.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                requestGpsWeather();
            }
        });

        ChipGroup occasionGroup = root.findViewById(R.id.chipGroupOccasion);
        selectOccasionChip(occasionGroup, currentOccasion);
        occasionGroup.setOnCheckedChangeListener(new ChipGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(ChipGroup group, int checkedId) {
                currentOccasion = occasionFromChipId(checkedId);
                prefs.setLastOccasion(currentOccasion);
                loadDailyRecommendations(false);
            }
        });

        RecyclerView recycler = root.findViewById(R.id.recyclerOutfits);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new OutfitAdapter(this);
        recycler.setAdapter(adapter);

        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        String configuredCity = prefs.getCity();
        boolean useLive = prefs.isUseLiveWeather();
        boolean settingsChanged = currentWeather == null
                || !configuredCity.equals(loadedCity)
                || useLive != loadedUseLiveWeather;
        if (settingsChanged) {
            gpsLat = null;
            gpsLon = null;
        }
        loadedCity = configuredCity;
        loadedUseLiveWeather = useLive;
        loadDailyRecommendations(settingsChanged);
    }

    private void requestGpsWeather() {
        Context ctx = getContext();
        if (ctx == null) return;
        boolean fine = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
        boolean coarse = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;

        if (!fine && !coarse) {
            requestPermissions(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            }, REQ_LOCATION_PERM);
            return;
        }
        readLocationAndRefresh();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_LOCATION_PERM) {
            boolean granted = false;
            for (int r : grantResults) {
                if (r == PackageManager.PERMISSION_GRANTED) {
                    granted = true;
                    break;
                }
            }
            if (granted) {
                readLocationAndRefresh();
            } else if (getView() != null) {
                Snackbar.make(getView(),
                        "Location permission denied. Using configured city: " + prefs.getCity(),
                        Snackbar.LENGTH_SHORT).show();
            }
        }
    }

    @SuppressWarnings("MissingPermission")
    private void readLocationAndRefresh() {
        Context ctx = getContext();
        if (ctx == null) return;
        try {
            LocationManager lm = (LocationManager) ctx.getSystemService(Context.LOCATION_SERVICE);
            Location loc = null;
            if (lm != null) {
                if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                }
                if (loc == null && lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                }
            }
            if (loc != null) {
                gpsLat = loc.getLatitude();
                gpsLon = loc.getLongitude();
                prefs.setUseLiveWeather(true);
                loadedUseLiveWeather = true;
                loadDailyRecommendations(true);
            } else {
                // Default to Macao campus coordinates if emulator has no cached GPS fix
                gpsLat = 22.1526;
                gpsLon = 113.5681;
                prefs.setUseLiveWeather(true);
                loadedUseLiveWeather = true;
                Toast.makeText(ctx, "No recent GPS fix; checking Macao campus weather.", Toast.LENGTH_SHORT).show();
                loadDailyRecommendations(true);
            }
        } catch (SecurityException e) {
            Toast.makeText(ctx, "Location unavailable; using city " + prefs.getCity(), Toast.LENGTH_SHORT).show();
        }
    }

    private void loadDailyRecommendations(boolean fetchWeatherOnline) {
        if (!isAdded()) return;
        loadRequestSeq++;
        progressBar.setVisibility(View.VISIBLE);
        new LoadTodayTask(this, loadRequestSeq, currentOccasion, fetchWeatherOnline,
                currentWeather, gpsLat, gpsLon).execute();
    }

    private void renderResult(int seq, TodayResult result) {
        if (!isAdded() || getView() == null || seq != loadRequestSeq) {
            return;
        }
        progressBar.setVisibility(View.GONE);
        currentWeather = result.weather;
        prefs.saveLastWeather(currentWeather.getTemperatureC(), currentWeather.isRaining());

        tvWeatherCity.setText(currentWeather.getCity());
        String rainLabel = currentWeather.isRaining() ? "Rain" : "Dry";
        tvWeatherTemp.setText(Math.round(currentWeather.getTemperatureC()) + "°C · " + rainLabel);
        tvWeatherSummary.setText(currentWeather.getSummary());
        tvWeatherSource.setText(currentWeather.getNote());
        tvLaundryHint.setText(result.laundryCount == 0
                ? "All clean"
                : (result.laundryCount + " in laundry"));

        if (result.recommendations.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
        } else {
            tvEmpty.setVisibility(View.GONE);
        }
        adapter.setItems(result.recommendations);
    }

    @Override
    public void onWearToday(final OutfitRecommendation outfit) {
        dao.logOutfitWorn(outfit.getTitle(), outfit.getOccasion(), outfit.getGarments(), currentWeather);
        final List<Long> laundryCandidateIds = new ArrayList<>();
        for (Garment g : outfit.getGarments()) {
            if (Garment.CAT_TOP.equals(g.getCategory()) || Garment.CAT_DRESS.equals(g.getCategory())) {
                laundryCandidateIds.add(g.getId());
            }
        }
        if (getView() != null) {
            Snackbar bar = Snackbar.make(getView(),
                    "Logged \"" + outfit.getTitle() + "\" for today!", Snackbar.LENGTH_LONG);
            if (!laundryCandidateIds.isEmpty()) {
                bar.setAction("To Laundry", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        dao.setGarmentsLaundry(laundryCandidateIds, true);
                        loadDailyRecommendations(false);
                    }
                });
            }
            bar.show();
        }
        loadDailyRecommendations(false);
    }

    @Override
    public void onToggleSave(OutfitRecommendation outfit) {
        if (outfit.isSaved()) {
            dao.deleteSavedOutfitByKey(outfit.getOutfitKey());
            if (getView() != null) {
                Snackbar.make(getView(), "Removed from Saved Looks", Snackbar.LENGTH_SHORT).show();
            }
        } else {
            dao.saveOutfit(outfit);
            if (getView() != null) {
                Snackbar.make(getView(), "Saved outfit to your collection", Snackbar.LENGTH_SHORT).show();
            }
        }
        loadDailyRecommendations(false);
    }

    @Override
    public void onToggleLike(OutfitRecommendation outfit) {
        String next = outfit.isLiked() ? null : WardrobeDao.FEEDBACK_LIKED;
        dao.setOutfitFeedback(outfit.getOutfitKey(), next);
        loadDailyRecommendations(false);
    }

    @Override
    public void onToggleDislike(OutfitRecommendation outfit) {
        String next = outfit.isDisliked() ? null : WardrobeDao.FEEDBACK_DISLIKED;
        dao.setOutfitFeedback(outfit.getOutfitKey(), next);
        if (getView() != null && next != null) {
            Snackbar.make(getView(), "Downranked this combination", Snackbar.LENGTH_SHORT).show();
        }
        loadDailyRecommendations(false);
    }

    @Override
    public void onShare(OutfitRecommendation outfit) {
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("text/plain");
        share.putExtra(Intent.EXTRA_SUBJECT, "StyleMate Outfit: " + outfit.getTitle());
        share.putExtra(Intent.EXTRA_TEXT, outfit.buildShareText(currentWeather));
        startActivity(Intent.createChooser(share, "Share outfit via"));
    }

    @Override
    public void onGarmentSelected(Garment garment) {
        Intent intent = new Intent(requireContext(), GarmentDetailActivity.class);
        intent.putExtra(GarmentDetailActivity.EXTRA_GARMENT_ID, garment.getId());
        startActivity(intent);
    }

    private void selectOccasionChip(ChipGroup group, String occasion) {
        if ("EVERYDAY".equals(occasion)) group.check(R.id.chipOccEveryday);
        else if ("WEEKEND".equals(occasion)) group.check(R.id.chipOccWeekend);
        else if ("DATE".equals(occasion)) group.check(R.id.chipOccDate);
        else if ("TRAVEL".equals(occasion)) group.check(R.id.chipOccTravel);
        else if ("SPORT".equals(occasion)) group.check(R.id.chipOccSport);
        else group.check(R.id.chipOccCommute);
    }

    private String occasionFromChipId(int chipId) {
        if (chipId == R.id.chipOccEveryday) return "EVERYDAY";
        if (chipId == R.id.chipOccWeekend) return "WEEKEND";
        if (chipId == R.id.chipOccDate) return "DATE";
        if (chipId == R.id.chipOccTravel) return "TRAVEL";
        if (chipId == R.id.chipOccSport) return "SPORT";
        return "COMMUTE";
    }

    private static class TodayResult {
        final WeatherInfo weather;
        final List<OutfitRecommendation> recommendations;
        final int laundryCount;

        TodayResult(WeatherInfo weather, List<OutfitRecommendation> recommendations, int laundryCount) {
            this.weather = weather;
            this.recommendations = recommendations;
            this.laundryCount = laundryCount;
        }
    }

    @SuppressWarnings("deprecation")
    private static class LoadTodayTask extends AsyncTask<Void, Void, TodayResult> {
        private final WeakReference<TodayFragment> hostRef;
        private final Context appContext;
        private final int seq;
        private final String occasion;
        private final boolean fetchWeatherOnline;
        private final WeatherInfo cachedWeather;
        private final Double gpsLat;
        private final Double gpsLon;

        LoadTodayTask(TodayFragment host, int seq, String occasion, boolean fetchWeatherOnline,
                      WeatherInfo cachedWeather, Double gpsLat, Double gpsLon) {
            this.hostRef = new WeakReference<>(host);
            this.appContext = host.requireContext().getApplicationContext();
            this.seq = seq;
            this.occasion = occasion;
            this.fetchWeatherOnline = fetchWeatherOnline;
            this.cachedWeather = cachedWeather;
            this.gpsLat = gpsLat;
            this.gpsLon = gpsLon;
        }

        @Override
        protected TodayResult doInBackground(Void... voids) {
            UserPrefs prefs = new UserPrefs(appContext);
            WeatherInfo weather;
            if (!prefs.isUseLiveWeather()) {
                weather = new WeatherInfo(
                        prefs.getCity(),
                        prefs.getManualTempC(),
                        prefs.isManualRaining(),
                        WeatherInfo.SOURCE_MANUAL,
                        "Manual weather mode"
                );
            } else if (fetchWeatherOnline || cachedWeather == null
                    || (!WeatherInfo.SOURCE_LIVE.equals(cachedWeather.getSource())
                    && !WeatherInfo.SOURCE_GPS.equals(cachedWeather.getSource()))) {
                if (gpsLat != null && gpsLon != null) {
                    weather = WeatherClient.fetchByCoordinates(
                            gpsLat, gpsLon, "GPS (" + prefs.getCity() + ")",
                            prefs.getManualTempC(), prefs.isManualRaining());
                } else {
                    weather = WeatherClient.fetchByCity(
                            prefs.getCity(), prefs.getManualTempC(), prefs.isManualRaining());
                }
            } else {
                weather = cachedWeather;
            }

            WardrobeDao dao = new WardrobeDao(appContext);
            List<Garment> garments = dao.getAllGarments();
            int laundryCount = 0;
            for (Garment g : garments) {
                if (g.isInLaundry()) laundryCount++;
            }
            Map<String, String> feedback = dao.getFeedbackMap();
            Set<String> saved = dao.getSavedOutfitKeys();

            List<OutfitRecommendation> picks = OutfitRecommender.recommend(
                    garments, occasion, weather, feedback, saved,
                    prefs.getStyleKeywordList(), 5, prefs.isIndoorAcMode());
            return new TodayResult(weather, picks, laundryCount);
        }

        @Override
        protected void onPostExecute(TodayResult result) {
            TodayFragment host = hostRef.get();
            if (host != null) {
                host.renderResult(seq, result);
            }
        }
    }
}

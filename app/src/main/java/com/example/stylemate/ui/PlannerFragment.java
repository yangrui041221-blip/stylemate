package com.example.stylemate.ui;

import android.content.Context;
import android.content.Intent;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stylemate.R;
import com.example.stylemate.data.WardrobeDao;
import com.example.stylemate.logic.ImageLoader;
import com.example.stylemate.logic.OutfitRecommender;
import com.example.stylemate.logic.UserPrefs;
import com.example.stylemate.logic.WeatherClient;
import com.example.stylemate.model.DayForecast;
import com.example.stylemate.model.Garment;
import com.example.stylemate.model.OutfitRecommendation;
import com.example.stylemate.model.PackingItem;
import com.example.stylemate.ui.adapter.PackingAdapter;
import com.google.android.material.snackbar.Snackbar;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class PlannerFragment extends Fragment implements PackingAdapter.OnPackingActionListener {

    private static final String[] CYCLE_OCCASIONS = {
            "COMMUTE", "EVERYDAY", "WEEKEND", "DATE", "SPORT"
    };

    private TextView tvCitySub;
    private ProgressBar progressForecast;
    private LinearLayout forecastContainer;
    private Spinner spinnerTrip;
    private TextView tvPackingProgress;
    private EditText etAddItem;

    private WardrobeDao dao;
    private UserPrefs prefs;
    private PackingAdapter packingAdapter;

    private List<DayForecast> currentDays = new ArrayList<>();
    private int forecastSeq = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_planner, container, false);

        dao = new WardrobeDao(requireContext());
        prefs = new UserPrefs(requireContext());

        tvCitySub = root.findViewById(R.id.tvPlannerCitySub);
        progressForecast = root.findViewById(R.id.progressForecast);
        forecastContainer = root.findViewById(R.id.forecastDaysContainer);
        spinnerTrip = root.findViewById(R.id.spinnerTripPreset);
        tvPackingProgress = root.findViewById(R.id.tvPackingProgress);
        etAddItem = root.findViewById(R.id.etAddPackingItem);

        Button btnRefreshForecast = root.findViewById(R.id.btnRefreshForecast);
        Button btnGeneratePacking = root.findViewById(R.id.btnGeneratePacking);
        Button btnSharePacking = root.findViewById(R.id.btnSharePacking);
        Button btnAddPacking = root.findViewById(R.id.btnAddPackingItem);

        RecyclerView recycler = root.findViewById(R.id.recyclerPacking);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        packingAdapter = new PackingAdapter(this);
        recycler.setAdapter(packingAdapter);

        String savedTrip = prefs.getPackingTripType();
        String[] presets = getResources().getStringArray(R.array.trip_presets);
        for (int i = 0; i < presets.length; i++) {
            if (presets[i].equals(savedTrip)) {
                spinnerTrip.setSelection(i);
                break;
            }
        }

        btnRefreshForecast.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                loadForecastPlan(true);
            }
        });

        btnGeneratePacking.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String trip = spinnerTrip.getSelectedItem().toString();
                prefs.setPackingTripType(trip);
                List<Garment> closet = dao.getAllGarments();
                List<PackingItem> generated = OutfitRecommender.generatePackingItems(
                        closet, trip, prefs.getActiveTempC(), prefs.isActiveRaining());
                dao.replacePackingList(trip, generated);
                reloadPackingList();
                if (getView() != null) {
                    Snackbar.make(getView(), "Generated clean packing list for " + trip,
                            Snackbar.LENGTH_SHORT).show();
                }
            }
        });

        btnAddPacking.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String text = etAddItem.getText().toString().trim();
                if (text.isEmpty()) {
                    etAddItem.setError("Enter an item name");
                    return;
                }
                String trip = spinnerTrip.getSelectedItem().toString();
                dao.addPackingItem(text, "Custom", trip, 0);
                etAddItem.setText("");
                reloadPackingList();
            }
        });

        btnSharePacking.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sharePackingChecklist();
            }
        });

        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        tvCitySub.setText(prefs.getCity() + " · Non-repeating clean outfits (tap pill to switch occasion)");
        reloadPackingList();
        loadForecastPlan(currentDays.isEmpty());
    }

    private void loadForecastPlan(boolean fetchOnline) {
        if (!isAdded()) return;
        forecastSeq++;
        progressForecast.setVisibility(View.VISIBLE);
        new LoadForecastTask(this, forecastSeq, fetchOnline, currentDays).execute();
    }

    private void renderForecast(int seq, List<DayForecast> days) {
        if (!isAdded() || getView() == null || seq != forecastSeq) return;
        progressForecast.setVisibility(View.GONE);
        currentDays = days;
        forecastContainer.removeAllViews();

        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (int i = 0; i < days.size(); i++) {
            final DayForecast day = days.get(i);
            View card = inflater.inflate(R.layout.item_forecast_day, forecastContainer, false);
            TextView tvLabel = card.findViewById(R.id.tvDayLabel);
            TextView tvWeather = card.findViewById(R.id.tvDayWeather);
            Button btnOcc = card.findViewById(R.id.btnDayOccasion);
            TextView tvTitle = card.findViewById(R.id.tvDayOutfitTitle);
            TextView tvMeta = card.findViewById(R.id.tvDayOutfitMeta);
            LinearLayout thumbs = card.findViewById(R.id.dayThumbsRow);

            tvLabel.setText(day.getDateLabel());
            String wetText = day.isRaining()
                    ? ("Rain " + day.getRainProbPercent() + "%")
                    : ("Dry (" + day.getRainProbPercent() + "%)");
            tvWeather.setText(Math.round(day.getMinTempC()) + "–"
                    + Math.round(day.getMaxTempC()) + "°C · " + wetText);

            String occNice = day.getOccasion().substring(0, 1).toUpperCase(Locale.US)
                    + day.getOccasion().substring(1).toLowerCase(Locale.US);
            btnOcc.setText(occNice + " ↻");
            btnOcc.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    day.setOccasion(nextOccasion(day.getOccasion()));
                    loadForecastPlan(false);
                }
            });

            OutfitRecommendation outfit = day.getPlannedOutfit();
            if (outfit != null) {
                tvTitle.setText(outfit.getTitle());
                tvMeta.setText("Match " + outfit.getScore() + "/100 · " + outfit.getSummary());
                for (final Garment g : outfit.getGarments()) {
                    View mini = inflater.inflate(R.layout.item_garment_mini, thumbs, false);
                    ImageView iv = mini.findViewById(R.id.ivMiniGarment);
                    TextView tv = mini.findViewById(R.id.tvMiniLabel);
                    tv.setText(Garment.formatCategoryLabel(g.getCategory()));
                    ImageLoader.load(requireContext(), g.getImagePath(), iv, 150);
                    mini.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            Intent intent = new Intent(requireContext(), GarmentDetailActivity.class);
                            intent.putExtra(GarmentDetailActivity.EXTRA_GARMENT_ID, g.getId());
                            startActivity(intent);
                        }
                    });
                    thumbs.addView(mini);
                }
            } else {
                tvTitle.setText("No clean garments available");
                tvMeta.setText("Wash items in Laundry or add clothes in Wardrobe");
            }
            forecastContainer.addView(card);
        }
    }

    private String nextOccasion(String current) {
        for (int i = 0; i < CYCLE_OCCASIONS.length; i++) {
            if (CYCLE_OCCASIONS[i].equals(current)) {
                return CYCLE_OCCASIONS[(i + 1) % CYCLE_OCCASIONS.length];
            }
        }
        return "COMMUTE";
    }

    private void reloadPackingList() {
        if (!isAdded()) return;
        List<PackingItem> list = dao.getPackingItems();
        packingAdapter.setItems(list);
        updatePackingProgress(list);
    }

    private void updatePackingProgress(List<PackingItem> list) {
        int checked = 0;
        for (PackingItem item : list) {
            if (item.isChecked()) checked++;
        }
        tvPackingProgress.setText("Packed " + checked + " / " + list.size()
                + (list.size() == 1 ? " item" : " items"));
    }

    @Override
    public void onToggleChecked(PackingItem item, boolean checked) {
        dao.setPackingItemChecked(item.getId(), checked);
        reloadPackingList();
    }

    @Override
    public void onDeleteItem(PackingItem item) {
        dao.deletePackingItem(item.getId());
        reloadPackingList();
    }

    private void sharePackingChecklist() {
        List<PackingItem> list = packingAdapter.getItems();
        String trip = spinnerTrip.getSelectedItem().toString();
        StringBuilder sb = new StringBuilder();
        sb.append("StyleMate Packing Checklist — ").append(trip).append("\n");
        for (PackingItem item : list) {
            sb.append(item.isChecked() ? "[x] " : "[ ] ")
                    .append(item.getLabel())
                    .append(" (").append(item.getCategory()).append(")\n");
        }
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("text/plain");
        share.putExtra(Intent.EXTRA_SUBJECT, "StyleMate Packing List: " + trip);
        share.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(share, "Share packing list via"));
    }

    @SuppressWarnings("deprecation")
    private static class LoadForecastTask extends AsyncTask<Void, Void, List<DayForecast>> {
        private final WeakReference<PlannerFragment> hostRef;
        private final Context appContext;
        private final int seq;
        private final boolean fetchOnline;
        private final List<DayForecast> cachedDays;

        LoadForecastTask(PlannerFragment host, int seq, boolean fetchOnline, List<DayForecast> cachedDays) {
            this.hostRef = new WeakReference<>(host);
            this.appContext = host.requireContext().getApplicationContext();
            this.seq = seq;
            this.fetchOnline = fetchOnline;
            this.cachedDays = new ArrayList<>(cachedDays);
        }

        @Override
        protected List<DayForecast> doInBackground(Void... voids) {
            UserPrefs prefs = new UserPrefs(appContext);
            List<DayForecast> days;
            if (!fetchOnline && !cachedDays.isEmpty()) {
                days = cachedDays;
            } else if (fetchOnline || prefs.isUseLiveWeather()) {
                days = WeatherClient.fetchThreeDayForecast(
                        prefs.getCity(), prefs.getManualTempC(), prefs.isManualRaining());
            } else {
                days = WeatherClient.buildFallbackForecast(
                        prefs.getManualTempC(), prefs.isManualRaining(),
                        new String[]{"COMMUTE", "EVERYDAY", "WEEKEND"});
            }
            List<Garment> closet = new WardrobeDao(appContext).getAllGarments();
            OutfitRecommender.planMultiDayOutfits(
                    closet, days, prefs.isIndoorAcMode(), prefs.getStyleKeywordList());
            return days;
        }

        @Override
        protected void onPostExecute(List<DayForecast> days) {
            PlannerFragment host = hostRef.get();
            if (host != null) {
                host.renderForecast(seq, days);
            }
        }
    }
}

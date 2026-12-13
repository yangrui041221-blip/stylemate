package com.example.stylemate.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stylemate.R;
import com.example.stylemate.data.WardrobeDao;
import com.example.stylemate.model.Garment;
import com.example.stylemate.model.WearLogEntry;
import com.example.stylemate.ui.adapter.WearLogAdapter;

import java.util.List;

public class StatsPageFragment extends Fragment {

    private WardrobeDao dao;
    private TextView tvTotalGarments;
    private TextView tvDormant;
    private TextView tvMostWorn;
    private TextView tvSavedCount;
    private TextView tvHistoryEmpty;
    private WearLogAdapter logAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_stats_page, container, false);
        dao = new WardrobeDao(requireContext());

        tvTotalGarments = root.findViewById(R.id.tvStatTotalGarments);
        tvDormant = root.findViewById(R.id.tvStatDormant);
        tvMostWorn = root.findViewById(R.id.tvStatMostWorn);
        tvSavedCount = root.findViewById(R.id.tvStatSavedCount);
        tvHistoryEmpty = root.findViewById(R.id.tvHistoryEmpty);

        RecyclerView recycler = root.findViewById(R.id.recyclerWearLog);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        logAdapter = new WearLogAdapter();
        recycler.setAdapter(logAdapter);

        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshStats();
    }

    private void refreshStats() {
        if (!isAdded()) return;
        List<Garment> garments = dao.getAllGarments();
        long now = System.currentTimeMillis();
        int dormantCount = 0;
        int laundryCount = 0;
        Garment mostWorn = null;

        for (Garment g : garments) {
            if (g.isInLaundry()) {
                laundryCount++;
            }
            if (g.getDaysSinceLastWorn(now) >= 30) {
                dormantCount++;
            }
            if (mostWorn == null || g.getWearCount() > mostWorn.getWearCount()) {
                mostWorn = g;
            }
        }

        tvTotalGarments.setText(String.valueOf(garments.size()));
        tvDormant.setText(String.valueOf(dormantCount));
        if (mostWorn != null && mostWorn.getWearCount() > 0) {
            int wears = mostWorn.getWearCount();
            tvMostWorn.setText("Most worn: " + mostWorn.getName()
                    + " (" + wears + (wears == 1 ? " wear)" : " wears)"));
        } else {
            tvMostWorn.setText("Most worn: No wear records yet");
        }
        tvSavedCount.setText("Saved outfits: " + dao.getSavedOutfitKeys().size()
                + " · In laundry: " + laundryCount);

        List<WearLogEntry> logs = dao.getRecentWearLogs(20);
        logAdapter.setItems(logs);
        tvHistoryEmpty.setVisibility(logs.isEmpty() ? View.VISIBLE : View.GONE);
    }
}

package com.example.stylemate.ui;

import android.content.Intent;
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
import com.example.stylemate.logic.UserPrefs;
import com.example.stylemate.model.Garment;
import com.example.stylemate.model.SavedOutfit;
import com.example.stylemate.model.WeatherInfo;
import com.example.stylemate.ui.adapter.SavedOutfitAdapter;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

public class SavedOutfitsPageFragment extends Fragment implements SavedOutfitAdapter.OnSavedOutfitListener {

    private WardrobeDao dao;
    private SavedOutfitAdapter adapter;
    private TextView tvEmpty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_saved_outfits_page, container, false);
        dao = new WardrobeDao(requireContext());
        tvEmpty = root.findViewById(R.id.tvSavedEmpty);
        RecyclerView recycler = root.findViewById(R.id.recyclerSavedOutfits);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new SavedOutfitAdapter(this);
        recycler.setAdapter(adapter);
        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        if (!isAdded()) return;
        List<SavedOutfit> list = dao.getSavedOutfits();
        adapter.setItems(list);
        tvEmpty.setVisibility(list.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onWear(SavedOutfit outfit) {
        UserPrefs prefs = new UserPrefs(requireContext());
        WeatherInfo weather = new WeatherInfo(prefs.getCity(), prefs.getActiveTempC(),
                prefs.isActiveRaining(),
                prefs.isUseLiveWeather() ? WeatherInfo.SOURCE_LIVE : WeatherInfo.SOURCE_MANUAL, "");
        dao.logOutfitWorn(outfit.getTitle(), outfit.getOccasion(), outfit.getGarments(), weather);
        if (getView() != null) {
            Snackbar.make(getView(), "Logged \"" + outfit.getTitle() + "\" for today!", Snackbar.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onShare(SavedOutfit outfit) {
        StringBuilder sb = new StringBuilder();
        sb.append("StyleMate Saved Outfit: ").append(outfit.getTitle()).append("\n");
        sb.append("Occasion: ").append(outfit.getOccasion())
                .append(" | Score: ").append(outfit.getScore()).append("/100\n");
        for (Garment g : outfit.getGarments()) {
            sb.append("- ").append(g.getName()).append(" (").append(g.getColor()).append(")\n");
        }
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("text/plain");
        share.putExtra(Intent.EXTRA_TEXT, sb.toString());
        startActivity(Intent.createChooser(share, "Share saved outfit"));
    }

    @Override
    public void onDelete(SavedOutfit outfit) {
        dao.deleteSavedOutfitById(outfit.getId());
        reload();
        if (getView() != null) {
            Snackbar.make(getView(), "Removed \"" + outfit.getTitle() + "\"", Snackbar.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onGarmentClick(Garment garment) {
        Intent intent = new Intent(requireContext(), GarmentDetailActivity.class);
        intent.putExtra(GarmentDetailActivity.EXTRA_GARMENT_ID, garment.getId());
        startActivity(intent);
    }
}

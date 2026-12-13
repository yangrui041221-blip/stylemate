package com.example.stylemate.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.example.stylemate.R;
import com.example.stylemate.data.WardrobeDao;
import com.example.stylemate.logic.ImageLoader;
import com.example.stylemate.logic.OutfitRecommender;
import com.example.stylemate.logic.UserPrefs;
import com.example.stylemate.model.Garment;
import com.example.stylemate.model.OutfitRecommendation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MixOutfitActivity extends AppCompatActivity {

    private WardrobeDao dao;
    private UserPrefs prefs;

    private Spinner spinnerOccasion;
    private Spinner spinnerTop;
    private Spinner spinnerBottom;
    private Spinner spinnerOuterwear;
    private Spinner spinnerShoes;
    private LinearLayout thumbsContainer;
    private TextView tvMixScore;
    private TextView tvMixFeedback;
    private EditText etMixTitle;

    private final List<Garment> topsAndDresses = new ArrayList<>();
    private final List<Garment> bottoms = new ArrayList<>();
    private final List<Garment> outerwears = new ArrayList<>();
    private final List<Garment> shoesList = new ArrayList<>();

    private OutfitRecommendation currentPreview;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mix_outfit);

        Toolbar toolbar = findViewById(R.id.toolbarMix);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        dao = new WardrobeDao(this);
        prefs = new UserPrefs(this);

        spinnerOccasion = findViewById(R.id.spinnerMixOccasion);
        spinnerTop = findViewById(R.id.spinnerMixTop);
        spinnerBottom = findViewById(R.id.spinnerMixBottom);
        spinnerOuterwear = findViewById(R.id.spinnerMixOuterwear);
        spinnerShoes = findViewById(R.id.spinnerMixShoes);
        thumbsContainer = findViewById(R.id.mixThumbsContainer);
        tvMixScore = findViewById(R.id.tvMixScore);
        tvMixFeedback = findViewById(R.id.tvMixFeedback);
        etMixTitle = findViewById(R.id.etMixTitle);
        Button btnSave = findViewById(R.id.btnSaveMixOutfit);

        loadWardrobePools();

        AdapterView.OnItemSelectedListener listener = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updatePreview();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };

        spinnerOccasion.setOnItemSelectedListener(listener);
        spinnerTop.setOnItemSelectedListener(listener);
        spinnerBottom.setOnItemSelectedListener(listener);
        spinnerOuterwear.setOnItemSelectedListener(listener);
        spinnerShoes.setOnItemSelectedListener(listener);

        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveCustomOutfit();
            }
        });
    }

    private void loadWardrobePools() {
        List<Garment> all = dao.getAllGarments();
        for (Garment g : all) {
            if (g.isInLaundry()) continue;
            if (Garment.CAT_TOP.equals(g.getCategory()) || Garment.CAT_DRESS.equals(g.getCategory())) {
                topsAndDresses.add(g);
            } else if (Garment.CAT_BOTTOM.equals(g.getCategory())) {
                bottoms.add(g);
            } else if (Garment.CAT_OUTERWEAR.equals(g.getCategory())) {
                outerwears.add(g);
            } else if (Garment.CAT_SHOES.equals(g.getCategory())) {
                shoesList.add(g);
            }
        }

        bindGarmentSpinner(spinnerTop, topsAndDresses, false);
        bindGarmentSpinner(spinnerBottom, bottoms, true);
        bindGarmentSpinner(spinnerOuterwear, outerwears, true);
        bindGarmentSpinner(spinnerShoes, shoesList, true);

        if (bottoms.size() > 0) spinnerBottom.setSelection(1);
        if (shoesList.size() > 0) spinnerShoes.setSelection(1);
    }

    private void bindGarmentSpinner(Spinner spinner, List<Garment> list, boolean includeNone) {
        List<String> labels = new ArrayList<>();
        if (includeNone) {
            labels.add("None");
        }
        for (Garment g : list) {
            labels.add(g.getName() + " (" + g.getColor() + ")");
        }
        if (labels.isEmpty()) {
            labels.add("No items available");
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
    }

    private List<Garment> collectSelectedGarments() {
        List<Garment> selected = new ArrayList<>();
        if (!topsAndDresses.isEmpty()) {
            int pos = spinnerTop.getSelectedItemPosition();
            if (pos >= 0 && pos < topsAndDresses.size()) {
                selected.add(topsAndDresses.get(pos));
            }
        }
        Garment bottom = getOptionalSelection(spinnerBottom, bottoms);
        if (bottom != null) selected.add(bottom);

        Garment outer = getOptionalSelection(spinnerOuterwear, outerwears);
        if (outer != null) selected.add(outer);

        Garment shoes = getOptionalSelection(spinnerShoes, shoesList);
        if (shoes != null) selected.add(shoes);

        return selected;
    }

    private Garment getOptionalSelection(Spinner spinner, List<Garment> list) {
        int pos = spinner.getSelectedItemPosition();
        if (pos <= 0 || pos - 1 >= list.size()) {
            return null;
        }
        return list.get(pos - 1);
    }

    private void updatePreview() {
        List<Garment> combo = collectSelectedGarments();
        thumbsContainer.removeAllViews();

        if (combo.isEmpty()) {
            tvMixScore.setText("-- / 100");
            tvMixFeedback.setText("Select at least one garment to evaluate compatibility.");
            currentPreview = null;
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(this);
        for (Garment g : combo) {
            View mini = inflater.inflate(R.layout.item_garment_mini, thumbsContainer, false);
            ImageView iv = mini.findViewById(R.id.ivMiniGarment);
            TextView tv = mini.findViewById(R.id.tvMiniLabel);
            tv.setText(Garment.formatCategoryLabel(g.getCategory()));
            ImageLoader.load(this, g.getImagePath(), iv, 180);
            thumbsContainer.addView(mini);
        }

        String occasion = spinnerOccasion.getSelectedItem().toString();
        currentPreview = OutfitRecommender.evaluateOutfit(
                combo,
                occasion,
                prefs.getActiveTempC(),
                prefs.isActiveRaining(),
                Collections.<String, String>emptyMap(),
                Collections.<String>emptySet(),
                prefs.getStyleKeywordList(),
                System.currentTimeMillis(),
                0,
                prefs.isIndoorAcMode()
        );

        tvMixScore.setText(currentPreview.getScore() + " / 100");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < currentPreview.getReasons().size(); i++) {
            if (i > 0) sb.append("\n");
            sb.append("• ").append(currentPreview.getReasons().get(i));
        }
        tvMixFeedback.setText(sb.toString());
        if (etMixTitle.getText().toString().trim().isEmpty()) {
            etMixTitle.setHint(currentPreview.getTitle());
        }
    }

    private void saveCustomOutfit() {
        if (currentPreview == null || currentPreview.getGarments().isEmpty()) {
            Toast.makeText(this, "Please select garments first.", Toast.LENGTH_SHORT).show();
            return;
        }
        String customTitle = etMixTitle.getText().toString().trim();
        String finalTitle = customTitle.isEmpty() ? currentPreview.getTitle() : customTitle;
        String key = "custom-" + currentPreview.getOutfitKey();
        dao.saveOutfitRaw(
                key,
                finalTitle,
                currentPreview.getOccasion(),
                currentPreview.buildGarmentIdsCsv(),
                currentPreview.getScore(),
                "Custom built outfit"
        );
        Toast.makeText(this, "Saved \"" + finalTitle + "\"", Toast.LENGTH_SHORT).show();
        finish();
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

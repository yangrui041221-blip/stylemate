package com.example.stylemate.ui;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.appcompat.widget.Toolbar;

import com.example.stylemate.R;
import com.example.stylemate.data.WardrobeDao;
import com.example.stylemate.logic.ImageLoader;
import com.example.stylemate.model.Garment;

public class GarmentDetailActivity extends AppCompatActivity {

    public static final String EXTRA_GARMENT_ID = "extra_garment_id";

    private WardrobeDao dao;
    private Garment garment;

    private ImageView ivPhoto;
    private TextView tvMeta;
    private TextView tvWearStats;
    private SwitchCompat switchFavorite;
    private SwitchCompat switchLaundry;
    private EditText etName;
    private TextView tvWarmthLabel;
    private SeekBar seekWarmth;
    private EditText etNotes;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_garment_detail);

        Toolbar toolbar = findViewById(R.id.toolbarDetail);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        long id = getIntent().getLongExtra(EXTRA_GARMENT_ID, -1L);
        if (id <= 0L) {
            finish();
            return;
        }

        dao = new WardrobeDao(this);
        garment = dao.getGarmentById(id);
        if (garment == null) {
            Toast.makeText(this, "Garment not found.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        ivPhoto = findViewById(R.id.ivDetailPhoto);
        tvMeta = findViewById(R.id.tvDetailMeta);
        tvWearStats = findViewById(R.id.tvDetailWearStats);
        switchFavorite = findViewById(R.id.switchDetailFavorite);
        switchLaundry = findViewById(R.id.switchDetailLaundry);
        etName = findViewById(R.id.etDetailName);
        tvWarmthLabel = findViewById(R.id.tvDetailWarmthLabel);
        seekWarmth = findViewById(R.id.seekDetailWarmth);
        etNotes = findViewById(R.id.etDetailNotes);
        Button btnMarkWorn = findViewById(R.id.btnDetailMarkWorn);
        Button btnSave = findViewById(R.id.btnDetailSave);

        seekWarmth.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                tvWarmthLabel.setText("Warmth Level: " + (progress + 1) + " / 5");
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });

        bindGarment();

        switchLaundry.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                garment.setInLaundry(isChecked);
                dao.setGarmentLaundry(garment.getId(), isChecked);
            }
        });

        btnMarkWorn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dao.markGarmentWorn(garment.getId());
                garment = dao.getGarmentById(garment.getId());
                if (garment != null) {
                    bindGarment();
                }
                Toast.makeText(GarmentDetailActivity.this, "Wear count updated!", Toast.LENGTH_SHORT).show();
            }
        });

        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String newName = etName.getText().toString().trim();
                if (newName.isEmpty()) {
                    etName.setError("Please enter a garment name");
                    return;
                }
                int newWarmth = seekWarmth.getProgress() + 1;
                String newNotes = etNotes.getText().toString().trim();
                boolean fav = switchFavorite.isChecked();
                boolean inLaundry = switchLaundry.isChecked();
                dao.updateGarmentDetails(garment.getId(), newName, newWarmth, newNotes, fav, inLaundry);
                Toast.makeText(GarmentDetailActivity.this, "Garment updated", Toast.LENGTH_SHORT).show();
                finish();
            }
        });
    }

    private void bindGarment() {
        ImageLoader.load(this, garment.getImagePath(), ivPhoto, 640);
        String material = garment.getMaterial() == null || garment.getMaterial().isEmpty()
                ? "Fabric" : garment.getMaterial();
        tvMeta.setText(Garment.formatCategoryLabel(garment.getCategory())
                + " · " + garment.getColor()
                + " · " + Garment.formatSeasonLabel(garment.getSeason())
                + " · " + material);

        String lastWornText;
        if (garment.getLastWornAt() <= 0L) {
            lastWornText = "Not worn yet";
        } else {
            int days = garment.getDaysSinceLastWorn(System.currentTimeMillis());
            if (days == 0) {
                lastWornText = "Last worn today";
            } else {
                lastWornText = "Last worn " + days + (days == 1 ? " day ago" : " days ago");
            }
        }
        int wears = garment.getWearCount();
        tvWearStats.setText("Worn " + wears + (wears == 1 ? " time · " : " times · ") + lastWornText);

        switchFavorite.setChecked(garment.isFavorite());
        switchLaundry.setChecked(garment.isInLaundry());
        etName.setText(garment.getName());
        int warmthIdx = Math.max(0, Math.min(4, garment.getWarmth() - 1));
        seekWarmth.setProgress(warmthIdx);
        tvWarmthLabel.setText("Warmth Level: " + (warmthIdx + 1) + " / 5");
        etNotes.setText(garment.getNotes() == null ? "" : garment.getNotes());
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.garment_detail_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        if (item.getItemId() == R.id.action_delete_garment) {
            confirmDelete();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Delete Garment")
                .setMessage("Remove \"" + garment.getName() + "\" from your wardrobe?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        dao.deleteGarment(garment.getId());
                        Toast.makeText(GarmentDetailActivity.this, "Garment deleted", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                })
                .show();
    }
}

package com.example.stylemate.ui;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.FileProvider;

import com.example.stylemate.R;
import com.example.stylemate.data.WardrobeDao;
import com.example.stylemate.logic.ImageLoader;
import com.example.stylemate.model.Garment;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Locale;

public class AddGarmentActivity extends AppCompatActivity {

    private static final int REQ_PICK_PHOTO = 401;
    private static final int REQ_TAKE_PHOTO = 402;
    private static final String STATE_PHOTO_PATH = "state_photo_path";
    private static final String STATE_CAMERA_FILE = "state_camera_file";

    private ImageView ivPreview;
    private EditText etName;
    private Spinner spinnerCategory;
    private Spinner spinnerColor;
    private Spinner spinnerSeason;
    private TextView tvWarmthLabel;
    private SeekBar seekWarmth;
    private EditText etMaterial;
    private EditText etTags;
    private EditText etNotes;

    private String savedPhotoPath = "";
    private File pendingCameraFile = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_garment);

        Toolbar toolbar = findViewById(R.id.toolbarAdd);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        ivPreview = findViewById(R.id.ivAddPreview);
        etName = findViewById(R.id.etAddName);
        spinnerCategory = findViewById(R.id.spinnerAddCategory);
        spinnerColor = findViewById(R.id.spinnerAddColor);
        spinnerSeason = findViewById(R.id.spinnerAddSeason);
        tvWarmthLabel = findViewById(R.id.tvAddWarmthLabel);
        seekWarmth = findViewById(R.id.seekAddWarmth);
        etMaterial = findViewById(R.id.etAddMaterial);
        etTags = findViewById(R.id.etAddTags);
        etNotes = findViewById(R.id.etAddNotes);

        Button btnGallery = findViewById(R.id.btnPickGallery);
        Button btnCamera = findViewById(R.id.btnTakePhoto);
        Button btnSave = findViewById(R.id.btnSaveNewGarment);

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

        btnGallery.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
                pick.setType("image/*");
                startActivityForResult(Intent.createChooser(pick, "Select Garment Photo"), REQ_PICK_PHOTO);
            }
        });

        btnCamera.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                launchCamera();
            }
        });

        btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                saveGarment();
            }
        });

        if (savedInstanceState != null) {
            savedPhotoPath = savedInstanceState.getString(STATE_PHOTO_PATH, "");
            String camPath = savedInstanceState.getString(STATE_CAMERA_FILE, null);
            if (camPath != null && !camPath.isEmpty()) {
                pendingCameraFile = new File(camPath);
            }
            if (!savedPhotoPath.isEmpty()) {
                ivPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
                ImageLoader.load(this, savedPhotoPath, ivPreview, 500);
            }
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_PHOTO_PATH, savedPhotoPath);
        if (pendingCameraFile != null) {
            outState.putString(STATE_CAMERA_FILE, pendingCameraFile.getAbsolutePath());
        }
    }

    private void launchCamera() {
        try {
            File dir = new File(getFilesDir(), "garment_photos");
            if (!dir.exists()) dir.mkdirs();
            pendingCameraFile = new File(dir, "garment_" + System.currentTimeMillis() + ".jpg");
            Uri photoUri = FileProvider.getUriForFile(
                    this, getPackageName() + ".fileprovider", pendingCameraFile);
            Intent camIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            camIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoUri);
            camIntent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            if (camIntent.resolveActivity(getPackageManager()) != null) {
                startActivityForResult(camIntent, REQ_TAKE_PHOTO);
            } else {
                Toast.makeText(this, "No camera app available on this device.", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Toast.makeText(this, "Could not launch camera.", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK) return;

        if (requestCode == REQ_PICK_PHOTO && data != null && data.getData() != null) {
            String copied = copyUriToInternalFile(data.getData());
            if (copied != null) {
                savedPhotoPath = copied;
                ivPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
                ImageLoader.load(this, savedPhotoPath, ivPreview, 500);
            } else {
                Toast.makeText(this, "Failed to load selected image.", Toast.LENGTH_SHORT).show();
            }
        } else if (requestCode == REQ_TAKE_PHOTO && pendingCameraFile != null && pendingCameraFile.exists()) {
            savedPhotoPath = pendingCameraFile.getAbsolutePath();
            ivPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
            ImageLoader.load(this, savedPhotoPath, ivPreview, 500);
        }
    }

    private String copyUriToInternalFile(Uri uri) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                if (is == null) return null;
                BitmapFactory.decodeStream(is, null, bounds);
            }

            int inSampleSize = 1;
            int maxDim = Math.max(bounds.outWidth, bounds.outHeight);
            while (maxDim / inSampleSize > 1080) {
                inSampleSize *= 2;
            }

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = inSampleSize;
            Bitmap bmp;
            try (InputStream is = getContentResolver().openInputStream(uri)) {
                if (is == null) return null;
                bmp = BitmapFactory.decodeStream(is, null, opts);
            }
            if (bmp == null) return null;

            File dir = new File(getFilesDir(), "garment_photos");
            if (!dir.exists()) dir.mkdirs();
            File dest = new File(dir, "garment_" + System.currentTimeMillis() + ".jpg");
            try (FileOutputStream fos = new FileOutputStream(dest)) {
                bmp.compress(Bitmap.CompressFormat.JPEG, 82, fos);
            } finally {
                bmp.recycle();
            }
            return dest.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }

    private void saveGarment() {
        String name = etName.getText().toString().trim();
        if (name.isEmpty()) {
            etName.setError("Please enter a garment name");
            etName.requestFocus();
            return;
        }

        String category = spinnerCategory.getSelectedItem().toString();
        String color = spinnerColor.getSelectedItem().toString();
        String season = spinnerSeason.getSelectedItem().toString();
        int warmth = seekWarmth.getProgress() + 1;
        String material = etMaterial.getText().toString().trim();
        String tags = etTags.getText().toString().trim();
        String notes = etNotes.getText().toString().trim();

        Garment g = new Garment();
        g.setName(name);
        g.setCategory(category);
        g.setColor(color);
        g.setColorHex(Garment.defaultHexForColor(color));
        g.setSeason(season);
        g.setWarmth(warmth);
        g.setMaterial(material.isEmpty() ? "Cotton" : material);
        g.setTags(tags.isEmpty() ? category.toLowerCase(Locale.US) + ",casual" : tags);
        g.setNotes(notes);
        g.setImagePath(savedPhotoPath.isEmpty() ? defaultAssetForCategory(category) : savedPhotoPath);

        long id = new WardrobeDao(this).insertGarment(g);
        if (id > 0L) {
            Toast.makeText(this, "Added \"" + name + "\" to wardrobe", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, "Could not save garment.", Toast.LENGTH_SHORT).show();
        }
    }

    private String defaultAssetForCategory(String category) {
        if (Garment.CAT_BOTTOM.equals(category)) return "garments/g-navy-tailored-trousers.jpg";
        if (Garment.CAT_OUTERWEAR.equals(category)) return "garments/g-beige-trench-coat.jpg";
        if (Garment.CAT_DRESS.equals(category)) return "garments/g-black-little-black-dress.jpg";
        if (Garment.CAT_SHOES.equals(category)) return "garments/g-white-canvas-sneakers.jpg";
        if (Garment.CAT_ACCESSORY.equals(category)) return "garments/g-tan-leather-belt.jpg";
        return "garments/g-sky-stripe-shirt.jpg";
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

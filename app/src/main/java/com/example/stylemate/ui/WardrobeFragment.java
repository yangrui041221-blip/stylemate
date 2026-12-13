package com.example.stylemate.ui;

import android.content.Context;
import android.content.Intent;
import android.os.AsyncTask;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stylemate.R;
import com.example.stylemate.data.WardrobeDao;
import com.example.stylemate.model.Garment;
import com.example.stylemate.ui.adapter.GarmentAdapter;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import java.lang.ref.WeakReference;
import java.util.List;

public class WardrobeFragment extends Fragment implements GarmentAdapter.OnGarmentClickListener {

    private GarmentAdapter adapter;
    private TextView tvCount;
    private TextView tvEmpty;
    private Chip chipLaundry;
    private Button btnWashAll;
    private String selectedCategory = "ALL";
    private String searchQuery = "";
    private int querySeq = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_wardrobe, container, false);

        tvCount = root.findViewById(R.id.tvWardrobeCount);
        tvEmpty = root.findViewById(R.id.tvWardrobeEmpty);
        chipLaundry = root.findViewById(R.id.chipCatLaundry);
        btnWashAll = root.findViewById(R.id.btnWashAllLaundry);
        EditText etSearch = root.findViewById(R.id.etWardrobeSearch);
        ChipGroup catGroup = root.findViewById(R.id.chipGroupCategory);
        RecyclerView recycler = root.findViewById(R.id.recyclerWardrobe);
        FloatingActionButton fab = root.findViewById(R.id.fabAddGarment);

        recycler.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        adapter = new GarmentAdapter(this);
        recycler.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s == null ? "" : s.toString();
                loadGarments();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        catGroup.setOnCheckedChangeListener(new ChipGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(ChipGroup group, int checkedId) {
                selectedCategory = categoryFromChipId(checkedId);
                loadGarments();
            }
        });

        fab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(requireContext(), AddGarmentActivity.class));
            }
        });

        btnWashAll.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final WardrobeDao dao = new WardrobeDao(requireContext());
                final List<Long> washedIds = dao.clearAllLaundryAndReturnIds();
                loadGarments();
                if (getView() != null && !washedIds.isEmpty()) {
                    Snackbar.make(getView(),
                                    "Marked " + washedIds.size() + " laundry item(s) clean",
                                    Snackbar.LENGTH_LONG)
                            .setAction("UNDO", new View.OnClickListener() {
                                @Override
                                public void onClick(View undoView) {
                                    dao.setGarmentsLaundry(washedIds, true);
                                    loadGarments();
                                }
                            })
                            .show();
                }
            }
        });

        return root;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadGarments();
    }

    private void loadGarments() {
        if (!isAdded()) return;
        querySeq++;
        new LoadWardrobeTask(this, querySeq, selectedCategory, searchQuery).execute();
    }

    private void renderGarments(int seq, WardrobeResult res) {
        if (!isAdded() || getView() == null || seq != querySeq) return;
        adapter.setItems(res.filtered);
        int count = res.filtered.size();
        tvCount.setText(count + (count == 1 ? " garment" : " garments"));
        tvEmpty.setVisibility(res.filtered.isEmpty() ? View.VISIBLE : View.GONE);

        if (res.laundryCount > 0) {
            chipLaundry.setText("In Laundry (" + res.laundryCount + ")");
            btnWashAll.setText("Wash All (" + res.laundryCount + ")");
            btnWashAll.setVisibility(View.VISIBLE);
        } else {
            chipLaundry.setText("In Laundry");
            btnWashAll.setVisibility(View.GONE);
        }
    }

    @Override
    public void onGarmentClick(Garment garment) {
        Intent intent = new Intent(requireContext(), GarmentDetailActivity.class);
        intent.putExtra(GarmentDetailActivity.EXTRA_GARMENT_ID, garment.getId());
        startActivity(intent);
    }

    private String categoryFromChipId(int id) {
        if (id == R.id.chipCatLaundry) return WardrobeDao.FILTER_LAUNDRY;
        if (id == R.id.chipCatTop) return Garment.CAT_TOP;
        if (id == R.id.chipCatBottom) return Garment.CAT_BOTTOM;
        if (id == R.id.chipCatOuterwear) return Garment.CAT_OUTERWEAR;
        if (id == R.id.chipCatDress) return Garment.CAT_DRESS;
        if (id == R.id.chipCatShoes) return Garment.CAT_SHOES;
        if (id == R.id.chipCatAccessory) return Garment.CAT_ACCESSORY;
        return "ALL";
    }

    private static class WardrobeResult {
        final List<Garment> filtered;
        final int laundryCount;

        WardrobeResult(List<Garment> filtered, int laundryCount) {
            this.filtered = filtered;
            this.laundryCount = laundryCount;
        }
    }

    @SuppressWarnings("deprecation")
    private static class LoadWardrobeTask extends AsyncTask<Void, Void, WardrobeResult> {
        private final WeakReference<WardrobeFragment> hostRef;
        private final Context appContext;
        private final int seq;
        private final String category;
        private final String keyword;

        LoadWardrobeTask(WardrobeFragment host, int seq, String category, String keyword) {
            this.hostRef = new WeakReference<>(host);
            this.appContext = host.requireContext().getApplicationContext();
            this.seq = seq;
            this.category = category;
            this.keyword = keyword;
        }

        @Override
        protected WardrobeResult doInBackground(Void... voids) {
            WardrobeDao dao = new WardrobeDao(appContext);
            List<Garment> filtered = dao.searchGarments(category, keyword);
            int laundry = dao.searchGarments(WardrobeDao.FILTER_LAUNDRY, null).size();
            return new WardrobeResult(filtered, laundry);
        }

        @Override
        protected void onPostExecute(WardrobeResult res) {
            WardrobeFragment host = hostRef.get();
            if (host != null) {
                host.renderGarments(seq, res);
            }
        }
    }
}

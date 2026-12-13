package com.example.stylemate.ui.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stylemate.R;
import com.example.stylemate.model.WearLogEntry;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class WearLogAdapter extends RecyclerView.Adapter<WearLogAdapter.ViewHolder> {

    private final List<WearLogEntry> items = new ArrayList<>();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, HH:mm", Locale.US);

    public void setItems(List<WearLogEntry> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_wear_log, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        WearLogEntry entry = items.get(position);
        holder.tvTitle.setText(entry.getOutfitTitle());
        String weatherPart = Math.round(entry.getTemperatureC()) + "°C "
                + (entry.isRaining() ? "Rain" : "Dry");
        String datePart = dateFormat.format(new Date(entry.getWornAt()));
        holder.tvMeta.setText(entry.getOccasion() + " · " + weatherPart + " · " + datePart);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTitle;
        final TextView tvMeta;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvLogTitle);
            tvMeta = itemView.findViewById(R.id.tvLogMeta);
        }
    }
}

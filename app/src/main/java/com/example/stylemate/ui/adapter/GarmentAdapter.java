package com.example.stylemate.ui.adapter;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stylemate.R;
import com.example.stylemate.logic.ImageLoader;
import com.example.stylemate.model.Garment;

import java.util.ArrayList;
import java.util.List;

public class GarmentAdapter extends RecyclerView.Adapter<GarmentAdapter.ViewHolder> {

    public interface OnGarmentClickListener {
        void onGarmentClick(Garment garment);
    }

    private final List<Garment> items = new ArrayList<>();
    private final OnGarmentClickListener listener;

    public GarmentAdapter(OnGarmentClickListener listener) {
        this.listener = listener;
    }

    public void setItems(List<Garment> garments) {
        items.clear();
        if (garments != null) {
            items.addAll(garments);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_garment_card, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final Garment g = items.get(position);
        holder.tvName.setText(g.getName());
        holder.tvMeta.setText(g.getColor() + " · " + Garment.formatCategoryLabel(g.getCategory()));
        holder.tvWearCount.setText(g.getWearCount() + "x");
        holder.ivFavorite.setVisibility(g.isFavorite() ? View.VISIBLE : View.GONE);
        holder.tvLaundryBadge.setVisibility(g.isInLaundry() ? View.VISIBLE : View.GONE);

        GradientDrawable dot = (GradientDrawable) holder.viewColorDot.getBackground().mutate();
        try {
            String hex = g.getColorHex() != null ? g.getColorHex() : Garment.defaultHexForColor(g.getColor());
            dot.setColor(Color.parseColor(hex));
        } catch (IllegalArgumentException e) {
            dot.setColor(Color.GRAY);
        }

        ImageLoader.load(holder.itemView.getContext(), g.getImagePath(), holder.ivThumb, 360);
        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onGarmentClick(g);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivThumb;
        final ImageView ivFavorite;
        final TextView tvLaundryBadge;
        final TextView tvName;
        final TextView tvMeta;
        final TextView tvWearCount;
        final View viewColorDot;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            ivThumb = itemView.findViewById(R.id.ivGarmentThumb);
            ivFavorite = itemView.findViewById(R.id.ivFavoriteBadge);
            tvLaundryBadge = itemView.findViewById(R.id.tvLaundryBadge);
            tvName = itemView.findViewById(R.id.tvGarmentName);
            tvMeta = itemView.findViewById(R.id.tvGarmentMeta);
            tvWearCount = itemView.findViewById(R.id.tvGarmentWearCount);
            viewColorDot = itemView.findViewById(R.id.viewColorDot);
        }
    }
}

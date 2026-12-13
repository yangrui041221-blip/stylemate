package com.example.stylemate.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stylemate.R;
import com.example.stylemate.logic.ImageLoader;
import com.example.stylemate.model.Garment;
import com.example.stylemate.model.SavedOutfit;

import java.util.ArrayList;
import java.util.List;

public class SavedOutfitAdapter extends RecyclerView.Adapter<SavedOutfitAdapter.ViewHolder> {

    public interface OnSavedOutfitListener {
        void onWear(SavedOutfit outfit);
        void onShare(SavedOutfit outfit);
        void onDelete(SavedOutfit outfit);
        void onGarmentClick(Garment garment);
    }

    private final List<SavedOutfit> items = new ArrayList<>();
    private final OnSavedOutfitListener listener;

    public SavedOutfitAdapter(OnSavedOutfitListener listener) {
        this.listener = listener;
    }

    public void setItems(List<SavedOutfit> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_saved_outfit, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final SavedOutfit outfit = items.get(position);
        Context ctx = holder.itemView.getContext();

        holder.tvTitle.setText(outfit.getTitle());
        holder.tvScore.setText(outfit.getScore() + " / 100");
        holder.tvMeta.setText(outfit.getOccasion() + " · " + outfit.getGarments().size() + " pieces");
        if (outfit.getNote() != null && !outfit.getNote().trim().isEmpty()) {
            holder.tvNote.setVisibility(View.VISIBLE);
            holder.tvNote.setText(outfit.getNote());
        } else {
            holder.tvNote.setVisibility(View.GONE);
        }

        holder.thumbs.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(ctx);
        for (final Garment g : outfit.getGarments()) {
            View mini = inflater.inflate(R.layout.item_garment_mini, holder.thumbs, false);
            ImageView iv = mini.findViewById(R.id.ivMiniGarment);
            TextView tv = mini.findViewById(R.id.tvMiniLabel);
            tv.setText(Garment.formatCategoryLabel(g.getCategory()));
            ImageLoader.load(ctx, g.getImagePath(), iv, 180);
            mini.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) listener.onGarmentClick(g);
                }
            });
            holder.thumbs.addView(mini);
        }

        holder.btnWear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onWear(outfit);
            }
        });
        holder.btnShare.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onShare(outfit);
            }
        });
        holder.btnDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onDelete(outfit);
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final TextView tvTitle;
        final TextView tvScore;
        final TextView tvMeta;
        final TextView tvNote;
        final LinearLayout thumbs;
        final Button btnWear;
        final Button btnShare;
        final Button btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvSavedTitle);
            tvScore = itemView.findViewById(R.id.tvSavedScore);
            tvMeta = itemView.findViewById(R.id.tvSavedMeta);
            tvNote = itemView.findViewById(R.id.tvSavedNote);
            thumbs = itemView.findViewById(R.id.savedThumbsContainer);
            btnWear = itemView.findViewById(R.id.btnSavedWear);
            btnShare = itemView.findViewById(R.id.btnSavedShare);
            btnDelete = itemView.findViewById(R.id.btnSavedDelete);
        }
    }
}

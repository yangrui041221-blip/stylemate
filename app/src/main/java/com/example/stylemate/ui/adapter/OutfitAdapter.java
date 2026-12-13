package com.example.stylemate.ui.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stylemate.R;
import com.example.stylemate.logic.ImageLoader;
import com.example.stylemate.model.Garment;
import com.example.stylemate.model.OutfitRecommendation;

import java.util.ArrayList;
import java.util.List;

public class OutfitAdapter extends RecyclerView.Adapter<OutfitAdapter.ViewHolder> {

    public interface OnOutfitActionListener {
        void onWearToday(OutfitRecommendation outfit);
        void onToggleSave(OutfitRecommendation outfit);
        void onToggleLike(OutfitRecommendation outfit);
        void onToggleDislike(OutfitRecommendation outfit);
        void onShare(OutfitRecommendation outfit);
        void onGarmentSelected(Garment garment);
    }

    private final List<OutfitRecommendation> items = new ArrayList<>();
    private final OnOutfitActionListener listener;

    public OutfitAdapter(OnOutfitActionListener listener) {
        this.listener = listener;
    }

    public void setItems(List<OutfitRecommendation> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_outfit_card, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final OutfitRecommendation outfit = items.get(position);
        Context ctx = holder.itemView.getContext();

        holder.tvTitle.setText(outfit.getTitle());
        holder.tvScore.setText(outfit.getScore() + " / 100");
        holder.tvSummary.setText(outfit.getSummary());

        StringBuilder reasonsText = new StringBuilder();
        for (int i = 0; i < outfit.getReasons().size(); i++) {
            if (i > 0) reasonsText.append("\n");
            reasonsText.append("• ").append(outfit.getReasons().get(i));
        }
        holder.tvReasons.setText(reasonsText.toString());
        holder.tvTip.setText(outfit.getStylingTip());

        // Populate garment thumbnails row
        holder.thumbsContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(ctx);
        for (final Garment g : outfit.getGarments()) {
            View mini = inflater.inflate(R.layout.item_garment_mini, holder.thumbsContainer, false);
            ImageView iv = mini.findViewById(R.id.ivMiniGarment);
            TextView tv = mini.findViewById(R.id.tvMiniLabel);
            tv.setText(Garment.formatCategoryLabel(g.getCategory()));
            ImageLoader.load(ctx, g.getImagePath(), iv, 200);
            mini.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (listener != null) listener.onGarmentSelected(g);
                }
            });
            holder.thumbsContainer.addView(mini);
        }

        int accent = ContextCompat.getColor(ctx, R.color.brand_accent);
        int primary = ContextCompat.getColor(ctx, R.color.brand_primary);
        int secondary = ContextCompat.getColor(ctx, R.color.text_secondary);

        holder.btnSave.setText(outfit.isSaved() ? R.string.action_saved : R.string.action_save);
        holder.btnSave.setTextColor(outfit.isSaved() ? accent : primary);

        holder.btnLike.setText(outfit.isLiked() ? "Liked" : "Like");
        holder.btnLike.setTextColor(outfit.isLiked() ? accent : secondary);

        holder.btnDislike.setText(outfit.isDisliked() ? "Skipped" : "Skip");
        holder.btnDislike.setTextColor(outfit.isDisliked()
                ? ContextCompat.getColor(ctx, R.color.status_warn) : secondary);

        holder.btnWear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onWearToday(outfit);
            }
        });
        holder.btnSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onToggleSave(outfit);
            }
        });
        holder.btnLike.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onToggleLike(outfit);
            }
        });
        holder.btnDislike.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onToggleDislike(outfit);
            }
        });
        holder.btnShare.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) listener.onShare(outfit);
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
        final TextView tvSummary;
        final LinearLayout thumbsContainer;
        final TextView tvReasons;
        final TextView tvTip;
        final Button btnWear;
        final Button btnSave;
        final Button btnLike;
        final Button btnDislike;
        final ImageButton btnShare;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tvOutfitTitle);
            tvScore = itemView.findViewById(R.id.tvOutfitScore);
            tvSummary = itemView.findViewById(R.id.tvOutfitSummary);
            thumbsContainer = itemView.findViewById(R.id.garmentThumbsContainer);
            tvReasons = itemView.findViewById(R.id.tvOutfitReasons);
            tvTip = itemView.findViewById(R.id.tvOutfitTip);
            btnWear = itemView.findViewById(R.id.btnWearToday);
            btnSave = itemView.findViewById(R.id.btnSaveOutfit);
            btnLike = itemView.findViewById(R.id.btnLikeOutfit);
            btnDislike = itemView.findViewById(R.id.btnDislikeOutfit);
            btnShare = itemView.findViewById(R.id.btnShareOutfit);
        }
    }
}

package com.example.stylemate.ui.adapter;

import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stylemate.R;
import com.example.stylemate.model.PackingItem;

import java.util.ArrayList;
import java.util.List;

public class PackingAdapter extends RecyclerView.Adapter<PackingAdapter.ViewHolder> {

    public interface OnPackingActionListener {
        void onToggleChecked(PackingItem item, boolean checked);
        void onDeleteItem(PackingItem item);
    }

    private final List<PackingItem> items = new ArrayList<>();
    private final OnPackingActionListener listener;

    public PackingAdapter(OnPackingActionListener listener) {
        this.listener = listener;
    }

    public void setItems(List<PackingItem> list) {
        items.clear();
        if (list != null) {
            items.addAll(list);
        }
        notifyDataSetChanged();
    }

    public List<PackingItem> getItems() {
        return items;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_packing_row, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        final PackingItem item = items.get(position);
        holder.cbItem.setOnCheckedChangeListener(null);
        holder.cbItem.setText(item.getLabel());
        holder.cbItem.setChecked(item.isChecked());

        if (item.isChecked()) {
            holder.cbItem.setPaintFlags(holder.cbItem.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            holder.cbItem.setTextColor(ContextCompat.getColor(
                    holder.itemView.getContext(), R.color.text_secondary));
        } else {
            holder.cbItem.setPaintFlags(holder.cbItem.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            holder.cbItem.setTextColor(ContextCompat.getColor(
                    holder.itemView.getContext(), R.color.text_primary));
        }

        holder.tvCategory.setText(item.getCategory());
        holder.cbItem.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
                item.setChecked(isChecked);
                if (listener != null) {
                    listener.onToggleChecked(item, isChecked);
                }
            }
        });

        holder.btnDelete.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (listener != null) {
                    listener.onDeleteItem(item);
                }
            }
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        final CheckBox cbItem;
        final TextView tvCategory;
        final TextView btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            cbItem = itemView.findViewById(R.id.cbPackingItem);
            tvCategory = itemView.findViewById(R.id.tvPackingCategory);
            btnDelete = itemView.findViewById(R.id.btnDeletePackingItem);
        }
    }
}

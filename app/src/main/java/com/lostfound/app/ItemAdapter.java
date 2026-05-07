package com.lostfound.app;

import android.content.Context;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ItemAdapter extends RecyclerView.Adapter<ItemAdapter.ViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(LostFoundItem item);
    }

    private final Context context;
    private final List<LostFoundItem> items;
    private final OnItemClickListener listener;

    public ItemAdapter(Context context, List<LostFoundItem> items,
                       OnItemClickListener listener) {
        this.context = context;
        this.items = items;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_card, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        LostFoundItem item = items.get(position);

        holder.tvTitle.setText(item.getDescription().length() > 40
                ? item.getDescription().substring(0, 40) + "..."
                : item.getDescription());
        holder.tvLocation.setText(item.getLocation());
        holder.tvTimestamp.setText(item.getTimestamp());
        holder.tvCategory.setText(item.getCategory());
        holder.tvPostType.setText(item.getPostType());

        if ("Found".equals(item.getPostType())) {
            holder.tvPostType.setBackgroundResource(R.drawable.badge_found);
            holder.tvPostType.setTextColor(
                    context.getResources().getColor(
                            R.color.badge_found_text, null));
        } else {
            holder.tvPostType.setBackgroundResource(R.drawable.badge_lost);
            holder.tvPostType.setTextColor(
                    context.getResources().getColor(
                            R.color.badge_lost_text, null));
        }

        if (item.getImagePath() != null && !item.getImagePath().isEmpty()) {
            try {
                Uri imageUri = Uri.parse(item.getImagePath());
                holder.ivThumb.setImageURI(null);
                holder.ivThumb.setImageURI(imageUri);
                if (holder.ivThumb.getDrawable() == null) {
                    holder.ivThumb.setImageResource(
                            android.R.drawable.ic_menu_gallery);
                }
            } catch (Exception e) {
                holder.ivThumb.setImageResource(
                        android.R.drawable.ic_menu_gallery);
            }
        } else {
            holder.ivThumb.setImageResource(
                    android.R.drawable.ic_menu_gallery);
        }

        holder.itemView.setOnClickListener(v -> listener.onItemClick(item));
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView ivThumb;
        TextView tvTitle, tvLocation, tvTimestamp, tvCategory, tvPostType;

        ViewHolder(View itemView) {
            super(itemView);
            ivThumb = itemView.findViewById(R.id.iv_item_thumb);
            tvTitle = itemView.findViewById(R.id.tv_item_title);
            tvLocation = itemView.findViewById(R.id.tv_item_location);
            tvTimestamp = itemView.findViewById(R.id.tv_item_timestamp);
            tvCategory = itemView.findViewById(R.id.tv_item_category);
            tvPostType = itemView.findViewById(R.id.tv_item_post_type);
        }
    }
}
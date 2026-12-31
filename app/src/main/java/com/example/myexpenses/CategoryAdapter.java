package com.example.myexpenses;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder> {

    public interface OnCategoryListener {
        void onClick(CategoryTotal item);
        void onLongClick(CategoryTotal item);
    }

    private List<CategoryTotal> categories = new ArrayList<>();
    private final OnCategoryListener listener;

    public CategoryAdapter(OnCategoryListener listener) {
        this.listener = listener;
    }

    public void setCategories(List<CategoryTotal> list) {
        if (list != null) {
            this.categories = list;
        } else {
            this.categories = new ArrayList<>();
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category, parent, false);
        return new CategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        final CategoryTotal item = categories.get(position);
        Context context = holder.itemView.getContext();

        holder.tvName.setText(item.name);
        holder.tvRatio.setText(formatNumber(item.total) + " / " + formatNumber(item.budget));

        double ratio = 0;
        if (item.budget > 0) {
            ratio = item.total / item.budget;
        }

        int percent = (int) Math.round(ratio * 100);
        holder.progressBudget.setProgress(Math.min(100, percent));
        holder.tvPercent.setText(percent + "%");

        if (item.total > item.budget) {
            int errorColor = ContextCompat.getColor(context, R.color.red);
            holder.tvRatio.setTextColor(errorColor);
            holder.tvStatus.setTextColor(errorColor);
            holder.progressBudget.setProgressTintList(ColorStateList.valueOf(errorColor));
            holder.tvStatus.setText("تجاوزت الميزانية بـ " + formatNumber(item.total - item.budget));
        } else if (ratio >= 0.80) {
            int warningColor = ContextCompat.getColor(context, R.color.orange);
            holder.tvRatio.setTextColor(warningColor);
            holder.tvStatus.setTextColor(warningColor);
            holder.progressBudget.setProgressTintList(ColorStateList.valueOf(warningColor));
            holder.tvStatus.setText("اقتربت من الحد • متبقي " + formatNumber(item.budget - item.total));
        } else if (item.total == 0) {
            holder.tvRatio.setTextColor(ContextCompat.getColor(context, R.color.navy));
            holder.tvStatus.setTextColor(ContextCompat.getColor(context, R.color.gray));
            holder.progressBudget.setProgressTintList(ColorStateList.valueOf(ContextCompat.getColor(context, R.color.primary)));
            holder.tvStatus.setText("لا مصاريف بعد");
        } else {
            int successColor = ContextCompat.getColor(context, R.color.green);
            holder.tvRatio.setTextColor(ContextCompat.getColor(context, R.color.navy));
            holder.tvStatus.setTextColor(successColor);
            holder.progressBudget.setProgressTintList(ColorStateList.valueOf(successColor));
            holder.tvStatus.setText("متبقي " + formatNumber(item.budget - item.total));
        }

        holder.itemView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onClick(item);
            }
        });

        holder.itemView.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                listener.onLongClick(item);
                return true;
            }
        });
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    private String formatNumber(double value) {
        double rounded = Math.round(value * 100.0) / 100.0;
        if (rounded == (long) rounded) {
            return String.valueOf((long) rounded);
        }
        return String.valueOf(rounded);
    }

    static class CategoryViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvRatio, tvStatus, tvPercent;
        ProgressBar progressBudget;

        CategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvCategoryName);
            tvRatio = itemView.findViewById(R.id.tvCategoryRatio);
            tvStatus = itemView.findViewById(R.id.tvCategoryStatus);
            tvPercent = itemView.findViewById(R.id.tvCategoryPercent);
            progressBudget = itemView.findViewById(R.id.progressBudget);
        }
    }
}
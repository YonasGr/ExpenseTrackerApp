package com.expensetracker.budget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.data.model.BudgetWithSpent;
import com.expensetracker.ui.CategoryIcons;
import com.expensetracker.ui.Colors;
import com.expensetracker.ui.MoneyFormatter;

import java.util.Objects;

/**
 * One card per expense category: spent against limit, a progress bar colored by usage and a
 * status line. Used by the Budget screen (tappable) and the Reports screen (read-only).
 */
public class BudgetAdapter extends ListAdapter<BudgetWithSpent, BudgetAdapter.Holder> {

    public interface OnItemClick {
        void onItemClick(BudgetWithSpent item);
    }

    private static final DiffUtil.ItemCallback<BudgetWithSpent> DIFF =
            new DiffUtil.ItemCallback<BudgetWithSpent>() {
                @Override
                public boolean areItemsTheSame(@NonNull BudgetWithSpent a, @NonNull BudgetWithSpent b) {
                    return a.categoryId == b.categoryId;
                }

                @Override
                public boolean areContentsTheSame(@NonNull BudgetWithSpent a, @NonNull BudgetWithSpent b) {
                    return Double.compare(a.limitAmount, b.limitAmount) == 0
                            && Double.compare(a.spent, b.spent) == 0
                            && Objects.equals(a.categoryName, b.categoryName)
                            && Objects.equals(a.iconKey, b.iconKey);
                }
            };

    @Nullable
    private final OnItemClick listener;

    /** @param listener called when a row is tapped, or null for a read-only list */
    public BudgetAdapter(@Nullable OnItemClick listener) {
        super(DIFF);
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_budget, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        BudgetWithSpent item = getItem(position);
        Context context = holder.itemView.getContext();
        BudgetMath.Level level = BudgetMath.level(item.spent, item.limitAmount);

        holder.name.setText(item.categoryName);
        CategoryIcons.show(holder.icon, item.iconKey);

        if (level == BudgetMath.Level.NONE) {
            holder.amounts.setText(MoneyFormatter.format(item.spent));
            holder.progress.setVisibility(View.GONE);
            holder.status.setText(R.string.budget_no_limit);
            holder.status.setTextColor(Colors.forLevel(context, level));
        } else {
            holder.amounts.setText(context.getString(R.string.budget_amounts,
                    MoneyFormatter.format(item.spent), MoneyFormatter.format(item.limitAmount)));
            int color = Colors.forLevel(context, level);
            holder.progress.setVisibility(View.VISIBLE);
            holder.progress.setProgress(BudgetMath.progress(item.spent, item.limitAmount));
            holder.progress.setProgressTintList(
                    ColorStateList.valueOf(Colors.barForLevel(context, level)));
            holder.status.setTextColor(color);
            holder.status.setText(level == BudgetMath.Level.OVER
                    ? context.getString(R.string.budget_over_by,
                            MoneyFormatter.format(item.spent - item.limitAmount))
                    : context.getString(R.string.budget_percent_used,
                            BudgetMath.percentUsed(item.spent, item.limitAmount)));
        }

        holder.icon.setBackgroundTintList(level == BudgetMath.Level.OVER
                ? ColorStateList.valueOf(ContextCompat.getColor(context, R.color.error_container))
                : null);
        holder.itemView.setClickable(listener != null);
        holder.itemView.setOnClickListener(listener == null ? null : v -> listener.onItemClick(item));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView name;
        final TextView amounts;
        final ProgressBar progress;
        final TextView status;

        Holder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.iv_icon);
            name = itemView.findViewById(R.id.tv_name);
            amounts = itemView.findViewById(R.id.tv_amounts);
            progress = itemView.findViewById(R.id.pb_usage);
            status = itemView.findViewById(R.id.tv_status);
        }
    }
}

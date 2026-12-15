package com.expensetracker.planning;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.data.entity.RecurringRule;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.Frequency;
import com.expensetracker.data.model.RecurringWithCategory;
import com.expensetracker.ui.CategoryIcons;
import com.expensetracker.ui.Dates;
import com.expensetracker.ui.MoneyFormatter;

import java.util.Objects;

/** Rows of repeating entries: category, how often, the next date and the signed amount. */
public class RecurringAdapter
        extends ListAdapter<RecurringWithCategory, RecurringAdapter.Holder> {

    public interface OnItemClick {
        void onItemClick(RecurringWithCategory item);
    }

    private static final float PAUSED_ALPHA = 0.55f;

    private static final DiffUtil.ItemCallback<RecurringWithCategory> DIFF =
            new DiffUtil.ItemCallback<RecurringWithCategory>() {
                @Override
                public boolean areItemsTheSame(@NonNull RecurringWithCategory a,
                        @NonNull RecurringWithCategory b) {
                    return a.rule.id == b.rule.id;
                }

                @Override
                public boolean areContentsTheSame(@NonNull RecurringWithCategory a,
                        @NonNull RecurringWithCategory b) {
                    return a.rule.active == b.rule.active
                            && a.rule.nextDate == b.rule.nextDate
                            && Double.compare(a.rule.amount, b.rule.amount) == 0
                            && Objects.equals(a.rule.note, b.rule.note)
                            && Objects.equals(a.categoryName, b.categoryName)
                            && Objects.equals(a.categoryIcon, b.categoryIcon);
                }
            };

    private final OnItemClick listener;

    public RecurringAdapter(OnItemClick listener) {
        super(DIFF);
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_recurring, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        RecurringWithCategory item = getItem(position);
        RecurringRule rule = item.rule;
        Context context = holder.itemView.getContext();
        boolean income = EntryType.INCOME.equals(rule.type);

        holder.title.setText(title(item));
        String frequency = context.getString(frequencyLabel(rule.frequency));
        holder.details.setText(rule.active
                ? context.getString(R.string.recurring_next, frequency, Dates.format(rule.nextDate))
                : context.getString(R.string.recurring_paused, frequency));
        holder.amount.setText((income ? "+" : "-") + MoneyFormatter.format(rule.amount));
        holder.amount.setTextColor(
                ContextCompat.getColor(context, income ? R.color.income : R.color.on_surface));
        CategoryIcons.show(holder.icon, item.categoryIcon);
        holder.itemView.setAlpha(rule.active ? 1f : PAUSED_ALPHA);
        holder.itemView.setOnClickListener(v -> listener.onItemClick(item));
        holder.more.setOnClickListener(v -> listener.onItemClick(item));
    }

    /** The note when there is one, since "Netflix" says more than its category. */
    static String title(RecurringWithCategory item) {
        String note = item.rule.note;
        return note == null || note.isEmpty() ? item.categoryName : note;
    }

    @StringRes
    private static int frequencyLabel(String frequency) {
        switch (frequency) {
            case Frequency.DAILY:
                return R.string.frequency_daily;
            case Frequency.WEEKLY:
                return R.string.frequency_weekly;
            case Frequency.YEARLY:
                return R.string.frequency_yearly;
            default:
                return R.string.frequency_monthly;
        }
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView title;
        final TextView details;
        final TextView amount;
        final View more;

        Holder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.iv_icon);
            title = itemView.findViewById(R.id.tv_category);
            details = itemView.findViewById(R.id.tv_details);
            amount = itemView.findViewById(R.id.tv_amount);
            more = itemView.findViewById(R.id.btn_more);
        }
    }
}

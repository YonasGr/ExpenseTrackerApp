package com.expensetracker.budget;

import android.content.res.Resources;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.data.model.CategoryUsage;
import com.expensetracker.ui.CategoryIcons;
import com.expensetracker.ui.MoneyFormatter;

/** Category rows: icon, name, how much it is used, and a badge for built-in categories. */
public class CategoryAdapter extends ListAdapter<CategoryUsage, CategoryAdapter.Holder> {

    public interface OnItemClick {
        void onItemClick(CategoryUsage item);
    }

    private static final DiffUtil.ItemCallback<CategoryUsage> DIFF =
            new DiffUtil.ItemCallback<CategoryUsage>() {
                @Override
                public boolean areItemsTheSame(@NonNull CategoryUsage a, @NonNull CategoryUsage b) {
                    return a.category.id == b.category.id;
                }

                @Override
                public boolean areContentsTheSame(
                        @NonNull CategoryUsage a, @NonNull CategoryUsage b) {
                    return a.category.name.equals(b.category.name)
                            && a.category.iconKey.equals(b.category.iconKey)
                            && a.category.isDefault == b.category.isDefault
                            && a.entryCount == b.entryCount
                            && Double.compare(a.total, b.total) == 0;
                }
            };

    private final OnItemClick listener;

    public CategoryAdapter(OnItemClick listener) {
        super(DIFF);
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        CategoryUsage item = getItem(position);
        Resources res = holder.itemView.getResources();
        holder.name.setText(item.category.name);
        holder.usage.setText(item.entryCount == 0
                ? res.getString(R.string.category_unused)
                : res.getQuantityString(R.plurals.entries_with_total, item.entryCount,
                        item.entryCount, MoneyFormatter.format(item.total)));
        holder.badge.setVisibility(item.category.isDefault ? View.VISIBLE : View.GONE);
        CategoryIcons.show(holder.icon, item.category.iconKey);
        holder.itemView.setOnClickListener(v -> listener.onItemClick(item));
        holder.more.setOnClickListener(v -> listener.onItemClick(item));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView name;
        final TextView usage;
        final TextView badge;
        final View more;

        Holder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.iv_icon);
            name = itemView.findViewById(R.id.tv_name);
            usage = itemView.findViewById(R.id.tv_usage);
            badge = itemView.findViewById(R.id.tv_badge);
            more = itemView.findViewById(R.id.btn_more);
        }
    }
}

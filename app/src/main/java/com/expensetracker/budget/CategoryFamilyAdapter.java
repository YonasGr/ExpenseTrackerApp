package com.expensetracker.budget;

import android.transition.AutoTransition;
import android.transition.TransitionManager;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.data.model.CategoryUsage;
import com.expensetracker.ui.CategoryIcons;
import com.expensetracker.ui.MoneyFormatter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Each family owns its expanded category rows inside a single animated card. */
final class CategoryFamilyAdapter extends RecyclerView.Adapter<CategoryFamilyAdapter.Holder> {

    static final class Group {
        final String name;
        final String iconKey;
        final List<CategoryUsage> categories;

        Group(String name, String iconKey, List<CategoryUsage> categories) {
            this.name = name;
            this.iconKey = iconKey;
            this.categories = categories;
        }
    }

    interface OnCategoryClick {
        void onClick(CategoryUsage category);
    }

    private final OnCategoryClick listener;
    private final Set<String> expanded = new HashSet<>();
    private final List<Group> groups = new ArrayList<>();
    private boolean searchActive;

    CategoryFamilyAdapter(OnCategoryClick listener) {
        this.listener = listener;
    }

    void submitGroups(List<Group> updated) {
        groups.clear();
        groups.addAll(updated);
        notifyDataSetChanged();
    }

    void setSearchActive(boolean active) {
        searchActive = active;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category_family, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Group group = groups.get(position);
        boolean open = searchActive || expanded.contains(group.name);
        holder.name.setText(group.name);
        holder.count.setText(holder.itemView.getResources().getQuantityString(
                R.plurals.category_family_count, group.categories.size(), group.categories.size()));
        CategoryIcons.show(holder.icon, group.iconKey);
        holder.header.setContentDescription(holder.itemView.getResources().getString(
                searchActive ? R.string.category_search_family
                        : open ? R.string.category_family_collapse
                                : R.string.category_family_expand,
                group.name));
        holder.chevron.setRotation(open ? 180f : 0f);
        holder.header.setClickable(!searchActive);
        holder.header.setFocusable(!searchActive);
        holder.children.removeAllViews();
        if (open) {
            addCategories(holder.children, group.categories);
        }
        holder.children.setVisibility(open ? View.VISIBLE : View.GONE);
        holder.header.setOnClickListener(v -> {
            if (searchActive) {
                return;
            }
            TransitionManager.beginDelayedTransition((ViewGroup) holder.itemView, new AutoTransition()
                    .setDuration(190L));
            if (!expanded.add(group.name)) {
                expanded.remove(group.name);
            }
            boolean expandedNow = expanded.contains(group.name);
            if (expandedNow) {
                addCategories(holder.children, group.categories);
            }
            holder.children.setVisibility(expandedNow ? View.VISIBLE : View.GONE);
            holder.chevron.animate().rotation(expandedNow ? 180f : 0f).setDuration(190L).start();
            holder.header.setContentDescription(holder.itemView.getResources().getString(
                    expandedNow ? R.string.category_family_collapse : R.string.category_family_expand,
                    group.name));
        });
    }

    private void addCategories(LinearLayout target, List<CategoryUsage> categories) {
        LayoutInflater inflater = LayoutInflater.from(target.getContext());
        for (int i = 0; i < categories.size(); i++) {
            CategoryUsage item = categories.get(i);
            View row = inflater.inflate(R.layout.item_category_family_child, target, false);
            ImageView icon = row.findViewById(R.id.iv_icon);
            TextView name = row.findViewById(R.id.tv_name);
            TextView usage = row.findViewById(R.id.tv_usage);
            TextView badge = row.findViewById(R.id.tv_badge);
            name.setText(item.category.name);
            usage.setText(item.entryCount == 0
                    ? row.getResources().getString(R.string.category_unused)
                    : row.getResources().getQuantityString(R.plurals.entries_with_total,
                            item.entryCount, item.entryCount, MoneyFormatter.format(item.total)));
            badge.setVisibility(item.category.isDefault ? View.VISIBLE : View.GONE);
            CategoryIcons.show(icon, item.category.iconKey);
            row.setOnClickListener(v -> listener.onClick(item));
            row.findViewById(R.id.btn_more).setOnClickListener(v -> listener.onClick(item));
            target.addView(row);
            if (i < categories.size() - 1) {
                View divider = new View(target.getContext());
                divider.setBackgroundColor(target.getResources().getColor(R.color.outline_variant,
                        target.getContext().getTheme()));
                target.addView(divider, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        Math.max(1, Math.round(target.getResources().getDisplayMetrics().density))));
            }
        }
    }

    @Override
    public int getItemCount() {
        return groups.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final View header;
        final ImageView icon;
        final ImageView chevron;
        final TextView name;
        final TextView count;
        final LinearLayout children;

        Holder(@NonNull View itemView) {
            super(itemView);
            header = itemView.findViewById(R.id.header_family);
            icon = itemView.findViewById(R.id.iv_family_icon);
            chevron = itemView.findViewById(R.id.iv_family_chevron);
            name = itemView.findViewById(R.id.tv_family_name);
            count = itemView.findViewById(R.id.tv_family_count);
            children = itemView.findViewById(R.id.layout_family_children);
        }
    }
}

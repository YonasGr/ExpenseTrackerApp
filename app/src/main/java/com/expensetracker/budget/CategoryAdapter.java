package com.expensetracker.budget;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.data.entity.Category;
import com.expensetracker.ui.Colors;

/** Category rows with a color dot and a "Default" badge for built-in categories. */
public class CategoryAdapter extends ListAdapter<Category, CategoryAdapter.Holder> {

    public interface OnItemClick {
        void onItemClick(Category category);
    }

    private static final DiffUtil.ItemCallback<Category> DIFF = new DiffUtil.ItemCallback<Category>() {
        @Override
        public boolean areItemsTheSame(@NonNull Category a, @NonNull Category b) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull Category a, @NonNull Category b) {
            return a.name.equals(b.name) && a.colorHex.equals(b.colorHex)
                    && a.isDefault == b.isDefault;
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
        Category category = getItem(position);
        holder.name.setText(category.name);
        holder.badge.setVisibility(category.isDefault ? View.VISIBLE : View.GONE);
        holder.dot.setBackgroundTintList(ColorStateList.valueOf(Colors.parse(category.colorHex)));
        holder.itemView.setOnClickListener(v -> listener.onItemClick(category));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final View dot;
        final TextView name;
        final TextView badge;

        Holder(@NonNull View itemView) {
            super(itemView);
            dot = itemView.findViewById(R.id.view_dot);
            name = itemView.findViewById(R.id.tv_name);
            badge = itemView.findViewById(R.id.tv_badge);
        }
    }
}

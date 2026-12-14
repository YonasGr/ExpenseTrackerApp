package com.expensetracker.budget;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.ui.CategoryIcons;

import java.util.List;

/** The grid of icons in the category editor; exactly one is chosen at a time. */
class IconChoiceAdapter extends RecyclerView.Adapter<IconChoiceAdapter.Holder> {

    private final List<String> keys = CategoryIcons.keys();
    private int selected;

    IconChoiceAdapter(String selectedKey) {
        selected = Math.max(0, keys.indexOf(selectedKey));
    }

    String getSelectedKey() {
        return keys.get(selected);
    }

    @Override
    public int getItemCount() {
        return keys.size();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_icon_choice, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        String key = keys.get(position);
        CategoryIcons.show(holder.button, key);
        holder.button.setSelected(position == selected);
        holder.button.setContentDescription(key.isEmpty()
                ? holder.itemView.getContext().getString(R.string.cd_category_icon_plain)
                : holder.itemView.getContext().getString(R.string.cd_category_icon, key));
        holder.button.setOnClickListener(v -> select(holder.getBindingAdapterPosition()));
    }

    private void select(int position) {
        if (position == RecyclerView.NO_POSITION || position == selected) {
            return;
        }
        int previous = selected;
        selected = position;
        notifyItemChanged(previous);
        notifyItemChanged(position);
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ImageButton button;

        Holder(@NonNull View itemView) {
            super(itemView);
            button = itemView.findViewById(R.id.btn_icon);
        }
    }
}

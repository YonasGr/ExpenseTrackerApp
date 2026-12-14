package com.expensetracker.transaction;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.data.entity.Transaction;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.TransactionWithCategory;
import com.expensetracker.ui.Colors;
import com.expensetracker.ui.Dates;
import com.expensetracker.ui.MoneyFormatter;

import java.util.Objects;

/** Rows of transactions: category dot and name, date and note, signed amount. */
public class TransactionAdapter
        extends ListAdapter<TransactionWithCategory, TransactionAdapter.Holder> {

    public interface OnItemClick {
        void onItemClick(TransactionWithCategory item);
    }

    private static final DiffUtil.ItemCallback<TransactionWithCategory> DIFF =
            new DiffUtil.ItemCallback<TransactionWithCategory>() {
                @Override
                public boolean areItemsTheSame(@NonNull TransactionWithCategory a,
                        @NonNull TransactionWithCategory b) {
                    return a.transaction.id == b.transaction.id;
                }

                @Override
                public boolean areContentsTheSame(@NonNull TransactionWithCategory a,
                        @NonNull TransactionWithCategory b) {
                    Transaction x = a.transaction;
                    Transaction y = b.transaction;
                    return Double.compare(x.amount, y.amount) == 0
                            && x.date == y.date
                            && x.categoryId == y.categoryId
                            && x.type.equals(y.type)
                            && Objects.equals(x.note, y.note)
                            && Objects.equals(a.categoryName, b.categoryName)
                            && Objects.equals(a.categoryColor, b.categoryColor);
                }
            };

    private final OnItemClick listener;

    public TransactionAdapter(OnItemClick listener) {
        super(DIFF);
        this.listener = listener;
    }

    public TransactionWithCategory getItemAt(int position) {
        return getItem(position);
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_transaction, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        TransactionWithCategory item = getItem(position);
        Transaction t = item.transaction;
        Context context = holder.itemView.getContext();
        boolean income = EntryType.INCOME.equals(t.type);

        holder.category.setText(item.categoryName);
        String note = t.note == null || t.note.isEmpty() ? "" : " · " + t.note;
        holder.details.setText(Dates.format(t.date) + note);
        holder.amount.setText((income ? "+" : "-") + MoneyFormatter.format(t.amount));
        holder.amount.setTextColor(
                ContextCompat.getColor(context, income ? R.color.income : R.color.expense));
        holder.dot.setBackgroundTintList(ColorStateList.valueOf(Colors.parse(item.categoryColor)));
        holder.itemView.setOnClickListener(v -> listener.onItemClick(item));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final View dot;
        final TextView category;
        final TextView details;
        final TextView amount;

        Holder(@NonNull View itemView) {
            super(itemView);
            dot = itemView.findViewById(R.id.view_dot);
            category = itemView.findViewById(R.id.tv_category);
            details = itemView.findViewById(R.id.tv_details);
            amount = itemView.findViewById(R.id.tv_amount);
        }
    }
}

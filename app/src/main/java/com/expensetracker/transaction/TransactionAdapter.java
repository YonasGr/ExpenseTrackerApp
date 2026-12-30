package com.expensetracker.transaction;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.data.entity.Transaction;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.TransactionWithCategory;
import com.expensetracker.ui.Dates;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.PaymentSourceMark;
import com.expensetracker.ui.Rows;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The ledger: entries under a header per day with that day's net. Sorted by amount there are no
 * headers, so each row carries its own date.
 */
public class TransactionAdapter
        extends ListAdapter<TransactionAdapter.Line, TransactionAdapter.Holder> {

    public interface OnItemClick {
        void onItemClick(TransactionWithCategory item);
    }

    /** A day header when {@code item} is null, otherwise one entry. */
    public static final class Line {
        final long day;
        final double net;
        @Nullable
        final TransactionWithCategory item;
        final boolean dated;
        /** Which corners this row rounds within its day. */
        int shape;

        private Line(long day, double net, @Nullable TransactionWithCategory item,
                boolean dated) {
            this.day = day;
            this.net = net;
            this.item = item;
            this.dated = dated;
        }
    }

    private static final int HEADER = 0;
    private static final int ENTRY = 1;

    private static final DiffUtil.ItemCallback<Line> DIFF = new DiffUtil.ItemCallback<Line>() {
        @Override
        public boolean areItemsTheSame(@NonNull Line a, @NonNull Line b) {
            if (a.item == null || b.item == null) {
                return a.item == b.item && a.day == b.day;
            }
            return a.item.transaction.id == b.item.transaction.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull Line a, @NonNull Line b) {
            if (a.item == null || b.item == null) {
                return Double.compare(a.net, b.net) == 0;
            }
            Transaction x = a.item.transaction;
            Transaction y = b.item.transaction;
            return a.dated == b.dated
                    && a.shape == b.shape
                    && Double.compare(x.amount, y.amount) == 0
                    && x.date == y.date
                    && x.categoryId == y.categoryId
                    && x.type.equals(y.type)
                    && Objects.equals(x.note, y.note)
                    && Objects.equals(x.smsRef, y.smsRef)
                    && Objects.equals(a.item.categoryName, b.item.categoryName)
                    && Objects.equals(a.item.categoryIcon, b.item.categoryIcon);
        }
    };

    private final OnItemClick listener;

    public TransactionAdapter(OnItemClick listener) {
        super(DIFF);
        this.listener = listener;
    }

    /** @param byDay true when {@code items} are in date order */
    public static List<Line> lines(List<TransactionWithCategory> items, boolean byDay) {
        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            long day = Dates.startOfDay(items.get(i).transaction.date);
            if (byDay && (i == 0 || Dates.startOfDay(
                    items.get(i - 1).transaction.date) != day)) {
                double net = 0;
                int count = 0;
                for (int j = i; j < items.size()
                        && Dates.startOfDay(items.get(j).transaction.date) == day; j++) {
                    Transaction t = items.get(j).transaction;
                    net += EntryType.INCOME.equals(t.type) ? 0 : t.amount;
                    count++;
                }
                lines.add(new Line(day, net > 0 ? net : Double.NaN, null, false));
            }
            lines.add(new Line(day, 0, items.get(i), !byDay));
        }
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).item != null) {
                lines.get(i).shape = Rows.segment(i == 0 || lines.get(i - 1).item == null,
                        i == lines.size() - 1 || lines.get(i + 1).item == null);
            }
        }
        return lines;
    }

    /** The entry at {@code position}, or null for a day header. */
    @Nullable
    public TransactionWithCategory getItemAt(int position) {
        return getItem(position).item;
    }

    @Override
    public int getItemViewType(int position) {
        return getItem(position).item == null ? HEADER : ENTRY;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext()).inflate(viewType == HEADER
                ? R.layout.item_day_header : R.layout.item_transaction, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Line line = getItem(position);
        View view = holder.itemView;
        Context context = view.getContext();
        if (line.item == null) {
            String day = line.day == Dates.today() ? context.getString(R.string.ledger_today)
                    : line.day == yesterday() ? context.getString(R.string.ledger_yesterday)
                    : Dates.format(line.day);
            ((TextView) view.findViewById(R.id.tv_day)).setText(day);
            ((TextView) view.findViewById(R.id.tv_day_total)).setText(
                    Double.isNaN(line.net) ? "" : context.getString(R.string.ex_day_spent,
                            MoneyFormatter.plain(line.net)));
            androidx.core.view.ViewCompat.setAccessibilityHeading(view, true);
            return;
        }
        Transaction t = line.item.transaction;
        boolean income = EntryType.INCOME.equals(t.type);
        String note = PaymentSourceMark.entryNote(t);
        boolean noted = note != null && !note.isEmpty();
        // What the person wrote identifies an entry better than its category does.
        ((TextView) view.findViewById(R.id.tv_category))
                .setText(noted ? note : line.item.categoryName);
        String detail = noted || income ? line.item.categoryName : "";
        String source = PaymentSourceMark.sourceName(t.smsRef);
        if (source != null) {
            detail = detail.isEmpty() ? source : detail + " · " + source;
        }
        if (line.dated) {
            detail = detail + " · " + Dates.format(t.date);
        }
        TextView details = view.findViewById(R.id.tv_details);
        details.setText(detail);
        details.setVisibility(detail.isEmpty() ? View.GONE : View.VISIBLE);
        TextView amount = view.findViewById(R.id.tv_amount);
        amount.setText((income ? "+" : "") + MoneyFormatter.plain(t.amount));
        amount.setTextColor(
                ContextCompat.getColor(context, income ? R.color.income : R.color.on_surface));
        mark(view.findViewById(R.id.iv_icon), line.item.categoryName, t.amount, income);
        view.setOnClickListener(v -> listener.onItemClick(line.item));
    }

    /** The timeline marker: bigger for bigger amounts, a ring for money in. */
    private static void mark(View dot, String category, double amount, boolean income) {
        float density = dot.getResources().getDisplayMetrics().density;
        double scale = Math.min(1, Math.log10(Math.max(10, amount) / 10) / 3);
        int size = Math.round((float) (income ? 34 : 12 + 24 * scale) * density);
        android.view.ViewGroup.LayoutParams params = dot.getLayoutParams();
        params.width = size;
        params.height = size;
        dot.setLayoutParams(params);
        android.graphics.drawable.GradientDrawable shape =
                new android.graphics.drawable.GradientDrawable();
        shape.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        if (income) {
            shape.setColor(dot.getContext().getColor(R.color.surface));
            shape.setStroke(Math.round(4 * density), dot.getContext().getColor(R.color.income));
        } else {
            shape.setColor(dot.getContext().getColor(
                    com.expensetracker.ui.CategoryColors.of(category)));
        }
        dot.setBackground(shape);
    }

    private static long yesterday() {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(Dates.today());
        c.add(java.util.Calendar.DAY_OF_MONTH, -1);
        return c.getTimeInMillis();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        Holder(@NonNull View itemView) {
            super(itemView);
        }
    }
}

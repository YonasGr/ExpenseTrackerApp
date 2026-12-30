package com.expensetracker.sms;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.data.entity.Category;
import com.expensetracker.data.entity.Transaction;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.MoneyFormatter;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;

/** One tap to file each imported entry that is still under "Other". */
public final class ReviewActivity extends BaseActivity {

    private LinearLayout list;

    /** Imports waiting for a category, leaving out those the person chose to keep. Off main thread. */
    public static List<Transaction> pending(ExpensetrackerApp app, long userId) {
        SharedPreferences kept = kept(app);
        List<Transaction> out = new ArrayList<>();
        for (Transaction t : app.getRepository().unsortedImports(userId)) {
            if (!kept.getBoolean(t.smsRef, false)) {
                out.add(t);
            }
        }
        return out;
    }

    private static SharedPreferences kept(Context c) {
        return c.getSharedPreferences("sms_review", MODE_PRIVATE);
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (!requireSession()) {
            return;
        }
        LinearLayout root = column();
        MaterialToolbar toolbar = new MaterialToolbar(this);
        toolbar.setId(R.id.toolbar);
        root.addView(toolbar);
        ScrollView scroll = new ScrollView(this);
        list = column();
        int pad = getResources().getDimensionPixelSize(R.dimen.screen_padding);
        list.setPadding(pad, pad, pad, pad);
        scroll.addView(list);
        root.addView(scroll);
        setContentView(root);
        setUpToolbar(R.string.review_title, true);
        load(null, null);
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    /** Saves the choice, if any, then redraws. A null category keeps the entry under "Other". */
    private void load(Transaction chosen, Category category) {
        ExpensetrackerApp app = ExpensetrackerApp.from(this);
        long userId = app.getSessionManager().getUserId();
        app.getIoExecutor().execute(() -> {
            if (chosen != null && category == null) {
                kept(app).edit().putBoolean(chosen.smsRef, true).apply();
            } else if (chosen != null) {
                // The same named payee gets the same answer.
                for (Transaction t : pending(app, userId)) {
                    if (t.id == chosen.id || (chosen.note != null && chosen.note.contains(" · ")
                            && t.type.equals(chosen.type) && chosen.note.equals(t.note))) {
                        t.categoryId = category.id;
                        app.getRepository().saveTransaction(t);
                    }
                }
            }
            List<Transaction> items = pending(app, userId);
            List<List<Category>> choices = new ArrayList<>();
            for (Transaction t : items.subList(0, Math.min(items.size(), 20))) {
                choices.add(app.getRepository().reviewChoices(userId, t.type));
            }
            runOnUiThread(() -> show(choices, items));
        });
    }

    private void show(List<List<Category>> choices, List<Transaction> items) {
        if (isDestroyed()) {
            return;
        }
        list.removeAllViews();
        if (items.isEmpty()) {
            android.widget.ImageView art = new android.widget.ImageView(this);
            art.setImageResource(R.drawable.il_extrack_success);
            list.addView(art, new android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    Math.round(112 * getResources().getDisplayMetrics().density)));
            text(getString(R.string.review_empty));
        }
        for (int i = 0; i < choices.size(); i++) {
            Transaction t = items.get(i);
            text((com.expensetracker.data.model.EntryType.INCOME.equals(t.type) ? "+ " : "− ")
                    + MoneyFormatter.format(t.amount) + "\n" + (t.note == null ? "" : t.note) + "\n"
                    + android.text.format.DateFormat.getMediumDateFormat(this).format(t.date));
            ChipGroup group = new ChipGroup(this);
            for (Category c : choices.get(i)) {
                chip(group, c.name, t, c);
            }
            chip(group, getString(R.string.review_keep), t, null);
            list.addView(group);
        }
    }

    private void text(String value) {
        TextView v = new TextView(this);
        v.setText(value);
        v.setTextSize(16);
        v.setPadding(0, 32, 0, 8);
        list.addView(v);
    }

    private void chip(ChipGroup group, String label, Transaction t, Category c) {
        Chip chip = new Chip(this);
        chip.setText(label);
        chip.setOnClickListener(v -> {
            v.setEnabled(false);
            load(t, c);
        });
        group.addView(chip);
    }
}

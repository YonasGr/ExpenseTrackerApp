package com.expensetracker.payee;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.data.AppDatabase;
import com.expensetracker.data.entity.Category;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.Notice;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Add or remove the people and shops whose payments file themselves. */
public final class PayeesActivity extends BaseActivity {

    private MaterialAutoCompleteTextView name;
    private Spinner type;
    private Spinner category;
    private long userId;
    /** Category to preselect for a name picked from messages. */
    private String suggested;

    /** A name found in imported messages, with how often and how it was last filed. */
    private static final class Found {
        String name;
        String type;
        String category;
        int times;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_payees);
        setUpToolbar(R.string.payees_title, true);
        userId = ExpensetrackerApp.from(this).getSessionManager().getUserId();
        name = findViewById(R.id.et_payee);
        type = findViewById(R.id.sp_type);
        category = findViewById(R.id.sp_category);
        fill(type, new String[]{getString(R.string.payee_expense), getString(R.string.payee_income)});
        type.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                loadCategories();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
        name.setThreshold(0);
        name.setOnClickListener(v -> {
            if (name.getAdapter() != null && name.getAdapter().getCount() > 0) {
                name.showDropDown();
            } else {
                loadMessageSuggestions();
            }
        });
        findViewById(R.id.btn_add_payee).setOnClickListener(v -> add());
        showSaved();
        loadMessageSuggestions();
    }

    private String selectedType() {
        return type.getSelectedItemPosition() == 1 ? EntryType.INCOME : EntryType.EXPENSE;
    }

    private void fill(Spinner spinner, String[] items) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.item_spinner, items);
        adapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
        spinner.setAdapter(adapter);
    }

    private void loadCategories() {
        String wanted = selectedType();
        ExpensetrackerApp app = ExpensetrackerApp.from(this);
        app.getIoExecutor().execute(() -> {
            List<String> names = new ArrayList<>();
            for (Category c : AppDatabase.getInstance(app).categoryDao()
                    .categoriesForPayees(userId, wanted)) {
                names.add(c.name);
            }
            runOnUiThread(() -> {
                fill(category, names.toArray(new String[0]));
                if (names.contains(suggested)) {
                    category.setSelection(names.indexOf(suggested));
                }
            });
        });
    }

    /** Loads names from bank messages into the searchable payee field. */
    private void loadMessageSuggestions() {
        ExpensetrackerApp app = ExpensetrackerApp.from(this);
        java.util.Set<String> saved = new java.util.HashSet<>();
        for (String key : PayeeRules.prefs(this, userId).getAll().keySet()) {
            saved.add(key.toLowerCase(java.util.Locale.ROOT));
        }
        app.getIoExecutor().execute(() -> {
            AppDatabase db = AppDatabase.getInstance(app);
            Map<String, Found> byName = new java.util.LinkedHashMap<>();
            for (com.expensetracker.data.entity.Transaction t
                    : db.transactionDao().smsImports(userId)) {
                int split = t.note == null ? -1 : t.note.indexOf(" · ");
                if (split < 0) {
                    continue;
                }
                String who = t.note.substring(split + 3).trim();
                String key = who.toLowerCase(java.util.Locale.ROOT);
                // Skip account and phone numbers, and anyone already saved.
                if (who.length() < 3 || !who.matches(".*\\p{L}.*") || saved.contains(key)) {
                    continue;
                }
                Found found = byName.get(key);
                if (found == null) {
                    found = new Found();
                    found.name = who;
                    found.type = t.type;
                    byName.put(key, found);
                }
                found.times++;
                Category c = db.categoryDao().findById(t.categoryId);
                if (found.category == null && found.type.equals(t.type)
                        && c != null && !"Other".equals(c.name)) {
                    found.category = c.name;
                }
            }
            List<Found> choices = new ArrayList<>(byName.values());
            java.util.Collections.sort(choices, (a, b) -> b.times - a.times);
            runOnUiThread(() -> showChoices(choices));
        });
    }

    private void showChoices(List<Found> choices) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        List<String> labels = new ArrayList<>();
        for (Found found : choices) {
            labels.add(found.name);
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                R.layout.item_spinner_dropdown, labels);
        name.setAdapter(adapter);
        Map<String, Found> byName = new java.util.HashMap<>();
        for (Found found : choices) {
            byName.put(found.name, found);
        }
        name.setOnItemClickListener((parent, row, position, id) -> {
            Found found = byName.get(parent.getItemAtPosition(position).toString());
            if (found == null) {
                return;
            }
            suggested = found.category;
            type.setSelection(EntryType.INCOME.equals(found.type) ? 1 : 0);
            loadCategories();
        });
    }

    private void add() {
        String typed = name.getText().toString().trim();
        if (typed.length() < 3 || category.getSelectedItem() == null) {
            Notice.post(this, R.string.payee_too_short);
            return;
        }
        PayeeRules.prefs(this, userId).edit()
                .putString(typed, selectedType() + "\n" + category.getSelectedItem()).apply();
        name.setText("");
        showSaved();
        ExpensetrackerApp app = ExpensetrackerApp.from(this);
        app.getIoExecutor().execute(
                () -> PayeeRules.apply(app, app.getRepository(), userId));
        Notice.post(this, R.string.payee_saved);
    }

    private void showSaved() {
        LinearLayout list = findViewById(R.id.payee_list);
        list.removeAllViews();
        for (Map.Entry<String, ?> rule : PayeeRules.prefs(this, userId).getAll().entrySet()) {
            String[] value = String.valueOf(rule.getValue()).split("\n", 2);
            MaterialButton row = new MaterialButton(this, null,
                    com.google.android.material.R.attr.materialButtonOutlinedStyle);
            row.setText(rule.getKey() + "  →  " + value[value.length - 1]);
            row.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                    .setTitle(rule.getKey())
                    .setPositiveButton(R.string.action_delete, (d, w) -> {
                        PayeeRules.prefs(this, userId).edit().remove(rule.getKey()).apply();
                        showSaved();
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show());
            list.addView(row, new LinearLayout.LayoutParams(-1, -2));
        }
    }
}

package com.expensetracker.payee;

import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.data.AppDatabase;
import com.expensetracker.data.entity.Category;
import com.expensetracker.data.entity.EntryType;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.Notice;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Add or remove the people and shops whose payments file themselves. */
public final class PayeesActivity extends BaseActivity {

    private EditText name;
    private Spinner type;
    private Spinner category;
    private long userId;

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
        findViewById(R.id.btn_add_payee).setOnClickListener(v -> add());
        showSaved();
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
            runOnUiThread(() -> fill(category, names.toArray(new String[0])));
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

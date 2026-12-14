package com.expensetracker.transaction;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.lifecycle.ViewModelProvider;

import com.expensetracker.R;
import com.expensetracker.data.entity.Category;
import com.expensetracker.data.entity.Transaction;
import com.expensetracker.data.model.BudgetWarning;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.ui.AmountMessages;
import com.expensetracker.ui.AmountParser;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.Dates;
import com.expensetracker.ui.Event;
import com.expensetracker.ui.MoneyFormatter;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;

/** S6: one form for adding and editing both income and expenses (FR-2.x, FR-3.x). */
public class TransactionFormActivity extends BaseActivity {

    public static final String EXTRA_ID = "transaction_id";
    public static final String EXTRA_TYPE = "transaction_type";

    private static final String STATE_DATE = "date";
    private static final String STATE_CATEGORY = "category";

    private TransactionFormViewModel viewModel;
    private MaterialButtonToggleGroup typeToggle;
    private TextInputLayout tilAmount;
    private TextInputEditText etAmount;
    private TextInputEditText etDate;
    private TextInputEditText etNote;
    private Spinner categorySpinner;
    private Button saveButton;

    private boolean editing;
    private boolean existingShown;
    private long dateMillis = Dates.today();
    /** A category to select as soon as the list that contains it arrives; 0 for none. */
    private long pendingCategoryId;
    private List<Category> categories = new ArrayList<>();
    private Transaction lastCandidate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        long transactionId = getIntent().getLongExtra(EXTRA_ID, 0);
        editing = transactionId != 0;
        setContentView(R.layout.activity_transaction_form);
        setUpToolbar(editing ? R.string.transaction_title_edit : R.string.transaction_title_add, true);

        viewModel = new ViewModelProvider(this).get(TransactionFormViewModel.class);
        bindViews();

        boolean restored = savedInstanceState != null;
        if (restored) {
            dateMillis = savedInstanceState.getLong(STATE_DATE, dateMillis);
            pendingCategoryId = savedInstanceState.getLong(STATE_CATEGORY, 0);
            existingShown = true; // the restored views already hold the user's edits
        } else {
            String type = getIntent().getStringExtra(EXTRA_TYPE);
            viewModel.setType(EntryType.INCOME.equals(type) ? EntryType.INCOME : EntryType.EXPENSE);
        }
        showDate();
        typeToggle.check(EntryType.INCOME.equals(viewModel.getType().getValue())
                ? R.id.btn_type_income : R.id.btn_type_expense);
        typeToggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                viewModel.setType(checkedId == R.id.btn_type_income
                        ? EntryType.INCOME : EntryType.EXPENSE);
            }
        });

        viewModel.getCategories().observe(this, this::showCategories);
        viewModel.getWarning().observe(this, this::onWarning);
        viewModel.getOutcome().observe(this, this::onOutcome);
        viewModel.getBusy().observe(this, busy -> saveButton.setEnabled(!busy));
        if (editing) {
            viewModel.getExisting().observe(this, this::showExisting);
            viewModel.load(transactionId);
        }
    }

    private void bindViews() {
        typeToggle = findViewById(R.id.toggle_type);
        tilAmount = findViewById(R.id.til_amount);
        etAmount = findViewById(R.id.et_amount);
        etDate = findViewById(R.id.et_date);
        etNote = findViewById(R.id.et_note);
        categorySpinner = findViewById(R.id.sp_category);
        saveButton = findViewById(R.id.btn_save);
        etDate.setOnClickListener(v -> pickDate());
        saveButton.setOnClickListener(v -> attemptSave());
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_DATE, dateMillis);
        outState.putLong(STATE_CATEGORY, pendingCategoryId != 0 ? pendingCategoryId : selectedCategoryId());
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_transaction_form, menu);
        menu.findItem(R.id.action_delete).setVisible(editing);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_delete) {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(R.string.delete_transaction_title)
                    .setMessage(R.string.delete_transaction_message)
                    .setPositiveButton(R.string.action_delete, (d, w) -> viewModel.delete())
                    .setNegativeButton(R.string.action_cancel, null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ---- Showing state ----

    private void showExisting(Transaction transaction) {
        if (transaction == null) {
            finish(); // it was deleted elsewhere
            return;
        }
        if (existingShown) {
            return;
        }
        existingShown = true;
        dateMillis = transaction.date;
        pendingCategoryId = transaction.categoryId;
        showDate();
        etAmount.setText(AmountParser.toInputText(transaction.amount));
        etNote.setText(transaction.note);
        typeToggle.check(EntryType.INCOME.equals(transaction.type)
                ? R.id.btn_type_income : R.id.btn_type_expense);
        viewModel.setType(transaction.type);
    }

    /** Fills the spinner, selecting the pending category if it is in this list, else the same one as before. */
    private void showCategories(List<Category> list) {
        long target = pendingCategoryId != 0 ? pendingCategoryId : selectedCategoryId();
        categories = new ArrayList<>(list);
        List<String> names = new ArrayList<>();
        int selection = 0;
        for (int i = 0; i < categories.size(); i++) {
            names.add(categories.get(i).name);
            if (categories.get(i).id == target) {
                selection = i;
                if (pendingCategoryId == target) {
                    pendingCategoryId = 0;
                }
            }
        }
        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categorySpinner.setAdapter(adapter);
        categorySpinner.setSelection(selection);
    }

    private long selectedCategoryId() {
        int position = categorySpinner.getSelectedItemPosition();
        return position >= 0 && position < categories.size() ? categories.get(position).id : 0;
    }

    private void showDate() {
        etDate.setText(Dates.format(dateMillis));
    }

    private void pickDate() {
        Calendar current = new GregorianCalendar();
        current.setTimeInMillis(dateMillis);
        new DatePickerDialog(this, (picker, year, month, day) -> {
            dateMillis = Dates.startOfDay(year, month, day);
            showDate();
        }, current.get(Calendar.YEAR), current.get(Calendar.MONTH),
                current.get(Calendar.DAY_OF_MONTH)).show();
    }

    // ---- Saving ----

    private void attemptSave() {
        tilAmount.setError(null);
        String amountText = etAmount.getText() == null ? "" : etAmount.getText().toString();
        AmountParser.Result amount = AmountParser.parse(amountText);
        if (!amount.isValid()) {
            tilAmount.setError(getString(AmountMessages.forError(amount.error)));
            return;
        }
        long categoryId = selectedCategoryId();
        if (categoryId == 0) {
            Toast.makeText(this, R.string.error_no_category, Toast.LENGTH_SHORT).show();
            return;
        }

        Transaction candidate = new Transaction();
        candidate.type = typeToggle.getCheckedButtonId() == R.id.btn_type_income
                ? EntryType.INCOME : EntryType.EXPENSE;
        candidate.amount = amount.value;
        candidate.categoryId = categoryId;
        candidate.date = dateMillis;
        String note = etNote.getText() == null ? "" : etNote.getText().toString().trim();
        candidate.note = note.isEmpty() ? null : note;

        lastCandidate = candidate;
        viewModel.save(candidate, false);
    }

    private void onWarning(Event<BudgetWarning> event) {
        BudgetWarning warning = event == null ? null : event.getContentIfNotHandled();
        if (warning == null || lastCandidate == null) {
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.budget_warning_title)
                .setMessage(getString(R.string.budget_warning_message, warning.categoryName,
                        MoneyFormatter.format(warning.projectedSpent),
                        MoneyFormatter.format(warning.limit)))
                .setPositiveButton(R.string.action_save_anyway,
                        (d, w) -> viewModel.save(lastCandidate, true))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void onOutcome(Event<TransactionFormViewModel.Outcome> event) {
        TransactionFormViewModel.Outcome outcome = event == null ? null : event.getContentIfNotHandled();
        if (outcome == null) {
            return;
        }
        if (outcome == TransactionFormViewModel.Outcome.ERROR) {
            Toast.makeText(this, R.string.error_generic, Toast.LENGTH_SHORT).show();
        } else {
            finish();
        }
    }
}

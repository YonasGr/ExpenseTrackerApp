package com.expensetracker.transaction;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.data.entity.Category;
import com.expensetracker.data.entity.Transaction;
import com.expensetracker.data.model.BudgetWarning;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.Frequency;
import com.expensetracker.notifications.AppNotifier;
import com.expensetracker.planning.Recurrence;
import com.expensetracker.ui.AmountMessages;
import com.expensetracker.ui.AmountParser;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.CategoryIcons;
import com.expensetracker.ui.Dates;
import com.expensetracker.ui.Event;
import com.expensetracker.ui.Feedback;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.MonthPeriod;
import com.expensetracker.ui.Motion;
import com.expensetracker.ui.TransitionHelper;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;

/** S6: one form for adding, editing and copying both income and expenses (FR-2.x, FR-3.x). */
public class TransactionFormActivity extends BaseActivity {

    public static final String EXTRA_ID = "transaction_id";
    public static final String EXTRA_TYPE = "transaction_type";

    /** Fills a new entry from this transaction, dated today (FR-3.11). */
    public static final String EXTRA_COPY_ID = "copy_transaction_id";

    /** Starts a new entry with "Every month" chosen, for the Repeating screen. */
    public static final String EXTRA_REPEAT = "repeat";

    /** Frequencies in the order of the repeat list; the first entry there means "once". */
    private static final String[] FREQUENCIES =
            {null, Frequency.DAILY, Frequency.WEEKLY, Frequency.MONTHLY, Frequency.YEARLY};

    private static final String STATE_DATE = "date";
    private static final String STATE_CATEGORY = "category";
    private static final String STATE_TYPE = "entry_type";

    private TransactionFormViewModel viewModel;
    private MaterialButtonToggleGroup typeToggle;
    private TextInputLayout tilAmount;
    private TextInputEditText etAmount;
    private Button dateButton;
    private TextInputEditText etNote;
    private Spinner categorySpinner;
    private Spinner repeatSpinner;
    private TextView repeatHint;
    private CompoundButton repeatToggle;
    private View repeatGroup;
    private Button saveButton;

    private static final int SHORT_LIST = 6;

    private boolean allCategories;
    private long transactionId;
    private boolean editing;
    private boolean existingShown;
    private long dateMillis = Dates.today();
    /** A category to select as soon as the list that contains it arrives; 0 for none. */
    private long pendingCategoryId;
    private List<Category> categories = new ArrayList<>();
    private Transaction lastCandidate;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        TransitionHelper.prepareContainerTarget(this);
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        transactionId = getIntent().getLongExtra(EXTRA_ID, 0);
        editing = transactionId != 0;
        setContentView(R.layout.activity_transaction_form);
        View root = findViewById(android.R.id.content);
        if (root instanceof android.view.ViewGroup && ((android.view.ViewGroup) root).getChildCount() > 0) {
            TransitionHelper.attachContainerTarget(this,
                    ((android.view.ViewGroup) root).getChildAt(0),
                    TransitionHelper.TRANSITION_TRANSACTION_FORM);
        }
        setUpToolbar(editing ? R.string.transaction_title_edit : R.string.transaction_title_add, true);

        viewModel = new ViewModelProvider(this).get(TransactionFormViewModel.class);
        bindViews();

        boolean restored = savedInstanceState != null;
        if (restored) {
            dateMillis = savedInstanceState.getLong(STATE_DATE, dateMillis);
            pendingCategoryId = savedInstanceState.getLong(STATE_CATEGORY, 0);
            viewModel.setType(savedInstanceState.getString(STATE_TYPE, EntryType.EXPENSE));
            existingShown = true; // the restored views already hold the user's edits
        } else {
            String type = getIntent().getStringExtra(EXTRA_TYPE);
            viewModel.setType(EntryType.INCOME.equals(type) ? EntryType.INCOME : EntryType.EXPENSE);
            if (getIntent().getBooleanExtra(EXTRA_REPEAT, false)) {
                repeatToggle.setChecked(true);
                repeatSpinner.setSelection(
                        Arrays.asList(FREQUENCIES).indexOf(Frequency.MONTHLY));
            }
        }
        showDate();
        typeToggle.check(EntryType.INCOME.equals(viewModel.getType().getValue())
                ? R.id.btn_type_income : R.id.btn_type_expense);
        updateAmountAccent(EntryType.INCOME.equals(viewModel.getType().getValue()));
        typeToggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                boolean isIncome = checkedId == R.id.btn_type_income;
                updateAmountAccent(isIncome);
                viewModel.setType(isIncome ? EntryType.INCOME : EntryType.EXPENSE);
            }
        });

        viewModel.getCategories().observe(this, this::showCategories);
        viewModel.getWarning().observe(this, this::onWarning);
        viewModel.getOutcome().observe(this, this::onOutcome);
        viewModel.getBusy().observe(this, busy -> saveButton.setEnabled(!busy));
        long copyId = getIntent().getLongExtra(EXTRA_COPY_ID, 0);
        if (editing || copyId != 0) {
            viewModel.getExisting().observe(this, this::showExisting);
            viewModel.load(editing ? transactionId : copyId, !editing);
        }
    }

    private void bindViews() {
        typeToggle = findViewById(R.id.toggle_type);
        tilAmount = findViewById(R.id.til_amount);
        etAmount = findViewById(R.id.et_amount);
        dateButton = findViewById(R.id.btn_date);
        etNote = findViewById(R.id.et_note);
        etNote.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(android.text.Editable s) {
                if (etNote.hasFocus()) {
                    pickSavedCategory(s.toString());
                }
            }
        });
        categorySpinner = findViewById(R.id.sp_category);
        saveButton = findViewById(R.id.btn_save);
        Motion.attachTactilePress(saveButton);
        setUpRepeat();
        dateButton.setOnClickListener(v -> pickDate());
        setUpAmount();
        saveButton.setOnClickListener(v -> attemptSave());
    }

    private void updateAmountAccent(boolean isIncome) {
        int color = androidx.core.content.ContextCompat.getColor(
                this, isIncome ? R.color.income : R.color.on_surface);
        etAmount.setTextColor(color);
    }

    /** The phone's number keyboard types the amount; typing clears any earlier error. */
    private void setUpAmount() {
        etAmount.addTextChangedListener(new com.expensetracker.ui.SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable text) {
                tilAmount.setError(null);
            }
        });
        etAmount.requestFocus();
    }

    /** Only new entries can start repeating; existing ones are managed on the Repeating screen. */
    private void setUpRepeat() {
        repeatSpinner = findViewById(R.id.sp_repeat);
        repeatHint = findViewById(R.id.tv_repeat_hint);
        repeatToggle = findViewById(R.id.cb_repeat);
        repeatGroup = findViewById(R.id.group_repeat);
        repeatToggle.setVisibility(editing ? View.GONE : View.VISIBLE);
        repeatToggle.setOnCheckedChangeListener((button, checked) -> {
            if (checked && repeatSpinner.getSelectedItemPosition() == 0) {
                repeatSpinner.setSelection(Arrays.asList(FREQUENCIES)
                        .indexOf(Frequency.MONTHLY));
            }
            if (Motion.enabled()) {
                androidx.transition.TransitionManager.beginDelayedTransition(
                        findViewById(R.id.form_container));
            }
            repeatGroup.setVisibility(checked ? View.VISIBLE : View.GONE);
            showRepeatHint();
        });
        ArrayAdapter<CharSequence> options = ArrayAdapter.createFromResource(
                this, R.array.repeat_options, R.layout.item_spinner);
        options.setDropDownViewResource(R.layout.item_spinner_dropdown);
        repeatSpinner.setAdapter(options);
        repeatSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                showRepeatHint();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    @Nullable
    private String selectedFrequency() {
        return editing || !repeatToggle.isChecked() ? null
                : FREQUENCIES[Math.max(0, repeatSpinner.getSelectedItemPosition())];
    }

    /** Says what saving will add, because a start date in the past adds several entries at once. */
    private void showRepeatHint() {
        String frequency = selectedFrequency();
        repeatHint.setVisibility(frequency == null ? View.GONE : View.VISIBLE);
        if (frequency == null) {
            return;
        }
        int now = Recurrence.countUpTo(frequency, dateMillis, Dates.today());
        repeatHint.setText(now == 0
                ? getString(R.string.repeat_hint_future, Dates.format(dateMillis))
                : getResources().getQuantityString(R.plurals.repeat_hint_now, now, now,
                        Dates.format(Recurrence.onOrAfter(frequency, dateMillis, dateMillis,
                                Dates.today() + 1))));
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_DATE, dateMillis);
        outState.putLong(STATE_CATEGORY, pendingCategoryId != 0
                ? pendingCategoryId : selectedCategoryId());
        outState.putString(STATE_TYPE, viewModel.getType().getValue());
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_transaction_form, menu);
        menu.findItem(R.id.action_delete).setVisible(editing);
        menu.findItem(R.id.action_duplicate).setVisible(editing);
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
        if (item.getItemId() == R.id.action_duplicate) {
            startActivity(new Intent(this, TransactionFormActivity.class)
                    .putExtra(EXTRA_COPY_ID, transactionId));
            finish();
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
        dateMillis = editing ? transaction.date : Dates.today();
        pendingCategoryId = transaction.categoryId;
        showDate();
        etAmount.setText(AmountParser.toInputText(transaction.amount));
        etNote.setText(transaction.note);
        typeToggle.check(EntryType.INCOME.equals(transaction.type)
                ? R.id.btn_type_income : R.id.btn_type_expense);
        viewModel.setType(transaction.type);
        // The list may have arrived first and will not be sent again if the type did not change.
        showCategories(categories);
    }

    /** A saved name typed into the note picks its category. */
    private void pickSavedCategory(String note) {
        long userId = com.expensetracker.ExpensetrackerApp.from(this).getSessionManager().getUserId();
        for (int i = 0; i < categories.size(); i++) {
            if (categories.get(i).name.equals(com.expensetracker.payee.PayeeRules.categoryFor(
                    this, userId, categories.get(i).type, note))) {
                categorySpinner.setSelection(i);
                showCategoryChips(i);
                return;
            }
        }
    }

    /** Fills the spinner, selecting the pending category if it is in this list, else the same one as before. */
    private void showCategories(List<Category> list) {
        long target = pendingCategoryId != 0 ? pendingCategoryId : selectedCategoryId();
        categories = new ArrayList<>(list);
        android.content.SharedPreferences about = getSharedPreferences("about_me", MODE_PRIVATE);
        java.util.Collections.sort(categories, (a, b) -> rank(about, a.name) - rank(about, b.name));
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
                new ArrayAdapter<>(this, R.layout.item_spinner, names);
        adapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
        categorySpinner.setAdapter(adapter);
        categorySpinner.setSelection(selection);
        showCategoryChips(selection);
    }

    /** Recently chosen, then typical for this person, then the rest, with "Other" last. */
    private static int rank(android.content.SharedPreferences about, String name) {
        if ("Other".equals(name)) {
            return 3;
        }
        if (about.getStringSet("recent", java.util.Collections.emptySet()).contains(name)) {
            return 0;
        }
        return about.getStringSet("typical", java.util.Collections.emptySet()).contains(name) ? 1 : 2;
    }

    /** Two short lists: pick a family, then a category inside it. */
    private void browseFamilies() {
        java.util.Map<String, List<Integer>> families = new java.util.LinkedHashMap<>();
        for (int i = 0; i < categories.size(); i++) {
            Category c = categories.get(i);
            families.computeIfAbsent(com.expensetracker.data.CategoryFamilies
                    .familyOf(c.type, c.name), key -> new ArrayList<>()).add(i);
        }
        String[] titles = families.keySet().toArray(new String[0]);
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle(R.string.label_category)
                .setItems(titles, (dialog, which) -> {
                    List<Integer> members = families.get(titles[which]);
                    String[] names = new String[members.size()];
                    for (int i = 0; i < names.length; i++) {
                        names[i] = categories.get(members.get(i)).name;
                    }
                    new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                            .setTitle(titles[which])
                            .setItems(names, (d, picked) -> {
                                android.content.SharedPreferences about =
                                        getSharedPreferences("about_me", MODE_PRIVATE);
                                java.util.Set<String> recent = new java.util.HashSet<>(about
                                        .getStringSet("recent", new java.util.HashSet<>()));
                                if (recent.size() >= 6) {
                                    recent.clear();
                                }
                                recent.add(names[picked]);
                                about.edit().putStringSet("recent", recent).apply();
                                categorySpinner.setSelection(members.get(picked));
                                showCategoryChips(members.get(picked));
                            })
                            .show();
                })
                .show();
    }

    /** Mirrors the (hidden) spinner as a grid of icon chips; tapping a chip selects the spinner row. */
    private void showCategoryChips(int selection) {
        ChipGroup group = findViewById(R.id.chips_category);
        group.setOnCheckedStateChangeListener(null);
        group.removeAllViews();
        int visible = allCategories ? categories.size() : Math.min(SHORT_LIST, categories.size());
        for (int i = 0; i < categories.size(); i++) {
            if (i >= visible && i != selection) {
                continue;
            }
            Chip chip = (Chip) getLayoutInflater().inflate(R.layout.item_category_chip, group, false);
            chip.setId(View.generateViewId());
            chip.setText(categories.get(i).name);
            chip.setChipIconResource(CategoryIcons.forKey(categories.get(i).iconKey));
            chip.setTag(i);
            group.addView(chip);
            if (i == selection) {
                group.check(chip.getId());
            }
        }
        if (visible < categories.size()) {
            Chip more = (Chip) getLayoutInflater().inflate(R.layout.item_category_chip, group, false);
            more.setId(View.generateViewId());
            more.setText(R.string.ledger_all_categories_chip);
            more.setCheckable(false);
            more.setOnClickListener(v -> browseFamilies());
            group.addView(more);
        }
        group.setOnCheckedStateChangeListener((g, ids) -> {
            if (!ids.isEmpty()) {
                Chip checked = g.findViewById(ids.get(0));
                categorySpinner.setSelection((Integer) checked.getTag());
            }
        });
    }

    private long selectedCategoryId() {
        int position = categorySpinner.getSelectedItemPosition();
        return position >= 0 && position < categories.size() ? categories.get(position).id : 0;
    }

    private void showDate() {
        dateButton.setText(dateMillis == Dates.today()
                ? getString(R.string.ledger_today) : Dates.format(dateMillis));
        showRepeatHint();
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
            com.expensetracker.ui.Notice.post(this, R.string.error_no_category);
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
        Motion.confirmHaptic(saveButton);
        viewModel.save(candidate, selectedFrequency(), false);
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
                        MoneyFormatter.format(warning.limit),
                        MoneyFormatter.format(warning.projectedSpent - warning.limit)))
                .setPositiveButton(R.string.action_save_anyway, (d, w) -> {
                    long uid = ExpensetrackerApp.from(this).getSessionManager().getUserId();
                    int pct = warning.limit > 0
                            ? (int) Math.round((warning.projectedSpent / warning.limit) * 100.0)
                            : 100;
                    AppNotifier.notifyBudgetWarning(this, uid, lastCandidate.categoryId,
                            MonthPeriod.containing(lastCandidate.date).yearMonth(),
                            warning.categoryName, warning.projectedSpent, warning.limit,
                            pct, warning.projectedSpent >= warning.limit);
                    viewModel.save(lastCandidate, selectedFrequency(), true);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void onOutcome(Event<TransactionFormViewModel.Outcome> event) {
        TransactionFormViewModel.Outcome outcome = event == null ? null : event.getContentIfNotHandled();
        if (outcome == null) {
            return;
        }
        if (outcome == TransactionFormViewModel.Outcome.ERROR) {
            Feedback.error(this, R.string.error_save_failed, () -> {
                if (lastCandidate != null) {
                    viewModel.save(lastCandidate, selectedFrequency(), false);
                }
            });
        } else {
            finish();
        }
    }
}

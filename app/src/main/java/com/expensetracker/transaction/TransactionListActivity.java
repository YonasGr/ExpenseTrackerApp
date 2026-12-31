package com.expensetracker.transaction;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.data.entity.Category;
import com.expensetracker.data.entity.Transaction;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.TransactionWithCategory;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.Dates;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.MonthSelectorView;
import com.expensetracker.ui.Motion;
import com.expensetracker.ui.SimpleTextWatcher;
import com.expensetracker.ui.SkeletonPulseHelper;
import com.expensetracker.ui.TransitionHelper;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * S5: income and expenses with month and category filters, search and sorting; swipe a row to
 * delete it. Opened from the category manager it lists a single category over every month.
 */
public class TransactionListActivity extends BaseActivity {

    private static final String EXTRA_CATEGORY_ID = "category_id";
    private static final String EXTRA_CATEGORY_NAME = "category_name";
    private static final String EXTRA_CATEGORY_TYPE = "category_type";

    private static final String EXTRA_SEARCH = "search";

    /** Long enough to read the message, notice a mistake and reach for Undo. */
    private static final int UNDO_MILLIS = 7000;

    /** Types in the order of the tabs. */
    private static final List<String> TABS =
            Arrays.asList(EntryType.ALL, EntryType.INCOME, EntryType.EXPENSE);

    private TransactionListViewModel viewModel;
    private TransactionAdapter adapter;
    private MaterialButton categoryFilterButton;
    private View emptyState;
    private ImageView emptyIllustration;
    private TextView emptyView;
    private View clearSearchButton;
    private TextView totalsView;
    private View searchRow;
    private EditText searchField;
    private View monthSelector;
    private boolean singleCategory;
    private TransactionSort shownSort;
    private List<Category> filterCategories = new ArrayList<>();
    private List<String> filterCategoryLabels = new ArrayList<>();
    private int selectedCategoryPosition;
    private SkeletonPulseHelper skeletonPulse;

    /** Opens the entries of one category, from every month. */
    public static void openCategory(Context context, Category category) {
        context.startActivity(new Intent(context, TransactionListActivity.class)
                .putExtra(EXTRA_CATEGORY_ID, category.id)
                .putExtra(EXTRA_CATEGORY_NAME, category.name)
                .putExtra(EXTRA_CATEGORY_TYPE, category.type));
    }

    /** Opens the Transactions screen ready to type a search. */
    public static void openSearch(Context context) {
        context.startActivity(new Intent(context, TransactionListActivity.class)
                .putExtra(EXTRA_SEARCH, true));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        TransitionHelper.prepareContainerSource(this);
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_transactions);
        singleCategory = getIntent().hasExtra(EXTRA_CATEGORY_ID);
        setTitle(R.string.nav_transactions);
        viewModel = new ViewModelProvider(this).get(TransactionListViewModel.class);
        emptyState = findViewById(R.id.empty_state);
        emptyIllustration = findViewById(R.id.iv_empty_illustration);
        emptyView = findViewById(R.id.tv_empty);
        clearSearchButton = findViewById(R.id.btn_clear_search);
        totalsView = findViewById(R.id.tv_totals);
        monthSelector = findViewById(R.id.month_selector);
        categoryFilterButton = findViewById(R.id.btn_category_filter);
        skeletonPulse = new SkeletonPulseHelper(findViewById(R.id.skeleton_loading));
        skeletonPulse.start();

        setUpList();
        setUpSearch();
        findViewById(R.id.btn_search).setOnClickListener(v -> showSearch(!viewModel.isSearchOpen()));
        findViewById(R.id.btn_sort).setOnClickListener(v -> chooseSort());
        if (singleCategory) {
            showSingleCategory();
        } else {
            setUpBottomNav(R.id.nav_transactions);
            setUpTabs();
            setUpMonthSelector();
            viewModel.getCategories().observe(this, this::showCategoryFilter);
            setUpDots();
        }
        setUpHeader(findViewById(R.id.header), true);
        viewModel.getTransactions().observe(this, this::showTransactions);
        if (savedInstanceState == null && getIntent().getBooleanExtra(EXTRA_SEARCH, false)) {
            showSearch(true);
        }
    }

    /** The fortnight ending today (or at the end of a past month). */
    private void setUpDots() {
        com.expensetracker.ui.DotChartView chart = findViewById(R.id.chart_dots);
        chart.setOnDayClick(this::jumpTo);
        com.expensetracker.ExpensetrackerApp app =
                com.expensetracker.ExpensetrackerApp.from(this);
        long userId = app.getSessionManager().getUserId();
        com.expensetracker.ui.LiveDataUtil.switchMap(viewModel.getSelectedMonth(), month -> {
            long end = month.endMillis() > System.currentTimeMillis()
                    ? Dates.today() : Dates.startOfDay(month.endMillis());
            java.util.Calendar c = java.util.Calendar.getInstance();
            c.setTimeInMillis(end);
            c.add(java.util.Calendar.DAY_OF_MONTH, -13);
            long start = c.getTimeInMillis();
            c.add(java.util.Calendar.DAY_OF_MONTH, 14);
            return com.expensetracker.ui.LiveDataUtil.map(
                    app.getRepository().observeBetween(userId, start, c.getTimeInMillis() - 1),
                    items -> fortnight(start, items));
        }).observe(this, chart::set);
    }

    private List<com.expensetracker.ui.DotChartView.Day> fortnight(long start,
            List<TransactionWithCategory> items) {
        List<com.expensetracker.ui.DotChartView.Day> days = new ArrayList<>();
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(start);
        double total = 0;
        for (int i = 0; i < 14; i++) {
            long day = Dates.startOfDay(c.getTimeInMillis());
            com.expensetracker.ui.DotChartView.Day column =
                    new com.expensetracker.ui.DotChartView.Day(day,
                            String.valueOf(c.get(java.util.Calendar.DAY_OF_MONTH)));
            for (TransactionWithCategory item : items) {
                if (EntryType.EXPENSE.equals(item.transaction.type)
                        && Dates.startOfDay(item.transaction.date) == day) {
                    column.add(item.transaction.amount, getColor(dotColor(item.categoryName)));
                    total += item.transaction.amount;
                }
            }
            days.add(column);
            c.add(java.util.Calendar.DAY_OF_MONTH, 1);
        }
        findViewById(R.id.chart_dots).setContentDescription(getString(R.string.ex_dots_description,
                MoneyFormatter.plain(total)));
        return days;
    }

    /** Dark category colours would disappear on the green header. */
    private static int dotColor(String category) {
        int color = com.expensetracker.ui.CategoryColors.of(category);
        if (color == R.color.cat_food) {
            return R.color.lime;
        }
        return color == R.color.cat_groceries ? R.color.on_green : color;
    }

    private void jumpTo(long day) {
        RecyclerView list = findViewById(R.id.rv_transactions);
        for (int i = 0; i < adapter.getItemCount(); i++) {
            TransactionWithCategory item = adapter.getItemAt(i);
            if (item != null && Dates.startOfDay(item.transaction.date) == day) {
                ((androidx.recyclerview.widget.LinearLayoutManager) list.getLayoutManager())
                        .scrollToPositionWithOffset(Math.max(0, i - 1), 0);
                return;
            }
        }
        if (day <= Dates.today()) {
            offerQuietDay(day);
        }
    }

    /** Nothing is recorded that day; it only counts as a no-spend day if the person says so. */
    private void offerQuietDay(long day) {
        long userId = com.expensetracker.ExpensetrackerApp.from(this)
                .getSessionManager().getUserId();
        if (com.expensetracker.ui.QuietDays.load(this, userId)
                .contains(com.expensetracker.ui.QuietDays.key(day))) {
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(Dates.format(day))
                .setMessage(R.string.ex_quiet_question)
                .setPositiveButton(R.string.ex_quiet_yes, (d, w) ->
                        com.expensetracker.ui.QuietDays.confirm(this, userId,
                                java.util.Collections.singletonList(day)))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void showSingleCategory() {
        Intent intent = getIntent();
        ((TextView) findViewById(R.id.tv_title))
                .setText(intent.getStringExtra(EXTRA_CATEGORY_NAME));
        for (int id : new int[] {R.id.filter_row, R.id.bottom_nav,
                R.id.chart_dots, R.id.tv_dots_caption}) {
            findViewById(id).setVisibility(View.GONE);
        }
        monthSelector.setVisibility(View.GONE);
        View back = findViewById(R.id.btn_back);
        back.setVisibility(View.VISIBLE);
        back.setOnClickListener(v -> finish());
        viewModel.showOnlyCategory(intent.getStringExtra(EXTRA_CATEGORY_TYPE),
                intent.getLongExtra(EXTRA_CATEGORY_ID, 0));
    }

    private void setUpTabs() {
        ChipGroup chips = findViewById(R.id.chips_type);
        chips.check(chipFor(viewModel.getType()));
        chips.setOnCheckedStateChangeListener((group, ids) -> {
            if (!ids.isEmpty()) {
                viewModel.setType(typeFor(ids.get(0)));
            }
        });
    }

    private static int chipFor(String type) {
        if (EntryType.INCOME.equals(type)) {
            return R.id.chip_income;
        }
        return EntryType.EXPENSE.equals(type) ? R.id.chip_expense : R.id.chip_all;
    }

    private static String typeFor(int chipId) {
        if (chipId == R.id.chip_income) {
            return EntryType.INCOME;
        }
        return chipId == R.id.chip_expense ? EntryType.EXPENSE : EntryType.ALL;
    }

    private void setUpMonthSelector() {
        MonthSelectorView selector = findViewById(R.id.month_selector);
        selector.setMonth(viewModel.getMonth());
        selector.setOnMonthChangeListener(viewModel::setMonth);
        viewModel.getSelectedMonth().observe(this, selector::setMonth);
    }

    // ---- Search and sorting ----

    private void setUpSearch() {
        searchRow = findViewById(R.id.til_search);
        searchField = findViewById(R.id.et_search);
        searchRow.setVisibility(viewModel.isSearchOpen() ? View.VISIBLE : View.GONE);
        searchField.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable text) {
                viewModel.setQuery(text.toString());
            }
        });
    }

    /** Expands or collapses the search field; collapsing also clears the search. */
    private void showSearch(boolean open) {
        if (!open) {
            searchField.setText("");
        }
        viewModel.setSearchOpen(open);
        searchRow.setVisibility(open ? View.VISIBLE : View.GONE);
        InputMethodManager keyboard =
                ContextCompat.getSystemService(this, InputMethodManager.class);
        if (open) {
            searchField.requestFocus();
            searchField.post(() -> keyboard.showSoftInput(searchField, 0));
        } else {
            keyboard.hideSoftInputFromWindow(searchField.getWindowToken(), 0);
        }
    }

    private void chooseSort() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.action_sort)
                .setSingleChoiceItems(R.array.transaction_sorts, viewModel.getSort().ordinal(),
                        (dialog, which) -> {
                            viewModel.setSort(TransactionSort.values()[which]);
                            dialog.dismiss();
                        })
                .show();
    }

    private void setUpList() {
        adapter = new TransactionAdapter(this::showActions);
        RecyclerView list = findViewById(R.id.rv_transactions);
        DefaultItemAnimator animator = new DefaultItemAnimator();
        animator.setAddDuration(200L);
        animator.setRemoveDuration(180L);
        animator.setMoveDuration(200L);
        list.setItemAnimator(Motion.enabled() ? animator : null);
        list.setAdapter(adapter);

        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView,
                    @NonNull RecyclerView.ViewHolder viewHolder,
                    @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public int getSwipeDirs(@NonNull RecyclerView recyclerView,
                    @NonNull RecyclerView.ViewHolder viewHolder) {
                int position = viewHolder.getBindingAdapterPosition();
                return position == RecyclerView.NO_POSITION || adapter.getItemAt(position) == null
                        ? 0 : super.getSwipeDirs(recyclerView, viewHolder);
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getBindingAdapterPosition();
                if (position == RecyclerView.NO_POSITION) {
                    return;
                }
                TransactionWithCategory item = adapter.getItemAt(position);
                if (item == null) {
                    return;
                }
                adapter.notifyItemChanged(position); // slide the row back until confirmed
                confirmDelete(item.transaction);
            }
        }).attachToRecyclerView(list);
    }

    private void showTransactions(List<TransactionWithCategory> items) {
        if (skeletonPulse != null) {
            skeletonPulse.hide();
        }
        boolean reordered = shownSort != null && shownSort != viewModel.getSort();
        shownSort = viewModel.getSort();
        RecyclerView list = findViewById(R.id.rv_transactions);
        boolean byDay = viewModel.getSort() == TransactionSort.NEWEST
                || viewModel.getSort() == TransactionSort.OLDEST;
        adapter.submitList(TransactionAdapter.lines(items, byDay), reordered ? () -> list.scrollToPosition(0) : null);
        emptyState.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        boolean searching = !viewModel.getQuery().isEmpty();
        boolean hasFilters = searching || (!singleCategory
                && (viewModel.getCategoryId() != 0
                || !EntryType.ALL.equals(viewModel.getType())));
        int emptyMessage = searching ? R.string.transactions_search_empty
                : singleCategory ? R.string.transactions_category_empty
                : hasFilters ? R.string.transactions_filter_empty : R.string.transactions_empty;
        emptyView.setText(emptyMessage);
        emptyIllustration.setImageResource(searching || hasFilters
                ? R.drawable.il_extrack_no_search_results
                : R.drawable.il_extrack_no_transactions);
        boolean canClearFilters = searching || (!singleCategory && hasFilters);
        clearSearchButton.setVisibility(items.isEmpty() && canClearFilters
                ? View.VISIBLE : View.GONE);
        clearSearchButton.setOnClickListener(v -> {
            searchField.setText("");
            if (!singleCategory) {
                viewModel.setCategoryId(0);
                if (!EntryType.ALL.equals(viewModel.getType())) {
                    ((ChipGroup) findViewById(R.id.chips_type)).check(R.id.chip_all);
                }
            }
        });
        boolean onlySearch = searching && (singleCategory
                || (viewModel.getCategoryId() == 0
                && EntryType.ALL.equals(viewModel.getType())));
        clearSearchButton.setContentDescription(getString(onlySearch
                ? R.string.action_clear_search : R.string.action_clear_filters));
        ((MaterialButton) clearSearchButton).setText(onlySearch
                ? R.string.action_clear_search : R.string.action_clear_filters);
        // A search spans every month, so keep the selected-period visuals out of its results.
        boolean showMonth = !singleCategory && !viewModel.coversEveryMonth();
        monthSelector.setVisibility(showMonth ? View.VISIBLE : View.GONE);
        findViewById(R.id.tv_dots_caption).setVisibility(showMonth ? View.VISIBLE : View.GONE);
        findViewById(R.id.chart_dots).setVisibility(showMonth ? View.VISIBLE : View.GONE);
        totalsView.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
        totalsView.setText(getResources().getQuantityString(
                R.plurals.transactions_count, items.size(), items.size()));
    }

    /** Rebuilds the category filter ("All" plus the type's categories), keeping the selection. */
    private void showCategoryFilter(List<Category> categories) {
        filterCategories = new ArrayList<>(categories);
        List<String> names = new ArrayList<>();
        names.add(getString(R.string.filter_all_categories));
        selectedCategoryPosition = 0;
        for (int i = 0; i < categories.size(); i++) {
            names.add(filterLabel(categories.get(i), categories));
            if (categories.get(i).id == viewModel.getCategoryId()) {
                selectedCategoryPosition = i + 1;
            }
        }
        filterCategoryLabels = names;
        updateCategoryFilterLabel();
        categoryFilterButton.setOnClickListener(v -> chooseCategoryFilter());
    }

    private void updateCategoryFilterLabel() {
        String selected = filterCategoryLabels.get(selectedCategoryPosition);
        categoryFilterButton.setText(getString(R.string.filter_category_button, selected));
    }

    private void chooseCategoryFilter() {
        CharSequence[] labels = filterCategoryLabels.toArray(new CharSequence[0]);
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.label_category)
                .setSingleChoiceItems(labels, selectedCategoryPosition, (dialog, which) -> {
                    selectedCategoryPosition = which;
                    viewModel.setCategoryId(which == 0
                            ? 0 : filterCategories.get(which - 1).id);
                    updateCategoryFilterLabel();
                    dialog.dismiss();
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    /** "Other" exists for both types, so in the mixed list its income twin is spelled out. */
    private String filterLabel(Category category, List<Category> all) {
        if (EntryType.INCOME.equals(category.type)) {
            for (Category other : all) {
                if (other.id != category.id && other.name.equalsIgnoreCase(category.name)) {
                    return getString(R.string.filter_income_category, category.name);
                }
            }
        }
        return category.name;
    }

    private void confirmDelete(Transaction transaction) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_transaction_title)
                .setMessage(R.string.delete_transaction_undo_message)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> delete(transaction))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void delete(Transaction transaction) {
        viewModel.deleteTransaction(transaction);
        Snackbar message = Snackbar.make(findViewById(android.R.id.content),
                        R.string.transaction_deleted, UNDO_MILLIS)
                .setActionTextColor(ContextCompat.getColor(this, R.color.snackbar_action))
                .setAction(R.string.action_undo, v -> viewModel.undoDelete(transaction));
        com.expensetracker.ui.Notice.top(message);
    }

    /** Tapping an entry opens a sheet with the three things you can do to it. */
    private void showActions(TransactionWithCategory item) {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View content = getLayoutInflater().inflate(R.layout.sheet_transaction_actions, null);
        boolean income = EntryType.INCOME.equals(item.transaction.type);
        ((TextView) content.findViewById(R.id.tv_sheet_title)).setText(item.categoryName);
        ((TextView) content.findViewById(R.id.tv_sheet_detail)).setText(getString(
                R.string.sheet_entry_detail, (income ? "+" : "-")
                        + MoneyFormatter.plain(item.transaction.amount),
                Dates.format(item.transaction.date)));
        content.findViewById(R.id.btn_sheet_edit).setOnClickListener(v -> {
            sheet.dismiss();
            openForm(item.transaction.id);
        });
        content.findViewById(R.id.btn_sheet_duplicate).setOnClickListener(v -> {
            sheet.dismiss();
            startActivity(new Intent(this, TransactionFormActivity.class)
                    .putExtra(TransactionFormActivity.EXTRA_COPY_ID, item.transaction.id));
        });
        content.findViewById(R.id.btn_sheet_delete).setOnClickListener(v -> {
            sheet.dismiss();
            delete(item.transaction);
        });
        sheet.setContentView(content);
        sheet.show();
    }

    @Override
    protected void onStop() {
        if (skeletonPulse != null) {
            skeletonPulse.stop();
        }
        super.onStop();
    }

    private void openForm(long transactionId) {
        startActivity(new Intent(this, TransactionFormActivity.class)
                .putExtra(TransactionFormActivity.EXTRA_ID, transactionId));
    }
}

package com.expensetracker.transaction;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.view.Menu;
import android.view.MenuItem;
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
        setUpToolbar(R.string.nav_transactions, singleCategory);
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
        if (singleCategory) {
            showSingleCategory();
        } else {
            setUpBottomNav(R.id.nav_transactions);
            setUpTabs();
            setUpMonthSelector();
            viewModel.getCategories().observe(this, this::showCategoryFilter);
            View addButton = findViewById(R.id.btn_add_transaction);
            Motion.attachTactilePress(addButton);
            addButton.setOnClickListener(v -> {
                Motion.tapHaptic(v);
                Intent form = new Intent(this, TransactionFormActivity.class)
                        .putExtra(TransactionFormActivity.EXTRA_TYPE, viewModel.getType());
                TransitionHelper.startWithContainer(this, form, addButton,
                        TransitionHelper.TRANSITION_TRANSACTION_FORM);
            });
        }
        viewModel.getTransactions().observe(this, this::showTransactions);
        if (savedInstanceState == null && getIntent().getBooleanExtra(EXTRA_SEARCH, false)) {
            showSearch(true);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_transactions, menu);
        if (singleCategory) {
            menu.findItem(R.id.action_profile).setVisible(false);
        } else {
            bindProfileAction(menu);
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_search) {
            showSearch(!viewModel.isSearchOpen());
            return true;
        }
        if (item.getItemId() == R.id.action_sort) {
            chooseSort();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showSingleCategory() {
        Intent intent = getIntent();
        setTitle(intent.getStringExtra(EXTRA_CATEGORY_NAME));
        for (int id : new int[] {R.id.chips_scroll, R.id.filter_row, R.id.bottom_nav,
                R.id.btn_add_transaction}) {
            findViewById(id).setVisibility(View.GONE);
        }
        monthSelector.setVisibility(View.GONE);
        getSupportActionBar().setDisplayShowTitleEnabled(true);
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
        boolean hasFilters = searching || viewModel.getCategoryId() != 0
                || !EntryType.ALL.equals(viewModel.getType());
        emptyView.setText(searching
                ? R.string.transactions_search_empty : R.string.transactions_empty);
        emptyIllustration.setImageResource(hasFilters
                ? R.drawable.il_extrack_no_search_results
                : R.drawable.il_extrack_no_transactions);
        clearSearchButton.setVisibility(items.isEmpty() && hasFilters
                ? View.VISIBLE : View.GONE);
        clearSearchButton.setOnClickListener(v -> {
            searchField.setText("");
            viewModel.setCategoryId(0);
            if (!EntryType.ALL.equals(viewModel.getType())) {
                ((ChipGroup) findViewById(R.id.chips_type)).check(R.id.chip_all);
            }
        });
        clearSearchButton.setContentDescription(getString(searching
                ? R.string.action_clear_search : R.string.action_clear_filters));
        ((MaterialButton) clearSearchButton).setText(searching
                ? R.string.action_clear_search : R.string.action_clear_filters);
        // A search looks at every month, so the month control would be misleading.
        boolean showMonth = !singleCategory && !viewModel.coversEveryMonth();
        monthSelector.setVisibility(showMonth ? View.VISIBLE : View.GONE);
        double in = 0;
        double out = 0;
        for (TransactionWithCategory item : items) {
            if (EntryType.INCOME.equals(item.transaction.type)) {
                in += item.transaction.amount;
            } else {
                out += item.transaction.amount;
            }
        }
        totalsView.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
        totalsView.setText(getString(R.string.ledger_list_totals,
                MoneyFormatter.format(out), MoneyFormatter.format(in)));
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
        if (!singleCategory
                && getResources().getConfiguration().smallestScreenWidthDp < 600) {
            message.setAnchorView(R.id.bottom_nav);
        }
        message.show();
    }

    /** Tapping an entry opens a sheet with the three things you can do to it. */
    private void showActions(TransactionWithCategory item) {
        BottomSheetDialog sheet = new BottomSheetDialog(this);
        View content = getLayoutInflater().inflate(R.layout.sheet_transaction_actions, null);
        boolean income = EntryType.INCOME.equals(item.transaction.type);
        ((TextView) content.findViewById(R.id.tv_sheet_title)).setText(item.categoryName);
        ((TextView) content.findViewById(R.id.tv_sheet_detail)).setText(getString(
                R.string.sheet_entry_detail, (income ? "+" : "-")
                        + MoneyFormatter.format(item.transaction.amount),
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

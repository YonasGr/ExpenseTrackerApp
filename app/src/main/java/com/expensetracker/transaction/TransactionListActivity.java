package com.expensetracker.transaction;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.data.entity.Category;
import com.expensetracker.data.entity.Transaction;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.TransactionWithCategory;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.MonthSelectorView;
import com.expensetracker.ui.SimpleTabListener;
import com.expensetracker.ui.SimpleTextWatcher;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;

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
    private Spinner categorySpinner;
    private TextView emptyView;
    private TextView totalsView;
    private View searchRow;
    private EditText searchField;
    private View monthSelector;
    private boolean singleCategory;
    private TransactionSort shownSort;
    private List<Category> filterCategories = new ArrayList<>();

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
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_transactions);
        singleCategory = getIntent().hasExtra(EXTRA_CATEGORY_ID);
        setUpToolbar(R.string.nav_transactions, singleCategory);
        viewModel = new ViewModelProvider(this).get(TransactionListViewModel.class);
        emptyView = findViewById(R.id.tv_empty);
        totalsView = findViewById(R.id.tv_totals);
        monthSelector = findViewById(R.id.month_selector);
        categorySpinner = findViewById(R.id.sp_category);

        setUpList();
        setUpSearch();
        if (singleCategory) {
            showSingleCategory();
        } else {
            setUpBottomNav(R.id.nav_transactions);
            setUpTabs();
            setUpMonthSelector();
            viewModel.getCategories().observe(this, this::showCategoryFilter);
            findViewById(R.id.fab_add).setOnClickListener(v -> startActivity(
                    new Intent(this, TransactionFormActivity.class)
                            .putExtra(TransactionFormActivity.EXTRA_TYPE, viewModel.getType())));
        }
        viewModel.getTransactions().observe(this, this::showTransactions);
        if (savedInstanceState == null && getIntent().getBooleanExtra(EXTRA_SEARCH, false)) {
            viewModel.setSearchOpen(true);
            showSearchField(true);
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_transactions, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_search) {
            boolean open = !viewModel.isSearchOpen();
            viewModel.setSearchOpen(open);
            if (!open) {
                searchField.setText("");
            }
            showSearchField(open);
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
        for (int id : new int[] {R.id.tabs, R.id.filter_row, R.id.bottom_nav, R.id.fab_add}) {
            findViewById(id).setVisibility(View.GONE);
        }
        viewModel.showOnlyCategory(intent.getStringExtra(EXTRA_CATEGORY_TYPE),
                intent.getLongExtra(EXTRA_CATEGORY_ID, 0));
    }

    private void setUpTabs() {
        TabLayout tabs = findViewById(R.id.tabs);
        tabs.selectTab(tabs.getTabAt(TABS.indexOf(viewModel.getType())));
        tabs.addOnTabSelectedListener(new SimpleTabListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                viewModel.setType(TABS.get(tab.getPosition()));
            }
        });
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

    private void showSearchField(boolean open) {
        searchRow.setVisibility(open ? View.VISIBLE : View.GONE);
        InputMethodManager keyboard =
                ContextCompat.getSystemService(this, InputMethodManager.class);
        if (open) {
            searchField.requestFocus();
            if (keyboard != null) {
                searchField.post(() -> keyboard.showSoftInput(searchField, 0));
            }
        } else if (keyboard != null) {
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
        adapter = new TransactionAdapter(item -> openForm(item.transaction.id));
        RecyclerView list = findViewById(R.id.rv_transactions);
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
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getBindingAdapterPosition();
                if (position == RecyclerView.NO_POSITION) {
                    return;
                }
                TransactionWithCategory item = adapter.getItemAt(position);
                adapter.notifyItemChanged(position); // slide the row back until confirmed
                confirmDelete(item.transaction);
            }
        }).attachToRecyclerView(list);
    }

    private void showTransactions(List<TransactionWithCategory> items) {
        boolean reordered = shownSort != null && shownSort != viewModel.getSort();
        shownSort = viewModel.getSort();
        RecyclerView list = findViewById(R.id.rv_transactions);
        adapter.submitList(items, reordered ? () -> list.scrollToPosition(0) : null);
        emptyView.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        emptyView.setText(viewModel.getQuery().isEmpty()
                ? R.string.transactions_empty : R.string.transactions_search_empty);
        // A search looks at every month, so the month control would be misleading.
        monthSelector.setVisibility(viewModel.coversEveryMonth() ? View.GONE : View.VISIBLE);

        ListTotals totals = ListTotals.of(items);
        totalsView.setVisibility(items.isEmpty() ? View.GONE : View.VISIBLE);
        totalsView.setText(getResources().getQuantityString(R.plurals.entries_with_total,
                totals.count, totals.count, MoneyFormatter.format(totals.net)));
    }

    /** Rebuilds the category filter ("All" plus the type's categories), keeping the selection. */
    private void showCategoryFilter(List<Category> categories) {
        filterCategories = new ArrayList<>(categories);
        List<String> names = new ArrayList<>();
        names.add(getString(R.string.filter_all_categories));
        int selection = 0;
        for (int i = 0; i < categories.size(); i++) {
            names.add(filterLabel(categories.get(i), categories));
            if (categories.get(i).id == viewModel.getCategoryId()) {
                selection = i + 1;
            }
        }
        ArrayAdapter<String> spinnerAdapter =
                new ArrayAdapter<>(this, R.layout.item_spinner, names);
        spinnerAdapter.setDropDownViewResource(R.layout.item_spinner_dropdown);
        categorySpinner.setOnItemSelectedListener(null);
        categorySpinner.setAdapter(spinnerAdapter);
        categorySpinner.setSelection(selection, false);
        categorySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                viewModel.setCategoryId(position == 0 ? 0 : filterCategories.get(position - 1).id);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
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
                .setActionTextColor(ContextCompat.getColor(this, R.color.on_primary))
                .setAction(R.string.action_undo, v -> viewModel.undoDelete(transaction));
        if (!singleCategory) {
            message.setAnchorView(R.id.bottom_nav);
        }
        message.show();
    }

    private void openForm(long transactionId) {
        startActivity(new Intent(this, TransactionFormActivity.class)
                .putExtra(TransactionFormActivity.EXTRA_ID, transactionId));
    }
}

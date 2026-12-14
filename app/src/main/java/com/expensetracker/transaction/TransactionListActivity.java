package com.expensetracker.transaction;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.data.entity.Category;
import com.expensetracker.data.entity.Transaction;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.TransactionWithCategory;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.MonthSelectorView;
import com.expensetracker.ui.SimpleTabListener;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;

/** S5: income and expense lists with month and category filters; swipe a row to delete it. */
public class TransactionListActivity extends BaseActivity {

    private static final int TAB_INCOME = 0;
    private static final int TAB_EXPENSE = 1;

    private TransactionListViewModel viewModel;
    private TransactionAdapter adapter;
    private Spinner categorySpinner;
    private TextView emptyView;
    private List<Category> filterCategories = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_transactions);
        setUpToolbar(R.string.nav_transactions, false);
        setUpBottomNav(R.id.nav_transactions);
        viewModel = new ViewModelProvider(this).get(TransactionListViewModel.class);

        setUpTabs();
        setUpMonthSelector();
        categorySpinner = findViewById(R.id.sp_category);
        emptyView = findViewById(R.id.tv_empty);
        setUpList();

        viewModel.getCategories().observe(this, this::showCategoryFilter);
        viewModel.getTransactions().observe(this, this::showTransactions);

        FloatingActionButton fab = findViewById(R.id.fab_add);
        fab.setOnClickListener(v -> startActivity(new Intent(this, TransactionFormActivity.class)
                .putExtra(TransactionFormActivity.EXTRA_TYPE, viewModel.getType())));
    }

    private void setUpTabs() {
        TabLayout tabs = findViewById(R.id.tabs);
        int selected = EntryType.INCOME.equals(viewModel.getType()) ? TAB_INCOME : TAB_EXPENSE;
        tabs.selectTab(tabs.getTabAt(selected));
        tabs.addOnTabSelectedListener(new SimpleTabListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                viewModel.setType(tab.getPosition() == TAB_INCOME ? EntryType.INCOME : EntryType.EXPENSE);
            }
        });
    }

    private void setUpMonthSelector() {
        MonthSelectorView selector = findViewById(R.id.month_selector);
        selector.setMonth(viewModel.getMonth());
        selector.setOnMonthChangeListener(viewModel::setMonth);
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
        adapter.submitList(items);
        emptyView.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
    }

    /** Rebuilds the category filter ("All" plus the type's categories), keeping the selection. */
    private void showCategoryFilter(List<Category> categories) {
        filterCategories = new ArrayList<>(categories);
        List<String> names = new ArrayList<>();
        names.add(getString(R.string.filter_all_categories));
        int selection = 0;
        for (int i = 0; i < categories.size(); i++) {
            names.add(categories.get(i).name);
            if (categories.get(i).id == viewModel.getCategoryId()) {
                selection = i + 1;
            }
        }
        ArrayAdapter<String> spinnerAdapter =
                new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, names);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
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

    private void confirmDelete(Transaction transaction) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_transaction_title)
                .setMessage(R.string.delete_transaction_message)
                .setPositiveButton(R.string.action_delete,
                        (dialog, which) -> viewModel.deleteTransaction(transaction))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void openForm(long transactionId) {
        startActivity(new Intent(this, TransactionFormActivity.class)
                .putExtra(TransactionFormActivity.EXTRA_ID, transactionId));
    }
}

package com.expensetracker.transaction;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.expensetracker.data.entity.Category;
import com.expensetracker.data.entity.Transaction;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.data.model.TransactionWithCategory;
import com.expensetracker.ui.BaseViewModel;
import com.expensetracker.ui.LiveDataUtil;
import com.expensetracker.ui.MonthPeriod;

import java.util.List;

/**
 * S5: the transaction list filtered by type, month and category, or searched across every month
 * (FR-2.5, FR-2.6, FR-3.5, FR-3.6, FR-3.8 to FR-3.10).
 */
public class TransactionListViewModel extends BaseViewModel {

    /** Everything that decides which rows are shown; a change always makes a new instance. */
    private static final class Filter {
        String type = EntryType.ALL;
        MonthPeriod month = MonthPeriod.current();
        long categoryId;
        String query = "";
        boolean everyMonth;
        TransactionSort sort = TransactionSort.NEWEST;

        Filter copy() {
            Filter copy = new Filter();
            copy.type = type;
            copy.month = month;
            copy.categoryId = categoryId;
            copy.query = query;
            copy.everyMonth = everyMonth;
            copy.sort = sort;
            return copy;
        }
    }

    private final MutableLiveData<Filter> filter = new MutableLiveData<>(new Filter());
    private final LiveData<List<TransactionWithCategory>> transactions;
    private final LiveData<List<Category>> categories;
    private final androidx.lifecycle.Observer<MonthPeriod> monthObserver = this::setMonth;
    private boolean searchOpen;

    public TransactionListViewModel(@NonNull Application application) {
        super(application);
        filter.getValue().month = app.getMonthSelection().getSelectedMonth();
        app.getMonthSelection().getMonth().observeForever(monthObserver);
        transactions = LiveDataUtil.switchMap(filter,
                f -> LiveDataUtil.map(query(f), f.sort::apply));
        // Only re-query categories when the type changes, not on every other filter change.
        LiveData<String> type = LiveDataUtil.distinctUntilChanged(
                LiveDataUtil.map(filter, f -> f.type));
        categories = LiveDataUtil.switchMap(type, t -> repository.observeCategories(userId(), t));
    }

    private LiveData<List<TransactionWithCategory>> query(Filter f) {
        return coversEveryMonth(f)
                ? repository.searchTransactions(userId(), f.query, f.type, f.categoryId)
                : repository.observeTransactions(userId(), f.month, f.type, f.categoryId);
    }

    private static boolean coversEveryMonth(Filter f) {
        return f.everyMonth || !f.query.isEmpty();
    }

    public LiveData<List<TransactionWithCategory>> getTransactions() {
        return transactions;
    }

    /** Categories of the selected type, for the filter. */
    public LiveData<List<Category>> getCategories() {
        return categories;
    }

    public String getType() {
        return filter.getValue().type;
    }

    public MonthPeriod getMonth() {
        return filter.getValue().month;
    }

    public LiveData<MonthPeriod> getSelectedMonth() {
        return app.getMonthSelection().getMonth();
    }

    /** The category filter, or 0 for all categories. */
    public long getCategoryId() {
        return filter.getValue().categoryId;
    }

    public String getQuery() {
        return filter.getValue().query;
    }

    public TransactionSort getSort() {
        return filter.getValue().sort;
    }

    /** True while the month is ignored, because of a search or a single-category list. */
    public boolean coversEveryMonth() {
        return coversEveryMonth(filter.getValue());
    }

    public boolean isSearchOpen() {
        return searchOpen;
    }

    /** Opening only shows the field; closing also clears the search. */
    public void setSearchOpen(boolean open) {
        searchOpen = open;
        if (!open) {
            setQuery("");
        }
    }

    /** Switching type resets the category filter, since categories belong to one type. */
    public void setType(String type) {
        if (!getType().equals(type)) {
            Filter next = filter.getValue().copy();
            next.type = type;
            next.categoryId = 0;
            filter.setValue(next);
        }
    }

    public void setMonth(MonthPeriod month) {
        app.getMonthSelection().select(month);
        if (!getMonth().equals(month)) {
            Filter next = filter.getValue().copy();
            next.month = month;
            filter.setValue(next);
        }
    }

    public void setCategoryId(long categoryId) {
        if (getCategoryId() != categoryId) {
            Filter next = filter.getValue().copy();
            next.categoryId = categoryId;
            filter.setValue(next);
        }
    }

    public void setQuery(String query) {
        String trimmed = query.trim();
        if (!getQuery().equals(trimmed)) {
            Filter next = filter.getValue().copy();
            next.query = trimmed;
            filter.setValue(next);
        }
    }

    public void setSort(TransactionSort sort) {
        if (getSort() != sort) {
            Filter next = filter.getValue().copy();
            next.sort = sort;
            filter.setValue(next);
        }
    }

    /** Shows one category's entries from every month. */
    public void showOnlyCategory(String type, long categoryId) {
        Filter next = filter.getValue().copy();
        next.type = type;
        next.categoryId = categoryId;
        next.everyMonth = true;
        filter.setValue(next);
    }

    public void deleteTransaction(Transaction transaction) {
        background(() -> repository.deleteTransaction(transaction));
    }

    public void undoDelete(Transaction transaction) {
        background(() -> repository.restoreTransaction(transaction));
    }

    @Override
    protected void onCleared() {
        app.getMonthSelection().getMonth().removeObserver(monthObserver);
        super.onCleared();
    }
}

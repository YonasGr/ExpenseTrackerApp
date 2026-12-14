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

/** S5: the transaction list filtered by type, month and category (FR-2.5, FR-2.6, FR-3.5). */
public class TransactionListViewModel extends BaseViewModel {

    private static final class Filter {
        final String type;
        final MonthPeriod month;
        final long categoryId;

        Filter(String type, MonthPeriod month, long categoryId) {
            this.type = type;
            this.month = month;
            this.categoryId = categoryId;
        }
    }

    private final MutableLiveData<Filter> filter =
            new MutableLiveData<>(new Filter(EntryType.EXPENSE, MonthPeriod.current(), 0));
    private final LiveData<List<TransactionWithCategory>> transactions;
    private final LiveData<List<Category>> categories;

    public TransactionListViewModel(@NonNull Application application) {
        super(application);
        transactions = LiveDataUtil.switchMap(filter, f ->
                repository.observeTransactions(userId(), f.month, f.type, f.categoryId));
        // Only re-query categories when the type changes, not on every month or category change.
        LiveData<String> type = LiveDataUtil.distinctUntilChanged(
                LiveDataUtil.map(filter, f -> f.type));
        categories = LiveDataUtil.switchMap(type, t -> repository.observeCategories(userId(), t));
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

    /** The category filter, or 0 for all categories. */
    public long getCategoryId() {
        return filter.getValue().categoryId;
    }

    /** Switching type resets the category filter, since categories belong to one type. */
    public void setType(String type) {
        Filter current = filter.getValue();
        if (!current.type.equals(type)) {
            filter.setValue(new Filter(type, current.month, 0));
        }
    }

    public void setMonth(MonthPeriod month) {
        Filter current = filter.getValue();
        if (!current.month.equals(month)) {
            filter.setValue(new Filter(current.type, month, current.categoryId));
        }
    }

    public void setCategoryId(long categoryId) {
        Filter current = filter.getValue();
        if (current.categoryId != categoryId) {
            filter.setValue(new Filter(current.type, current.month, categoryId));
        }
    }

    public void deleteTransaction(Transaction transaction) {
        background(() -> repository.deleteTransaction(transaction));
    }
}

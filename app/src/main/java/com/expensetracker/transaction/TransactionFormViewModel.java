package com.expensetracker.transaction;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.expensetracker.data.entity.Category;
import com.expensetracker.data.model.CategoryUsage;
import java.util.ArrayList;
import com.expensetracker.data.entity.Transaction;
import com.expensetracker.data.model.BudgetWarning;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.ui.BaseViewModel;
import com.expensetracker.ui.Dates;
import com.expensetracker.ui.Event;
import com.expensetracker.ui.LiveDataUtil;

import java.util.List;

/**
 * S6: adding, editing, copying and deleting one transaction, including the over-budget check and
 * starting a repeating entry.
 */
public class TransactionFormViewModel extends BaseViewModel {

    /** What happened after a save or delete was requested. */
    public enum Outcome { SAVED, DELETED, ERROR }

    private final MutableLiveData<String> type = new MutableLiveData<>(EntryType.EXPENSE);
    private final LiveData<List<Category>> categories;
    private final MutableLiveData<Transaction> existing = new MutableLiveData<>();
    private final MutableLiveData<Event<BudgetWarning>> warning = new MutableLiveData<>();
    private final MutableLiveData<Event<Outcome>> outcome = new MutableLiveData<>();
    private final MutableLiveData<Boolean> busy = new MutableLiveData<>(false);
    private boolean loadRequested;
    /** True when the loaded transaction is only a template for a new one. */
    private boolean copying;

    public TransactionFormViewModel(@NonNull Application application) {
        super(application);
        // Most used first, so the usual category is one tap or none.
        categories = LiveDataUtil.switchMap(type, t -> LiveDataUtil.map(
                repository.observeCategoryUsage(userId(), t), usage -> {
                    List<CategoryUsage> ranked = new ArrayList<>(usage);
                    ranked.sort((a, b) -> Integer.compare(b.entryCount, a.entryCount));
                    List<Category> result = new ArrayList<>(ranked.size());
                    for (CategoryUsage item : ranked) {
                        result.add(item.category);
                    }
                    return result;
                }));
    }

    public LiveData<String> getType() {
        return type;
    }

    public void setType(String newType) {
        if (!newType.equals(type.getValue())) {
            type.setValue(newType);
        }
    }

    public LiveData<List<Category>> getCategories() {
        return categories;
    }

    /** Emits the stored transaction being edited or copied, or null if it no longer exists. */
    public LiveData<Transaction> getExisting() {
        return existing;
    }

    public LiveData<Event<BudgetWarning>> getWarning() {
        return warning;
    }

    public LiveData<Event<Outcome>> getOutcome() {
        return outcome;
    }

    public LiveData<Boolean> getBusy() {
        return busy;
    }

    /** Loads the transaction to edit or copy; calling it again (after rotation) does nothing. */
    public void load(long transactionId, boolean asCopy) {
        if (loadRequested || transactionId == 0) {
            return;
        }
        loadRequested = true;
        copying = asCopy;
        long user = userId();
        background(() -> existing.postValue(repository.findTransaction(user, transactionId)));
    }

    /**
     * Saves {@code candidate}. Unless {@code skipBudgetCheck} is set, an expense that would exceed
     * its category limit emits a {@link #getWarning() warning} instead and nothing is saved, so
     * the user can confirm and call again with the check skipped (FR-4.8).
     *
     * @param frequency how often a new entry repeats (FR-6.1), or null for a single one
     */
    public void save(Transaction candidate, @Nullable String frequency, boolean skipBudgetCheck) {
        if (Boolean.TRUE.equals(busy.getValue())) {
            return;
        }
        Transaction original = copying ? null : existing.getValue();
        candidate.userId = userId();
        if (original != null) {
            candidate.id = original.id;
            candidate.createdAt = original.createdAt;
        }
        busy.setValue(true);
        app.getIoExecutor().execute(() -> {
            Outcome result;
            try {
                if (!skipBudgetCheck) {
                    BudgetWarning found = repository.budgetWarningFor(candidate, original);
                    if (found != null) {
                        busy.postValue(false);
                        warning.postValue(new Event<>(found));
                        return;
                    }
                }
                if (frequency == null) {
                    repository.saveTransaction(candidate);
                } else {
                    planning.startRecurring(candidate, frequency, Dates.today());
                }
                result = Outcome.SAVED;
            } catch (RuntimeException e) {
                result = Outcome.ERROR;
            }
            busy.postValue(false);
            outcome.postValue(new Event<>(result));
        });
    }

    public void delete() {
        Transaction original = existing.getValue();
        if (original == null || copying || Boolean.TRUE.equals(busy.getValue())) {
            return;
        }
        busy.setValue(true);
        app.getIoExecutor().execute(() -> {
            Outcome result;
            try {
                repository.deleteTransaction(original);
                result = Outcome.DELETED;
            } catch (RuntimeException e) {
                result = Outcome.ERROR;
            }
            busy.postValue(false);
            outcome.postValue(new Event<>(result));
        });
    }
}

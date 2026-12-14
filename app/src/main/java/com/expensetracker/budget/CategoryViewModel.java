package com.expensetracker.budget;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.expensetracker.data.CategoryResult;
import com.expensetracker.data.model.CategoryUsage;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.ui.BaseViewModel;
import com.expensetracker.ui.Event;
import com.expensetracker.ui.LiveDataUtil;

import java.util.List;
import java.util.concurrent.Callable;

/** S9: categories of one type at a time, with their usage (FR-4.2, FR-4.3, FR-4.9 to FR-4.11). */
public class CategoryViewModel extends BaseViewModel {

    public enum Action { ADD, EDIT, MOVE, DELETE }

    /** The result of one requested change, with what was attempted. */
    public static final class Outcome {
        public final Action action;
        public final CategoryResult result;

        Outcome(Action action, CategoryResult result) {
            this.action = action;
            this.result = result;
        }
    }

    private final MutableLiveData<String> type = new MutableLiveData<>(EntryType.EXPENSE);
    private final LiveData<List<CategoryUsage>> categories;
    private final MutableLiveData<Event<Outcome>> outcome = new MutableLiveData<>();

    public CategoryViewModel(@NonNull Application application) {
        super(application);
        categories = LiveDataUtil.switchMap(
                type, t -> repository.observeCategoryUsage(userId(), t));
    }

    public LiveData<List<CategoryUsage>> getCategories() {
        return categories;
    }

    public String getType() {
        return type.getValue();
    }

    public void setType(String newType) {
        if (!newType.equals(type.getValue())) {
            type.setValue(newType);
        }
    }

    public LiveData<Event<Outcome>> getOutcome() {
        return outcome;
    }

    public void add(String name, String iconKey) {
        long user = userId();
        String currentType = getType();
        run(Action.ADD, () -> repository.addCategory(user, name, currentType, iconKey));
    }

    public void edit(long categoryId, String newName, String iconKey) {
        long user = userId();
        run(Action.EDIT, () -> repository.editCategory(user, categoryId, newName, iconKey));
    }

    /** Moves everything in one category to another of the same type. */
    public void moveEntries(long fromId, long toId) {
        long user = userId();
        run(Action.MOVE, () -> repository.moveCategoryEntries(user, fromId, toId));
    }

    public void delete(long categoryId) {
        long user = userId();
        run(Action.DELETE, () -> repository.deleteCategory(user, categoryId));
    }

    private void run(Action action, Callable<CategoryResult> work) {
        app.getIoExecutor().execute(() -> {
            CategoryResult result;
            try {
                result = work.call();
            } catch (Exception e) {
                result = CategoryResult.ERROR;
            }
            outcome.postValue(new Event<>(new Outcome(action, result)));
        });
    }
}

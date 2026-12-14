package com.expensetracker.reports;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.expensetracker.budget.BudgetMath;
import com.expensetracker.data.model.BudgetWithSpent;
import com.expensetracker.data.model.CategoryTotal;
import com.expensetracker.data.model.TransactionWithCategory;
import com.expensetracker.ui.BaseViewModel;
import com.expensetracker.ui.LiveDataUtil;
import com.expensetracker.ui.MonthPeriod;

import java.util.List;

/**
 * Everything the month-based screens show: totals, per-category spending, the daily trend and
 * budget usage. All of it follows the selected month and refreshes whenever data changes (AD-4).
 */
public class SummaryViewModel extends BaseViewModel {

    private static final int RECENT_COUNT = 5;

    private final MutableLiveData<MonthPeriod> month = new MutableLiveData<>(MonthPeriod.current());
    private final LiveData<PeriodTotals> totals;
    private final LiveData<List<CategoryTotal>> categoryTotals;
    private final LiveData<List<DayTotal>> trend;
    private final LiveData<List<BudgetWithSpent>> budgets;
    private final LiveData<BudgetMath.Overall> overall;
    private final LiveData<List<TransactionWithCategory>> recent;

    public SummaryViewModel(@NonNull Application application) {
        super(application);
        totals = LiveDataUtil.switchMap(month, m ->
                LiveDataUtil.map(repository.observeTotals(userId(), m), PeriodTotals::from));
        categoryTotals = LiveDataUtil.switchMap(month, m ->
                repository.observeExpenseByCategory(userId(), m));
        trend = LiveDataUtil.switchMap(month, m ->
                LiveDataUtil.map(repository.observeDailyTotals(userId(), m),
                        rows -> TrendBuilder.build(rows, m.daysInMonth())));
        budgets = LiveDataUtil.switchMap(month, m -> repository.observeBudgets(userId(), m));
        overall = LiveDataUtil.map(budgets, BudgetMath::overall);
        recent = LiveDataUtil.switchMap(month, m ->
                repository.observeRecent(userId(), m, RECENT_COUNT));
    }

    public LiveData<MonthPeriod> getMonth() {
        return month;
    }

    public void setMonth(MonthPeriod newMonth) {
        if (!newMonth.equals(month.getValue())) {
            month.setValue(newMonth);
        }
    }

    public LiveData<PeriodTotals> getTotals() {
        return totals;
    }

    public LiveData<List<CategoryTotal>> getCategoryTotals() {
        return categoryTotals;
    }

    public LiveData<List<DayTotal>> getTrend() {
        return trend;
    }

    public LiveData<List<BudgetWithSpent>> getBudgets() {
        return budgets;
    }

    public LiveData<BudgetMath.Overall> getOverall() {
        return overall;
    }

    public LiveData<List<TransactionWithCategory>> getRecent() {
        return recent;
    }

    public void setBudgetLimit(long categoryId, double limit) {
        MonthPeriod selected = month.getValue();
        long user = userId();
        background(() -> repository.setBudgetLimit(user, categoryId, selected, limit));
    }
}

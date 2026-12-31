package com.expensetracker.reports;

import android.app.Application;
import android.net.Uri;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.expensetracker.budget.BudgetMath;
import com.expensetracker.data.model.BudgetWithSpent;
import com.expensetracker.data.model.CategoryTotal;
import com.expensetracker.data.model.TransactionExport;
import com.expensetracker.data.model.TransactionWithCategory;
import com.expensetracker.ui.BaseViewModel;
import com.expensetracker.ui.Event;
import com.expensetracker.ui.LiveDataUtil;
import com.expensetracker.ui.MonthPeriod;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Calendar;
import java.util.List;

/**
 * Everything the month-based screens show: totals, per-category spending, the daily trend and
 * budget usage. All of it follows the selected month and refreshes whenever data changes (AD-4).
 */
public class SummaryViewModel extends BaseViewModel {

    public static final int EXPORT_FAILED = -1;

    private static final String TAG = "SummaryViewModel";
    private static final int RECENT_COUNT = 5;

    private final LiveData<MonthPeriod> month;
    private final LiveData<PeriodTotals> totals;
    private final LiveData<PeriodTotals> reportTotals;
    private final LiveData<List<CategoryTotal>> categoryTotals;
    private final LiveData<List<CategoryTotal>> reportCategoryTotals;
    private final LiveData<List<DayTotal>> trend;
    private final LiveData<List<BudgetWithSpent>> budgets;
    private final LiveData<BudgetMath.Overall> overall;
    private final LiveData<List<TransactionWithCategory>> recent;
    private final LiveData<SpendingComparison> comparison;
    private final LiveData<List<DayTotal>> previousTrend;
    private final LiveData<List<CategoryTotal>> previousCategoryTotals;
    private final MutableLiveData<Event<Integer>> limitsCopied = new MutableLiveData<>();
    private final MutableLiveData<Event<Integer>> exported = new MutableLiveData<>();

    public SummaryViewModel(@NonNull Application application) {
        super(application);
        month = app.getMonthSelection().getMonth();
        totals = LiveDataUtil.switchMap(month, m ->
                LiveDataUtil.map(repository.observeTotals(userId(), m), PeriodTotals::from));
        reportTotals = LiveDataUtil.switchMap(month, m -> LiveDataUtil.map(
                repository.observeTotals(userId(), m.startMillis(), reportEnd(m)),
                PeriodTotals::from));
        categoryTotals = LiveDataUtil.switchMap(month, m ->
                repository.observeExpenseByCategory(userId(), m));
        reportCategoryTotals = LiveDataUtil.switchMap(month, m ->
                repository.observeExpenseByCategory(userId(), m.startMillis(), reportEnd(m)));
        trend = LiveDataUtil.switchMap(month, m ->
                LiveDataUtil.map(repository.observeDailyTotals(userId(), m),
                        rows -> TrendBuilder.build(rows, m.daysInMonth())));
        budgets = LiveDataUtil.switchMap(month, m -> repository.observeBudgets(userId(), m));
        overall = LiveDataUtil.map(budgets, BudgetMath::overall);
        recent = LiveDataUtil.switchMap(month, m ->
                repository.observeRecent(userId(), m, RECENT_COUNT));
        comparison = LiveDataUtil.switchMap(month, this::compareWithPrevious);
        previousTrend = LiveDataUtil.switchMap(month, m -> LiveDataUtil.map(
                repository.observeDailyTotals(userId(), m.previous()),
                rows -> TrendBuilder.build(rows, m.previous().daysInMonth())));
        previousCategoryTotals = LiveDataUtil.switchMap(month, m -> {
            MonthPeriod before = m.previous();
            return repository.observeExpenseByCategory(userId(), before.startMillis(),
                    before.endOfDay(comparedDay(m)));
        });
    }

    /**
     * Spending in {@code m} against the month before. The current month is not over yet, so it is
     * compared with the same number of days; a future month is not compared at all.
     */
    private LiveData<SpendingComparison> compareWithPrevious(MonthPeriod m) {
        MonthPeriod now = MonthPeriod.current();
        if (m.startMillis() > now.startMillis()) {
            return new MutableLiveData<>(SpendingComparison.none());
        }
        MonthPeriod before = m.previous();
        int day = m.equals(now) ? Calendar.getInstance().get(Calendar.DAY_OF_MONTH) : 31;
        return LiveDataUtil.combine(
                repository.observeExpenseTotal(userId(), m.startMillis(), m.endOfDay(day)),
                repository.observeExpenseTotal(
                        userId(), before.startMillis(), before.endOfDay(day)),
                SpendingComparison::of);
    }

    /** Last day compared: today in the running month, otherwise the whole month. */
    static int comparedDay(MonthPeriod m) {
        return m.equals(MonthPeriod.current())
                ? Calendar.getInstance().get(Calendar.DAY_OF_MONTH) : 31;
    }

    private static long reportEnd(MonthPeriod month) {
        return month.equals(MonthPeriod.current())
                ? month.endOfDay(comparedDay(month)) : month.endMillis();
    }

    private LiveData<List<TransactionWithCategory>> entries;
    private LiveData<List<TransactionWithCategory>> lastTwoWeeks;

    /** Every entry of the shown month. */
    public LiveData<List<TransactionWithCategory>> getMonthEntries() {
        if (entries == null) {
            entries = LiveDataUtil.switchMap(month, m ->
                    repository.observeBetween(userId(), m.startMillis(), m.endMillis()));
        }
        return entries;
    }

    public LiveData<List<DayTotal>> getPreviousTrend() {
        return previousTrend;
    }

    public LiveData<List<CategoryTotal>> getPreviousCategoryTotals() {
        return previousCategoryTotals;
    }

    public LiveData<MonthPeriod> getMonth() {
        return month;
    }

    public void setMonth(MonthPeriod newMonth) {
        app.getMonthSelection().select(newMonth);
    }

    public LiveData<PeriodTotals> getTotals() {
        return totals;
    }

    public LiveData<PeriodTotals> getReportTotals() {
        return reportTotals;
    }

    public LiveData<List<CategoryTotal>> getCategoryTotals() {
        return categoryTotals;
    }

    public LiveData<List<CategoryTotal>> getReportCategoryTotals() {
        return reportCategoryTotals;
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

    public LiveData<SpendingComparison> getComparison() {
        return comparison;
    }

    /** How many limits the last copy added. */
    public LiveData<Event<Integer>> getLimitsCopied() {
        return limitsCopied;
    }

    /** How many transactions the last export wrote, or {@link #EXPORT_FAILED}. */
    public LiveData<Event<Integer>> getExported() {
        return exported;
    }

    /** Fills in last month's limits for categories that have none in the selected month. */
    public void copyPreviousLimits() {
        MonthPeriod selected = month.getValue();
        long user = userId();
        background(() -> limitsCopied.postValue(
                new Event<>(repository.copyPreviousLimits(user, selected))));
    }

    /** Writes transactions to the file the user chose; a null month means all of them. */
    public void export(Uri file, @Nullable MonthPeriod exportMonth) {
        long user = userId();
        app.getIoExecutor().execute(() -> {
            int count = EXPORT_FAILED;
            // "wt" also empties a file that is being replaced.
            try (OutputStream out = app.getContentResolver().openOutputStream(file, "wt")) {
                List<TransactionExport> rows = repository.exportRows(user, exportMonth);
                out.write(CsvWriter.write(rows).getBytes(StandardCharsets.UTF_8));
                count = rows.size();
            } catch (IOException | RuntimeException e) {
                Log.e(TAG, "Export failed", e);
            }
            exported.postValue(new Event<>(count));
        });
    }

    public void setBudgetLimit(long categoryId, double limit) {
        MonthPeriod selected = month.getValue();
        long user = userId();
        background(() -> repository.setBudgetLimit(user, categoryId, selected, limit));
    }
}

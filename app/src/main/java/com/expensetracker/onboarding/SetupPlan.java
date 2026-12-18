package com.expensetracker.onboarding;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The answers from the setup flow and the starting budget they produce. Pure Java so the split of
 * income across categories can be unit tested without Android.
 */
public final class SetupPlan {

    /** Main goals offered on step 1; the key is what is stored. */
    public static final String GOAL_TRACK = "track";
    public static final String GOAL_BUDGET = "budget";
    public static final String GOAL_SAVE = "save";
    public static final String GOAL_DEBT = "debt";

    /** Pay schedules offered on step 2. */
    public static final String PAY_MONTHLY = "monthly";
    public static final String PAY_WEEKLY = "weekly";
    public static final String PAY_IRREGULAR = "irregular";

    /** Limits are rounded down to this step so they look like a person chose them. */
    static final double STEP = 10;

    private String mainGoal = GOAL_BUDGET;
    private String paySchedule = PAY_MONTHLY;
    private double monthlyIncome;
    private double monthlySavings;
    private String savingsName = "";
    private final List<String> areas = new ArrayList<>();

    public String getMainGoal() {
        return mainGoal;
    }

    public void setMainGoal(String mainGoal) {
        this.mainGoal = mainGoal;
    }

    public String getPaySchedule() {
        return paySchedule;
    }

    public void setPaySchedule(String paySchedule) {
        this.paySchedule = paySchedule;
    }

    public double getMonthlyIncome() {
        return monthlyIncome;
    }

    public void setMonthlyIncome(double monthlyIncome) {
        this.monthlyIncome = Math.max(0, monthlyIncome);
    }

    public double getMonthlySavings() {
        return monthlySavings;
    }

    public void setMonthlySavings(double monthlySavings) {
        this.monthlySavings = Math.max(0, monthlySavings);
    }

    public String getSavingsName() {
        return savingsName;
    }

    public void setSavingsName(String savingsName) {
        this.savingsName = savingsName == null ? "" : savingsName.trim();
    }

    public List<String> getAreas() {
        return areas;
    }

    /** How much of the income is left to split across spending categories. */
    public double spendingPool() {
        return Math.max(0, monthlyIncome - monthlySavings);
    }

    /**
     * Splits {@link #spendingPool()} across the chosen areas by how much of a typical budget each one
     * takes. Nothing is allocated without an income. The result never adds up to more than the pool.
     */
    public Map<String, Double> limits() {
        Map<String, Double> out = new LinkedHashMap<>();
        double pool = spendingPool();
        if (pool <= 0 || areas.isEmpty()) {
            return out;
        }
        double totalWeight = 0;
        for (String area : areas) {
            totalWeight += weight(area);
        }
        for (String area : areas) {
            double share = pool * weight(area) / totalWeight;
            double limit = Math.floor(share / STEP) * STEP;
            if (limit > 0) {
                out.put(area, limit);
            }
        }
        return out;
    }

    /** Sum of {@link #limits()}. */
    public double totalBudget() {
        double total = 0;
        for (double limit : limits().values()) {
            total += limit;
        }
        return total;
    }

    static double weight(String area) {
        switch (area.toLowerCase(Locale.ROOT)) {
            case "rent":
                return 30;
            case "food":
                return 25;
            case "transport":
                return 10;
            case "education":
                return 10;
            case "utilities":
                return 8;
            case "health":
                return 6;
            case "coffee & fun":
                return 6;
            default:
                return 5;
        }
    }
}

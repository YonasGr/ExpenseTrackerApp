package com.expensetracker.ui;

/** Axis maths for the custom charts. */
public final class ChartScale {

    private ChartScale() {
    }

    /**
     * The smallest "round" number (1, 2, 5 or 10 times a power of ten) that is at least
     * {@code max}, so axis labels read 0, 250, 500 ... rather than 0, 237, 474. Returns 1 when
     * there is nothing to plot.
     */
    public static double niceMax(double max) {
        if (max <= 0 || Double.isNaN(max) || Double.isInfinite(max)) {
            return 1;
        }
        double magnitude = Math.pow(10, Math.floor(Math.log10(max)));
        double normalized = max / magnitude;
        double step;
        if (normalized <= 1) {
            step = 1;
        } else if (normalized <= 2) {
            step = 2;
        } else if (normalized <= 5) {
            step = 5;
        } else {
            step = 10;
        }
        return step * magnitude;
    }
}

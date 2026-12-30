package com.expensetracker.reports;

import android.content.ClipData;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.core.content.FileProvider;
import androidx.lifecycle.ViewModelProvider;

import com.expensetracker.ExpensetrackerApp;
import com.expensetracker.R;
import com.expensetracker.budget.Pace;
import com.expensetracker.data.model.BudgetWithSpent;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.EdgeToEdgeHelper;
import com.expensetracker.ui.Feedback;
import com.expensetracker.ui.MonthPeriod;
import com.expensetracker.ui.QuietDays;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Set;

/** The month as a picture to send to a friend. It never contains an amount. */
public class ShareActivity extends BaseActivity {
    private List<DayTotal> trend = new ArrayList<>();
    private List<BudgetWithSpent> budgets = new ArrayList<>();
    private SummaryViewModel viewModel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_share);
        setTitle(R.string.ex_share_title);
        EdgeToEdgeHelper.applyRootInsets(findViewById(R.id.share_root));
        useLightStatusIcons();
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_send).setOnClickListener(v -> send());
        viewModel = new ViewModelProvider(this).get(SummaryViewModel.class);
        viewModel.getTrend().observe(this, list -> {
            trend = list;
            show();
        });
        viewModel.getBudgets().observe(this, list -> {
            budgets = list;
            show();
        });
    }

    private void show() {
        if (trend.isEmpty()) {
            return;
        }
        MonthPeriod month = viewModel.getMonth().getValue();
        MonthPeriod current = MonthPeriod.current();
        int days = month.daysInMonth();
        int today = month.equals(current) ? Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
                : month.startMillis() < current.startMillis() ? days : 0;
        long userId = ExpensetrackerApp.from(this).getSessionManager().getUserId();
        Set<String> confirmed = QuietDays.load(this, userId);
        double max = 0;
        for (DayTotal day : trend) {
            max = Math.max(max, day.expense);
        }
        GridLayout grid = findViewById(R.id.grid_month);
        grid.removeAllViews();
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(month.startMillis());
        int offset = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7; // weeks start on Monday
        float density = getResources().getDisplayMetrics().density;
        int quiet = 0;
        int logged = 0;
        for (int i = 0; i < offset + days; i++) {
            int color = 0;
            int day = i - offset;
            if (day >= 0) {
                double spent = day < trend.size() ? trend.get(day).expense : 0;
                boolean none = spent == 0 && confirmed.contains(QuietDays.key(c.getTimeInMillis()));
                quiet += none ? 1 : 0;
                logged += spent > 0 ? 1 : 0;
                color = none ? getColor(R.color.lime)
                        : spent == 0 ? 0xFFEDF1EF
                        : spent < max / 3 ? 0xFFCFE5D8
                        : spent < max * 2 / 3 ? 0xFF8FBFA6 : 0xFF3F8567;
                c.add(Calendar.DAY_OF_MONTH, 1);
            }
            View cell = new View(this);
            GradientDrawable shape = new GradientDrawable();
            shape.setColor(color);
            shape.setCornerRadius(8 * density);
            cell.setBackground(shape);
            GridLayout.LayoutParams params = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED),
                    GridLayout.spec(GridLayout.UNDEFINED, 1f));
            params.width = 0;
            params.height = Math.round(32 * density);
            int gap = Math.round(3 * density);
            params.setMargins(gap, gap, gap, gap);
            grid.addView(cell, params);
        }
        grid.setContentDescription(getString(R.string.ex_quiet_grid, quiet));

        set(R.id.tv_share_kicker, getString(R.string.ex_share_kicker, month.monthName()));
        set(R.id.tv_share_headline, quiet > 0
                ? getResources().getQuantityString(R.plurals.ex_share_quiet, quiet, quiet)
                : getString(R.string.ex_share_plain));
        int limited = 0;
        int onPace = 0;
        for (BudgetWithSpent budget : budgets) {
            if (budget.limitAmount > 0) {
                limited++;
                Pace.Status status = Pace.status(budget.spent, budget.limitAmount,
                        today >= days ? 0 : today, days);
                onPace += status == Pace.Status.WITHIN || status == Pace.Status.USED_UP ? 1 : 0;
            }
        }
        com.expensetracker.budget.BudgetMath.Overall overall =
                com.expensetracker.budget.BudgetMath.overall(budgets);
        if (overall.hasBudget()) {
            set(R.id.tv_share_a, Math.round(overall.spent * 100 / overall.limit) + "%");
            set(R.id.tv_share_a_label, getString(R.string.ex_share_used, today));
            set(R.id.tv_share_b, getString(R.string.ex_share_of, onPace, limited));
            set(R.id.tv_share_b_label, getString(R.string.ex_share_pace));
        } else {
            set(R.id.tv_share_a, String.valueOf(logged));
            set(R.id.tv_share_a_label, getString(R.string.ex_share_logged));
            set(R.id.tv_share_b, "");
            set(R.id.tv_share_b_label, "");
        }
    }

    private void set(int id, CharSequence text) {
        ((TextView) findViewById(id)).setText(text);
    }

    private void send() {
        View card = findViewById(R.id.card);
        if (card.getWidth() == 0 || card.getHeight() == 0) {
            return;
        }
        Bitmap image = Bitmap.createBitmap(card.getWidth(), card.getHeight(),
                Bitmap.Config.ARGB_8888);
        card.draw(new Canvas(image));
        File folder = new File(getCacheDir(), "share");
        File file = new File(folder, "extrack-month.png");
        if (!folder.isDirectory() && !folder.mkdirs()) {
            Feedback.error(this, R.string.export_failed, this::send);
            return;
        }
        try (FileOutputStream out = new FileOutputStream(file)) {
            image.compress(Bitmap.CompressFormat.PNG, 100, out);
        } catch (IOException e) {
            Feedback.error(this, R.string.export_failed, this::send);
            return;
        }
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".share", file);
        Intent intent = new Intent(Intent.ACTION_SEND)
                .setType("image/png")
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.setClipData(ClipData.newRawUri(null, uri));
        startActivity(Intent.createChooser(intent, getString(R.string.ex_share_title)));
    }
}

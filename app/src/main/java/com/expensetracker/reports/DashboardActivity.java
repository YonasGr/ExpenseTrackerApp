package com.expensetracker.reports;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.expensetracker.R;
import com.expensetracker.ui.MoneyFormatter;

/** S4 Dashboard. In M1 it shows an empty state; live totals arrive with the data layer. */
public class DashboardActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        ((TextView) findViewById(R.id.tv_income)).setText(MoneyFormatter.format(0));
        ((TextView) findViewById(R.id.tv_expense)).setText(MoneyFormatter.format(0));
        ((TextView) findViewById(R.id.tv_balance)).setText(MoneyFormatter.format(0));
    }
}

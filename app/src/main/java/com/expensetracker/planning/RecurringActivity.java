package com.expensetracker.planning;

import android.os.Bundle;

/** Compatibility entry point that opens Plans at scheduled entries. */
public class RecurringActivity extends PlansActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        getIntent().putExtra(EXTRA_FOCUS, FOCUS_RECURRING);
        super.onCreate(savedInstanceState);
    }
}

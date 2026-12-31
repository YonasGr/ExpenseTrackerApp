package com.expensetracker.planning;

import android.os.Bundle;

/** Compatibility entry point that opens Plans at savings goals. */
public class GoalsActivity extends PlansActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        getIntent().putExtra(EXTRA_FOCUS, FOCUS_GOALS);
        super.onCreate(savedInstanceState);
    }
}

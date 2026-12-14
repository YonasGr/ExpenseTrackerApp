package com.expensetracker.ui;

import com.google.android.material.tabs.TabLayout;

/** A tab listener that only cares about selection. */
public abstract class SimpleTabListener implements TabLayout.OnTabSelectedListener {

    @Override
    public void onTabUnselected(TabLayout.Tab tab) {
    }

    @Override
    public void onTabReselected(TabLayout.Tab tab) {
    }
}

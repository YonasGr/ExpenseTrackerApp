package com.expensetracker.ui;

import android.text.TextWatcher;

/** A text watcher that only cares about the finished change. */
public abstract class SimpleTextWatcher implements TextWatcher {

    @Override
    public void beforeTextChanged(CharSequence text, int start, int count, int after) {
    }

    @Override
    public void onTextChanged(CharSequence text, int start, int before, int count) {
    }
}

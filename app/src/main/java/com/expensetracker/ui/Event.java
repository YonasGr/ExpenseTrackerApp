package com.expensetracker.ui;

import androidx.annotation.Nullable;

/**
 * Wraps a one-shot LiveData value (a result to show, a screen to close) so that a re-delivery
 * after rotation does not repeat it.
 */
public final class Event<T> {

    private final T content;
    private boolean handled;

    public Event(T content) {
        this.content = content;
    }

    /** Returns the content the first time it is asked for, and null afterwards. */
    @Nullable
    public T getContentIfNotHandled() {
        if (handled) {
            return null;
        }
        handled = true;
        return content;
    }
}

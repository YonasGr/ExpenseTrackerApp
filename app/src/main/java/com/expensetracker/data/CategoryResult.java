package com.expensetracker.data;

/** Outcome of a category change. */
public enum CategoryResult {
    OK,
    NAME_TAKEN,
    /** Default categories cannot be deleted, and "Other" cannot be renamed either. */
    DEFAULT_PROTECTED,
    NOT_FOUND,
    ERROR
}

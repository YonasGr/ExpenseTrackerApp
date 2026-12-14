package com.expensetracker.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.LayoutRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;

import com.expensetracker.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** Input dialogs that stay open, showing the error, until what was entered is valid. */
public final class InputDialog {

    /** Returns an error message to show under the field, or null when the input is acceptable. */
    public interface Validator {
        @Nullable
        String validate(String input);
    }

    public interface OnSubmit {
        void onSubmit(String input);
    }

    public interface Form {
        /** Submits the form, or shows what is wrong with it and returns false. */
        boolean trySubmit();
    }

    private InputDialog() {
    }

    public static void showText(Context context, @StringRes int title, @StringRes int hint,
            @Nullable String initial, Validator validator, OnSubmit onSubmit) {
        show(context, R.layout.dialog_text_input, title, hint, initial, validator, onSubmit);
    }

    /** Numeric variant: dot-decimal digits only, whatever the device locale. */
    public static void showAmount(Context context, @StringRes int title, @StringRes int hint,
            @Nullable String initial, Validator validator, OnSubmit onSubmit) {
        show(context, R.layout.dialog_amount_input, title, hint, initial, validator, onSubmit);
    }

    private static void show(Context context, @LayoutRes int layout, @StringRes int title,
            @StringRes int hint, @Nullable String initial, Validator validator,
            OnSubmit onSubmit) {
        View view = LayoutInflater.from(context).inflate(layout, null);
        TextInputLayout inputLayout = view.findViewById(R.id.til_input);
        TextInputEditText input = view.findViewById(R.id.et_input);
        inputLayout.setHint(context.getString(hint));
        if (initial != null) {
            input.setText(initial);
            input.setSelection(initial.length());
        }

        showForm(context, context.getString(title), view, () -> {
            String text = text(input);
            String error = validator.validate(text);
            if (error != null) {
                inputLayout.setError(error);
                return false;
            }
            onSubmit.onSubmit(text);
            return true;
        });
    }

    /** Shows any form with Save and Cancel; Save closes it only once {@code form} accepts. */
    public static void showForm(Context context, CharSequence title, View content, Form form) {
        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setView(content)
                .setPositiveButton(R.string.action_save, null)
                .setNegativeButton(R.string.action_cancel, null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    if (form.trySubmit()) {
                        dialog.dismiss();
                    }
                }));
        dialog.show();
    }

    /** The text of a field, never null. */
    public static String text(TextInputEditText field) {
        return field.getText() == null ? "" : field.getText().toString();
    }
}

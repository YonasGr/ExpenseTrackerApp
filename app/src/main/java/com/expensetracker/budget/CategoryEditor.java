package com.expensetracker.budget;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.data.entity.Category;
import com.expensetracker.ui.InputDialog;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/** The dialog for a category's name and icon, used for new and existing categories. */
final class CategoryEditor {

    interface OnSubmit {
        void onSubmit(String name, String iconKey);
    }

    private CategoryEditor() {
    }

    /** @param category the category to edit, or null to start a new one */
    static void show(Context context, @StringRes int title, @Nullable Category category,
            InputDialog.Validator nameValidator, OnSubmit onSubmit) {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_category, null);
        TextInputLayout nameLayout = view.findViewById(R.id.til_name);
        TextInputEditText name = view.findViewById(R.id.et_name);
        IconChoiceAdapter icons = new IconChoiceAdapter(category == null ? "" : category.iconKey);
        ((RecyclerView) view.findViewById(R.id.rv_icons)).setAdapter(icons);
        if (category != null) {
            name.setText(category.name);
            name.setSelection(name.length());
        }

        InputDialog.showForm(context, context.getString(title), view, () -> {
            String input = InputDialog.text(name);
            String error = nameValidator.validate(input);
            nameLayout.setError(error);
            if (error != null) {
                return false;
            }
            onSubmit.onSubmit(input, icons.getSelectedKey());
            return true;
        });
    }
}

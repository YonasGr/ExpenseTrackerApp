package com.expensetracker.budget;

import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.data.entity.Category;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.Event;
import com.expensetracker.ui.InputDialog;
import com.expensetracker.ui.SimpleTabListener;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.List;

/** S9: create, rename and delete categories (FR-4.2, FR-4.3). */
public class CategoryActivity extends BaseActivity {

    private static final int TAB_INCOME = 0;

    private CategoryViewModel viewModel;
    private List<Category> current = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_categories);
        setUpToolbar(R.string.categories_title, true);
        viewModel = new ViewModelProvider(this).get(CategoryViewModel.class);

        TabLayout tabs = findViewById(R.id.tabs);
        tabs.selectTab(tabs.getTabAt(EntryType.INCOME.equals(viewModel.getType()) ? TAB_INCOME : 1));
        tabs.addOnTabSelectedListener(new SimpleTabListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                viewModel.setType(tab.getPosition() == TAB_INCOME ? EntryType.INCOME : EntryType.EXPENSE);
            }
        });

        CategoryAdapter adapter = new CategoryAdapter(this::onCategoryClicked);
        ((RecyclerView) findViewById(R.id.rv_categories)).setAdapter(adapter);
        viewModel.getCategories().observe(this, list -> {
            current = new ArrayList<>(list);
            adapter.submitList(list);
        });
        viewModel.getOutcome().observe(this, this::onOutcome);

        findViewById(R.id.fab_add).setOnClickListener(v -> InputDialog.showText(this,
                R.string.category_new_title, R.string.category_name_hint, null,
                input -> validateName(input, 0), viewModel::add));
    }

    private void onCategoryClicked(Category category) {
        if (category.isDefault && CategoryRules.OTHER.equals(category.name)) {
            Toast.makeText(this, R.string.category_protected, Toast.LENGTH_SHORT).show();
            return;
        }
        // Default categories can be renamed but never deleted.
        CharSequence[] actions = category.isDefault
                ? new CharSequence[] {getString(R.string.action_rename)}
                : new CharSequence[] {getString(R.string.action_rename), getString(R.string.action_delete)};
        new MaterialAlertDialogBuilder(this)
                .setTitle(category.name)
                .setItems(actions, (dialog, which) -> {
                    if (which == 0) {
                        rename(category);
                    } else {
                        confirmDelete(category);
                    }
                })
                .show();
    }

    private void rename(Category category) {
        InputDialog.showText(this, R.string.category_edit_title, R.string.category_name_hint,
                category.name, input -> validateName(input, category.id),
                input -> viewModel.rename(category.id, input));
    }

    private void confirmDelete(Category category) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.category_delete_title)
                .setMessage(R.string.category_delete_message)
                .setPositiveButton(R.string.action_delete,
                        (dialog, which) -> viewModel.delete(category.id))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    /** Checks length and uniqueness against the categories on screen; null means acceptable. */
    @Nullable
    private String validateName(String input, long ignoreCategoryId) {
        switch (CategoryRules.validateName(input)) {
            case EMPTY:
                return getString(R.string.error_required);
            case TOO_LONG:
                return getString(R.string.error_category_name_long);
            default:
                break;
        }
        String name = input.trim();
        for (Category category : current) {
            if (category.id != ignoreCategoryId && category.name.equalsIgnoreCase(name)) {
                return getString(R.string.error_category_name_taken);
            }
        }
        return null;
    }

    private void onOutcome(Event<CategoryViewModel.Outcome> event) {
        CategoryViewModel.Outcome outcome = event == null ? null : event.getContentIfNotHandled();
        if (outcome == null) {
            return;
        }
        int message;
        switch (outcome.result) {
            case OK:
                if (outcome.action != CategoryViewModel.Action.DELETE) {
                    return;
                }
                message = R.string.category_deleted;
                break;
            case NAME_TAKEN:
                message = R.string.error_category_name_taken;
                break;
            case DEFAULT_PROTECTED:
                message = R.string.category_protected;
                break;
            default:
                message = R.string.error_generic;
                break;
        }
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}

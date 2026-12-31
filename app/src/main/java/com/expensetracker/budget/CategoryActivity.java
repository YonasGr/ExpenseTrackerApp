package com.expensetracker.budget;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.data.entity.Category;
import com.expensetracker.data.CategoryFamilies;
import com.expensetracker.data.model.CategoryUsage;
import com.expensetracker.data.model.EntryType;
import com.expensetracker.transaction.TransactionListActivity;
import com.expensetracker.ui.BaseActivity;
import com.expensetracker.ui.Event;
import com.expensetracker.ui.SimpleTabListener;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** S9: create, edit, merge and delete categories (FR-4.2, FR-4.3, FR-4.9 to FR-4.11). */
public class CategoryActivity extends BaseActivity {

    /** Open the screen with the "new category" editor already showing. */
    public static final String EXTRA_ADD = "add_category";
    private static final int TAB_INCOME = 0;

    private CategoryViewModel viewModel;
    private List<CategoryUsage> current = new ArrayList<>();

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

        CategoryFamilyAdapter adapter = new CategoryFamilyAdapter(this::onCategoryClicked);
        RecyclerView categories = findViewById(R.id.rv_categories);
        View searchEmpty = findViewById(R.id.tv_category_search_empty);
        TextInputEditText search = findViewById(R.id.et_category_search);
        categories.setAdapter(adapter);
        viewModel.getCategories().observe(this, list -> {
            current = new ArrayList<>(list);
            showGroups(adapter, categories, searchEmpty, search.getText());
        });
        viewModel.getOutcome().observe(this, this::onOutcome);

        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                showGroups(adapter, categories, searchEmpty, text);
            }
        });

        findViewById(R.id.fab_add).setOnClickListener(v -> CategoryEditor.show(this,
                R.string.category_new_title, null,
                input -> validateName(input, 0), viewModel::add));
        if (savedInstanceState == null && getIntent().getBooleanExtra(EXTRA_ADD, false)) {
            findViewById(R.id.fab_add).performClick();
        }
    }

    private void showGroups(CategoryFamilyAdapter adapter, RecyclerView list, View empty,
            CharSequence query) {
        String filter = query == null ? "" : query.toString().trim().toLowerCase(Locale.ROOT);
        List<CategoryFamilyAdapter.Group> groups = group(current, filter);
        adapter.setSearchActive(!filter.isEmpty());
        adapter.submitGroups(groups);
        boolean noResults = !filter.isEmpty() && groups.isEmpty();
        list.setVisibility(noResults ? View.GONE : View.VISIBLE);
        empty.setVisibility(noResults ? View.VISIBLE : View.GONE);
    }

    private List<CategoryFamilyAdapter.Group> group(List<CategoryUsage> categories, String filter) {
        String[][] families = EntryType.INCOME.equals(viewModel.getType())
                ? CategoryFamilies.INCOME : CategoryFamilies.EXPENSE;
        Map<String, List<CategoryUsage>> members = new LinkedHashMap<>();
        Map<String, String> icons = new LinkedHashMap<>();
        for (String[] family : families) {
            members.put(family[0], new ArrayList<>());
            icons.put(family[0], family[1]);
        }
        for (CategoryUsage category : categories) {
            String family = CategoryFamilies.familyOf(viewModel.getType(), category.category.name);
            if (filter.isEmpty() || family.toLowerCase(Locale.ROOT).contains(filter)
                    || category.category.name.toLowerCase(Locale.ROOT).contains(filter)) {
                members.computeIfAbsent(family, ignored -> new ArrayList<>()).add(category);
                icons.putIfAbsent(family, category.category.iconKey);
            }
        }
        List<CategoryFamilyAdapter.Group> result = new ArrayList<>();
        for (Map.Entry<String, List<CategoryUsage>> entry : members.entrySet()) {
            if (!entry.getValue().isEmpty()) {
                result.add(new CategoryFamilyAdapter.Group(entry.getKey(),
                        icons.get(entry.getKey()), entry.getValue()));
            }
        }
        return result;
    }

    /** Offers what can be done with this category; "Other" and unused ones allow less. */
    private void onCategoryClicked(CategoryUsage item) {
        Category category = item.category;
        boolean isOther = category.isDefault && CategoryRules.OTHER.equals(category.name);
        List<CharSequence> labels = new ArrayList<>();
        List<Runnable> actions = new ArrayList<>();
        if (item.entryCount > 0) {
            labels.add(getString(R.string.category_view_entries));
            actions.add(() -> TransactionListActivity.openCategory(this, category));
        }
        if (!isOther) {
            labels.add(getString(R.string.category_edit));
            actions.add(() -> edit(category));
        }
        if (item.entryCount > 0) {
            labels.add(getString(R.string.category_move));
            actions.add(() -> chooseMoveTarget(item));
        }
        if (!category.isDefault) {
            labels.add(getString(R.string.action_delete));
            actions.add(() -> confirmDelete(category));
        }
        if (actions.isEmpty()) {
            com.expensetracker.ui.Notice.post(this, R.string.category_protected);
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(category.name)
                .setItems(labels.toArray(new CharSequence[0]),
                        (dialog, which) -> actions.get(which).run())
                .show();
    }

    private void edit(Category category) {
        CategoryEditor.show(this, R.string.category_edit_title, category,
                input -> validateName(input, category.id),
                (name, icon) -> viewModel.edit(category.id, name, icon));
    }

    private void chooseMoveTarget(CategoryUsage from) {
        List<Category> targets = new ArrayList<>();
        List<CharSequence> names = new ArrayList<>();
        for (CategoryUsage item : current) {
            if (item.category.id != from.category.id) {
                targets.add(item.category);
                names.add(item.category.name);
            }
        }
        View content = LayoutInflater.from(this).inflate(R.layout.dialog_category_move, null);
        content.<android.widget.TextView>findViewById(R.id.tv_move_context).setText(
                getResources().getQuantityString(R.plurals.category_move_picker_context,
                        from.entryCount, from.entryCount, from.category.name));
        MaterialAutoCompleteTextView selector = content.findViewById(R.id.actv_move_target);
        TextInputLayout selectorLayout = content.findViewById(R.id.til_move_target);
        android.widget.ArrayAdapter<CharSequence> adapter = new android.widget.ArrayAdapter<>(this,
                R.layout.item_spinner_dropdown, names);
        selector.setAdapter(adapter);
        selector.setThreshold(0);
        selector.setOnClickListener(v -> selector.showDropDown());
        Category[] selected = new Category[1];
        selector.setOnItemClickListener((parent, row, position, id) -> {
            selected[0] = targets.get(position);
            selectorLayout.setError(null);
        });
        android.text.TextWatcher watcher = new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
                selected[0] = null;
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                if (selected[0] == null) {
                    selectorLayout.setError(text.length() == 0
                            ? null : getString(R.string.category_move_choose_result));
                }
            }
        };
        selector.addTextChangedListener(watcher);
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.category_move_title, from.category.name))
                .setView(content)
                .setPositiveButton(R.string.action_move, null)
                .setNegativeButton(R.string.action_cancel, null);
        androidx.appcompat.app.AlertDialog dialog = builder.create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
                    .setOnClickListener(v -> {
                        if (selected[0] == null) {
                            selectorLayout.setError(getString(R.string.category_move_choose_result));
                            return;
                        }
                        dialog.dismiss();
                        confirmMove(from, selected[0]);
                    });
        });
        dialog.show();
    }

    private void confirmMove(CategoryUsage from, Category to) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.category_move_confirm_title)
                .setMessage(getResources().getQuantityString(R.plurals.category_move_message,
                        from.entryCount, from.entryCount, from.category.name, to.name))
                .setPositiveButton(R.string.action_move,
                        (dialog, which) -> viewModel.moveEntries(from.category.id, to.id))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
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
        for (CategoryUsage item : current) {
            if (item.category.id != ignoreCategoryId
                    && item.category.name.equalsIgnoreCase(name)) {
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
                if (outcome.action == CategoryViewModel.Action.DELETE) {
                    message = R.string.category_deleted;
                } else if (outcome.action == CategoryViewModel.Action.MOVE) {
                    message = R.string.category_moved;
                } else {
                    return;
                }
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
        com.expensetracker.ui.Notice.post(this, message);
    }
}

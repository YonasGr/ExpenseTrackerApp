package com.expensetracker.onboarding;

import android.os.Bundle;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.expensetracker.R;
import com.expensetracker.ui.Navigator;
import com.google.android.material.button.MaterialButton;

/**
 * Three short welcome pages shown once, before the first sign-in: your balance at a glance, quick
 * entry, and budget warnings. Pages swap in place with a quick fade; Skip goes straight to sign-in.
 */
public class OnboardingActivity extends AppCompatActivity {

    private static final String STATE_PAGE = "page";
    private static final int PAGES = 3;

    private final View[] pages = new View[PAGES];
    private final View[] dots = new View[PAGES];
    private MaterialButton next;
    private View back;
    private int page;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);
        int[] pageIds = {R.id.page_1, R.id.page_2, R.id.page_3};
        int[] dotIds = {R.id.dot_1, R.id.dot_2, R.id.dot_3};
        for (int i = 0; i < PAGES; i++) {
            pages[i] = findViewById(pageIds[i]);
            dots[i] = findViewById(dotIds[i]);
        }
        next = findViewById(R.id.btn_next);
        back = findViewById(R.id.btn_back);
        page = savedInstanceState == null ? 0 : savedInstanceState.getInt(STATE_PAGE);

        next.setOnClickListener(v -> {
            if (page == PAGES - 1) {
                finishWelcome();
            } else {
                show(page + 1, true);
            }
        });
        back.setOnClickListener(v -> show(page - 1, true));
        findViewById(R.id.btn_skip).setOnClickListener(v -> finishWelcome());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (page > 0) {
                    show(page - 1, true);
                } else {
                    finish();
                }
            }
        });
        show(page, false);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_PAGE, page);
    }

    private void show(int target, boolean animate) {
        View leaving = pages[page];
        View entering = pages[target];
        page = target;
        for (int i = 0; i < PAGES; i++) {
            if (pages[i] != entering && pages[i] != leaving) {
                pages[i].setVisibility(View.GONE);
            }
        }
        if (animate && leaving != entering) {
            leaving.animate().alpha(0f).setDuration(120).withEndAction(() -> {
                leaving.setVisibility(View.GONE);
                leaving.setAlpha(1f);
                entering.setAlpha(0f);
                entering.setVisibility(View.VISIBLE);
                entering.animate().alpha(1f).setDuration(160).start();
            }).start();
        } else {
            leaving.setVisibility(leaving == entering ? View.VISIBLE : View.GONE);
            entering.setVisibility(View.VISIBLE);
        }
        for (int i = 0; i < PAGES; i++) {
            dots[i].setBackgroundResource(i == page ? R.drawable.bg_dot_active : R.drawable.bg_dot);
            dots[i].getLayoutParams().width = (int) (getResources().getDisplayMetrics().density
                    * (i == page ? 24 : 8));
            dots[i].requestLayout();
        }
        back.setVisibility(page == 0 ? View.INVISIBLE : View.VISIBLE);
        next.setText(page == PAGES - 1 ? R.string.welcome_cta_setup : R.string.action_continue);
    }

    private void finishWelcome() {
        new SetupPrefs(this).markWelcomeSeen();
        Navigator.openLogin(this);
    }
}

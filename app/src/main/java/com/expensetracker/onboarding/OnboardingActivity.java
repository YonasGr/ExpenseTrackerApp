package com.expensetracker.onboarding;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ScrollView;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.expensetracker.R;
import com.expensetracker.ui.Navigator;
import com.google.android.material.button.MaterialButton;

/**
 * Three short welcome pages shown once, before the first sign-in: your balance at a glance, quick
 * entry, and budget warnings. Pages use brief directional transitions; Skip opens sign-in directly.
 */
public class OnboardingActivity extends AppCompatActivity {

    private static final String STATE_PAGE = "page";
    private static final int PAGES = 3;

    private final View[] pages = new View[PAGES];
    private final View[] dots = new View[PAGES];
    private final View[] artwork = new View[PAGES];
    private MaterialButton next;
    private View back;
    private View brandMark;
    private ScrollView scrollContent;
    private int page;
    private int transitionGeneration;
    private AnimatorSet pageTransition;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);
        findViewById(R.id.sample_chip_food).setSelected(true);
        int[] pageIds = {R.id.page_1, R.id.page_2, R.id.page_3};
        int[] dotIds = {R.id.dot_1, R.id.dot_2, R.id.dot_3};
        int[] artworkIds = {R.id.art_page_1, R.id.art_page_2, R.id.art_page_3};
        for (int i = 0; i < PAGES; i++) {
            pages[i] = findViewById(pageIds[i]);
            dots[i] = findViewById(dotIds[i]);
            artwork[i] = findViewById(artworkIds[i]);
        }
        brandMark = findViewById(R.id.iv_brand_mark);
        scrollContent = findViewById(R.id.scroll_content);
        next = findViewById(R.id.btn_next);
        back = findViewById(R.id.btn_back);
        page = savedInstanceState == null ? 0
                : Math.max(0, Math.min(PAGES - 1, savedInstanceState.getInt(STATE_PAGE)));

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
        animateWelcomeEntrance();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_PAGE, page);
    }

    private void show(int target, boolean animate) {
        if (target < 0 || target >= PAGES) {
            return;
        }
        int previous = page;
        boolean samePage = target == previous;
        if (!samePage) {
            scrollContent.scrollTo(0, 0);
        }
        View leaving = pages[previous];
        View entering = pages[target];
        page = target;
        int generation = ++transitionGeneration;
        if (pageTransition != null) {
            pageTransition.cancel();
            pageTransition = null;
        }
        for (int i = 0; i < PAGES; i++) {
            if (pages[i] != entering && pages[i] != leaving) {
                pages[i].setVisibility(View.GONE);
                pages[i].setAlpha(1f);
                pages[i].setTranslationX(0f);
            }
        }
        boolean shouldAnimate = animate && !samePage && animationsEnabled();
        if (!shouldAnimate) {
            for (int i = 0; i < PAGES; i++) {
                pages[i].setAlpha(1f);
                pages[i].setTranslationX(0f);
                pages[i].setVisibility(i == target ? View.VISIBLE : View.GONE);
            }
        } else {
            float offset = getResources().getDisplayMetrics().density * 20f;
            float direction = target > previous ? 1f : -1f;
            entering.setAlpha(0f);
            entering.setTranslationX(offset * direction);
            entering.setVisibility(View.VISIBLE);
            artwork[target].setAlpha(0f);
            artwork[target].setTranslationY(12f * getResources().getDisplayMetrics().density);
            artwork[target].setScaleX(0.94f);
            artwork[target].setScaleY(0.94f);

            ObjectAnimator exitAlpha = ObjectAnimator.ofFloat(leaving, View.ALPHA, 1f, 0f);
            ObjectAnimator exitSlide = ObjectAnimator.ofFloat(
                    leaving, View.TRANSLATION_X, 0f, -offset * direction);
            exitAlpha.setDuration(180);
            exitSlide.setDuration(180);

            ObjectAnimator enterAlpha = ObjectAnimator.ofFloat(entering, View.ALPHA, 0f, 1f);
            ObjectAnimator enterSlide = ObjectAnimator.ofFloat(
                    entering, View.TRANSLATION_X, offset * direction, 0f);
            enterAlpha.setDuration(260);
            enterSlide.setDuration(260);

            ObjectAnimator artAlpha = ObjectAnimator.ofFloat(artwork[target], View.ALPHA, 0f, 1f);
            ObjectAnimator artSlide = ObjectAnimator.ofFloat(
                    artwork[target], View.TRANSLATION_Y,
                    12f * getResources().getDisplayMetrics().density, 0f);
            ObjectAnimator artScaleX = ObjectAnimator.ofFloat(
                    artwork[target], View.SCALE_X, 0.94f, 1f);
            ObjectAnimator artScaleY = ObjectAnimator.ofFloat(
                    artwork[target], View.SCALE_Y, 0.94f, 1f);
            artAlpha.setStartDelay(70);
            artSlide.setStartDelay(70);
            artScaleX.setStartDelay(70);
            artScaleY.setStartDelay(70);
            artAlpha.setDuration(300);
            artSlide.setDuration(300);
            artScaleX.setDuration(300);
            artScaleY.setDuration(300);

            AnimatorSet transition = new AnimatorSet();
            transition.playTogether(exitAlpha, exitSlide, enterAlpha, enterSlide,
                    artAlpha, artSlide, artScaleX, artScaleY);
            transition.setInterpolator(new DecelerateInterpolator());
            transition.addListener(new AnimatorListenerAdapter() {
                private boolean cancelled;

                @Override
                public void onAnimationCancel(Animator animation) {
                    cancelled = true;
                }

                @Override
                public void onAnimationEnd(Animator animation) {
                    if (cancelled || generation != transitionGeneration) {
                        return;
                    }
                    leaving.setVisibility(View.GONE);
                    leaving.setAlpha(1f);
                    leaving.setTranslationX(0f);
                    entering.setAlpha(1f);
                    entering.setTranslationX(0f);
                    artwork[target].setAlpha(1f);
                    artwork[target].setTranslationY(0f);
                    artwork[target].setScaleX(1f);
                    artwork[target].setScaleY(1f);
                    pageTransition = null;
                }
            });
            pageTransition = transition;
            transition.start();
        }
        for (int i = 0; i < PAGES; i++) {
            dots[i].setBackgroundResource(i == page ? R.drawable.bg_dot_active : R.drawable.bg_dot);
            float scale = i == page ? 1.5f : 0.5f;
            if (shouldAnimate) {
                dots[i].animate().scaleX(scale).alpha(i == page ? 1f : 0.68f)
                        .setDuration(220).start();
            } else {
                dots[i].setScaleX(scale);
                dots[i].setAlpha(i == page ? 1f : 0.68f);
            }
        }
        back.setVisibility(page == 0 ? View.INVISIBLE : View.VISIBLE);
        next.setText(page == PAGES - 1 ? R.string.welcome_cta_setup : R.string.action_continue);
    }

    private void animateWelcomeEntrance() {
        if (!animationsEnabled()) {
            brandMark.setAlpha(1f);
            brandMark.setScaleX(1f);
            brandMark.setScaleY(1f);
            artwork[page].setAlpha(1f);
            return;
        }
        brandMark.setAlpha(0f);
        brandMark.setScaleX(0.78f);
        brandMark.setScaleY(0.78f);
        artwork[page].setAlpha(0f);
        artwork[page].setTranslationY(14f * getResources().getDisplayMetrics().density);
        artwork[page].setScaleX(0.92f);
        artwork[page].setScaleY(0.92f);

        ObjectAnimator markAlpha = ObjectAnimator.ofFloat(brandMark, View.ALPHA, 0f, 1f);
        ObjectAnimator markX = ObjectAnimator.ofFloat(brandMark, View.SCALE_X, 0.78f, 1f);
        ObjectAnimator markY = ObjectAnimator.ofFloat(brandMark, View.SCALE_Y, 0.78f, 1f);
        markAlpha.setDuration(280);
        markX.setDuration(420);
        markY.setDuration(420);
        markX.setInterpolator(new OvershootInterpolator(1.1f));
        markY.setInterpolator(new OvershootInterpolator(1.1f));

        ObjectAnimator artAlpha = ObjectAnimator.ofFloat(artwork[page], View.ALPHA, 0f, 1f);
        ObjectAnimator artY = ObjectAnimator.ofFloat(artwork[page], View.TRANSLATION_Y,
                14f * getResources().getDisplayMetrics().density, 0f);
        ObjectAnimator artX = ObjectAnimator.ofFloat(artwork[page], View.SCALE_X, 0.92f, 1f);
        ObjectAnimator artScaleY = ObjectAnimator.ofFloat(artwork[page], View.SCALE_Y, 0.92f, 1f);
        artAlpha.setStartDelay(100);
        artY.setStartDelay(100);
        artX.setStartDelay(100);
        artScaleY.setStartDelay(100);
        artAlpha.setDuration(420);
        artY.setDuration(420);
        artX.setDuration(420);
        artScaleY.setDuration(420);

        AnimatorSet entrance = new AnimatorSet();
        entrance.playTogether(markAlpha, markX, markY, artAlpha, artY, artX, artScaleY);
        entrance.setInterpolator(new DecelerateInterpolator());
        entrance.start();
    }

    private boolean animationsEnabled() {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled();
    }

    private void finishWelcome() {
        new SetupPrefs(this).markWelcomeSeen();
        Navigator.openLogin(this);
    }
}

package com.expensetracker.onboarding;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.os.Bundle;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.motion.widget.MotionLayout;
import androidx.viewpager2.widget.ViewPager2;

import com.expensetracker.R;
import com.expensetracker.ui.EdgeToEdgeHelper;
import com.expensetracker.ui.Motion;
import com.expensetracker.ui.Navigator;
import com.google.android.material.button.MaterialButton;

/**
 * Three interactive welcome pages powered by ViewPager2 + scroll-linked MotionLayout header
 * choreography, animated page indicators, and stateful CTA transitions.
 */
public class OnboardingActivity extends AppCompatActivity {

    private static final String STATE_PAGE = "page";
    private static final int PAGES = 3;

    private final View[] dots = new View[PAGES];
    private MotionLayout motionHeader;
    private ViewPager2 pager;
    private MaterialButton next;
    private View back;
    private View brandMark;
    private int currentPage;
    private AnimatorSet entranceSet;
    private final OnboardingMotion pageMotion = new OnboardingMotion();

    private final ViewPager2.OnPageChangeCallback pageCallback =
            new ViewPager2.OnPageChangeCallback() {
                @Override
                public void onPageScrolled(int position, float positionOffset,
                        int positionOffsetPixels) {
                    float total = (position + positionOffset) / (float) (PAGES - 1);
                    if (motionHeader != null) {
                        motionHeader.setProgress(Math.max(0f, Math.min(1f, total)));
                    }
                    updateDotsContinuous(position, positionOffset);
                }

                @Override
                public void onPageSelected(int position) {
                    currentPage = position;
                    updateControls(position);
                    pager.post(() -> playPage(position));
                }
            };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdgeHelper.enable(this);
        setContentView(R.layout.activity_onboarding);
        EdgeToEdgeHelper.applyRootInsets(findViewById(android.R.id.content));

        motionHeader = findViewById(R.id.motion_onboarding_header);
        pager = findViewById(R.id.pager_onboarding);
        brandMark = findViewById(R.id.iv_brand_mark);
        next = findViewById(R.id.btn_next);
        back = findViewById(R.id.btn_back);

        int[] dotIds = {R.id.dot_1, R.id.dot_2, R.id.dot_3};
        for (int i = 0; i < PAGES; i++) {
            dots[i] = findViewById(dotIds[i]);
        }

        currentPage = savedInstanceState == null ? 0
                : Math.max(0, Math.min(PAGES - 1, savedInstanceState.getInt(STATE_PAGE)));

        pager.setAdapter(new OnboardingPagerAdapter());
        pager.setOffscreenPageLimit(1);
        pager.setPageTransformer(new ParallaxPageTransformer());
        pager.registerOnPageChangeCallback(pageCallback);
        pager.setCurrentItem(currentPage, false);

        Motion.attachTactilePress(next);
        next.setOnClickListener(v -> {
            Motion.tapHaptic(v);
            if (currentPage == PAGES - 1) {
                Motion.confirmHaptic(v);
                finishWelcome();
            } else {
                pager.setCurrentItem(currentPage + 1, Motion.enabled());
            }
        });

        back.setOnClickListener(v -> {
            Motion.tapHaptic(v);
            if (currentPage > 0) {
                pager.setCurrentItem(currentPage - 1, Motion.enabled());
            }
        });

        findViewById(R.id.btn_skip).setOnClickListener(v -> {
            Motion.tapHaptic(v);
            finishWelcome();
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (currentPage > 0) {
                    pager.setCurrentItem(currentPage - 1, Motion.enabled());
                } else {
                    finish();
                }
            }
        });

        updateDotsContinuous(currentPage, 0f);
        updateControls(currentPage);
        if (motionHeader != null) {
            motionHeader.setProgress(currentPage / (float) (PAGES - 1));
        }
        animateWelcomeEntrance();
        pager.postDelayed(() -> playPage(currentPage), 100); // after the first layout
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_PAGE, currentPage);
    }

    @Override
    protected void onDestroy() {
        pageMotion.stop();
        if (pager != null) {
            pager.unregisterOnPageChangeCallback(pageCallback);
        }
        if (entranceSet != null) {
            entranceSet.cancel();
            entranceSet = null;
        }
        super.onDestroy();
    }

    private void playPage(int position) {
        int[] pages = {R.id.page_1, R.id.page_2, R.id.page_3};
        int[] art = {R.id.art_page_1, R.id.art_page_2, R.id.art_page_3};
        View page = pager.findViewById(pages[position]);
        if (page != null && position == currentPage) {
            pageMotion.play(page, page.findViewById(art[position]));
        }
    }

    private void updateDotsContinuous(int position, float offset) {
        for (int i = 0; i < PAGES; i++) {
            float weight = Math.max(0f, 1f - Math.abs((position + offset) - i));
            float scaleX = 0.5f + weight;
            float alpha = 0.55f + (0.45f * weight);
            dots[i].setBackgroundResource(weight >= 0.5f
                    ? R.drawable.bg_dot_active : R.drawable.bg_dot);
            dots[i].setScaleX(scaleX);
            dots[i].setAlpha(alpha);
        }
    }

    private void updateControls(int page) {
        back.setVisibility(page == 0 ? View.INVISIBLE : View.VISIBLE);
        int targetText = page == PAGES - 1
                ? R.string.welcome_cta_setup : R.string.action_continue;
        if (Motion.enabled() && next.getText() != null
                && !next.getText().toString().equals(getString(targetText))) {
            next.animate().scaleX(0.97f).scaleY(0.97f).setDuration(90)
                    .withEndAction(() -> {
                        next.setText(targetText);
                        next.animate().scaleX(1f).scaleY(1f).setDuration(160).start();
                    }).start();
        } else {
            next.setText(targetText);
        }
    }

    private void animateWelcomeEntrance() {
        if (!Motion.enabled()) {
            brandMark.setAlpha(1f);
            brandMark.setScaleX(1f);
            brandMark.setScaleY(1f);
            return;
        }
        brandMark.setAlpha(0f);
        brandMark.setScaleX(0.78f);
        brandMark.setScaleY(0.78f);

        ObjectAnimator markAlpha = ObjectAnimator.ofFloat(brandMark, View.ALPHA, 0f, 1f);
        ObjectAnimator markX = ObjectAnimator.ofFloat(brandMark, View.SCALE_X, 0.78f, 1f);
        ObjectAnimator markY = ObjectAnimator.ofFloat(brandMark, View.SCALE_Y, 0.78f, 1f);
        markAlpha.setDuration(280);
        markX.setDuration(420);
        markY.setDuration(420);
        markX.setInterpolator(new OvershootInterpolator(1.1f));
        markY.setInterpolator(new OvershootInterpolator(1.1f));

        entranceSet = new AnimatorSet();
        entranceSet.playTogether(markAlpha, markX, markY);
        entranceSet.setInterpolator(new DecelerateInterpolator());
        entranceSet.start();
    }

    private void finishWelcome() {
        new SetupPrefs(this).markWelcomeSeen();
        Navigator.openLogin(this);
    }

    private static final class ParallaxPageTransformer implements ViewPager2.PageTransformer {
        @Override
        public void transformPage(@NonNull View page, float position) {
            if (!Motion.enabled()) {
                page.setAlpha(1f);
                page.setTranslationX(0f);
                return;
            }
            float abs = Math.abs(position);
            page.setAlpha(Math.max(0.35f, 1f - abs * 0.45f));
            View art = page.findViewById(R.id.art_page_1);
            if (art == null) {
                art = page.findViewById(R.id.art_page_2);
            }
            if (art == null) {
                art = page.findViewById(R.id.art_page_3);
            }
            if (art != null) {
                art.setTranslationX(-position * page.getWidth() * 0.18f);
                float scale = Math.max(0.9f, 1f - abs * 0.1f);
                art.setScaleX(scale);
                art.setScaleY(scale);
            }
        }
    }
}

package com.expensetracker.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.expensetracker.R;

import java.util.function.IntConsumer;

/**
 * Floating capsule bottom navigation bar with a sliding active pill indicator.
 * Respects system navigation bar insets so it floats cleanly above gesture or 3-button bars.
 */
public final class CurvedNavView extends FrameLayout {

    /** Shared across screens, so a new Activity continues from the previous tab. */
    private static int lastIndex = -1;

    private final Paint dockPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF dockRect = new RectF();
    private final RectF pillRect = new RectF();
    private final ImageView[] tabs;
    private final TextView[] labels;
    private final float dp = getResources().getDisplayMetrics().density;
    private float position;
    private int bottomInset;
    private boolean actionReserved;
    private ValueAnimator animator;

    public CurvedNavView(Context context, Menu menu, IntConsumer onTab) {
        super(context);
        setWillNotDraw(false);
        setClipChildren(false);
        setClipToPadding(false);
        setClickable(true);

        dockPaint.setColor(ContextCompat.getColor(context, R.color.curve_bar));
        dockPaint.setShadowLayer(12 * dp, 0, 4 * dp, 0x26000000);

        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeWidth(1f * dp);
        strokePaint.setColor(ContextCompat.getColor(context, R.color.outline_variant));

        pillPaint.setColor(ContextCompat.getColor(context, R.color.curve_bubble));

        tabs = new ImageView[menu.size()];
        labels = new TextView[menu.size()];
        for (int i = 0; i < tabs.length; i++) {
            MenuItem item = menu.getItem(i);
            ImageView tab = new ImageView(context);
            Drawable icon = item.getIcon();
            tab.setImageDrawable(icon == null ? null : icon.mutate());
            tab.setScaleType(ImageView.ScaleType.CENTER);
            tab.setContentDescription(item.getTitle());
            tab.setFocusable(true);
            int id = item.getItemId();
            tab.setOnClickListener(v -> {
                if (!v.isSelected()) {
                    Motion.tapHaptic(v);
                    onTab.accept(id);
                }
            });
            tabs[i] = tab;
            addView(tab, new LayoutParams(px(48), px(34)));

            TextView label = new TextView(context);
            label.setText(item.getTitle());
            label.setTextSize(11f);
            label.setTypeface(Typeface.DEFAULT_BOLD);
            label.setGravity(Gravity.CENTER);
            label.setSingleLine(true);
            label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            labels[i] = label;
            addView(label, new LayoutParams(px(76), px(18)));
        }

        ViewCompat.setOnApplyWindowInsetsListener(this, (v, insets) -> {
            bottomInset = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom;
            requestLayout();
            return insets;
        });
    }

    public void select(int index) {
        float from = lastIndex < 0 ? index : lastIndex;
        lastIndex = index;
        for (int i = 0; i < tabs.length; i++) {
            tabs[i].setSelected(i == index);
        }
        if (animator != null) {
            animator.cancel();
        }
        if (from == index || !Motion.enabled()) {
            moveTo(index);
            return;
        }
        moveTo(from);
        animator = ValueAnimator.ofFloat(from, index);
        animator.setDuration(360);
        animator.setInterpolator(new OvershootInterpolator(0.75f));
        animator.addUpdateListener(a -> moveTo((float) a.getAnimatedValue()));
        animator.start();
    }

    /** Keeps room for a separate primary action beside the navigation capsule. */
    public void reserveActionArea(boolean reserved) {
        actionReserved = reserved;
        if (reserved) {
            for (TextView label : labels) {
                label.setTextSize(9f);
                label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            }
        }
        requestLayout();
        invalidate();
    }

    private int px(int value) {
        return Math.round(value * dp);
    }

    private float horizontalMargin() {
        return 16 * dp;
    }

    private float bottomMargin() {
        return 10 * dp + bottomInset;
    }

    private float centerX(float index) {
        float side = horizontalMargin() + 10 * dp;
        float right = getWidth() - side - (actionReserved ? 64 * dp : 0);
        float cell = (right - side) / tabs.length;
        float x = side + cell * (index + 0.5f);
        return getLayoutDirection() == View.LAYOUT_DIRECTION_RTL ? getWidth() - x : x;
    }

    private void moveTo(float value) {
        position = value;
        int off = ContextCompat.getColor(getContext(), R.color.curve_icon);
        int on = ContextCompat.getColor(getContext(), R.color.curve_icon_selected);
        for (int i = 0; i < tabs.length; i++) {
            float near = Math.max(0f, 1f - Math.abs(value - i));
            tabs[i].setColorFilter(ColorUtils.blendARGB(off, on, near));
            labels[i].setTextColor(ColorUtils.blendARGB(off, on, near));
        }
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int dockHeight = px(64);
        int topSpace = px(6);
        int totalHeight = topSpace + dockHeight + Math.round(bottomMargin());
        super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(totalHeight, MeasureSpec.EXACTLY));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int dockTop = px(6);
        for (int i = 0; i < tabs.length; i++) {
            int x = Math.round(centerX(i));
            int iconHalf = px(actionReserved ? 20 : 24);
            int labelHalf = px(actionReserved ? 30 : 38);
            tabs[i].layout(x - iconHalf, dockTop + px(7), x + iconHalf,
                    dockTop + px(actionReserved ? 37 : 40));
            labels[i].layout(x - labelHalf, dockTop + px(41), x + labelHalf,
                    dockTop + px(59));
        }
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        float margin = horizontalMargin();
        float dockTop = 6 * dp;
        float dockBottom = getHeight() - bottomMargin();
        float radius = (dockBottom - dockTop) / 2f;

        dockRect.set(margin, dockTop,
                getWidth() - margin - (actionReserved ? 64 * dp : 0), dockBottom);
        canvas.drawRoundRect(dockRect, radius, radius, dockPaint);
        canvas.drawRoundRect(dockRect, radius, radius, strokePaint);

        float x = centerX(position);
        float pillHalfW = 28 * dp;
        float pillTop = dockTop + 6 * dp;
        float pillBottom = dockTop + 40 * dp;
        pillRect.set(x - pillHalfW, pillTop, x + pillHalfW, pillBottom);
        canvas.drawRoundRect(pillRect, 17 * dp, 17 * dp, pillPaint);
    }
}

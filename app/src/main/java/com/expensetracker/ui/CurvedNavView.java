package com.expensetracker.ui;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.Drawable;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.expensetracker.R;

import java.util.function.IntConsumer;

/** Edge-to-edge bottom bar with a notch and bubble that slide to the current tab. */
public final class CurvedNavView extends FrameLayout {

    /** Shared across screens, so a new Activity continues from the previous tab. */
    private static int lastIndex = -1;

    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bubble = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final ImageView[] tabs;
    private final android.widget.TextView[] labels;
    private final float dp = getResources().getDisplayMetrics().density;
    private float position;
    private int bottomInset;
    private ValueAnimator animator;

    public CurvedNavView(Context context, Menu menu, IntConsumer onTab) {
        super(context);
        setWillNotDraw(false);
        setClipChildren(false);
        setClickable(true); // swallow taps between icons so nothing underneath receives them
        bar.setColor(ContextCompat.getColor(context, R.color.curve_bar));
        bar.setShadowLayer(8 * dp, 0, -dp, 0x40000000);
        bubble.setColor(ContextCompat.getColor(context, R.color.curve_bubble));
        tabs = new ImageView[menu.size()];
        labels = new android.widget.TextView[menu.size()];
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
            addView(tab, new LayoutParams(px(40), px(40)));
            android.widget.TextView label = new android.widget.TextView(context);
            label.setText(item.getTitle());
            label.setTextSize(10.5f);
            label.setGravity(android.view.Gravity.CENTER);
            label.setSingleLine(true);
            label.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            labels[i] = label;
            addView(label, new LayoutParams(px(72), px(18)));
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
        animator.setDuration(450);
        animator.setInterpolator(new OvershootInterpolator(0.9f));
        animator.addUpdateListener(a -> moveTo((float) a.getAnimatedValue()));
        animator.start();
    }

    private int px(int value) {
        return Math.round(value * dp);
    }

    private float centerX(float index) {
        float side = 12 * dp; // keeps the end notches inside the screen
        float cell = (getWidth() - 2 * side) / tabs.length;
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
            labels[i].setTextColor(ColorUtils.blendARGB(off,
                    ContextCompat.getColor(getContext(), R.color.curve_bubble), near));
        }
        invalidate();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        super.onMeasure(widthSpec,
                MeasureSpec.makeMeasureSpec(px(72) + bottomInset, MeasureSpec.EXACTLY));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        for (int i = 0; i < tabs.length; i++) {
            int x = Math.round(centerX(i));
            tabs[i].layout(x - px(20), px(2), x + px(20), px(42)); // centre matches the bubble
            labels[i].layout(x - px(36), px(48), x + px(36), px(66));
        }
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        float right = getWidth();
        float bottom = getHeight(); // includes the system navigation area
        float top = 0;
        float x = centerX(position);
        path.reset();
        path.moveTo(0, top);
        path.lineTo(x - 38 * dp, top);
        path.cubicTo(x - 24 * dp, top, x - 30 * dp, top + 46 * dp, x, top + 46 * dp);
        path.cubicTo(x + 30 * dp, top + 46 * dp, x + 24 * dp, top, x + 38 * dp, top);
        path.lineTo(right, top);
        path.lineTo(right, bottom);
        path.lineTo(0, bottom);
        path.close();
        canvas.drawPath(path, bar);
        canvas.drawCircle(x, top + 22 * dp, 20 * dp, bubble);
    }
}

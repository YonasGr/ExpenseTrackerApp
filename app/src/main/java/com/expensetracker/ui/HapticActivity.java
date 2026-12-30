package com.expensetracker.ui;

import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.appcompat.app.AppCompatActivity;

import com.expensetracker.R;

/** Applies one consistent haptic response to touch controls across app screens. */
public abstract class HapticActivity extends AppCompatActivity {

    private View pressedTarget;

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            pressedTarget = findTouchedView(getWindow().getDecorView(), event.getRawX(),
                    event.getRawY());
        } else if (event.getActionMasked() == MotionEvent.ACTION_UP) {
            View target = findTouchedView(getWindow().getDecorView(), event.getRawX(),
                    event.getRawY());
            if (target != null && target == pressedTarget && shouldHapticallyRespond(target)) {
                Motion.feedback(target, hapticFor(target));
            }
            pressedTarget = null;
        } else if (event.getActionMasked() == MotionEvent.ACTION_CANCEL) {
            pressedTarget = null;
        }
        return super.dispatchTouchEvent(event);
    }

    private View findTouchedView(View view, float x, float y) {
        if (view.getVisibility() != View.VISIBLE || view.getAlpha() <= 0f) {
            return null;
        }
        int[] location = new int[2];
        view.getLocationOnScreen(location);
        if (x < location[0] || x > location[0] + view.getWidth()
                || y < location[1] || y > location[1] + view.getHeight()) {
            return null;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = group.getChildCount() - 1; i >= 0; i--) {
                View child = findTouchedView(group.getChildAt(i), x, y);
                if (child != null) {
                    return child;
                }
            }
        }
        return view.isClickable() || view.isLongClickable() ? view : null;
    }

    private boolean shouldHapticallyRespond(View view) {
        if (!view.isEnabled() || view instanceof android.widget.CompoundButton
                || view instanceof android.widget.EditText) {
            return false;
        }
        int id = view.getId();
        return id != R.id.header_profile && id != R.id.row_appearance && id != R.id.row_setup
                && id != R.id.row_sms_sync && id != R.id.row_budget_alerts
                && id != R.id.row_recurring_alerts && id != R.id.row_daily_reminder
                && id != R.id.row_biometric;
    }

    private int hapticFor(View view) {
        if (view.getId() == R.id.btn_add_transaction || view.getId() == R.id.fab_add
                || view.getId() == R.id.btn_save) {
            return android.view.HapticFeedbackConstants.VIRTUAL_KEY;
        }
        View current = view;
        while (current != null) {
            if (current.getId() == R.id.bottom_nav
                    || current.getId() == R.id.chips_type
                    || current instanceof com.google.android.material.tabs.TabLayout) {
                return android.view.HapticFeedbackConstants.CONFIRM;
            }
            current = current.getParent() instanceof View
                    ? (View) current.getParent() : null;
        }
        return android.view.HapticFeedbackConstants.KEYBOARD_TAP;
    }
}

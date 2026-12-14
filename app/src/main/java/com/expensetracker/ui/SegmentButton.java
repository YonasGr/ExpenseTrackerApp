package com.expensetracker.ui;

import android.content.Context;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.shape.RelativeCornerSize;
import com.google.android.material.shape.ShapeAppearanceModel;

/**
 * A button for a {@code MaterialButtonToggleGroup} that stays a full pill. The group squares off
 * the corners where its buttons meet; this keeps them round so the selection looks like a pill.
 */
public class SegmentButton extends MaterialButton {

    public SegmentButton(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    public void setShapeAppearanceModel(@NonNull ShapeAppearanceModel model) {
        super.setShapeAppearanceModel(model.withCornerSize(new RelativeCornerSize(0.5f)));
    }
}

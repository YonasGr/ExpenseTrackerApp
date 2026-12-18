package com.expensetracker.auth;

import android.os.Bundle;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;

import com.expensetracker.R;
import com.expensetracker.ui.ThemeSetting;
import com.expensetracker.ui.BaseActivity;
import com.google.android.material.card.MaterialCardView;

/** A tactile three choice theme picker with a small sun/moon motion cue. */
public class AppearanceActivity extends BaseActivity {

    private MaterialCardView daylightCard;
    private MaterialCardView moonlightCard;
    private MaterialCardView deviceCard;
    private String selectedTheme;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!requireSession()) {
            return;
        }
        setContentView(R.layout.activity_appearance);
        setUpToolbar(R.string.appearance_title, true);

        daylightCard = findViewById(R.id.card_daylight);
        moonlightCard = findViewById(R.id.card_moonlight);
        deviceCard = findViewById(R.id.card_device);
        selectedTheme = ThemeSetting.load(this);
        updateSelection();

        daylightCard.setOnClickListener(v -> choose(ThemeSetting.LIGHT, R.id.iv_daylight));
        moonlightCard.setOnClickListener(v -> choose(ThemeSetting.DARK, R.id.iv_moonlight));
        deviceCard.setOnClickListener(v -> choose(ThemeSetting.AUTO, R.id.iv_device));
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void choose(String theme, int iconId) {
        if (theme.equals(selectedTheme)) {
            pulse(findViewById(iconId));
            return;
        }
        selectedTheme = theme;
        updateSelection();
        ImageView icon = findViewById(iconId);
        icon.animate().rotationBy(180f).scaleX(1.18f).scaleY(1.18f).setDuration(210L)
                .withEndAction(() -> {
                    icon.setRotation(0f);
                    icon.setScaleX(1f);
                    icon.setScaleY(1f);
                    if (theme.equals(selectedTheme)) {
                        ThemeSetting.save(this, theme);
                    }
                }).start();
    }

    private void updateSelection() {
        setSelected(daylightCard, ThemeSetting.LIGHT.equals(selectedTheme));
        setSelected(moonlightCard, ThemeSetting.DARK.equals(selectedTheme));
        setSelected(deviceCard, ThemeSetting.AUTO.equals(selectedTheme));
    }

    private void setSelected(MaterialCardView card, boolean selected) {
        card.setCheckable(true);
        int fill = selected ? R.color.primary_container : R.color.glass;
        int outline = selected ? R.color.primary : R.color.outline_variant;
        card.setCardBackgroundColor(ContextCompat.getColor(this, fill));
        card.setStrokeColor(ContextCompat.getColor(this, outline));
        card.setStrokeWidth((int) (selected ? 2 * getResources().getDisplayMetrics().density
                : getResources().getDisplayMetrics().density));
        card.setChecked(selected);
    }

    private void pulse(ImageView icon) {
        icon.animate().scaleX(1.12f).scaleY(1.12f).setDuration(110L)
                .withEndAction(() -> icon.animate().scaleX(1f).scaleY(1f)
                        .setDuration(140L).start()).start();
    }
}

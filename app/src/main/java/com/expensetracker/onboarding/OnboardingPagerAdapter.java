package com.expensetracker.onboarding;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;

/** Pager adapter for the three interactive onboarding preview screens. */
final class OnboardingPagerAdapter extends RecyclerView.Adapter<OnboardingPagerAdapter.PageHolder> {

    private static final int[] PAGE_LAYOUTS = {
            R.layout.item_onboarding_page_1,
            R.layout.item_onboarding_page_2,
            R.layout.item_onboarding_page_3
    };

    @Override
    public int getItemViewType(int position) {
        return position;
    }

    @NonNull
    @Override
    public PageHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(PAGE_LAYOUTS[viewType], parent, false);
        if (viewType == 1) {
            View foodChip = view.findViewById(R.id.sample_chip_food);
            if (foodChip != null) {
                foodChip.setSelected(true);
            }
        }
        return new PageHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PageHolder holder, int position) {
        // Each page layout is static-preview content bound by viewType.
    }

    @Override
    public int getItemCount() {
        return PAGE_LAYOUTS.length;
    }

    static final class PageHolder extends RecyclerView.ViewHolder {
        PageHolder(@NonNull View itemView) {
            super(itemView);
        }
    }
}

package com.expensetracker.planning;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.data.entity.Goal;
import com.expensetracker.ui.MoneyFormatter;

/** One card per savings goal; it shares the budget card's layout. */
public class GoalAdapter extends ListAdapter<Goal, GoalAdapter.Holder> {

    public interface OnItemClick {
        void onItemClick(Goal goal);
    }

    private static final DiffUtil.ItemCallback<Goal> DIFF = new DiffUtil.ItemCallback<Goal>() {
        @Override
        public boolean areItemsTheSame(@NonNull Goal a, @NonNull Goal b) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull Goal a, @NonNull Goal b) {
            return a.name.equals(b.name)
                    && Double.compare(a.targetAmount, b.targetAmount) == 0
                    && Double.compare(a.savedAmount, b.savedAmount) == 0;
        }
    };

    private final OnItemClick listener;

    public GoalAdapter(OnItemClick listener) {
        super(DIFF);
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_goal, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Goal goal = getItem(position);
        Context context = holder.itemView.getContext();
        boolean reached = GoalMath.isReached(goal.savedAmount, goal.targetAmount);

        holder.name.setText(goal.name);
        holder.amounts.setText(context.getString(R.string.budget_amounts,
                MoneyFormatter.format(goal.savedAmount), MoneyFormatter.format(goal.targetAmount)));
        holder.status.setText(reached
                ? context.getString(R.string.goal_reached)
                : context.getString(R.string.goal_percent,
                        GoalMath.percent(goal.savedAmount, goal.targetAmount)));
        holder.status.setTextColor(ContextCompat.getColor(context,
                reached ? R.color.income : R.color.on_surface_variant));
        holder.icon.setImageResource(reached
                ? R.drawable.il_extrack_savings_milestone : R.drawable.ic_goal);
        holder.progress.setProgress(GoalMath.percent(goal.savedAmount, goal.targetAmount));
        holder.progress.setProgressTintList(
                ColorStateList.valueOf(ContextCompat.getColor(context, R.color.bar_ok)));
        holder.itemView.setOnClickListener(v -> listener.onItemClick(goal));
        holder.more.setOnClickListener(v -> listener.onItemClick(goal));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView amounts;
        final TextView status;
        final ProgressBar progress;
        final ImageView icon;
        final View more;

        Holder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.iv_icon);
            name = itemView.findViewById(R.id.tv_name);
            amounts = itemView.findViewById(R.id.tv_amounts);
            status = itemView.findViewById(R.id.tv_status);
            progress = itemView.findViewById(R.id.pb_usage);
            more = itemView.findViewById(R.id.btn_more);
        }
    }
}

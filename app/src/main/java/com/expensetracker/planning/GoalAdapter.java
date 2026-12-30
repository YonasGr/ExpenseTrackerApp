package com.expensetracker.planning;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.R;
import com.expensetracker.data.entity.Goal;
import com.expensetracker.ui.MoneyFormatter;
import com.expensetracker.ui.SegmentBarView;

/** One card per savings goal; leading with what is still needed. */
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
        // What is still needed is the actionable figure, so it leads.
        holder.status.setText(reached ? context.getString(R.string.goal_reached)
                : context.getString(R.string.ledger_to_go, MoneyFormatter.format(
                        GoalMath.remaining(goal.savedAmount, goal.targetAmount))));
        holder.amounts.setText(context.getString(R.string.ledger_saved_of,
                MoneyFormatter.format(goal.savedAmount),
                MoneyFormatter.format(goal.targetAmount)));
        holder.progress.set(30,
                GoalMath.percent(goal.savedAmount, goal.targetAmount) / 100.0, 0, -1,
                context.getColor(com.expensetracker.R.color.primary));
        holder.percent.setText(context.getString(R.string.ledger_percent,
                GoalMath.percent(goal.savedAmount, goal.targetAmount)));
        holder.itemView.setOnClickListener(v -> listener.onItemClick(goal));
        holder.more.setOnClickListener(v -> listener.onItemClick(goal));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView amounts;
        final TextView status;
        final SegmentBarView progress;
        final TextView percent;
        final View more;

        Holder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.tv_name);
            amounts = itemView.findViewById(R.id.tv_amounts);
            status = itemView.findViewById(R.id.tv_status);
            progress = itemView.findViewById(R.id.ring);
            percent = itemView.findViewById(R.id.tv_percent);
            more = itemView.findViewById(R.id.btn_more);
        }
    }
}

package com.marshall_app.marshall;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.marshall_app.marshall.models.ScriptItem;

import java.util.ArrayList;
import java.util.List;

public class ScriptAdapter extends RecyclerView.Adapter<ScriptAdapter.ViewHolder> {

    private final List<ScriptItem> scripts = new ArrayList<>();
    private final OnScriptActionListener listener;

    public interface OnScriptActionListener {
        void onRunStop(ScriptItem item);
        void onLoop(ScriptItem item);
        void onLoopSettings(ScriptItem item);
        void onEdit(ScriptItem item);
        void onDelete(ScriptItem item);
    }

    public ScriptAdapter(OnScriptActionListener listener) {
        this.listener = listener;
    }

    @SuppressLint("NotifyDataSetChanged")
    public void updateList(List<ScriptItem> newList) {
        scripts.clear();
        scripts.addAll(newList);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_script, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ScriptItem item = scripts.get(position);

        holder.tvName.setText(item.getName());
        holder.tvLog.setText(
                item.getLogOutput().isEmpty() ? "No output yet" : item.getLogOutput()
        );

        holder.arrow.setOnClickListener(v -> {
            boolean expanded = holder.expandedContent.getVisibility() == View.VISIBLE;
            holder.expandedContent.setVisibility(expanded ? View.GONE : View.VISIBLE);
            holder.arrow.setRotation(expanded ? 0 : 180);
        });

        holder.btnLoop.setOnClickListener(v ->
                listener.onLoopSettings(item)
        );

        updateRunStopButton(holder.btnRunStop, item);

        holder.btnRunStop.setOnClickListener(v -> {
            listener.onRunStop(item);
            updateRunStopButton(holder.btnRunStop, item);
        });

        holder.btnEdit.setOnClickListener(v -> listener.onEdit(item));

        //holder.btnDelete.setOnClickListener(v -> listener.onDelete(item));
    }


    private void updateRunStopButton(ImageButton button, ScriptItem item) {
        if (item.isRunning()) {
            button.setImageResource(R.drawable.player_stop);
        } else {
            button.setImageResource(R.drawable.player_play);
        }
    }

    @Override
    public int getItemCount() {
        return scripts.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvLog;
        LinearLayout header, expandedContent;
        ImageButton btnRunStop, btnLoop, btnEdit, arrow;

        ViewHolder(View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_name);
            tvLog = itemView.findViewById(R.id.tv_log);
            header = itemView.findViewById(R.id.header);
            expandedContent = itemView.findViewById(R.id.expanded_content);
            arrow = itemView.findViewById(R.id.img_arrow);

            btnRunStop = itemView.findViewById(R.id.btn_run_stop);
            btnLoop = itemView.findViewById(R.id.btn_loop);
            btnEdit = itemView.findViewById(R.id.btn_edit);
        }
    }
}

package com.alok.focusguard;

import android.app.AlertDialog;
import android.content.Context;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;
import android.view.LayoutInflater;
import com.google.android.material.textfield.TextInputEditText;

public class AppAdapter extends RecyclerView.Adapter<AppAdapter.ViewHolder> {
    private final Context context;
    private final List<AppModel> apps;
    private final PrefsHelper prefs;

    public AppAdapter(Context context, List<AppModel> apps, PrefsHelper prefs) {
        this.context = context;
        this.apps = apps;
        this.prefs = prefs;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_app, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        AppModel app = apps.get(position);
        holder.imgIcon.setImageDrawable(app.icon);
        holder.tvAppName.setText(app.name);

        int limit = prefs.getLimitMinutes(app.packageName);
        int usedMin = prefs.getUsedSeconds(app.packageName) / 60;
        if (limit > 0) {
            holder.tvLimitInfo.setText("Limit: " + limit + " min (Used: " + usedMin + " min)");
        } else {
            holder.tvLimitInfo.setText("Tap to set timer");
        }

        holder.switchBlock.setOnCheckedChangeListener(null);
        holder.switchBlock.setChecked(prefs.isEnabled(app.packageName));

        holder.switchBlock.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked && prefs.getLimitMinutes(app.packageName) == 0) {
                showTimerDialog(app, holder);
            } else {
                prefs.setEnabled(app.packageName, isChecked);
            }
        });

        holder.itemView.setOnClickListener(v -> showTimerDialog(app, holder));
    }

    private void showTimerDialog(AppModel app, ViewHolder holder) {
        View dialogView = LayoutInflater.from(context).inflate(R.layout.dialog_timer, null);
        TextInputEditText input = dialogView.findViewById(R.id.etMinutes);

        int currentLimit = prefs.getLimitMinutes(app.packageName);
        if (currentLimit > 0) {
            input.setText(String.valueOf(currentLimit));
            input.setSelection(input.getText().length());
        }

        new AlertDialog.Builder(context)
                .setTitle("Set Timer for " + app.name)
                .setView(dialogView)
                .setPositiveButton("Save", (dialog, which) -> {
                    String val = input.getText() != null ? input.getText().toString().trim() : "";
                    if (!val.isEmpty()) {
                        int minutes = Integer.parseInt(val);
                        if (minutes > 0) {
                            prefs.setLimitMinutes(app.packageName, minutes);
                            prefs.setEnabled(app.packageName, true);
                            prefs.resetAppUsage(app.packageName);
                            int pos = holder.getBindingAdapterPosition();
                            if (pos != RecyclerView.NO_POSITION) notifyItemChanged(pos);
                        }
                    }
                })
                .setNegativeButton("Cancel", (dialog, which) -> {
                    int pos = holder.getBindingAdapterPosition();
                    if (pos != RecyclerView.NO_POSITION) notifyItemChanged(pos);
                })
                .show();
    }

    @Override
    public int getItemCount() {
        return apps.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView imgIcon;
        TextView tvAppName, tvLimitInfo;
        Switch switchBlock;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            imgIcon = itemView.findViewById(R.id.imgIcon);
            tvAppName = itemView.findViewById(R.id.tvAppName);
            tvLimitInfo = itemView.findViewById(R.id.tvLimitInfo);
            switchBlock = itemView.findViewById(R.id.switchBlock);
        }
    }
}

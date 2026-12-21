package com.alok.focusguard;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import androidx.core.graphics.Insets;
import android.view.View;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


public class MainActivity extends AppCompatActivity {
    private PrefsHelper prefs;
    private AppAdapter adapter;
    private TextView tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        View root = findViewById(R.id.rootLayout);
        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars());
            v.setPadding(16 * (int) getResources().getDisplayMetrics().density,
                    bars.top + 16,
                    16 * (int) getResources().getDisplayMetrics().density,
                    bars.bottom + 16);
            return insets;
        });

        prefs = new PrefsHelper(this);
        tvStatus = findViewById(R.id.tvStatus);

        // Request notification permission on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
        }

        Button btnEnable = findViewById(R.id.btnEnableService);
        btnEnable.setOnClickListener(v -> {
            startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
            Toast.makeText(this, "Find FocusGuard and turn it ON", Toast.LENGTH_LONG).show();
        });

        Button btnReset = findViewById(R.id.btnResetTimers);
        btnReset.setOnClickListener(v -> {
            prefs.resetAllUsage();
            if (adapter != null) adapter.notifyDataSetChanged();
            Toast.makeText(this, "All usage timers reset!", Toast.LENGTH_SHORT).show();
        });

        loadInstalledApps();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isAccessibilityEnabled()) {
            tvStatus.setText("Accessibility Service: ACTIVE");
        } else {
            tvStatus.setText("Accessibility Service: DISABLED (Tap Enable)");
        }
        if (adapter != null) adapter.notifyDataSetChanged();
    }

    private void loadInstalledApps() {
        PackageManager pm = getPackageManager();
        Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
        mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);

        List<ResolveInfo> resolveInfos = pm.queryIntentActivities(mainIntent, 0);
        List<AppModel> appList = new ArrayList<>();

        for (ResolveInfo info : resolveInfos) {
            String pkg = info.activityInfo.packageName;
            if (pkg.equals(getPackageName())) continue; // Don't list our own app
            String name = info.loadLabel(pm).toString();
            appList.add(new AppModel(name, pkg, info.loadIcon(pm)));
        }

        Collections.sort(appList, (a, b) -> a.name.compareToIgnoreCase(b.name));

        RecyclerView rv = findViewById(R.id.recyclerApps);
        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AppAdapter(this, appList, prefs);
        rv.setAdapter(adapter);
    }

    private boolean isAccessibilityEnabled() {
        int accessibilityEnabled = 0;
        final String service = getPackageName() + "/" + FocusAccessibilityService.class.getCanonicalName();
        try {
            accessibilityEnabled = Settings.Secure.getInt(getContentResolver(), Settings.Secure.ACCESSIBILITY_ENABLED);
        } catch (Settings.SettingNotFoundException ignored) {}

        if (accessibilityEnabled == 1) {
            String settingValue = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
            if (settingValue != null) {
                TextUtils.SimpleStringSplitter splitter = new TextUtils.SimpleStringSplitter(':');
                splitter.setString(settingValue);
                while (splitter.hasNext()) {
                    if (splitter.next().equalsIgnoreCase(service)) return true;
                }
            }
        }
        return false;
    }
}

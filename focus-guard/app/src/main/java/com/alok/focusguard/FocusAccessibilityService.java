package com.alok.focusguard;

import android.accessibilityservice.AccessibilityService;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.accessibility.AccessibilityEvent;
import androidx.core.app.NotificationCompat;

public class FocusAccessibilityService extends AccessibilityService {
    private static final String CHANNEL_ID = "focus_guard_channel";
    private String currentPackage = "";
    private PrefsHelper prefs;
    private Handler handler;
    private Runnable tickRunnable;

    @Override
    public void onServiceConnected() {
        super.onServiceConnected();
        prefs = new PrefsHelper(this);
        createNotificationChannel();
        startTimerLoop();
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && event.getPackageName() != null) {
            String pkg = event.getPackageName().toString();
            // Ignore system UI and our own app
            if (!pkg.equals(getPackageName()) && !pkg.equals("com.android.systemui")) {
                currentPackage = pkg;
            }
        }
    }

    private void startTimerLoop() {
        handler = new Handler(Looper.getMainLooper());
        tickRunnable = new Runnable() {
            @Override
            public void run() {
                checkCurrentApp();
                handler.postDelayed(this, 1000); // Runs every 1 second
            }
        };
        handler.post(tickRunnable);
    }

    private void checkCurrentApp() {
        if (currentPackage.isEmpty() || !prefs.isEnabled(currentPackage)) return;

        int limitMinutes = prefs.getLimitMinutes(currentPackage);
        if (limitMinutes <= 0) return;

        int limitSeconds = limitMinutes * 60;
        prefs.addUsedSeconds(currentPackage, 1);
        int usedSeconds = prefs.getUsedSeconds(currentPackage);
        int remaining = limitSeconds - usedSeconds;

        // 2-minute warning (120 seconds left)
        if (remaining <= 120 && remaining > 0 && !prefs.isWarningSent(currentPackage)) {
            sendWarningNotification(getAppName(currentPackage));
            prefs.setWarningSent(currentPackage, true);
        }

        // Time's up -> Block the app
        if (remaining <= 0) {
            Intent blockIntent = new Intent(this, BlockedActivity.class);
            blockIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            blockIntent.putExtra("APP_NAME", getAppName(currentPackage));
            startActivity(blockIntent);
        }
    }

    private void sendWarningNotification(String appName) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_alert)
                .setContentTitle("2 Minutes Left!")
                .setContentText("FocusGuard will block " + appName + " in 2 minutes. Save your work or game!")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true);

        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) {
            nm.notify(currentPackage.hashCode(), builder.build());
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "FocusGuard Warnings",
                    NotificationManager.IMPORTANCE_HIGH
            );
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(channel);
        }
    }

    private String getAppName(String pkg) {
        try {
            PackageManager pm = getPackageManager();
            ApplicationInfo info = pm.getApplicationInfo(pkg, 0);
            return pm.getApplicationLabel(info).toString();
        } catch (Exception e) {
            return pkg;
        }
    }

    @Override
    public void onInterrupt() {}

    @Override
    public void onDestroy() {
        if (handler != null && tickRunnable != null) {
            handler.removeCallbacks(tickRunnable);
        }
        super.onDestroy();
    }
}
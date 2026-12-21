package com.alok.focusguard;

import android.content.Context;
import android.content.SharedPreferences;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class PrefsHelper {
    private static final String PREF_NAME = "focus_guard_prefs";
    private final SharedPreferences prefs;

    public PrefsHelper(Context context) {
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        checkNewDayReset();
    }

    private String todayKey() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
    }

    private void checkNewDayReset() {
        String lastDate = prefs.getString("last_date", "");
        String today = todayKey();
        if (!today.equals(lastDate)) {
            resetAllUsage();
            prefs.edit().putString("last_date", today).apply();
        }
    }

    public void setLimitMinutes(String pkg, int minutes) {
        prefs.edit().putInt("limit_" + pkg, minutes).apply();
    }

    public int getLimitMinutes(String pkg) {
        return prefs.getInt("limit_" + pkg, 0);
    }

    public void setEnabled(String pkg, boolean enabled) {
        prefs.edit().putBoolean("enabled_" + pkg, enabled).apply();
    }

    public boolean isEnabled(String pkg) {
        return prefs.getBoolean("enabled_" + pkg, false);
    }

    public void addUsedSeconds(String pkg, int seconds) {
        int current = getUsedSeconds(pkg);
        prefs.edit().putInt("used_" + pkg, current + seconds).apply();
    }

    public int getUsedSeconds(String pkg) {
        return prefs.getInt("used_" + pkg, 0);
    }

    public boolean isWarningSent(String pkg) {
        return prefs.getBoolean("warn_" + pkg, false);
    }

    public void setWarningSent(String pkg, boolean sent) {
        prefs.edit().putBoolean("warn_" + pkg, sent).apply();
    }

    public void resetAppUsage(String pkg) {
        prefs.edit()
                .remove("used_" + pkg)
                .remove("warn_" + pkg)
                .apply();
    }

    public void resetAllUsage() {
        SharedPreferences.Editor editor = prefs.edit();
        for (String key : prefs.getAll().keySet()) {
            if (key.startsWith("used_") || key.startsWith("warn_")) {
                editor.remove(key);
            }
        }
        editor.apply();
    }
}
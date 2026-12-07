// Modified for NeeChappy by poola-vii, 2026. Original: GPTWake by Huixiaqing Liu (Apache-2.0). See NOTICE.
package com.desmond.gptwake;

import android.content.Context;
import android.content.SharedPreferences;

public final class Prefs {
    public static final String MODE_DIRECT_VIS_RECORD = "DIRECT_VIS_RECORD";
    public static final String MODE_MIC_FGS_FROM_VIS = "MIC_FGS_FROM_VIS";
    public static final String MODE_OFF = "OFF";

    private static SharedPreferences sp(Context c) {
        Context de = c.createDeviceProtectedStorageContext();
        return de.getSharedPreferences("probe", Context.MODE_PRIVATE);
    }

    public static String mode(Context c) {
        return sp(c).getString("mode", MODE_DIRECT_VIS_RECORD);
    }

    public static void setMode(Context c, String m) {
        sp(c).edit().putString("mode", m).commit();
    }

    public static boolean listeningEnabled(Context c) {
        return sp(c).getBoolean("listening_enabled", false);
    }

    public static void setListeningEnabled(Context c, boolean enabled) {
        sp(c).edit().putBoolean("listening_enabled", enabled).apply();
    }

    /** Play a short tone when a wake phrase is accepted. On by default in NeeChappy. */
    public static boolean wakeSound(Context c) {
        return sp(c).getBoolean("wake_sound", true);
    }

    public static void setWakeSound(Context c, boolean on) {
        sp(c).edit().putBoolean("wake_sound", on).apply();
    }

    /** Vibrate when a wake phrase is accepted. Off by default. */
    public static boolean wakeVibrate(Context c) {
        return sp(c).getBoolean("wake_vibrate", false);
    }

    public static void setWakeVibrate(Context c, boolean on) {
        sp(c).edit().putBoolean("wake_vibrate", on).apply();
    }

    /** Show recently heard Japanese transcripts on screen (memory only, see HeardLog). Off by default. */
    public static boolean heardLog(Context c) {
        return sp(c).getBoolean("heard_log", false);
    }

    public static void setHeardLog(Context c, boolean on) {
        sp(c).edit().putBoolean("heard_log", on).apply();
        HeardLog.setEnabled(on);
    }
}

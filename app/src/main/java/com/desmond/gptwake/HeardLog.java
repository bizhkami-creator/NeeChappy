// Added for NeeChappy by poola-vii, 2026 (Apache-2.0). See NOTICE.
package com.desmond.gptwake;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * What the Japanese recognizer heard recently, for checking misses and unexpected wakes on screen.
 * Off by default (see {@link Prefs#heardLog}). Memory only: never written to logcat, the event log
 * or disk, gone when the process ends, and cleared as soon as it is switched off.
 *
 * Added in NeeChappy; not part of GPTWake.
 */
public final class HeardLog {
    static final int MAX = 10;
    private static final ArrayDeque<String> ITEMS = new ArrayDeque<>();
    private static boolean enabled;

    public static synchronized void setEnabled(boolean on) {
        enabled = on;
        if (!on) ITEMS.clear();
    }

    public static synchronized boolean isEnabled() {
        return enabled;
    }

    public static synchronized void add(String transcript, boolean matched) {
        if (!enabled || transcript == null) return;
        String text = JapaneseText.normalizeInput(transcript);
        if (text.isEmpty()) return;
        String time = new SimpleDateFormat("HH:mm:ss", Locale.ROOT).format(new Date());
        ITEMS.addFirst(time + (matched ? "  ✓ " : "  ✗ ") + text);
        while (ITEMS.size() > MAX) ITEMS.removeLast();
    }

    /** Newest first. */
    public static synchronized List<String> snapshot() {
        return new ArrayList<>(ITEMS);
    }

    private HeardLog() {}
}

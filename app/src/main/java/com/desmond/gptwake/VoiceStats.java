package com.desmond.gptwake;

// Diagnostic counters contain no audio. Transcripts exist only while the screen is visible.
final class VoiceStats {
    static volatile String model = "未ロード", vad = "未初期化", error = "なし",
            match = "未判定", capture = "停止", text = "", result = "未実施";
    static volatile long samples, lastFrame, decodeMs = -1, segments;
    static volatile double db = -100, peak = -100;
    static volatile boolean silenced, shuttingDown;
    static volatile boolean visible;

    static synchronized void show(boolean active) {
        visible = active;
        if (!active) text = "";
    }

    static synchronized void decoded(String value, long ms, Boolean hit) {
        decodeMs = ms;
        match = hit == null ? "判定なし" : hit ? "一致" : "不一致";
        if (visible) text = value.isEmpty() ? "（空の結果）" : value;
    }

    static void reset() {
        samples = segments = lastFrame = 0;
        peak = db = -100;
        silenced = false;
        match = "未判定";
        text = "";
        decodeMs = -1;
        capture = "初期化中";
        model = "未ロード";
        vad = "未初期化";
    }

    static void frame(double rms, int count) {
        samples += count;
        db = 20 * Math.log10(Math.max(1e-5, rms / 32768.0));
        peak = Math.max(peak, db);
        lastFrame = android.os.SystemClock.elapsedRealtime();
    }

    static void failure(String stage, Throwable t) {
        // Never copy exception messages, recognition content or configured keywords.
        for (int i = 0; i < 6 && t != null && t.getCause() != null; i++) t = t.getCause();
        error = stage.split(" ", 2)[0] + (t == null ? "" : " / " + t.getClass().getSimpleName());
    }
}

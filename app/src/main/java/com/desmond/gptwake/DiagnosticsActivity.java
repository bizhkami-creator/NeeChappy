package com.desmond.gptwake;

import android.Manifest;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.media.*;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import com.k2fsa.sherpa.onnx.OfflineRecognizer;
import com.k2fsa.sherpa.onnx.OfflineStream;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

/** Foreground-only local tests. Only F delegates capture to the normal service. */
public final class DiagnosticsActivity extends Activity {
    private static final AtomicBoolean busy = new AtomicBoolean();
    private static final int RATE = 16000;
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile boolean cancelled;
    private LinearLayout box;
    private TextView health, output, status;
    private ProgressBar meter;
    private String report = "";
    private long memory;
    private long nextMemory;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView scroll = new ScrollView(this);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int dp = (int) (16 * getResources().getDisplayMetrics().density);
        box.setPadding(dp, dp, dp, dp);
        scroll.addView(box);
        setContentView(scroll);
        scroll.setOnApplyWindowInsetsListener((view, insets) -> {
            view.setPadding(0, insets.getSystemWindowInsetTop(), 0, insets.getSystemWindowInsetBottom());
            return insets;
        });
        label("音声診断   /   v0.2", 23);
        status = label("", 17);
        meter = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        meter.setMax(80);
        box.addView(meter);
        output = label("", 16);
        label("A〜D は5秒間。C・D はVADを通しません。個別テスト前に通常待機を停止してください。", 14);
        String[] tests = {"A　マイク入力", "B　録音して再生", "C　日本語を認識",
                "D　日本語とウェイクワードを照合", "E　ChatGPT 音声モードを開く", "F　通常待機を開始"};
        for (int i = 0; i < tests.length; i++) {
            int test = i;
            button(tests[i], () -> start(test));
        }
        button("テスト・通常待機を停止", () -> {
            cancelled = true;
            Prefs.setListeningEnabled(this, false);
            stopService(new Intent(this, WakeService.class));
            VoiceStats.result = "停止を要求しました";
        });
        health = label("", 15);
        button("診断ログをコピー（認識文を除く）", () -> {
            refresh();
            getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("NeeChappy", report));
            toast("診断ログをコピーしました");
        });
        button("戻る", this::finish);
    }

    private TextView label(String value, int size) {
        TextView t = new TextView(this);
        t.setTextSize(size);
        t.setText(value);
        t.setPadding(0, 8, 0, 8);
        box.addView(t);
        return t;
    }

    private void button(String title, Runnable action) {
        Button b = new Button(this);
        b.setText(title);
        b.setAllCaps(false);
        b.setOnClickListener(v -> action.run());
        box.addView(b);
    }

    private void toast(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }
    private boolean mic() {
        return checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED;
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() { refresh(); main.postDelayed(this, 200); }
    };

    @Override protected void onResume() {
        super.onResume();
        VoiceStats.show(true);
        main.post(tick);
    }

    @Override protected void onPause() {
        cancelled = true;
        VoiceStats.show(false);
        output.setText("");
        main.removeCallbacks(tick);
        super.onPause();
    }

    private void refresh() {
        long now = SystemClock.elapsedRealtime();
        if (now >= nextMemory) {
            nextMemory = now + 2000;
            memory = Debug.getPss() / 1024;
        }
        WakeController c = WakeService.controller();
        boolean live = VoiceStats.lastFrame > 0 && now - VoiceStats.lastFrame < 600;
        meter.setProgress(live ? Math.max(0, 80 + (int) VoiceStats.db) : 0);
        String level = VoiceStats.samples == 0 ? "—" :
                String.format(Locale.ROOT, "%.1f dBFS", VoiceStats.db) + (live ? "" : "（最終）");
        String top = VoiceStats.result + "\n" + VoiceStats.capture + "   " + level
                + "\nPCM " + VoiceStats.samples + " samples   VAD " + VoiceStats.vad
                + " / " + VoiceStats.segments + " 区間";
        top += String.format(Locale.ROOT, "\n最大 %.1f dBFS", VoiceStats.peak)
                + (VoiceStats.silenced ? "  OS消音を検出" : "");
        String result = "判定 " + VoiceStats.match + "   認識 "
                + (VoiceStats.decodeMs < 0 ? "—" : VoiceStats.decodeMs + " ms");
        String info = "Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT
                + ")  " + Build.SUPPORTED_ABIS[0] + "\nマイク許可 " + mic()
                + "   重ねて表示 " + Settings.canDrawOverlays(this)
                + "\nFGS " + WakeService.isForegroundNow() + "   " + (c == null ? "—" : c.state())
                + "\nモデル " + VoiceStats.model
                + "\n設定言語 " + WakeWordStore.language(this)
                + (c == null ? "" : " / 検出 " + c.rawHits() + " 採用 " + c.acceptedHits()) + "\nテストモード " + Cfg.evalMode
                + "\nPSS " + memory + " MiB  /  " + AudioStateMonitor.modeName(AudioStateMonitor.mode())
                + "\n最後のエラー " + VoiceStats.error;
        status.setText(top);
        output.setText(result + "\n認識文　" + VoiceStats.text);
        health.setText(info);
        report = "NeeChappy v0.2\n" + top + "\n" + result + "\n" + info;
    }

    private void start(int test) {
        if (VoiceStats.shuttingDown || busy.get() || WakeService.isForegroundNow() || AudioProbe.isRunning()) {
            toast("先に停止し、マイクの解放を待ってください");
            return;
        }
        if (test != 4 && !mic()) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, 10);
            return;
        }
        if (test == 4) {
            VoiceStats.reset();
            VoiceStats.capture = "停止";
            VoiceStats.result = GptLauncher.launch(this) ? "E 起動要求済み（音声画面を確認）" : "E 起動要求失敗";
            return;
        }
        if (test == 5) {
            if (!Settings.canDrawOverlays(this) || Cfg.evalMode) {
                toast("ホームで重ねて表示を許可し、テストモードをオフにしてください");
                return;
            }
            VoiceStats.result = "F 通常待機を要求";
            try { startForegroundService(new Intent(this, WakeService.class)); }
            catch (RuntimeException e) { VoiceStats.failure("FGS", e); VoiceStats.result = "F 開始失敗"; }
            return;
        }
        if (!busy.compareAndSet(false, true)) return;
        cancelled = false;
        VoiceStats.reset();
        new Thread(() -> runTest(test), "local-voice-test").start();
    }

    private void runTest(int test) {
        short[] pcm = new short[RATE * 5];
        String tag = "ABCD".substring(test, test + 1);
        try {
            VoiceStats.result = tag + " マイク準備中";
            record(pcm, tag);
            if (cancelled) return;
            VoiceStats.capture = "録音終了";
            if (test == 1) playback(pcm);
            if (test == 2 || test == 3) recognize(pcm, test == 3);
            if (!cancelled) VoiceStats.result = tag + " 処理終了";
        } catch (Throwable e) {
            VoiceStats.failure(tag + "/" + VoiceStats.result.replace(" ", "_"), e);
            VoiceStats.result = tag + " 失敗";
        } finally {
            if (cancelled) VoiceStats.result = tag + " 中止";
            Arrays.fill(pcm, (short) 0);
            VoiceStats.capture = "停止";
            busy.set(false);
        }
    }

    private void record(short[] pcm, String tag) throws InterruptedException {
        int min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        if (min <= 0) throw new IllegalArgumentException();
        AudioRecord r = new AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, RATE,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(min * 4, 20480));
        try {
            if (r.getState() != AudioRecord.STATE_INITIALIZED) throw new IllegalStateException();
            if (cancelled) return;
            VoiceStats.result = tag + " 録音開始";
            r.startRecording();
            if (r.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) throw new IllegalStateException();
            long end = SystemClock.elapsedRealtime() + 8000;
            for (int pos = 0; pos < pcm.length && !cancelled;) {
                if (SystemClock.elapsedRealtime() > end) throw new IllegalStateException("PCM timeout");
                VoiceStats.result = tag + " 話してください　残り " + (5 - pos / RATE) + " 秒";
                int n = r.read(pcm, pos, Math.min(1280, pcm.length - pos), AudioRecord.READ_NON_BLOCKING);
                if (n < 0) { VoiceStats.result = tag + " read=" + n; throw new IllegalStateException(); }
                if (n == 0) { Thread.sleep(20); continue; }
                AudioRecordingConfiguration config = r.getActiveRecordingConfiguration();
                if (config != null && config.isClientSilenced()) VoiceStats.silenced = true;
                VoiceStats.capture = r.getSampleRate() + " Hz mono PCM16"
                        + (config != null && config.isClientSilenced() ? " OS消音" : "");
                double sum = 0;
                for (int i = pos; i < pos + n; i++) sum += (double) pcm[i] * pcm[i];
                VoiceStats.frame(Math.sqrt(sum / n), n);
                pos += n;
            }
        } finally { r.release(); }
    }

    private void playback(short[] pcm) throws InterruptedException {
        VoiceStats.result = "B 再生中";
        AudioTrack track = new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
                .setAudioFormat(new AudioFormat.Builder().setSampleRate(RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                .setTransferMode(AudioTrack.MODE_STATIC).setBufferSizeInBytes(pcm.length * 2).build();
        try {
            if (track.write(pcm, 0, pcm.length) != pcm.length) throw new IllegalStateException();
            if (cancelled) return;
            track.play();
            long deadline = SystemClock.elapsedRealtime() + 7000;
            while (!cancelled && track.getPlaybackHeadPosition() < pcm.length) {
                if (SystemClock.elapsedRealtime() > deadline) throw new IllegalStateException();
                Thread.sleep(30);
            }
        } finally { track.release(); }
    }

    private void recognize(short[] pcm, boolean check) {
        VoiceStats.result = "モデル読込中";
        OfflineRecognizer recognizer;
        try { recognizer = JapaneseWakeEngine.openRecognizer(getAssets()); }
        catch (RuntimeException | Error e) {
            VoiceStats.model = "Moonshine ロード失敗";
            throw e;
        }
        try {
            if (cancelled) return;
            VoiceStats.result = "日本語認識中";
            OfflineStream stream = recognizer.createStream();
            try {
                if (stream.getPtr() == 0) throw new IllegalStateException();
                float[] input = new float[pcm.length];
                try {
                    for (int i = 0; i < input.length; i++) input[i] = pcm[i] / 32768f;
                    long start = System.nanoTime();
                    stream.acceptWaveform(input, RATE);
                    recognizer.decode(stream);
                    String value = recognizer.getResult(stream).getText();
                    long ms = (System.nanoTime() - start) / 1000000;
                    if (cancelled) return;
                    VoiceStats.decoded(value, ms, null);
                    if (check) {
                        VoiceStats.result = "D 日本語照合中";
                        WakeWordStore.Selection word = WakeWordStore.read(this);
                        if (word.language != WakeLanguage.JAPANESE) throw new IllegalArgumentException();
                        JapaneseText.load();
                        boolean hit = JapaneseText.matches(value, word.phrase, word.japaneseReading);
                        if (!cancelled) VoiceStats.decoded(value, ms, hit);
                    }
                } finally { Arrays.fill(input, 0f); }
            } finally { stream.release(); }
        } finally {
            recognizer.release();
            VoiceStats.model = "Moonshine 解放済み";
        }
    }
}

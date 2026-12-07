// Modified for NeeChappy by poola-vii, 2026. Original: GPTWake by Huixiaqing Liu (Apache-2.0). See NOTICE.
package com.desmond.gptwake;

import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.os.Vibrator;
import android.os.VibratorManager;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowSettings;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SettingsTest {
    private Context context;

    @Before
    public void setUp() {
        context = RuntimeEnvironment.getApplication();
        shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(Manifest.permission.RECORD_AUDIO);
        ShadowSettings.setCanDrawOverlays(true);
    }

    @Test
    public void newInstallDoesNotStartListeningAtBoot() {
        new BootReceiver().onReceive(context, new Intent(Intent.ACTION_LOCKED_BOOT_COMPLETED));
        assertNull(shadowOf(RuntimeEnvironment.getApplication()).getNextStartedActivity());
    }

    @Test
    public void startChoiceSurvivesDirectBootAndStopDisablesIt() {
        Prefs.setListeningEnabled(context, true);
        var receiver = new BootReceiver();
        receiver.onReceive(context.createDeviceProtectedStorageContext(),
                new Intent(Intent.ACTION_LOCKED_BOOT_COMPLETED));
        Intent start = shadowOf(RuntimeEnvironment.getApplication()).getNextStartedActivity();
        assertNotNull(start);
        assertEquals(ShimActivity.class.getName(), start.getComponent().getClassName());

        Prefs.setListeningEnabled(context, false);
        receiver.onReceive(context, new Intent(Intent.ACTION_BOOT_COMPLETED));
        assertNull(shadowOf(RuntimeEnvironment.getApplication()).getNextStartedActivity());
    }

    @Test
    public void bootDoesNotTryToStartWithoutMicrophonePermission() {
        Prefs.setListeningEnabled(context, true);
        shadowOf(RuntimeEnvironment.getApplication()).denyPermissions(Manifest.permission.RECORD_AUDIO);
        new BootReceiver().onReceive(context, new Intent(Intent.ACTION_BOOT_COMPLETED));
        assertNull(shadowOf(RuntimeEnvironment.getApplication()).getNextStartedActivity());
    }

    @Test
    public void sensitivityAndPhraseAreAvailableBeforeUnlock() {
        WakeWordStore.save(context, "open sesame", "OW1 P AH0 N S EH1 S AH0 M IY0 @open_sesame");
        WakeWordStore.saveThreshold(context, 0.25f);
        Context lockedContext = context.createDeviceProtectedStorageContext();
        assertEquals(0.25f, WakeWordStore.threshold(lockedContext), 0f);
        assertEquals("open sesame", WakeWordStore.phrase(lockedContext));
        WakeWordStore.reset(context);
        assertEquals(WakeWordStore.DEFAULT_LINE, WakeWordStore.keywordLine(lockedContext));
        assertEquals(0.25f, WakeWordStore.threshold(lockedContext), 0f);
    }

    @Test
    public void wakeToneIsOnAndVibrationOffByDefaultAndBothAvailableBeforeUnlock() {
        assertTrue(Prefs.wakeSound(context));
        assertFalse(Prefs.wakeVibrate(context));
        Prefs.setWakeSound(context, false);
        Prefs.setWakeVibrate(context, true);
        Context lockedContext = context.createDeviceProtectedStorageContext();
        assertFalse(Prefs.wakeSound(lockedContext));
        assertTrue(Prefs.wakeVibrate(lockedContext));
    }

    @Test
    public void wakeFeedbackVibratesOnlyWhenEnabled() {
        Vibrator vibrator = context.getSystemService(VibratorManager.class).getDefaultVibrator();
        WakeFeedback.onWakeAccepted(context);
        assertFalse(shadowOf(vibrator).isVibrating());

        Prefs.setWakeVibrate(context, true);
        WakeFeedback.onWakeAccepted(context);
        assertTrue(shadowOf(vibrator).isVibrating());
    }

    @Test
    public void invalidThresholdCannotReachNativeDecoder() {
        assertThrows(IllegalArgumentException.class, () -> WakeWordStore.saveThreshold(context, Float.NaN));
        assertThrows(IllegalArgumentException.class, () -> WakeWordStore.saveThreshold(context, 1.1f));
    }

    @Test
    public void japaneseLanguageAndReadingSurviveDirectBootAndReset() throws Exception {
        var tokenizer = new WakeWordTokenizer();
        tokenizer.load(context.getAssets());
        var result = tokenizer.convert("明日", WakeLanguage.JAPANESE, "あす");
        WakeWordStore.save(context, "明日", WakeLanguage.JAPANESE, result);
        var locked = context.createDeviceProtectedStorageContext();
        var stored = WakeWordStore.read(locked);
        assertEquals(WakeLanguage.JAPANESE, stored.language);
        assertEquals("明日", stored.phrase);
        assertEquals("あす", stored.japaneseReading);

        WakeWordStore.reset(context);
        assertEquals(WakeLanguage.JAPANESE, WakeWordStore.language(locked));
        assertEquals(WakeWordStore.DEFAULT_PHRASE, WakeWordStore.read(locked).phrase);
        assertEquals(WakeWordStore.DEFAULT_JAPANESE_READING, WakeWordStore.read(locked).japaneseReading);
    }

    @Test
    public void defaultWakePhraseIsJapaneseNeeChappyWithItsReading() throws Exception {
        var selection = WakeWordStore.read(context);
        assertEquals(WakeLanguage.JAPANESE, selection.language);
        assertEquals("ねえチャッピー", selection.phrase);
        assertEquals(JapaneseText.reading(WakeWordStore.DEFAULT_PHRASE), selection.japaneseReading);
        // The tokenizer accepts it as a Japanese phrase, and what it hears on device still matches.
        var tokenizer = new WakeWordTokenizer();
        tokenizer.load(context.getAssets());
        var result = tokenizer.convert(WakeWordStore.DEFAULT_PHRASE, WakeLanguage.JAPANESE, "");
        assertTrue(result.ok);
        assertEquals(WakeWordStore.DEFAULT_JAPANESE_READING, result.readable);
        assertTrue(JapaneseText.matches("チャッピー。", selection.phrase, selection.japaneseReading));
    }

    @Test
    public void legacySettingsKeepTheirOriginalLanguageAndPhrase() {
        context.createDeviceProtectedStorageContext().getSharedPreferences("wakeword", 0)
                .edit().putString("phrase", "open sesame").putString("line", "old tokens")
                .remove("language").commit();
        var stored = WakeWordStore.read(context);
        assertEquals(WakeLanguage.ZH_EN, stored.language);
        assertEquals("open sesame", stored.phrase);
        assertEquals("old tokens", stored.keywordLine);
    }
}

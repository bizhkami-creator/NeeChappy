// Added for NeeChappy by poola-vii, 2026 (Apache-2.0). See NOTICE.
package com.desmond.gptwake;

import static org.junit.Assert.*;

import android.content.Context;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class HeardLogTest {
    @After
    public void tearDown() {
        HeardLog.setEnabled(false);
    }

    @Test
    public void offByDefaultAndKeepsNothingWhileOff() {
        Context context = RuntimeEnvironment.getApplication();
        assertFalse(Prefs.heardLog(context));
        assertFalse(HeardLog.isEnabled());
        HeardLog.add("チャッピー。", true);
        assertTrue(HeardLog.snapshot().isEmpty());
    }

    @Test
    public void keepsTheLastTenNewestFirstAndForgetsWhenSwitchedOff() {
        Context context = RuntimeEnvironment.getApplication();
        Prefs.setHeardLog(context, true);
        assertTrue(HeardLog.isEnabled());
        assertTrue(Prefs.heardLog(context.createDeviceProtectedStorageContext()));
        for (int i = 0; i < HeardLog.MAX + 2; i++) HeardLog.add("こんにちは" + i, false);
        HeardLog.add("ジャッピー？", true);
        HeardLog.add("   ", false);
        assertEquals(HeardLog.MAX, HeardLog.snapshot().size());
        assertTrue(HeardLog.snapshot().get(0).endsWith("✓ ジャッピー?"));
        assertTrue(HeardLog.snapshot().get(1).endsWith("✗ こんにちは11"));

        Prefs.setHeardLog(context, false);
        assertTrue(HeardLog.snapshot().isEmpty());
        HeardLog.add("チャッピー", true);
        assertTrue(HeardLog.snapshot().isEmpty());
    }
}

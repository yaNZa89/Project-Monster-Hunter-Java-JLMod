package ru.playsoftware.j2meloader.doja;

import android.content.Context;
import android.os.Build;
import android.view.KeyEvent;
import android.test.InstrumentationTestCase;

import java.nio.charset.Charset;

/**
 * Loads the supplied DoJa runtime DEX inside the JL-Mod process without
 * selecting or opening any game package.
 */
public final class DoJaRuntimeBridgeInstrumentedTest extends InstrumentationTestCase {
    public void testRuntimeClassesLoadOnApi19() throws Exception {
        for (int digit = 0; digit <= 9; digit++) {
            assertEquals(digit, DoJaRuntimeBridge.dojaKeyCode(KeyEvent.KEYCODE_0 + digit));
        }
        assertEquals(10, DoJaRuntimeBridge.dojaKeyCode(KeyEvent.KEYCODE_STAR));
        assertEquals(11, DoJaRuntimeBridge.dojaKeyCode(KeyEvent.KEYCODE_POUND));
        assertEquals(16, DoJaRuntimeBridge.dojaKeyCode(KeyEvent.KEYCODE_DPAD_LEFT));
        assertEquals(17, DoJaRuntimeBridge.dojaKeyCode(KeyEvent.KEYCODE_DPAD_UP));
        assertEquals(18, DoJaRuntimeBridge.dojaKeyCode(KeyEvent.KEYCODE_DPAD_RIGHT));
        assertEquals(19, DoJaRuntimeBridge.dojaKeyCode(KeyEvent.KEYCODE_DPAD_DOWN));
        assertEquals(20, DoJaRuntimeBridge.dojaKeyCode(KeyEvent.KEYCODE_DPAD_CENTER));
        assertEquals(32, DoJaRuntimeBridge.dojaKeyCode(KeyEvent.KEYCODE_DEL));
        assertEquals(35, DoJaRuntimeBridge.dojaKeyCode(KeyEvent.KEYCODE_MENU));
        assertEquals(0, DoJaRuntimeBridge.dojaSoftKeyIndex(KeyEvent.KEYCODE_SOFT_LEFT));
        assertEquals(1, DoJaRuntimeBridge.dojaSoftKeyIndex(KeyEvent.KEYCODE_SOFT_RIGHT));
        assertEquals(0, DoJaRuntimeBridge.dojaSoftKeyIndex(KeyEvent.KEYCODE_F1));
        assertEquals(1, DoJaRuntimeBridge.dojaSoftKeyIndex(KeyEvent.KEYCODE_F2));
        assertEquals(-1, DoJaRuntimeBridge.dojaKeyCode(KeyEvent.KEYCODE_BACK));
        assertTrue("This smoke test must run on Android 4.4/API 19 or later",
                Build.VERSION.SDK_INT >= 19);

        String originalCharset = Charset.defaultCharset().name();
        Context context = getInstrumentation().getTargetContext();
        DoJaRuntimeBridge bridge = new DoJaRuntimeBridge(context,
                (bitmap, sessionId) -> { },
                new DoJaRuntimeBridge.Listener() {
                    @Override
                    public void onStopped() {
                    }

                    @Override
                    public void onError(Throwable error) {
                        fail(error == null ? "Unexpected DoJa runtime error"
                                : error.toString());
                    }
                });
        try {
            assertTrue(bridge.verifyRuntimeClasses());
            assertEquals("DoJa smoke test must restore the host default charset",
                    originalCharset, Charset.defaultCharset().name());
        } finally {
            bridge.close();
        }
    }
}

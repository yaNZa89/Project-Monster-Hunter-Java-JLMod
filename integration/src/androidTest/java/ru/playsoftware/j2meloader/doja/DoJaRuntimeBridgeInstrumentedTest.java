package ru.playsoftware.j2meloader.doja;

import android.content.Context;
import android.os.Build;
import android.test.InstrumentationTestCase;

import java.nio.charset.Charset;

/**
 * Loads the supplied DoJa runtime DEX inside the JL-Mod process without
 * selecting or opening any game package.
 */
public final class DoJaRuntimeBridgeInstrumentedTest extends InstrumentationTestCase {
    public void testRuntimeClassesLoadOnApi19() throws Exception {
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

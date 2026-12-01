package com.yanza89.monsterhunter;

import javax.microedition.midlet.MIDlet;
import javax.microedition.lcdui.Display;

/** MIDP entry point for the rebuild. Original DoJa bytecode is not launched here. */
public final class MHMidlet extends MIDlet {
    private MHCanvas canvas;

    public void startApp() {
        if (canvas == null) {
            canvas = new MHCanvas();
        }
        Display.getDisplay(this).setCurrent(canvas);
        canvas.resumeGame();
    }

    public void pauseApp() {
        if (canvas != null) {
            canvas.pauseGame();
        }
    }

    public void destroyApp(boolean unconditional) {
        if (canvas != null) {
            canvas.pauseGame();
            canvas = null;
        }
    }
}

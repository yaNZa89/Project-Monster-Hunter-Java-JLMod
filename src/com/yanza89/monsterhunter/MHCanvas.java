package com.yanza89.monsterhunter;

import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Graphics;

/**
 * Temporary input/display diagnostic only.
 * Replace with the actual game loop after renderer and asset formats are validated.
 */
public final class MHCanvas extends Canvas {
    private boolean paused = true;
    private int lastKeyCode;

    public MHCanvas() {
        setFullScreenMode(true);
    }

    public void resumeGame() {
        paused = false;
        repaint();
    }

    public void pauseGame() {
        paused = true;
    }

    protected void paint(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        g.setColor(0x000000);
        g.fillRect(0, 0, w, h);
        g.setColor(0xFFFFFF);
        g.drawString("MONSTER HUNTER i", w / 2, 12, Graphics.TOP | Graphics.HCENTER);
        g.drawString("MIDP 2.0 / CLDC 1.1", w / 2, 34, Graphics.TOP | Graphics.HCENTER);
        g.drawString("Key code: " + lastKeyCode, 4, h - 28, Graphics.BOTTOM | Graphics.LEFT);
        g.drawString(paused ? "PAUSED" : "PORT BOOTSTRAP ONLY", w / 2, h - 8,
                     Graphics.BOTTOM | Graphics.HCENTER);
    }

    protected void keyPressed(int keyCode) {
        lastKeyCode = keyCode;
        repaint();
    }

    protected void keyRepeated(int keyCode) {
        lastKeyCode = keyCode;
        repaint();
    }

    protected void keyReleased(int keyCode) {
        lastKeyCode = 0;
        repaint();
    }
}

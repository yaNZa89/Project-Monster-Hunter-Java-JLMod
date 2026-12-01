package ru.playsoftware.j2meloader.doja;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/**
 * JL-Mod-owned frame target for the embedded DoJa runtime.
 *
 * The DoJa presenter supplies the runtime's existing Android Bitmap. This
 * view only scales and displays that bitmap; it does not read pixels back or
 * allocate a second full-frame bitmap.
 */
public final class DoJaFrameView extends View {
    private final Paint paint = new Paint();
    private volatile Bitmap frame;
    private volatile int frameSessionId = -1;

    public DoJaFrameView(Context context) {
        super(context);
        setBackgroundColor(Color.BLACK);
        paint.setFilterBitmap(false);
        paint.setAntiAlias(false);
        setFocusable(true);
        setFocusableInTouchMode(true);
    }

    public void present(Bitmap bitmap) {
        present(bitmap, -1);
    }

    public void present(Bitmap bitmap, int sessionId) {
        if (bitmap == null || bitmap.isRecycled()) {
            return;
        }
        frameSessionId = sessionId;
        frame = bitmap;
        postInvalidate();
    }

    public int getFrameSessionId() {
        return frameSessionId;
    }

    public void clearFrame() {
        frame = null;
        frameSessionId = -1;
        postInvalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(Color.BLACK);
        Bitmap current = frame;
        if (current == null || current.isRecycled()
                || current.getWidth() <= 0 || current.getHeight() <= 0
                || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }

        float scale = Math.min(
                (float) getWidth() / current.getWidth(),
                (float) getHeight() / current.getHeight());
        float width = current.getWidth() * scale;
        float height = current.getHeight() * scale;
        float left = (getWidth() - width) * 0.5f;
        float top = (getHeight() - height) * 0.5f;
        RectF destination = new RectF(left, top, left + width, top + height);
        canvas.drawBitmap(current, null, destination, paint);
    }
}

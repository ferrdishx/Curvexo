package com.motionlab.tuning;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.View;
import android.view.animation.PathInterpolator;
import java.util.Arrays;

public final class GridPreview extends View {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF area = new RectF();
    private final boolean compare;
    private final boolean shrink;
    private final PathInterpolator baseline = new PathInterpolator(.2f, 0, .65f, 1);
    private PathInterpolator tuned = baseline;
    private long start;
    private boolean active = true;
    private String playback = "auto";
    private boolean tapped;

    public void setPreviewPlayback(String mode) {
        if (playback.equals(mode)) return;
        playback = mode;
        tapped = false;
        replay();
    }

    private final float[] values;
    private final int background, grid, primary, reference;
    private final boolean fade;
    private final boolean gesture;
    private final int mode;
    private boolean fadeReturn;
    private PathInterpolator returnCurve;

    public GridPreview(Context context, int mode, float[] values, int background,
            int grid, int primary, int reference, String description) {
        super(context);
        this.values = values.clone();
        this.compare = mode != 0;
        this.shrink = mode == 1;
        this.fade = mode == 3;
        this.mode = mode;
        this.gesture = mode >= 4;
        this.background = background;
        this.grid = grid;
        this.primary = primary;
        this.reference = reference;
        setContentDescription(description);
        setClickable(true);
        setFocusable(true);
    }

    public void update(float[] updated) {
        if (Arrays.equals(values, updated)) return;
        boolean curveChanged = values[4] != updated[4] || values[5] != updated[5]
                || values[6] != updated[6] || values[7] != updated[7];
        boolean fadeCurveChanged = values[11] != updated[11] || values[12] != updated[12]
                || values[13] != updated[13] || values[14] != updated[14];
        System.arraycopy(updated, 0, values, 0, values.length);
        if (gesture) {
            if (fadeCurveChanged) updateReturnCurve();
            if (curveChanged) tuned = new PathInterpolator(values[4], values[5], values[6], values[7]);
            invalidate();
        } else replay();
    }

    public void setReturnFade(boolean enabled) {
        if (fadeReturn == enabled) return;
        fadeReturn = enabled;
        invalidate();
    }

    private void updateReturnCurve() {
        returnCurve = new PathInterpolator(values[11], values[12], values[13], values[14]);
    }

    public void setPlaybackActive(boolean enabled) {
        if (active == enabled) return;
        active = enabled;
        if (enabled) replay();
    }

    public void replay() {
        int offset = fade ? 11 : 4;
        if (compare) tuned = new PathInterpolator(values[offset], values[offset + 1],
                values[offset + 2], values[offset + 3]);
        if (gesture) updateReturnCurve();
        start = SystemClock.uptimeMillis();
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        area.set(dp(2), dp(2), getWidth() - dp(2), getHeight() - dp(2));
        paint.setColor(background);
        c.drawRoundRect(area, dp(16), dp(16), paint);
        long elapsed = Math.max(0, SystemClock.uptimeMillis() - start);
        if (!"auto".equals(playback) && !tapped) elapsed = 0;
        long animationMs = gesture ? (mode == 4 ? 2240 : mode == 5 ? Math.max(500, (long) values[10]) : 1160) : shrink || !compare ? 1450 : fade ? 750 : Math.max(500, (long) values[10]);
        long cycleMs = animationMs + 420;
        if (tapped && elapsed >= animationMs) tapped = false;
        long phase = !"auto".equals(playback) ? Math.min(elapsed, animationMs - 1) : elapsed % cycleMs;
        float seconds = phase / 1000f;
        if (active && ("auto".equals(playback) || tapped) && isShown() && getWindowVisibility() == VISIBLE) {
            if (phase < animationMs) postInvalidateOnAnimation();
            else postInvalidateDelayed(cycleMs - phase);
        }
        float w = area.width(), h = area.height(), cx = area.centerX(), cy = area.centerY();
        paint.setColor(grid);
        for (int i = 1; i < 10; i++) {
            float x = area.left + w * i / 10;
            float y = area.top + h * i / 10;
            c.drawLine(x, area.top + dp(8), x, area.bottom - dp(8), paint);
            c.drawLine(area.left + dp(8), y, area.right - dp(8), y, paint);
        }
        if (gesture) {
            drawGesture(c, area.left + w * .25f, cy, w, seconds, true);
            drawGesture(c, area.left + w * .75f, cy, w, seconds, false);
            return;
        }
        if (compare) {
            if (shrink) {
                float normal = Math.max(0, displacement(seconds, .82f, 260));
                float adjusted = Math.max(0, displacement(seconds, values[8], values[9]));
                block(c, area.left + w * .25f, cy, dp(13) + dp(36) * normal, reference);
                block(c, area.left + w * .75f, cy, dp(13) + dp(36) * adjusted, primary);
                return;
            }
            float t = Math.min(1, seconds / (fade ? .75f : values[10] / 1000f));
            if (fade) {
                float a = 1 - baseline.getInterpolation(Math.min(1, t / .85f));
                float b = 1 - tuned.getInterpolation(Math.min(1, t / values[15]));
                block(c, area.left + w * .25f, cy, dp(33), (reference & 0xffffff) | ((int)(255*a) << 24));
                block(c, area.left + w * .75f, cy, dp(33), (primary & 0xffffff) | ((int)(255*b) << 24));
                return;
            }
            block(c, area.left + w * .25f, cy, dp(13) + dp(36) * baseline.getInterpolation(Math.min(1, seconds / .5f)), reference);
            block(c, area.left + w * .75f, cy, dp(13) + dp(36) * tuned.getInterpolation(t), primary);
        } else {
            float x = Math.abs(displacement(seconds, values[0], values[2]));
            float y = Math.abs(displacement(seconds, values[1], values[3]));
            paint.setColor((primary & 0xffffff) | ((int) (32 + 105 * Math.max(x, y)) << 24));
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(2));
            c.drawOval(cx - dp(25 + x * 28), cy - dp(25 + y * 28),
                    cx + dp(25 + x * 28), cy + dp(25 + y * 28), paint);
            paint.setStyle(Paint.Style.FILL);
            block(c, cx, cy, dp(21), primary);
        }
    }

    private void drawGesture(Canvas canvas, float x, float y, float width,
            float time, boolean standard) {
        float radius = Math.min(dp(42), width * .18f);
        float openSeconds = standard ? .5f : values[10] / 1000f;
        float returnTime = mode == 6 ? time : mode == 5 ? -1 : time - 1.08f;
        float progress = (standard ? baseline : tuned).getInterpolation(
                Math.max(0, Math.min(1, time / openSeconds)));
        float travelX = progress;
        float travelY = progress;
        if (returnTime >= 0) {
            progress = Math.max(0, displacement(returnTime,
                    standard ? .82f : values[8], standard ? 260 : values[9]));
            travelX = displacement(returnTime, standard ? .82f : values[0],
                    standard ? 170 : values[2]);
            travelY = displacement(returnTime, standard ? .78f : values[1],
                    standard ? 170 : values[3]);
        }
        int color = standard ? reference : primary;
        float extent = dp(10) + (radius - dp(10)) * progress;
        if (returnTime >= 0) {
            paint.setColor((color & 0xffffff) | ((int) (75 * Math.max(Math.abs(travelX), Math.abs(travelY))) << 24));
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1));
            canvas.drawOval(x - extent - dp(7) * Math.abs(travelX),
                    y - extent - dp(7) * Math.abs(travelY),
                    x + extent + dp(7) * Math.abs(travelX),
                    y + extent + dp(7) * Math.abs(travelY), paint);
            paint.setStyle(Paint.Style.FILL);
        }
        if (returnTime >= 0 && !standard && fadeReturn) {
            block(canvas, x, y, Math.min(extent, dp(10)), color);
            float alpha = 1 - returnCurve.getInterpolation(Math.min(1, returnTime / (.75f * values[15])));
            block(canvas, x, y, extent, (color & 0xffffff) | ((int) (255 * alpha) << 24));
        } else block(canvas, x, y, extent, color);
    }

    private void block(Canvas canvas, float x, float y, float radius, int color) {
        paint.setColor(color);
        canvas.drawRoundRect(x-radius, y-radius, x+radius, y+radius, dp(11), dp(11), paint);
    }

    private float displacement(float seconds, float damping, float stiffness) {
        double omega = Math.sqrt(stiffness);
        if (damping >= .999) return (float) (Math.exp(-omega * seconds) * (1 + omega * seconds));
        double decay = omega * damping;
        double frequency = omega * Math.sqrt(1 - damping * damping);
        return (float) (Math.exp(-decay * seconds) * (Math.cos(frequency * seconds)
                + decay / frequency * Math.sin(frequency * seconds)));
    }

    private int dp(float x) {
        return Math.round(x * getResources().getDisplayMetrics().density);
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (visibility == VISIBLE && active) invalidate();
    }

    @Override public boolean performClick() {
        super.performClick();
        if ("paused".equals(playback)) return true;
        tapped = true;
        replay();
        return true;
    }

}

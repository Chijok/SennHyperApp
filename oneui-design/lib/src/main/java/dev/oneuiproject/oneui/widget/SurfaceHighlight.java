package dev.oneuiproject.oneui.widget;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;

/** Draws the same top-lit edge on solid and blurred surfaces. */
final class SurfaceHighlight {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF edge = new RectF();

    SurfaceHighlight(float density) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1f, density * .75f));
    }

    void draw(Canvas canvas, Rect bounds, float radius, int alpha) {
        if (bounds.isEmpty() || alpha == 0) return;
        if (edge.top != bounds.top + paint.getStrokeWidth() / 2f
                || edge.bottom != bounds.bottom - paint.getStrokeWidth() / 2f
                || paint.getShader() == null) {
            paint.setShader(new LinearGradient(0, bounds.top, 0, bounds.bottom,
                    0x33ffffff, 0x00ffffff, Shader.TileMode.CLAMP));
        }
        float inset = paint.getStrokeWidth() / 2f;
        edge.set(bounds);
        edge.inset(inset, inset);
        float rounded = Math.max(0, Math.min(radius, bounds.height() / 2f) - inset);
        paint.setAlpha(alpha);
        canvas.drawRoundRect(edge, rounded, rounded, paint);
    }
}

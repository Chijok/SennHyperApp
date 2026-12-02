package dev.oneuiproject.oneui.widget;

import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;

/** Rounded fill with the One UI surface highlight, including when inflated from XML. */
public final class HighlightedSurfaceDrawable extends GradientDrawable {
    private SurfaceHighlight highlight;
    private float radius;
    private int verticalPadding;

    /** Required for drawable XML inflation. */
    public HighlightedSurfaceDrawable() { }

    public HighlightedSurfaceDrawable(int color, float radius, float density) {
        setColor(color);
        setCornerRadius(radius);
        this.radius = radius;
        highlight = new SurfaceHighlight(density);
    }

    @Override public void inflate(@NonNull Resources resources, @NonNull XmlPullParser parser,
            @NonNull AttributeSet attrs, @Nullable Resources.Theme theme)
            throws IOException, XmlPullParserException {
        int[] attributes = {android.R.attr.padding, android.R.attr.radius};
        TypedArray values = theme == null ? resources.obtainAttributes(attrs, attributes)
                : theme.obtainStyledAttributes(attrs, attributes, 0, 0);
        try {
            verticalPadding = values.getDimensionPixelSize(0, 0);
            radius = values.getDimension(1, 0);
        } finally {
            values.recycle();
        }
        // Let GradientDrawable defer resolving theme attributes until Android applies the theme.
        super.inflate(resources, parser, attrs, theme);
        setCornerRadius(radius);
        highlight = new SurfaceHighlight(resources.getDisplayMetrics().density);
    }

    @Override public void draw(@NonNull Canvas canvas) {
        super.draw(canvas);
        if (highlight != null) highlight.draw(canvas, getBounds(), radius, getAlpha());
    }

    @Override public boolean getPadding(@NonNull Rect padding) {
        padding.set(0, verticalPadding, 0, verticalPadding);
        return verticalPadding != 0;
    }

    @Override public @Nullable ConstantState getConstantState() {
        // GradientDrawable's state recreates a plain GradientDrawable and drops the highlight.
        return null;
    }
}

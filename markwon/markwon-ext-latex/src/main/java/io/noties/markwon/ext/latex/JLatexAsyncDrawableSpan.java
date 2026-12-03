package io.noties.markwon.ext.latex;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;

import org.scilab.forge.jlatexmath.TeXIcon;

import io.noties.markwon.core.MarkwonTheme;
import io.noties.markwon.image.AsyncDrawableSpan;
import io.noties.markwon.utils.SpanUtils;
import ru.noties.jlatexmath.JLatexMathDrawable;
import ru.noties.jlatexmath.awt.Color;

/**
 * @since 4.3.0
 */
public class JLatexAsyncDrawableSpan extends AsyncDrawableSpan {

    static final int SELECTION_COLOR = 0xFFEFEDFF;
    static final int ERROR_COLOR = 0xFFD14343;

    private final JLatextAsyncDrawable drawable;
    private final int color;
    private boolean appliedTextColor;
    private boolean highlighted;

    public JLatexAsyncDrawableSpan(
            @NonNull MarkwonTheme theme,
            @NonNull JLatextAsyncDrawable drawable,
            @ColorInt int color) {
        super(theme, drawable, ALIGN_CENTER, false);
        this.drawable = drawable;
        this.color = color;
        // if color is not 0 -> then no need to apply text color
        this.appliedTextColor = color != 0;
    }

    public void setHighlighted(boolean highlighted) {
        this.highlighted = highlighted;
    }

    @NonNull
    public String latex() {
        return drawable.getDestination();
    }

    @Override
    public void draw(@NonNull Canvas canvas, CharSequence text, int start, int end, float x, int top, int y, int bottom, @NonNull Paint paint) {
        if (drawable.isFailed()) {
            drawSource(canvas, text, start, end, x, y, paint, true);
            return;
        }
        if (highlighted && drawable.hasResult()) {
            drawable.initWithKnownDimensions(SpanUtils.width(canvas, text), paint.getTextSize());
            final Rect bounds = drawable.getBounds();
            final int formulaTop = bottom - bounds.bottom
                    - ((bottom - top - bounds.height()) / 2);
            drawSelection(canvas, x, formulaTop, x + bounds.width(), formulaTop + bounds.height(), paint);
        }
        if (!appliedTextColor && drawable.hasResult()) {
            // it is important to check for type (in case of an error, or custom placeholder or whatever
            //  this result can be of other type)
            final Drawable drawableResult = drawable.getResult();
            if (drawableResult instanceof JLatexMathDrawable) {
                final JLatexMathDrawable result = (JLatexMathDrawable) drawableResult;
                final TeXIcon icon = result.icon();
                icon.setForeground(new Color(paint.getColor()));
                appliedTextColor = true;
            }
        }
        super.draw(canvas, text, start, end, x, top, y, bottom, paint);
    }

    @NonNull
    public JLatextAsyncDrawable drawable() {
        return drawable;
    }

    @ColorInt
    public int color() {
        return color;
    }

    void drawSource(
            @NonNull Canvas canvas,
            CharSequence text,
            int start,
            int end,
            float x,
            int y,
            @NonNull Paint paint,
            boolean error) {
        if (highlighted) {
            final float width = paint.measureText(text, start, end);
            final Paint.FontMetrics metrics = paint.getFontMetrics();
            drawSelection(canvas, x, y + metrics.ascent, x + width, y + metrics.descent, paint);
        }
        final int previous = paint.getColor();
        if (error) {
            paint.setColor(ERROR_COLOR);
        }
        canvas.drawText(text, start, end, x, y, paint);
        paint.setColor(previous);
    }

    void drawSelection(
            @NonNull Canvas canvas,
            float left,
            float top,
            float right,
            float bottom,
            @NonNull Paint paint) {
        final int previous = paint.getColor();
        final Paint.Style style = paint.getStyle();
        paint.setColor(SELECTION_COLOR);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawRoundRect(new RectF(left, top, right, bottom), 8F, 8F, paint);
        paint.setStyle(style);
        paint.setColor(previous);
    }
}

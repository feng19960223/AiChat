package io.noties.markwon.ext.latex;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;

import androidx.annotation.ColorInt;
import androidx.annotation.IntRange;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.noties.markwon.core.MarkwonTheme;
import io.noties.markwon.utils.SpanUtils;

/**
 * 行内公式按数学基线对齐，上下标留在自己的高度里，不把整段文字撑成上下对称的图片。
 */
class JLatexInlineAsyncDrawableSpan extends JLatexAsyncDrawableSpan {

    private final JLatextAsyncDrawable drawable;

    JLatexInlineAsyncDrawableSpan(@NonNull MarkwonTheme theme, @NonNull JLatextAsyncDrawable drawable, @ColorInt int color) {
        super(theme, drawable, color);
        this.drawable = drawable;
    }

    @Override
    public int getSize(
            @NonNull Paint paint,
            CharSequence text,
            @IntRange(from = 0) int start,
            @IntRange(from = 0) int end,
            @Nullable Paint.FontMetricsInt fm) {

        if (!drawable.hasResult()) {
            return (int) (paint.measureText(text, start, end) + .5F);
        }

        final Rect rect = drawable.getBounds();
        if (fm != null) {
            final int height = Math.max(rect.height(), 0);
            final int depth = Math.min(Math.max(drawable.baselineDepth(), 0), height);
            final int above = height - depth;
            fm.ascent = -above;
            fm.descent = depth;
            fm.top = fm.ascent;
            fm.bottom = depth;
        }
        return rect.right;
    }

    @Override
    public void draw(@NonNull Canvas canvas, CharSequence text, int start, int end, float x, int top, int y, int bottom, @NonNull Paint paint) {
        drawable.initWithKnownDimensions(SpanUtils.width(canvas, text), paint.getTextSize());

        if (drawable.isFailed() || !drawable.hasResult()) {
            drawSource(canvas, text, start, end, x, y, paint, drawable.isFailed());
            return;
        }

        final Rect rect = drawable.getBounds();
        final int height = Math.max(rect.height(), 0);
        final int depth = Math.min(Math.max(drawable.baselineDepth(), 0), height);
        final int formulaTop = y - (height - depth);
        drawSelection(canvas, x, formulaTop, x + rect.width(), formulaTop + height, paint);

        final int save = canvas.save();
        try {
            canvas.translate(x, formulaTop);
            drawable.draw(canvas);
        } finally {
            canvas.restoreToCount(save);
        }
    }
}

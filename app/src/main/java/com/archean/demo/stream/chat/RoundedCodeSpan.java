package com.archean.demo.stream.chat;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.text.style.ReplacementSpan;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * 行内代码：浅紫底、圆角，左右留出空隙，不把整行行高撑开。
 */
public class RoundedCodeSpan extends ReplacementSpan {

    private static final int TEXT_COLOR = 0xFF8548B8;
    private static final int BACKGROUND_COLOR = 0xFFF2EFF8;

    private final float textSize;
    private final float paddingHorizontal;
    private final float paddingVertical;
    private final float radius;
    private final RectF rect = new RectF();

    public RoundedCodeSpan(float textSize, float paddingHorizontal, float paddingVertical, float radius) {
        this.textSize = textSize;
        this.paddingHorizontal = paddingHorizontal;
        this.paddingVertical = paddingVertical;
        this.radius = radius;
    }

    @Override
    public int getSize(@NonNull Paint paint, CharSequence text, int start, int end, @Nullable Paint.FontMetricsInt fm) {
        float previousSize = paint.getTextSize();
        Typeface previousTypeface = paint.getTypeface();
        apply(paint);
        int width = Math.round(paint.measureText(text, start, end) + paddingHorizontal * 2f);
        if (fm != null) {
            Paint.FontMetricsInt metrics = paint.getFontMetricsInt();
            fm.ascent = metrics.ascent;
            fm.descent = metrics.descent;
            fm.top = metrics.top;
            fm.bottom = metrics.bottom;
        }
        paint.setTextSize(previousSize);
        paint.setTypeface(previousTypeface);
        return width;
    }

    @Override
    public void draw(@NonNull Canvas canvas, CharSequence text, int start, int end, float x, int top, int y, int bottom, @NonNull Paint paint) {
        float previousSize = paint.getTextSize();
        Typeface previousTypeface = paint.getTypeface();
        int previousColor = paint.getColor();
        apply(paint);
        float textWidth = paint.measureText(text, start, end);
        float boxTop = y + paint.ascent() - paddingVertical;
        float boxBottom = y + paint.descent() + paddingVertical;
        rect.set(x, boxTop, x + textWidth + paddingHorizontal * 2f, boxBottom);
        paint.setColor(BACKGROUND_COLOR);
        canvas.drawRoundRect(rect, radius, radius, paint);
        paint.setColor(TEXT_COLOR);
        canvas.drawText(text, start, end, x + paddingHorizontal, y, paint);
        paint.setTextSize(previousSize);
        paint.setTypeface(previousTypeface);
        paint.setColor(previousColor);
    }

    private void apply(@NonNull Paint paint) {
        paint.setAntiAlias(true);
        paint.setTypeface(Typeface.MONOSPACE);
        paint.setTextSize(textSize);
        paint.setFakeBoldText(false);
        if (paint instanceof TextPaint) {
            ((TextPaint) paint).setUnderlineText(false);
        }
    }
}

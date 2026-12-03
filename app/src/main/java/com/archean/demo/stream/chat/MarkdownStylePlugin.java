package com.archean.demo.stream.chat;

import android.graphics.Typeface;
import android.text.style.ForegroundColorSpan;

import androidx.annotation.NonNull;

import org.commonmark.node.Code;
import org.commonmark.node.StrongEmphasis;

import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.MarkwonSpansFactory;
import io.noties.markwon.core.MarkwonTheme;

/**
 * 回复正文的字号、颜色和行内代码。标题、引用、代码块容器在各自的布局里。
 */
public class MarkdownStylePlugin extends AbstractMarkwonPlugin {

    private final float codeTextSize;
    private final float codePaddingHorizontal;
    private final float codePaddingVertical;
    private final float codeRadius;
    private final int blockMargin;
    private final int bulletStrokeWidth;

    public MarkdownStylePlugin(
            float codeTextSize,
            float codePaddingHorizontal,
            float codePaddingVertical,
            float codeRadius,
            int blockMargin,
            int bulletStrokeWidth) {
        this.codeTextSize = codeTextSize;
        this.codePaddingHorizontal = codePaddingHorizontal;
        this.codePaddingVertical = codePaddingVertical;
        this.codeRadius = codeRadius;
        this.blockMargin = blockMargin;
        this.bulletStrokeWidth = bulletStrokeWidth;
    }

    @Override
    public void configureTheme(@NonNull MarkwonTheme.Builder builder) {
        builder
                .linkColor(0xFF6558F5)
                .isLinkUnderlined(true)
                .blockMargin(blockMargin)
                .blockQuoteWidth(0)
                .blockQuoteColor(0xFF6558F5)
                .listItemColor(0xFF343A40)
                .bulletListItemStrokeWidth(bulletStrokeWidth)
                .codeTextColor(0xFF8548B8)
                .codeBackgroundColor(0xFFF2EFF8)
                .codeTextSize((int) codeTextSize)
                .codeTypeface(Typeface.MONOSPACE)
                .headingBreakHeight(0)
                .headingTextSizeMultipliers(new float[]{
                        28f / 16f,
                        24f / 16f,
                        20f / 16f,
                        18f / 16f,
                        16f / 16f,
                        15f / 16f
                })
                .thematicBreakColor(0xFFE8EAF0)
                .thematicBreakHeight(1);
    }

    @Override
    public void configureSpansFactory(@NonNull MarkwonSpansFactory.Builder builder) {
        builder.setFactory(Code.class, (configuration, props) -> new RoundedCodeSpan(
                codeTextSize,
                codePaddingHorizontal,
                codePaddingVertical,
                codeRadius));
        builder.appendFactory(StrongEmphasis.class, (configuration, props) -> new ForegroundColorSpan(0xFF202124));
    }
}

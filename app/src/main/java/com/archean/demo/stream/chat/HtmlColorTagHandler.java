package com.archean.demo.stream.chat;

import android.graphics.Color;
import android.text.style.ForegroundColorSpan;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Arrays;
import java.util.Collection;

import io.noties.markwon.MarkwonConfiguration;
import io.noties.markwon.RenderProps;
import io.noties.markwon.html.HtmlTag;
import io.noties.markwon.html.tag.SimpleTagHandler;

/**
 * 让 {@code span}、{@code font} 的文字颜色生效。
 */
public class HtmlColorTagHandler extends SimpleTagHandler {

    @Nullable
    @Override
    public Object getSpans(@NonNull MarkwonConfiguration configuration,
                           @NonNull RenderProps renderProps,
                           @NonNull HtmlTag tag) {
        String raw = tag.attributes().get("color");
        if (raw == null || raw.trim().isEmpty()) {
            raw = colorFromStyle(tag.attributes().get("style"));
        }
        Integer color = parseColor(raw);
        if (color == null) {
            return null;
        }
        return new ForegroundColorSpan(color);
    }

    @NonNull
    @Override
    public Collection<String> supportedTags() {
        return Arrays.asList("span", "font");
    }

    @Nullable
    private static String colorFromStyle(@Nullable String style) {
        if (style == null) {
            return null;
        }
        for (String part : style.split(";")) {
            String item = part.trim();
            if (item.regionMatches(true, 0, "color:", 0, 6)) {
                return item.substring(6).trim();
            }
        }
        return null;
    }

    @Nullable
    private static Integer parseColor(@Nullable String raw) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim();
        if (value.isEmpty()) {
            return null;
        }
        try {
            return Color.parseColor(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}

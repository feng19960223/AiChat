package io.noties.markwon.syntax;

import androidx.annotation.NonNull;

/**
 * 深色代码块上的柔和高亮。未单独上色的文字用代码块 TextView 的浅色。
 */
public class ChatCodeTheme extends Prism4jThemeBase {

    @NonNull
    @Override
    protected ColorHashMap init() {
        return new ColorHashMap()
                .add(0xFF9299A5, "comment", "prolog", "doctype", "cdata")
                .add(0xFFD7C4F5, "keyword", "atrule", "important", "bold")
                .add(0xFFB7E1C1, "string", "char", "inserted", "attr-value")
                .add(0xFFF0C4B0, "number", "boolean", "constant", "symbol", "regex")
                .add(0xFFB7C7F5, "function", "class-name", "builtin")
                .add(0xFFE8EAF0, "operator", "punctuation", "property", "tag", "selector", "attr-name", "variable");
    }

    @Override
    public int background() {
        return 0xFF191C24;
    }

    @Override
    public int textColor() {
        return 0xFFE8EAF0;
    }
}

package com.archean.demo.stream.chat;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;

import org.commonmark.node.FencedCodeBlock;
import org.commonmark.node.IndentedCodeBlock;
import org.commonmark.node.Node;

import io.noties.markwon.Markwon;
import io.noties.markwon.recycler.MarkwonAdapter;
import io.noties.markwon.syntax.ChatCodeTheme;
import io.noties.markwon.syntax.Prism4jSyntaxHighlight;
import io.noties.prism4j.Prism4j;

/**
 * 深色圆角代码块。直接放原文和高亮 span，不走会把字涂掉的代码块背景 span。
 */
public class CodeBlockEntry extends MarkwonAdapter.Entry<Node, CodeBlockEntry.Holder> {

    private static final int TEXT_COLOR = 0xFFE8EAF0;

    private final Prism4j prism4j;
    private final ChatCodeTheme theme = new ChatCodeTheme();

    public CodeBlockEntry(@NonNull Prism4j prism4j) {
        this.prism4j = prism4j;
    }

    @NonNull
    @Override
    public Holder createHolder(@NonNull LayoutInflater inflater, @NonNull ViewGroup parent) {
        return new Holder(inflater.inflate(com.archean.demo.stream.R.layout.view_code_block, parent, false));
    }

    @Override
    public void bindHolder(@NonNull Markwon markwon, @NonNull Holder holder, @NonNull Node node) {
        final String info;
        final String literal;
        if (node instanceof FencedCodeBlock) {
            FencedCodeBlock block = (FencedCodeBlock) node;
            info = block.getInfo();
            literal = block.getLiteral();
        } else if (node instanceof IndentedCodeBlock) {
            info = null;
            literal = ((IndentedCodeBlock) node).getLiteral();
        } else {
            info = null;
            literal = "";
        }
        final String shown = withoutTrailingLineBreak(literal);
        final String language = info == null ? "" : info.trim();
        if (language.isEmpty()) {
            holder.languageView.setVisibility(View.GONE);
        } else {
            holder.languageView.setVisibility(View.VISIBLE);
            holder.languageView.setText(language);
        }
        holder.copyView.setText("复制");
        holder.codeView.setTag(shown);
        holder.codeView.setTextColor(TEXT_COLOR);
        if (language.isEmpty()) {
            holder.codeView.setText(shown);
        } else {
            holder.codeView.setText(Prism4jSyntaxHighlight.create(prism4j, theme).highlight(language, shown));
        }
    }

    @NonNull
    static String withoutTrailingLineBreak(String code) {
        if (code == null || code.isEmpty()) {
            return "";
        }
        if (code.endsWith("\r\n")) {
            return code.substring(0, code.length() - 2);
        }
        if (code.endsWith("\n") || code.endsWith("\r")) {
            return code.substring(0, code.length() - 1);
        }
        return code;
    }

    static class Holder extends MarkwonAdapter.Holder {

        final TextView languageView;
        final TextView copyView;
        final TextView codeView;

        Holder(@NonNull View itemView) {
            super(itemView);
            languageView = itemView.findViewById(com.archean.demo.stream.R.id.code_language);
            copyView = itemView.findViewById(com.archean.demo.stream.R.id.code_copy);
            codeView = itemView.findViewById(com.archean.demo.stream.R.id.code_text);
            codeView.setTextColor(TEXT_COLOR);
            copyView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Object tag = codeView.getTag();
                    String value = tag == null ? "" : String.valueOf(tag);
                    ClipboardManager clipboard = (ClipboardManager) v.getContext()
                            .getSystemService(Context.CLIPBOARD_SERVICE);
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(ClipData.newPlainText("code", value));
                        copyView.setText("已复制");
                    }
                }
            });
        }
    }
}

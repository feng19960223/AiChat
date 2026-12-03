package com.archean.demo.stream.chat;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;

import org.commonmark.node.ThematicBreak;

import io.noties.markwon.Markwon;
import io.noties.markwon.recycler.MarkwonAdapter;

/** 1dp 浅色分割线，上下留 16dp。 */
public class ThematicBreakEntry extends MarkwonAdapter.Entry<ThematicBreak, ThematicBreakEntry.Holder> {

    @NonNull
    @Override
    public Holder createHolder(@NonNull LayoutInflater inflater, @NonNull ViewGroup parent) {
        return new Holder(inflater.inflate(com.archean.demo.stream.R.layout.view_markdown_rule, parent, false));
    }

    @Override
    public void bindHolder(@NonNull Markwon markwon, @NonNull Holder holder, @NonNull ThematicBreak node) {
    }

    static class Holder extends MarkwonAdapter.Holder {
        Holder(@NonNull View itemView) {
            super(itemView);
        }
    }
}

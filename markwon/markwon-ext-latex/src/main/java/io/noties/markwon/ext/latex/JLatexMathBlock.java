package io.noties.markwon.ext.latex;

import org.commonmark.node.CustomBlock;

public class JLatexMathBlock extends CustomBlock {

    private String latex;
    private boolean closed;

    public String latex() {
        return latex;
    }

    public void latex(String latex) {
        this.latex = latex;
    }

    /**
     * 结束符已经出现。流式输出里未闭合的公式先当普通文本，避免半截公式反复解析失败把高度打成 0。
     */
    public boolean isClosed() {
        return closed;
    }

    public void setClosed(boolean closed) {
        this.closed = closed;
    }

    @Override
    public String toString() {
        return "JLatexMathBlock{closed=" + closed + ",latex=" + latex + "}";
    }
}

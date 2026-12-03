package io.noties.markwon.recycler;

import android.util.SparseArray;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;

import org.commonmark.node.Code;
import org.commonmark.node.FencedCodeBlock;
import org.commonmark.node.HtmlBlock;
import org.commonmark.node.HtmlInline;
import org.commonmark.node.IndentedCodeBlock;
import org.commonmark.node.Node;

import java.util.Collections;
import java.util.List;

import io.noties.markwon.Markwon;
import io.noties.markwon.MarkwonReducer;

class MarkwonAdapterImpl extends MarkwonAdapter {

    private final SparseArray<Entry<Node, Holder>> entries;
    private final Entry<Node, Holder> defaultEntry;
    private final MarkwonReducer reducer;

    private LayoutInflater layoutInflater;

    private Markwon markwon;
    private List<Node> nodes;

    @SuppressWarnings("WeakerAccess")
    MarkwonAdapterImpl(
            @NonNull SparseArray<Entry<Node, Holder>> entries,
            @NonNull Entry<Node, Holder> defaultEntry,
            @NonNull MarkwonReducer reducer) {
        this.entries = entries;
        this.defaultEntry = defaultEntry;
        this.reducer = reducer;

        // 每次解析都会得到新的 Node 对象。稳定 id 用 hashCode 的话，未变化的块也会被当成新项重绑。
        setHasStableIds(false);
    }

    @Override
    public void setMarkdown(@NonNull Markwon markwon, @NonNull String markdown) {
        setParsedMarkdown(markwon, markwon.parse(markdown));
    }

    @Override
    public void setParsedMarkdown(@NonNull Markwon markwon, @NonNull Node document) {
        setParsedMarkdown(markwon, reducer.reduce(document));
    }

    @Override
    public void setParsedMarkdown(@NonNull Markwon markwon, @NonNull List<Node> nodes) {
        final List<Node> previous = this.nodes;

        defaultEntry.clear();

        for (int i = 0, size = entries.size(); i < size; i++) {
            entries.valueAt(i).clear();
        }

        this.markwon = markwon;
        this.nodes = nodes;

        if (!hasObservers()) {
            return;
        }
        if (previous == null) {
            notifyDataSetChanged();
            return;
        }
        dispatchDiff(previous, nodes);
    }

    /**
     * 流式输出只在末尾追加。已经稳定的块保持绑定，避免公式和表格被整段拆掉重画。
     */
    private void dispatchDiff(@NonNull List<Node> previous, @NonNull List<Node> nodes) {
        final int oldSize = previous.size();
        final int newSize = nodes.size();
        final int min = Math.min(oldSize, newSize);
        int prefix = 0;
        while (prefix < min && sameNode(previous.get(prefix), nodes.get(prefix))) {
            prefix += 1;
        }
        if (prefix == oldSize && prefix == newSize) {
            return;
        }
        if (oldSize == newSize && prefix == oldSize - 1) {
            notifyItemChanged(prefix);
            return;
        }
        if (newSize > oldSize && prefix == oldSize) {
            notifyItemRangeInserted(prefix, newSize - oldSize);
            return;
        }
        if (newSize < oldSize && prefix == newSize) {
            notifyItemRangeRemoved(newSize, oldSize - newSize);
            return;
        }
        final int changed = min - prefix;
        if (changed > 0) {
            notifyItemRangeChanged(prefix, changed);
        }
        if (newSize > oldSize) {
            notifyItemRangeInserted(oldSize, newSize - oldSize);
        } else if (oldSize > newSize) {
            notifyItemRangeRemoved(newSize, oldSize - newSize);
        }
    }

    private static boolean sameNode(@NonNull Node left, @NonNull Node right) {
        return signature(left).equals(signature(right));
    }

    @NonNull
    private static String signature(@NonNull Node node) {
        final StringBuilder builder = new StringBuilder();
        appendSignature(node, builder);
        return builder.toString();
    }

    private static void appendSignature(@NonNull Node node, @NonNull StringBuilder builder) {
        builder.append(node.toString()).append('\n');
        // 这些节点的正文在自身字段里，toString 不含内容。流式增长时必须算进签名，否则绑定一次空块后不再刷新。
        if (node instanceof FencedCodeBlock) {
            final FencedCodeBlock block = (FencedCodeBlock) node;
            builder.append(block.getInfo()).append('\n').append(block.getLiteral()).append('\n');
        } else if (node instanceof IndentedCodeBlock) {
            builder.append(((IndentedCodeBlock) node).getLiteral()).append('\n');
        } else if (node instanceof HtmlBlock) {
            builder.append(((HtmlBlock) node).getLiteral()).append('\n');
        } else if (node instanceof HtmlInline) {
            builder.append(((HtmlInline) node).getLiteral()).append('\n');
        } else if (node instanceof Code) {
            builder.append(((Code) node).getLiteral()).append('\n');
        }
        Node child = node.getFirstChild();
        while (child != null) {
            appendSignature(child, builder);
            child = child.getNext();
        }
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        if (layoutInflater == null) {
            layoutInflater = LayoutInflater.from(parent.getContext());
        }

        final Entry<Node, Holder> entry = getEntry(viewType);

        return entry.createHolder(layoutInflater, parent);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {

        final Node node = nodes.get(position);
        final int viewType = getNodeViewType(node.getClass());

        final Entry<Node, Holder> entry = getEntry(viewType);

        entry.bindHolder(markwon, holder, node);
    }

    @Override
    public int getItemCount() {
        return nodes != null
                ? nodes.size()
                : 0;
    }

    @Override
    public void onViewRecycled(@NonNull Holder holder) {
        super.onViewRecycled(holder);

        final Entry<Node, Holder> entry = getEntry(holder.getItemViewType());
        entry.onViewRecycled(holder);
    }

    @SuppressWarnings("unused")
    @NonNull
    public List<Node> getItems() {
        return nodes != null
                ? Collections.unmodifiableList(nodes)
                : Collections.<Node>emptyList();
    }

    @Override
    public int getItemViewType(int position) {
        return getNodeViewType(nodes.get(position).getClass());
    }

    @Override
    public long getItemId(int position) {
        final Node node = nodes.get(position);
        final int type = getNodeViewType(node.getClass());
        final Entry<Node, Holder> entry = getEntry(type);
        return entry.id(node);
    }

    @Override
    public int getNodeViewType(@NonNull Class<? extends Node> node) {
        // if has registered -> then return it, else 0
        final int hash = node.hashCode();
        if (entries.indexOfKey(hash) > -1) {
            return hash;
        }
        return 0;
    }

    @NonNull
    private Entry<Node, Holder> getEntry(int viewType) {
        return viewType == 0
                ? defaultEntry
                : entries.get(viewType);
    }

    static class BuilderImpl implements Builder {

        private final SparseArray<Entry<Node, Holder>> entries = new SparseArray<>(3);

        private final Entry<Node, Holder> defaultEntry;

        private MarkwonReducer reducer;

        BuilderImpl(@NonNull Entry<Node, Holder> defaultEntry) {
            this.defaultEntry = defaultEntry;
        }

        @NonNull
        @Override
        public <N extends Node> Builder include(
                @NonNull Class<N> node,
                @NonNull Entry<? super N, ? extends Holder> entry) {
            //noinspection unchecked
            entries.append(node.hashCode(), (Entry<Node, Holder>) entry);
            return this;
        }

        @NonNull
        @Override
        public Builder reducer(@NonNull MarkwonReducer reducer) {
            this.reducer = reducer;
            return this;
        }

        @NonNull
        @Override
        public MarkwonAdapter build() {

            if (reducer == null) {
                reducer = MarkwonReducer.directChildren();
            }

            return new MarkwonAdapterImpl(entries, defaultEntry, reducer);
        }
    }
}

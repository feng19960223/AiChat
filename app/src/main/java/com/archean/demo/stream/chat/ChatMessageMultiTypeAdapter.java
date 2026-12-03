package com.archean.demo.stream.chat;

import android.content.Context;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.archean.demo.stream.MyGrammarLocator;
import com.archean.demo.stream.R;

import org.commonmark.ext.gfm.tables.TableBlock;
import org.commonmark.node.BlockQuote;
import org.commonmark.node.FencedCodeBlock;
import org.commonmark.node.Heading;
import org.commonmark.node.IndentedCodeBlock;
import org.commonmark.node.ThematicBreak;

import io.noties.markwon.Markwon;
import io.noties.markwon.ext.latex.JLatexMathBlock;
import io.noties.markwon.ext.latex.JLatexMathPlugin;
import io.noties.markwon.ext.latex.JLatexMathTheme;
import io.noties.markwon.ext.tables.TablePlugin;
import io.noties.markwon.ext.tables.TableTheme;
import io.noties.markwon.ext.strikethrough.StrikethroughPlugin;
import io.noties.markwon.ext.tasklist.TaskListPlugin;
import io.noties.markwon.html.HtmlPlugin;
import io.noties.markwon.image.glide.GlideImagesPlugin;
import io.noties.markwon.inlineparser.MarkwonInlineParserPlugin;
import io.noties.markwon.linkify.LinkifyPlugin;
import io.noties.markwon.recycler.MarkwonAdapter;
import io.noties.markwon.recycler.SimpleEntry;
import io.noties.markwon.recycler.table.TableEntry;
import io.noties.markwon.recycler.table.TableEntryPlugin;
import io.noties.markwon.syntax.ChatCodeTheme;
import io.noties.markwon.syntax.SyntaxHighlightPlugin;
import io.noties.prism4j.Prism4j;

import ru.noties.jlatexmath.JLatexMathDrawable;

public class ChatMessageMultiTypeAdapter extends ListAdapter<ChatMessageItem, RecyclerView.ViewHolder> {
    public static final String TAG = "ChatMessageMultiTypeAdapter";

    private static final DiffUtil.ItemCallback<ChatMessageItem> DIFF_CALLBACK = new DiffUtil.ItemCallback<ChatMessageItem>() {
        @Override
        public boolean areItemsTheSame(@NonNull ChatMessageItem oldItem, @NonNull ChatMessageItem newItem) {
            boolean same = oldItem.id.equals(newItem.id);
            Log.i(TAG, "areItemsTheSame b = " + same);
            return oldItem.id.equals(newItem.id);
        }

        @Override
        public boolean areContentsTheSame(@NonNull ChatMessageItem oldItem, @NonNull ChatMessageItem newItem) {
            boolean same = oldItem.message != null && oldItem.message.equals(newItem.message);
            Log.i(TAG, "areContentsTheSame bb = " + same);
            return oldItem.message == null ? newItem.message == null : oldItem.message.equals(newItem.message);
        }

        @Override
        public Object getChangePayload(@NonNull ChatMessageItem oldItem, @NonNull ChatMessageItem newItem) {
            Log.i(TAG, "getChangePayload");
            boolean changed = oldItem.message == null ? newItem.message != null : !oldItem.message.equals(newItem.message);
            return changed ? "name_update" : null;
        }
    };

    private final Markwon markwon;
    private final Prism4j prism4j;

    public ChatMessageMultiTypeAdapter(Context context) {
        super(DIFF_CALLBACK);
        prism4j = new Prism4j(new MyGrammarLocator());
        android.util.DisplayMetrics metrics = context.getResources().getDisplayMetrics();
        float inlineMathSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 16f, metrics);
        float blockMathSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 19f, metrics);
        int inlineMathPadH = Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 3f, metrics));
        int inlineMathPadV = Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1f, metrics));
        int blockMathPadH = Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 4f, metrics));
        int blockMathPadV = Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 2f, metrics));
        float codeTextSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 14f, metrics);
        int blockMargin = Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 26f, metrics));
        int cellPadding = Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 10f, metrics));
        int tableBorder = Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1f, metrics));
        markwon = Markwon.builder(context)
                .usePlugin(GlideImagesPlugin.create(context))
                .usePlugin(MarkwonInlineParserPlugin.create())
                .usePlugin(StrikethroughPlugin.create())
                .usePlugin(TaskListPlugin.create(context))
                .usePlugin(HtmlPlugin.create(new HtmlPlugin.HtmlConfigure() {
                    @Override
                    public void configureHtml(@NonNull HtmlPlugin plugin) {
                        plugin.addHandler(new HtmlColorTagHandler());
                    }
                }))
                .usePlugin(LinkifyPlugin.create(true))
                .usePlugin(TableEntryPlugin.create(new TablePlugin.ThemeConfigure() {
                    @Override
                    public void configureTheme(@NonNull TableTheme.Builder builder) {
                        builder.tableBorderColor(0xFFE5E7EB)
                                .tableBorderWidth(tableBorder)
                                .tableCellPadding(cellPadding)
                                .tableHeaderRowBackgroundColor(0xFFF4F5F8)
                                .tableOddRowBackgroundColor(0xFFFFFFFF)
                                .tableEvenRowBackgroundColor(0xFFFFFFFF);
                    }
                }))
                .usePlugin(JLatexMathPlugin.create(inlineMathSize, blockMathSize, new JLatexMathPlugin.BuilderConfigure() {
                    @Override
                    public void configureBuilder(@NonNull JLatexMathPlugin.Builder builder) {
                        builder.inlinesEnabled(true);
                        builder.theme()
                                .textColor(0xFF252B36)
                                .blockFitCanvas(false)
                                .blockHorizontalAlignment(JLatexMathDrawable.ALIGN_CENTER)
                                .inlinePadding(JLatexMathTheme.Padding.of(inlineMathPadH, inlineMathPadV, inlineMathPadH, inlineMathPadV))
                                .blockPadding(JLatexMathTheme.Padding.of(blockMathPadH, blockMathPadV, blockMathPadH, blockMathPadV));
                    }
                }))
                .usePlugin(SyntaxHighlightPlugin.create(prism4j, new ChatCodeTheme()))
                .usePlugin(new MarkdownStylePlugin(
                        codeTextSize,
                        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 4f, metrics),
                        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 2f, metrics),
                        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 4f, metrics),
                        blockMargin,
                        Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 1.5f, metrics))
                ))
                .build();
    }

    @Override
    public int getItemViewType(int position) {
        return getItem(position).itemType;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == ChatMessageItem.TYPE_BOTTOM) {
            return new TypeBottomViewHolder(inflater.inflate(R.layout.item_type_ai_chat_bottom, parent, false));
        } else if (viewType == ChatMessageItem.TYPE_PENDING) {
            return new TypePendingViewHolder(inflater.inflate(R.layout.item_type_ai_chat_pending, parent, false));
        } else if (viewType == ChatMessageItem.TYPE_ANSWER) {
            return new TypeAnswerViewHolder(inflater.inflate(R.layout.item_type_chat_answer, parent, false));
        } else {
            return new TypeAskViewHolder(inflater.inflate(R.layout.item_type_ai_chat_ask, parent, false));
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof TypeAnswerViewHolder) {
            ((TypeAnswerViewHolder) holder).bind(getItem(position));
        } else if (holder instanceof TypeAskViewHolder) {
            ((TypeAskViewHolder) holder).bind(getItem(position));
        }
    }

    class TypeBottomViewHolder extends RecyclerView.ViewHolder {
        TypeBottomViewHolder(View itemView) {
            super(itemView);
        }
    }

    class TypePendingViewHolder extends RecyclerView.ViewHolder {
        TypePendingViewHolder(View itemView) {
            super(itemView);
        }
    }

    class TypeAnswerViewHolder extends RecyclerView.ViewHolder {
        private final RecyclerView rlv;
        private MarkwonAdapter markwonAdapter;

        TypeAnswerViewHolder(View itemView) {
            super(itemView);
            rlv = itemView.findViewById(R.id.message_tv);
        }

        void bind(ChatMessageItem item) {
            final String text = item.message;
            if (text != null) {
                if (markwonAdapter == null) {
                    CodeBlockEntry codeBlockEntry = new CodeBlockEntry(prism4j);
                    markwonAdapter = MarkwonAdapter.builder(R.layout.adapter_default_entry, R.id.text)
                            .include(Heading.class, SimpleEntry.create(R.layout.view_markdown_heading, R.id.text))
                            .include(BlockQuote.class, SimpleEntry.create(R.layout.view_markdown_quote, R.id.text))
                            .include(ThematicBreak.class, new ThematicBreakEntry())
                            .include(JLatexMathBlock.class, SimpleEntry.create(R.layout.view_markdown_formula, R.id.text))
                            .include(FencedCodeBlock.class, codeBlockEntry)
                            .include(IndentedCodeBlock.class, codeBlockEntry)
                            .include(TableBlock.class, TableEntry.create(new TableEntry.BuilderConfigure() {
                                @Override
                                public void configure(@NonNull TableEntry.Builder builder) {
                                    builder.tableLayout(R.layout.adapter_table_block, R.id.table_layout)
                                            .textLayoutIsRoot(R.layout.view_table_entry_cell);
                                }
                            }))
                            .build();
                    rlv.setLayoutManager(new LinearLayoutManager(rlv.getContext()));
                    rlv.setItemAnimator(null);
                    rlv.setNestedScrollingEnabled(false);
                    rlv.setAdapter(markwonAdapter);
                }
                markwonAdapter.setMarkdown(markwon, text);
            }
            Log.i(TAG, "bind");
        }
    }

    class TypeAskViewHolder extends RecyclerView.ViewHolder {
        private final TextView timeDate;
        private final TextView textView;

        TypeAskViewHolder(View itemView) {
            super(itemView);
            timeDate = itemView.findViewById(R.id.time_date_tv);
            textView = itemView.findViewById(R.id.message_tv);
        }

        void bind(ChatMessageItem item) {
            timeDate.setVisibility(View.GONE);
            String text = item.message;
            textView.setText(text);
            if (text != null) {
                if (text.length() < 10) {
                    textView.setGravity(Gravity.CENTER);
                } else {
                    textView.setGravity(Gravity.LEFT);
                }
            }
        }
    }
}

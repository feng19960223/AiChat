package io.noties.markwon.ext.latex;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.Px;
import androidx.annotation.VisibleForTesting;

import org.commonmark.parser.Parser;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.scilab.forge.jlatexmath.TeXConstants;
import org.scilab.forge.jlatexmath.TeXFormula;
import org.scilab.forge.jlatexmath.TeXIcon;

import ru.noties.jlatexmath.awt.AndroidGraphics2D;
import ru.noties.jlatexmath.awt.Color;
import ru.noties.jlatexmath.awt.Insets;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.MarkwonConfiguration;
import io.noties.markwon.MarkwonVisitor;
import io.noties.markwon.image.AsyncDrawable;
import io.noties.markwon.image.AsyncDrawableLoader;
import io.noties.markwon.image.AsyncDrawableScheduler;
import io.noties.markwon.image.AsyncDrawableSpan;
import io.noties.markwon.image.DrawableUtils;
import io.noties.markwon.image.ImageSizeResolver;
import io.noties.markwon.inlineparser.MarkwonInlineParserPlugin;

/**
 * @since 3.0.0
 */
public class JLatexMathPlugin extends AbstractMarkwonPlugin {

    // 一整行只有 $$...$$，且中间不再出现 $。代码块里的同样文本不改。
    private static final Pattern STANDALONE_MATH = Pattern.compile("^[ \\t]*\\$\\$((?:\\\\.|[^$\\n])+)\\$\\$[ \\t]*$");

    /**
     * @since 4.3.0
     */
    public interface ErrorHandler {

        /**
         * @param latex that caused the error
         * @param error occurred
         * @return (optional) error drawable that will be used instead (if drawable will have bounds
         * it will be used, if not intrinsic bounds will be set)
         */
        @Nullable
        Drawable handleError(@NonNull String latex, @NonNull Throwable error);
    }

    public interface BuilderConfigure {
        void configureBuilder(@NonNull Builder builder);
    }

    @NonNull
    public static JLatexMathPlugin create(float textSize) {
        return new JLatexMathPlugin(builder(textSize).build());
    }

    /**
     * @since 4.3.0
     */
    @NonNull
    public static JLatexMathPlugin create(@Px float inlineTextSize, @Px float blockTextSize) {
        return new JLatexMathPlugin(builder(inlineTextSize, blockTextSize).build());
    }

    @NonNull
    public static JLatexMathPlugin create(@NonNull Config config) {
        return new JLatexMathPlugin(config);
    }

    @NonNull
    public static JLatexMathPlugin create(@Px float textSize, @NonNull BuilderConfigure builderConfigure) {
        final Builder builder = builder(textSize);
        builderConfigure.configureBuilder(builder);
        return new JLatexMathPlugin(builder.build());
    }

    /**
     * @since 4.3.0
     */
    @NonNull
    public static JLatexMathPlugin create(
            @Px float inlineTextSize,
            @Px float blockTextSize,
            @NonNull BuilderConfigure builderConfigure) {
        final Builder builder = builder(inlineTextSize, blockTextSize);
        builderConfigure.configureBuilder(builder);
        return new JLatexMathPlugin(builder.build());
    }

    @NonNull
    public static JLatexMathPlugin.Builder builder(@Px float textSize) {
        return new Builder(JLatexMathTheme.builder(textSize));
    }

    /**
     * @since 4.3.0
     */
    @NonNull
    public static JLatexMathPlugin.Builder builder(@Px float inlineTextSize, @Px float blockTextSize) {
        return new Builder(JLatexMathTheme.builder(inlineTextSize, blockTextSize));
    }

    @VisibleForTesting
    static class Config {

        // @since 4.3.0
        final JLatexMathTheme theme;

        // @since 4.3.0
        final boolean blocksEnabled;
        final boolean blocksLegacy;
        final boolean inlinesEnabled;

        // @since 4.3.0
        final ErrorHandler errorHandler;

        final ExecutorService executorService;

        Config(@NonNull Builder builder) {
            this.theme = builder.theme.build();
            this.blocksEnabled = builder.blocksEnabled;
            this.blocksLegacy = builder.blocksLegacy;
            this.inlinesEnabled = builder.inlinesEnabled;
            this.errorHandler = builder.errorHandler;
            // @since 4.0.0
            ExecutorService executorService = builder.executorService;
            if (executorService == null) {
                executorService = Executors.newCachedThreadPool();
            }
            this.executorService = executorService;
        }
    }

    @VisibleForTesting
    final Config config;

    private final JLatextAsyncDrawableLoader jLatextAsyncDrawableLoader;
    private final JLatexBlockImageSizeResolver jLatexBlockImageSizeResolver;
    private final ImageSizeResolver inlineImageSizeResolver;

    @SuppressWarnings("WeakerAccess")
    JLatexMathPlugin(@NonNull Config config) {
        this.config = config;
        this.jLatextAsyncDrawableLoader = new JLatextAsyncDrawableLoader(config);
        this.jLatexBlockImageSizeResolver = new JLatexBlockImageSizeResolver(config.theme.blockFitCanvas());
        this.inlineImageSizeResolver = new InlineImageSizeResolver();
    }

    @Override
    public void configure(@NonNull Registry registry) {
        if (config.inlinesEnabled) {
            registry.require(MarkwonInlineParserPlugin.class)
                    .factoryBuilder()
                    .addInlineProcessor(new JLatexMathInlineProcessor());
        }
    }

    @Override
    public void configureParser(@NonNull Parser.Builder builder) {
        // @since 4.3.0
        if (config.blocksEnabled) {
            if (config.blocksLegacy) {
                builder.customBlockParserFactory(new JLatexMathBlockParserLegacy.Factory());
            } else {
                builder.customBlockParserFactory(new JLatexMathBlockParser.Factory());
            }
        }
    }

    @Override
    public void configureVisitor(@NonNull MarkwonVisitor.Builder builder) {
        addBlockVisitor(builder);
        addInlineVisitor(builder);
    }

    @NonNull
    @Override
    public String processMarkdown(@NonNull String markdown) {
        // 解析前把单独成行的 $$公式$$ 收成真正的块级公式，这样它会进横向滚动容器并居中。
        // 句子中的 $$公式$$ 保持原样，仍是行内公式。围栏代码里的文本不处理。
        if (!config.blocksEnabled || !config.inlinesEnabled || markdown.indexOf("$$") < 0) {
            return markdown;
        }
        final String[] lines = markdown.split("\n", -1);
        final StringBuilder out = new StringBuilder(markdown.length() + 32);
        boolean inFence = false;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            final String trimmed = line.trim();
            if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
                inFence = !inFence;
            } else if (!inFence && leadingSpaces(line) < 4) {
                final Matcher matcher = STANDALONE_MATH.matcher(line);
                if (matcher.matches()) {
                    final String latex = matcher.group(1).trim();
                    if (latex.length() > 0) {
                        line = "$$\n" + latex + "\n$$";
                    }
                }
            }
            if (i > 0) {
                out.append('\n');
            }
            out.append(line);
        }
        return out.toString();
    }

    private static int leadingSpaces(@NonNull String line) {
        int index = 0;
        while (index < line.length() && line.charAt(index) == ' ') {
            index += 1;
        }
        return index;
    }

    private void addBlockVisitor(@NonNull MarkwonVisitor.Builder builder) {
        if (!config.blocksEnabled) {
            return;
        }

        builder.on(JLatexMathBlock.class, new MarkwonVisitor.NodeVisitor<JLatexMathBlock>() {
            @Override
            public void visit(@NonNull MarkwonVisitor visitor, @NonNull JLatexMathBlock jLatexMathBlock) {

                visitor.blockStart(jLatexMathBlock);

                final String latex = jLatexMathBlock.latex();

                final int length = visitor.length();

                // @since 4.0.2 we cannot append _raw_ latex as a placeholder-text,
                // because Android will draw formula for each line of text, thus
                // leading to formula duplicated (drawn on each line of text)
                visitor.builder().append(prepareLatexTextPlaceholder(latex));

                // 流式输出时公式还没写完，先显示文本。闭合后再画图，避免解析失败把布局高度打回 0。
                if (!jLatexMathBlock.isClosed()) {
                    visitor.builder().setSpan(
                            new ForegroundColorSpan(0xFF7B8495),
                            length,
                            visitor.length(),
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    visitor.blockEnd(jLatexMathBlock);
                    return;
                }

                final MarkwonConfiguration configuration = visitor.configuration();

                final AsyncDrawableSpan span = new JLatexAsyncDrawableSpan(
                        configuration.theme(),
                        new JLatextAsyncDrawable(
                                latex,
                                jLatextAsyncDrawableLoader,
                                jLatexBlockImageSizeResolver,
                                null,
                                true),
                        config.theme.blockTextColor()
                );

                visitor.setSpans(length, span);

                visitor.blockEnd(jLatexMathBlock);
            }
        });
    }

    private void addInlineVisitor(@NonNull MarkwonVisitor.Builder builder) {

        if (!config.inlinesEnabled) {
            return;
        }

        builder.on(JLatexMathNode.class, new MarkwonVisitor.NodeVisitor<JLatexMathNode>() {
            @Override
            public void visit(@NonNull MarkwonVisitor visitor, @NonNull JLatexMathNode jLatexMathNode) {
                final String latex = jLatexMathNode.latex();

                final int length = visitor.length();

                // @since 4.0.2 we cannot append _raw_ latex as a placeholder-text,
                // because Android will draw formula for each line of text, thus
                // leading to formula duplicated (drawn on each line of text)
                visitor.builder().append(prepareLatexTextPlaceholder(latex));

                final MarkwonConfiguration configuration = visitor.configuration();

                final AsyncDrawableSpan span = new JLatexInlineAsyncDrawableSpan(
                        configuration.theme(),
                        new JLatextAsyncDrawable(
                                latex,
                                jLatextAsyncDrawableLoader,
                                inlineImageSizeResolver,
                                null,
                                false),
                        config.theme.inlineTextColor()
                );

                visitor.setSpans(length, span);
            }
        });
    }

    @Override
    public void beforeSetText(@NonNull TextView textView, @NonNull Spanned markdown) {
        AsyncDrawableScheduler.unschedule(textView);
    }

    @Override
    public void afterSetText(@NonNull TextView textView) {
        AsyncDrawableScheduler.schedule(textView);
        FormulaActions.attach(textView);
    }

    // @since 4.0.2
    @VisibleForTesting
    @NonNull
    static String prepareLatexTextPlaceholder(@NonNull String latex) {
        return latex.replace('\n', ' ').trim();
    }

    @SuppressWarnings({"unused", "UnusedReturnValue"})
    public static class Builder {

        // @since 4.3.0
        private final JLatexMathTheme.Builder theme;

        // @since 4.3.0
        private boolean blocksEnabled = true;
        private boolean blocksLegacy;
        private boolean inlinesEnabled;

        // @since 4.3.0
        private ErrorHandler errorHandler;

        // @since 4.0.0
        private ExecutorService executorService;

        Builder(@NonNull JLatexMathTheme.Builder builder) {
            this.theme = builder;
        }

        @NonNull
        public JLatexMathTheme.Builder theme() {
            return theme;
        }

        /**
         * @since 4.3.0
         */
        @NonNull
        public Builder blocksEnabled(boolean blocksEnabled) {
            this.blocksEnabled = blocksEnabled;
            return this;
        }

        /**
         * @param blocksLegacy indicates if blocks should be handled in legacy mode ({@code pre 4.3.0})
         * @since 4.3.0
         */
        @NonNull
        public Builder blocksLegacy(boolean blocksLegacy) {
            this.blocksLegacy = blocksLegacy;
            return this;
        }

        /**
         * @param inlinesEnabled indicates if inline parsing should be enabled.
         *                       NB, this requires `MarkwonInlineParserPlugin` to be used when creating `MarkwonInstance`
         * @since 4.3.0
         */
        @NonNull
        public Builder inlinesEnabled(boolean inlinesEnabled) {
            this.inlinesEnabled = inlinesEnabled;
            return this;
        }

        @NonNull
        public Builder errorHandler(@Nullable ErrorHandler errorHandler) {
            this.errorHandler = errorHandler;
            return this;
        }

        /**
         * @since 4.0.0
         */
        @SuppressWarnings("WeakerAccess")
        @NonNull
        public Builder executorService(@NonNull ExecutorService executorService) {
            this.executorService = executorService;
            return this;
        }

        @NonNull
        public Config build() {
            return new Config(this);
        }
    }

    // @since 4.0.0
    static class JLatextAsyncDrawableLoader extends AsyncDrawableLoader {

        private final Config config;
        private final Handler handler = new Handler(Looper.getMainLooper());
        // 同一条公式只渲染一次。流式刷新会不断新建 Drawable，取消旧任务会让图片永远画不完。
        private final Map<String, CacheEntry> rendered = new HashMap<>(8);
        private final Map<String, List<AsyncDrawable>> waiters = new HashMap<>(3);
        private final Map<String, Future<?>> running = new HashMap<>(3);

        JLatextAsyncDrawableLoader(@NonNull Config config) {
            this.config = config;
        }

        @Nullable
        Drawable cachedDrawable(@NonNull String latex, boolean block) {
            final CacheEntry entry = rendered.get(cacheKey(latex, block));
            if (entry == null || entry.tiles == null) {
                return null;
            }
            return entry.image(block);
        }

        boolean hasCachedFailure(@NonNull String latex, boolean block) {
            final CacheEntry entry = rendered.get(cacheKey(latex, block));
            return entry != null && entry.tiles == null;
        }

        @Override
        public void load(@NonNull final AsyncDrawable drawable) {
            final String key = cacheKey(drawable);
            final CacheEntry cached = rendered.get(key);
            if (cached != null) {
                if (cached.tiles != null) {
                    drawable.setResult(cached.image(key.charAt(0) == 'b'));
                } else if (drawable instanceof JLatextAsyncDrawable) {
                    ((JLatextAsyncDrawable) drawable).markFailed();
                }
                return;
            }

            List<AsyncDrawable> pending = waiters.get(key);
            if (pending == null) {
                pending = new ArrayList<>(2);
                waiters.put(key, pending);
            }
            if (!pending.contains(drawable)) {
                pending.add(drawable);
            }
            if (running.get(key) != null) {
                return;
            }

            final String latex = drawable.getDestination();
            final boolean block = drawable instanceof JLatextAsyncDrawable
                    && ((JLatextAsyncDrawable) drawable).isBlock();
            running.put(key, config.executorService.submit(new Runnable() {
                @Override
                public void run() {
                    try {
                        final Rendered math = block
                                ? renderBlock(latex)
                                : renderInline(latex);
                        deliver(key, math, null);
                    } catch (Throwable t) {
                        final ErrorHandler errorHandler = config.errorHandler;
                        Drawable errorDrawable = null;
                        if (errorHandler == null) {
                            Log.e("JLatexMathPlugin", "Error displaying latex: `" + latex + "`", t);
                        } else {
                            errorDrawable = errorHandler.handleError(latex, t);
                            if (errorDrawable != null) {
                                DrawableUtils.applyIntrinsicBoundsIfEmpty(errorDrawable);
                            }
                        }
                        deliver(key, null, errorDrawable);
                    }
                }
            }));
        }

        @Override
        public void cancel(@NonNull AsyncDrawable drawable) {
            // 只摘掉这个视图，渲染继续做完并写入缓存。下一次排版就能直接用上次的宽高。
            final List<AsyncDrawable> pending = waiters.get(cacheKey(drawable));
            if (pending != null) {
                pending.remove(drawable);
            }
        }

        @Nullable
        @Override
        public Drawable placeholder(@NonNull AsyncDrawable drawable) {
            // 构造 AsyncDrawable 时子类的 isBlock 还没赋值，这里不能查缓存。
            // 缓存图在 JLatextAsyncDrawable 构造完成后直接 setResult。
            return null;
        }

        private void deliver(
                @NonNull final String key,
                @Nullable final Rendered math,
                @Nullable final Drawable errorDrawable) {
            handler.post(new Runnable() {
                @Override
                public void run() {
                    running.remove(key);
                    if (math != null) {
                        rendered.put(key, new CacheEntry(math.tiles, math.width, math.height, math.depth));
                    } else if (errorDrawable == null) {
                        rendered.put(key, CacheEntry.failure());
                    }
                    final List<AsyncDrawable> pending = waiters.remove(key);
                    if (pending == null) {
                        return;
                    }
                    final boolean block = key.charAt(0) == 'b';
                    for (int i = 0; i < pending.size(); i++) {
                        final AsyncDrawable target = pending.get(i);
                        if (!target.isAttached()) {
                            continue;
                        }
                        if (math != null) {
                            target.setResult(new FormulaImage(math.tiles, math.width, math.height, math.depth, block));
                        } else if (errorDrawable != null) {
                            target.setResult(errorDrawable);
                        } else if (target instanceof JLatextAsyncDrawable) {
                            ((JLatextAsyncDrawable) target).markFailed();
                        }
                    }
                }
            });
        }

        @NonNull
        private static String cacheKey(@NonNull AsyncDrawable drawable) {
            final boolean block = drawable instanceof JLatextAsyncDrawable
                    && ((JLatextAsyncDrawable) drawable).isBlock();
            return cacheKey(drawable.getDestination(), block);
        }

        @NonNull
        private static String cacheKey(@NonNull String latex, boolean block) {
            return (block ? "b\n" : "i\n") + latex;
        }

        @NonNull
        private Rendered renderBlock(@NonNull String latex) {
            float textSize = config.theme.blockTextSize();
            // 矩阵、分段和多行对齐比单行公式略小一号，避免大运算符把整段撑得过满。
            if (isComplex(latex)) {
                textSize = textSize * 18F / 19F;
            }
            return render(latex, textSize, TeXConstants.STYLE_DISPLAY, config.theme.blockTextColor(), config.theme.blockPadding(), config.theme.blockBackgroundProvider());
        }

        @NonNull
        private Rendered renderInline(@NonNull String latex) {
            return render(latex, config.theme.inlineTextSize(), TeXConstants.STYLE_TEXT, config.theme.inlineTextColor(), config.theme.inlinePadding(), config.theme.inlineBackgroundProvider());
        }

        @NonNull
        private static Rendered render(
                @NonNull String latex,
                float textSize,
                int style,
                int color,
                @Nullable JLatexMathTheme.Padding padding,
                @Nullable JLatexMathTheme.BackgroundProvider backgroundProvider) {
            final int ink = color != 0 ? color : 0xFF000000;
            final TeXIcon icon = new TeXFormula(latex)
                    .new TeXIconBuilder()
                    .setFGColor(new Color(ink))
                    .setSize(textSize)
                    .setStyle(style)
                    .build();
            if (padding != null) {
                icon.setInsets(new Insets(padding.top, padding.left, padding.bottom, padding.right));
            }
            final int width = icon.getIconWidth();
            final int height = icon.getIconHeight();
            if (width <= 0 || height <= 0) {
                throw new IllegalStateException("empty formula");
            }
            final Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            final Canvas canvas = new Canvas(bitmap);
            if (backgroundProvider != null) {
                final Drawable background = backgroundProvider.provide();
                background.setBounds(0, 0, width, height);
                background.draw(canvas);
            }
            final AndroidGraphics2D graphics = new AndroidGraphics2D();
            graphics.setCanvas(canvas);
            icon.paintIcon(null, graphics, 0, 0);
            return new Rendered(FormulaImage.slice(bitmap), width, height, icon.getIconDepth());
        }

        private static boolean isComplex(@NonNull String latex) {
            return latex.contains("\\begin{");
        }

        private static final class CacheEntry {
            final FormulaImage.Tile[] tiles;
            final int width;
            final int height;
            final int depth;

            CacheEntry(@Nullable FormulaImage.Tile[] tiles, int width, int height, int depth) {
                this.tiles = tiles;
                this.width = width;
                this.height = height;
                this.depth = depth;
            }

            @NonNull
            static CacheEntry failure() {
                return new CacheEntry(null, 0, 0, 0);
            }

            @NonNull
            FormulaImage image(boolean block) {
                return new FormulaImage(tiles, width, height, depth, block);
            }
        }

        private static final class Rendered {
            final FormulaImage.Tile[] tiles;
            final int width;
            final int height;
            final int depth;

            Rendered(@NonNull FormulaImage.Tile[] tiles, int width, int height, int depth) {
                this.tiles = tiles;
                this.width = width;
                this.height = height;
                this.depth = depth;
            }
        }
    }

    private static class InlineImageSizeResolver extends ImageSizeResolver {

        @NonNull
        @Override
        public Rect resolveImageSize(@NonNull AsyncDrawable drawable) {

            // @since 4.4.0 resolve inline size (scale down if exceed available width)
            final Rect imageBounds = drawable.getResult().getBounds();
            final int canvasWidth = drawable.getLastKnownCanvasWidth();
            final int w = imageBounds.width();

            if (w > canvasWidth) {
                // here we must scale it down (keeping the ratio)
                final float ratio = (float) w / imageBounds.height();
                final int h = (int) (canvasWidth / ratio + .5F);
                return new Rect(0, 0, canvasWidth, h);
            }

            return imageBounds;
        }
    }
}

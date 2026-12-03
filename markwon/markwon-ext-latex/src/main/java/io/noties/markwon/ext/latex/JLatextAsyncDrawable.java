package io.noties.markwon.ext.latex;

import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import io.noties.markwon.image.AsyncDrawable;
import io.noties.markwon.image.AsyncDrawableLoader;
import io.noties.markwon.image.ImageSize;
import io.noties.markwon.image.ImageSizeResolver;

/**
 * @since 4.3.0
 */
class JLatextAsyncDrawable extends AsyncDrawable {

    private final boolean isBlock;
    private boolean failed;

    JLatextAsyncDrawable(
            @NonNull String destination,
            @NonNull AsyncDrawableLoader loader,
            @NonNull ImageSizeResolver imageSizeResolver,
            @Nullable ImageSize imageSize,
            boolean isBlock
    ) {
        super(destination, loader, imageSizeResolver, imageSize);
        this.isBlock = isBlock;
        if (loader instanceof JLatexMathPlugin.JLatextAsyncDrawableLoader) {
            final JLatexMathPlugin.JLatextAsyncDrawableLoader latexLoader =
                    (JLatexMathPlugin.JLatextAsyncDrawableLoader) loader;
            if (latexLoader.hasCachedFailure(destination, isBlock)) {
                this.failed = true;
            } else {
                final Drawable cached = latexLoader.cachedDrawable(destination, isBlock);
                if (cached != null) {
                    // 同一条公式再次排版时直接带上上次的宽高，避免先塌成一行再弹出。
                    setResult(cached);
                }
            }
        }
    }

    public boolean isBlock() {
        return isBlock;
    }

    public boolean isFailed() {
        return failed;
    }

    public void markFailed() {
        failed = true;
        invalidateSelf();
    }

    /**
     * 公式基线到图片底边的距离。行内公式用它贴齐正文，不把整张图当成没有下沉的方块。
     */
    public int baselineDepth() {
        final Drawable result = getResult();
        if (!(result instanceof FormulaImage)) {
            return 0;
        }
        final FormulaImage image = (FormulaImage) result;
        final int intrinsic = image.getIntrinsicHeight();
        final int shown = getBounds().height();
        if (intrinsic <= 0 || shown <= 0 || shown == intrinsic) {
            return image.depth();
        }
        return Math.round(image.depth() * (shown / (float) intrinsic));
    }
}

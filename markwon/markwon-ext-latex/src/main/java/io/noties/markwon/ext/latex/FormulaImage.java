package io.noties.markwon.ext.latex;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * 公式图片。超宽时拆成多张小图，避免单张位图超过显卡纹理上限后右边被裁掉。
 */
final class FormulaImage extends android.graphics.drawable.Drawable {

    static final int MAX_TILE = 2048;

    private static final Paint PAINT = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

    static final class Tile {
        final Bitmap bitmap;
        final int x;
        final int y;

        Tile(@NonNull Bitmap bitmap, int x, int y) {
            this.bitmap = bitmap;
            this.x = x;
            this.y = y;
        }
    }

    private final Tile[] tiles;
    private final int contentWidth;
    private final int contentHeight;
    private final int depth;
    private final boolean center;

    FormulaImage(@NonNull Tile[] tiles, int contentWidth, int contentHeight, int depth, boolean center) {
        this.tiles = tiles;
        this.contentWidth = contentWidth;
        this.contentHeight = contentHeight;
        this.depth = depth;
        this.center = center;
        setBounds(0, 0, contentWidth, contentHeight);
    }

    int depth() {
        return depth;
    }

    @NonNull
    static Tile[] slice(@NonNull Bitmap full) {
        final int width = full.getWidth();
        final int height = full.getHeight();
        if (width <= MAX_TILE && height <= MAX_TILE) {
            return new Tile[]{new Tile(full, 0, 0)};
        }
        final int columns = (width + MAX_TILE - 1) / MAX_TILE;
        final int rows = (height + MAX_TILE - 1) / MAX_TILE;
        final Tile[] tiles = new Tile[columns * rows];
        int index = 0;
        for (int y = 0; y < height; y += MAX_TILE) {
            final int tileHeight = Math.min(MAX_TILE, height - y);
            for (int x = 0; x < width; x += MAX_TILE) {
                final int tileWidth = Math.min(MAX_TILE, width - x);
                tiles[index++] = new Tile(Bitmap.createBitmap(full, x, y, tileWidth, tileHeight), x, y);
            }
        }
        full.recycle();
        return tiles;
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        final Rect bounds = getBounds();
        final int w = bounds.width();
        final int h = bounds.height();
        if (contentWidth <= 0 || contentHeight <= 0 || w <= 0 || h <= 0) {
            return;
        }
        final float scale;
        if (contentWidth > w || contentHeight > h) {
            scale = Math.min((float) w / contentWidth, (float) h / contentHeight);
        } else {
            scale = 1F;
        }
        final int targetW = Math.round(contentWidth * scale);
        final int targetH = Math.round(contentHeight * scale);
        final int left = center ? bounds.left + (w - targetW) / 2 : bounds.left;
        final int top = bounds.top + (h - targetH) / 2;
        if (scale == 1F) {
            for (int i = 0; i < tiles.length; i++) {
                final Tile tile = tiles[i];
                canvas.drawBitmap(tile.bitmap, left + tile.x, top + tile.y, PAINT);
            }
            return;
        }
        for (int i = 0; i < tiles.length; i++) {
            final Tile tile = tiles[i];
            final int dx = left + Math.round(tile.x * scale);
            final int dy = top + Math.round(tile.y * scale);
            final int dw = Math.round(tile.bitmap.getWidth() * scale);
            final int dh = Math.round(tile.bitmap.getHeight() * scale);
            canvas.drawBitmap(tile.bitmap, null, new Rect(dx, dy, dx + dw, dy + dh), PAINT);
        }
    }

    @Override
    public void setAlpha(int alpha) {
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }

    @Override
    public int getIntrinsicWidth() {
        return contentWidth;
    }

    @Override
    public int getIntrinsicHeight() {
        return contentHeight;
    }
}

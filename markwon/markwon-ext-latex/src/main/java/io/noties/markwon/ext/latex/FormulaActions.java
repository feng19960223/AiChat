package io.noties.markwon.ext.latex;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.text.Spanned;
import android.view.MotionEvent;
import android.view.View;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * 长按公式时复制或分享。没有点到公式就交给原来的文本手势。
 */
final class FormulaActions implements View.OnTouchListener, View.OnLongClickListener {

    private float x;
    private float y;

    static void attach(@NonNull TextView textView) {
        if (textView.getTag(R.id.markwon_formula_touch) instanceof FormulaActions) {
            return;
        }
        final FormulaActions actions = new FormulaActions();
        textView.setOnTouchListener(actions);
        textView.setOnLongClickListener(actions);
        textView.setTag(R.id.markwon_formula_touch, actions);
    }

    @Override
    public boolean onTouch(View v, MotionEvent event) {
        x = event.getX();
        y = event.getY();
        return false;
    }

    @Override
    public boolean onLongClick(View v) {
        if (!(v instanceof TextView)) {
            return false;
        }
        final TextView textView = (TextView) v;
        final JLatexAsyncDrawableSpan span = hit(textView, x, y);
        if (span == null) {
            return false;
        }
        span.setHighlighted(true);
        textView.invalidate();
        final PopupMenu menu = new PopupMenu(textView.getContext(), textView);
        menu.getMenu().add(0, 1, 0, "复制公式");
        menu.getMenu().add(0, 2, 1, "复制 LaTeX 源码");
        menu.getMenu().add(0, 3, 2, "分享");
        menu.setOnMenuItemClickListener(item -> {
            final String latex = span.latex();
            final int id = item.getItemId();
            if (id == 1) {
                copy(textView, wrapped(latex));
            } else if (id == 2) {
                copy(textView, latex.trim());
            } else if (id == 3) {
                share(textView, wrapped(latex));
            }
            return true;
        });
        menu.setOnDismissListener(popup -> {
            span.setHighlighted(false);
            textView.invalidate();
        });
        menu.show();
        return true;
    }

    @Nullable
    private static JLatexAsyncDrawableSpan hit(@NonNull TextView textView, float x, float y) {
        final CharSequence text = textView.getText();
        if (!(text instanceof Spanned) || text.length() == 0) {
            return null;
        }
        final int offset = textView.getOffsetForPosition(x, y);
        if (offset < 0) {
            return null;
        }
        final Spanned spanned = (Spanned) text;
        final int probe = Math.min(offset, spanned.length() - 1);
        final JLatexAsyncDrawableSpan[] spans =
                spanned.getSpans(probe, probe + 1, JLatexAsyncDrawableSpan.class);
        if (spans.length == 0) {
            return null;
        }
        return spans[0];
    }

    @NonNull
    private static String wrapped(@NonNull String latex) {
        final String body = latex.trim();
        if (body.indexOf('\n') >= 0) {
            return "$$\n" + body + "\n$$";
        }
        return "$$" + body + "$$";
    }

    private static void copy(@NonNull TextView textView, @NonNull String value) {
        final ClipboardManager manager = (ClipboardManager)
                textView.getContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (manager == null) {
            return;
        }
        manager.setPrimaryClip(ClipData.newPlainText("latex", value));
        Toast.makeText(textView.getContext(), "已复制", Toast.LENGTH_SHORT).show();
    }

    private static void share(@NonNull TextView textView, @NonNull String value) {
        final Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TEXT, value);
        textView.getContext().startActivity(Intent.createChooser(intent, "分享公式"));
    }
}

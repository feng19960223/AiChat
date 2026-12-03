package com.archean.demo.stream.chat;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.HorizontalScrollView;

/**
 * 短公式在可视宽度内居中。宽公式从左边开始排，避免居中后开头滑不回来。
 */
public class FormulaScrollView extends HorizontalScrollView {

    public FormulaScrollView(Context context) {
        super(context);
    }

    public FormulaScrollView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public FormulaScrollView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (getChildCount() == 0) {
            return;
        }
        final View child = getChildAt(0);
        final int parentWidth = getWidth() - getPaddingLeft() - getPaddingRight();
        final int childWidth = child.getWidth();
        final int childTop = child.getTop();
        final int childBottom = child.getBottom();
        if (childWidth <= parentWidth) {
            final int childLeft = getPaddingLeft() + Math.max(0, (parentWidth - childWidth) / 2);
            child.layout(childLeft, childTop, childLeft + childWidth, childBottom);
            if (getScrollX() != 0) {
                scrollTo(0, 0);
            }
        } else {
            final int childLeft = getPaddingLeft();
            if (child.getLeft() != childLeft) {
                child.layout(childLeft, childTop, childLeft + childWidth, childBottom);
            }
        }
    }
}

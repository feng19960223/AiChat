package com.archean.demo.stream.chat;

import android.content.Context;
import android.util.AttributeSet;
import android.widget.TextView;

/**
 * 宽度按公式本身计算，不被父布局的最大宽度截断。
 */
public class FormulaTextView extends TextView {

    public FormulaTextView(Context context) {
        super(context);
    }

    public FormulaTextView(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public FormulaTextView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED), heightMeasureSpec);
    }
}

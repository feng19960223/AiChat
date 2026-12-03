package com.archean.demo.stream.util;

import android.app.Activity;
import android.content.Context;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

import java.util.ArrayList;
import java.util.List;

/**
 * 点击非 EditText 区域时收起键盘
 */
public class TouchEmptyCloseKeyBoardUtils {
    private final int[] outLocation = new int[2];
    private final Rect rect = new Rect();
    public final List<View> filterViews = new ArrayList<>();

    public boolean autoClose(Activity activity, MotionEvent ev) {
        if (ev.getAction() != MotionEvent.ACTION_DOWN) {
            return false;
        }
        View focusView = activity.getWindow().getCurrentFocus();
        if (focusView == null) {
            return false;
        }
        View decorView = activity.getWindow().getDecorView();
        if (!judgeIsTouchInView(decorView, ev)) {
            return false;
        }
        if (decorView instanceof ViewGroup) {
            View view = getChild((ViewGroup) decorView, ev);
            if (!(view instanceof EditText) && !filterViews.contains(view)) {
                decorView.setFocusable(true);
                decorView.setFocusableInTouchMode(true);
                ((ViewGroup) decorView).setDescendantFocusability(ViewGroup.FOCUS_BEFORE_DESCENDANTS);
                focusView.clearFocus();
                closeKeyboard(focusView, focusView.getContext());
                return true;
            }
        }
        return false;
    }

    private boolean judgeIsTouchInView(View view, MotionEvent ev) {
        view.getLocationInWindow(outLocation);
        rect.left = outLocation[0];
        rect.top = outLocation[1];
        rect.right = rect.left + view.getWidth();
        rect.bottom = rect.top + view.getHeight();
        return rect.contains((int) ev.getRawX(), (int) ev.getRawY());
    }

    private View getChild(ViewGroup viewGroup, MotionEvent ev) {
        if (viewGroup.getChildCount() == 0) {
            return viewGroup;
        }
        for (int i = viewGroup.getChildCount() - 1; i >= 0; i--) {
            View child = viewGroup.getChildAt(i);
            if (!judgeIsTouchInView(child, ev)) {
                continue;
            }
            if (child instanceof ViewGroup) {
                View touchView = getChild((ViewGroup) child, ev);
                if (touchView != null && touchView.getTouchables().size() > 0) {
                    return touchView;
                }
            } else if (child.getTouchables().size() > 0) {
                return child;
            }
        }
        return null;
    }

    private void closeKeyboard(View view, Context context) {
        InputMethodManager imm = (InputMethodManager) context.getSystemService(Context.INPUT_METHOD_SERVICE);
        if (view != null && imm != null) {
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }
}

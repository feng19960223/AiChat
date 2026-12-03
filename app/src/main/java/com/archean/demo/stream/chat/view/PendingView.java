package com.archean.demo.stream.chat.view;

import android.content.Context;
import android.util.AttributeSet;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;

import com.archean.demo.stream.R;

import java.util.Timer;
import java.util.TimerTask;

public class PendingView extends FrameLayout {
    private int ticker = 0;
    private Timer timer;
    private final View view1;
    private final View view2;
    private final View view3;

    public PendingView(Context context) {
        this(context, null);
    }

    public PendingView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public PendingView(Context context, AttributeSet attrs, int defStyleAttr) {
        this(context, attrs, defStyleAttr, 0);
    }

    public PendingView(Context context, AttributeSet attrs, int defStyleAttr, int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        View view = LayoutInflater.from(getContext()).inflate(R.layout.view_ai_chat_pending, this, true);
        view1 = view.findViewById(R.id.view1);
        view2 = view.findViewById(R.id.view2);
        view3 = view.findViewById(R.id.view3);
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        timer = new Timer();
        TimerTask task = new TimerTask() {
            @Override
            public void run() {
                post(new Runnable() {
                    @Override
                    public void run() {
                        if (ticker >= 3) {
                            ticker = 0;
                        }
                        Log.i("PendingView", "ticker = " + ticker);
                        if (ticker == 0) {
                            view1.setAlpha(1.0f * 7 / 10);
                            view2.setAlpha(1.0f * 5 / 10);
                            view3.setAlpha(1.0f * 4 / 10);
                        } else if (ticker == 1) {
                            view1.setAlpha(1.0f * 4 / 10);
                            view2.setAlpha(1.0f * 7 / 10);
                            view3.setAlpha(1.0f * 5 / 10);
                        } else if (ticker == 2) {
                            view1.setAlpha(1.0f * 5 / 10);
                            view2.setAlpha(1.0f * 4 / 10);
                            view3.setAlpha(1.0f * 7 / 10);
                        }
                        ticker++;
                    }
                });
            }
        };
        timer.schedule(task, 0, 500);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (timer != null) {
            timer.cancel();
        }
    }
}

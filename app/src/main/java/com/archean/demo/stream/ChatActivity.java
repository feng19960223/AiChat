package com.archean.demo.stream;

import android.os.Bundle;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.archean.demo.stream.chat.ChatMessageMultiTypeAdapter;
import com.archean.demo.stream.chat.ChatMessageViewModel;
import com.archean.demo.stream.util.LogHelper;
import com.archean.demo.stream.util.TouchEmptyCloseKeyBoardUtils;
import com.gyf.immersionbar.ImmersionBar;

import java.util.ArrayList;

public class ChatActivity extends AppCompatActivity {
    public static final String TAG = "ChatActivity";

    private RecyclerView recyclerView;
    private EditText inputEt;
    private TextView sendTv;

    private ChatMessageMultiTypeAdapter messageAdapter;
    private boolean isAutoScrollBottom = true;
    private final TouchEmptyCloseKeyBoardUtils mTouchEmptyCloseKeyBoardUtils = new TouchEmptyCloseKeyBoardUtils();
    private final ChatMessageViewModel viewModel = new ChatMessageViewModel();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);
        ImmersionBar.with(this).transparentStatusBar().statusBarDarkFont(true).keyboardEnable(true).init();

        recyclerView = findViewById(R.id.recyclerView);
        inputEt = findViewById(R.id.input_et);
        sendTv = findViewById(R.id.send_tv);

        messageAdapter = new ChatMessageMultiTypeAdapter(this);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(messageAdapter);
        recyclerView.setItemAnimator(null);
        recyclerView.setNestedScrollingEnabled(false);

        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(RecyclerView recyclerView, int newState) {
                super.onScrollStateChanged(recyclerView, newState);
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING) {
                    isAutoScrollBottom = false;
                } else if (newState == RecyclerView.SCROLL_STATE_IDLE
                        || newState == RecyclerView.SCROLL_STATE_SETTLING) {
                    isAutoScrollBottom = !ChatActivity.this.recyclerView.canScrollVertically(1);
                }
                LogHelper.e("addOnScrollListener", "newState:" + newState + " isAutoScrollBottom:" + isAutoScrollBottom);
            }
        });

        sendTv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (onSubmitQuestion(inputEt.getText().toString())) {
                    inputEt.setText("");
                }
            }
        });
        mTouchEmptyCloseKeyBoardUtils.filterViews.add(sendTv);

        viewModel.setMessageStatusListener(new ChatMessageViewModel.MessageStatusListener() {
            @Override
            public void onMessageStatus(int status) {
                Log.i(TAG, "messageStatusFlow collectLatest");
                messageAdapter.submitList(new ArrayList<>(viewModel.historyMessages), new Runnable() {
                    @Override
                    public void run() {
                        notifyTailLeft();
                        scrollToBottom();
                    }
                });
            }
        });
    }

    private void scrollToBottom() {
        recyclerView.scrollToPosition(viewModel.historyMessages.size() - 1);
    }

    private void notifyTailLeft() {
        if (messageAdapter.getCurrentList().size() - 1 > 1) {
            messageAdapter.notifyItemChanged(messageAdapter.getCurrentList().size() - 2);
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        mTouchEmptyCloseKeyBoardUtils.autoClose(this, ev);
        return super.dispatchTouchEvent(ev);
    }

    private synchronized boolean onSubmitQuestion(String content) {
        viewModel.sendAIChatMessage(content);
        return true;
    }

    @Override
    protected void onDestroy() {
        viewModel.cancel();
        super.onDestroy();
    }
}

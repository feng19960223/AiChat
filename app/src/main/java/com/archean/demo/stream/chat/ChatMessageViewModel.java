package com.archean.demo.stream.chat;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ChatMessageViewModel {
    public static final String TAG = "ChatMessageViewModel";
    public static final int UPDATE_ALL_MESSAGE = 1;

    public interface MessageStatusListener {
        void onMessageStatus(int status);
    }

    public final List<ChatMessageItem> historyMessages = new ArrayList<>();

    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private MessageStatusListener messageStatusListener;
    private boolean sending;

    public ChatMessageViewModel() {
        historyMessages.add(new ChatMessageItem(ChatMessageItem.TYPE_BOTTOM));
    }

    public void setMessageStatusListener(MessageStatusListener listener) {
        this.messageStatusListener = listener;
    }

    private void addMessageToTail(ChatMessageItem messageItem) {
        historyMessages.add(historyMessages.size() - 1, messageItem);
    }

    private void delTailMessage() {
        if (historyMessages.size() - 1 < 1) {
            return;
        }
        historyMessages.remove(historyMessages.size() - 2);
    }

    private void updateTailMessage(String message) {
        if (historyMessages.size() - 1 < 1) {
            return;
        }
        int index = historyMessages.size() - 2;
        ChatMessageItem old = historyMessages.get(index);
        historyMessages.set(index, new ChatMessageItem(old.itemType, message, old.id));
    }

    private void notifyStatus(int status) {
        if (messageStatusListener != null) {
            messageStatusListener.onMessageStatus(status);
        }
    }

    public void sendAIChatMessage(final String content) {
        if (sending) {
            Log.i(TAG, "sendAIChatMessage sending");
            return;
        }
        sending = true;

        addMessageToTail(new ChatMessageItem(ChatMessageItem.TYPE_ASK, content));
        addMessageToTail(new ChatMessageItem(ChatMessageItem.TYPE_PENDING));
        notifyStatus(UPDATE_ALL_MESSAGE);

        ioExecutor.execute(new Runnable() {
            @Override
            public void run() {
                MessageChatRepository.mockSse(content, new MessageChatRepository.ChatStreamListener() {
                    @Override
                    public void onSuccess(final MessageChatRepository.ResponseNode response) {
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                handleNode(response);
                            }
                        });
                    }

                    @Override
                    public void onFailure(Throwable throwable) {
                        Log.e(TAG, "mockSse error", throwable);
                    }
                });
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        sending = false;
                    }
                });
            }
        });
    }

    private void handleNode(MessageChatRepository.ResponseNode response) {
        if (response == null) {
            return;
        }
        if (response.mode == MessageChatRepository.MODE_CREATE) {
            delTailMessage();
            addMessageToTail(new ChatMessageItem(ChatMessageItem.TYPE_ANSWER, response.message));
            notifyStatus(UPDATE_ALL_MESSAGE);
        } else if (response.mode == MessageChatRepository.MODE_UPDATE) {
            updateTailMessage(response.message);
            notifyStatus(UPDATE_ALL_MESSAGE);
        } else if (response.mode == MessageChatRepository.MODE_END) {
            updateTailMessage(response.message);
            notifyStatus(UPDATE_ALL_MESSAGE);
        }
    }

    public void cancel() {
        messageStatusListener = null;
        ioExecutor.shutdownNow();
    }
}

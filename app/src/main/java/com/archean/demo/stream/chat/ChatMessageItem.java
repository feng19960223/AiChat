package com.archean.demo.stream.chat;

import java.util.UUID;

public class ChatMessageItem {
    public static final int TYPE_ASK = 1;
    public static final int TYPE_ANSWER = 2;
    public static final int TYPE_PENDING = 5;
    public static final int TYPE_BOTTOM = 6;

    public final int itemType;
    public String message;
    public final String id;

    public ChatMessageItem(int itemType) {
        this(itemType, "");
    }

    public ChatMessageItem(int itemType, String message) {
        this(itemType, message, UUID.randomUUID().toString());
    }

    public ChatMessageItem(int itemType, String message, String id) {
        this.itemType = itemType;
        this.message = message == null ? "" : message;
        this.id = id;
    }
}

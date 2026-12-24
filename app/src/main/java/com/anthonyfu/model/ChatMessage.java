package com.anthonyfu.model;

/** 客服對話的一則訊息。 */
public class ChatMessage {
    public final String text;
    public final boolean fromUser;

    public ChatMessage(String text, boolean fromUser) {
        this.text = text;
        this.fromUser = fromUser;
    }
}

package com.anthonyfu.data;

import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.anthonyfu.model.ChatMessage;

import java.util.ArrayList;
import java.util.List;

/** 客服對話；目前為模擬回覆，之後改接後端。 */
public class ChatStore {
    public static final String AGENT_NAME = "小助手";
    private static final long REPLY_DELAY_MS = 1000;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final MutableLiveData<List<ChatMessage>> messages = new MutableLiveData<>(new ArrayList<>());

    public ChatStore() {
        add(new ChatMessage("您好！有什麼我可以幫助您的嗎？", false));
    }

    public LiveData<List<ChatMessage>> messages() {
        return messages;
    }

    public void send(String text) {
        if (text.trim().isEmpty()) return;
        add(new ChatMessage(text, true));
        handler.postDelayed(
                () -> add(new ChatMessage("您剛才說: \"" + text + "\"，我會盡快回覆您。", false)), REPLY_DELAY_MS);
    }

    private void add(ChatMessage message) {
        List<ChatMessage> updated = new ArrayList<>(messages.getValue());
        updated.add(message);
        messages.setValue(updated);
    }
}

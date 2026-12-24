package com.anthonyfu;

import android.app.Application;

import com.anthonyfu.data.CharacterStore;
import com.anthonyfu.data.ChatStore;
import com.anthonyfu.data.ContentStore;
import com.anthonyfu.data.Preferences;
import com.anthonyfu.data.Router;

/** 持有各畫面共用的狀態。 */
public class App extends Application {
    private static App instance;

    private ContentStore content;
    private CharacterStore characters;
    private Preferences preferences;
    private ChatStore chat;
    private Router router;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        content = new ContentStore();
        characters = new CharacterStore();
        preferences = new Preferences(this);
        chat = new ChatStore();
        router = new Router();
    }

    public static ContentStore content() {
        return instance.content;
    }

    public static CharacterStore characters() {
        return instance.characters;
    }

    public static Preferences preferences() {
        return instance.preferences;
    }

    public static ChatStore chat() {
        return instance.chat;
    }

    public static Router router() {
        return instance.router;
    }
}

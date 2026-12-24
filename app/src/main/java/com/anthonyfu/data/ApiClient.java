package com.anthonyfu.data;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.Type;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/** 後端 ChineseArtwork 的 Web API。 */
public final class ApiClient {
    private static final String BASE_URL = "https://chinese-artwork.anthonyfu.duckdns.org";
    private static final String TAG = "ApiClient";
    private static final int TIMEOUT_MS = 15_000;
    /** 網址路徑中不需要編碼的字元。 */
    private static final String PLAIN = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-._~/";

    private static final Gson GSON = new Gson();
    private static final Executor NETWORK = Executors.newFixedThreadPool(4);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private ApiClient() {
    }

    /**
     * 在背景以 GET 取得 JSON，結果回到主執行緒。
     * 連不上、狀態碼不是 2xx 或格式不符時呼叫 onFailure。
     */
    static <T> void get(String path, Type type, Consumer<T> onSuccess, Runnable onFailure) {
        NETWORK.execute(() -> {
            try {
                T value = read(BASE_URL + "/api/" + path, type);
                MAIN.post(() -> onSuccess.accept(value));
            } catch (IOException | JsonParseException e) {
                Log.w(TAG, "無法取得 " + path, e);
                MAIN.post(onFailure);
            }
        });
    }

    private static <T> T read(String url, Type type) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(TIMEOUT_MS);
        connection.setReadTimeout(TIMEOUT_MS);
        try {
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) throw new IOException("HTTP " + status);
            try (Reader reader = new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8)) {
                T value = GSON.fromJson(reader, type);
                if (value == null) throw new IOException("Empty response");
                return value;
            }
        } finally {
            connection.disconnect();
        }
    }

    /** 後端回傳的圖片路徑（/upload/...，可能含中文與空白）補上網域。 */
    public static String imageUrl(String path) {
        return path == null ? null : BASE_URL + encode(path);
    }

    /** 以 UTF-8 百分號編碼，保留路徑的斜線。 */
    static String encode(String text) {
        StringBuilder encoded = new StringBuilder();
        for (byte value : text.getBytes(StandardCharsets.UTF_8)) {
            if (PLAIN.indexOf(value) >= 0) {
                encoded.append((char) value);
            } else {
                encoded.append(String.format(Locale.ROOT, "%%%02X", value & 0xff));
            }
        }
        return encoded.toString();
    }
}

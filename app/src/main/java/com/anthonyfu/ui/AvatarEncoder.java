package com.anthonyfu.ui;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ImageDecoder;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.Uri;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

/** 把選到的照片裁成 256×256 的 JPEG，以 Base64 文字保存。 */
public final class AvatarEncoder {
    private static final int SIDE = 256;
    private static final int QUALITY = 85;

    private AvatarEncoder() {
    }

    /** 需在背景執行；會套用照片的旋轉方向，無法讀取時丟出 IOException。 */
    static String encode(ContentResolver resolver, Uri uri) throws IOException {
        Bitmap photo = ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri), (decoder, info, source) -> {
            decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            // 短邊至少留 256，長寬比極端的照片才不會糊掉
            int shortSide = Math.min(info.getSize().getWidth(), info.getSize().getHeight());
            decoder.setTargetSampleSize(Math.max(1, shortSide / SIDE));
        });
        Bitmap square = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(square);
        canvas.drawColor(0xffffffff); // 透明圖片的底色
        float scale = (float) SIDE / Math.min(photo.getWidth(), photo.getHeight());
        float width = photo.getWidth() * scale;
        float height = photo.getHeight() * scale;
        float left = (SIDE - width) / 2;
        float top = (SIDE - height) / 2;
        canvas.drawBitmap(photo, null, new RectF(left, top, left + width, top + height),
                new Paint(Paint.FILTER_BITMAP_FLAG));
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        square.compress(Bitmap.CompressFormat.JPEG, QUALITY, output);
        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP);
    }

    /** 沒有頭像時為 null。 */
    public static Bitmap decode(String avatar) {
        if (avatar == null) return null;
        byte[] data = Base64.decode(avatar, Base64.DEFAULT);
        return BitmapFactory.decodeByteArray(data, 0, data.length);
    }
}

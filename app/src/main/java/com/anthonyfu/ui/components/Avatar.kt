package com.anthonyfu.ui.components

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import com.anthonyfu.model.Member
import com.anthonyfu.model.firstCharacter
import com.anthonyfu.ui.theme.LocalPalette
import com.anthonyfu.ui.theme.fixedBrush
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/** 圓形頭像；沒有圖片時顯示名字首字。 */
@Composable
fun Avatar(member: Member, size: Dp) {
    val palette = LocalPalette.current
    val image = remember(member.avatar) { member.avatar?.let(AvatarEncoder::decode)?.asImageBitmap() }
    Box(
        Modifier.size(size).clip(CircleShape).background(palette.surface)
            .border(1.5.dp, palette.seal.copy(alpha = 0.5f), CircleShape).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(image, null, Modifier.fillMaxSize())
        } else {
            Text(firstCharacter(member.displayName.trim()), style = fixedBrush(size * 0.46f), color = palette.seal)
        }
    }
}

/** 把選到的照片裁成 256×256 的 JPEG，以 Base64 文字保存。 */
object AvatarEncoder {
    private const val SIDE = 256
    private const val QUALITY = 85

    /** 會套用照片的旋轉方向；無法讀取時丟出 IOException。 */
    suspend fun encode(resolver: ContentResolver, uri: Uri): String = withContext(Dispatchers.IO) {
        val photo = ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            // 短邊至少留 256，長寬比極端的照片才不會糊掉
            decoder.setTargetSampleSize(maxOf(1, minOf(info.size.width, info.size.height) / SIDE))
        }
        val scale = SIDE.toFloat() / minOf(photo.width, photo.height)
        val left = (SIDE - photo.width * scale) / 2
        val top = (SIDE - photo.height * scale) / 2
        val square = createBitmap(SIDE, SIDE)
        Canvas(square).apply {
            drawColor(android.graphics.Color.WHITE) // 透明圖片的底色
            drawBitmap(photo, null, RectF(left, top, SIDE - left, SIDE - top), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        val output = ByteArrayOutputStream()
        square.compress(Bitmap.CompressFormat.JPEG, QUALITY, output)
        Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
    }

    fun decode(avatar: String): Bitmap? {
        val data = Base64.decode(avatar, Base64.DEFAULT)
        return BitmapFactory.decodeByteArray(data, 0, data.size)
    }
}

package com.anthonyfu.ui.components

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import com.anthonyfu.R
import com.anthonyfu.data.ApiClient
import com.anthonyfu.data.Upload
import com.anthonyfu.model.Member
import com.anthonyfu.model.firstCharacter
import com.anthonyfu.ui.theme.LocalPalette
import com.anthonyfu.ui.theme.fixedBrush
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

/** 圓形頭像；沒有圖片時顯示名字首字，沒有登入時顯示人像。 */
@Composable
fun Avatar(member: Member?, size: Dp) = Avatar(member?.name, member?.avatarUrl, size)

@Composable
fun Avatar(name: String?, imageUrl: String?, size: Dp) {
    val palette = LocalPalette.current
    Box(
        Modifier.size(size).clip(CircleShape).background(palette.surface)
            .border(1.5.dp, palette.seal.copy(alpha = 0.5f), CircleShape).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        val url = ApiClient.imageUrl(imageUrl)
        val image = url?.let { remoteBitmap(it) }
        when {
            image != null -> Image(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            name != null -> Text(firstCharacter(name.trim()), style = fixedBrush(size * 0.46f), color = palette.seal)
            else -> Icon(painterResource(R.drawable.ic_person), null, Modifier.size(size * 0.6f), palette.seal)
        }
    }
}

/** 把選到的照片縮小成要上傳的圖片；會套用照片的旋轉方向，無法讀取時丟出 IOException。 */
object ImageEncoder {
    private const val AVATAR_SIDE = 512
    private const val SEAL_SIDE = 600
    private const val QUALITY = 88

    /** 頭像：置中裁成正方形的 JPEG。 */
    suspend fun avatar(resolver: ContentResolver, uri: Uri): Upload = withContext(Dispatchers.IO) {
        val photo = decode(resolver, uri) { width, height -> minOf(width, height) / AVATAR_SIDE }
        val scale = AVATAR_SIDE.toFloat() / minOf(photo.width, photo.height)
        val left = (AVATAR_SIDE - photo.width * scale) / 2
        val top = (AVATAR_SIDE - photo.height * scale) / 2
        val square = createBitmap(AVATAR_SIDE, AVATAR_SIDE)
        Canvas(square).apply {
            drawColor(android.graphics.Color.WHITE) // 透明圖片的底色
            drawBitmap(photo, null, RectF(left, top, AVATAR_SIDE - left, AVATAR_SIDE - top), Paint(Paint.FILTER_BITMAP_FLAG))
        }
        Upload(compress(square, Bitmap.CompressFormat.JPEG), isPng = false)
    }

    /** 印章：保留比例與透明背景的 PNG。 */
    suspend fun seal(resolver: ContentResolver, uri: Uri): Upload = withContext(Dispatchers.IO) {
        val photo = decode(resolver, uri) { width, height -> maxOf(width, height) / SEAL_SIDE }
        val scale = minOf(1f, SEAL_SIDE.toFloat() / maxOf(photo.width, photo.height))
        val small = photo.scale(maxOf(1, (photo.width * scale).toInt()), maxOf(1, (photo.height * scale).toInt()))
        Upload(compress(small, Bitmap.CompressFormat.PNG), isPng = true)
    }

    private fun decode(resolver: ContentResolver, uri: Uri, sample: (Int, Int) -> Int): Bitmap =
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetSampleSize(maxOf(1, sample(info.size.width, info.size.height)))
        }

    private fun compress(bitmap: Bitmap, format: Bitmap.CompressFormat) =
        ByteArrayOutputStream().also { bitmap.compress(format, QUALITY, it) }.toByteArray()
}

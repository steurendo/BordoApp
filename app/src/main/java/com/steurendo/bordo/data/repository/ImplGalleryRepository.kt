package com.steurendo.bordo.data.repository

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.MediaStore
import androidx.core.net.toUri
import com.steurendo.bordo.domain.model.AlbumPhoto
import com.steurendo.bordo.domain.model.CropMask
import com.steurendo.bordo.domain.model.EffectParams
import com.steurendo.bordo.domain.model.PaddingEffect
import com.steurendo.bordo.domain.repository.GalleryRepository
import com.steurendo.bordo.utils.ImagePadding
import com.steurendo.bordo.utils.Logger
import com.steurendo.bordo.utils.crop
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

class ImplGalleryRepository @Inject constructor(
    @ApplicationContext context: Context
) : GalleryRepository {
    private val contentResolver = context.contentResolver

    companion object {
        private const val WORKING_FOLDER_PATH = "DCIM/Bordo"
    }

    override suspend fun clearAlbumDirectory(albumName: String): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val deleted = contentResolver.delete(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    "${MediaStore.Images.Media.RELATIVE_PATH} = ?",
                    arrayOf(getAlbumRelativePath(albumName))
                )
                Logger.d("Deleted $deleted images of album \"$albumName\"", "clearAlbumDirectory")
                true
            } catch (e: Exception) {
                Logger.e("Unable to clear album \"$albumName\": $e", "clearAlbumDirectory")
                false
            }
        }

    override suspend fun exportPhoto(
        photo: AlbumPhoto,
        aspectRatio: Float,
        effect: PaddingEffect,
        params: EffectParams,
        albumName: String,
        fileName: String
    ): Boolean = withContext(Dispatchers.Default) {
        try {
            val originalBitmap = getBitmapFromUri(photo.uriString.toUri(), photo.cropMask, aspectRatio)
            val croppedBitmap = originalBitmap.crop(photo.cropMask)
            if (croppedBitmap !== originalBitmap) originalBitmap.recycle()

            val outBitmap = ImagePadding.getPaddedImage(
                image = croppedBitmap,
                outputAspectRatio = aspectRatio,
                effect = effect,
                params = params
            )
            croppedBitmap.recycle()

            val saved = saveBitmapImage(
                bitmap = outBitmap,
                albumName = albumName,
                fileName = fileName
            )
            outBitmap.recycle()
            saved
        } catch (e: Exception) {
            Logger.e("Unable to export \"$fileName\": $e", "exportPhoto")
            false
        } catch (e: OutOfMemoryError) {
            Logger.e("Not enough memory to export \"$fileName\": $e", "exportPhoto")
            false
        }
    }

    private fun getAlbumRelativePath(albumName: String): String = "$WORKING_FOLDER_PATH/$albumName/"

    private fun getBitmapFromUri(uri: Uri, cropMask: CropMask, outputAspectRatio: Float): Bitmap {
        val src = ImageDecoder.createSource(contentResolver, uri)
        val decodedBitmap = ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val scale = ImagePadding.getExportScale(
                width = info.size.width,
                height = info.size.height,
                cropMask = cropMask,
                outputAspectRatio = outputAspectRatio
            )
            if (scale < 1f)
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1)
                )
        }
        val bitmap =
            if (decodedBitmap.config == Bitmap.Config.ARGB_8888) decodedBitmap
            else decodedBitmap.copy(Bitmap.Config.ARGB_8888, false)
                .also { decodedBitmap.recycle() }
        Logger.d(
            "Bitmap obtained (Uri: ${uri}).\nWidth: ${bitmap.width}; Height: ${bitmap.height}",
            customTag = "getBitmapFromUri"
        )
        return bitmap
    }

    private fun saveBitmapImage(bitmap: Bitmap, albumName: String, fileName: String): Boolean {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.DATE_TAKEN, System.currentTimeMillis())
            put(MediaStore.Images.Media.RELATIVE_PATH, getAlbumRelativePath(albumName))
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri == null) {
            Logger.e("Failed to create new uri for image \"$fileName\"", "saveBitmapImage")
            return false
        }

        var saved = false
        try {
            val written = contentResolver.openOutputStream(uri)?.use { os ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 100, os)
            } ?: false
            if (written) {
                val published = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                saved = contentResolver.update(uri, published, null, null) > 0
            }
        } finally {
            if (!saved) contentResolver.delete(uri, null, null)
        }
        return saved
    }
}

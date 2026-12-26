package com.steurendo.bordo.data.repository

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.core.net.toUri
import androidx.exifinterface.media.ExifInterface
import com.steurendo.bordo.domain.model.PhotoSize
import com.steurendo.bordo.domain.repository.IORepository
import com.steurendo.bordo.utils.Logger
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject

class ImplIORepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) : IORepository {
    private val contentResolver = context.contentResolver

    override suspend fun getImageDimensions(uriString: String): PhotoSize =
        withContext(Dispatchers.IO) { readImageDimensions(uriString) }

    private fun readImageDimensions(uriString: String): PhotoSize {
        val uri = uriString.toUri()
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        contentResolver.openInputStream(uri).use {
            BitmapFactory.decodeStream(it, null, options)
        }
        val rawWidth = options.outWidth
        val rawHeight = options.outHeight
        if (rawWidth <= 0 || rawHeight <= 0) {
            Logger.e(
                "Unable to read image dimensions (Uri: ${uri}).",
                customTag = "getImageDimensions"
            )
            return PhotoSize(rawWidth, rawHeight)
        }

        // BitmapFactory reports the dimensions of the stored pixels and ignores the EXIF
        // orientation tag, while ImageDecoder/Coil apply it when decoding. For images that are
        // stored rotated the two would not be the same, so the EXIF orientation is applied here.
        val swapDimensions = hasSwappedExifOrientation(uri)
        val size: PhotoSize =
            if (swapDimensions) PhotoSize(rawHeight, rawWidth)
            else PhotoSize(rawWidth, rawHeight)

        Logger.d(
            "Image dimensions obtained (Uri: ${uri}).\n" +
                    "Width: ${size.width}; Height: ${size.height} " +
                    "(raw: ${rawWidth}x${rawHeight}; exif swap: ${swapDimensions})",
            customTag = "getImageDimensions"
        )
        return size
    }

    /**
     * Returns true when the EXIF orientation of the image implies a 90° or 270° rotation,
     * i.e. when the decoded bitmap has width and height swapped with respect to the stored pixels.
     */
    private fun hasSwappedExifOrientation(uri: Uri): Boolean {
        return try {
            contentResolver.openInputStream(uri)?.use { inputStream ->
                val orientation = ExifInterface(inputStream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
                when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90,
                    ExifInterface.ORIENTATION_ROTATE_270,
                    ExifInterface.ORIENTATION_TRANSPOSE,
                    ExifInterface.ORIENTATION_TRANSVERSE -> true

                    else -> false
                }
            } ?: false
        } catch (e: Exception) {
            Logger.e(
                "Unable to read the EXIF orientation (Uri: ${uri}): ${e.message}",
                customTag = "getImageDimensions"
            )
            false
        }
    }

    override suspend fun savePhotoToLocal(uriString: String): String =
        withContext(Dispatchers.IO) { copyPhotoToLocal(uriString) }

    private fun copyPhotoToLocal(uriString: String): String {
        val fileName = UUID.randomUUID().toString() + ".jpg"
        val inputStream = context.contentResolver.openInputStream(uriString.toUri())
        val outputStream = context.openFileOutput(fileName, Context.MODE_PRIVATE)
        inputStream?.use { input ->
            outputStream.use { output ->
                input.copyTo(output)
            }
        }
        return File(context.filesDir, fileName).toUri().toString()
    }

    override suspend fun deletePhotoFromLocal(uriString: String): Boolean =
        withContext(Dispatchers.IO) {
            val result = uriString.toUri().path?.let { File(it).delete() } ?: false
            Logger.d("Deleting: ${if (result) "success" else "failed"}")
            return@withContext result
        }
}
package com.steurendo.bordo.utils

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import com.google.android.renderscript.Toolkit
import com.steurendo.bordo.domain.model.BlurEffectParams
import com.steurendo.bordo.domain.model.CropMask
import com.steurendo.bordo.domain.model.EffectParams
import com.steurendo.bordo.domain.model.PaddingEffect
import com.steurendo.bordo.domain.model.WhiteBlackEffectParams
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

object ImagePadding {
    private const val MAX_BLUR_RADIUS_ALLOWED = 25
    private const val NORMALIZED_IMAGE_SIZE = 400
    private const val MAX_EXPORT_PIXELS = 50_000_000f
    const val RADIUS_PER_SIZE_RATIO = MAX_BLUR_RADIUS_ALLOWED.toFloat() / NORMALIZED_IMAGE_SIZE

    fun getExportScale(
        width: Int,
        height: Int,
        cropMask: CropMask,
        outputAspectRatio: Float
    ): Float {
        val croppedWidth = width * (1 - (cropMask.left + cropMask.right))
        val croppedHeight = height * (1 - (cropMask.top + cropMask.bottom))
        val outputWidth = max(croppedWidth, croppedHeight * outputAspectRatio)
        val outputHeight = max(croppedHeight, croppedWidth / outputAspectRatio)
        val pixels = max(width.toFloat() * height, outputWidth * outputHeight)
        return min(1f, sqrt(MAX_EXPORT_PIXELS / pixels))
    }

    fun getPaddedImage(
        image: Bitmap,
        outputAspectRatio: Float,
        effect: PaddingEffect,
        params: EffectParams
    ): Bitmap {
        val outImg = createBitmap(
            max(image.width, (image.height * outputAspectRatio).roundToInt()),
            max(image.height, (image.width / outputAspectRatio).roundToInt())
        )
        val canvas = Canvas(outImg)
        when (effect) {
            PaddingEffect.WhiteBlack ->
                canvas.drawColor(if ((params as WhiteBlackEffectParams).isBlack) Color.BLACK else Color.WHITE)

            PaddingEffect.Blur ->
                canvas.drawBlurredBackground(image, (params as BlurEffectParams).blurRadius)
        }
        val offsetW = (outImg.width - image.width) / 2
        val offsetH = (outImg.height - image.height) / 2
        canvas.drawBitmap(image, offsetW.toFloat(), offsetH.toFloat(), null)
        return outImg
    }

    private fun Canvas.drawBlurredBackground(image: Bitmap, radiusFactor: Float) {
        val paint = Paint(Paint.FILTER_BITMAP_FLAG)
        val cropRect = getCenterCropRect(image, this.width.toFloat() / this.height)
        val outputRect = Rect(0, 0, this.width, this.height)
        val radius = (MAX_BLUR_RADIUS_ALLOWED * radiusFactor).toInt()
        if (radius == 0) {
            drawBitmap(image, cropRect, outputRect, paint)
            return
        }

        val scaleFactor = NORMALIZED_IMAGE_SIZE.toFloat() / min(this.width, this.height)
        val downscaledImage = createBitmap(
            (this.width * scaleFactor).roundToInt(),
            (this.height * scaleFactor).roundToInt()
        )
        Canvas(downscaledImage).drawBitmap(
            image,
            cropRect,
            Rect(0, 0, downscaledImage.width, downscaledImage.height),
            paint
        )
        val blurredImage = Toolkit.blur(downscaledImage, radius)
        downscaledImage.recycle()
        drawBitmap(blurredImage, null, outputRect, paint)
        blurredImage.recycle()
    }

    fun Bitmap.blur(radiusFactor: Float): Bitmap {
        val radius: Int = (MAX_BLUR_RADIUS_ALLOWED * radiusFactor).toInt()
        if (radius == 0)
            return this

        val targetWidth = this.width
        val targetHeight = this.height
        val scaleFactor: Float =
            NORMALIZED_IMAGE_SIZE.toFloat() / min(this.width, this.height)
        val downscaledImage = this.scale(scaleFactor)
        val blurredImage = Toolkit.blur(downscaledImage, radius)
        if (downscaledImage !== this) downscaledImage.recycle()

        val rescaledImage = blurredImage.scale(targetWidth, targetHeight)
        if (rescaledImage !== blurredImage) blurredImage.recycle()

        return rescaledImage
    }

    private fun getCenterCropRect(image: Bitmap, aspectRatio: Float): Rect {
        val width = min(image.width, (image.height * aspectRatio).roundToInt()).coerceAtLeast(1)
        val height = min(image.height, (image.width / aspectRatio).roundToInt()).coerceAtLeast(1)
        val left = (image.width - width) / 2
        val top = (image.height - height) / 2
        return Rect(left, top, left + width, top + height)
    }
}

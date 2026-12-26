package com.steurendo.bordo.utils

import android.graphics.Bitmap
import androidx.core.graphics.scale
import com.steurendo.bordo.domain.model.CropMask
import kotlin.math.roundToInt

fun Bitmap.crop(cropMask: CropMask): Bitmap {
    val x = (cropMask.left * this.width).roundToInt().coerceIn(0, this.width - 1)
    val y = (cropMask.top * this.height).roundToInt().coerceIn(0, this.height - 1)
    return Bitmap.createBitmap(
        this,
        x,
        y,
        (this.width * (1 - (cropMask.left + cropMask.right))).roundToInt()
            .coerceIn(1, this.width - x),
        (this.height * (1 - (cropMask.top + cropMask.bottom))).roundToInt()
            .coerceIn(1, this.height - y)
    )
}

fun Bitmap.scale(factor: Float): Bitmap =
    this.scale((this.width * factor).toInt(), (this.height * factor).toInt())
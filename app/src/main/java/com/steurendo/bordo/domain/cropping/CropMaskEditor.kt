package com.steurendo.bordo.domain.cropping

import com.steurendo.bordo.domain.model.AlbumPhoto
import com.steurendo.bordo.domain.model.CropMask
import com.steurendo.bordo.domain.model.aspectRatio
import kotlin.math.abs

enum class CropSide { Left, Top, Right, Bottom }

enum class CropCorner(val horizontal: CropSide, val vertical: CropSide) {
    LeftTop(CropSide.Left, CropSide.Top),
    RightTop(CropSide.Right, CropSide.Top),
    BottomRight(CropSide.Right, CropSide.Bottom),
    BottomLeft(CropSide.Left, CropSide.Bottom)
}

class CropMaskEditor(
    private val photo: AlbumPhoto,
    private val referenceAspectRatio: Float
) {
    fun fitToReference(): CropMask {
        if (photo.aspectRatio < referenceAspectRatio) {
            val border = (1 - photo.aspectRatio / referenceAspectRatio) / 2
            return CropMask(top = border, bottom = border)
        }
        val border = (1 - referenceAspectRatio / photo.aspectRatio) / 2
        return CropMask(left = border, right = border)
    }

    fun move(mask: CropMask, offsetX: Float, offsetY: Float): CropMask {
        val maxX = mask.left + mask.right
        val maxY = mask.top + mask.bottom
        return CropMask(
            left = (mask.left + offsetX).coerceIn(0f, maxX),
            right = (mask.right - offsetX).coerceIn(0f, maxX),
            top = (mask.top + offsetY).coerceIn(0f, maxY),
            bottom = (mask.bottom - offsetY).coerceIn(0f, maxY)
        )
    }

    fun resizeSide(mask: CropMask, side: CropSide, offset: Float): CropMask {
        val max = MAX_CROPPED_FRACTION - mask[side.opposite]
        return mask.with(side, (mask[side] + side.inward(offset)).coerceIn(0f, max))
    }

    fun resizeCorner(
        mask: CropMask,
        corner: CropCorner,
        offsetX: Float,
        offsetY: Float
    ): CropMask = resizeSide(
        mask = resizeSide(mask, corner.horizontal, offsetX),
        side = corner.vertical,
        offset = offsetY
    )

    fun resizeCornerKeepingRatio(
        mask: CropMask,
        corner: CropCorner,
        offsetX: Float,
        offsetY: Float
    ): CropMask {
        val startX = mask[corner.horizontal]
        val startY = mask[corner.vertical]

        val amountX = corner.horizontal.inward(offsetX) * photo.width
        val amountY = corner.vertical.inward(offsetY) * photo.height
        val deltaY = (amountX + amountY) / (referenceAspectRatio + 1)
        val deltaX = referenceAspectRatio * deltaY
        var x = startX + deltaX / photo.width
        var y = startY + deltaY / photo.height

        val coercedX = x.coerceIn(0f, 1f)
        val coercedY = y.coerceIn(0f, 1f)
        val exceedsX = x != coercedX
        val exceedsY = y != coercedY
        if (exceedsX && exceedsY) {
            // The side exceeding the most is stopped at the border, the other one follows it
            if (abs(coercedX - x) > abs(coercedY - y)) {
                x = coercedX
                y = startY + (x - startX) / referenceAspectRatio * photo.aspectRatio
            } else {
                y = coercedY
                x = startX + (y - startY) * referenceAspectRatio / photo.aspectRatio
            }
        } else if (exceedsX) {
            x = coercedX
            y = startY + (x - startX) / referenceAspectRatio
        } else if (exceedsY) {
            y = coercedY
            x = startX + (y - startY) * referenceAspectRatio
        }
        return mask.with(corner.horizontal, x).with(corner.vertical, y)
    }

    private val CropSide.opposite: CropSide
        get() = when (this) {
            CropSide.Left -> CropSide.Right
            CropSide.Top -> CropSide.Bottom
            CropSide.Right -> CropSide.Left
            CropSide.Bottom -> CropSide.Top
        }

    private fun CropSide.inward(offset: Float): Float = when (this) {
        CropSide.Left, CropSide.Top -> offset
        CropSide.Right, CropSide.Bottom -> -offset
    }

    private operator fun CropMask.get(side: CropSide): Float = when (side) {
        CropSide.Left -> left
        CropSide.Top -> top
        CropSide.Right -> right
        CropSide.Bottom -> bottom
    }

    private fun CropMask.with(side: CropSide, value: Float): CropMask = when (side) {
        CropSide.Left -> copy(left = value)
        CropSide.Top -> copy(top = value)
        CropSide.Right -> copy(right = value)
        CropSide.Bottom -> copy(bottom = value)
    }

    companion object {
        const val MAX_CROPPED_FRACTION = 0.8f
    }
}
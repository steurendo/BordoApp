package com.steurendo.bordo.domain.cropping

import com.steurendo.bordo.domain.model.AlbumPhoto
import com.steurendo.bordo.domain.model.CropMask
import com.steurendo.bordo.domain.model.aspectRatio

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

    fun resizeSide(mask: CropMask, side: CropSide, offset: Float): CropMask =
        mask.with(side, (mask[side] + side.inward(offset)).coerceIn(0f, mask.maxOf(side)))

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
        val widthPerDelta = photo.width / referenceAspectRatio
        val minDelta = maxOf(-startX * widthPerDelta, -startY * photo.height)
        val maxDelta = minOf(
            (mask.maxOf(corner.horizontal) - startX) * widthPerDelta,
            (mask.maxOf(corner.vertical) - startY) * photo.height
        )
        val delta = ((amountX + amountY) / (referenceAspectRatio + 1)).coerceIn(minDelta, maxDelta)

        val x = (startX + delta / widthPerDelta).coerceAtLeast(0f)
        val y = (startY + delta / photo.height).coerceAtLeast(0f)
        return mask.with(corner.horizontal, x).with(corner.vertical, y)
    }

    private fun CropMask.maxOf(side: CropSide): Float =
        (MAX_CROPPED_FRACTION - this[side.opposite]).coerceAtLeast(this[side])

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
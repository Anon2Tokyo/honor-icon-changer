package com.soyo.iconwidget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.Drawable
import kotlin.math.min

object IconRenderer {

    fun drawableToBitmap(drawable: Drawable, size: Int = 256): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, size, size)
        drawable.draw(canvas)
        return bitmap
    }

    /**
     * Center-crops [source] into a square, applies [cornerPercent] (0..50) rounded corners,
     * and scales it inside a [outputSize]x[outputSize] transparent canvas according to [scalePercent] (70..100).
     */
    fun render(
        source: Bitmap,
        cornerPercent: Int,
        scalePercent: Int,
        outputSize: Int = 256
    ): Bitmap {
        val clampedCorner = cornerPercent.coerceIn(0, 50)
        val clampedScale = scalePercent.coerceIn(70, 100)

        // 1. Center crop source to square
        val side = min(source.width, source.height)
        val xOffset = (source.width - side) / 2
        val yOffset = (source.height - side) / 2
        val cropped = Bitmap.createBitmap(source, xOffset, yOffset, side, side)

        // 2. Compute inner icon dimensions based on scalePercent
        val innerSize = (outputSize * (clampedScale / 100f)).toInt().coerceAtLeast(32)
        val scaled = Bitmap.createScaledBitmap(cropped, innerSize, innerSize, true)

        // 3. Draw rounded bitmap centered onto transparent output canvas
        val output = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val left = (outputSize - innerSize) / 2f
        val top = (outputSize - innerSize) / 2f
        val rect = RectF(left, top, left + innerSize, top + innerSize)
        val radius = innerSize * (clampedCorner / 100f)

        val clipPath = Path().apply {
            addRoundRect(rect, radius, radius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(scaled, left, top, paint)
        canvas.restore()

        if (cropped != source) cropped.recycle()
        if (scaled != cropped) scaled.recycle()

        return output
    }
}

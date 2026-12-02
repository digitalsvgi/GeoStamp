package com.geostamp.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.text.StaticLayout
import android.text.TextPaint

/** Burns the stamp text into the bottom of a photo. */
object Stamper {

    fun stamp(src: Bitmap, lines: List<String>): Bitmap {
        val bmp = src.copy(Bitmap.Config.ARGB_8888, true)
        if (lines.isEmpty()) return bmp

        val canvas = Canvas(bmp)
        val base = minOf(bmp.width, bmp.height).toFloat()
        val textSize = base * 0.034f
        val pad = base * 0.03f
        val gap = textSize * 0.25f

        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            this.textSize = textSize
            setShadowLayer(textSize * 0.08f, 0f, 0f, Color.BLACK)
        }
        val width = (bmp.width - 2 * pad).toInt()
        val layouts = lines.map {
            StaticLayout.Builder.obtain(it, 0, it.length, paint, width).setMaxLines(3).build()
        }
        val total = layouts.sumOf { it.height } + gap * (layouts.size - 1) + 2 * pad
        val top = bmp.height - total

        val bg = Paint().apply { color = Color.argb(150, 0, 0, 0) }
        canvas.drawRect(0f, top, bmp.width.toFloat(), bmp.height.toFloat(), bg)

        var y = top + pad
        for (l in layouts) {
            canvas.save()
            canvas.translate(pad, y)
            l.draw(canvas)
            canvas.restore()
            y += l.height + gap
        }
        return bmp
    }
}

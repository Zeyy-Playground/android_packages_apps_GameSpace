/*
 * SPDX-License-Identifier: Apache-2.0
 */
package io.chaldeaprjkt.gamespace.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import io.chaldeaprjkt.gamespace.R

class PageDotsView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var count = 1
    private var current = 0

    fun show(pages: Int, page: Int) {
        count = pages
        current = page
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        if (count < 2) return
        val density = resources.displayMetrics.density
        var x = width / 2f - (count - 1) * 6 * density
        paint.color = context.getColor(R.color.player_primary)
        for (i in 0 until count) {
            paint.alpha = if (i == current) 255 else 80
            canvas.drawCircle(x, height / 2f, 3 * density, paint)
            x += 12 * density
        }
    }
}

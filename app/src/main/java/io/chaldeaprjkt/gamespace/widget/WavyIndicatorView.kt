/*
 * SPDX-License-Identifier: Apache-2.0
 */
package io.chaldeaprjkt.gamespace.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import io.chaldeaprjkt.gamespace.R
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/** Page indicator where the current page is drawn as a short wave. */
class WavyIndicatorView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val density = resources.displayMetrics.density
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.libraryOnSurfaceVariant)
        alpha = 90
    }
    private val wave = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = context.getColor(R.color.libraryPrimary)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 6 * density
    }
    private val path = Path()
    private var count = 0
    private var current = 0

    fun show(pages: Int, page: Int) {
        count = pages
        current = page
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        if (count < 2) return
        val shown = min(count, MAX_DOTS)
        val first = (current - shown / 2).coerceIn(0, count - shown)
        val gap = 8 * density
        val dotSize = 7 * density
        val waveWidth = 42 * density
        val cy = height / 2f
        var x = (width - (shown - 1) * (dotSize + gap) - waveWidth) / 2f
        for (i in first until first + shown) {
            if (i == current) {
                path.reset()
                path.moveTo(x, cy)
                for (step in 1..STEPS) {
                    val t = step / STEPS.toFloat()
                    val y = cy + 3 * density * sin(t * waveWidth / (32 * density) * 2 * PI.toFloat())
                    path.lineTo(x + t * waveWidth, y)
                }
                canvas.drawPath(path, wave)
                x += waveWidth + gap
            } else {
                canvas.drawCircle(x + dotSize / 2, cy, dotSize / 2, dot)
                x += dotSize + gap
            }
        }
    }

    companion object {
        private const val MAX_DOTS = 7
        private const val STEPS = 40
    }
}

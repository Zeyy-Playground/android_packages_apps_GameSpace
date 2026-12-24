/*
 * SPDX-License-Identifier: Apache-2.0
 */
package io.chaldeaprjkt.gamespace.widget

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.graphics.ColorUtils
import io.chaldeaprjkt.gamespace.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Page indicator that follows the scroll position. The current page is a flowing wave,
 * which shrinks into a dot while the neighbouring dot stretches into the wave.
 */
class WavyIndicatorView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val density = resources.displayMetrics.density
    private val dotColor = ColorUtils.setAlphaComponent(
        context.getColor(R.color.libraryOnSurfaceVariant), DOT_ALPHA
    )
    private val waveColor = context.getColor(R.color.libraryPrimary)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private var phase = 0f

    var count = 0
        set(value) {
            field = value
            invalidate()
        }

    /** Page position, fractional while scrolling. */
    var position = 0f
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    private val flow = ValueAnimator.ofFloat(0f, 2 * PI.toFloat()).apply {
        duration = FLOW_MS
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        if (count < 2) return
        val pos = position.coerceIn(0f, count - 1f)
        val shown = min(count, MAX_DOTS)
        val first = (pos.roundToInt() - shown / 2).coerceIn(0, count - shown)
        val gap = 8 * density
        val dotSize = 7 * density
        val waveWidth = 42 * density
        val cy = height / 2f
        var x = (width - (shown - 1) * (dotSize + gap) - waveWidth) / 2f

        if (layoutDirection == LAYOUT_DIRECTION_RTL) canvas.scale(-1f, 1f, width / 2f, cy)

        for (i in first until first + shown) {
            val weight = (1f - abs(pos - i)).coerceAtLeast(0f)
            val itemWidth = dotSize + (waveWidth - dotSize) * weight
            val color = ColorUtils.blendARGB(dotColor, waveColor, weight)
            if (weight < 0.01f) {
                fill.color = color
                canvas.drawCircle(x + dotSize / 2, cy, dotSize / 2, fill)
            } else {
                drawWave(canvas, x, cy, itemWidth, weight, color)
            }
            x += itemWidth + gap
        }
    }

    private fun drawWave(canvas: Canvas, x: Float, cy: Float, itemWidth: Float, weight: Float, color: Int) {
        stroke.color = color
        stroke.strokeWidth = (7 - weight) * density
        val start = x + stroke.strokeWidth / 2
        val length = (itemWidth - stroke.strokeWidth).coerceAtLeast(0.1f)
        path.reset()
        for (step in 0..STEPS) {
            val along = length * step / STEPS
            val angle = along / (28 * density) * 2 * PI.toFloat() - phase
            val y = cy + 3 * density * weight * sin(angle)
            if (step == 0) path.moveTo(start, y) else path.lineTo(start + along, y)
        }
        canvas.drawPath(path, stroke)
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (isVisible && ValueAnimator.areAnimatorsEnabled()) {
            if (!flow.isStarted) flow.start()
        } else {
            flow.cancel()
        }
    }

    override fun onDetachedFromWindow() {
        flow.cancel()
        super.onDetachedFromWindow()
    }

    companion object {
        private const val MAX_DOTS = 7
        private const val STEPS = 40
        private const val DOT_ALPHA = 90
        private const val FLOW_MS = 1600L
    }
}

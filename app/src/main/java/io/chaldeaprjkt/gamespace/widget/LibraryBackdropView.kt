/*
 * SPDX-License-Identifier: Apache-2.0
 */
package io.chaldeaprjkt.gamespace.widget

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.graphics.ColorUtils
import io.chaldeaprjkt.gamespace.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Game coloured glow with slowly rotating shapes behind the library. */
class LibraryBackdropView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private class Blob(
        val x: Float, val y: Float, val radius: Float,
        val lobes: Int, val depth: Float, val color: Int, val alpha: Int, val turns: Int,
    ) {
        val path = Path()
    }

    private val density = resources.displayMetrics.density

    // x and y are fractions of the view size, radius is in dp
    private val blobs = listOf(
        Blob(.04f, .43f, 88f, 9, .09f, R.color.librarySecondaryContainer, 120, 1),
        Blob(.96f, .36f, 74f, 4, .20f, R.color.libraryTertiary, 60, -1),
        Blob(.89f, .69f, 22f, 12, .12f, R.color.libraryTertiary, 220, 2),
        Blob(.12f, .21f, 15f, 4, .24f, R.color.libraryPrimary, 170, -2),
    )
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowMatrix = Matrix()

    private var glowColor = context.getColor(R.color.libraryPrimary)
    private var glowTarget = glowColor
    private var colorAnimator: ValueAnimator? = null
    private var phase = 0f

    private val spin = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = SPIN_MS
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    init {
        blobs.forEach(::buildPath)
    }

    fun setGlowColor(color: Int) {
        if (color == glowTarget) return
        glowTarget = color
        colorAnimator?.cancel()
        colorAnimator = ValueAnimator.ofArgb(glowColor, color).apply {
            duration = COLOR_MS
            addUpdateListener {
                glowColor = it.animatedValue as Int
                updateShader()
                invalidate()
            }
            start()
        }
    }

    private fun buildPath(blob: Blob) {
        val base = blob.radius * density
        for (i in 0 until 360 step 2) {
            val angle = i * PI.toFloat() / 180f
            val r = base * (1f + blob.depth * cos(blob.lobes * angle))
            val x = r * cos(angle)
            val y = r * sin(angle)
            if (i == 0) blob.path.moveTo(x, y) else blob.path.lineTo(x, y)
        }
        blob.path.close()
    }

    private fun updateShader() {
        if (width == 0 || height == 0) return
        val shader = RadialGradient(
            0f, 0f, 1f,
            ColorUtils.setAlphaComponent(glowColor, GLOW_ALPHA),
            ColorUtils.setAlphaComponent(glowColor, 0),
            Shader.TileMode.CLAMP
        )
        glowMatrix.setScale(width * .46f, height * .56f)
        glowMatrix.postTranslate(width / 2f, height * .43f)
        shader.setLocalMatrix(glowMatrix)
        glowPaint.shader = shader
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        updateShader()
    }

    override fun onDraw(canvas: Canvas) {
        canvas.drawPaint(glowPaint)
        for (blob in blobs) {
            paint.color = context.getColor(blob.color)
            paint.alpha = blob.alpha
            canvas.save()
            canvas.translate(width * blob.x, height * blob.y)
            canvas.rotate(phase * blob.turns)
            canvas.drawPath(blob.path, paint)
            canvas.restore()
        }
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (isVisible && ValueAnimator.areAnimatorsEnabled()) {
            if (spin.isPaused) spin.resume() else if (!spin.isStarted) spin.start()
        } else if (spin.isStarted) {
            spin.pause()
        }
    }

    override fun onDetachedFromWindow() {
        spin.cancel()
        colorAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    companion object {
        private const val SPIN_MS = 60_000L
        private const val COLOR_MS = 350L
        private const val GLOW_ALPHA = 96
    }
}

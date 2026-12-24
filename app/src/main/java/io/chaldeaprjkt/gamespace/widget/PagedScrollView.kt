/*
 * SPDX-License-Identifier: Apache-2.0
 */
package io.chaldeaprjkt.gamespace.widget

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.ViewConfiguration
import android.widget.HorizontalScrollView
import kotlin.math.abs
import kotlin.math.roundToInt

/** Scrolls one page per swipe, like the Quick Settings pages. */
class PagedScrollView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : HorizontalScrollView(context, attrs) {

    var pageWidth = 0
    var onPageChanged: ((Int) -> Unit)? = null

    private var startPage = 0
    private var tracker: VelocityTracker? = null

    val page: Int
        get() = if (pageWidth > 0) (scrollX / pageWidth.toFloat()).roundToInt() else 0

    fun goTo(target: Int, smooth: Boolean = true) {
        val x = target.coerceAtLeast(0) * pageWidth
        if (smooth) smoothScrollTo(x, 0) else scrollTo(x, 0)
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            startPage = page
            tracker = VelocityTracker.obtain()
        }
        tracker?.addMovement(event)
        val handled = super.dispatchTouchEvent(event)
        if (event.actionMasked == MotionEvent.ACTION_UP
                || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            snap()
        }
        return handled
    }

    // Keep tiles of the neighbouring page from showing past the edge
    override fun dispatchDraw(canvas: Canvas) {
        val save = canvas.save()
        canvas.clipRect(scrollX, scrollY, scrollX + width, scrollY + height)
        super.dispatchDraw(canvas)
        canvas.restoreToCount(save)
    }

    // The fling is replaced by snapping to the next or previous page
    override fun fling(velocityX: Int) = Unit

    private fun snap() {
        val velocity = tracker?.run {
            computeCurrentVelocity(1000)
            xVelocity.also { recycle() }
        } ?: 0f
        tracker = null
        val moved = scrollX - startPage * pageWidth
        if (moved == 0) return
        val minimum = ViewConfiguration.get(context).scaledMinimumFlingVelocity * 4
        val step = when {
            abs(velocity) > minimum -> if (velocity < 0) 1 else -1
            abs(moved) > pageWidth / 3 -> if (moved > 0) 1 else -1
            else -> 0
        }
        goTo(startPage + step)
    }

    override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
        super.onScrollChanged(l, t, oldl, oldt)
        onPageChanged?.invoke(page)
    }
}

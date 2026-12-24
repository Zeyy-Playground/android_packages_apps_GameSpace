/*
 * Copyright (C) 2021 Chaldeaprjkt
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.chaldeaprjkt.gamespace.widget.tiles

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.animation.OvershootInterpolator
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import io.chaldeaprjkt.gamespace.R
import io.chaldeaprjkt.gamespace.utils.di.ServiceViewEntryPoint
import io.chaldeaprjkt.gamespace.utils.entryPointOf


abstract class BaseTile @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : LinearLayout(context, attrs), View.OnClickListener {
    init {
        isClickable = true
        isFocusable = true
        prepareLayout()
    }

    /** Remove or add marker shown while the panel is being edited. */
    var badge = BADGE_NONE
        set(value) {
            if (field == value) return
            val appearing = field == BADGE_NONE
            field = value
            badgeAnimator?.cancel()
            badgeScale = 1f
            if (appearing) {
                badgeAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
                    duration = 250
                    interpolator = OvershootInterpolator()
                    addUpdateListener {
                        badgeScale = it.animatedValue as Float
                        invalidate()
                    }
                    start()
                }
            }
            invalidate()
        }

    private var badgeScale = 1f
    private var badgeAnimator: ValueAnimator? = null

    private val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        if (badge == BADGE_NONE) return
        val dp = resources.displayMetrics.density
        val x = width / 2f + 17 * dp
        val y = 8 * dp
        badgePaint.color = if (badge == BADGE_REMOVE) 0xFFE5484D.toInt() else 0xFF2E9E5B.toInt()
        val save = canvas.save()
        canvas.scale(badgeScale, badgeScale, x, y)
        canvas.drawCircle(x, y, 8 * dp, badgePaint)
        badgePaint.color = Color.WHITE
        badgePaint.strokeWidth = 1.8f * dp
        badgePaint.strokeCap = Paint.Cap.ROUND
        val arm = 3 * dp
        if (badge == BADGE_REMOVE) {
            canvas.drawLine(x - arm, y - arm, x + arm, y + arm, badgePaint)
            canvas.drawLine(x - arm, y + arm, x + arm, y - arm, badgePaint)
        } else {
            canvas.drawLine(x - arm, y, x + arm, y, badgePaint)
            canvas.drawLine(x, y - arm, x, y + arm, badgePaint)
        }
        canvas.restoreToCount(save)
    }

    /** While the panel is being edited, a tap goes to this instead of the tile. */
    var editClick: (() -> Unit)? = null

    override fun performClick(): Boolean {
        val edit = editClick ?: return super.performClick()
        edit()
        return true
    }

    val appSettings by lazy { context.entryPointOf<ServiceViewEntryPoint>().appSettings() }
    val systemSettings by lazy { context.entryPointOf<ServiceViewEntryPoint>().systemSettings() }

    val title: TextView?
        get() = findViewById(R.id.tile_title)

    val summary: TextView?
        get() = findViewById(R.id.tile_summary)

    val icon: ImageView?
        get() = findViewById(R.id.tile_icon)

    private fun prepareLayout() {
        LayoutInflater.from(context)
            .inflate(R.layout.panel_tile, this, true)
        setOnClickListener(this)
        orientation = VERTICAL
    }

    override fun onClick(v: View?) {
        isSelected = !isSelected
    }

    companion object {
        const val BADGE_NONE = 0
        const val BADGE_REMOVE = 1
        const val BADGE_ADD = 2
    }
}

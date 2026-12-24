/*
 * SPDX-License-Identifier: Apache-2.0
 */
package io.chaldeaprjkt.gamespace.widget.tiles

import android.content.Context
import android.view.View

/** A quick settings toggle. The state is always read back from the system. */
class SystemTile(
    context: Context,
    private val toggle: SystemToggle,
) : BaseTile(context) {

    private val refresh = Runnable {
        isSelected = runCatching { toggle.isOn() }.getOrDefault(false)
    }

    init {
        title?.setText(toggle.label)
        icon?.setImageResource(toggle.icon)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        refresh.run()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == View.VISIBLE) refresh.run()
    }

    override fun onClick(v: View?) {
        val on = !isSelected
        if (runCatching { toggle.set(on) }.isSuccess) isSelected = on
        // Radios take a moment to settle, so read the real state again
        removeCallbacks(refresh)
        postDelayed(refresh, 2000)
    }
}

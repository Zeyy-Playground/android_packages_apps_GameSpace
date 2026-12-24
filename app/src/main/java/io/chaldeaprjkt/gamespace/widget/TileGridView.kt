/*
 * SPDX-License-Identifier: Apache-2.0
 */
package io.chaldeaprjkt.gamespace.widget

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import android.util.AttributeSet
import android.view.DragEvent
import android.view.View
import android.view.ViewTreeObserver
import android.view.animation.PathInterpolator
import android.widget.GridLayout
import android.widget.TextView
import io.chaldeaprjkt.gamespace.R
import io.chaldeaprjkt.gamespace.widget.tiles.BaseTile
import io.chaldeaprjkt.gamespace.widget.tiles.FPSInfoTile
import io.chaldeaprjkt.gamespace.widget.tiles.GameModeTile
import io.chaldeaprjkt.gamespace.widget.tiles.LockGestureTile
import io.chaldeaprjkt.gamespace.widget.tiles.NotificationTile
import io.chaldeaprjkt.gamespace.widget.tiles.StayAwakeTile
import io.chaldeaprjkt.gamespace.widget.tiles.SystemTile
import io.chaldeaprjkt.gamespace.widget.tiles.SystemToggle

/**
 * Two rows of tiles that scroll sideways. In edit mode a tap shows or hides
 * a tile and a long press drags it to a new place.
 */
class TileGridView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : GridLayout(context, attrs) {

    private val tiles = LinkedHashMap<String, BaseTile>()
    private var shown = mutableListOf<String>()
    private var editing = false
    private var lastEdgeScroll = 0L

    private val pages get() = parent as PagedScrollView

    override fun onFinishInflate() {
        super.onFinishInflate()
        for (i in 0 until childCount) {
            val tile = getChildAt(i) as BaseTile
            val key = when (tile) {
                is GameModeTile -> "mode"
                is FPSInfoTile -> "fps"
                is StayAwakeTile -> "awake"
                is LockGestureTile -> "gesture"
                is NotificationTile -> "notif"
                else -> continue
            }
            tiles[key] = tile
        }
        SystemToggle.all(context).forEach { tiles[it.key] = SystemTile(context, it) }
        shown = load()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        // Posted so the game tiles attach once and apply their saved state
        post { render() }
    }

    fun toggleEditing(button: TextView) {
        editing = !editing
        button.setText(if (editing) R.string.tiles_done else R.string.tiles_edit)
        render()
    }

    private fun load(): MutableList<String> {
        val saved = Settings.System.getString(context.contentResolver, KEY)
        if (saved != null) {
            return saved.split(",").filter { it in tiles }.toMutableList()
        }
        // First use: follow the order of the phone's Quick Settings
        val quickSettings = Settings.Secure.getString(context.contentResolver, "sysui_qs_tiles")
            .orEmpty().split(",").flatMap {
                when (it) {
                    "internet" -> listOf("wifi", "cell")
                    "mode_dnd" -> listOf("dnd")
                    else -> listOf(it)
                }
            }
        val game = listOf("mode", "fps", "awake", "gesture", "notif")
        val system = if (quickSettings.any { it in tiles }) quickSettings else tiles.keys.toList()
        return (game + system).filter { it in tiles }.distinct().toMutableList()
    }

    private fun save() {
        Settings.System.putString(context.contentResolver, KEY, shown.joinToString(","))
    }

    private fun render() {
        val before = positions()
        val page = pages.page
        val keys = if (editing) shown + tiles.keys.filter { it !in shown } else shown.toList()
        val width = if (pages.width > 0) pages.width / COLUMNS
            else resources.getDimensionPixelSize(R.dimen.tile_width)

        // Only tiles that come or go are removed or added, the rest stay and slide
        tiles.forEach { (key, tile) ->
            if (key !in keys && tile.parent === this) removeView(tile)
        }
        for (key in keys) {
            val tile = tiles.getValue(key)
            if (tile.parent == null) {
                addView(tile, LayoutParams())
                if (before.isNotEmpty()) popIn(tile)
            }
            val content = tile.getChildAt(0)
            content.animate().alpha(if (key in shown) 1f else 0.38f).setDuration(200).start()
            tile.badge = when {
                !editing -> BaseTile.BADGE_NONE
                key in shown -> BaseTile.BADGE_REMOVE
                else -> BaseTile.BADGE_ADD
            }
            tile.editClick = if (editing) {
                {
                    if (!shown.remove(key)) shown.add(key)
                    save()
                    post { render() }
                }
            } else null
            tile.setOnLongClickListener(if (editing && key in shown) {
                View.OnLongClickListener {
                    it.startDragAndDrop(null, View.DragShadowBuilder(it), key, 0)
                }
            } else null)
            tile.isLongClickable = editing
        }
        place(keys, width)

        val pageCount = maxOf(1, (keys.size + PAGE_SIZE - 1) / PAGE_SIZE)
        pages.pageWidth = width * COLUMNS
        // Pad the last page so it can be scrolled fully into place
        minimumWidth = pages.width + (pageCount - 1) * pages.pageWidth
        val dots = rootView.findViewById<PageDotsView>(R.id.tile_dots)
        pages.onPageChanged = { dots.show(pageCount, it) }
        dots.show(pageCount, minOf(page, pageCount - 1))
        if (page > pageCount - 1) post { pages.goTo(pageCount - 1) }
        slideFrom(before)
    }

    /** Gives every tile its cell, filling each column from top to bottom. */
    private fun place(keys: List<String>, width: Int) {
        keys.forEachIndexed { index, key ->
            val tile = tiles.getValue(key)
            tile.layoutParams = LayoutParams(spec(index % ROWS), spec(index / ROWS)).apply {
                this.width = width
                height = LayoutParams.WRAP_CONTENT
            }
        }
    }

    /** Where each tile is drawn right now, including a slide still running. */
    private fun positions(): Map<View, Pair<Float, Float>> =
        tiles.values.filter { it.parent === this && it.isLaidOut }
            .associate { it to (it.x to it.y) }

    private fun slideFrom(before: Map<View, Pair<Float, Float>>) {
        if (before.isEmpty()) return
        viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                viewTreeObserver.removeOnPreDrawListener(this)
                before.forEach { (tile, old) ->
                    if (tile.parent !== this@TileGridView) return@forEach
                    tile.animate().cancel()
                    tile.translationX = old.first - tile.left
                    tile.translationY = old.second - tile.top
                    tile.animate()
                        .translationX(0f)
                        .translationY(0f)
                        .scaleX(1f)
                        .scaleY(1f)
                        .alpha(1f)
                        .setDuration(350)
                        .setInterpolator(SPRING)
                        .start()
                }
                return true
            }
        })
    }

    private fun popIn(tile: View) {
        tile.alpha = 0f
        tile.scaleX = 0.6f
        tile.scaleY = 0.6f
        tile.animate().alpha(1f).scaleX(1f).scaleY(1f)
            .setDuration(300).setInterpolator(SPRING).start()
    }

    /** The grid handles the drag, so the slot under the finger stays stable. */
    override fun onDragEvent(event: DragEvent): Boolean {
        val dragged = event.localState as? String ?: return false
        if (!editing) return false
        val tile = tiles.getValue(dragged)
        when (event.action) {
            DragEvent.ACTION_DRAG_STARTED -> {
                // Leave an empty slot where the tile is going to land
                tile.visibility = View.INVISIBLE
            }
            DragEvent.ACTION_DRAG_LOCATION -> {
                turnPageAtEdge(event.x)
                moveTo(dragged, event.x, event.y)
            }
            DragEvent.ACTION_DRAG_ENDED -> {
                tile.visibility = View.VISIBLE
                popIn(tile)
                save()
            }
        }
        return true
    }

    private fun moveTo(dragged: String, x: Float, y: Float) {
        val width = pages.pageWidth / COLUMNS
        if (width <= 0 || height <= 0) return
        val column = (x / width).toInt().coerceAtLeast(0)
        val row = (y / (height / ROWS)).toInt().coerceIn(0, ROWS - 1)
        val index = (column * ROWS + row).coerceIn(0, shown.size - 1)
        if (shown.indexOf(dragged) == index) return
        val before = positions()
        shown.remove(dragged)
        shown.add(index, dragged)
        place(shown + tiles.keys.filter { it !in shown }, width)
        slideFrom(before)
    }

    /** Turns the page when the finger is held near either side. */
    private fun turnPageAtEdge(x: Float) {
        val visibleX = x - pages.scrollX
        val zone = pages.width / (COLUMNS * 2)
        val step = when {
            visibleX < zone -> -1
            visibleX > pages.width - zone -> 1
            else -> 0
        }
        val now = SystemClock.uptimeMillis()
        if (step != 0 && now - lastEdgeScroll > 700) {
            lastEdgeScroll = now
            pages.goTo(pages.page + step)
        }
    }

    private companion object {
        const val KEY = "gamespace_panel_tiles"
        const val ROWS = 2
        const val COLUMNS = 5
        const val PAGE_SIZE = COLUMNS * ROWS
        /** Slight overshoot, close to the expressive spring. */
        val SPRING = PathInterpolator(0.34f, 1.3f, 0.64f, 1f)
    }
}

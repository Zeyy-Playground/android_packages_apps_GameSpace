/*
 * SPDX-License-Identifier: Apache-2.0
 */
package io.chaldeaprjkt.gamespace.widget

import android.content.Context
import android.provider.Settings
import android.util.AttributeSet
import android.view.DragEvent
import android.view.View
import android.widget.GridLayout
import android.widget.HorizontalScrollView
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
        removeAllViews()
        val keys = if (editing) shown + tiles.keys.filter { it !in shown } else shown
        val width = resources.getDimensionPixelSize(R.dimen.tile_width)
        for (key in keys) {
            val tile = tiles.getValue(key)
            tile.alpha = if (key in shown) 1f else 0.38f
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
            tile.setOnDragListener { _, event -> onTileDrag(key, event) }
            addView(tile, LayoutParams().apply {
                this.width = width
                height = LayoutParams.WRAP_CONTENT
            })
        }
    }

    private fun onTileDrag(target: String, event: DragEvent): Boolean {
        if (!editing) return false
        val dragged = event.localState as? String ?: return false
        if (event.action == DragEvent.ACTION_DRAG_LOCATION) {
            // Scroll when the finger is near the edge of the visible area
            val scroll = parent as HorizontalScrollView
            val view = tiles.getValue(target)
            val x = view.left + event.x - scroll.scrollX
            if (x < view.width / 2) scroll.smoothScrollBy(-view.width, 0)
            if (x > scroll.width - view.width / 2) scroll.smoothScrollBy(view.width, 0)
        }
        if (event.action == DragEvent.ACTION_DROP && dragged != target && target in shown) {
            val index = shown.indexOf(target)
            shown.remove(dragged)
            shown.add(index, dragged)
            save()
            post { render() }
        }
        return true
    }

    private companion object {
        const val KEY = "gamespace_panel_tiles"
    }
}

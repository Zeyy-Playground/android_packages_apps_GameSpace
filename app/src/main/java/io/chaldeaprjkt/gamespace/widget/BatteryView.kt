/*
 * Copyright (C) 2020 The exTHmUI Open Source Project
 * Copyright (C) 2022-2024 crDroid Android Project
 *               2021 AOSP-Krypton Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.chaldeaprjkt.gamespace.widget

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.AttributeSet
import android.widget.TextView

import io.chaldeaprjkt.gamespace.R
import io.chaldeaprjkt.gamespace.utils.batteryReadingOf

@SuppressLint("AppCompatCustomView")
class BatteryView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
    defStyleRes: Int = 0,
) : TextView(context, attrs, defStyleAttr, defStyleRes) {

    private val batteryChangeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            render(intent)
        }
    }

    private fun render(intent: Intent) {
        val reading = batteryReadingOf(intent) ?: return
        text = context.getString(R.string.battery_percentage, reading.percentage)
        val size = (14 * resources.displayMetrics.density).toInt()
        val drawable = context.getDrawable(reading.icon)?.apply { setBounds(0, 0, size, size) }
        setCompoundDrawablesRelative(drawable, null, null, null)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        context.registerReceiver(
            batteryChangeReceiver,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
    }

    override fun onDetachedFromWindow() {
        context.unregisterReceiver(batteryChangeReceiver)
        super.onDetachedFromWindow()
    }
}

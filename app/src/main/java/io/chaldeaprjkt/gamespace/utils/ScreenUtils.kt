/*
 * Copyright (C) 2021 Chaldeaprjkt
 *               2022 crDroid Android Project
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
package io.chaldeaprjkt.gamespace.utils

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.Uri
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.RemoteException
import android.os.UserHandle
import android.provider.Settings
import android.util.Log
import android.view.WindowManager
import com.android.internal.util.ScreenshotHelper
import com.android.systemui.screenrecord.service.IScreenRecordingService
import com.android.systemui.screenrecord.service.IScreenRecordingServiceCallback
import com.android.systemui.screenrecord.shared.model.ScreenRecordingParameters
import javax.inject.Inject

/**
 * utilities for interacting with system screenshot and recorder service
 */
class ScreenUtils @Inject constructor(private val context: Context) {

    private var isRecorderBound = false
    private var remoteRecording: IScreenRecordingService? = null
    private var recorderCallback: IScreenRecordingServiceCallback? = null
    private var wakelock: PowerManager.WakeLock? = null
    private val recorderConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val recorder = IScreenRecordingService.Stub.asInterface(service)
            remoteRecording = recorder
            if (recorderCallback != null) {
                registerCallback(recorder)
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            remoteRecording = null
        }

        override fun onBindingDied(name: ComponentName?) {
            remoteRecording = null
        }
    }

    val recorder: IScreenRecordingService? get() = remoteRecording

    private var isGestureLocked = false

    private fun registerCallback(recorder: IScreenRecordingService?) {
        val service = recorder ?: return
        try {
            service.setCallback(recorderCallback)
        } catch (e: RemoteException) {
            Log.w(TAG, "Failed to update screen recording callback", e)
            remoteRecording = null
        }
    }

    fun setRecorderCallback(callback: IScreenRecordingServiceCallback?) {
        recorderCallback = callback
        registerCallback(remoteRecording)
    }

    fun startRecording(parameters: ScreenRecordingParameters): Boolean {
        val recorder = remoteRecording ?: return false
        return try {
            recorder.startRecording(parameters)
            true
        } catch (e: RemoteException) {
            Log.w(TAG, "Failed to start screen recording", e)
            remoteRecording = null
            false
        }
    }

    fun stopRecording(reason: Int): Boolean {
        val recorder = remoteRecording ?: return false
        return try {
            recorder.stopRecording(reason)
            true
        } catch (e: RemoteException) {
            Log.w(TAG, "Failed to stop screen recording", e)
            remoteRecording = null
            false
        }
    }

    fun bind() {
        if (!isRecorderBound) {
            isRecorderBound = context.bindServiceAsUser(Intent().apply {
                component = ComponentName(
                    "com.android.systemui",
                    "com.android.systemui.screenrecord.service.ScreenRecordingService"
                )
            }, recorderConnection, Context.BIND_AUTO_CREATE, UserHandle.CURRENT)
            if (!isRecorderBound) {
                Log.e(TAG, "Failed to bind to ScreenRecordingService")
            }
        }
        @Suppress("DEPRECATION") // we use it for stay-awake feature
        wakelock = (context.getSystemService(Context.POWER_SERVICE) as PowerManager)
            .newWakeLock(PowerManager.FULL_WAKE_LOCK, "GameSpace:ScreenUtils")
    }

    fun unbind() {
        wakelock?.takeIf { it.isHeld }?.release()
        if (isRecorderBound) {
            try {
                remoteRecording?.setCallback(null)
            } catch (e: RemoteException) {
                Log.w(TAG, "Failed to clear screen recording callback", e)
            }
            try {
                context.unbindService(recorderConnection)
            } catch (e: IllegalArgumentException) {
                Log.w(TAG, "ScreenRecordingService was not bound", e)
            }
            isRecorderBound = false
        }
        remoteRecording = null
        recorderCallback = null
        if (isGestureLocked) {
            Settings.System.putIntForUser(context.contentResolver,
                    Settings.System.LOCK_GESTURE_STATUS, 0, UserHandle.USER_CURRENT)
            isGestureLocked = false
        }
    }

    fun takeScreenshot(onComplete: ((Uri?) -> Unit)? = null) {
        val handler = Handler(Looper.getMainLooper())
        ScreenshotHelper(context).takeScreenshot(
            WindowManager.TAKE_SCREENSHOT_FULLSCREEN,
            WindowManager.ScreenshotSource.SCREENSHOT_GLOBAL_ACTIONS, handler
        ) { handler.post { onComplete?.invoke(it) } }
    }

    var stayAwake = false
        get() = wakelock?.isHeld ?: false
        @SuppressLint("WakelockTimeout")
        set(enable) {
            field = enable
            if (enable) {
                wakelock?.takeIf { !it.isHeld }?.acquire()
            } else {
                wakelock?.takeIf { it.isHeld }?.release()
            }
        }

    var lockGesture = false
        get() = isGestureLocked
        set(enable) {
            Settings.System.putIntForUser(context.contentResolver,
                    Settings.System.LOCK_GESTURE_STATUS, if (enable) 1 else 0,
                    UserHandle.USER_CURRENT)
            field = enable
            isGestureLocked = enable
        }

    companion object {
        private const val TAG = "GameSpaceScreenUtils"
    }
}

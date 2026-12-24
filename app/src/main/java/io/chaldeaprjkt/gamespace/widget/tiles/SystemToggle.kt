/*
 * SPDX-License-Identifier: Apache-2.0
 */
package io.chaldeaprjkt.gamespace.widget.tiles

import android.app.NotificationManager
import android.app.UiModeManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.res.Configuration
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.UserHandle
import android.provider.Settings
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import io.chaldeaprjkt.gamespace.R

class SystemToggle(
    val key: String,
    val label: Int,
    val icon: Int,
    val isOn: () -> Boolean,
    val set: (Boolean) -> Unit,
) {
    companion object {
        private var torchOn = false
        private var torchWatched = false

        fun all(context: Context): List<SystemToggle> {
            val resolver = context.contentResolver
            val wifi = context.getSystemService(WifiManager::class.java)
            val bluetooth = context.getSystemService(BluetoothManager::class.java)?.adapter
            val notifications = context.getSystemService(NotificationManager::class.java)
            val connectivity = context.getSystemService(ConnectivityManager::class.java)
            val location = context.getSystemService(LocationManager::class.java)
            val power = context.getSystemService(PowerManager::class.java)
            val uiMode = context.getSystemService(UiModeManager::class.java)
            val camera = context.getSystemService(CameraManager::class.java)
            fun telephony() = context.getSystemService(TelephonyManager::class.java)
                .createForSubscriptionId(SubscriptionManager.getDefaultDataSubscriptionId())
            val torchId = runCatching {
                camera.cameraIdList.firstOrNull {
                    camera.getCameraCharacteristics(it)
                        .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                }
            }.getOrNull()
            if (!torchWatched) {
                torchWatched = true
                camera.registerTorchCallback(object : CameraManager.TorchCallback() {
                    override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                        if (cameraId == torchId) torchOn = enabled
                    }
                }, Handler(Looper.getMainLooper()))
            }

            fun system(name: String) = Settings.System.getInt(resolver, name, 0) == 1

            return listOfNotNull(
                SystemToggle("wifi", R.string.tile_wifi, R.drawable.ic_tile_wifi,
                    { wifi.isWifiEnabled }, { wifi.setWifiEnabled(it) }),
                SystemToggle("cell", R.string.tile_data, R.drawable.ic_tile_data,
                    { telephony().isDataEnabled }, { telephony().setDataEnabled(it) }),
                bluetooth?.let { adapter ->
                    SystemToggle("bt", R.string.tile_bluetooth, R.drawable.ic_tile_bluetooth,
                        { adapter.isEnabled }, { if (it) adapter.enable() else adapter.disable() })
                },
                SystemToggle("dnd", R.string.tile_dnd, R.drawable.ic_tile_dnd,
                    {
                        notifications.currentInterruptionFilter !=
                            NotificationManager.INTERRUPTION_FILTER_ALL
                    },
                    {
                        notifications.setInterruptionFilter(
                            if (it) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                            else NotificationManager.INTERRUPTION_FILTER_ALL
                        )
                    }),
                SystemToggle("rotation", R.string.tile_rotation, R.drawable.ic_tile_rotation,
                    { system(Settings.System.ACCELEROMETER_ROTATION) },
                    {
                        Settings.System.putInt(resolver,
                            Settings.System.ACCELEROMETER_ROTATION, if (it) 1 else 0)
                    }),
                SystemToggle("brightness", R.string.tile_brightness,
                    R.drawable.ic_tile_brightness,
                    { system(Settings.System.SCREEN_BRIGHTNESS_MODE) },
                    {
                        Settings.System.putInt(resolver,
                            Settings.System.SCREEN_BRIGHTNESS_MODE, if (it) 1 else 0)
                    }),
                torchId?.let { id ->
                    SystemToggle("flashlight", R.string.tile_flashlight,
                        R.drawable.ic_tile_flashlight, { torchOn },
                        { camera.setTorchMode(id, it) })
                },
                SystemToggle("airplane", R.string.tile_airplane, R.drawable.ic_tile_airplane,
                    { Settings.Global.getInt(resolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1 },
                    { connectivity.setAirplaneMode(it) }),
                SystemToggle("location", R.string.tile_location, R.drawable.ic_tile_location,
                    { location.isLocationEnabled },
                    { location.setLocationEnabledForUser(it, UserHandle.CURRENT) }),
                SystemToggle("battery", R.string.tile_battery, R.drawable.ic_tile_battery,
                    { power.isPowerSaveMode }, { power.setPowerSaveModeEnabled(it) }),
                SystemToggle("dark", R.string.tile_dark, R.drawable.ic_tile_dark,
                    {
                        context.resources.configuration.uiMode and
                            Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
                    },
                    { uiMode.setNightModeActivated(it) }),
            )
        }
    }
}

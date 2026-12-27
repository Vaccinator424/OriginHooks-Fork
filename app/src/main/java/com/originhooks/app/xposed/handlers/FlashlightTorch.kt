package com.originhooks.app.xposed.handlers

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import java.lang.reflect.Method
import kotlin.math.min

/**
 * Torch controller ported from ZeroXWare Torch.kt.
 *
 * Uses the hidden vivo brightness-level methods when the vendor properties and CameraManager
 * expose them (Android 15 / OriginOS 6+), otherwise falls back to the standard strength-level
 * API (or simple on/off when the flash only has one level).
 */
class FlashlightTorch(context: Context) {
    private val cameras: CameraManager? =
        runCatching { context.getSystemService(CameraManager::class.java) }.getOrNull()

    private val brightness: Pair<Method, Method>? = if (
        prop(GOOGLE_INTERFACE) && prop(SEEKBAR)
    ) {
        runCatching {
            val on = CameraManager::class.java.getMethod(
                "turnOnTorchWithBrightnessLevel",
                String::class.java,
                Int::class.javaPrimitiveType,
            )
            val get = CameraManager::class.java.getMethod(
                "getTorchBrightnessLevel",
                String::class.java,
            )
            on to get
        }.getOrNull()
    } else null

    val stepless: Boolean = brightness != null

    val id: String? = runCatching {
        val manager = cameras ?: return@runCatching null
        val ids = manager.cameraIdList
        for (cameraId in ids) {
            val chars = manager.getCameraCharacteristics(cameraId)
            if (chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                chars.get(CameraCharacteristics.LENS_FACING) == 1
            ) {
                return@runCatching cameraId
            }
        }
        null
    }.getOrNull()

    val levels: Int = run {
        val cameraId = id
        if (cameraId == null) {
            1
        } else if (stepless) {
            100
        } else {
            runCatching {
                val max = cameras?.getCameraCharacteristics(cameraId)
                    ?.get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
                val capped = if (prop(VIVO_TORCH)) min(max, VIVO_GEARS) else max
                capped.coerceAtLeast(1)
            }.getOrDefault(1)
        }
    }

    val levelSetting: String = if (stepless) SETTING_BRIGHTNESS else SETTING_GEAR

    fun level(fallback: Int): Int {
        val cameraId = id ?: return fallback
        val value = runCatching {
            val pair = brightness
            val v = if (pair != null) {
                pair.second.invoke(cameras, cameraId) as Int
            } else {
                cameras!!.getTorchStrengthLevel(cameraId)
            }
            v
        }.getOrNull()
        if (value == null || value < 1) return fallback
        return value.coerceAtMost(levels)
    }

    @Throws(Exception::class)
    fun set(on: Boolean, level: Int) {
        val cameraId = id ?: return
        val manager = cameras ?: return
        val first = brightness?.first
        if (!on) {
            manager.setTorchMode(cameraId, false)
            return
        }
        if (first != null) {
            first.invoke(manager, cameraId, level.coerceIn(1, levels))
            return
        }
        if (levels > 1) {
            manager.turnOnTorchWithStrengthLevel(cameraId, level.coerceIn(1, levels))
        } else {
            manager.setTorchMode(cameraId, true)
        }
    }

    fun listen(callback: CameraManager.TorchCallback, handler: Handler) {
        cameras?.registerTorchCallback(callback, handler)
    }

    fun stopListening(callback: CameraManager.TorchCallback) {
        cameras?.unregisterTorchCallback(callback)
    }

    companion object {
        const val SETTING_BRIGHTNESS = "zeroxware_torch_brightness"
        const val SETTING_GEAR = "zeroxware_torch_level"
        private const val VIVO_TORCH = "persist.vendor.camera.vivo_torch"
        private const val GOOGLE_INTERFACE = "persist.vendor.camera.vivo_torch.use_google_interface"
        private const val SEEKBAR = "persist.vendor.camera.vivo_flashlight_seekbar_support"
        private const val VIVO_GEARS = 4

        private fun prop(name: String): Boolean = runCatching {
            val sp = Class.forName("android.os.SystemProperties")
            val value = sp.getMethod("getInt", String::class.java, Int::class.javaPrimitiveType)
                .invoke(null, name, 0) as Int
            value > 0
        }.getOrDefault(false)
    }
}

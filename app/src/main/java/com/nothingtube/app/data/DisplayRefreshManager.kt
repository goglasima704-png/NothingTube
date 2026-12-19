package com.nothingtube.app.data

import android.app.Activity
import android.os.Build
import android.view.Display
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.roundToInt

object DisplayRefreshManager {
    private val standardSteps = listOf(30, 60, 90, 120, 144)

    private val _maxSupportedHz = MutableStateFlow(60)
    val maxSupportedHz: StateFlow<Int> = _maxSupportedHz.asStateFlow()

    private val _availableTargets = MutableStateFlow(listOf(0, 30, 60))
    val availableTargets: StateFlow<List<Int>> = _availableTargets.asStateFlow()

    private fun resolveDisplay(activity: Activity): Display? {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                activity.display
            } else {
                @Suppress("DEPRECATION")
                activity.windowManager.defaultDisplay
            }
        } catch (_: Throwable) {
            null
        }
    }

    fun inspect(activity: Activity) {
        try {
            val display = resolveDisplay(activity) ?: return
            val modes = display.supportedModes
            val rawMax = modes.maxOfOrNull { it.refreshRate } ?: display.refreshRate
            val maxHz = rawMax.roundToInt().coerceIn(60, 144)
            _maxSupportedHz.value = maxHz
            val steps = buildList {
                add(0)
                for (s in standardSteps) {
                    if (s <= maxHz + 1) add(s)
                }
                if (maxHz !in this && maxHz in 60..144) add(maxHz)
            }.distinct().sorted()
            _availableTargets.value = steps
        } catch (_: Throwable) {
        }
    }

    fun effectiveTarget(requestedHz: Int): Int {
        if (requestedHz <= 0) return 0
        val maxHz = _maxSupportedHz.value
        return requestedHz.coerceAtMost(maxHz)
    }

    fun applyToActivity(activity: Activity, requestedHz: Int) {
        try {
            inspect(activity)
            val win = activity.window ?: return
            val display = resolveDisplay(activity) ?: return
            val attrs = win.attributes
            val target = effectiveTarget(requestedHz)

            if (target <= 0) {
                var changed = false
                if (attrs.preferredDisplayModeId != 0) {
                    attrs.preferredDisplayModeId = 0
                    changed = true
                }
                if (attrs.preferredRefreshRate != 0f) {
                    attrs.preferredRefreshRate = 0f
                    changed = true
                }
                if (changed) win.attributes = attrs
                return
            }

            val curMode = display.mode
            val sameSizeModes = display.supportedModes.filter {
                it.physicalWidth == curMode.physicalWidth && it.physicalHeight == curMode.physicalHeight
            }.ifEmpty { display.supportedModes.toList() }

            val bestMode = sameSizeModes.minByOrNull { abs(it.refreshRate - target.toFloat()) }
            val desiredModeId = bestMode?.modeId ?: 0
            val desiredRate = target.toFloat()

            if (attrs.preferredDisplayModeId != desiredModeId || attrs.preferredRefreshRate != desiredRate) {
                attrs.preferredDisplayModeId = desiredModeId
                attrs.preferredRefreshRate = desiredRate
                win.attributes = attrs
            }
        } catch (_: Throwable) {
        }
    }
}

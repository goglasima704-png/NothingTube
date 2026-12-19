package com.nothingtube.app.data

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object NothingHaptics {
    @Volatile
    private var vibrator: Vibrator? = null

    fun init(context: Context) {
        if (vibrator != null) return
        try {
            val appCtx = context.applicationContext
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Throwable) {
        }
    }

    fun tick() {
        play(level = 0)
    }

    fun tap() {
        play(level = 1)
    }

    fun confirm() {
        play(level = 2)
    }

    fun preview(profile: String) {
        play(level = 1, overrideProfile = profile)
    }

    private fun play(level: Int, overrideProfile: String? = null) {
        val profile = overrideProfile ?: AppSettings.hapticProfile.value
        if (profile == "off") return
        val v = vibrator ?: return
        try {
            if (!v.hasVibrator()) return
            val hasAmp = v.hasAmplitudeControl()
            val effect: VibrationEffect = when (profile) {
                "soft" -> when (level) {
                    0 -> VibrationEffect.createOneShot(7L, if (hasAmp) 42 else VibrationEffect.DEFAULT_AMPLITUDE)
                    1 -> VibrationEffect.createOneShot(11L, if (hasAmp) 68 else VibrationEffect.DEFAULT_AMPLITUDE)
                    else -> VibrationEffect.createOneShot(15L, if (hasAmp) 95 else VibrationEffect.DEFAULT_AMPLITUDE)
                }
                "crisp" -> when (level) {
                    0 -> VibrationEffect.createOneShot(9L, if (hasAmp) 180 else VibrationEffect.DEFAULT_AMPLITUDE)
                    1 -> VibrationEffect.createOneShot(14L, if (hasAmp) 235 else VibrationEffect.DEFAULT_AMPLITUDE)
                    else -> if (hasAmp) {
                        VibrationEffect.createWaveform(longArrayOf(0L, 11L, 26L, 16L), intArrayOf(0, 195, 0, 255), -1)
                    } else {
                        VibrationEffect.createWaveform(longArrayOf(0L, 11L, 26L, 16L), -1)
                    }
                }
                else -> when (level) {
                    0 -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
                    } else {
                        VibrationEffect.createOneShot(9L, if (hasAmp) 95 else VibrationEffect.DEFAULT_AMPLITUDE)
                    }
                    1 -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
                    } else {
                        VibrationEffect.createOneShot(14L, if (hasAmp) 140 else VibrationEffect.DEFAULT_AMPLITUDE)
                    }
                    else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        VibrationEffect.createPredefined(VibrationEffect.EFFECT_DOUBLE_CLICK)
                    } else {
                        VibrationEffect.createOneShot(20L, if (hasAmp) 180 else VibrationEffect.DEFAULT_AMPLITUDE)
                    }
                }
            }
            v.vibrate(effect)
        } catch (_: Throwable) {
        }
    }
}

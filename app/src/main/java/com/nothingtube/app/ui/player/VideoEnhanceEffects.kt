package com.nothingtube.app.ui.player

import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.RgbAdjustment

@OptIn(UnstableApi::class)
internal fun buildExoVideoEffects(mode: String, strength: Float): List<Effect> {
    val s = strength.coerceIn(0.2f, 1.0f)
    return when (mode) {
        "auto" -> listOf(
            Contrast(0.16f * s),
            HslAdjustment.Builder()
                .adjustSaturation(8f * s)
                .adjustLightness(-2.5f * s)
                .build(),
            RgbAdjustment.Builder()
                .setRedScale(1f + 0.025f * s)
                .setGreenScale(1f + 0.008f * s)
                .setBlueScale(1f - 0.018f * s)
                .build()
        )
        "sharp" -> listOf(
            Contrast(0.24f * s),
            HslAdjustment.Builder()
                .adjustSaturation(5f * s)
                .adjustLightness(2f * s)
                .build(),
            RgbAdjustment.Builder()
                .setRedScale(1f)
                .setGreenScale(1f + 0.012f * s)
                .setBlueScale(1f + 0.025f * s)
                .build()
        )
        "vivid" -> listOf(
            Contrast(0.12f * s),
            HslAdjustment.Builder()
                .adjustSaturation(30f * s)
                .adjustLightness(3.5f * s)
                .build()
        )
        else -> emptyList()
    }
}

package com.nothingtube.app.data

import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.LoudnessEnhancer
import android.os.Build

class NightAudioProcessor {
    private var dynamics: DynamicsProcessing? = null
    private var fallbackEnhancer: LoudnessEnhancer? = null

    fun attach(audioSessionId: Int) {
        release()
        if (audioSessionId <= 0) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val cfg = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    1,
                    false, 0,
                    true, 1,
                    false, 0,
                    true
                ).build()
                val dp = DynamicsProcessing(0, audioSessionId, cfg)
                val mbc = DynamicsProcessing.Mbc(true, true, 1)
                val band = DynamicsProcessing.MbcBand(
                    true,
                    20_000f,
                    5f,
                    140f,
                    4.5f,
                    -26f,
                    12f,
                    -72f,
                    1f,
                    5.0f,
                    1.5f
                )
                mbc.setBand(0, band)
                dp.setMbcAllChannelsTo(mbc)
                val limiter = DynamicsProcessing.Limiter(
                    true,
                    true,
                    0,
                    2f,
                    75f,
                    10f,
                    -12f,
                    0f
                )
                dp.setLimiterAllChannelsTo(limiter)
                dp.setInputGainAllChannelsTo(3.5f)
                dp.enabled = true
                dynamics = dp
                return
            } catch (_: Throwable) {
                release()
            }
        }
        try {
            fallbackEnhancer = LoudnessEnhancer(audioSessionId).apply {
                setTargetGain(320)
                enabled = true
            }
        } catch (_: Throwable) {
        }
    }

    fun release() {
        try {
            dynamics?.enabled = false
            dynamics?.release()
        } catch (_: Throwable) {
        }
        dynamics = null
        try {
            fallbackEnhancer?.enabled = false
            fallbackEnhancer?.release()
        } catch (_: Throwable) {
        }
        fallbackEnhancer = null
    }
}

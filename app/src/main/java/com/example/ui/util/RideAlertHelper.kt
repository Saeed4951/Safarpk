package com.example.ui.util

import android.content.Context
import android.media.AudioManager
import android.media.RingtoneManager
import android.media.ToneGenerator

/**
 * Lightweight zero-asset notification sound helper for real-time ride requests and driver bids.
 * Works offline on budget Android phones and fails gracefully if audio hardware/ringer is silent.
 */
object RideAlertHelper {
    fun playNewRideAlert(context: Context) {
        val playedRingtone = runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: return@runCatching false
            val ringtone = RingtoneManager.getRingtone(context, uri) ?: return@runCatching false
            ringtone.play()
            true
        }.getOrDefault(false)

        if (!playedRingtone) {
            playShortTone(ToneGenerator.TONE_PROP_BEEP2, 260)
        }
    }

    fun playNewBidPing() {
        playShortTone(ToneGenerator.TONE_PROP_ACK, 160)
    }

    private fun playShortTone(toneType: Int, durationMs: Int) {
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 70)
            tone.startTone(toneType, durationMs)
            // Release after tone completes off the main thread
            Thread {
                runCatching {
                    Thread.sleep((durationMs + 80).toLong())
                    tone.release()
                }
            }.start()
        }
    }
}

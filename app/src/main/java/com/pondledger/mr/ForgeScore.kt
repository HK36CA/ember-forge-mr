package com.pondledger.mr

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import java.io.Closeable
import kotlin.math.abs
import kotlin.math.min

/** Lazy streaming. The trial has an ambient bed and independent beat-aligned notes. */
internal class ForgeScore(context: Context) : Closeable {
    private val handler = Handler(Looper.getMainLooper())
    private val resources = context.applicationContext.resources
    private val music = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()
    private val calm = Part(R.raw.ember_score)
    private val surge = Part(R.raw.ember_climax)
    private val chart = Part(R.raw.star_observatory)
    private var stars = false
    private var active = false
    private var intense = false
    private var closed = false
    private var previous = 0L
    private val fade = Runnable { mix() }

    private inner class Part(private val resource: Int) {
        private var player: MediaPlayer? = null
        var ready = false
            private set
        private var started = false
        private var level = 0f

        fun prepare() {
            if (player != null) return
            try {
                val stream = MediaPlayer()
                player = stream
                stream.setAudioAttributes(music)
                resources.openRawResourceFd(resource).use { fd ->
                    stream.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                }
                stream.setOnErrorListener { failed, what, extra ->
                    if (player === failed) {
                        Log.w("EmberForge", "Score failed ($what, $extra)")
                        release()
                        mix()
                    }
                    true
                }
                stream.setOnPreparedListener {
                    if (player === it) {
                        it.isLooping = true
                        ready = true
                        mix()
                    }
                }
                stream.prepareAsync()
            } catch (error: Exception) {
                Log.w("EmberForge", "Cannot open score $resource", error)
                release()
            }
        }

        fun moveTo(target: Float, step: Float): Boolean {
            val stream = player ?: return false
            if (!ready || level == target) return false
            val delta = target - level
            level = if (abs(delta) <= step) target else level + step * delta.compareTo(0f)
            try {
                if (level == 0f) {
                    if (started) stream.pause()
                    started = false
                } else {
                    stream.setVolume(level, level)
                    if (!started) stream.start()
                    started = true
                }
            } catch (error: IllegalStateException) {
                Log.w("EmberForge", "Score interrupted", error)
                release()
                return false
            }
            return level != target
        }

        fun release() {
            player?.release()
            player = null
            ready = false
            started = false
            level = 0f
        }
    }

    /** Called on focus, scene or settings changes. Never schedule work on every game frame. */
    fun update(playing: Boolean, peak: Boolean, trial: Boolean) = onMain {
        if (closed || (active == playing && intense == peak && stars == trial)) return@onMain
        active = playing
        intense = peak
        stars = trial
        if (active) {
            if (stars) chart.prepare() else {
                calm.prepare()
                surge.prepare()
            }
        }
        previous = SystemClock.uptimeMillis()
        mix()
    }

    private fun mix() {
        handler.removeCallbacks(fade)
        if (closed) return
        val now = SystemClock.uptimeMillis()
        val elapsed = (now - previous).coerceIn(1, 70)
        previous = now
        val ambient = stars && chart.ready
        val high = !ambient && intense && surge.ready
        val step = if (active) min(1f, elapsed / if (high) 680f else 1550f) else 1f
        val movingCalm = calm.moveTo(if (active && !high && !ambient) .32f else 0f, step)
        val movingSurge = surge.moveTo(if (active && high) .42f else 0f, step)
        val movingChart = chart.moveTo(if (active && ambient) .43f else 0f, step)
        if (movingCalm || movingSurge || movingChart) handler.postDelayed(fade, 24L)
    }

    private fun onMain(action: () -> Unit) {
        if (Looper.myLooper() == handler.looper) action() else handler.post(action)
    }

    override fun close() = onMain {
        closed = true
        handler.removeCallbacks(fade)
        calm.release()
        surge.release()
        chart.release()
    }
}

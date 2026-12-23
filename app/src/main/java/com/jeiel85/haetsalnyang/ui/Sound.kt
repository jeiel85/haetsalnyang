package com.jeiel85.haetsalnyang.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.util.Log
import java.io.DataOutputStream
import java.io.File
import java.io.IOException
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/** Soft plucks on a pentatonic scale and a purr, made here instead of shipped as files. */
class Sound(context: Context) {
    var on = true
    private val pool = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(
        AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
    ).build()
    private val notes: List<Int> = try {
        SCALE.mapIndexed { i, semis -> pool.load(wav(File(context.cacheDir, "note-v1-$i.wav"), .9, pluck(220 * 2.0.pow(semis / 12.0))).path, 1) }
    } catch (e: IOException) { Log.w("Haetsalnyang", "no sound: the notes could not be written", e); emptyList() }

    private val purr: Int? = try {
        val random = Random(1); var low = 0.0
        // Breathing noise that flutters 24 times a second, which is what a purr is.
        pool.load(wav(File(context.cacheDir, "purr-v1.wav"), 3.2) { t ->
            low += (random.nextDouble(-1.0, 1.0) - low) * .09
            low * 2.4 * sin(PI * 24 * t).pow(2) * (.35 + .65 * sin(PI * t / 1.6).pow(2)) * (t / .2).coerceAtMost(1.0)
        }.path, 1)
    } catch (e: IOException) { Log.w("Haetsalnyang", "no purr: the sound could not be written", e); null }

    fun play(note: Int, volume: Float = .5f) { if (on) notes.getOrNull(note.coerceIn(0, SCALE.lastIndex))?.let { pool.play(it, volume, volume, 1, 0, 1f) } }
    fun purr() { if (on) purr?.let { pool.play(it, .7f, .7f, 1, 0, 1f) } }
    fun release() = pool.release()

    private fun pluck(hz: Double): (Double) -> Double = { t ->
        val w = 2 * PI * hz * t
        (sin(w) * exp(-4.5 * t) + .35 * sin(2 * w) * exp(-8 * t) + .12 * sin(4 * w) * exp(-16 * t)) * (t / .006).coerceAtMost(1.0) * .6
    }

    private fun wav(file: File, seconds: Double, wave: (Double) -> Double): File {
        val n = (RATE * seconds).toInt()
        DataOutputStream(file.outputStream().buffered()).use { o ->
            fun le(v: Int, bytes: Int) = repeat(bytes) { o.write(v shr (8 * it)) }
            o.writeBytes("RIFF"); le(36 + n * 2, 4); o.writeBytes("WAVEfmt "); le(16, 4); le(1, 2); le(1, 2); le(RATE, 4); le(RATE * 2, 4); le(2, 2); le(16, 2); o.writeBytes("data"); le(n * 2, 4)
            for (i in 0 until n) le((wave(i / RATE.toDouble()).coerceIn(-1.0, 1.0) * ((n - i) / 2000.0).coerceAtMost(1.0) * 32000).toInt(), 2)
        }
        return file
    }

    companion object { private const val RATE = 22050; val SCALE = listOf(0, 3, 5, 7, 10, 12, 15, 17, 19, 22, 24, 27) }
}

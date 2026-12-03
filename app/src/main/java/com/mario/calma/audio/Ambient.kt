package com.mario.calma.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import java.util.Locale
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/** Sonidos de fondo generados en el móvil (sin archivos): lluvia, mar y ruido profundo. */
class Ambient(private val type: String) {
    @Volatile
    private var running = false
    private var thread: Thread? = null

    fun start() {
        if (type == "none" || running) return
        running = true
        thread = Thread { loop() }.apply { isDaemon = true; start() }
    }

    fun stop() {
        running = false
        thread = null
    }

    private fun loop() {
        val rate = 22050
        val minBuf = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(rate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuf, rate))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Exception) {
            return
        }
        val buf = ShortArray(1024)
        var b0 = 0.0; var b1 = 0.0; var b2 = 0.0; var b3 = 0.0; var b4 = 0.0; var b5 = 0.0; var b6 = 0.0
        var brown = 0.0
        var hp = 0.0; var lastPink = 0.0
        var drop = 0.0
        var n = 0L
        val rnd = Random(System.nanoTime())
        try {
            track.play()
            while (running) {
                for (i in buf.indices) {
                    val white = rnd.nextDouble() * 2 - 1
                    // ruido rosa (Paul Kellet)
                    b0 = 0.99886 * b0 + white * 0.0555179
                    b1 = 0.99332 * b1 + white * 0.0750759
                    b2 = 0.96900 * b2 + white * 0.1538520
                    b3 = 0.86650 * b3 + white * 0.3104856
                    b4 = 0.55000 * b4 + white * 0.5329522
                    b5 = -0.7616 * b5 - white * 0.0168980
                    val pink = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362) * 0.11
                    b6 = white * 0.115926
                    brown = (brown + 0.02 * white) / 1.02
                    val t = n.toDouble() / rate
                    val fade = min(1.0, t / 4.0)
                    val s = when (type) {
                        "rain" -> {
                            hp = 0.85 * (hp + pink - lastPink)
                            lastPink = pink
                            if (rnd.nextDouble() < 0.0009) drop = 0.5 + rnd.nextDouble() * 0.5
                            drop *= 0.992
                            hp * 0.55 + pink * 0.25 + white * drop * 0.15
                        }
                        "sea" -> {
                            val wave = 0.5 + 0.5 * sin(2 * PI * t / 9.0)
                            val swell = 0.25 + 0.75 * wave * wave
                            brown * 3.2 * swell + pink * 0.18 * swell
                        }
                        else -> brown * 3.5
                    }
                    val v = (s * fade * 0.55).coerceIn(-1.0, 1.0)
                    buf[i] = (v * Short.MAX_VALUE).toInt().toShort()
                    n++
                }
                track.write(buf, 0, buf.size)
            }
        } catch (_: Exception) {
        } finally {
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }
}

/** Voz que guía la sesión (motor de voz del propio móvil, en español). */
class Voice(ctx: Context) {
    @Volatile
    private var ready = false
    @Volatile
    private var pending: String? = null
    private val tts: TextToSpeech = TextToSpeech(ctx.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) onReady()
    }

    private fun onReady() {
        ready = true
        runCatching { tts.language = Locale.forLanguageTag("es-ES") }
        runCatching { tts.setSpeechRate(0.85f) }
        pending?.let { say(it) }
        pending = null
    }

    fun say(text: String) {
        if (!ready) {
            pending = text
            return
        }
        runCatching {
            tts.language = Locale.forLanguageTag("es-ES")
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "calma")
        }
    }

    fun shutdown() {
        runCatching { tts.stop(); tts.shutdown() }
    }
}

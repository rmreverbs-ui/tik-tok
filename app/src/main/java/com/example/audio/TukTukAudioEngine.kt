package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import android.util.Log
import com.example.data.AppLanguage
import com.example.data.BiomeType
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class TukTukAudioEngine(context: Context) : TextToSpeech.OnInitListener {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    @Volatile var ttsReady = false
        private set
    @Volatile var sinhalaNativeAvailable = false
        private set

    @Volatile var sfxEnabled = true
    @Volatile var voiceEnabled = true
    @Volatile var isDrivingActive = false
    @Volatile var speedNorm = 0f // 0..1
    @Volatile var throttleActive = false
    @Volatile var isElectric = false
    @Volatile var hornActive = false
    @Volatile var isRaining = false
    @Volatile var indicatorActive = false
    @Volatile var driftActive = false
    @Volatile var ambientBiome: BiomeType = BiomeType.CITY

    private var chimeFramesRemaining = 0
    private var bumpThudFramesRemaining = 0
    private val running = AtomicBoolean(false)
    private var audioThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    init {
        try {
            tts = TextToSpeech(appContext, this)
        } catch (e: Exception) {
            Log.w(TAG, "TTS init failed: ${e.message}")
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val engine = tts ?: return
            val siLocale = Locale.Builder().setLanguage("si").setRegion("LK").build()
            val result = engine.isLanguageAvailable(siLocale)
            if (result >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = siLocale
                sinhalaNativeAvailable = true
            } else {
                engine.language = Locale.US
                sinhalaNativeAvailable = false
            }
            ttsReady = true
        }
    }

    fun startAudioLoop() {
        if (running.getAndSet(true)) return
        audioThread = Thread({
            runPcmLoop()
        }, "TukTukAudioThread").apply {
            priority = Thread.NORM_PRIORITY
            start()
        }
    }

    fun stopAudioLoop() {
        running.set(false)
        try {
            audioThread?.join(250)
        } catch (_: InterruptedException) {
        }
        audioThread = null
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
    }

    fun release() {
        stopAudioLoop()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }

    fun triggerCoinChime() {
        chimeFramesRemaining = SAMPLE_RATE / 2
    }

    fun triggerSuspensionBump() {
        bumpThudFramesRemaining = SAMPLE_RATE / 8
    }

    fun speakSinhalaDialogue(
        sinhalaText: String,
        singlishText: String,
        isFemale: Boolean,
        queueAdd: Boolean = false
    ) {
        if (!voiceEnabled || !ttsReady) return
        val engine = tts ?: return
        try {
            engine.setPitch(if (isFemale) 1.24f else 0.85f)
            engine.setSpeechRate(if (isFemale) 1.02f else 0.95f)
            val textToSpeak = if (sinhalaNativeAvailable) sinhalaText else singlishText
            val mode = if (queueAdd) TextToSpeech.QUEUE_ADD else TextToSpeech.QUEUE_FLUSH
            engine.speak(textToSpeak, mode, null, "utt_${System.nanoTime()}")
        } catch (e: Exception) {
            Log.w(TAG, "TTS speak failed: ${e.message}")
        }
    }

    fun speakNavigationCue(
        englishText: String,
        sinhalaText: String,
        singlishText: String,
        language: AppLanguage
    ) {
        if (!voiceEnabled || !ttsReady) return
        val engine = tts ?: return
        try {
            engine.setPitch(1.06f)
            engine.setSpeechRate(1.0f)
            val text = when {
                language == AppLanguage.SI && sinhalaNativeAvailable -> sinhalaText
                language == AppLanguage.SI -> singlishText
                else -> englishText
            }
            engine.speak(text, TextToSpeech.QUEUE_ADD, null, "nav_${System.nanoTime()}")
        } catch (e: Exception) {
            Log.w(TAG, "Navigation TTS failed: ${e.message}")
        }
    }

    private fun runPcmLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (e: Exception) {
            Log.w(TAG, "AudioTrack creation failed: ${e.message}")
            return
        }

        audioTrack = track
        try {
            track.play()
        } catch (e: Exception) {
            Log.w(TAG, "AudioTrack play failed: ${e.message}")
            return
        }

        val chunkSize = 512
        val buffer = ShortArray(chunkSize)
        var enginePhase = 0.0
        var subPhase = 0.0
        var harmPhase = 0.0
        var hornPhase1 = 0.0
        var hornPhase2 = 0.0
        var chimePhase = 0.0
        var screechPhase = 0.0
        var bumpPhase = 0.0
        var ambientPhase = 0.0
        var birdPhase = 0.0
        var sampleCounter = 0L
        var indicatorCounter = 0

        while (running.get()) {
            if (!sfxEnabled || !isDrivingActive) {
                buffer.fill(0)
                track.write(buffer, 0, chunkSize)
                try {
                    Thread.sleep(20)
                } catch (_: InterruptedException) {
                }
                continue
            }

            val spd = speedNorm.coerceIn(0f, 1f)
            val baseFreq = if (isElectric) {
                130.0 + spd * 360.0
            } else {
                26.0 + spd * 86.0 + (if (throttleActive) 14.0 else 0.0)
            }
            val engineAmp = if (isElectric) {
                0.05 + spd * 0.08
            } else {
                0.10 + spd * 0.11 + (if (throttleActive) 0.05 else 0.0)
            }

            val biome = ambientBiome

            for (i in 0 until chunkSize) {
                sampleCounter++
                var sample = 0.0

                enginePhase += 2.0 * PI * baseFreq / SAMPLE_RATE
                subPhase += 2.0 * PI * (baseFreq * 2.01) / SAMPLE_RATE
                harmPhase += 2.0 * PI * (baseFreq * 3.04) / SAMPLE_RATE
                if (enginePhase > 2.0 * PI) enginePhase -= 2.0 * PI
                if (subPhase > 2.0 * PI) subPhase -= 2.0 * PI
                if (harmPhase > 2.0 * PI) harmPhase -= 2.0 * PI

                sample += if (isElectric) {
                    (sin(enginePhase) * 0.65 + sin(subPhase) * 0.25 + sin(harmPhase) * 0.10) * engineAmp
                } else {
                    val p = sin(enginePhase)
                    val pop = if (p > 0.40) 0.90 else if (p < -0.50) -0.55 else p * 0.65
                    val decelBurble = if (!throttleActive && spd > 0.2f) (sin(harmPhase) * 0.22) else 0.0
                    (p * 0.45 + sin(subPhase) * 0.28 + pop * 0.27 + decelBurble) * engineAmp
                }

                // Biome ambient soundscape (ocean waves, village/highland birds & wind, city murmur)
                when (biome) {
                    BiomeType.COASTAL -> {
                        ambientPhase += 2.0 * PI * 0.22 / SAMPLE_RATE
                        if (ambientPhase > 2.0 * PI) ambientPhase -= 2.0 * PI
                        val waveEnv = 0.5 + 0.5 * sin(ambientPhase)
                        sample += (Random.nextDouble() * 2.0 - 1.0) * 0.025 * waveEnv
                    }
                    BiomeType.TEA_HIGHLANDS, BiomeType.VILLAGE_PADDY, BiomeType.DRY_FOREST -> {
                        val birdWindow = (sampleCounter % (SAMPLE_RATE * 5L))
                        if (birdWindow < 3800L) {
                            val chirpFreq = 2100.0 + sin(birdWindow * 0.015) * 480.0
                            birdPhase += 2.0 * PI * chirpFreq / SAMPLE_RATE
                            if (birdPhase > 2.0 * PI) birdPhase -= 2.0 * PI
                            sample += sin(birdPhase) * 0.018
                        }
                    }
                    BiomeType.CITY, BiomeType.HERITAGE -> {
                        ambientPhase += 2.0 * PI * 68.0 / SAMPLE_RATE
                        if (ambientPhase > 2.0 * PI) ambientPhase -= 2.0 * PI
                        sample += sin(ambientPhase) * 0.008
                    }
                }

                if (hornActive) {
                    hornPhase1 += 2.0 * PI * 435.0 / SAMPLE_RATE
                    hornPhase2 += 2.0 * PI * 548.0 / SAMPLE_RATE
                    if (hornPhase1 > 2.0 * PI) hornPhase1 -= 2.0 * PI
                    if (hornPhase2 > 2.0 * PI) hornPhase2 -= 2.0 * PI
                    sample += (sin(hornPhase1) * 0.52 + sin(hornPhase2) * 0.48) * 0.34
                }

                if (driftActive && spd > 0.15f) {
                    screechPhase += 2.0 * PI * (920.0 + spd * 240.0) / SAMPLE_RATE
                    if (screechPhase > 2.0 * PI) screechPhase -= 2.0 * PI
                    sample += (sin(screechPhase) * 0.6 + (Random.nextDouble() - 0.5) * 0.4) * 0.14
                }

                if (bumpThudFramesRemaining > 0) {
                    bumpPhase += 2.0 * PI * 75.0 / SAMPLE_RATE
                    if (bumpPhase > 2.0 * PI) bumpPhase -= 2.0 * PI
                    val env = bumpThudFramesRemaining.toDouble() / (SAMPLE_RATE / 8)
                    sample += sin(bumpPhase) * 0.28 * env
                    bumpThudFramesRemaining--
                }

                if (isRaining) {
                    sample += (Random.nextDouble() * 2.0 - 1.0) * 0.048
                }

                if (indicatorActive) {
                    indicatorCounter = (indicatorCounter + 1) % (SAMPLE_RATE / 2)
                    if (indicatorCounter < 180) {
                        sample += 0.16 * sin(indicatorCounter * 0.65)
                    }
                }

                if (chimeFramesRemaining > 0) {
                    val chimeFreq = if (chimeFramesRemaining > SAMPLE_RATE / 4) 880.0 else 1318.5
                    chimePhase += 2.0 * PI * chimeFreq / SAMPLE_RATE
                    if (chimePhase > 2.0 * PI) chimePhase -= 2.0 * PI
                    val env = chimeFramesRemaining.toDouble() / (SAMPLE_RATE / 2)
                    sample += sin(chimePhase) * 0.32 * env
                    chimeFramesRemaining--
                }

                val clamped = (sample * 32767.0).toInt().coerceIn(-32767, 32767)
                buffer[i] = clamped.toShort()
            }

            track.write(buffer, 0, chunkSize)
        }
    }

    private companion object {
        const val TAG = "TukTukAudio"
        const val SAMPLE_RATE = 22050
    }
}

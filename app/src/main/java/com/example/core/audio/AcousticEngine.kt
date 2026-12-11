package com.example.core.audio

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class AudioInputMode(val label: String) {
    SIMULATOR_CALM("Simulador Calma"),
    SIMULATOR_MEDIUM("Simulador Medio"),
    SIMULATOR_HOSTILE("Simulador Hostil"),
    REMOTE_SATELLITE("Nodo Satélite"),
    LOCAL_MIC("Micrófono Real")
}

enum class TrafficZone {
    GREEN,
    AMBER,
    RED
}

enum class HarmonicToneKind {
    BOWL_432HZ,
    CHIME,
    GREEN_FANFARE,
    DISCRETE_DESK,
    FAKE_CALL_RING
}

data class AcousticTelemetryState(
    val inputMode: AudioInputMode = AudioInputMode.SIMULATOR_CALM,
    val currentDb: Double = 48.0,
    val peakDb: Int = 52,
    val zone: TrafficZone = TrafficZone.GREEN,
    val calmStreakSec: Int = 18,
    val calmRatioPct: Int = 92,
    val screamSurgeDetected: Boolean = false,
    val micStatusNote: String = "Cero grabación · Procesado RAM local",
    val thresholdDb: Int = 72,
    val hysteresisSec: Int = 4,
    val remoteDb: Int = 51,
    val remoteSourceNode: String = "SAT-PATIO-01",
    val remoteStimulusKind: String = "NORMAL"
)

class AcousticEngine(private val scope: CoroutineScope) {
    private val _state = MutableStateFlow(AcousticTelemetryState())
    val state: StateFlow<AcousticTelemetryState> = _state.asStateFlow()

    private var emaDb = 48.0
    private var overThresholdSec = 0.0
    private var calmStreakAccumulator = 18.0
    private var totalSamples = 20
    private var calmSamples = 19

    private var loopJob: Job? = null
    private var micJob: Job? = null
    private var audioRecord: AudioRecord? = null
    @Volatile
    private var latestMicDb: Double = 48.0
    @Volatile
    private var latestMicSurge: Boolean = false

    init {
        startTicker()
    }

    fun updateConfig(
        thresholdDb: Int,
        hysteresisSec: Int,
        remoteDb: Int? = null,
        remoteSourceNode: String? = null,
        remoteStimulusKind: String? = null
    ) {
        _state.update { cur ->
            cur.copy(
                thresholdDb = thresholdDb,
                hysteresisSec = hysteresisSec,
                remoteDb = remoteDb ?: cur.remoteDb,
                remoteSourceNode = remoteSourceNode ?: cur.remoteSourceNode,
                remoteStimulusKind = remoteStimulusKind ?: cur.remoteStimulusKind
            )
        }
    }

    fun switchMode(mode: AudioInputMode, hasRecordPermission: Boolean) {
        if (mode == AudioInputMode.LOCAL_MIC) {
            if (hasRecordPermission) {
                startLocalMic()
            } else {
                stopLocalMic()
                _state.update {
                    it.copy(
                        inputMode = AudioInputMode.REMOTE_SATELLITE,
                        micStatusNote = "Sin permiso de micro · Modo Nodo Satélite activo"
                    )
                }
            }
            return
        }

        stopLocalMic()
        _state.update {
            val note = when (mode) {
                AudioInputMode.REMOTE_SATELLITE ->
                    "Recibiendo telemetría dB desde ${it.remoteSourceNode} (Monitor sin micrófono)"
                else -> "Simulador acústico activo · 100% RAM local (0 bytes grabados)"
            }
            it.copy(inputMode = mode, micStatusNote = note)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocalMic() {
        stopLocalMic()
        val sampleRate = 16000
        val minBuf = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            _state.update {
                it.copy(
                    inputMode = AudioInputMode.SIMULATOR_CALM,
                    micStatusNote = "Hardware de audio no disponible · Simulador local activo"
                )
            }
            return
        }

        try {
            val record = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                max(minBuf, 2048)
            )
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                record.release()
                _state.update {
                    it.copy(
                        inputMode = AudioInputMode.SIMULATOR_CALM,
                        micStatusNote = "Micrófono ocupado · Simulador local activo"
                    )
                }
                return
            }

            audioRecord = record
            record.startRecording()
            _state.update {
                it.copy(
                    inputMode = AudioInputMode.LOCAL_MIC,
                    micStatusNote = "Micrófono local activo · Filtro RAM vocal · 0 bytes guardados"
                )
            }

            micJob = scope.launch(Dispatchers.Default) {
                val buf = ShortArray(1024)
                // Simple 1st-order high-pass + low-pass approximation for vocal energy (0 bytes saved)
                var prevX = 0.0
                var prevY = 0.0
                while (isActive && audioRecord != null) {
                    val read = record.read(buf, 0, buf.size)
                    if (read > 0) {
                        var sumSq = 0.0
                        var zeroCrossings = 0
                        var prevSign = buf[0] >= 0
                        for (i in 0 until read) {
                            val x = buf[i] / 32768.0
                            val hp = 0.85 * (prevY + x - prevX)
                            prevX = x
                            prevY = hp
                            sumSq += hp * hp
                            val sign = hp >= 0.0
                            if (sign != prevSign) {
                                zeroCrossings++
                                prevSign = sign
                            }
                        }
                        val rms = sqrt(sumSq / read)
                        val db = if (rms > 1e-5) {
                            min(98.0, max(36.0, 92.0 + 20.0 * (ln(rms) / ln(10.0))))
                        } else {
                            36.0
                        }
                        latestMicDb = db
                        val zcrRatio = zeroCrossings.toDouble() / read
                        latestMicSurge = db > (_state.value.thresholdDb + 5) && zcrRatio > 0.14
                    }
                    delay(120)
                }
            }
        } catch (_: Throwable) {
            stopLocalMic()
            _state.update {
                it.copy(
                    inputMode = AudioInputMode.SIMULATOR_CALM,
                    micStatusNote = "Fallback seguro a Simulador · 0% grabación"
                )
            }
        }
    }

    fun stopLocalMic() {
        micJob?.cancel()
        micJob = null
        try {
            audioRecord?.stop()
        } catch (_: Throwable) {
        }
        try {
            audioRecord?.release()
        } catch (_: Throwable) {
        }
        audioRecord = null
    }

    private fun startTicker() {
        loopJob?.cancel()
        loopJob = scope.launch(Dispatchers.Default) {
            while (isActive) {
                val snap = _state.value
                val tSec = System.currentTimeMillis() / 1000.0
                var rawDb = 48.0
                var surge = false

                when (snap.inputMode) {
                    AudioInputMode.LOCAL_MIC -> {
                        rawDb = latestMicDb
                        surge = latestMicSurge
                    }
                    AudioInputMode.REMOTE_SATELLITE -> {
                        rawDb = snap.remoteDb + (Random.nextDouble() * 2.2 - 1.1)
                        surge = snap.remoteStimulusKind == "SCREAM_ALERT" ||
                            snap.remoteStimulusKind == "TONE_SURGE"
                    }
                    AudioInputMode.SIMULATOR_CALM -> {
                        rawDb = max(
                            39.0,
                            snap.thresholdDb - 18 + sin(tSec / 1.6) * 3.5 + (Random.nextDouble() * 3.0 - 1.5)
                        )
                    }
                    AudioInputMode.SIMULATOR_MEDIUM -> {
                        rawDb = snap.thresholdDb - 3 + sin(tSec / 1.1) * 4.5 + (Random.nextDouble() * 4.0 - 2.0)
                    }
                    AudioInputMode.SIMULATOR_HOSTILE -> {
                        rawDb = snap.thresholdDb + 12 + sin(tSec / 0.65) * 5.0 + Random.nextDouble() * 4.0
                        surge = rawDb > snap.thresholdDb + 13
                    }
                }

                emaDb = emaDb * 0.68 + rawDb * 0.32
                val rounded = (emaDb * 10.0).roundToInt() / 10.0

                totalSamples += 1
                if (rounded <= snap.thresholdDb) {
                    calmSamples += 1
                    overThresholdSec = max(0.0, overThresholdSec - 0.5)
                    calmStreakAccumulator += 0.5
                } else {
                    overThresholdSec += 0.5
                }

                val nextZone = when {
                    rounded > snap.thresholdDb + 4 &&
                        (overThresholdSec >= snap.hysteresisSec || surge) -> {
                        calmStreakAccumulator = 0.0
                        TrafficZone.RED
                    }
                    rounded > snap.thresholdDb - 5 -> TrafficZone.AMBER
                    else -> TrafficZone.GREEN
                }

                val ratio = ((calmSamples.toDouble() / totalSamples) * 100.0).roundToInt().coerceIn(0, 100)

                _state.update { cur ->
                    cur.copy(
                        currentDb = rounded,
                        peakDb = max(cur.peakDb, rounded.roundToInt()),
                        zone = nextZone,
                        calmStreakSec = calmStreakAccumulator.toInt(),
                        calmRatioPct = ratio,
                        screamSurgeDetected = surge
                    )
                }

                delay(500)
            }
        }
    }

    fun playHarmonicTone(kind: HarmonicToneKind) {
        scope.launch(Dispatchers.IO) {
            try {
                val sampleRate = 22050
                val notes: List<Triple<Double, Double, Double>> = when (kind) {
                    HarmonicToneKind.BOWL_432HZ -> listOf(
                        Triple(432.0, 0.0, 1.8),
                        Triple(864.0, 0.0, 1.4),
                        Triple(1296.0, 0.0, 1.0)
                    )
                    HarmonicToneKind.GREEN_FANFARE -> listOf(
                        Triple(523.25, 0.0, 0.55),
                        Triple(659.25, 0.08, 0.55),
                        Triple(783.99, 0.16, 0.60),
                        Triple(987.77, 0.24, 0.65),
                        Triple(1046.5, 0.32, 0.85)
                    )
                    HarmonicToneKind.CHIME -> listOf(
                        Triple(523.25, 0.0, 0.5),
                        Triple(659.25, 0.09, 0.5),
                        Triple(783.99, 0.18, 0.55),
                        Triple(1046.5, 0.27, 0.7)
                    )
                    HarmonicToneKind.DISCRETE_DESK -> listOf(
                        Triple(440.0, 0.0, 0.4),
                        Triple(554.37, 0.16, 0.5)
                    )
                    HarmonicToneKind.FAKE_CALL_RING -> listOf(
                        Triple(440.0, 0.0, 0.35),
                        Triple(480.0, 0.0, 0.35),
                        Triple(440.0, 0.45, 0.35),
                        Triple(480.0, 0.45, 0.35)
                    )
                }

                val totalSec = notes.maxOf { it.second + it.third }
                val totalSamples = (totalSec * sampleRate).toInt()
                val pcm = ShortArray(totalSamples)

                for ((freq, startSec, durSec) in notes) {
                    val startIdx = (startSec * sampleRate).toInt()
                    val endIdx = min(totalSamples, ((startSec + durSec) * sampleRate).toInt())
                    for (i in startIdx until endIdx) {
                        val t = (i - startIdx).toDouble() / sampleRate
                        val env = exp(-t * 3.2)
                        val wave = sin(2.0 * PI * freq * t) * 0.22 * env
                        val mixed = pcm[i] + (wave * Short.MAX_VALUE).toInt()
                        pcm[i] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }
                }

                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.play()
                delay((totalSec * 1000).toLong() + 150)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Ignore audio playback errors on headless environments
            }
        }
    }

    fun release() {
        loopJob?.cancel()
        stopLocalMic()
    }
}

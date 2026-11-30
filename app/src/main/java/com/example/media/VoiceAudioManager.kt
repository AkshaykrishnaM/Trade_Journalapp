package com.example.media

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.StatFs
import androidx.media3.common.AudioAttributes as Media3AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

enum class RecorderStatus { IDLE, RECORDING, PAUSED }

data class RecorderUiState(
    val status: RecorderStatus = RecorderStatus.IDLE,
    val elapsedMs: Long = 0L,
    val error: String? = null
)

data class PlaybackUiState(
    val playingNoteId: Long? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1.0f,
    val error: String? = null
)

/**
 * Native AAC (.m4a) foreground voice recorder (MediaRecorder) + Android Media3 ExoPlayer audio playback.
 * Note: Recording stays active while app is in foreground to avoid background microphone restrictions.
 */
class VoiceAudioManager(
    private val context: Context,
    private val mediaStoreHelper: MediaStoreHelper
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var recorder: MediaRecorder? = null
    private var currentRelativePath: String? = null
    private var currentOutputFile: File? = null
    private var accumulatedRecordMs: Long = 0L
    private var segmentStartMs: Long? = null
    private var recordTickerJob: Job? = null
    private var recordFocusRequest: AudioFocusRequest? = null

    private val _recorderState = MutableStateFlow(RecorderUiState())
    val recorderState: StateFlow<RecorderUiState> = _recorderState.asStateFlow()

    private var exoPlayer: ExoPlayer? = null
    private var playbackTickerJob: Job? = null

    private val _playbackState = MutableStateFlow(PlaybackUiState())
    val playbackState: StateFlow<PlaybackUiState> = _playbackState.asStateFlow()

    private val recordFocusListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        if (focusChange == AudioManager.AUDIOFOCUS_LOSS ||
            focusChange == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT
        ) {
            if (_recorderState.value.status == RecorderStatus.RECORDING) {
                pauseRecording()
                _recorderState.value = _recorderState.value.copy(
                    error = "Recording paused due to audio interruption."
                )
            }
        }
    }

    private fun hasEnoughStorage(): Boolean {
        return try {
            val stat = StatFs(mediaStoreHelper.audioDir().path)
            stat.availableBytes > 5L * 1024L * 1024L // require at least 5 MB free
        } catch (_: Exception) {
            true
        }
    }

    fun startRecording(): Boolean {
        stopPlayback()
        releaseRecorder()
        if (!hasEnoughStorage()) {
            _recorderState.value = RecorderUiState(
                status = RecorderStatus.IDLE,
                error = "Insufficient device storage (need at least 5 MB free)."
            )
            return false
        }

        val (relPath, outFile) = mediaStoreHelper.createNewAudioFile()
        requestRecordAudioFocus()
        return try {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(96_000)
            mr.setAudioSamplingRate(44_100)
            mr.setOutputFile(outFile.absolutePath)
            mr.prepare()
            mr.start()

            recorder = mr
            currentRelativePath = relPath
            currentOutputFile = outFile
            accumulatedRecordMs = 0L
            segmentStartMs = System.currentTimeMillis()
            _recorderState.value = RecorderUiState(status = RecorderStatus.RECORDING, elapsedMs = 0L)
            startRecordTicker()
            true
        } catch (e: Exception) {
            outFile.delete()
            releaseRecorder()
            abandonRecordAudioFocus()
            _recorderState.value = RecorderUiState(
                status = RecorderStatus.IDLE,
                elapsedMs = 0L,
                error = "Could not start recording: ${e.localizedMessage ?: "microphone unavailable"}"
            )
            false
        }
    }

    fun pauseRecording() {
        val mr = recorder ?: return
        if (_recorderState.value.status != RecorderStatus.RECORDING) return
        try {
            mr.pause()
            val start = segmentStartMs
            if (start != null) {
                accumulatedRecordMs += (System.currentTimeMillis() - start).coerceAtLeast(0L)
            }
            segmentStartMs = null
            recordTickerJob?.cancel()
            _recorderState.value = RecorderUiState(
                status = RecorderStatus.PAUSED,
                elapsedMs = accumulatedRecordMs
            )
        } catch (e: Exception) {
            _recorderState.value = _recorderState.value.copy(error = "Pause failed: ${e.localizedMessage}")
        }
    }

    fun resumeRecording() {
        val mr = recorder ?: return
        if (_recorderState.value.status != RecorderStatus.PAUSED) return
        try {
            mr.resume()
            segmentStartMs = System.currentTimeMillis()
            _recorderState.value = RecorderUiState(
                status = RecorderStatus.RECORDING,
                elapsedMs = accumulatedRecordMs,
                error = null
            )
            startRecordTicker()
        } catch (e: Exception) {
            _recorderState.value = _recorderState.value.copy(error = "Resume failed: ${e.localizedMessage}")
        }
    }

    fun stopAndFinalizeRecording(): Pair<String, Long>? {
        val mr = recorder ?: return null
        val relPath = currentRelativePath
        val outFile = currentOutputFile
        val finalDuration = currentRecordedMs()
        recordTickerJob?.cancel()
        return try {
            mr.stop()
            releaseRecorder()
            abandonRecordAudioFocus()
            _recorderState.value = RecorderUiState(status = RecorderStatus.IDLE, elapsedMs = 0L)
            if (relPath != null && outFile != null && outFile.exists() && outFile.length() > 0L) {
                relPath to finalDuration.coerceAtLeast(500L)
            } else {
                outFile?.delete()
                null
            }
        } catch (_: Exception) {
            releaseRecorder()
            abandonRecordAudioFocus()
            outFile?.delete()
            _recorderState.value = RecorderUiState(
                status = RecorderStatus.IDLE,
                elapsedMs = 0L,
                error = "Recording too short or failed to save."
            )
            null
        }
    }

    fun cancelRecording() {
        recordTickerJob?.cancel()
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        releaseRecorder()
        abandonRecordAudioFocus()
        currentOutputFile?.delete()
        currentOutputFile = null
        currentRelativePath = null
        accumulatedRecordMs = 0L
        segmentStartMs = null
        _recorderState.value = RecorderUiState(status = RecorderStatus.IDLE, elapsedMs = 0L)
    }

    fun clearRecorderError() {
        _recorderState.value = _recorderState.value.copy(error = null)
    }

    private fun currentRecordedMs(): Long {
        val start = segmentStartMs
        val delta = if (start != null) (System.currentTimeMillis() - start).coerceAtLeast(0L) else 0L
        return accumulatedRecordMs + delta
    }

    private fun startRecordTicker() {
        recordTickerJob?.cancel()
        recordTickerJob = scope.launch {
            while (isActive && _recorderState.value.status == RecorderStatus.RECORDING) {
                _recorderState.value = _recorderState.value.copy(elapsedMs = currentRecordedMs())
                delay(150L)
            }
        }
    }

    private fun releaseRecorder() {
        try {
            recorder?.reset()
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
    }

    private fun requestRecordAudioFocus() {
        val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setOnAudioFocusChangeListener(recordFocusListener)
            .build()
        recordFocusRequest = req
        audioManager.requestAudioFocus(req)
    }

    private fun abandonRecordAudioFocus() {
        recordFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        recordFocusRequest = null
    }

    // --- Media3 ExoPlayer Audio Playback ---

    fun togglePlayback(noteId: Long, relativePath: String) {
        val current = _playbackState.value
        val existingPlayer = exoPlayer
        if (current.playingNoteId == noteId && existingPlayer != null) {
            if (current.isPlaying) {
                existingPlayer.pause()
                playbackTickerJob?.cancel()
                _playbackState.value = current.copy(isPlaying = false)
            } else {
                if (existingPlayer.playbackState == Player.STATE_ENDED) {
                    existingPlayer.seekTo(0L)
                }
                existingPlayer.play()
                _playbackState.value = current.copy(isPlaying = true)
                startPlaybackTicker()
            }
            return
        }

        stopPlayback()
        val file = try {
            mediaStoreHelper.resolveFile(relativePath)
        } catch (_: Exception) {
            null
        }
        if (file == null || !file.exists()) {
            _playbackState.value = PlaybackUiState(error = "Audio file missing on device.")
            return
        }

        try {
            val speed = current.speed
            val audioAttrs = Media3AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
                .build()

            val player = ExoPlayer.Builder(context)
                .setAudioAttributes(audioAttrs, true)
                .setHandleAudioBecomingNoisy(true)
                .build()

            player.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    when (playbackState) {
                        Player.STATE_READY -> {
                            val dur = player.duration.coerceAtLeast(1L)
                            _playbackState.value = _playbackState.value.copy(durationMs = dur)
                        }
                        Player.STATE_ENDED -> {
                            playbackTickerJob?.cancel()
                            _playbackState.value = _playbackState.value.copy(
                                isPlaying = false,
                                positionMs = 0L
                            )
                            player.pause()
                            player.seekTo(0L)
                        }
                        else -> Unit
                    }
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _playbackState.value = _playbackState.value.copy(isPlaying = isPlaying)
                    if (isPlaying) startPlaybackTicker() else playbackTickerJob?.cancel()
                }

                override fun onPlayerError(error: PlaybackException) {
                    stopPlayback()
                    _playbackState.value = PlaybackUiState(
                        error = "Playback error: ${error.localizedMessage ?: "unsupported audio"}"
                    )
                }
            })

            player.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
            player.playbackParameters = PlaybackParameters(speed)
            player.prepare()
            player.play()

            exoPlayer = player
            _playbackState.value = PlaybackUiState(
                playingNoteId = noteId,
                isPlaying = true,
                positionMs = 0L,
                durationMs = 1L,
                speed = speed
            )
            startPlaybackTicker()
        } catch (e: Exception) {
            stopPlayback()
            _playbackState.value = PlaybackUiState(
                error = "Playback error: ${e.localizedMessage ?: "unexpected failure"}"
            )
        }
    }

    fun seekTo(noteId: Long, positionMs: Long) {
        if (_playbackState.value.playingNoteId != noteId) return
        val player = exoPlayer ?: return
        val dur = player.duration.coerceAtLeast(0L)
        val clamped = positionMs.coerceIn(0L, dur)
        player.seekTo(clamped)
        _playbackState.value = _playbackState.value.copy(positionMs = clamped)
    }

    fun cycleSpeed() {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        val currentIdx = speeds.indexOfFirst { kotlin.math.abs(it - _playbackState.value.speed) < 0.05f }
        val next = speeds[(currentIdx + 1) % speeds.size]
        _playbackState.value = _playbackState.value.copy(speed = next)
        exoPlayer?.playbackParameters = PlaybackParameters(next)
    }

    private fun startPlaybackTicker() {
        playbackTickerJob?.cancel()
        playbackTickerJob = scope.launch {
            while (isActive) {
                val player = exoPlayer ?: break
                val dur = player.duration.coerceAtLeast(_playbackState.value.durationMs)
                _playbackState.value = _playbackState.value.copy(
                    positionMs = player.currentPosition.coerceAtLeast(0L),
                    durationMs = dur,
                    isPlaying = player.isPlaying
                )
                if (!player.isPlaying) break
                delay(150L)
            }
        }
    }

    fun stopPlayback() {
        playbackTickerJob?.cancel()
        try {
            exoPlayer?.stop()
            exoPlayer?.release()
        } catch (_: Exception) {
        }
        exoPlayer = null
        _playbackState.value = PlaybackUiState(speed = _playbackState.value.speed)
    }

    fun clearPlaybackError() {
        _playbackState.value = _playbackState.value.copy(error = null)
    }

    fun release() {
        cancelRecording()
        stopPlayback()
    }
}

package com.losindomables.liora.ui.player

import android.content.Context
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.losindomables.liora.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Implementación de [LessonPlayer] basada en Media3 / ExoPlayer.
 * Es la única clase del proyecto que conoce Media3.
 */
class ExoLessonPlayer(context: Context) : LessonPlayer {

    internal val exoPlayer: ExoPlayer = ExoPlayer.Builder(context.applicationContext).build()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var positionPollingJob: Job? = null
    private var isReleased = false

    private val _isPlaying = MutableStateFlow(false)
    override val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _currentPositionMs = MutableStateFlow(0L)
    override val currentPositionMs: StateFlow<Long> = _currentPositionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    override val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _isBuffering = MutableStateFlow(false)
    override val isBuffering: StateFlow<Boolean> = _isBuffering.asStateFlow()

    private val _hasError = MutableStateFlow(false)
    override val hasError: StateFlow<Boolean> = _hasError.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _isPlaying.value = isPlaying
            syncPlaybackMetrics()
            if (isPlaying) {
                startPositionPolling()
            } else {
                stopPositionPolling()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _isBuffering.value = playbackState == Player.STATE_BUFFERING
            syncPlaybackMetrics()
            if (playbackState == Player.STATE_ENDED) {
                exoPlayer.playWhenReady = false
                _isPlaying.value = false
                stopPositionPolling()
            }
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int
        ) {
            syncPlaybackMetrics()
        }

        override fun onPlayerError(error: PlaybackException) {
            _isBuffering.value = false
            _isPlaying.value = false
            _hasError.value = true
            stopPositionPolling()
        }
    }

    init {
        exoPlayer.addListener(listener)
    }

    override fun prepare(url: String, startPositionMs: Long) {
        if (isReleased || url.isBlank()) return
        stopPositionPolling()
        exoPlayer.playWhenReady = false
        _isPlaying.value = false
        _hasError.value = false
        val safeStart = startPositionMs.coerceAtLeast(0L)
        _currentPositionMs.value = safeStart
        _durationMs.value = 0L
        exoPlayer.setMediaItem(MediaItem.fromUri(url), safeStart)
        exoPlayer.prepare()
    }

    override fun play() {
        if (isReleased) return
        if (exoPlayer.playbackState == Player.STATE_IDLE && exoPlayer.currentMediaItem != null) {
            _hasError.value = false
            exoPlayer.prepare()
        }
        if (exoPlayer.playbackState == Player.STATE_ENDED) {
            exoPlayer.seekTo(0L)
        }
        exoPlayer.play()
    }

    override fun pause() {
        if (isReleased) return
        exoPlayer.pause()
        syncPlaybackMetrics()
    }

    override fun seekTo(positionMs: Long) {
        if (isReleased) return
        val maxDuration = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
        val target = positionMs.coerceIn(0L, maxDuration)
        exoPlayer.seekTo(target)
        _currentPositionMs.value = target
    }

    override fun release() {
        if (isReleased) return
        isReleased = true
        stopPositionPolling()
        exoPlayer.removeListener(listener)
        exoPlayer.release()
        scope.cancel()
    }

    private fun startPositionPolling() {
        if (positionPollingJob?.isActive == true) return
        positionPollingJob = scope.launch {
            while (isActive && !isReleased) {
                syncPlaybackMetrics()
                delay(250L)
            }
        }
    }

    private fun stopPositionPolling() {
        positionPollingJob?.cancel()
        positionPollingJob = null
    }

    private fun syncPlaybackMetrics() {
        if (isReleased) return
        _currentPositionMs.value = exoPlayer.currentPosition.coerceAtLeast(0L)
        val duration = exoPlayer.duration
        if (duration > 0L) {
            _durationMs.value = duration
        }
    }
}

/**
 * Superficie de video desacoplada que encapsula [PlayerView] dentro de [AndroidView].
 */
@OptIn(UnstableApi::class)
@Composable
fun LessonVideoSurface(
    player: LessonPlayer?,
    modifier: Modifier = Modifier
) {
    if (LocalInspectionMode.current || player !is ExoLessonPlayer) {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.course_player_preview_placeholder),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    AndroidView(
        factory = { context ->
            PlayerView(context).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                this.player = player.exoPlayer
            }
        },
        update = { playerView ->
            if (playerView.player !== player.exoPlayer) {
                playerView.player = player.exoPlayer
            }
        },
        onRelease = { playerView ->
            playerView.player = null
        },
        modifier = modifier
    )
}

package com.losindomables.liora.ui.courses

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.losindomables.liora.R
import com.losindomables.liora.domain.model.AppError
import com.losindomables.liora.ui.common.UiState
import com.losindomables.liora.ui.common.components.EmptyView
import com.losindomables.liora.ui.common.components.ErrorView
import com.losindomables.liora.ui.common.components.LoadingView
import com.losindomables.liora.ui.player.ExoLessonPlayer
import com.losindomables.liora.ui.player.LessonPlayer
import com.losindomables.liora.ui.player.LessonVideoSurface
import com.losindomables.liora.ui.theme.LioraTheme
import kotlinx.coroutines.launch

private const val SEEK_STEP_MS = 10_000L

@Composable
fun LessonPlayerScreen(
    viewModel: LessonPlayerViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val pdfComingSoonMsg = stringResource(R.string.course_player_pdf_coming_soon)

    var isFullscreen by rememberSaveable { mutableStateOf(false) }

    // Una sola instancia del reproductor por pantalla
    val player: LessonPlayer = remember(context) { ExoLessonPlayer(context) }

    val isPlaying by player.isPlaying.collectAsStateWithLifecycle()
    val currentPositionMs by player.currentPositionMs.collectAsStateWithLifecycle()
    val durationMs by player.durationMs.collectAsStateWithLifecycle()
    val isBuffering by player.isBuffering.collectAsStateWithLifecycle()
    val hasPlaybackError by player.hasError.collectAsStateWithLifecycle()

    // Libera el reproductor al salir y guarda posición por si ocurre rotación
    DisposableEffect(player) {
        onDispose {
            viewModel.savePlaybackPosition(player.currentPositionMs.value)
            player.release()
        }
    }

    // Pausa al ir a segundo plano sin reanudar automáticamente al volver
    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.savePlaybackPosition(player.currentPositionMs.value)
                player.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val selectedLesson = (uiState as? UiState.Success)?.data?.selectedLesson
    LaunchedEffect(selectedLesson?.id, selectedLesson?.videoUrl) {
        selectedLesson?.let { lesson ->
            if (lesson.videoUrl != null) {
                player.prepare(
                    url = lesson.videoUrl,
                    startPositionMs = viewModel.getSavedPositionMs()
                )
            }
        }
    }

    LessonPlayerScreenContent(
        uiState = uiState,
        isPlaying = isPlaying,
        currentPositionMs = currentPositionMs,
        durationMs = durationMs,
        isBuffering = isBuffering,
        hasPlaybackError = hasPlaybackError,
        isFullscreen = isFullscreen,
        snackbarHostState = snackbarHostState,
        onBack = {
            if (isFullscreen) isFullscreen = false else onBack()
        },
        onRetry = viewModel::retry,
        onRetryVideo = {
            selectedLesson?.let { lesson ->
                if (lesson.videoUrl != null) {
                    player.prepare(lesson.videoUrl, viewModel.getSavedPositionMs())
                }
            }
        },
        onLessonSelected = viewModel::onLessonSelected,
        onPlayPauseClick = {
            if (isPlaying) player.pause() else player.play()
        },
        onSeekTo = { position ->
            viewModel.savePlaybackPosition(position)
            player.seekTo(position)
        },
        onRewindClick = {
            val target = (currentPositionMs - SEEK_STEP_MS).coerceAtLeast(0L)
            viewModel.savePlaybackPosition(target)
            player.seekTo(target)
        },
        onForwardClick = {
            val maxDuration = durationMs.takeIf { it > 0L } ?: (currentPositionMs + SEEK_STEP_MS)
            val target = (currentPositionMs + SEEK_STEP_MS).coerceAtMost(maxDuration)
            viewModel.savePlaybackPosition(target)
            player.seekTo(target)
        },
        onToggleFullscreen = { isFullscreen = !isFullscreen },
        onDownloadPdfClick = {
            coroutineScope.launch {
                snackbarHostState.showSnackbar(pdfComingSoonMsg)
            }
        },
        onSendForumQuestion = viewModel::onSendForumQuestion,
        videoContent = { videoModifier ->
            LessonVideoSurface(player = player, modifier = videoModifier)
        },
        modifier = modifier
    )
}

@Composable
fun LessonPlayerScreenContent(
    uiState: UiState<LessonPlayerContentUi>,
    isPlaying: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    isBuffering: Boolean,
    isFullscreen: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onLessonSelected: (String) -> Unit,
    onPlayPauseClick: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onRewindClick: () -> Unit,
    onForwardClick: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onDownloadPdfClick: () -> Unit,
    onSendForumQuestion: (String) -> Unit,
    videoContent: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    hasPlaybackError: Boolean = false,
    onRetryVideo: () -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val content = (uiState as? UiState.Success)?.data
    val headerTitle = content?.courseTitle ?: stringResource(R.string.course_player_title)
    val progressPercent = content?.progressPercent ?: 0

    if (isFullscreen && content != null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim)
                .statusBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            VideoPlayerCard(
                isPlaying = isPlaying,
                currentPositionMs = currentPositionMs,
                durationMs = durationMs,
                isBuffering = isBuffering,
                hasPlaybackError = hasPlaybackError,
                hasNoVideoUrl = content.selectedLesson?.videoUrl == null,
                isFullscreen = true,
                onPlayPauseClick = onPlayPauseClick,
                onSeekTo = onSeekTo,
                onRewindClick = onRewindClick,
                onForwardClick = onForwardClick,
                onToggleFullscreen = onToggleFullscreen,
                onRetryVideo = onRetryVideo,
                videoContent = videoContent,
                modifier = Modifier.fillMaxWidth()
            )
        }
        return
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            CourseHeaderBar(
                title = headerTitle,
                progressPercent = progressPercent,
                showProgress = content != null,
                onBack = onBack
            )
        }
    ) { paddingValues ->
        when (uiState) {
            is UiState.Loading -> LoadingView(modifier = Modifier.padding(paddingValues))
            // Sin inscripción el contenido no se puede cargar y reintentar no cambia nada,
            // así que se explica la situación y se ofrece volver al catálogo.
            is UiState.Error -> if (uiState.error is AppError.Forbidden) {
                NoAccessView(
                    onBack = onBack,
                    modifier = Modifier.padding(paddingValues)
                )
            } else {
                ErrorView(
                    error = uiState.error,
                    onRetry = onRetry,
                    modifier = Modifier.padding(paddingValues)
                )
            }
            is UiState.Success -> {
                if (uiState.data.lessons.isEmpty()) {
                    EmptyView(
                        message = stringResource(R.string.course_player_empty_lessons),
                        modifier = Modifier.padding(paddingValues)
                    )
                } else {
                    val activeOrder = uiState.data.selectedLesson?.order ?: 1
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item(key = "video_player") {
                            VideoPlayerCard(
                                isPlaying = isPlaying,
                                currentPositionMs = currentPositionMs,
                                durationMs = durationMs,
                                isBuffering = isBuffering,
                                hasPlaybackError = hasPlaybackError,
                                hasNoVideoUrl = uiState.data.selectedLesson?.videoUrl == null,
                                isFullscreen = false,
                                onPlayPauseClick = onPlayPauseClick,
                                onSeekTo = onSeekTo,
                                onRewindClick = onRewindClick,
                                onForwardClick = onForwardClick,
                                onToggleFullscreen = onToggleFullscreen,
                                onRetryVideo = onRetryVideo,
                                videoContent = videoContent,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                            )
                        }

                        item(key = "pdf_button") {
                            DownloadGuidePdfButton(onClick = onDownloadPdfClick)
                        }

                        item(key = "lessons_header") {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.course_player_lessons_header),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        items(
                            items = uiState.data.lessons,
                            key = { it.id }
                        ) { lesson ->
                            val status = when {
                                lesson.id == uiState.data.selectedLesson?.id -> LessonVisualStatus.IN_PROGRESS
                                lesson.order < activeOrder -> LessonVisualStatus.COMPLETED
                                else -> LessonVisualStatus.NEXT
                            }
                            LessonPrototypeCard(
                                lesson = lesson,
                                status = status,
                                onClick = { onLessonSelected(lesson.id) }
                            )
                        }

                        item(key = "course_forum") {
                            Spacer(modifier = Modifier.height(4.dp))
                            CourseForumSection(
                                questions = uiState.data.forumQuestions,
                                totalQuestionsCount = uiState.data.totalForumQuestionsCount,
                                onSendQuestion = onSendForumQuestion
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoAccessView(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.course_not_enrolled),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onBack) {
            Text(stringResource(R.string.course_back_to_catalog))
        }
    }
}

@Composable
private fun CourseHeaderBar(
    title: String,
    progressPercent: Int,
    showProgress: Boolean,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.course_player_back),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp)
        )

        if (showProgress) {
            CourseProgressRing(progressPercent = progressPercent)
        } else {
            Spacer(modifier = Modifier.size(48.dp))
        }
    }
}

@Composable
private fun CourseProgressRing(
    progressPercent: Int,
    modifier: Modifier = Modifier
) {
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val progressColor = MaterialTheme.colorScheme.primary
    val safePercent = progressPercent.coerceIn(0, 100)

    Box(
        modifier = modifier
            .padding(end = 8.dp)
            .size(52.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 4.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth)
            )
            drawArc(
                color = progressColor,
                startAngle = -90f,
                sweepAngle = 360f * (safePercent / 100f),
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.course_player_progress_percent, safePercent),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.course_player_progress_label),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun VideoPlayerCard(
    isPlaying: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    isBuffering: Boolean,
    hasPlaybackError: Boolean,
    hasNoVideoUrl: Boolean,
    isFullscreen: Boolean,
    onPlayPauseClick: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onRewindClick: () -> Unit,
    onForwardClick: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onRetryVideo: () -> Unit,
    videoContent: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeDuration = durationMs.coerceAtLeast(0L)
    val clampedPosition = currentPositionMs.coerceIn(0L, safeDuration.coerceAtLeast(currentPositionMs))
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val sliderValue = if (isDragging) {
        dragFraction
    } else if (safeDuration > 0L) {
        (clampedPosition.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val displayedPositionMs = if (isDragging && safeDuration > 0L) {
        (dragFraction * safeDuration).toLong()
    } else {
        clampedPosition
    }

    val boxSizingModifier = if (isFullscreen) {
        Modifier.fillMaxSize()
    } else {
        Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
    }

    Box(
        modifier = modifier
            .then(boxSizingModifier)
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        videoContent(Modifier.fillMaxSize())

        if (hasNoVideoUrl) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.course_player_video_not_available),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else if (hasPlaybackError) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.course_player_video_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onRetryVideo,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(text = stringResource(R.string.retry))
                }
            }
        } else if (isBuffering) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.Center)
            )
        } else {
            Surface(
                onClick = onPlayPauseClick,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                contentColor = MaterialTheme.colorScheme.onSurface,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(58.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = stringResource(
                            if (isPlaying) R.string.course_player_pause else R.string.course_player_play
                        ),
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        }

        // Barra inferior superpuesta sobre el video
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.scrim.copy(alpha = 0f),
                            MaterialTheme.colorScheme.scrim.copy(alpha = 0.65f)
                        )
                    )
                )
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPlayPauseClick,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = stringResource(
                            if (isPlaying) R.string.course_player_pause else R.string.course_player_play
                        ),
                        tint = MaterialTheme.colorScheme.surface
                    )
                }
                IconButton(
                    onClick = onRewindClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Replay10,
                        contentDescription = stringResource(R.string.course_player_rewind),
                        tint = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onForwardClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Forward10,
                        contentDescription = stringResource(R.string.course_player_forward),
                        tint = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Slider(
                    value = sliderValue,
                    enabled = safeDuration > 0L,
                    onValueChange = { fraction ->
                        isDragging = true
                        dragFraction = fraction
                    },
                    onValueChangeFinished = {
                        isDragging = false
                        if (safeDuration > 0L) {
                            onSeekTo((dragFraction * safeDuration).toLong())
                        }
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.surface,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                )

                Text(
                    text = "${formatPlaybackTime(displayedPositionMs)}/${formatPlaybackTime(safeDuration)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.surface
                )

                IconButton(
                    onClick = onToggleFullscreen,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (isFullscreen) {
                            Icons.Default.FullscreenExit
                        } else {
                            Icons.Default.Fullscreen
                        },
                        contentDescription = stringResource(
                            if (isFullscreen) {
                                R.string.course_player_fullscreen_exit
                            } else {
                                R.string.course_player_fullscreen_enter
                            }
                        ),
                        tint = MaterialTheme.colorScheme.surface
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadGuidePdfButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .shadow(elevation = 3.dp, shape = RoundedCornerShape(14.dp), clip = false)
    ) {
        Icon(
            imageVector = Icons.Default.Description,
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.course_player_download_pdf),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private enum class LessonVisualStatus {
    COMPLETED,
    IN_PROGRESS,
    NEXT
}

@Composable
private fun LessonPrototypeCard(
    lesson: LessonUi,
    status: LessonVisualStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isActive = status == LessonVisualStatus.IN_PROGRESS
    val containerColor = if (isActive) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val contentColor = if (isActive) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val secondaryTextColor = if (isActive) {
        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val statusText = when (status) {
        LessonVisualStatus.COMPLETED -> stringResource(R.string.course_player_status_completed)
        LessonVisualStatus.IN_PROGRESS -> stringResource(R.string.course_player_status_playing)
        LessonVisualStatus.NEXT -> stringResource(R.string.course_player_status_next)
    }
    val subtitleText = if (lesson.durationLabel.isNotBlank()) {
        "$statusText • ${lesson.durationLabel}"
    } else {
        statusText
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        border = if (isActive) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (isActive) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (status) {
                        LessonVisualStatus.COMPLETED -> Icons.Default.Check
                        LessonVisualStatus.IN_PROGRESS -> Icons.Default.PlayArrow
                        LessonVisualStatus.NEXT -> Icons.Default.Lock
                    },
                    contentDescription = null,
                    tint = if (isActive) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        R.string.course_player_lesson_title_format,
                        lesson.order,
                        lesson.title
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isActive) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Text(
                        text = stringResource(R.string.course_player_badge_in_progress),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CourseForumSection(
    questions: List<CourseQuestionUi>,
    totalQuestionsCount: Int,
    onSendQuestion: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var draftQuestion by rememberSaveable { mutableStateOf("") }
    var showAllQuestions by rememberSaveable { mutableStateOf(false) }

    val visibleQuestions = if (showAllQuestions) questions else questions.take(1)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.course_forum_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.course_forum_see_all, totalQuestionsCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    modifier = Modifier.clickable { showAllQuestions = !showAllQuestions }
                )
            }

            visibleQuestions.forEach { question ->
                ForumQuestionCard(question = question)
            }

            // Campo de entrada de nueva pregunta
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (draftQuestion.isEmpty()) {
                            Text(
                                text = stringResource(R.string.course_forum_input_placeholder),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = draftQuestion,
                            onValueChange = { draftQuestion = it },
                            textStyle = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    IconButton(
                        onClick = {
                            if (draftQuestion.isNotBlank()) {
                                onSendQuestion(draftQuestion)
                                draftQuestion = ""
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.course_forum_send),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ForumQuestionCard(
    question: CourseQuestionUi,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = question.authorHandle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "• ${question.timeAgo}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = question.question,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 44.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Reply,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.course_forum_reply),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(
                        R.string.course_forum_tutor_replies,
                        question.tutorRepliesCount
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun formatPlaybackTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%02d:%02d".format(minutes, seconds)
}

private val previewPlayerContent = LessonPlayerContentUi(
    courseTitle = "Curso de costura:\npatrones básicos",
    selectedLessonId = "c1-l2",
    lessons = listOf(
        LessonUi(
            id = "c1-l1",
            title = "Herramientas y Materiales",
            description = "Reglas curvas, papel trazo y alfileres.",
            videoUrl = null,
            order = 1,
            durationLabel = "12 min"
        ),
        LessonUi(
            id = "c1-l2",
            title = "Corte y Confección",
            description = "Cómo medir contorno de busto, cintura y cadera.",
            videoUrl = null,
            order = 2,
            durationLabel = "24 min"
        ),
        LessonUi(
            id = "c1-l3",
            title = "Ensamblaje y Costura recta",
            description = "Acabados limpios en máquina.",
            videoUrl = null,
            order = 3,
            durationLabel = "30 min"
        )
    )
)

@Preview(showBackground = true, name = "Lesson Player Prototype Light")
@Composable
private fun LessonPlayerLightPreview() {
    LioraTheme(darkTheme = false) {
        LessonPlayerScreenContent(
            uiState = UiState.Success(previewPlayerContent),
            isPlaying = false,
            currentPositionMs = 45_000L,
            durationMs = 180_000L,
            isBuffering = false,
            isFullscreen = false,
            onBack = {},
            onRetry = {},
            onLessonSelected = {},
            onPlayPauseClick = {},
            onSeekTo = {},
            onRewindClick = {},
            onForwardClick = {},
            onToggleFullscreen = {},
            onDownloadPdfClick = {},
            onSendForumQuestion = {},
            videoContent = { mod -> LessonVideoSurface(player = null, modifier = mod) }
        )
    }
}

@Preview(showBackground = true, name = "Lesson Player Prototype Dark")
@Composable
private fun LessonPlayerDarkPreview() {
    LioraTheme(darkTheme = true) {
        LessonPlayerScreenContent(
            uiState = UiState.Success(previewPlayerContent),
            isPlaying = true,
            currentPositionMs = 45_000L,
            durationMs = 180_000L,
            isBuffering = false,
            isFullscreen = false,
            onBack = {},
            onRetry = {},
            onLessonSelected = {},
            onPlayPauseClick = {},
            onSeekTo = {},
            onRewindClick = {},
            onForwardClick = {},
            onToggleFullscreen = {},
            onDownloadPdfClick = {},
            onSendForumQuestion = {},
            videoContent = { mod -> LessonVideoSurface(player = null, modifier = mod) }
        )
    }
}

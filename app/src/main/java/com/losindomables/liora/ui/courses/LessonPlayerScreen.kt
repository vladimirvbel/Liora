package com.losindomables.liora.ui.courses

import android.content.res.Configuration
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.losindomables.liora.R
import com.losindomables.liora.ui.common.UiState
import com.losindomables.liora.ui.common.components.EmptyView
import com.losindomables.liora.ui.common.components.ErrorView
import com.losindomables.liora.ui.common.components.LoadingView
import com.losindomables.liora.ui.player.ExoLessonPlayer
import com.losindomables.liora.ui.player.LessonPlayer
import com.losindomables.liora.ui.player.LessonVideoSurface
import com.losindomables.liora.ui.theme.LioraTheme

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

    // Una sola instancia del reproductor por pantalla
    val player: LessonPlayer = remember(context) { ExoLessonPlayer(context) }

    val isPlaying by player.isPlaying.collectAsStateWithLifecycle()
    val currentPositionMs by player.currentPositionMs.collectAsStateWithLifecycle()
    val durationMs by player.durationMs.collectAsStateWithLifecycle()
    val isBuffering by player.isBuffering.collectAsStateWithLifecycle()

    // Libera el reproductor al salir de la pantalla y guarda posición por si ocurre rotación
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
            player.prepare(
                url = lesson.videoUrl,
                startPositionMs = viewModel.getSavedPositionMs()
            )
        }
    }

    LessonPlayerScreenContent(
        uiState = uiState,
        isPlaying = isPlaying,
        currentPositionMs = currentPositionMs,
        durationMs = durationMs,
        isBuffering = isBuffering,
        onBack = onBack,
        onRetry = viewModel::retry,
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
        videoContent = { videoModifier ->
            LessonVideoSurface(player = player, modifier = videoModifier)
        },
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonPlayerScreenContent(
    uiState: UiState<LessonPlayerContentUi>,
    isPlaying: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    isBuffering: Boolean,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onLessonSelected: (String) -> Unit,
    onPlayPauseClick: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onRewindClick: () -> Unit,
    onForwardClick: () -> Unit,
    videoContent: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier
) {
    val topBarTitle = (uiState as? UiState.Success)?.data?.courseTitle
        ?: stringResource(R.string.course_player_title)

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = topBarTitle,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.course_player_back)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { paddingValues ->
        when (uiState) {
            is UiState.Loading -> LoadingView(modifier = Modifier.padding(paddingValues))
            is UiState.Error -> ErrorView(
                error = uiState.error,
                onRetry = onRetry,
                modifier = Modifier.padding(paddingValues)
            )
            is UiState.Success -> {
                val content = uiState.data
                if (content.lessons.isEmpty()) {
                    EmptyView(
                        message = stringResource(R.string.course_player_empty_lessons),
                        modifier = Modifier.padding(paddingValues)
                    )
                } else {
                    val isLandscape =
                        LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

                    if (isLandscape) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(paddingValues),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            item(key = "player_header") {
                                VideoPlayerSection(
                                    selectedLesson = content.selectedLesson,
                                    isPlaying = isPlaying,
                                    currentPositionMs = currentPositionMs,
                                    durationMs = durationMs,
                                    isBuffering = isBuffering,
                                    onPlayPauseClick = onPlayPauseClick,
                                    onSeekTo = onSeekTo,
                                    onRewindClick = onRewindClick,
                                    onForwardClick = onForwardClick,
                                    videoContent = videoContent
                                )
                            }
                            lessonListSection(
                                lessons = content.lessons,
                                selectedLessonId = content.selectedLesson?.id,
                                onLessonSelected = onLessonSelected
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(paddingValues)
                        ) {
                            VideoPlayerSection(
                                selectedLesson = content.selectedLesson,
                                isPlaying = isPlaying,
                                currentPositionMs = currentPositionMs,
                                durationMs = durationMs,
                                isBuffering = isBuffering,
                                onPlayPauseClick = onPlayPauseClick,
                                onSeekTo = onSeekTo,
                                onRewindClick = onRewindClick,
                                onForwardClick = onForwardClick,
                                videoContent = videoContent
                            )
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentPadding = PaddingValues(bottom = 16.dp)
                            ) {
                                lessonListSection(
                                    lessons = content.lessons,
                                    selectedLessonId = content.selectedLesson?.id,
                                    onLessonSelected = onLessonSelected
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoPlayerSection(
    selectedLesson: LessonUi?,
    isPlaying: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    isBuffering: Boolean,
    onPlayPauseClick: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onRewindClick: () -> Unit,
    onForwardClick: () -> Unit,
    videoContent: @Composable (Modifier) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            videoContent(Modifier.fillMaxSize())
            if (isBuffering) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                selectedLesson?.let { lesson ->
                    Text(
                        text = lesson.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                PlaybackProgressBar(
                    currentPositionMs = currentPositionMs,
                    durationMs = durationMs,
                    onSeekTo = onSeekTo
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onRewindClick) {
                        Icon(
                            imageVector = Icons.Default.Replay10,
                            contentDescription = stringResource(R.string.course_player_rewind)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    FilledIconButton(
                        onClick = onPlayPauseClick,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = stringResource(
                                if (isPlaying) R.string.course_player_pause else R.string.course_player_play
                            )
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    IconButton(onClick = onForwardClick) {
                        Icon(
                            imageVector = Icons.Default.Forward10,
                            contentDescription = stringResource(R.string.course_player_forward)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaybackProgressBar(
    currentPositionMs: Long,
    durationMs: Long,
    onSeekTo: (Long) -> Unit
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

    Column(modifier = Modifier.fillMaxWidth()) {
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
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatPlaybackTime(displayedPositionMs),
                style = MaterialTheme.typography.labelSmall
            )
            Text(
                text = formatPlaybackTime(safeDuration),
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

private fun LazyListScope.lessonListSection(
    lessons: List<LessonUi>,
    selectedLessonId: String?,
    onLessonSelected: (String) -> Unit
) {
    item(key = "lessons_header") {
        Text(
            text = stringResource(R.string.course_player_lessons_header),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
    items(
        items = lessons,
        key = { it.id }
    ) { lesson ->
        LessonListItem(
            lesson = lesson,
            isSelected = lesson.id == selectedLessonId,
            onClick = { onLessonSelected(lesson.id) },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun LessonListItem(
    lesson: LessonUi,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.PlayCircleOutline,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.course_player_lesson_number, lesson.order),
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor
                )
                Text(
                    text = lesson.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = contentColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (lesson.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = lesson.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.8f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (lesson.durationLabel.isNotBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isSelected) {
                        stringResource(R.string.course_player_now_playing)
                    } else {
                        lesson.durationLabel
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = contentColor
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
    courseTitle = "Patronaje y Corte desde Cero",
    selectedLessonId = "c1-l1",
    lessons = listOf(
        LessonUi(
            id = "c1-l1",
            title = "Herramientas esenciales de patronaje",
            description = "Reglas curvas, papel trazo y alfileres.",
            videoUrl = "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny_320x180.mp4",
            order = 1,
            durationLabel = "09:56"
        ),
        LessonUi(
            id = "c1-l2",
            title = "Toma de medidas corporales",
            description = "Cómo medir contorno de busto, cintura y cadera.",
            videoUrl = "https://storage.googleapis.com/exoplayer-test-media-0/BigBuckBunny_320x180.mp4",
            order = 2,
            durationLabel = "09:56"
        )
    )
)

@Preview(showBackground = true, name = "Lesson Player Light")
@Composable
private fun LessonPlayerLightPreview() {
    LioraTheme(darkTheme = false) {
        LessonPlayerScreenContent(
            uiState = UiState.Success(previewPlayerContent),
            isPlaying = false,
            currentPositionMs = 45_000L,
            durationMs = 180_000L,
            isBuffering = false,
            onBack = {},
            onRetry = {},
            onLessonSelected = {},
            onPlayPauseClick = {},
            onSeekTo = {},
            onRewindClick = {},
            onForwardClick = {},
            videoContent = { mod -> LessonVideoSurface(player = null, modifier = mod) }
        )
    }
}

@Preview(showBackground = true, name = "Lesson Player Dark")
@Composable
private fun LessonPlayerDarkPreview() {
    LioraTheme(darkTheme = true) {
        LessonPlayerScreenContent(
            uiState = UiState.Success(previewPlayerContent),
            isPlaying = true,
            currentPositionMs = 45_000L,
            durationMs = 180_000L,
            isBuffering = false,
            onBack = {},
            onRetry = {},
            onLessonSelected = {},
            onPlayPauseClick = {},
            onSeekTo = {},
            onRewindClick = {},
            onForwardClick = {},
            videoContent = { mod -> LessonVideoSurface(player = null, modifier = mod) }
        )
    }
}

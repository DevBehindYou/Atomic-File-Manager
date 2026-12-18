package com.devbehindyou.atomicfilemanager.ui.components.preview

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.ui.PlayerView
import com.devbehindyou.atomicfilemanager.AppContainer
import com.devbehindyou.atomicfilemanager.R
import com.devbehindyou.atomicfilemanager.core.designsystem.Atomic
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicButton
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicIconButton
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicIconButtonVariant
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicLoading
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicText
import com.devbehindyou.atomicfilemanager.core.designsystem.atoms.AtomicTextRole
import com.devbehindyou.atomicfilemanager.core.designsystem.foundation.AtomicShape
import com.devbehindyou.atomicfilemanager.core.designsystem.foundation.AtomicSpacing
import com.devbehindyou.atomicfilemanager.core.designsystem.icons.AtomicIcons
import com.devbehindyou.atomicfilemanager.data.preview.MediaMetadata
import com.devbehindyou.atomicfilemanager.data.preview.MediaPreviewHelper
import com.devbehindyou.atomicfilemanager.data.preview.PreparedMedia
import com.devbehindyou.atomicfilemanager.data.repository.VideoResumePreferences
import com.devbehindyou.atomicfilemanager.domain.model.FileError
import com.devbehindyou.atomicfilemanager.domain.model.FileNode
import com.devbehindyou.atomicfilemanager.domain.model.FileResult
import com.devbehindyou.atomicfilemanager.domain.repository.VideoResumeMemory
import com.devbehindyou.atomicfilemanager.domain.repository.VideoResumeState
import com.devbehindyou.atomicfilemanager.domain.repository.VideoRevision
import com.devbehindyou.atomicfilemanager.ui.util.FileUtils
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay

@Composable
fun VideoPreviewContent(
    node: FileNode,
    container: AppContainer,
    modifier: Modifier = Modifier,
    resumeMemory: VideoResumeMemory = rememberVideoResumeMemory(),
    onExpandedChange: (Boolean) -> Unit = {},
) {
    val helper = container.mediaPreviewHelper
    // A known source revision owns its prepared URI, player, failure, retry attempts and resume point.
    key(node.id, node.modifiedAt, node.size, helper, resumeMemory) {
        val revision = remember { VideoRevision.of(node) }
        var attempt by remember { mutableIntStateOf(0) }
        key(attempt) {
            VideoPreparationAttempt(
                node,
                revision,
                helper,
                resumeMemory,
                modifier,
                onExpandedChange,
                onRetry = { attempt++ },
            )
        }
    }
}

@Composable
private fun rememberVideoResumeMemory(): VideoResumeMemory {
    val application = LocalContext.current.applicationContext
    return remember(application) { VideoResumePreferences.shared(application) }
}

/** A prepared source and the resume point read for its exact revision before the player exists. */
private class PreparedVideo(
    val media: PreparedMedia,
    val saved: VideoResumeState?,
)

@Composable
private fun VideoPreparationAttempt(
    node: FileNode,
    revision: VideoRevision?,
    helper: MediaPreviewHelper,
    resumeMemory: VideoResumeMemory,
    modifier: Modifier,
    onExpandedChange: (Boolean) -> Unit,
    onRetry: () -> Unit,
) {
    var prepared by remember { mutableStateOf<PreparedVideo?>(null) }
    var failure by remember { mutableStateOf<FileError?>(null) }
    LaunchedEffect(Unit) {
        val saved = revision?.let { resumeMemory.read(it) }
        when (
            val result =
                helper.withMedia<Unit>(node.id, node.name) { media ->
                    prepared = PreparedVideo(media, saved)
                    awaitCancellation()
                }
        ) {
            is FileResult.Success -> Unit
            is FileResult.Failure -> failure = result.error
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        when {
            failure != null -> VideoPreparationFailure(failure!!, onRetry)
            prepared != null ->
                VideoPlayerView(prepared!!, revision?.let { it to resumeMemory }, onExpandedChange = onExpandedChange)
            else ->
                AtomicLoading(
                    stringResource(R.string.video_preview_preparing),
                    Modifier
                        .padding(AtomicSpacing.s16)
                        .background(Atomic.colors.surfaceCard, AtomicShape.sm)
                        .padding(AtomicSpacing.s16),
                )
        }
    }
}

@Composable
private fun VideoPreparationFailure(
    error: FileError,
    onRetry: () -> Unit,
) {
    Column(
        Modifier
            .padding(AtomicSpacing.s16)
            .background(Atomic.colors.surfaceCard, AtomicShape.sm)
            .padding(AtomicSpacing.s16),
        verticalArrangement = Arrangement.spacedBy(AtomicSpacing.s16),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AtomicText(stringResource(R.string.video_prepare_failed), AtomicTextRole.BodySecondary)
        if (error.recoverable) AtomicButton(stringResource(R.string.action_retry), onClick = onRetry)
    }
}

@Composable
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
private fun VideoPlayerView(
    prepared: PreparedVideo,
    resume: Pair<VideoRevision, VideoResumeMemory>?,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val media = prepared.media
    val session =
        remember(media.playbackUri) {
            resume?.let { (revision, memory) ->
                VideoResumeSession(
                    revision,
                    memory,
                    prepared.saved,
                    media.metadata.durationMs,
                    SystemClock::elapsedRealtime,
                )
            }
        }
    val start = session?.start
    val player = rememberPreviewPlayer(media.playbackUri, playWhenReady = start?.playWhenReady ?: true, onRelease = {})
    // Restore once for each player before the recorder below starts listening.
    DisposableEffect(player) {
        start?.let {
            player.seekTo(it.positionMs)
            player.setPlaybackSpeed(it.speed)
        }
        onDispose {}
    }
    if (session != null) RecordVideoResume(player, session)

    var expanded by rememberSaveable { mutableStateOf(false) }
    val reportExpansion by rememberUpdatedState(onExpandedChange)
    LaunchedEffect(expanded) { reportExpansion(expanded) }
    DisposableEffect(Unit) { onDispose { reportExpansion(false) } }
    BackHandler(enabled = expanded) { expanded = false }

    BoxWithConstraints(modifier.fillMaxSize().testTag("video_player_viewport")) {
        val scrollable = !expanded && maxHeight < 400.dp
        val scroll = rememberScrollState()
        Column(
            modifier = if (scrollable) Modifier.fillMaxSize().verticalScroll(scroll) else Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val stage = if (scrollable) Modifier.height(176.dp) else Modifier.weight(1f)
            VideoStage(player, media.metadata, stage.fillMaxWidth(), nativeControls = expanded)
            if (!expanded) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = AtomicSpacing.s12, vertical = AtomicSpacing.s8),
                    verticalArrangement = Arrangement.spacedBy(AtomicSpacing.s4),
                ) {
                    VideoTransport(player, onExpand = { expanded = true })
                    VideoMetadataLabel(media.metadata.width, media.metadata.height, media.metadata.durationMs)
                }
            }
        }
        if (expanded) {
            AtomicIconButton(
                AtomicIcons.Close,
                stringResource(R.string.video_collapse),
                onClick = { expanded = false },
                variant = AtomicIconButtonVariant.Back,
                modifier = Modifier.align(Alignment.TopEnd).padding(AtomicSpacing.s8).testTag("video_collapse"),
            )
        }
    }
}

private const val DEFAULT_VIDEO_STAGE_RATIO = 16f / 9f

@Composable
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
private fun VideoStage(
    player: Player,
    metadata: MediaMetadata,
    modifier: Modifier,
    nativeControls: Boolean,
) {
    var size by remember(player) { mutableStateOf(player.videoSize) }
    DisposableEffect(player) {
        val listener =
            object : Player.Listener {
                override fun onVideoSizeChanged(videoSize: VideoSize) {
                    size = videoSize
                }
            }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    val ratio =
        when {
            size.width > 0 && size.height > 0 -> size.width.toFloat() / size.height * size.pixelWidthHeightRatio
            metadata.width > 0 && metadata.height > 0 -> metadata.width.toFloat() / metadata.height
            else -> DEFAULT_VIDEO_STAGE_RATIO
        }
    Box(modifier, contentAlignment = if (nativeControls) Alignment.Center else Alignment.BottomCenter) {
        Box(
            Modifier.then(if (nativeControls) Modifier else Modifier.widthIn(max = 960.dp))
                .aspectRatio(ratio.takeIf { it.isFinite() && it > 0f } ?: DEFAULT_VIDEO_STAGE_RATIO)
                .background(Color.Black)
                .testTag("video_stage"),
            contentAlignment = Alignment.Center,
        ) {
            AndroidView(
                factory = { context ->
                    PlayerView(context).apply {
                        this.player = player
                        useController = nativeControls
                        setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    }
                },
                update = { view ->
                    view.player = player
                    view.useController = nativeControls
                },
                onRelease = { it.player = null },
                modifier = Modifier.fillMaxSize(),
            )
            PlaybackFailure(player)
        }
    }
}

/** Feeds pause/speed/end changes, STOP, coarse progress and disposal into [session]. */
@Composable
private fun RecordVideoResume(
    player: Player,
    session: VideoResumeSession,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(player, session, lifecycleOwner) {
        val listener =
            object : Player.Listener {
                override fun onPlayWhenReadyChanged(
                    playWhenReady: Boolean,
                    reason: Int,
                ) = session.checkpoint(player.resumeSnapshot())

                override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) =
                    session.checkpoint(player.resumeSnapshot())

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) session.checkpoint(player.resumeSnapshot())
                }
            }
        // STOP precedes any process death, so a background kill still restores the last position.
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP) session.checkpoint(player.resumeSnapshot())
            }
        player.addListener(listener)
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            player.removeListener(listener)
        }
    }
    // Registered after the player, so it is disposed before the player is released.
    DisposableEffect(player, session) {
        onDispose { session.close(player.resumeSnapshot()) }
    }
    LaunchedEffect(player, session) {
        while (true) {
            delay(VideoResumeSession.PROGRESS_INTERVAL_MS)
            if (player.isPlaying) session.progress(player.resumeSnapshot())
        }
    }
}

private fun Player.resumeSnapshot() =
    VideoPlaybackSnapshot(currentPosition, playWhenReady, playbackParameters.speed, playbackState == Player.STATE_ENDED)

@Composable
private fun VideoMetadataLabel(
    width: Int,
    height: Int,
    durationMs: Long,
) {
    val parts =
        listOfNotNull(
            if (width > 0 && height > 0) "$width×$height" else null,
            if (durationMs > 0) FileUtils.formatDuration(durationMs) else null,
        )
    if (parts.isNotEmpty()) {
        AtomicText(
            parts.joinToString(" · "),
            AtomicTextRole.MonoMeta,
            modifier = Modifier.fillMaxWidth().testTag("video_metadata"),
            textAlign = TextAlign.Center,
        )
    }
}

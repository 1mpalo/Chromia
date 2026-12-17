package com.impalo.features.editor.playback

import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.os.Handler
import androidx.annotation.OptIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.Log
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import com.impalo.media.grading.GradingSettings
import com.impalo.media.gl.GradingSettingsHolder
import com.impalo.media.gl.IdentityGlEffect
import com.impalo.media.VideoMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.VideoFrameProcessor
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.video.MediaCodecVideoRenderer
import androidx.media3.exoplayer.video.PlaybackVideoGraphWrapper
import androidx.media3.exoplayer.video.VideoFrameReleaseControl
import androidx.media3.exoplayer.video.VideoRendererEventListener
import kotlinx.coroutines.channels.Channel

@OptIn(UnstableApi::class)
@Composable
fun rememberChromiaPlayer(
    uri: Uri,
    gradingSettings: GradingSettings,
    previewSplit: Float = -1.0f,
    onVideoMetadataLoaded: (VideoMetadata) -> Unit
) : ExoPlayer {

    val settingsHolder = remember {
        GradingSettingsHolder()
    }

    val sdrEffect = remember(settingsHolder) {
        IdentityGlEffect(settingsHolder)
    }

    val samsungLogEffect = remember(settingsHolder) {
        IdentityGlEffect(settingsHolder, samsungLog = true)
    }

    val currentOnVideoMetadataLoaded by rememberUpdatedState(
        onVideoMetadataLoaded
    )

    val applicationContext = LocalContext.current.applicationContext
    val player = remember(applicationContext) {
        ExoPlayer.Builder(applicationContext)
            .setRenderersFactory(PreviewRenderersFactory(applicationContext))
            .build()
            .also { exoPlayer ->
            exoPlayer.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState != Player.STATE_READY) return

                    val format = exoPlayer.videoFormat ?: return
                    val metadata = format.toVideoMetadata()

                    val effect = if (metadata.supportsSamsungLogV1()) {
                        samsungLogEffect
                    } else {
                        sdrEffect
                    }

                    exoPlayer.setVideoEffects(listOf(effect))
                    currentOnVideoMetadataLoaded(metadata)
                }

                override fun onPlayerError(error: PlaybackException) {
                    Log.e("ChromiaPlayback", error.errorCodeName, error)
                }
            })
        }
    }

    val redrawRequests = remember(player) {
        Channel<Unit>(Channel.CONFLATED)
    }

    SideEffect {
        val settingsChanged = settingsHolder.snapshot() != gradingSettings
        val splitChanged = settingsHolder.previewSplit() != previewSplit

        if (settingsChanged || splitChanged) {
            settingsHolder.update(gradingSettings)
            settingsHolder.updatePreviewSplit(previewSplit)
            redrawRequests.trySend(Unit)
        }
    }

    DisposableEffect(player) {
        val surfaceListener = object : Player.Listener {
            override fun onSurfaceSizeChanged(width: Int, height: Int) {
                if (width > 0 && height > 0) {
                    redrawRequests.trySend(Unit)
                }
            }
        }

        player.addListener(surfaceListener)

        onDispose {
            player.removeListener(surfaceListener)
            redrawRequests.cancel()
            player.release()
        }
    }

    LaunchedEffect(player) {
        while (redrawRequests.receiveCatching().isSuccess) {
            withFrameNanos { }

            val canRedraw = when (player.playbackState) {
                Player.STATE_READY -> !player.playWhenReady
                Player.STATE_ENDED -> true
                else -> false
            }

            if (canRedraw) {
                player.setVideoEffects(VideoFrameProcessor.REDRAW)
            }
        }
    }

    var resumeAfterForeground by remember {
        mutableStateOf(true)
    }

    LaunchedEffect(player, uri) {
        if(uri == Uri.EMPTY) {
            player.clearMediaItems()
            return@LaunchedEffect
        }

        player.setMediaItem(MediaItem.fromUri(uri))
        player.setVideoEffects(listOf(sdrEffect))
        player.prepare()
    }

    LifecycleResumeEffect(player) {
        if (
            uri != Uri.EMPTY &&
            resumeAfterForeground
        ) {
            player.play()
        }

        onPauseOrDispose {
            resumeAfterForeground = player.playWhenReady
            player.pause()
        }
    }

    return player
}

@OptIn(UnstableApi::class)
private class PreviewRenderersFactory(context: Context) : DefaultRenderersFactory(context) {

    override fun buildVideoRenderers(
        context: Context,
        extensionRendererMode: Int,
        mediaCodecSelector: MediaCodecSelector,
        enableDecoderFallback: Boolean,
        eventHandler: Handler,
        eventListener: VideoRendererEventListener,
        allowedVideoJoiningTimeMs: Long,
        out: ArrayList<Renderer>,
    ) {
        val builder = MediaCodecVideoRenderer.Builder(context)
            .setCodecAdapterFactory(getCodecAdapterFactory())
            .setMediaCodecSelector(mediaCodecSelector)
            .setEnableDecoderFallback(enableDecoderFallback)
            .setAllowedJoiningTimeMs(allowedVideoJoiningTimeMs)
            .setEventHandler(eventHandler)
            .setEventListener(eventListener)
            .setMaxDroppedFramesToNotify(MAX_DROPPED_VIDEO_FRAME_COUNT_TO_NOTIFY)

        out.add(PreviewVideoRenderer(builder))
    }
}

@SuppressLint("RestrictedApi")
@OptIn(UnstableApi::class)
private class PreviewVideoRenderer(builder: MediaCodecVideoRenderer.Builder) : MediaCodecVideoRenderer(builder) {

    @OptIn(ExperimentalApi::class)
    override fun createPlaybackVideoGraphWrapper(
        context: Context,
        videoFrameReleaseControl: VideoFrameReleaseControl,
    ): PlaybackVideoGraphWrapper =
        PlaybackVideoGraphWrapper.Builder(context, videoFrameReleaseControl)
            .setEnablePlaylistMode(true)
            .setEnableReplayableCache(true)
            .experimentalSetLateThresholdToDropInputUs(
                DEFAULT_LATE_THRESHOLD_TO_DROP_DECODER_INPUT_US,
            )
            .setClock(getClock())
            .build()
}

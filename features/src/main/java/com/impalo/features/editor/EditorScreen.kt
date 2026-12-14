package com.impalo.features.editor

import android.net.Uri
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.compose.modifiers.resizeWithContentScale
import androidx.media3.ui.compose.state.rememberPresentationState
import com.impalo.features.editor.controls.CompareDivider
import com.impalo.features.editor.playback.ChromiaVideoPlayer
import com.impalo.features.editor.controls.EditingPanel
import com.impalo.features.editor.controls.EditorTopBar
import com.impalo.features.editor.controls.ExportOverlay
import com.impalo.features.editor.model.ExportState
import com.impalo.features.editor.playback.PlaybackControls
import com.impalo.features.editor.model.SettingsState
import com.impalo.features.editor.model.UiEffect
import com.impalo.features.editor.playback.rememberChromiaPlayer
import com.impalo.features.editor.playback.toVideoInfoLine
import com.impalo.features.projects.SavedProject
import com.impalo.media.VideoExporter
import com.impalo.media.VideoMetadata
import kotlinx.coroutines.flow.Flow

@OptIn(UnstableApi::class)
@Composable
fun EditorScreen(
    uri: Uri,
    onEvent: (EditorEvents) -> Unit,
    settings: SettingsState,
    videoMetadata: VideoMetadata?,
    effectFlow: Flow<UiEffect>,
    exportState: ExportState,
    projectId: String
) {
    var isFullscreen by remember { mutableStateOf(false) }
    var splitPosition by remember { mutableFloatStateOf(0.5f) }

    val player = rememberChromiaPlayer(
        uri = uri,
        gradingSettings = settings,
        previewSplit = if(isFullscreen) splitPosition else -1.0f,
        onVideoMetadataLoaded = { metadata ->
            onEvent(EditorEvents.OnVideoMetadataLoaded(metadata, uri))
        }
    )

    val presentationState = rememberPresentationState(
        player = player,
        keepContentOnReset = true,
    )
    val videoSizeDp = presentationState.videoSizeDp

    val videoRatio = videoSizeDp?.let { it.width / it.height }
        ?: player.videoFormat?.let { format ->
            if (format.width <= 0 || format.height <= 0) return@let null

            val ratio = format.width.toFloat() *
                    format.pixelWidthHeightRatio / format.height

            if (format.rotationDegrees % 180 == 0) ratio else 1f / ratio
        }

    val context = LocalContext.current
    val videoExporter = VideoExporter(context)

    LaunchedEffect(player, exportState is ExportState.Exporting) {
        if(exportState is ExportState.Exporting) player.pause()
    }

    val contentResolver = context.contentResolver
    val extension = contentResolver.getType(uri)?.let { mimeType ->
        MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
    }
    val info = videoMetadata?.toVideoInfoLine(extension)

    LaunchedEffect(effectFlow) {
        effectFlow.collect { effect ->
            when (effect) {
                is UiEffect.ShowToast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }
                else -> {}
            }
        }
    }

    BackHandler(isFullscreen) {
        isFullscreen = !isFullscreen
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .weight(0.66f)
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.TopCenter,
            ) {

                ChromiaVideoPlayer(
                    player = player,
                    modifier = Modifier
                        .fillMaxSize()
                        .align(Alignment.BottomCenter),
                )

                if (isFullscreen && videoRatio != null) {
                    CompareDivider(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .aspectRatio(videoRatio),
                        splitPosition = splitPosition,
                        onSplitDelta = { delta ->
                            splitPosition = (splitPosition + delta).coerceIn(0f, 1f)
                        },
                    )
                }

                if(!isFullscreen) {
                    EditorTopBar(
                        info = info,
                        onAutoGradeClicked = {/* TODO Добавить */ },
                        onExportClicked = {
                            onEvent(EditorEvents.OnExportClicked(uri, videoExporter))
                        },
                    )
                }

                PlaybackControls(
                    player = player,
                    isFullscreen = isFullscreen,
                    onFullscreenClicked = { isFullscreen = !isFullscreen }
                )
            }

            if(!isFullscreen) {
                VerticalDivider(
                    color = MaterialTheme.colorScheme.inversePrimary,
                    thickness = 1.dp
                )

                EditingPanel(
                    modifier = Modifier.weight(0.34f),
                    onSliderValueChange = { tool, newValue ->
                        onEvent(EditorEvents.OnSliderValueChange(tool, newValue))
                    },
                    onCurvePointMoved = { channel, index, point ->
                        onEvent(EditorEvents.OnCurveValueChange(channel, index, point))
                    },
                    settings = settings,
                    onDragEnd = { onEvent(EditorEvents.OnSliderValueChangeFinished) },
                    onCurveDragEnd = { onEvent(EditorEvents.OnCurveValueChangeFinished) },
                    onLutSelected = { onEvent(EditorEvents.OnLutSelected(it)) },
                    projectId = projectId,
                    uri = uri
                )


            }
        }

        if(exportState is ExportState.Exporting) {
            ExportOverlay(
                exportState = exportState
            )
        }
    }
}
package com.impalo.features.editor.panel.lut

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.impalo.features.editor.EditorEvents
import com.impalo.features.editor.model.Category
import com.impalo.features.editor.model.ControlSpec
import com.impalo.features.editor.model.Tool
import com.impalo.features.editor.panel.slider.SliderRow
import com.impalo.features.projects.loadProjectThumbnail
import com.impalo.media.lut.BuiltInLut
import com.impalo.media.grading.GradingSettings

private val lutOptions = Tool.entries
    .filter { it.category == Category.LUT }
    .mapNotNull { tool ->
        val spec = tool.control as? ControlSpec.LutPicker
            ?: return@mapNotNull null

        tool to spec
    }

@Composable
fun LutPanel(
    modifier: Modifier = Modifier,
    settings: GradingSettings,
    projectId: String,
    uri: Uri,
    onEvent: (EditorEvents) -> Unit
) {

    val context = LocalContext.current

    val thumbnails by produceState<Map<Tool, Bitmap>>(
        initialValue = emptyMap(),
        key1 = projectId,
        key2 = uri
    ) {
        value = emptyMap()

        val source = loadProjectThumbnail(context, projectId, uri.toString()) ?: return@produceState

        for ((tool, spec) in lutOptions) {
            val lut = spec.lutId?.let(BuiltInLut::find)
            val thumbnail = createLutThumbnail(source, lut)
            value = value + (tool to thumbnail)
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(
                items = lutOptions,
                key = { (tool, _) -> tool.name },
            ) { (tool, spec) ->
                LutCard(
                    title = tool.title,
                    thumbnail = thumbnails[tool],
                    selected = settings.lutId == spec.lutId,
                    onCardClicked = {
                        onEvent(EditorEvents.OnLutSelected(spec.lutId))
                    },
                )
            }
        }

        LutStrengthSlider(
            strength = settings.lutStrength,
            onStrengthChange = { strength ->
                onEvent(
                    EditorEvents.OnSliderValueChange(Tool.LUT_STRENGTH, strength)
                )
            },
            onDragEnd = {
                onEvent(EditorEvents.OnSliderValueChangeFinished)
            },
        )
    }
}

@Composable
private fun LutStrengthSlider(
    strength: Float,
    onStrengthChange: (Float) -> Unit,
    onDragEnd: () -> Unit,
) {

    val tool = Tool.LUT_STRENGTH

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        SliderRow(
            title = tool.title,
            value = strength * 100f,
            spec = tool.control as ControlSpec.Slider,
            onSliderValueChange = { percent ->
                onStrengthChange(percent / 100f)
            },
            onDragEnd = onDragEnd,
        )
    }
}
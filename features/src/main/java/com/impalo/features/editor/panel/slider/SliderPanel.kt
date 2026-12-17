package com.impalo.features.editor.panel.slider

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.impalo.features.editor.EditorEvents
import com.impalo.features.editor.model.Category
import com.impalo.features.editor.model.ControlSpec
import com.impalo.features.editor.model.Tool
import com.impalo.media.grading.GradingSettings

@Composable
fun SliderPanel(
    modifier: Modifier = Modifier,
    category: Category,
    settings: GradingSettings,
    onEvent: (EditorEvents) -> Unit
) {

    val sliders = remember(category) {
        Tool.entries
            .filter { it.category == category }
            .mapNotNull { tool ->
                val spec = tool.control as? ControlSpec.Slider
                    ?: return@mapNotNull null
                tool to spec
            }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(36.dp),
    ) {
        items(sliders, key = { (tool, _) -> tool.name }) { (tool, spec) ->
            SliderRow(
                title = tool.title,
                spec = spec,
                value = settings.valueFor(tool),
                onSliderValueChange = { newValue ->
                    onEvent(EditorEvents.OnSliderValueChange(tool, newValue))
                },
                onDragEnd = {
                    onEvent(EditorEvents.OnSliderValueChangeFinished)
                }
            )
        }

        item {
            Spacer(Modifier.height(24.dp))
        }
    }
}

private fun GradingSettings.valueFor(tool: Tool): Float = when (tool) {
    Tool.EXPOSURE -> exposure
    Tool.CONTRAST -> contrast
    Tool.HIGHLIGHTS -> highlights
    Tool.SHADOWS -> shadows
    Tool.WHITES -> whites
    Tool.BLACKS -> blacks
    Tool.TEMP -> temp
    Tool.TINT -> tint
    Tool.SATURATION -> saturation
    Tool.VIBRANCE -> vibrance

    else -> { 0.0f }
}
package com.impalo.features.editor.controls

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.impalo.core.ui.theme.ChromiaTheme
import com.impalo.core.ui.theme.CurveBlue
import com.impalo.core.ui.theme.CurveGreen
import com.impalo.core.ui.theme.CurveRed
import com.impalo.core.ui.theme.CurveRgb
import com.impalo.core.ui.theme.InterFontFamily
import com.impalo.core.ui.theme.Neutral100
import com.impalo.features.editor.model.Category
import com.impalo.features.editor.model.ControlSpec
import com.impalo.features.editor.model.Tool
import com.impalo.features.projects.loadProjectThumbnail
import com.impalo.media.BuiltInLut
import com.impalo.media.CurveChannel
import com.impalo.media.CurvePoint
import com.impalo.media.GradingSettings

// TODO: совсем плохая логика с tools, может сделать отдельные элементы вместо одного на все случаи
// TODO: так же подумать над ControlSpec
@Composable
fun ToolsList(
    category: Category,
    onSliderValueChange: (tool: Tool, newValue: Float) -> Unit,
    onCurvePointMoved: (channel: CurveChannel, index: Int, value: CurvePoint) -> Unit,
    settings: GradingSettings,
    onDragEnd: () -> Unit,
    onCurveDragEnd: () -> Unit,
    onLutSelected: (lutId: String?) -> Unit,
    projectId: String,
    uri: Uri
) {

    val tools = toolsFor(category).filterNot { it == Tool.LUT_STRENGTH }
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize()) {

        if (category == Category.LUT) {
            val lutCards = tools.mapNotNull { tool ->
                val control = tool.control as? ControlSpec.LutPicker
                    ?: return@mapNotNull null
                tool to control.lutId
            }

            val thumbnails by produceState<Map<Tool, Bitmap>>(
                initialValue = emptyMap(),
                projectId,
                uri,
                lutCards,
            ) {
                value = emptyMap()
                val source = loadProjectThumbnail(context, projectId, uri.toString()) ?: return@produceState

                for ((tool, lutId) in lutCards) {
                    val lut = lutId?.let(BuiltInLut::find)
                    val thumbnail = createLutThumbnail(source, lut)
                    value = value + (tool to thumbnail)
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(lutCards, key = { (tool, _) -> tool.name }) { (tool, lutId) ->
                    LutCard(
                        title = tool.title,
                        thumbnail = thumbnails[tool],
                        selected = settings.lutId == lutId,
                        onCardClicked = { onLutSelected(lutId) },
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                CustomSlider(
                    value = settings.lutStrength * 100f,
                    onValueChange = { percent ->
                        onSliderValueChange(Tool.LUT_STRENGTH, percent / 100f)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White,
                    range = 0f..100f,
                    fillFrom = 0f,
                    defaultValue = 100f,
                    onDragEnd = onDragEnd,
                )
            }
        } else {

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(36.dp)
            ) {
                items(tools) { tool ->
                    if (tool.control is ControlSpec.Slider) {

                        val currentValue = settings.valueFor(tool)

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tool.title,
                                    fontFamily = InterFontFamily,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center,
                                )

                                Spacer(modifier = Modifier.weight(1f))

                                Text(
                                    text = "${"%.${tool.control.decimalPlaces}f".format(currentValue)} ${tool.control.suffix}",
                                    fontFamily = InterFontFamily,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    fontSize = 16.sp,
                                    textAlign = TextAlign.Center,
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            CustomSlider(
                                value = currentValue,
                                onValueChange = { newValue ->
                                    onSliderValueChange(tool, newValue)
                                },
                                modifier = Modifier.fillMaxWidth(),
                                color = Color.White,
                                range = tool.control.range,
                                fillFrom = tool.control.fillFrom,
                                defaultValue = tool.control.defaultValue,
                                onDragEnd = onDragEnd
                            )
                        }
                    }

                    if (tool.control is ControlSpec.Curve) {
                        val channel = tool.control.channel
                        val curveColor = when (channel) {
                            CurveChannel.RGB -> CurveRgb
                            CurveChannel.R -> CurveRed
                            CurveChannel.G -> CurveGreen
                            CurveChannel.B -> CurveBlue
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(start = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .background(color = curveColor, shape = CircleShape),
                                )

                                Text(
                                    text = channel.name,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = InterFontFamily,
                                    color = Neutral100,
                                )
                            }

                            CurveEditor(
                                modifier = Modifier.fillMaxWidth(),
                                points = settings.curves.getValue(channel),
                                onPositionChange = { index, point ->
                                    onCurvePointMoved(channel, index, point)
                                },
                                onDragEnd = onCurveDragEnd,
                                curveColor = curveColor,
                            )
                        }
                    }
                    if (tool.control is ControlSpec.LutPicker) {

                    }
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }

        if (category == Category.LUT) {

        }

    }
}
private fun toolsFor(selectedCategory: Category): List<Tool> =
    Tool.entries.filter { tool ->
        tool.category == selectedCategory
    }

// TODO: МЕГАКОСТЫЛЬНЫЙ файл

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

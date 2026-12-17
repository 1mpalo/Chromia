package com.impalo.features.editor.panel.curves

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.impalo.core.ui.theme.CurveBlue
import com.impalo.core.ui.theme.CurveGreen
import com.impalo.core.ui.theme.CurveRed
import com.impalo.core.ui.theme.CurveRgb
import com.impalo.core.ui.theme.InterFontFamily
import com.impalo.core.ui.theme.Neutral100
import com.impalo.features.editor.EditorEvents
import com.impalo.media.grading.CurveChannel
import com.impalo.media.grading.CurvePoint
import com.impalo.media.grading.GradingSettings

private val curveChannels = listOf(
    CurveChannel.RGB,
    CurveChannel.R,
    CurveChannel.G,
    CurveChannel.B,
)

@Composable
fun CurvesPanel(
    modifier: Modifier = Modifier,
    settings: GradingSettings,
    onEvent: (EditorEvents) -> Unit,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(36.dp),
    ) {
        items(
            items = curveChannels,
            key = { channel -> channel.name },
        ) { channel ->
            CurveRow(
                channel = channel,
                points = settings.curves.getValue(channel),
                onPositionChange = { index, point ->
                    onEvent(
                        EditorEvents.OnCurveValueChange(channel, index, point)
                    )
                },
                onDragEnd = {
                    onEvent(EditorEvents.OnCurveValueChangeFinished)
                },
            )
        }

        item {
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun CurveRow(
    channel: CurveChannel,
    points: List<CurvePoint>,
    onPositionChange: (Int, CurvePoint) -> Unit,
    onDragEnd: () -> Unit
) {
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
                    .background(curveColor, CircleShape),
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
            points = points,
            onPositionChange = onPositionChange,
            onDragEnd = onDragEnd,
            curveColor = curveColor,
        )
    }
}
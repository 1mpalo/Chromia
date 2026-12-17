package com.impalo.features.editor.panel.slider

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.impalo.core.ui.theme.InterFontFamily
import com.impalo.features.editor.model.ControlSpec

@Composable
fun SliderRow(
    title: String,
    spec: ControlSpec.Slider,
    value: Float,
    onSliderValueChange: (Float) -> Unit,
    onDragEnd: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                fontFamily = InterFontFamily,
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.weight(1f))

            Text(
                text = "${"%.${spec.decimalPlaces}f".format(value)} ${spec.suffix}",
                fontFamily = InterFontFamily,
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        CustomSlider(
            value = value,
            onValueChange = { newValue ->
                onSliderValueChange(newValue)
            },
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            range = spec.range,
            fillFrom = spec.fillFrom,
            defaultValue = spec.defaultValue,
            onDragEnd = onDragEnd
        )
    }
}
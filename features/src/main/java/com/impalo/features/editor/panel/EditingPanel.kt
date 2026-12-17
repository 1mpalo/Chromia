package com.impalo.features.editor.panel

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.impalo.features.editor.EditorEvents
import com.impalo.features.editor.panel.curves.CurvesPanel
import com.impalo.features.editor.panel.lut.LutPanel
import com.impalo.features.editor.panel.slider.SliderPanel
import com.impalo.features.editor.model.Category
import com.impalo.media.grading.GradingSettings

@Composable
fun EditingPanel(
    modifier: Modifier = Modifier,
    settings: GradingSettings,
    projectId: String,
    uri: Uri,
    onEvent: (EditorEvents) -> Unit
) {

    var selectedCategory by remember { mutableStateOf(Category.LIGHT) }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surfaceContainer),
    ) {

        CategoryBar(
            selectedCategory = selectedCategory,
            onCategoryClicked = { selectedCategory = it }
        )

        HorizontalDivider(
            color = MaterialTheme.colorScheme.inversePrimary.copy(alpha = 0.7f),
            thickness = 0.3.dp
        )

        Spacer(modifier = Modifier.height(12.dp))

        when(selectedCategory) {
            Category.COLOR, Category.LIGHT ->
                SliderPanel(
                    category = selectedCategory,
                    onEvent = onEvent,
                    settings = settings
                )

            Category.CURVES ->
                CurvesPanel(
                    modifier = Modifier.weight(1f),
                    settings = settings,
                    onEvent = onEvent
                )


            Category.LUT -> LutPanel(
                modifier = Modifier.weight(1f),
                settings = settings,
                projectId = projectId,
                uri = uri,
                onEvent = onEvent,
            )
        }
    }
}


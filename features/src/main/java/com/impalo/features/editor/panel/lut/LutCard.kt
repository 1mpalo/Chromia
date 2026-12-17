package com.impalo.features.editor.panel.lut

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.impalo.core.ui.theme.InterFontFamily
import com.impalo.features.R

@Composable
fun LutCard(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    thumbnail: Bitmap?,
    title: String,
    onCardClicked: () -> Unit,
) {

    val shape = RoundedCornerShape(18.dp)

    Column (
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCardClicked() }
    ) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(shape)
                .border(
                    width = 2.dp,
                    color = if (selected) MaterialTheme.colorScheme.onBackground     else Color.Transparent,
                    shape = shape
                )

        ) {

            thumbnail?.asImageBitmap()?.let {
                Image(
                    modifier = Modifier.matchParentSize(),
                    bitmap = it,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                )
            }

            if (selected) {
                Icon(
                    painter = painterResource(R.drawable.check_ic),
                    contentDescription = null,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(24.dp),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        Text(
            text = title,
            modifier = Modifier.padding(top = 6.dp),
            fontFamily = InterFontFamily,
            color = MaterialTheme.colorScheme.onBackground,
            fontSize = 14.sp,
            textAlign = TextAlign.Center,
        )
    }
}
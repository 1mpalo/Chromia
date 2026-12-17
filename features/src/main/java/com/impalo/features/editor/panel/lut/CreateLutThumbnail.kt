package com.impalo.features.editor.panel.lut

import android.graphics.Bitmap
import com.impalo.media.lut.Lut3D
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

suspend fun createLutThumbnail(
    source: Bitmap,
    lut: Lut3D?
) : Bitmap {
    if(lut == null) return source

    return withContext(Dispatchers.IO) {
         applyLutThumbnail(source, lut)
    }
}
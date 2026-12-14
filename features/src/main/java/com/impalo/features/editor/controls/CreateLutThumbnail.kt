package com.impalo.features.editor.controls

import android.graphics.Bitmap
import com.impalo.media.Lut3D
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
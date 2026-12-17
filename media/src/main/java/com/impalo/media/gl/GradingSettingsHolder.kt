package com.impalo.media.gl

import com.impalo.media.grading.GradingSettings
import java.util.concurrent.atomic.AtomicReference

class GradingSettingsHolder(
    initial: GradingSettings = GradingSettings()
) {
    private val current = AtomicReference(initial)
    private val previewSplit = AtomicReference(-1f)

    fun update(settings: GradingSettings) {
        current.set(settings)
    }

    fun updatePreviewSplit(split: Float) {
        previewSplit.set(split)
    }

    fun snapshot() : GradingSettings = current.get()
    fun previewSplit() : Float = previewSplit.get()

}
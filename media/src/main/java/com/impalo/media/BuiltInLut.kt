package com.impalo.media

object BuiltInLut {
    const val SWAP_RED_AND_BLUE_ID = "builtin:swap-rb"

    private val swapRedBlueLut = Lut3D(
        size = 2,
        values = floatArrayOf(
            0f, 0f, 0f,  0f, 0f, 1f,
            0f, 1f, 0f,  0f, 1f, 1f,
            1f, 0f, 0f,  1f, 0f, 1f,
            1f, 1f, 0f,  1f, 1f, 1f,
        ),
    )

    val identityLut = Lut3D(
        size = 2,
        values = floatArrayOf(
            // Входной B = 0
            0f, 0f, 0f,  1f, 0f, 0f, // G = 0
            0f, 1f, 0f,  1f, 1f, 0f, // G = 1

            // Входной B = 1
            0f, 0f, 1f,  1f, 0f, 1f, // G = 0
            0f, 1f, 1f,  1f, 1f, 1f, // G = 1
        ),
    )

    fun find(id: String): Lut3D? = when(id) {
        SWAP_RED_AND_BLUE_ID -> swapRedBlueLut
        else -> null
    }
}
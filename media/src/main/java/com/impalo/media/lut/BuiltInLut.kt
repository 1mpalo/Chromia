package com.impalo.media.lut

object BuiltInLut {
    const val SWAP_RED_AND_BLUE_ID = "builtin:swap-rb"
    const val WARM_FILM_ID = "builtin:warm-film"
    const val COOL_SHADOWS_ID = "builtin:cool-shadows"
    const val SOFT_CONTRAST_ID = "builtin:soft-contrast"

    private val swapRedBlueLut = bakeLut(2) { r, g, b ->
        Triple(b, g, r)
    }

    private val warmFilmLut by lazy {
        bakeLut { r, g, b ->

            fun tone(value: Float, warmth: Float): Float {
                val base = 0.04f + 0.92f * value
                return base + warmth * base * (1f - base)
            }

            Triple(
                tone(r, 0.30f),
                tone(g, 0.04f),
                tone(b, -0.25f),
            )
        }
    }

    private val coolShadowsLut by lazy {
        bakeLut { r, g, b ->

            val luma = 0.2126f * r +
                    0.7152f * g +
                    0.0722f * b

            val shadows = (1f - luma) * (1f - luma)

            Triple(
                r * (1f - 0.20f * shadows),
                g + (1f - g) * 0.025f * shadows,
                b + (1f - b) * 0.10f * shadows,
            )
        }
    }

    private val softContrastLut by lazy {
        bakeLut { r, g, b ->

            val luma = 0.2126f * r +
                    0.7152f * g +
                    0.0722f * b

            fun tone(value: Float): Float {
                val desaturated = luma + (value - luma) * 0.82f
                return 0.06f + 0.88f * desaturated
            }

            Triple(
                tone(r),
                tone(g),
                tone(b),
            )
        }
    }

    val identityLut = bakeLut(2) { r, g, b -> Triple(r, g ,b) }

    fun find(id: String): Lut3D? = when(id) {
        SWAP_RED_AND_BLUE_ID -> swapRedBlueLut
        WARM_FILM_ID -> warmFilmLut
        COOL_SHADOWS_ID -> coolShadowsLut
        SOFT_CONTRAST_ID -> softContrastLut
        else -> null
    }

    private fun bakeLut(
        size: Int = 17,
        transform: (Float, Float, Float) -> Triple<Float, Float, Float>,
    ): Lut3D {
        val values = FloatArray(size * size * size * 3)
        val lastIndex = (size - 1).toFloat()

        var index = 0

        for (b in 0 until size) {
            for (g in 0 until size) {
                for (r in 0 until size) {

                    val (outR, outG, outB) = transform(
                        r / lastIndex,
                        g / lastIndex,
                        b / lastIndex,
                    )

                    values[index++] = outR.coerceIn(0f, 1f)
                    values[index++] = outG.coerceIn(0f, 1f)
                    values[index++] = outB.coerceIn(0f, 1f)
                }
            }
        }

        return Lut3D(size, values)
    }
}
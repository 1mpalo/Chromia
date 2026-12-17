package com.impalo.media.gl

// TODO: при дальнейшем улучшении можно строить
// TODO: совместную тональную кривую или вычислять маски из общего опорного сигнала в шейдере
// TODO: изучить и добавить определение белого относительно анализы сцены в шейдере
// TODO: для vibrance почитать про отделение и защиту оттенков кожи
// TODO: для sasmsung log почему-то битность уходит в 8 бит хотя исходники по 10 бит

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLES30
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import androidx.media3.effect.GlShaderProgram
import com.impalo.media.lut.BuiltInLut
import com.impalo.media.lut.Lut3D
import com.impalo.media.color.TemperatureAdaptation
import com.impalo.media.grading.CurveChannel
import java.nio.ByteBuffer
import java.nio.ByteOrder

@OptIn(UnstableApi::class)
class IdentityGlEffect(
    private val settingsHolder: GradingSettingsHolder,
    private val samsungLog: Boolean = false
) : GlEffect {
    @OptIn(UnstableApi::class)
    override fun toGlShaderProgram(
        context: Context,
        useHdr: Boolean,
    ): GlShaderProgram {
        return IdentityShaderProgram(
            context = context,
            useHdr = useHdr,
            settings = settingsHolder,
            samsungLog = samsungLog
        )
    }
}

@OptIn(UnstableApi::class)
private class IdentityShaderProgram(
    context: Context,
    useHdr: Boolean,
    private val settings: GradingSettingsHolder,
    private val samsungLog: Boolean = false
) : BaseGlShaderProgram(
    /* useHighPrecisionColorComponents = */ useHdr,
    /* texturePoolCapacity = */ 1
) {

    private var lastTemperature = Float.NaN
    private var lastTint = Float.NaN
    private var temperatureLmsScale = floatArrayOf(1f, 1f, 1f)
    private var lutTextureId = 0
    private var loadedLutId: String? = null

    val fragmentShader = if (samsungLog) {
        "shaders/samsung_log.frag"
    } else "shaders/identity.frag"
    private val glProgram: GlProgram = try {
        GlProgram(
            context,
            "shaders/identity.vert",
            fragmentShader
        )
    } catch (e: Exception) {
        throw VideoFrameProcessingException(e)
    }

    init {
        glProgram.setBufferAttribute(
            "aFramePosition",
            GlUtil.getNormalizedCoordinateBounds(),
            GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
        )
    }

    override fun configure(
        inputWidth: Int,
        inputHeight: Int
    ): Size {
        return Size(inputWidth, inputHeight)
    }

    private var glVersionLogged = false
    override fun drawFrame(
        inputTexId: Int,
        presentationTimeUs: Long
    ) {
        try {

            if (!glVersionLogged) {
                Log.d("ChromiaGL", "GL: ${GLES20.glGetString(GLES20.GL_VERSION)}")
                Log.d(
                    "ChromiaGL",
                    "GLSL: ${GLES20.glGetString(GLES20.GL_SHADING_LANGUAGE_VERSION)}"
                )
                glVersionLogged = true
            }

            glProgram.use()

            val grading = settings.snapshot()

            val rgbPoint = grading.curves.getValue(CurveChannel.RGB)[1]
            val redPoint = grading.curves.getValue(CurveChannel.R)[1]
            val greenPoint = grading.curves.getValue(CurveChannel.G)[1]
            val bluePoint = grading.curves.getValue(CurveChannel.B)[1]

            if (grading.temp != lastTemperature || grading.tint != lastTint) {
                temperatureLmsScale =
                    TemperatureAdaptation.calculateLmsScale(
                        temperature = grading.temp,
                        tint = grading.tint
                    )

                lastTemperature = grading.temp
                lastTint = grading.tint
            }

            glProgram.setFloatsUniform(
                "uWhiteBalanceLmsScale",
                temperatureLmsScale
            )

            glProgram.setSamplerTexIdUniform(
                "uTexSampler",
                inputTexId,
                0
            )

            glProgram.setFloatUniform(
                "uExposure",
                grading.exposure
            )

            glProgram.setFloatUniform(
                "uContrast",
                grading.contrast
            )

            glProgram.setFloatUniform(
                "uHighlights",
                grading.highlights
            )

            glProgram.setFloatUniform(
                "uShadows",
                grading.shadows
            )

            glProgram.setFloatUniform(
                "uWhites",
                grading.whites
            )

            glProgram.setFloatUniform(
                "uBlacks",
                grading.blacks
            )

            glProgram.setFloatUniform(
                "uVibrance",
                grading.vibrance
            )

            glProgram.setFloatUniform(
                "uSaturation",
                grading.saturation
            )

            glProgram.setFloatsUniform(
                "uRgbCurvePoint",
                floatArrayOf(rgbPoint.x, rgbPoint.y)
            )

            glProgram.setFloatsUniform(
                "uRedCurvePoint",
                floatArrayOf(redPoint.x, redPoint.y)
            )

            glProgram.setFloatsUniform(
                "uGreenCurvePoint",
                floatArrayOf(greenPoint.x, greenPoint.y)
            )

            glProgram.setFloatsUniform(
                "uBlueCurvePoint",
                floatArrayOf(bluePoint.x, bluePoint.y)
            )

            glProgram.setFloatUniform(
                "uCompareSplit",
                settings.previewSplit()
            )

            val selectedLutId = grading.lutId
            val selectedLut = selectedLutId?.let(BuiltInLut::find)

            if (lutTextureId == 0 || loadedLutId != selectedLutId) {
                val newTextureId = createLutTexture(
                    selectedLut ?: BuiltInLut.identityLut
                )

                val previousTextureId = lutTextureId
                lutTextureId = newTextureId
                loadedLutId = selectedLutId

                if (previousTextureId != 0) {
                    GlUtil.deleteTexture(previousTextureId)
                }
            }

            glProgram.setSamplerTexIdUniform(
                "uLut",
                lutTextureId,
                2
            )
            glProgram.setFloatUniform(
                "uLutStrength",
                if (selectedLut == null) 0f else grading.lutStrength.coerceIn(0f, 1f),
            )


            glProgram.bindAttributesAndUniforms()

            GLES20.glDrawArrays(
                GLES20.GL_TRIANGLE_STRIP,
                0,
                4
            )

            GlUtil.checkGlError()
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e, presentationTimeUs)
        }
    }

    override fun release() {
        super.release()

        try {
            if (lutTextureId != 0) {
                GlUtil.deleteTexture(lutTextureId)
                lutTextureId = 0
            }
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e)
        } finally {
            glProgram.delete()
        }
    }

    private fun createLutTexture(lut: Lut3D): Int {
        val pixels = ByteBuffer.allocateDirect(lut.values.size * Float.SIZE_BYTES)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        pixels.put(lut.values)
        pixels.rewind()

        val target = GLES30.GL_TEXTURE_3D
        val textureId = GlUtil.generateTexture()
        try {
            GlUtil.bindTexture(target, textureId, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(
                target,
                GLES30.GL_TEXTURE_WRAP_R,
                GLES20.GL_CLAMP_TO_EDGE,
            )
            GLES30.glTexImage3D(
                target,
                0, // mipmap level
                GLES30.GL_RGB16F,
                lut.size, lut.size, lut.size,
                0, // border
                GLES20.GL_RGB,
                GLES20.GL_FLOAT,
                pixels,
            )
            GlUtil.checkGlError()
            return textureId
        } catch (e: GlUtil.GlException) {
            runCatching { GlUtil.deleteTexture(textureId) }
            throw e
        }
    }
}
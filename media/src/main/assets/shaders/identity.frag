#version 320 es

precision highp float;

uniform sampler2D uTexSampler;
in vec2 vTexCoord;

//grading parameters
uniform float uExposure;
uniform float uContrast;
uniform float uHighlights;
uniform float uShadows;
uniform float uWhites;
uniform float uBlacks;
uniform vec3 uWhiteBalanceLmsScale;
uniform float uSaturation;
uniform float uVibrance;
uniform vec2 uRgbCurvePoint;
uniform vec2 uRedCurvePoint;
uniform vec2 uBlueCurvePoint;
uniform vec2 uGreenCurvePoint;
uniform highp sampler3D uLut;
uniform float uLutStrength;

uniform float uCompareSplit;

out vec4 fragColor;


const mat3 RGB_TO_BRADFORD_LMS = transpose(
    mat3(
        0.4226580414, 0.4913566407, 0.0273644971,
        0.0556908000, 0.9615562081, 0.0231893749,
        0.0213792411, 0.0876439216, 0.9807434330
    )
);

const mat3 BRADFORD_LMS_TO_RGB = transpose(
    mat3(
        2.5384479742, -1.2934825680, -0.0402432469,
        -0.1460003651,  1.1166224075, -0.0223285197,
        -0.0422883757, -0.0715900700,  1.0225073096
    )
);


float decodeSdrChannel(float encoded);
vec3 decodeSdr(vec3 encodedRgb);
float encodeSdrChannel(float linearValue);
vec3 encodeSdr(vec3 linearRgb);
float getLuminance(vec3 linearRgb);
vec3 applyContrast(vec3 linearRgb, float contrastFactor);
vec3 applyHighlights(vec3 linearRgb, float highlightsEv);
vec3 applyShadows(vec3 linearRgb, float shadowsEv);
vec3 applyWhites(vec3 linearRgb, float whitesAmount);
vec3 applyBlacks(vec3 linearRgb, float blacksAmount);
vec3 applyWhiteBalance(vec3 linearRgb);
vec3 applySaturation(vec3 linearRgb, float saturationAmount);
vec3 applyVibrance(vec3 linearRgb, float vibranceAmount);
float applyCurve(float value, vec2 point);
vec3 applyCurves(vec3 encodedRgb);
vec3 applyLut(vec3 rgb);

void main() {
    vec4 sourceColor = texture(uTexSampler, vTexCoord);

    bool whiteBalanceIsNeutral = all(
        equal(
            uWhiteBalanceLmsScale,
            vec3(1.0)
        )
    );

    if(vTexCoord.x < uCompareSplit) {
        fragColor = sourceColor;
        return;
    }

    if (
        whiteBalanceIsNeutral &&
        uSaturation == 100.0 &&
        uVibrance == 0.0 &&
        uExposure == 0.0 &&
        uContrast == 0.0 &&
        uHighlights == 0.0 &&
        uShadows == 0.0 &&
        uWhites == 0.0 &&
        uBlacks == 0.0
    ) {
        vec3 curved = applyCurves(sourceColor.rgb);
        fragColor = vec4(applyLut(curved), sourceColor.a);
        return;
    }

    vec3 linearRgb = decodeSdr(sourceColor.rgb);

    linearRgb = applyWhiteBalance(linearRgb);

    // exposure
    linearRgb *= exp2(uExposure);

    // contrast
    float contrastFactor = exp2(uContrast / 100.0);
    linearRgb = applyContrast(linearRgb, contrastFactor);

    // highlights
    float highlightsEv = clamp(uHighlights / 100.0, -1.0, 1.0);
    linearRgb = applyHighlights(linearRgb, highlightsEv);

    // shadows
    float shadowsEv = clamp(uShadows / 100.0, -1.0, 1.0);
    linearRgb = applyShadows(linearRgb, shadowsEv);

    // whites
    float whitesAmount = clamp(uWhites / 100.0, -1.0, 1.0);
    linearRgb = applyWhites(linearRgb, whitesAmount);

    // blacks
    float blacksAmount = clamp(uBlacks / 100.0, -1.0, 1.0);
    linearRgb = applyBlacks(linearRgb, blacksAmount);

    // vibrance
    float vibranceAmount = clamp(uVibrance / 100.0, -1.0, 1.0);
    linearRgb = applyVibrance(linearRgb, vibranceAmount);

    // saturation
    float saturationAmount = clamp(uSaturation / 100.0, 0.0, 2.0);
    linearRgb = applySaturation(linearRgb, saturationAmount);


    vec3 encodedRgb = encodeSdr(
        max(linearRgb, vec3(0.0))
    );

    vec3 curved = applyCurves(clamp(encodedRgb, 0.0, 1.0));
    fragColor = vec4(applyLut(curved), sourceColor.a);
}

float decodeSdrChannel(float encoded) {
    if (encoded < 0.0812) {
        return encoded / 4.5;
    }

    return pow(
        (encoded + 0.099) / 1.099,
        1.0 / 0.45
    );
}

vec3 decodeSdr(vec3 encodedRgb) {
    return vec3(
        decodeSdrChannel(encodedRgb.r),
        decodeSdrChannel(encodedRgb.g),
        decodeSdrChannel(encodedRgb.b)
    );
}

float encodeSdrChannel(float linearValue) {
    if (linearValue < 0.018) {
        return linearValue * 4.5;
    }

    return 1.099 * pow(linearValue, 0.45) - 0.099;
}

vec3 encodeSdr(vec3 linearRgb) {
    return vec3(
        encodeSdrChannel(linearRgb.r),
        encodeSdrChannel(linearRgb.g),
        encodeSdrChannel(linearRgb.b)
    );
}

float getLuminance(vec3 linearRgb) {
    return dot(
        linearRgb,
        vec3(0.2126, 0.7152, 0.0722)
    );
}

vec3 applyContrast(vec3 linearRgb, float contrastFactor) {

    if (contrastFactor == 1.0) {
        return linearRgb;
    }

    const float pivot = 0.18;

    float luminance = getLuminance(linearRgb);


    if (luminance <= 0.0) {
        return linearRgb;
    }

    float adjustedLuminance =
    pivot * pow(luminance / pivot, contrastFactor);

    float gain = adjustedLuminance / luminance;

    return linearRgb * gain;
}

vec3 applyHighlights(vec3 linearRgb, float highlightsEv) {
    if(highlightsEv == 0.0) return linearRgb;

    float luminance = getLuminance(linearRgb);
    if(luminance <= 0.0) return linearRgb;


    const float pivot = 0.18f;
    const float startStops = 0.5f;
    const float endStops = 2.5f;

    float stops = log2(luminance / pivot);

    float highlightsMask = smoothstep(startStops, endStops, stops);

    float gain = exp2(highlightsEv * highlightsMask);

    return linearRgb * gain;
}

vec3 applyShadows(vec3 linearRgb, float shadowsEv) {
    if(shadowsEv == 0.0) return linearRgb;


    float luminance = getLuminance(linearRgb);
    if(luminance <= 0.0) return linearRgb;

    const float pivot = 0.18f;
    const float startStops = -2.5f;
    const float endStops = -0.5f;

    float stops = log2(luminance / pivot);

    float shadowsMask = 1.0 - smoothstep(startStops, endStops, stops);

    float gain = exp2(shadowsEv * shadowsMask);

    return linearRgb * gain;
}

vec3 applyWhites(vec3 linearRgb, float whitesAmount) {
    if(whitesAmount == 0.0) return linearRgb;

    float luminance = getLuminance(linearRgb);
    if(luminance <= 0.0) return linearRgb;

    const float startLuminance = 0.5;
    const float endLuminance = 1.0;
    const float maxAdjustment = 0.25;

    float whitesMask = smoothstep(
        startLuminance,
        endLuminance,
        luminance
    );

    float adjustment = maxAdjustment * whitesAmount;

    float adjustedLuminance = luminance + adjustment * whitesMask;

    float gain = adjustedLuminance / luminance;

    return linearRgb * gain;
}

vec3 applyBlacks(vec3 linearRgb, float blacksAmount) {
    if(blacksAmount == 0.0f) return linearRgb;

    float luminance = getLuminance(linearRgb);
    if(luminance <= 0.0) return linearRgb;

    const float startLuminance = 0.0f;
    const float endLuminance = 0.125f;
    const float maxAdjustment = 0.02f;

    float blacksMask = 1.0 - smoothstep(
        startLuminance,
        endLuminance,
        luminance
    );

    float adjustment = maxAdjustment * blacksAmount;

    return linearRgb + vec3(adjustment * blacksMask);
}

vec3 applyWhiteBalance(vec3 linearRgb) {
    bool isNeutral = all(
        equal(
            uWhiteBalanceLmsScale,
            vec3(1.0)
        )
    );

    if(isNeutral) return linearRgb;

    vec3 lms = RGB_TO_BRADFORD_LMS * linearRgb;

    lms *= uWhiteBalanceLmsScale;

    return BRADFORD_LMS_TO_RGB * lms;
}

vec3 applySaturation(vec3 linearRgb, float saturationAmount) {

    if(saturationAmount == 1.0) return linearRgb;

    float luminance = getLuminance(linearRgb);
    if(luminance <= 0.0) return linearRgb;

    vec3 neutralGray = vec3(luminance);

    vec3 colorDeviation = linearRgb - neutralGray;

    return neutralGray + colorDeviation * saturationAmount;
}

vec3 applyVibrance(vec3 linearRgb, float vibranceAmount) {

    if(vibranceAmount == 0.0) return linearRgb;

    float maxChannel = max(
        linearRgb.r,
        max(linearRgb.g, linearRgb.b)
    );

    if(maxChannel <= 0.0) return linearRgb;

    float minChannel = min(
        linearRgb.r,
        min(linearRgb.g, linearRgb.b)
    );

    float vibranceWeight = clamp(
        minChannel / maxChannel,
        0.0,
        1.0
    );

    float saturationFactor = 1.0 + vibranceAmount * vibranceWeight;

    return applySaturation(linearRgb, saturationFactor);
}

float applyCurve(float channel, vec2 point) {
    if (point.x == point.y) {
        return channel;
    }

    if (channel <= point.x) {
        float t = channel / point.x;
        return mix(0.0, point.y, t);
    }

    float t = (channel - point.x) / (1.0 - point.x);
    return mix(point.y, 1.0, t);
}

vec3 applyCurves(vec3 encodedRgb) {
    vec3 afterRgb = vec3(
            applyCurve(encodedRgb.r, uRgbCurvePoint),
            applyCurve(encodedRgb.g, uRgbCurvePoint),
            applyCurve(encodedRgb.b, uRgbCurvePoint)
    );

    return vec3(
            applyCurve(afterRgb.r, uRedCurvePoint),
            applyCurve(afterRgb.g, uGreenCurvePoint),
            applyCurve(afterRgb.b, uBlueCurvePoint)
    );
}

vec3 applyLut(vec3 rgb) {
    if (uLutStrength <= 0.0) {
        return rgb;
    }

    float size = float(textureSize(uLut, 0).x);
    vec3 inputColor = clamp(rgb, 0.0, 1.0);
    vec3 uvw = (inputColor * (size - 1.0) + 0.5) / size;

    vec3 mapped = texture(uLut, uvw).rgb;
    return mix(rgb, mapped, uLutStrength);
}

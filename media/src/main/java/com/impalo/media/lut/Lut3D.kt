package com.impalo.media.lut

class Lut3D(
    val size: Int,
    val values: FloatArray,
) {
    init {
        require(size >= 2) { "LUT size must be at least 2" }

        val nodesPerLayer = Math.multiplyExact(size, size)
        val nodeCount = Math.multiplyExact(nodesPerLayer, size)
        val expectedValues = Math.multiplyExact(nodeCount, 3)

        require(values.size == expectedValues) {
            "Expected $expectedValues LUT values, got ${values.size}"
        }
    }
}
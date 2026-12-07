package com.example.applock

import kotlin.math.hypot

data class DotPoint(
    val index: Int,
    val cx: Float,
    val cy: Float
)

object PatternHelper {

    fun createGridDots(left: Float, top: Float, width: Float, height: Float): List<DotPoint> {
        val dots = mutableListOf<DotPoint>()
        val colStep = width / 3f
        val rowStep = height / 3f
        var idx = 0

        for (row in 0..2) {
            for (col in 0..2) {
                val cx = left + colStep * (col + 0.5f)
                val cy = top + rowStep * (row + 0.5f)
                dots.add(DotPoint(idx++, cx, cy))
            }
        }
        return dots
    }

    fun getMatchedDotIndex(
        touchX: Float,
        touchY: Float,
        dots: List<DotPoint>,
        hitRadius: Float
    ): Int? {
        for (dot in dots) {
            val distance = hypot((touchX - dot.cx).toDouble(), (touchY - dot.cy).toDouble()).toFloat()
            if (distance <= hitRadius) {
                return dot.index
            }
        }
        return null
    }

    fun formatSequence(selectedIndices: List<Int>): String {
        return selectedIndices.joinToString("-")
    }
}

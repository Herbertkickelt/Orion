package com.stellarorion.strategy.domain.view

import org.junit.Assert.assertEquals
import org.junit.Test

class ChartProjectionTest {
    @Test
    fun aSensorRadiusFollowsTheChartsSeparateAxes() {
        val wide = screenSensorEllipse(range = 0.2f, width = 1000f, height = 500f, zoom = 1f)
        assertEquals(200f, wide.radiusX, 1e-3f)
        assertEquals(100f, wide.radiusY, 1e-3f)

        val square = screenSensorEllipse(range = 0.2f, width = 500f, height = 500f, zoom = 2f)
        assertEquals(square.radiusX, square.radiusY, 0f)
        assertEquals(200f, square.radiusX, 1e-3f)
    }
}

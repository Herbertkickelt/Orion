package com.stellarorion.strategy.domain.view

/**
 * The chart maps normalized coordinates onto a rectangular canvas, so x and y scale
 * independently. A sensor radius in chart units is an ellipse on screen, not a circle.
 */
data class ScreenEllipse(val radiusX: Float, val radiusY: Float)

fun screenSensorEllipse(range: Float, width: Float, height: Float, zoom: Float): ScreenEllipse =
    ScreenEllipse(range * width * zoom, range * height * zoom)

package com.stellarorion.strategy.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import com.stellarorion.strategy.domain.model.PlanetType
import com.stellarorion.strategy.ui.LocalAnimationsEnabled
import kotlin.math.sin

private const val NEBULA_AGSL = """
uniform float2 iResolution;
uniform float iTime;
uniform float4 iAccent;

float hash(float2 p) {
    return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453123);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i + float2(0.0, 0.0)), hash(i + float2(1.0, 0.0)), u.x),
               mix(hash(i + float2(0.0, 1.0)), hash(i + float2(1.0, 1.0)), u.x), u.y);
}

float fbm(float2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
        v += a * noise(p);
        p *= 2.05;
        a *= 0.5;
    }
    return v;
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(iResolution, float2(1.0));
    float t = iTime * 0.14;
    float n1 = fbm(uv * 3.2 + float2(t, -t * 0.6));
    float n2 = fbm(uv * 5.0 - float2(t * 0.5, t * 0.4) + n1 * 0.7);
    float glow = pow(clamp(n1 * n2 * 1.9, 0.0, 1.0), 1.8);
    float3 deep = float3(0.012, 0.028, 0.070);
    float3 nebula = mix(deep, iAccent.rgb * 0.42, glow);
    return half4(nebula, 0.45);
}
"""

@Composable
fun NebulaShaderBackdrop(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = LocalAnimationsEnabled.current
    val inf = rememberInfiniteTransition(label = "nebula_shader")
    val timeSec by inf.animateFloat(
        initialValue = 0f,
        targetValue = 60f,
        animationSpec = infiniteRepeatable(tween(if (animationsEnabled) 60000 else Int.MAX_VALUE, easing = LinearEasing), RepeatMode.Restart),
        label = "time"
    )

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val shader = remember { RuntimeShader(NEBULA_AGSL) }
        Canvas(modifier = modifier.fillMaxSize()) {
            shader.setFloatUniform("iResolution", size.width, size.height)
            shader.setFloatUniform("iTime", timeSec)
            shader.setFloatUniform("iAccent", accentColor.red, accentColor.green, accentColor.blue, 1f)
            drawRect(brush = ShaderBrush(shader))
        }
    } else {
        Canvas(modifier = modifier.fillMaxSize()) {
            val driftX = size.width * (0.35f + 0.15f * sin(timeSec * 0.4f))
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(driftX, size.height * 0.4f),
                    radius = size.maxDimension * 0.65f
                )
            )
        }
    }
}

@Composable
fun AnimatedPlanetOrb(
    planetType: PlanetType,
    hasRings: Boolean = false,
    modifier: Modifier = Modifier
) {
    val animationsEnabled = LocalAnimationsEnabled.current
    val inf = rememberInfiniteTransition(label = "planet_spin")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(if (animationsEnabled) 14000 else Int.MAX_VALUE, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )

    val (coreLight, coreDark, atmoColor, bandColor) = when (planetType) {
        PlanetType.TERRAN -> listOf(Color(0xFF38BDF8), Color(0xFF1D4ED8), Color(0xFF60A5FA), Color(0xFF22C55E))
        PlanetType.GAIA -> listOf(Color(0xFF34D399), Color(0xFF065F46), Color(0xFF6EE7B7), Color(0xFF2DD4BF))
        PlanetType.OCEAN -> listOf(Color(0xFF22D3EE), Color(0xFF0C4A6E), Color(0xFF67E8F9), Color(0xFFE0F2FE))
        PlanetType.VOLCANIC -> listOf(Color(0xFFF97316), Color(0xFF7F1D1D), Color(0xFFEF4444), Color(0xFFFACC15))
        PlanetType.ARID -> listOf(Color(0xFFF59E0B), Color(0xFF78350F), Color(0xFFFBBF24), Color(0xFFD97706))
        PlanetType.TUNDRA -> listOf(Color(0xFFE2E8F0), Color(0xFF475569), Color(0xFFBAE6FD), Color(0xFF94A3B8))
        PlanetType.BARREN -> listOf(Color(0xFF94A3B8), Color(0xFF1E293B), Color(0xFF64748B), Color(0xFF475569))
    }

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = (size.minDimension / 2f) * 0.72f
            val c = Offset(size.width / 2f, size.height / 2f)

            // Outer atmosphere glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(atmoColor.copy(alpha = 0.45f), Color.Transparent),
                    center = c,
                    radius = r * 1.38f
                ),
                radius = r * 1.38f,
                center = c
            )

            // Sphere base shading
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(coreLight, coreDark),
                    center = c - Offset(r * 0.35f, r * 0.35f),
                    radius = r * 1.4f
                ),
                radius = r,
                center = c
            )

            // Animated rotating surface bands clipped inside orb
            val orbPath = Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(c.x - r, c.y - r, c.x + r, c.y + r))
            }
            clipPath(orbPath) {
                val shift = phase * r * 2.2f
                for (b in -1..2) {
                    val bx = c.x - r + ((shift + b * r * 0.85f) % (r * 2.2f))
                    val by = c.y + (b * r * 0.32f)
                    drawOval(
                        color = bandColor.copy(alpha = 0.45f),
                        topLeft = Offset(bx - r * 0.55f, by - r * 0.14f),
                        size = Size(r * 1.1f, r * 0.28f)
                    )
                }
                // Roadmap 6.1: day/night terminator with animated boundary —
                // the shadow edge sweeps around the globe as the planet rotates.
                val termDegrees = (phase * 360f) % 360f
                rotate(degrees = termDegrees, pivot = c) {
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f)),
                            start = c - Offset(r * 0.4f, 0f),
                            end = c + Offset(r, 0f)
                        ),
                        radius = r,
                        center = c
                    )
                }
            }

            // Atmospheric Fresnel rim
            drawCircle(
                color = atmoColor.copy(alpha = 0.55f),
                radius = r,
                center = c,
                style = Stroke(width = 2.5f)
            )

            if (hasRings || planetType == PlanetType.GAIA || planetType == PlanetType.BARREN) {
                rotate(degrees = -18f, pivot = c) {
                    drawOval(
                        color = atmoColor.copy(alpha = 0.48f),
                        topLeft = Offset(c.x - r * 1.45f, c.y - r * 0.26f),
                        size = Size(r * 2.9f, r * 0.52f),
                        style = Stroke(width = 3.2f)
                    )
                }
            }
        }
    }
}

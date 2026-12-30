package com.gymfiik.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.animateFloatAsState
import com.gymfiik.app.domain.model.CompanionStage
import com.gymfiik.app.domain.model.companionAccessoryFor
import com.gymfiik.app.ui.theme.LocalAccentColor
import kotlin.math.PI

/**
 * Companheiro evolutivo do GymFiik desenhado em Canvas — o mesmo estilo
 * do [CompanionAvatar] do Perfil (círculos concêntricos + detalhe por
 * estágio), com a vida que ele ganhou na 0.1.19:
 *
 * - **Reação**: [celebrate] dispara um pulinho com uma faísca de cor;
 *   [cheer] é o mesmo pulo sem faísca (ex.: “série registrada”).
 * - **Humor**: olhos fechados quando [sad] (sequência perdida sem
 *   congelamento); o resto do tempo ele pisca sozinho.
 * - **Evolução no lugar**: [growth] (0..1) cresce o corpo dentro do
 *   estágio atual; [evolutionPulse] é a animação ao subir de estágio
 *   (anel expandindo).
 *
 * Tudo é desenho puro: nenhuma imagem, mesmas cores de destaque.
 */
@Composable
fun CompanionPet(
    stage: CompanionStage,
    accessoryLabel: String?,
    modifier: Modifier = Modifier,
    growth: Float = 0f,
    sad: Boolean = false,
    celebrate: Boolean = false,
    cheer: Boolean = false,
    reactionId: Long = 0L,
    evolutionPulse: Boolean = false,
    contentDescription: String? = null,
) {
    val accent = LocalAccentColor.current
    val density = LocalDensity.current
    val boxPx = with(density) { 72.dp.toPx() }

    // Pulinho (celebrate/cheer) e anel de evolução.
    val hop = remember { Animatable(0f) }
    val ring = remember { Animatable(0f) }
    LaunchedEffect(celebrate, cheer, reactionId) {
        if (celebrate || cheer) {
            hop.animateTo(
                targetValue = 1f,
                animationSpec = keyframes {
                    durationMillis = 600
                    0f at 0
                    1f at 220 using LinearOutSlowInEasing
                    0f at 600
                },
            )
            hop.snapTo(0f)
        }
    }
    LaunchedEffect(evolutionPulse) {
        if (evolutionPulse) {
            ring.animateTo(1f, tween(durationMillis = 800))
            ring.snapTo(0f)
        }
    }

    // Piscar: pausa curta a cada intervalo aleatório (desliga com tristeza).
    var blinkOn by remember { mutableStateOf(false) }
    LaunchedEffect(sad) {
        while (!sad) {
            kotlinx.coroutines.delay(if (blinkOn) 140L else 2600L + (Math.random() * 2400).toLong())
            blinkOn = !blinkOn
        }
    }

    val hopY = hop.value * -boxPx * 0.14f
    val scaleAnim = animateFloatAsState(
        targetValue = 1f + growth.coerceIn(0f, 1f) * 0.10f,
        animationSpec = tween(durationMillis = 400),
        label = "petGrowth",
    )
    val eyesClosed = sad || blinkOn

    Box(
        modifier = modifier
            .then(contentDescription?.let { Modifier.semantics { this.contentDescription = it } } ?: Modifier)
            .graphicsLayer {
                translationY = hopY
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val cx = w / 2f
            val cy = w / 2f
            val bodyCenter = Offset(cx, cy + w * 0.06f)

            // Halo externo.
            drawCircle(accent.copy(alpha = 0.10f), radius = w * 0.47f, center = Offset(cx, cy - w * 0.02f))
            drawCircle(accent.copy(alpha = 0.18f), radius = w * 0.42f, center = Offset(cx, cy - w * 0.02f))

            // Corpo com gradiente (mesma paleta, mais volume).
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.95f), accent),
                    center = Offset(cx - w * 0.10f, cy - w * 0.12f),
                    radius = w * 0.30f,
                ),
                radius = w * 0.26f,
                center = bodyCenter,
            )
            // Brilho superior.
            drawOval(
                color = Color.White.copy(alpha = 0.35f),
                topLeft = Offset(cx - w * 0.22f, cy - w * 0.02f),
                size = Size(w * 0.26f, w * 0.16f),
            )

            when (stage) {
                CompanionStage.SEED -> {
                    // Semente encaixada no corpo.
                    drawOval(
                        color = Color.Black.copy(alpha = 0.28f),
                        topLeft = Offset(cx - w * 0.075f, bodyCenter.y + w * 0.03f),
                        size = Size(w * 0.15f, w * 0.22f),
                    )
                    drawOval(
                        color = Color.White.copy(alpha = 0.5f),
                        topLeft = Offset(cx - w * 0.06f, bodyCenter.y + w * 0.02f),
                        size = Size(w * 0.10f, w * 0.16f),
                    )
                }
                CompanionStage.SPROUT -> {
                    // Haste + duas folhas.
                    drawLine(
                        color = accent,
                        start = Offset(cx, bodyCenter.y - w * 0.20f),
                        end = Offset(cx + w * 0.02f, bodyCenter.y - w * 0.40f),
                        strokeWidth = w * 0.045f,
                        cap = StrokeCap.Round,
                    )
                    drawLeaf(accent.copy(alpha = 0.9f), bodyCenter, w, angle = -0.55f, scale = 1f)
                    drawLeaf(accent.copy(alpha = 0.75f), bodyCenter, w, angle = 0.55f, scale = 0.8f)
                }
                else -> {
                    val tall = if (stage == CompanionStage.BLAZE || stage == CompanionStage.LEGEND) 1.12f else 1f
                    drawLeaf(accent.copy(alpha = 0.55f), bodyCenter, w, angle = -0.9f, scale = 1.05f * tall)
                    drawLeaf(accent.copy(alpha = 0.55f), bodyCenter, w, angle = 0.9f, scale = 1.0f * tall)
                    // Chama central.
                    val flame = Path().apply {
                        moveTo(cx, bodyCenter.y - w * 0.36f * tall)
                        quadraticBezierTo(cx + w * 0.20f, bodyCenter.y - w * 0.20f, cx, bodyCenter.y - w * 0.02f)
                        quadraticBezierTo(cx - w * 0.20f, bodyCenter.y - w * 0.20f, cx, bodyCenter.y - w * 0.36f * tall)
                        close()
                    }
                    drawPath(flame, color = accent.copy(alpha = 0.9f))
                    drawOval(
                        color = Color.White.copy(alpha = 0.75f),
                        topLeft = Offset(cx - w * 0.06f, bodyCenter.y - w * 0.19f),
                        size = Size(w * 0.12f, w * 0.26f),
                    )
                    if (stage == CompanionStage.LEGEND) {
                        // Coroa dourada.
                        drawCrown(cx, bodyCenter.y - w * 0.34f, w)
                    }
                }
            }

            // Olhos (abertos ou fechados conforme humor/piscada).
            val eyeY = bodyCenter.y + w * 0.02f
            val eyeR = w * 0.028f
            if (eyesClosed) {
                drawLine(
                    color = Color.Black.copy(alpha = 0.55f),
                    start = Offset(cx - w * 0.10f, eyeY),
                    end = Offset(cx - w * 0.05f, eyeY),
                    strokeWidth = eyeR * 1.1f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.55f),
                    start = Offset(cx + w * 0.05f, eyeY),
                    end = Offset(cx + w * 0.10f, eyeY),
                    strokeWidth = eyeR * 1.1f,
                    cap = StrokeCap.Round,
                )
            } else {
                drawOval(
                    color = Color.Black.copy(alpha = 0.55f),
                    topLeft = Offset(cx - w * 0.075f - eyeR * 1.15f, eyeY - eyeR * 1.5f),
                    size = Size(eyeR * 2.3f, eyeR * 3.0f),
                )
                drawOval(
                    color = Color.Black.copy(alpha = 0.55f),
                    topLeft = Offset(cx + w * 0.075f - eyeR * 1.15f, eyeY - eyeR * 1.5f),
                    size = Size(eyeR * 2.3f, eyeR * 3.0f),
                )
                drawOval(
                    color = Color.White.copy(alpha = 0.9f),
                    topLeft = Offset(cx - w * 0.07f - eyeR * 0.45f, eyeY - eyeR * 1.1f),
                    size = Size(eyeR * 0.9f, eyeR * 1.2f),
                )
                drawOval(
                    color = Color.White.copy(alpha = 0.9f),
                    topLeft = Offset(cx + w * 0.08f - eyeR * 0.45f, eyeY - eyeR * 1.1f),
                    size = Size(eyeR * 0.9f, eyeR * 1.2f),
                )
            }

            // Acessório dourado (a partir da Chama).
            if (accessoryLabel != null) {
                drawCircle(Color(0xFFFFC94D), radius = w * 0.09f, center = Offset(cx + w * 0.21f, bodyCenter.y - w * 0.28f))
                drawCircle(Color.White.copy(alpha = 0.7f), radius = w * 0.045f, center = Offset(cx + w * 0.20f, bodyCenter.y - w * 0.30f))
            }

            // Faísca da celebração (+XP flutuando) acompanha o pulinho.
            if (celebrate && hop.value > 0f) {
                drawCircle(
                    accent.copy(alpha = 0.5f * (1f - hop.value)),
                    radius = w * (0.10f + hop.value * 0.25f),
                    center = Offset(cx, cy - w * 0.30f),
                )
            }

            // Anel de evolução.
            if (ring.value > 0f) {
                drawCircle(
                    color = accent.copy(alpha = (1f - ring.value) * 0.9f),
                    radius = w * (0.20f + ring.value * 0.45f),
                    center = Offset(cx, cy),
                    style = Stroke(width = w * 0.04f),
                )
            }
        }
    }
}

/** Desenha uma folha girada em torno do centro do corpo. */
private fun DrawScope.drawLeaf(
    color: Color,
    bodyCenter: Offset,
    w: Float,
    angle: Float,
    scale: Float,
) {
    rotate(degrees = angle * 180f / PI.toFloat(), pivot = bodyCenter) {
        val path = Path().apply {
            moveTo(bodyCenter.x, bodyCenter.y - w * 0.02f * scale)
            quadraticBezierTo(bodyCenter.x + w * 0.14f * scale, bodyCenter.y - w * 0.16f * scale, bodyCenter.x, bodyCenter.y - w * 0.30f * scale)
            quadraticBezierTo(bodyCenter.x - w * 0.14f * scale, bodyCenter.y - w * 0.16f * scale, bodyCenter.x, bodyCenter.y - w * 0.02f * scale)
            close()
        }
        drawPath(path, color = color)
    }
}

private fun DrawScope.drawCrown(cx: Float, top: Float, w: Float) {
    val path = Path().apply {
        moveTo(cx - w * 0.14f, top)
        lineTo(cx - w * 0.08f, top + w * 0.08f)
        lineTo(cx - w * 0.03f, top - w * 0.04f)
        lineTo(cx + w * 0.02f, top + w * 0.08f)
        lineTo(cx + w * 0.08f, top - w * 0.04f)
        lineTo(cx + w * 0.14f, top)
        lineTo(cx + w * 0.10f, top + w * 0.12f)
        lineTo(cx - w * 0.10f, top + w * 0.12f)
        close()
    }
    drawPath(path, color = Color(0xFFFFC94D))
}


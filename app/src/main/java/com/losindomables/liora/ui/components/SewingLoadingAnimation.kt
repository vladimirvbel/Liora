package com.losindomables.liora.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Animación de carga de Liora: Una aguja cosiendo hilo sobre tela.
 */
@Composable
fun SewingLoadingAnimation(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "sewing_transition")

    // Animación 1: Mueve la línea punteada para dar el efecto de la tela avanzando hacia la izquierda
    val dashPhase by infiniteTransition.animateFloat(
        initialValue = 40f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dashPhase"
    )

    // Animación 2: Mueve la aguja de arriba hacia abajo (punzando la tela)
    val needleOffset by infiniteTransition.animateFloat(
        initialValue = -25f,
        targetValue = 25f,
        animationSpec = infiniteRepeatable(
            animation = tween(400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "needleOffset"
    )

    val threadColor = MaterialTheme.colorScheme.primary // Hilo Rosa Liora
    val needleColor = Color(0xFF9E9E9E) // Aguja gris metálica
    val bgColor = MaterialTheme.colorScheme.background

    Canvas(modifier = modifier.size(150.dp, 100.dp)) {
        val width = size.width
        val height = size.height
        val fabricY = height * 0.75f
        val needleX = width / 2f

        // 1. Dibujar Costuras (Línea de tela avanzando)
        val pathEffect = PathEffect.dashPathEffect(floatArrayOf(20f, 20f), phase = dashPhase)
        drawLine(
            color = threadColor,
            start = Offset(0f, fabricY),
            end = Offset(width, fabricY),
            strokeWidth = 6.dp.toPx(),
            pathEffect = pathEffect,
            cap = StrokeCap.Round
        )

        // 2. Dibujar Aguja (Cuerpo)
        val needleTop = (height * 0.1f) + needleOffset
        val needleBottom = (height * 0.9f) + needleOffset

        drawLine(
            color = needleColor,
            start = Offset(needleX, needleTop),
            end = Offset(needleX, needleBottom),
            strokeWidth = 6.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Ojo de la aguja (simulado con un círculo vacío del color del fondo en la parte alta)
        drawCircle(
            color = bgColor,
            radius = 1.5.dp.toPx(),
            center = Offset(needleX, needleTop + 6.dp.toPx())
        )

        // 3. Dibujar el hilo suelto conectado al ojo de la aguja
        val threadPath = Path().apply {
            moveTo(needleX - 60.dp.toPx(), needleTop - 20.dp.toPx()) // Empieza suelto
            // Hace una pequeña onda bonita
            quadraticTo(
                needleX - 20.dp.toPx(), needleTop - 40.dp.toPx(),
                needleX, needleTop + 6.dp.toPx() // Termina en el ojo
            )
        }

        drawPath(
            path = threadPath,
            color = threadColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

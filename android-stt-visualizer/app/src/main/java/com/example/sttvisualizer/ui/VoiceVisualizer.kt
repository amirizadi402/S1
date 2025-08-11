package com.example.sttvisualizer.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt
import kotlin.random.Random

@Composable
fun VoiceVisualizer(
    modifier: Modifier = Modifier,
    decibels: Float,
    barsCount: Int = 36,
) {
    val gradientColors = listOf(
        MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.9f),
        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.9f),
    )

    BoxWithConstraints(modifier) {
        val containerHeight = this.maxHeight
        val barMaxHeight = containerHeight
        val barMinHeight = 4.dp

        val weights = remember { List(barsCount) { 0.5f + Random.nextFloat() * 0.8f } }
        val targets = remember { mutableStateListOf<Dp>().apply { repeat(barsCount) { add(barMinHeight) } } }
        val updatedDb by rememberUpdatedState(decibels)

        LaunchedEffect(updatedDb, containerHeight) {
            // onRmsChanged is typically in 0..12 dB. Normalize and apply a gentle curve
            val normalizedLinear = (updatedDb / 12f).coerceIn(0f, 1f)
            val normalized = sqrt(normalizedLinear)
            for (i in 0 until barsCount) {
                val variability = weights[i]
                val target = (barMinHeight + (barMaxHeight - barMinHeight) * normalized * variability)
                targets[i] = target
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(containerHeight),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0 until barsCount) {
                val heightAnimated by animateDpAsState(
                    targetValue = targets[i],
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    ),
                    label = "barHeight"
                )
                Bar(
                    height = heightAnimated,
                    width = 6.dp,
                    colors = gradientColors
                )
            }
        }
    }
}

@Composable
private fun Bar(height: Dp, width: Dp, colors: List<Color>) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(MaterialTheme.shapes.extraSmall)
            .background(Brush.verticalGradient(colors))
    )
}
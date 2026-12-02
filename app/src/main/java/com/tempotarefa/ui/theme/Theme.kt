package com.tempotarefa.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.tempotarefa.domain.TemaCustomizado
import com.tempotarefa.domain.TemasPadrao

private fun parseColorOrDefault(hex: String, fallback: Color): Color {
    val limpo = hex.trim().removePrefix("#")
    return runCatching {
        val valor = limpo.toLong(16)
        when (limpo.length) {
            6 -> Color(0xFF000000 or valor)
            8 -> Color(valor)
            else -> fallback
        }
    }.getOrDefault(fallback)
}

private fun Typography.comFonte(fontFamily: FontFamily): Typography = copy(
    displayLarge = displayLarge.copy(fontFamily = fontFamily),
    displayMedium = displayMedium.copy(fontFamily = fontFamily),
    displaySmall = displaySmall.copy(fontFamily = fontFamily),
    headlineLarge = headlineLarge.copy(fontFamily = fontFamily),
    headlineMedium = headlineMedium.copy(fontFamily = fontFamily),
    headlineSmall = headlineSmall.copy(fontFamily = fontFamily),
    titleLarge = titleLarge.copy(fontFamily = fontFamily),
    titleMedium = titleMedium.copy(fontFamily = fontFamily),
    titleSmall = titleSmall.copy(fontFamily = fontFamily),
    bodyLarge = bodyLarge.copy(fontFamily = fontFamily),
    bodyMedium = bodyMedium.copy(fontFamily = fontFamily),
    bodySmall = bodySmall.copy(fontFamily = fontFamily),
    labelLarge = labelLarge.copy(fontFamily = fontFamily),
    labelMedium = labelMedium.copy(fontFamily = fontFamily),
    labelSmall = labelSmall.copy(fontFamily = fontFamily)
)

@Composable
fun TempoTarefaTheme(
    tema: TemaCustomizado = TemasPadrao.CLARO,
    content: @Composable () -> Unit
) {
    val primary = parseColorOrDefault(tema.primaryHex, Purple40)
    val secondary = parseColorOrDefault(tema.secondaryHex, PurpleGrey40)
    val background = parseColorOrDefault(tema.backgroundHex, Color(0xFFFFFBFE))
    val surface = parseColorOrDefault(tema.surfaceHex, Color(0xFFF3EDF7))
    val onBackground = parseColorOrDefault(tema.onBackgroundHex, Color(0xFF1C1B1F))
    val onSurface = parseColorOrDefault(tema.onSurfaceHex, Color(0xFF1C1B1F))

    val colorScheme = if (tema.escuro) {
        darkColorScheme(
            primary = primary,
            onPrimary = background,
            primaryContainer = surface,
            onPrimaryContainer = primary,
            secondary = secondary,
            secondaryContainer = surface,
            onSecondaryContainer = onSurface,
            background = background,
            onBackground = onBackground,
            surface = background,
            onSurface = onSurface,
            onSurfaceVariant = onSurface.copy(alpha = 0.72f),
            outlineVariant = onSurface.copy(alpha = 0.22f),
            surfaceContainerLow = surface
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = surface,
            onPrimaryContainer = primary,
            secondary = secondary,
            secondaryContainer = surface,
            onSecondaryContainer = onSurface,
            background = background,
            onBackground = onBackground,
            surface = background,
            onSurface = onSurface,
            onSurfaceVariant = onSurface.copy(alpha = 0.72f),
            outlineVariant = onSurface.copy(alpha = 0.22f),
            surfaceContainerLow = surface
        )
    }

    val raio = tema.cornerRadiusDp.coerceIn(0, 32).dp
    val shapes = Shapes(
        extraSmall = RoundedCornerShape(raio),
        small = RoundedCornerShape(raio),
        medium = RoundedCornerShape(raio),
        large = RoundedCornerShape(raio),
        extraLarge = RoundedCornerShape(raio)
    )

    val tipografia = if (tema.fonteMonoespacada) {
        Typography.comFonte(FontFamily.Monospace)
    } else {
        Typography
    }

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = shapes,
        typography = tipografia,
        content = content
    )
}

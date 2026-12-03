package com.tempotarefa.domain

data class TemaCustomizado(
    val id: String,
    val nome: String,
    val escuro: Boolean,
    val primaryHex: String,
    val secondaryHex: String,
    val backgroundHex: String,
    val surfaceHex: String,
    val onBackgroundHex: String,
    val onSurfaceHex: String,
    val cornerRadiusDp: Int = 12,
    val fonteMonoespacada: Boolean = false,
    val importado: Boolean = false
)

object TemasPadrao {
    val AZUL_TERRA = TemaCustomizado(
        id = "azul_terra",
        nome = "Azul Terra",
        escuro = false,
        primaryHex = "#1D6FA5",
        secondaryHex = "#2E8B8B",
        backgroundHex = "#F4F9FD",
        surfaceHex = "#E4F0F9",
        onBackgroundHex = "#0F1E2E",
        onSurfaceHex = "#0F1E2E",
        cornerRadiusDp = 12,
        fonteMonoespacada = false
    )

    val AZUL_COSMICO = TemaCustomizado(
        id = "azul_cosmico",
        nome = "Azul Cósmico",
        escuro = true,
        primaryHex = "#60A5FA",
        secondaryHex = "#818CF8",
        backgroundHex = "#070B1A",
        surfaceHex = "#111936",
        onBackgroundHex = "#E6EEFF",
        onSurfaceHex = "#DCE7FF",
        cornerRadiusDp = 12,
        fonteMonoespacada = false
    )

    val CLARO = AZUL_TERRA
    val ESCURO = AZUL_COSMICO

    val TERMINAL = TemaCustomizado(
        id = "terminal_linux",
        nome = "Terminal (Linux)",
        escuro = true,
        primaryHex = "#00FF41",
        secondaryHex = "#22C55E",
        backgroundHex = "#0A0A0A",
        surfaceHex = "#121512",
        onBackgroundHex = "#D4FFD8",
        onSurfaceHex = "#C2F5C8",
        cornerRadiusDp = 0,
        fonteMonoespacada = true
    )

    val ROSA_MORANGO = TemaCustomizado(
        id = "rosa_morango",
        nome = "Rosa Morango",
        escuro = false,
        primaryHex = "#E11D48",
        secondaryHex = "#F472B6",
        backgroundHex = "#FFF5F7",
        surfaceHex = "#FFE4E9",
        onBackgroundHex = "#3B0A1A",
        onSurfaceHex = "#3B0A1A",
        cornerRadiusDp = 20,
        fonteMonoespacada = false
    )

    val TODOS = listOf(AZUL_TERRA, AZUL_COSMICO, TERMINAL, ROSA_MORANGO)

    const val MODELO_JSON = """{
  "nome": "Meu Tema",
  "escuro": true,
  "primary": "#00FF41",
  "secondary": "#22C55E",
  "background": "#0A0A0A",
  "surface": "#121512",
  "onBackground": "#D4FFD8",
  "onSurface": "#C2F5C8",
  "cornerRadiusDp": 0,
  "fonteMonoespacada": true
}"""
}

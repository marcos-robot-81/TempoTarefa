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
    val CLARO = TemaCustomizado(
        id = "padrao_claro",
        nome = "Padrão Claro",
        escuro = false,
        primaryHex = "#6650A4",
        secondaryHex = "#625B71",
        backgroundHex = "#FFFBFE",
        surfaceHex = "#F3EDF7",
        onBackgroundHex = "#1C1B1F",
        onSurfaceHex = "#1C1B1F",
        cornerRadiusDp = 12,
        fonteMonoespacada = false
    )

    val ESCURO = TemaCustomizado(
        id = "padrao_escuro",
        nome = "Padrão Escuro",
        escuro = true,
        primaryHex = "#D0BCFF",
        secondaryHex = "#CCC2DC",
        backgroundHex = "#141218",
        surfaceHex = "#211F26",
        onBackgroundHex = "#E6E0E9",
        onSurfaceHex = "#E6E0E9",
        cornerRadiusDp = 12,
        fonteMonoespacada = false
    )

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

    val TODOS = listOf(CLARO, ESCURO, TERMINAL, ROSA_MORANGO)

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

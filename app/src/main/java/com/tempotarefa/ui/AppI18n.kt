package com.tempotarefa.ui

import androidx.compose.runtime.compositionLocalOf
import com.tempotarefa.domain.DiaDaSemana
import com.tempotarefa.domain.Tarefa
import com.tempotarefa.domain.TipoRepeticao
import java.util.Locale

enum class IdiomaApp(val codigo: String) {
    SISTEMA("system"),
    PORTUGUES("pt"),
    INGLES("en");

    companion object {
        fun fromCodigo(codigo: String?): IdiomaApp =
            entries.firstOrNull { it.codigo == codigo } ?: SISTEMA
    }
}

fun resolverEhIngles(idioma: IdiomaApp): Boolean = when (idioma) {
    IdiomaApp.PORTUGUES -> false
    IdiomaApp.INGLES -> true
    IdiomaApp.SISTEMA -> !Locale.getDefault().language.lowercase(Locale.ROOT).startsWith("pt")
}

val LocalEhIngles = compositionLocalOf { false }

/** Helper compacto: retorna o texto em inglês quando o idioma ativo for EN, ou em português quando for PT. */
fun t(en: Boolean, pt: String, enText: String): String = if (en) enText else pt

fun DiaDaSemana.siglaLocalizada(en: Boolean): String = if (!en) sigla else when (this) {
    DiaDaSemana.SEGUNDA -> "Mon"
    DiaDaSemana.TERCA -> "Tue"
    DiaDaSemana.QUARTA -> "Wed"
    DiaDaSemana.QUINTA -> "Thu"
    DiaDaSemana.SEXTA -> "Fri"
    DiaDaSemana.SABADO -> "Sat"
    DiaDaSemana.DOMINGO -> "Sun"
}

fun DiaDaSemana.nomeCompletoLocalizado(en: Boolean): String = if (!en) nomeCompleto else when (this) {
    DiaDaSemana.SEGUNDA -> "Monday"
    DiaDaSemana.TERCA -> "Tuesday"
    DiaDaSemana.QUARTA -> "Wednesday"
    DiaDaSemana.QUINTA -> "Thursday"
    DiaDaSemana.SEXTA -> "Friday"
    DiaDaSemana.SABADO -> "Saturday"
    DiaDaSemana.DOMINGO -> "Sunday"
}

fun Tarefa.descricaoRepeticaoLocalizada(en: Boolean): String = when (tipoRepeticao) {
    TipoRepeticao.NENHUMA -> ""
    TipoRepeticao.DIARIA -> t(en, "Todos os dias", "Every day")
    TipoRepeticao.DIAS_SEMANA -> {
        val ordenados = DiaDaSemana.entries.filter { it in diasRepeticao }
        if (ordenados.size == 7) t(en, "Todos os dias", "Every day")
        else ordenados.joinToString(", ") { it.siglaLocalizada(en) }
    }
}

fun nomesMesesLocalizados(en: Boolean): List<String> = if (!en) {
    listOf(
        "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
        "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
    )
} else {
    listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
}

fun letrasSemanaLocalizadas(en: Boolean): List<String> = if (!en) {
    listOf("D", "S", "T", "Q", "Q", "S", "S")
} else {
    listOf("S", "M", "T", "W", "T", "F", "S")
}

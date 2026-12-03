package com.tempotarefa.domain

enum class DiaDaSemana(val sigla: String, val nomeCompleto: String, val calendarDayOfWeek: Int) {
    SEGUNDA("Seg", "Segunda-feira", 2),
    TERCA("Ter", "Terça-feira", 3),
    QUARTA("Qua", "Quarta-feira", 4),
    QUINTA("Qui", "Quinta-feira", 5),
    SEXTA("Sex", "Sexta-feira", 6),
    SABADO("Sáb", "Sábado", 7),
    DOMINGO("Dom", "Domingo", 1);

    companion object {
        fun fromCalendarDayOfWeek(day: Int): DiaDaSemana =
            entries.firstOrNull { it.calendarDayOfWeek == day } ?: SEGUNDA
    }
}

enum class TipoAtividade(val label: String) {
    SIMPLES("Simples"),
    COMPOSTA("Composta")
}

enum class TipoRepeticao(val label: String) {
    NENHUMA("Não repetir"),
    DIARIA("Todos os dias"),
    DIAS_SEMANA("Dias da semana")
}

data class SubAtividade(
    val id: String,
    val titulo: String,
    val ehSimples: Boolean = false,
    val hora: Int = 0,
    val minuto: Int = 0,
    val horaFim: Int = 0,
    val minutoFim: Int = 0,
    val tempoRegistradoSegundos: Long = 0L,
    val concluida: Boolean = false
) {
    fun inicioEmMinutos(): Int = hora * 60 + minuto
    fun fimEmMinutos(): Int = horaFim * 60 + minutoFim

    fun intervaloFormatado(): String =
        "${hora.toString().padStart(2, '0')}:${minuto.toString().padStart(2, '0')} – " +
            "${horaFim.toString().padStart(2, '0')}:${minutoFim.toString().padStart(2, '0')}"
}

data class Tarefa(
    val id: String,
    val titulo: String,
    val diaDaSemana: DiaDaSemana,
    val dataIso: String = "",
    val hora: Int = 0,
    val minuto: Int = 0,
    val horaFim: Int = 0,
    val minutoFim: Int = 0,
    val tipo: TipoAtividade = TipoAtividade.SIMPLES,
    val lembreteAtivo: Boolean = false,
    val tempoRegistradoSegundos: Long = 0L,
    val concluida: Boolean = false,
    val subAtividades: List<SubAtividade> = emptyList(),
    val tipoRepeticao: TipoRepeticao = TipoRepeticao.NENHUMA,
    val diasRepeticao: Set<DiaDaSemana> = emptySet(),
    val datasConcluidas: Set<String> = emptySet(),
    val datasExcluidas: Set<String> = emptySet(),
    val repetirAteIso: String? = null
) {
    fun ehRecorrente(): Boolean = tipoRepeticao != TipoRepeticao.NENHUMA

    fun ocorreNaData(alvoDataIso: String, diaSemanaAlvo: DiaDaSemana): Boolean {
        if (alvoDataIso in datasExcluidas) return false
        if (!ehRecorrente()) return dataIso == alvoDataIso
        if (dataIso.isNotBlank() && alvoDataIso < dataIso) return false
        if (!repetirAteIso.isNullOrBlank() && alvoDataIso > repetirAteIso) return false
        return when (tipoRepeticao) {
            TipoRepeticao.NENHUMA -> dataIso == alvoDataIso
            TipoRepeticao.DIARIA -> true
            TipoRepeticao.DIAS_SEMANA -> diaSemanaAlvo in diasRepeticao
        }
    }

    fun estaConcluidaNaData(alvoDataIso: String): Boolean =
        if (ehRecorrente()) alvoDataIso in datasConcluidas else concluida

    fun descricaoRepeticao(): String = when (tipoRepeticao) {
        TipoRepeticao.NENHUMA -> ""
        TipoRepeticao.DIARIA -> "Todos os dias"
        TipoRepeticao.DIAS_SEMANA -> {
            val ordenados = DiaDaSemana.entries.filter { it in diasRepeticao }
            if (ordenados.size == 7) "Todos os dias"
            else ordenados.joinToString(", ") { it.sigla }
        }
    }
    fun inicioEmMinutos(): Int = hora * 60 + minuto
    fun fimEmMinutos(): Int = horaFim * 60 + minutoFim

    fun horarioFormatado(): String =
        "${hora.toString().padStart(2, '0')}:${minuto.toString().padStart(2, '0')}"

    fun horarioFimFormatado(): String =
        "${horaFim.toString().padStart(2, '0')}:${minutoFim.toString().padStart(2, '0')}"

    fun intervaloFormatado(): String = "${horarioFormatado()} – ${horarioFimFormatado()}"

    fun dataCurtaFormatada(): String {
        val partes = dataIso.split("-")
        return if (partes.size == 3) "${partes[2]}/${partes[1]}" else diaDaSemana.sigla
    }

    fun dataCompletaFormatada(): String {
        val partes = dataIso.split("-")
        return if (partes.size == 3) {
            "${diaDaSemana.nomeCompleto} • ${partes[2]}/${partes[1]}/${partes[0]}"
        } else {
            diaDaSemana.nomeCompleto
        }
    }

    fun tempoTotalSegundos(): Long =
        tempoRegistradoSegundos + subAtividades.sumOf { it.tempoRegistradoSegundos }
}

fun intervalosConflitam(inicioA: Int, fimA: Int, inicioB: Int, fimB: Int): Boolean =
    inicioA < fimB && inicioB < fimA

fun formatarDuracao(totalSegundos: Long): String {
    val horas = totalSegundos / 3600
    val minutos = (totalSegundos % 3600) / 60
    val segundos = totalSegundos % 60
    return if (horas > 0) {
        "${horas.toString().padStart(2, '0')}:${minutos.toString().padStart(2, '0')}:${segundos.toString().padStart(2, '0')}"
    } else {
        "${minutos.toString().padStart(2, '0')}:${segundos.toString().padStart(2, '0')}"
    }
}

data class EstadoCronometro(
    val tarefaId: String,
    val subAtividadeId: String? = null,
    val rodando: Boolean = false,
    val segundosAcumulados: Long = 0L,
    val inicioRodandoMs: Long = 0L,
    val modoTemporizador: Boolean = false,
    val duracaoTemporizadorSegundos: Long = 1800L
) {
    fun segundosTotais(agoraMs: Long = System.currentTimeMillis()): Long {
        if (!rodando || inicioRodandoMs <= 0L) return segundosAcumulados
        val decorridos = ((agoraMs - inicioRodandoMs) / 1000L).coerceAtLeast(0L)
        return segundosAcumulados + decorridos
    }

    fun segundosRestantes(agoraMs: Long = System.currentTimeMillis()): Long {
        if (!modoTemporizador) return 0L
        return (duracaoTemporizadorSegundos - segundosTotais(agoraMs)).coerceAtLeast(0L)
    }
}

data class RegistroTempoDia(
    val dataIso: String,
    val tarefaId: String,
    val subAtividadeId: String? = null,
    val segundos: Long,
    val inicioMinutoDia: Int? = null,
    val fimMinutoDia: Int? = null
)

interface TarefaRepository {
    fun listarTodas(): List<Tarefa>
    fun salvarTodas(tarefas: List<Tarefa>)
    fun lerEstadoCronometro(): EstadoCronometro? = null
    fun salvarEstadoCronometro(estado: EstadoCronometro?) {}
    fun listarRegistrosTempo(): List<RegistroTempoDia> = emptyList()
    fun salvarRegistrosTempo(registros: List<RegistroTempoDia>) {}
}

interface AgendadorLembrete {
    fun agendar(tarefa: Tarefa)
    fun cancelar(tarefaId: String)
}

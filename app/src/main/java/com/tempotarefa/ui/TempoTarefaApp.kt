package com.tempotarefa.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tempotarefa.data.CronometroService
import com.tempotarefa.domain.AgendadorLembrete
import com.tempotarefa.domain.DiaDaSemana
import com.tempotarefa.domain.EstadoCronometro
import com.tempotarefa.domain.RegistroTempoDia
import com.tempotarefa.domain.SubAtividade
import com.tempotarefa.domain.Tarefa
import com.tempotarefa.domain.TarefaRepository
import com.tempotarefa.domain.TemaCustomizado
import com.tempotarefa.domain.TemasPadrao
import com.tempotarefa.domain.TipoAtividade
import com.tempotarefa.domain.TipoRepeticao
import com.tempotarefa.domain.formatarDuracao
import com.tempotarefa.domain.intervalosConflitam
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.UUID
import kotlin.math.abs

private enum class ModoVisualizacaoTempo {
    LISTA,
    GRADE_24H
}

private val PALETA_ATIVIDADES = listOf(
    Color(0xFF2563EB), // Azul
    Color(0xFF16A34A), // Verde
    Color(0xFFEA580C), // Laranja
    Color(0xFF9333EA), // Roxo
    Color(0xFFE11D48), // Rosa / Carmim
    Color(0xFF0891B2), // Ciano
    Color(0xFFCA8A04), // Âmbar
    Color(0xFF4F46E5), // Índigo
    Color(0xFF0D9488), // Teal
    Color(0xFFDC2626)  // Vermelho
)

private fun corParaAtividade(id: String): Color {
    val idx = (id.hashCode() and Int.MAX_VALUE) % PALETA_ATIVIDADES.size
    return PALETA_ATIVIDADES[idx]
}

private fun minutoDoDiaAtual(): Int {
    val cal = Calendar.getInstance()
    return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
}

private fun formatarMinutoDia(minutoDia: Int): String {
    val clamped = minutoDia.coerceIn(0, 1440)
    if (clamped >= 1440) return "23:59"
    val h = clamped / 60
    val m = clamped % 60
    return "${h.toString().padStart(2, '0')}:${m.toString().padStart(2, '0')}"
}

private enum class AbaPrincipal(val titulo: String, val iconeTexto: String) {
    TEMPO("Tempo", "📊"),
    FOCO("Foco", "⏱"),
    AGENDA("Agenda", "📅")
}

private data class AlvoFoco(
    val tarefaId: String,
    val subAtividadeId: String? = null
)

private val NOMES_MESES = listOf(
    "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
    "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
)

private fun formatarDataIso(ano: Int, mesZeroBased: Int, dia: Int): String {
    val mes = (mesZeroBased + 1).toString().padStart(2, '0')
    val diaStr = dia.toString().padStart(2, '0')
    return "$ano-$mes-$diaStr"
}

private fun formatarDataIso(cal: Calendar): String =
    formatarDataIso(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))

private fun diaDaSemanaDeIso(dataIso: String): DiaDaSemana {
    val partes = dataIso.split("-")
    if (partes.size == 3) {
        val ano = partes[0].toIntOrNull()
        val mes = partes[1].toIntOrNull()
        val dia = partes[2].toIntOrNull()
        if (ano != null && mes != null && dia != null) {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, ano)
                set(Calendar.MONTH, mes - 1)
                set(Calendar.DAY_OF_MONTH, dia)
            }
            return DiaDaSemana.fromCalendarDayOfWeek(cal.get(Calendar.DAY_OF_WEEK))
        }
    }
    return DiaDaSemana.SEGUNDA
}

private fun formatarDataIsoBrCompleta(dataIso: String, en: Boolean = false): String {
    val partes = dataIso.split("-")
    return if (partes.size == 3) {
        val diaSem = diaDaSemanaDeIso(dataIso)
        if (en) {
            "${diaSem.nomeCompletoLocalizado(true)} • ${partes[1]}/${partes[2]}/${partes[0]}"
        } else {
            "${diaSem.nomeCompleto} • ${partes[2]}/${partes[1]}/${partes[0]}"
        }
    } else {
        dataIso
    }
}

private fun formatarDataBr(cal: Calendar, en: Boolean = false): String {
    val dia = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
    val mes = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
    return if (en) "$mes/$dia" else "$dia/$mes"
}

private fun tituloDataSeletor(cal: Calendar, hojeCal: Calendar, en: Boolean = false): String {
    val isoSelecionada = formatarDataIso(cal)
    val isoHoje = formatarDataIso(hojeCal)
    if (isoSelecionada == isoHoje) {
        return "${t(en, "Hoje", "Today")} • ${formatarDataBr(cal, en)}"
    }
    val ontemCal = (hojeCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }
    if (isoSelecionada == formatarDataIso(ontemCal)) {
        return "${t(en, "Ontem", "Yesterday")} • ${formatarDataBr(cal, en)}"
    }
    val diaSemana = DiaDaSemana.fromCalendarDayOfWeek(cal.get(Calendar.DAY_OF_WEEK)).siglaLocalizada(en)
    return "$diaSemana • ${formatarDataBr(cal, en)}/${cal.get(Calendar.YEAR)}"
}

private fun encontrarAlvoParaAgora(tarefas: List<Tarefa>, hojeIso: String = formatarDataIso(Calendar.getInstance())): AlvoFoco? {
    val diaHoje = diaDaSemanaDeIso(hojeIso)
    val tarefasHoje = tarefas.filter { it.ocorreNaData(hojeIso, diaHoje) }
    if (tarefasHoje.isEmpty()) return null
    val agora = Calendar.getInstance()
    val minutosAgora = agora.get(Calendar.HOUR_OF_DAY) * 60 + agora.get(Calendar.MINUTE)

    val compostasHoje = tarefasHoje.filter {
        it.tipo == TipoAtividade.COMPOSTA && !it.estaConcluidaNaData(hojeIso)
    }
    if (compostasHoje.isNotEmpty()) {
        val tarefaAtual = compostasHoje.firstOrNull {
            minutosAgora in it.inicioEmMinutos()..it.fimEmMinutos()
        } ?: compostasHoje
            .filter { it.inicioEmMinutos() <= minutosAgora }
            .maxByOrNull { it.inicioEmMinutos() }
            ?: compostasHoje.minByOrNull { abs(it.inicioEmMinutos() - minutosAgora) }

        if (tarefaAtual != null) {
            val subAtual = tarefaAtual.subAtividades.firstOrNull {
                !it.concluida && minutosAgora in it.inicioEmMinutos()..it.fimEmMinutos()
            } ?: tarefaAtual.subAtividades.firstOrNull { !it.concluida }
            return AlvoFoco(tarefaAtual.id, subAtual?.id)
        }
    }

    val pendenteHoje = tarefasHoje.firstOrNull { !it.estaConcluidaNaData(hojeIso) } ?: tarefasHoje.first()
    return AlvoFoco(pendenteHoje.id, pendenteHoje.subAtividades.firstOrNull()?.id)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TempoTarefaApp(
    repository: TarefaRepository,
    agendador: AgendadorLembrete,
    tarefaInicialId: String? = null,
    temasDisponiveis: List<TemaCustomizado> = TemasPadrao.TODOS,
    temaAtual: TemaCustomizado = TemasPadrao.CLARO,
    idiomaAtual: IdiomaApp = IdiomaApp.SISTEMA,
    onSelecionarIdioma: (IdiomaApp) -> Unit = {},
    mensagemTema: String? = null,
    onSelecionarTema: (TemaCustomizado) -> Unit = {},
    onImportarTemaJson: () -> Unit = {},
    onExcluirTemaImportado: (TemaCustomizado) -> Unit = {},
    onAssistirAnuncioApoio: (onRecompensa: () -> Unit, onMensagem: (String) -> Unit) -> Unit = { onRecompensa, onMensagem ->
        onRecompensa()
        onMensagem("Obrigado pelo apoio!")
    }
) {
    val en = resolverEhIngles(idiomaAtual)
    CompositionLocalProvider(LocalEhIngles provides en) {
        TempoTarefaAppConteudo(
            repository = repository,
            agendador = agendador,
            tarefaInicialId = tarefaInicialId,
            temasDisponiveis = temasDisponiveis,
            temaAtual = temaAtual,
            idiomaAtual = idiomaAtual,
            onSelecionarIdioma = onSelecionarIdioma,
            mensagemTema = mensagemTema,
            onSelecionarTema = onSelecionarTema,
            onImportarTemaJson = onImportarTemaJson,
            onExcluirTemaImportado = onExcluirTemaImportado,
            onAssistirAnuncioApoio = onAssistirAnuncioApoio
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TempoTarefaAppConteudo(
    repository: TarefaRepository,
    agendador: AgendadorLembrete,
    tarefaInicialId: String? = null,
    temasDisponiveis: List<TemaCustomizado> = TemasPadrao.TODOS,
    temaAtual: TemaCustomizado = TemasPadrao.CLARO,
    idiomaAtual: IdiomaApp = IdiomaApp.SISTEMA,
    onSelecionarIdioma: (IdiomaApp) -> Unit = {},
    mensagemTema: String? = null,
    onSelecionarTema: (TemaCustomizado) -> Unit = {},
    onImportarTemaJson: () -> Unit = {},
    onExcluirTemaImportado: (TemaCustomizado) -> Unit = {},
    onAssistirAnuncioApoio: (onRecompensa: () -> Unit, onMensagem: (String) -> Unit) -> Unit
) {
    val en = LocalEhIngles.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hojeIsoAtual by remember { mutableStateOf(formatarDataIso(Calendar.getInstance())) }

    var tarefas by remember { mutableStateOf(repository.listarTodas()) }
    var registrosTempo by remember {
        val salvos = repository.listarRegistrosTempo()
        val iniciais = if (salvos.isNotEmpty()) {
            salvos
        } else {
            buildList {
                tarefas.forEach { t ->
                    val dataReg = t.dataIso.ifBlank { hojeIsoAtual }
                    if (t.tempoRegistradoSegundos > 0L) {
                        add(RegistroTempoDia(dataReg, t.id, null, t.tempoRegistradoSegundos))
                    }
                    t.subAtividades.forEach { s ->
                        if (s.tempoRegistradoSegundos > 0L) {
                            add(RegistroTempoDia(dataReg, t.id, s.id, s.tempoRegistradoSegundos))
                        }
                    }
                }
            }.also {
                if (it.isNotEmpty()) repository.salvarRegistrosTempo(it)
            }
        }
        mutableStateOf(iniciais)
    }
    val estadoInicialCronometro = remember {
        repository.lerEstadoCronometro()?.takeIf { salvo ->
            salvo.modoTemporizador || tarefas.any { it.id == salvo.tarefaId }
        }
    }
    var abaAtual by remember { mutableStateOf(AbaPrincipal.FOCO) }
    var dataSelecionadaAgendaIso by remember { mutableStateOf(hojeIsoAtual) }
    val diaSelecionadoAgenda = remember(dataSelecionadaAgendaIso) {
        diaDaSemanaDeIso(dataSelecionadaAgendaIso)
    }
    var mostrarDialogNovaTarefa by remember { mutableStateOf(false) }
    var mostrarDialogCopiarDia by remember { mutableStateOf(false) }
    var tarefaParaCopiar by remember { mutableStateOf<Tarefa?>(null) }
    var mensagemAgenda by remember { mutableStateOf<String?>(null) }
    var tarefaEditando by remember { mutableStateOf<Tarefa?>(null) }
    var tarefaCompostaAbertaId by remember { mutableStateOf<String?>(null) }
    var mostrarConfiguracoes by remember { mutableStateOf(false) }
    var modoVisualizacaoTempo by remember { mutableStateOf(ModoVisualizacaoTempo.LISTA) }

    var modoTemporizador by remember {
        mutableStateOf(estadoInicialCronometro?.modoTemporizador ?: false)
    }
    var duracaoTemporizadorSegundos by remember {
        mutableLongStateOf(estadoInicialCronometro?.duracaoTemporizadorSegundos ?: 1800L)
    }
    var mensagemTemporizador by remember { mutableStateOf<String?>(null) }

    var alvoSelecionado by remember {
        mutableStateOf(
            when {
                estadoInicialCronometro != null && estadoInicialCronometro.tarefaId.isNotBlank() &&
                    (estadoInicialCronometro.rodando || estadoInicialCronometro.segundosAcumulados > 0L) ->
                    AlvoFoco(estadoInicialCronometro.tarefaId, estadoInicialCronometro.subAtividadeId)
                tarefaInicialId != null -> AlvoFoco(tarefaInicialId)
                else -> encontrarAlvoParaAgora(tarefas, hojeIsoAtual)
            }
        )
    }

    var cronometroRodando by remember { mutableStateOf(estadoInicialCronometro?.rodando ?: false) }
    var segundosAcumulados by remember { mutableLongStateOf(estadoInicialCronometro?.segundosAcumulados ?: 0L) }
    var inicioRodandoMs by remember { mutableLongStateOf(estadoInicialCronometro?.inicioRodandoMs ?: 0L) }
    var segundosSessao by remember {
        mutableLongStateOf(estadoInicialCronometro?.segundosTotais() ?: 0L)
    }

    fun atualizarTarefas(novaLista: List<Tarefa>) {
        tarefas = novaLista
        repository.salvarTodas(novaLista)
    }

    fun registrarTempoNoDia(alvo: AlvoFoco, segundos: Long) {
        if (segundos <= 0L) return
        val agora = Calendar.getInstance()
        val hojeIso = formatarDataIso(agora)
        val fimMin = (agora.get(Calendar.HOUR_OF_DAY) * 60 + agora.get(Calendar.MINUTE)).coerceIn(1, 1440)
        val duracaoMin = ((segundos + 59L) / 60L).toInt().coerceAtLeast(1)
        val inicioMin = (fimMin - duracaoMin).coerceIn(0, (fimMin - 1).coerceAtLeast(0))

        val novosRegistros = registrosTempo + RegistroTempoDia(
            dataIso = hojeIso,
            tarefaId = alvo.tarefaId,
            subAtividadeId = alvo.subAtividadeId,
            segundos = segundos,
            inicioMinutoDia = inicioMin,
            fimMinutoDia = fimMin
        )
        registrosTempo = novosRegistros
        repository.salvarRegistrosTempo(novosRegistros)
    }

    fun tituloParaAlvo(alvo: AlvoFoco?): String {
        if (alvo == null) return "Temporizador"
        val tarefa = tarefas.firstOrNull { it.id == alvo.tarefaId } ?: return "Temporizador"
        val sub = alvo.subAtividadeId?.let { subId ->
            tarefa.subAtividades.firstOrNull { it.id == subId }
        }
        return if (sub != null) "${tarefa.titulo} • ${sub.titulo}" else tarefa.titulo
    }

    fun calcularSegundosAtuais(): Long {
        if (!cronometroRodando || inicioRodandoMs <= 0L) return segundosAcumulados
        val decorridos = ((System.currentTimeMillis() - inicioRodandoMs) / 1000L).coerceAtLeast(0L)
        return segundosAcumulados + decorridos
    }

    fun zerarCronometro() {
        cronometroRodando = false
        segundosAcumulados = 0L
        inicioRodandoMs = 0L
        segundosSessao = 0L
        repository.salvarEstadoCronometro(null)
        CronometroService.parar(context)
    }

    fun persistirTempoDeAlvo(alvo: AlvoFoco?, segundosParaSalvar: Long) {
        if (alvo == null || segundosParaSalvar <= 0L) return
        if (tarefas.none { it.id == alvo.tarefaId }) return
        val atualizadas = tarefas.map { tarefa ->
            if (tarefa.id != alvo.tarefaId) {
                tarefa
            } else if (alvo.subAtividadeId == null) {
                tarefa.copy(tempoRegistradoSegundos = tarefa.tempoRegistradoSegundos + segundosParaSalvar)
            } else {
                tarefa.copy(
                    subAtividades = tarefa.subAtividades.map { sub ->
                        if (sub.id == alvo.subAtividadeId) {
                            sub.copy(tempoRegistradoSegundos = sub.tempoRegistradoSegundos + segundosParaSalvar)
                        } else sub
                    }
                )
            }
        }
        atualizarTarefas(atualizadas)
        registrarTempoNoDia(alvo, segundosParaSalvar)
    }

    fun salvarTempoAtual() {
        val totalFinal = calcularSegundosAtuais()
        val salvoEfetivo = if (modoTemporizador) {
            totalFinal.coerceAtMost(duracaoTemporizadorSegundos)
        } else {
            totalFinal
        }
        persistirTempoDeAlvo(alvoSelecionado, salvoEfetivo)
        zerarCronometro()
    }

    fun alternarCronometro() {
        val alvo = alvoSelecionado
        if (!modoTemporizador && alvo == null) return
        mensagemTemporizador = null

        if (cronometroRodando) {
            val totalAtual = calcularSegundosAtuais()
            if (modoTemporizador) {
                val trechoRodado = (totalAtual - segundosAcumulados).coerceAtLeast(0L)
                persistirTempoDeAlvo(alvo, trechoRodado)
                val acumuladoLimitado = totalAtual.coerceAtMost(duracaoTemporizadorSegundos)
                segundosAcumulados = acumuladoLimitado
                segundosSessao = acumuladoLimitado
                inicioRodandoMs = 0L
                cronometroRodando = false
                repository.salvarEstadoCronometro(
                    EstadoCronometro(
                        tarefaId = alvo?.tarefaId.orEmpty(),
                        subAtividadeId = alvo?.subAtividadeId,
                        rodando = false,
                        segundosAcumulados = acumuladoLimitado,
                        inicioRodandoMs = 0L,
                        modoTemporizador = true,
                        duracaoTemporizadorSegundos = duracaoTemporizadorSegundos
                    )
                )
                CronometroService.parar(context)
            } else {
                // No modo cronômetro crescente: pausar já salva automaticamente e zera a sessão
                persistirTempoDeAlvo(alvo, totalAtual)
                zerarCronometro()
            }
        } else {
            if (modoTemporizador && segundosAcumulados >= duracaoTemporizadorSegundos) {
                segundosAcumulados = 0L
                segundosSessao = 0L
            }
            val agoraMs = System.currentTimeMillis()
            inicioRodandoMs = agoraMs
            cronometroRodando = true
            repository.salvarEstadoCronometro(
                EstadoCronometro(
                    tarefaId = alvo?.tarefaId.orEmpty(),
                    subAtividadeId = alvo?.subAtividadeId,
                    rodando = true,
                    segundosAcumulados = segundosAcumulados,
                    inicioRodandoMs = agoraMs,
                    modoTemporizador = modoTemporizador,
                    duracaoTemporizadorSegundos = duracaoTemporizadorSegundos
                )
            )
            val segundosNotificacao = if (modoTemporizador) {
                (duracaoTemporizadorSegundos - segundosAcumulados).coerceAtLeast(0L)
            } else {
                segundosAcumulados
            }
            CronometroService.iniciar(
                context = context,
                tarefaId = alvo?.tarefaId.orEmpty(),
                titulo = tituloParaAlvo(alvo),
                segundosAtuais = segundosNotificacao,
                contagemRegressiva = modoTemporizador
            )
        }
    }

    LaunchedEffect(cronometroRodando, inicioRodandoMs, segundosAcumulados, modoTemporizador, duracaoTemporizadorSegundos) {
        if (cronometroRodando && inicioRodandoMs > 0L) {
            while (true) {
                val atual = calcularSegundosAtuais()
                if (modoTemporizador && atual >= duracaoTemporizadorSegundos) {
                    val trechoRestante = (duracaoTemporizadorSegundos - segundosAcumulados).coerceAtLeast(0L)
                    persistirTempoDeAlvo(alvoSelecionado, trechoRestante)
                    val nomeAviso = tituloParaAlvo(alvoSelecionado)
                    zerarCronometro()
                    mensagemTemporizador = "Tempo esgotado! ($nomeAviso)"
                    CronometroService.notificarFimTemporizador(context, nomeAviso)
                    break
                }
                segundosSessao = atual
                delay(500L)
            }
        } else {
            segundosSessao = segundosAcumulados
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val novoHoje = formatarDataIso(Calendar.getInstance())
                if (novoHoje != hojeIsoAtual) {
                    val hojeAntigo = hojeIsoAtual
                    hojeIsoAtual = novoHoje
                    if (dataSelecionadaAgendaIso == hojeAntigo) {
                        dataSelecionadaAgendaIso = novoHoje
                    }
                    if (!cronometroRodando && segundosAcumulados == 0L) {
                        alvoSelecionado = encontrarAlvoParaAgora(tarefas, novoHoje)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(tarefas, hojeIsoAtual) {
        val atual = alvoSelecionado
        val diaHoje = diaDaSemanaDeIso(hojeIsoAtual)
        val tarefaEncontrada = atual?.let { a -> tarefas.firstOrNull { it.id == a.tarefaId } }
        val sessaoAtiva = cronometroRodando || segundosAcumulados > 0L
        if (tarefaEncontrada == null) {
            alvoSelecionado = encontrarAlvoParaAgora(tarefas, hojeIsoAtual)
        } else if (!sessaoAtiva && !tarefaEncontrada.ocorreNaData(hojeIsoAtual, diaHoje)) {
            alvoSelecionado = encontrarAlvoParaAgora(tarefas, hojeIsoAtual)
        } else if (atual.subAtividadeId != null) {
            if (tarefaEncontrada.subAtividades.none { it.id == atual.subAtividadeId }) {
                alvoSelecionado = AlvoFoco(tarefaEncontrada.id, null)
            }
        }
    }

    if (mostrarConfiguracoes) {
        TelaConfiguracoes(
            temasDisponiveis = temasDisponiveis,
            temaAtual = temaAtual,
            idiomaAtual = idiomaAtual,
            onSelecionarIdioma = onSelecionarIdioma,
            mensagemTema = mensagemTema,
            onSelecionarTema = onSelecionarTema,
            onImportarTemaJson = onImportarTemaJson,
            onExcluirTemaImportado = onExcluirTemaImportado,
            onAssistirAnuncioApoio = onAssistirAnuncioApoio,
            onVoltar = { mostrarConfiguracoes = false }
        )
        return
    }

    val tarefaCompostaAberta = tarefas.firstOrNull { it.id == tarefaCompostaAbertaId }
    if (tarefaCompostaAberta != null) {
        TelaDetalhesEvento(
            tarefa = tarefaCompostaAberta,
            onVoltar = { tarefaCompostaAbertaId = null },
            onAdicionarSubAtividade = { tituloSub, ehSimples, hIni, mIni, hFim, mFim ->
                val novaSub = SubAtividade(
                    id = UUID.randomUUID().toString(),
                    titulo = tituloSub.trim(),
                    ehSimples = ehSimples,
                    hora = if (ehSimples) 0 else hIni,
                    minuto = if (ehSimples) 0 else mIni,
                    horaFim = if (ehSimples) 0 else hFim,
                    minutoFim = if (ehSimples) 0 else mFim
                )
                val atualizadas = tarefas.map {
                    if (it.id == tarefaCompostaAberta.id) {
                        it.copy(
                            subAtividades = (it.subAtividades + novaSub)
                                .sortedWith(
                                    compareBy<SubAtividade> { s -> s.ehSimples }
                                        .thenBy { s -> s.inicioEmMinutos() }
                                )
                        )
                    } else it
                }
                atualizarTarefas(atualizadas)
            },
            onAlternarSubConcluida = { subId, marcada ->
                val atualizadas = tarefas.map {
                    if (it.id == tarefaCompostaAberta.id) {
                        it.copy(
                            subAtividades = it.subAtividades.map { s ->
                                if (s.id == subId) s.copy(concluida = marcada) else s
                            }
                        )
                    } else it
                }
                atualizarTarefas(atualizadas)
            },
            onExcluirSubAtividade = { subId ->
                if (alvoSelecionado == AlvoFoco(tarefaCompostaAberta.id, subId)) {
                    zerarCronometro()
                }
                val atualizadas = tarefas.map {
                    if (it.id == tarefaCompostaAberta.id) {
                        it.copy(subAtividades = it.subAtividades.filterNot { s -> s.id == subId })
                    } else it
                }
                atualizarTarefas(atualizadas)
            },
            onFocarSubAtividade = { subId ->
                val novoAlvo = AlvoFoco(tarefaCompostaAberta.id, subId)
                if (novoAlvo != alvoSelecionado) {
                    salvarTempoAtual()
                    alvoSelecionado = novoAlvo
                }
                tarefaCompostaAbertaId = null
                abaAtual = AbaPrincipal.FOCO
            }
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("TempoTarefa", fontWeight = FontWeight.Bold)
                        Text(
                            text = when (abaAtual) {
                                AbaPrincipal.TEMPO -> if (modoVisualizacaoTempo == ModoVisualizacaoTempo.LISTA) {
                                    t(en, "Tempo por Atividade", "Time by Activity")
                                } else {
                                    t(en, "Mapa de 24h", "24h Time Map")
                                }
                                AbaPrincipal.FOCO -> t(en, "Modo Foco", "Focus Mode")
                                AbaPrincipal.AGENDA -> "${t(en, "Agenda", "Schedule")} • ${formatarDataIsoBrCompleta(dataSelecionadaAgendaIso, en)}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (abaAtual == AbaPrincipal.TEMPO) {
                        TextButton(
                            onClick = {
                                modoVisualizacaoTempo = if (modoVisualizacaoTempo == ModoVisualizacaoTempo.LISTA) {
                                    ModoVisualizacaoTempo.GRADE_24H
                                } else {
                                    ModoVisualizacaoTempo.LISTA
                                }
                            }
                        ) {
                            IconeModoVisualizacaoTempo(
                                modoAtual = modoVisualizacaoTempo,
                                cor = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    TextButton(onClick = { mostrarConfiguracoes = true }) {
                        Text("⚙", style = MaterialTheme.typography.titleLarge)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                AbaPrincipal.entries.forEach { aba ->
                    val selecionada = abaAtual == aba
                    val corIcone = if (selecionada) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    NavigationBarItem(
                        selected = selecionada,
                        onClick = { abaAtual = aba },
                        icon = { IconeAba(aba = aba, cor = corIcone) },
                        label = {
                            Text(
                                when (aba) {
                                    AbaPrincipal.TEMPO -> t(en, "Tempo", "Time")
                                    AbaPrincipal.FOCO -> t(en, "Foco", "Focus")
                                    AbaPrincipal.AGENDA -> t(en, "Agenda", "Schedule")
                                }
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        },
        floatingActionButton = {
            if (abaAtual == AbaPrincipal.AGENDA) {
                FloatingActionButton(
                    onClick = { mostrarDialogNovaTarefa = true },
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text("+", style = MaterialTheme.typography.headlineSmall)
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (abaAtual) {
                AbaPrincipal.TEMPO -> {
                    TelaTempoAtividades(
                        tarefas = tarefas,
                        registrosTempo = registrosTempo,
                        hojeIso = hojeIsoAtual,
                        modoVisualizacao = modoVisualizacaoTempo,
                        alvoEmAndamento = if (segundosSessao > 0) alvoSelecionado else null,
                        segundosEmAndamento = segundosSessao,
                        onIrParaFoco = { alvo ->
                            if (alvo != alvoSelecionado) {
                                salvarTempoAtual()
                                alvoSelecionado = alvo
                            }
                            abaAtual = AbaPrincipal.FOCO
                        }
                    )
                }

                AbaPrincipal.FOCO -> {
                    TelaFocoPrincipal(
                        tarefas = tarefas,
                        hojeIso = hojeIsoAtual,
                        alvoSelecionado = alvoSelecionado,
                        cronometroRodando = cronometroRodando,
                        segundosSessao = segundosSessao,
                        modoTemporizador = modoTemporizador,
                        duracaoTemporizadorSegundos = duracaoTemporizadorSegundos,
                        mensagemTemporizador = mensagemTemporizador,
                        onLimparMensagemTemporizador = { mensagemTemporizador = null },
                        onSelecionarTarefa = { novaTarefa ->
                            val novoAlvo = AlvoFoco(
                                tarefaId = novaTarefa.id,
                                subAtividadeId = novaTarefa.subAtividades.firstOrNull()?.id
                            )
                            if (novoAlvo != alvoSelecionado) {
                                if (cronometroRodando) {
                                    salvarTempoAtual()
                                } else {
                                    zerarCronometro()
                                }
                                alvoSelecionado = novoAlvo
                            }
                        },
                        onSelecionarSubAtividade = { subId ->
                            val tarefaId = alvoSelecionado?.tarefaId ?: return@TelaFocoPrincipal
                            val novoAlvo = AlvoFoco(tarefaId, subId)
                            if (novoAlvo != alvoSelecionado) {
                                if (cronometroRodando) {
                                    salvarTempoAtual()
                                } else {
                                    zerarCronometro()
                                }
                                alvoSelecionado = novoAlvo
                            }
                        },
                        onAlternarCronometro = { alternarCronometro() },
                        onAlternarModoTemporizador = {
                            if (cronometroRodando) {
                                salvarTempoAtual()
                            } else {
                                zerarCronometro()
                            }
                            mensagemTemporizador = null
                            modoTemporizador = !modoTemporizador
                        },
                        onDefinirDuracaoTemporizador = { novaDuracaoSeg ->
                            if (cronometroRodando) {
                                salvarTempoAtual()
                            } else {
                                zerarCronometro()
                            }
                            mensagemTemporizador = null
                            duracaoTemporizadorSegundos = novaDuracaoSeg.coerceIn(60L, 12L * 3600L)
                        },
                        onReiniciarTemporizador = {
                            if (cronometroRodando) {
                                val totalAtual = calcularSegundosAtuais()
                                val trecho = (totalAtual - segundosAcumulados).coerceAtLeast(0L)
                                persistirTempoDeAlvo(alvoSelecionado, trecho)
                            }
                            mensagemTemporizador = null
                            zerarCronometro()
                        },
                        onIrParaAgenda = {
                            dataSelecionadaAgendaIso = hojeIsoAtual
                            abaAtual = AbaPrincipal.AGENDA
                            mostrarDialogNovaTarefa = true
                        }
                    )
                }

                AbaPrincipal.AGENDA -> {
                    TelaAgendaCalendario(
                        tarefas = tarefas,
                        hojeIso = hojeIsoAtual,
                        dataSelecionadaIso = dataSelecionadaAgendaIso,
                        mensagemAgenda = mensagemAgenda,
                        onLimparMensagem = { mensagemAgenda = null },
                        onSelecionarDataIso = { novaDataIso ->
                            dataSelecionadaAgendaIso = novaDataIso
                            mensagemAgenda = null
                        },
                        onAbrirCopiarDia = {
                            mensagemAgenda = null
                            mostrarDialogCopiarDia = true
                        },
                        onAbrirComposta = { tarefa ->
                            tarefaCompostaAbertaId = tarefa.id
                        },
                        onIniciarFoco = { tarefa ->
                            val novoAlvo = AlvoFoco(
                                tarefaId = tarefa.id,
                                subAtividadeId = tarefa.subAtividades.firstOrNull()?.id
                            )
                            if (novoAlvo != alvoSelecionado) {
                                if (cronometroRodando) salvarTempoAtual() else zerarCronometro()
                                alvoSelecionado = novoAlvo
                            }
                            abaAtual = AbaPrincipal.FOCO
                        },
                        onAlternarConcluida = { tarefa, marcada ->
                            val atualizadas = tarefas.map {
                                if (it.id != tarefa.id) {
                                    it
                                } else if (it.ehRecorrente()) {
                                    val novasDatas = if (marcada) {
                                        it.datasConcluidas + dataSelecionadaAgendaIso
                                    } else {
                                        it.datasConcluidas - dataSelecionadaAgendaIso
                                    }
                                    it.copy(datasConcluidas = novasDatas)
                                } else {
                                    it.copy(concluida = marcada)
                                }
                            }
                            atualizarTarefas(atualizadas)
                        },
                        onEditar = { tarefa ->
                            tarefaEditando = tarefa
                        },
                        onCopiarTarefa = { tarefa ->
                            mensagemAgenda = null
                            tarefaParaCopiar = tarefa
                        }
                    )
                }
            }
        }
    }

    val tarefaParaEditar = tarefaEditando
    if (tarefaParaEditar != null) {
        val outrasCompostasNoDia = remember(tarefas, tarefaParaEditar, dataSelecionadaAgendaIso) {
            val diaSel = diaDaSemanaDeIso(dataSelecionadaAgendaIso)
            tarefas.filter {
                it.id != tarefaParaEditar.id &&
                    it.ocorreNaData(dataSelecionadaAgendaIso, diaSel) &&
                    it.tipo == TipoAtividade.COMPOSTA
            }
        }
        EditarTarefaDialog(
            tarefa = tarefaParaEditar,
            dataExibicaoIso = dataSelecionadaAgendaIso,
            outrasCompostasNoDia = outrasCompostasNoDia,
            onDismiss = { tarefaEditando = null },
            onExcluirSomenteEsteDia = {
                val atualizadas = tarefas.map {
                    if (it.id == tarefaParaEditar.id) {
                        it.copy(datasExcluidas = it.datasExcluidas + dataSelecionadaAgendaIso)
                    } else it
                }
                atualizarTarefas(atualizadas)
                val editada = atualizadas.firstOrNull { it.id == tarefaParaEditar.id }
                if (editada != null && editada.lembreteAtivo) {
                    agendador.agendar(editada)
                }
                mensagemAgenda = "Ocorrência de ${formatarDataIsoBrCompleta(dataSelecionadaAgendaIso)} removida."
                tarefaEditando = null
            },
            onPararRepeticao = {
                val editada = tarefaParaEditar.copy(
                    tipoRepeticao = TipoRepeticao.NENHUMA,
                    diasRepeticao = emptySet(),
                    dataIso = dataSelecionadaAgendaIso,
                    diaDaSemana = diaDaSemanaDeIso(dataSelecionadaAgendaIso),
                    concluida = tarefaParaEditar.estaConcluidaNaData(dataSelecionadaAgendaIso),
                    datasConcluidas = emptySet(),
                    datasExcluidas = emptySet(),
                    repetirAteIso = null
                )
                val atualizadas = tarefas.map {
                    if (it.id == editada.id) editada else it
                }
                atualizarTarefas(atualizadas)
                if (editada.lembreteAtivo) agendador.agendar(editada) else agendador.cancelar(editada.id)
                mensagemAgenda = "Repetição encerrada. A atividade ficou apenas em ${formatarDataIsoBrCompleta(dataSelecionadaAgendaIso)}."
                tarefaEditando = null
            },
            onExcluir = {
                if (alvoSelecionado?.tarefaId == tarefaParaEditar.id) {
                    zerarCronometro()
                }
                agendador.cancelar(tarefaParaEditar.id)
                atualizarTarefas(tarefas.filterNot { it.id == tarefaParaEditar.id })
                tarefaEditando = null
            },
            onCopiar = {
                tarefaEditando = null
                tarefaParaCopiar = tarefaParaEditar
            },
            onConfirm = { novoTitulo, hIni, mIni, hFim, mFim, lembrete, tipoRep, diasRep ->
                val editada = tarefaParaEditar.copy(
                    titulo = novoTitulo.trim(),
                    hora = if (tarefaParaEditar.tipo == TipoAtividade.SIMPLES) 0 else hIni,
                    minuto = if (tarefaParaEditar.tipo == TipoAtividade.SIMPLES) 0 else mIni,
                    horaFim = if (tarefaParaEditar.tipo == TipoAtividade.SIMPLES) 0 else hFim,
                    minutoFim = if (tarefaParaEditar.tipo == TipoAtividade.SIMPLES) 0 else mFim,
                    lembreteAtivo = tarefaParaEditar.tipo == TipoAtividade.COMPOSTA && lembrete,
                    tipoRepeticao = tipoRep,
                    diasRepeticao = if (tipoRep == TipoRepeticao.DIAS_SEMANA) diasRep else emptySet()
                )
                val atualizadas = tarefas.map {
                    if (it.id == editada.id) editada else it
                }
                atualizarTarefas(atualizadas)
                if (editada.lembreteAtivo) {
                    agendador.agendar(editada)
                } else {
                    agendador.cancelar(editada.id)
                }
                tarefaEditando = null
            }
        )
    }

    val alvoCopiaUnica = tarefaParaCopiar
    if (alvoCopiaUnica != null) {
        CopiarAtividadesDialog(
            tituloDialog = "Copiar \"${alvoCopiaUnica.titulo}\"",
            dataOrigemIso = dataSelecionadaAgendaIso,
            tarefasParaCopiar = listOf(alvoCopiaUnica),
            todasTarefas = tarefas,
            onDismiss = { tarefaParaCopiar = null },
            onConfirmarDestino = { dataDestinoIso ->
                val resultado = clonarTarefasParaData(
                    tarefasOrigem = listOf(alvoCopiaUnica),
                    dataDestinoIso = dataDestinoIso,
                    tarefasExistentes = tarefas
                )
                if (resultado.copiadas.isNotEmpty()) {
                    val novaLista = tarefas + resultado.copiadas
                    atualizarTarefas(novaLista)
                    resultado.copiadas.filter { it.lembreteAtivo }.forEach { agendador.agendar(it) }
                    mensagemAgenda = "Atividade copiada para ${formatarDataIsoBrCompleta(dataDestinoIso)}."
                } else {
                    mensagemAgenda = "Conflito de horário: já existe um evento nesse intervalo em ${formatarDataIsoBrCompleta(dataDestinoIso)}."
                }
                tarefaParaCopiar = null
            }
        )
    }

    if (mostrarDialogCopiarDia) {
        val tarefasDoDiaOrigem = remember(tarefas, dataSelecionadaAgendaIso) {
            val diaSel = diaDaSemanaDeIso(dataSelecionadaAgendaIso)
            tarefas.filter { it.ocorreNaData(dataSelecionadaAgendaIso, diaSel) }
        }
        CopiarAtividadesDialog(
            tituloDialog = "Copiar atividades do dia",
            dataOrigemIso = dataSelecionadaAgendaIso,
            tarefasParaCopiar = tarefasDoDiaOrigem,
            todasTarefas = tarefas,
            onDismiss = { mostrarDialogCopiarDia = false },
            onConfirmarDestino = { dataDestinoIso ->
                val resultado = clonarTarefasParaData(
                    tarefasOrigem = tarefasDoDiaOrigem,
                    dataDestinoIso = dataDestinoIso,
                    tarefasExistentes = tarefas
                )
                if (resultado.copiadas.isNotEmpty()) {
                    val novaLista = tarefas + resultado.copiadas
                    atualizarTarefas(novaLista)
                    resultado.copiadas.filter { it.lembreteAtivo }.forEach { agendador.agendar(it) }
                    mensagemAgenda = buildString {
                        append("${resultado.copiadas.size} atividade(s) copiada(s) para ${formatarDataIsoBrCompleta(dataDestinoIso)}.")
                        if (resultado.ignoradasPorConflito > 0) {
                            append(" (${resultado.ignoradasPorConflito} ignorada(s) por conflito de horário.)")
                        }
                    }
                } else {
                    mensagemAgenda = "Nenhuma atividade copiada (conflito de horário no dia de destino)."
                }
                mostrarDialogCopiarDia = false
            }
        )
    }

    if (mostrarDialogNovaTarefa) {
        val compostasDoDia = remember(tarefas, dataSelecionadaAgendaIso) {
            val diaSel = diaDaSemanaDeIso(dataSelecionadaAgendaIso)
            tarefas.filter {
                it.ocorreNaData(dataSelecionadaAgendaIso, diaSel) && it.tipo == TipoAtividade.COMPOSTA
            }
        }
        NovaTarefaDialog(
            diaInicial = diaSelecionadoAgenda,
            dataIso = dataSelecionadaAgendaIso,
            compostasExistentesNoDia = compostasDoDia,
            onDismiss = { mostrarDialogNovaTarefa = false },
            onConfirm = { titulo, dia, horaInicio, minInicio, horaFim, minFim, tipo, lembreteAtivo, tipoRep, diasRep ->
                val nova = Tarefa(
                    id = UUID.randomUUID().toString(),
                    titulo = titulo.trim(),
                    diaDaSemana = dia,
                    dataIso = dataSelecionadaAgendaIso,
                    hora = if (tipo == TipoAtividade.COMPOSTA) horaInicio else 0,
                    minuto = if (tipo == TipoAtividade.COMPOSTA) minInicio else 0,
                    horaFim = if (tipo == TipoAtividade.COMPOSTA) horaFim else 0,
                    minutoFim = if (tipo == TipoAtividade.COMPOSTA) minFim else 0,
                    tipo = tipo,
                    lembreteAtivo = tipo == TipoAtividade.COMPOSTA && lembreteAtivo,
                    tipoRepeticao = tipoRep,
                    diasRepeticao = if (tipoRep == TipoRepeticao.DIAS_SEMANA) diasRep else emptySet()
                )
                val novaLista = tarefas + nova
                atualizarTarefas(novaLista)
                if (nova.lembreteAtivo) {
                    agendador.agendar(nova)
                }
                if (alvoSelecionado == null) {
                    alvoSelecionado = encontrarAlvoParaAgora(novaLista, hojeIsoAtual)
                }
                mostrarDialogNovaTarefa = false
            }
        )
    }
}

@Composable
private fun IconeAba(aba: AbaPrincipal, cor: Color) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val stroke = 2.dp.toPx()
        when (aba) {
            AbaPrincipal.TEMPO -> {
                val barW = size.width * 0.22f
                val gap = size.width * 0.14f
                val left1 = size.width * 0.05f
                val left2 = left1 + barW + gap
                val left3 = left2 + barW + gap
                drawRoundRect(
                    color = cor,
                    topLeft = Offset(left1, size.height * 0.50f),
                    size = Size(barW, size.height * 0.45f),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
                drawRoundRect(
                    color = cor,
                    topLeft = Offset(left2, size.height * 0.20f),
                    size = Size(barW, size.height * 0.75f),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
                drawRoundRect(
                    color = cor,
                    topLeft = Offset(left3, size.height * 0.35f),
                    size = Size(barW, size.height * 0.60f),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
            }

            AbaPrincipal.FOCO -> {
                val raio = size.minDimension * 0.40f
                val centro = Offset(size.width / 2f, size.height * 0.55f)
                drawCircle(
                    color = cor,
                    radius = raio,
                    center = centro,
                    style = Stroke(width = stroke)
                )
                drawLine(
                    color = cor,
                    start = Offset(centro.x - raio * 0.35f, size.height * 0.08f),
                    end = Offset(centro.x + raio * 0.35f, size.height * 0.08f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = cor,
                    start = centro,
                    end = Offset(centro.x, centro.y - raio * 0.55f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = cor,
                    start = centro,
                    end = Offset(centro.x + raio * 0.40f, centro.y + raio * 0.15f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }

            AbaPrincipal.AGENDA -> {
                val top = size.height * 0.20f
                drawRoundRect(
                    color = cor,
                    topLeft = Offset(stroke / 2f, top),
                    size = Size(size.width - stroke, size.height - top - stroke / 2f),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                    style = Stroke(width = stroke)
                )
                drawLine(
                    color = cor,
                    start = Offset(stroke, size.height * 0.42f),
                    end = Offset(size.width - stroke, size.height * 0.42f),
                    strokeWidth = stroke
                )
                drawLine(
                    color = cor,
                    start = Offset(size.width * 0.30f, size.height * 0.08f),
                    end = Offset(size.width * 0.30f, size.height * 0.26f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = cor,
                    start = Offset(size.width * 0.70f, size.height * 0.08f),
                    end = Offset(size.width * 0.70f, size.height * 0.26f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TelaConfiguracoes(
    temasDisponiveis: List<TemaCustomizado>,
    temaAtual: TemaCustomizado,
    idiomaAtual: IdiomaApp,
    onSelecionarIdioma: (IdiomaApp) -> Unit,
    mensagemTema: String?,
    onSelecionarTema: (TemaCustomizado) -> Unit,
    onImportarTemaJson: () -> Unit,
    onExcluirTemaImportado: (TemaCustomizado) -> Unit,
    onAssistirAnuncioApoio: (onRecompensa: () -> Unit, onMensagem: (String) -> Unit) -> Unit,
    onVoltar: () -> Unit
) {
    val en = LocalEhIngles.current
    var abaConfig by remember { mutableIntStateOf(0) } // 0 = Apoio/Idioma, 1 = Temas
    var mostrarModeloJson by remember { mutableStateOf(false) }
    var apoiosAnuncio by remember { mutableIntStateOf(0) }
    var mensagemDoacao by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(t(en, "Configurações", "Settings"), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    TextButton(onClick = onVoltar) { Text(t(en, "← Voltar", "← Back")) }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryTabRow(selectedTabIndex = abaConfig) {
                Tab(
                    selected = abaConfig == 0,
                    onClick = { abaConfig = 0 },
                    text = { Text(t(en, "Geral", "General")) }
                )
                Tab(
                    selected = abaConfig == 1,
                    onClick = { abaConfig = 1 },
                    text = { Text(t(en, "Temas", "Themes")) }
                )
            }

            if (abaConfig == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = t(en, "Idioma", "Language"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        IdiomaApp.SISTEMA to t(en, "Automático", "Auto"),
                                        IdiomaApp.PORTUGUES to "Português",
                                        IdiomaApp.INGLES to "English"
                                    ).forEach { (idioma, label) ->
                                        FilterChip(
                                            selected = idiomaAtual == idioma,
                                            onClick = { onSelecionarIdioma(idioma) },
                                            modifier = Modifier.weight(1f),
                                            label = {
                                                Text(
                                                    text = label,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = t(en, "Apoie o TempoTarefa", "Support TempoTarefa"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = t(
                                        en,
                                        "Este app é gratuito e de código aberto (Apache 2.0). Você pode apoiar o desenvolvimento sem gastar nada assistindo a um anúncio voluntário.",
                                        "This app is free and open source (Apache 2.0). You can support development at no cost by watching an optional rewarded ad."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    if (mensagemDoacao != null) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            ) {
                                Text(
                                    text = mensagemDoacao!!,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = t(en, "Apoio gratuito (Anúncio)", "Free Support (Ad)"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = t(
                                        en,
                                        "Assista a um anúncio curto opcional para apoiar o projeto sem pagar nada.",
                                        "Watch an optional short ad to support the project for free."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (apoiosAnuncio > 0) {
                                    Text(
                                        text = t(
                                            en,
                                            "Apoios nesta sessão: $apoiosAnuncio",
                                            "Supports in this session: $apoiosAnuncio"
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Button(
                                    onClick = {
                                        onAssistirAnuncioApoio(
                                            { apoiosAnuncio += 1 },
                                            { msg -> mensagemDoacao = msg }
                                        )
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(t(en, "Assistir anúncio para apoiar", "Watch ad to support"))
                                }
                            }
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = t(en, "Sobre o TempoTarefa", "About TempoTarefa"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = t(
                                        en,
                                        "Código aberto • Licença Apache 2.0 • Copyright 2026 Marcos.",
                                        "Open source • Apache 2.0 License • Copyright 2026 Marcos."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (mensagemTema != null) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            ) {
                                Text(
                                    text = mensagemTema,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }

                    items(temasDisponiveis, key = { it.id }) { tema ->
                        val selecionado = tema.id == temaAtual.id
                        val nomeTemaExibido = when (tema.id) {
                            TemasPadrao.AZUL_TERRA.id -> t(en, "Azul Terra", "Earth Blue")
                            TemasPadrao.AZUL_COSMICO.id -> t(en, "Azul Cósmico", "Cosmic Blue")
                            TemasPadrao.TERMINAL.id -> t(en, "Terminal (Linux)", "Terminal (Linux)")
                            TemasPadrao.ROSA_MORANGO.id -> t(en, "Rosa Morango", "Strawberry Pink")
                            else -> tema.nome
                        }
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelecionarTema(tema) },
                            colors = CardDefaults.cardColors(
                                containerColor = if (selecionado) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = nomeTemaExibido,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = buildString {
                                            append("${t(en, "Cantos", "Corners")}: ${tema.cornerRadiusDp}dp")
                                            if (tema.fonteMonoespacada) append(" • ${t(en, "Fonte Terminal", "Monospace Font")}")
                                            if (tema.importado) append(" • ${t(en, "Importado", "Imported")}")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (tema.importado) {
                                    TextButton(onClick = { onExcluirTemaImportado(tema) }) {
                                        Text(t(en, "Excluir", "Delete"), color = MaterialTheme.colorScheme.error)
                                    }
                                }
                                if (selecionado) {
                                    Text(
                                        text = t(en, "Ativo", "Active"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onImportarTemaJson,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(t(en, "Importar .json", "Import .json"), maxLines = 1, softWrap = false)
                            }
                            OutlinedButton(
                                onClick = { mostrarModeloJson = true },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(t(en, "Ver modelo", "Template"), maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }

    if (mostrarModeloJson) {
        AlertDialog(
            onDismissRequest = { mostrarModeloJson = false },
            title = { Text(t(en, "Modelo de tema (.json)", "Theme template (.json)")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = t(
                            en,
                            "Crie um arquivo .json com este formato (cornerRadiusDp = 0 deixa quadrado, 16-24 deixa bem redondo):",
                            "Create a .json file with this format (cornerRadiusDp = 0 for sharp corners, 16-24 for rounded):"
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = TemasPadrao.MODELO_JSON,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { mostrarModeloJson = false },
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(t(en, "Fechar", "Close"))
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TelaDetalhesEvento(
    tarefa: Tarefa,
    onVoltar: () -> Unit,
    onAdicionarSubAtividade: (String, Boolean, Int, Int, Int, Int) -> Unit,
    onAlternarSubConcluida: (String, Boolean) -> Unit,
    onExcluirSubAtividade: (String) -> Unit,
    onFocarSubAtividade: (String?) -> Unit
) {
    val en = LocalEhIngles.current
    var mostrarDialogNovaSub by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(tarefa.titulo, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${formatarDataIsoBrCompleta(tarefa.dataIso, en)} • ${tarefa.intervaloFormatado()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    TextButton(onClick = onVoltar) { Text(t(en, "← Voltar", "← Back")) }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { mostrarDialogNovaSub = true },
                shape = MaterialTheme.shapes.medium
            ) {
                Text("+", style = MaterialTheme.typography.headlineSmall)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = t(en, "Tempo total no evento", "Total event time"),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            text = formatarDuracao(tarefa.tempoTotalSegundos()),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = { onFocarSubAtividade(null) },
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Text(t(en, "Focar evento", "Focus event"))
                    }
                }
            }

            if (tarefa.subAtividades.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = t(
                            en,
                            "Toque no + para adicionar atividades com horário dentro de ${tarefa.intervaloFormatado()}.",
                            "Tap + to add timed activities inside ${tarefa.intervaloFormatado()}."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tarefa.subAtividades, key = { it.id }) { sub ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = sub.concluida,
                                    onCheckedChange = { onAlternarSubConcluida(sub.id, it) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sub.titulo,
                                        style = MaterialTheme.typography.titleSmall,
                                        textDecoration = if (sub.concluida) TextDecoration.LineThrough else null
                                    )
                                    Text(
                                        text = if (sub.ehSimples) t(en, "Simples", "Simple") else sub.intervaloFormatado(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (sub.tempoRegistradoSegundos > 0) {
                                        Text(
                                            text = "${t(en, "Tempo", "Time")}: ${formatarDuracao(sub.tempoRegistradoSegundos)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                TextButton(onClick = { onExcluirSubAtividade(sub.id) }) {
                                    Text("✕", color = MaterialTheme.colorScheme.error)
                                }
                                if (!sub.ehSimples) {
                                    Button(
                                        onClick = { onFocarSubAtividade(sub.id) },
                                        shape = MaterialTheme.shapes.medium
                                    ) {
                                        Text(t(en, "Focar", "Focus"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (mostrarDialogNovaSub) {
        NovaSubAtividadeDialog(
            evento = tarefa,
            onDismiss = { mostrarDialogNovaSub = false },
            onConfirm = { titulo, ehSimples, hIni, mIni, hFim, mFim ->
                onAdicionarSubAtividade(titulo, ehSimples, hIni, mIni, hFim, mFim)
                mostrarDialogNovaSub = false
            }
        )
    }
}

@Composable
private fun NovaSubAtividadeDialog(
    evento: Tarefa,
    onDismiss: () -> Unit,
    onConfirm: (String, Boolean, Int, Int, Int, Int) -> Unit
) {
    val en = LocalEhIngles.current
    var titulo by remember { mutableStateOf("") }
    var ehSimples by remember { mutableStateOf(false) }
    var horaInicioTexto by remember { mutableStateOf("00") }
    var minInicioTexto by remember { mutableStateOf("00") }
    var horaFimTexto by remember { mutableStateOf("00") }
    var minFimTexto by remember { mutableStateOf("00") }

    val hIni = horaInicioTexto.toIntOrNull()?.takeIf { it in 0..23 }
    val mIni = minInicioTexto.toIntOrNull()?.takeIf { it in 0..59 }
    val hFim = horaFimTexto.toIntOrNull()?.takeIf { it in 0..23 }
    val mFim = minFimTexto.toIntOrNull()?.takeIf { it in 0..59 }

    val erroHorario: String? = if (!ehSimples && hIni != null && mIni != null && hFim != null && mFim != null) {
        val iniMin = hIni * 60 + mIni
        val fimMin = hFim * 60 + mFim
        when {
            fimMin <= iniMin -> t(en, "Informe um horário válido (fim maior que início).", "Enter a valid time range (end must be after start).")
            evento.subAtividades.any {
                !it.ehSimples && intervalosConflitam(iniMin, fimMin, it.inicioEmMinutos(), it.fimEmMinutos())
            } -> t(en, "Este horário conflita com outra tarefa deste evento.", "This time conflicts with another task in this event.")
            else -> null
        }
    } else null

    val podeSalvar = titulo.isNotBlank() && (
        ehSimples ||
            (hIni != null && mIni != null && hFim != null && mFim != null && erroHorario == null)
        )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(t(en, "Novo item no evento", "New item in event"))
                Text(
                    text = "${evento.titulo} (${evento.intervaloFormatado()})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = titulo,
                    onValueChange = { titulo = it },
                    label = { Text(t(en, "Nome", "Name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !ehSimples,
                        onClick = { ehSimples = false },
                        modifier = Modifier.weight(1f),
                        label = {
                            Text(
                                text = t(en, "Com horário", "Timed"),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )
                    FilterChip(
                        selected = ehSimples,
                        onClick = { ehSimples = true },
                        modifier = Modifier.weight(1f),
                        label = {
                            Text(
                                text = t(en, "Simples", "Simple"),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    )
                }
                if (!ehSimples) {
                    Text(t(en, "Início", "Start"), style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = horaInicioTexto,
                            onValueChange = { if (it.length <= 2) horaInicioTexto = it.filter(Char::isDigit) },
                            label = { Text(t(en, "Hora", "Hour")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minInicioTexto,
                            onValueChange = { if (it.length <= 2) minInicioTexto = it.filter(Char::isDigit) },
                            label = { Text("Min") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text(t(en, "Fim", "End"), style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = horaFimTexto,
                            onValueChange = { if (it.length <= 2) horaFimTexto = it.filter(Char::isDigit) },
                            label = { Text(t(en, "Hora", "Hour")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minFimTexto,
                            onValueChange = { if (it.length <= 2) minFimTexto = it.filter(Char::isDigit) },
                            label = { Text("Min") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (erroHorario != null) {
                        Text(
                            text = erroHorario,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    Text(
                        text = t(
                            en,
                            "Atividade simples: apenas nome e check (sem horário).",
                            "Simple activity: name and check only (no fixed time)."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = podeSalvar,
                shape = MaterialTheme.shapes.medium,
                onClick = {
                    onConfirm(titulo, ehSimples, hIni ?: 0, mIni ?: 0, hFim ?: 0, mFim ?: 0)
                }
            ) {
                Text(t(en, "Salvar", "Save"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(t(en, "Cancelar", "Cancel")) }
        }
    )
}

@Composable
private fun IconeModoVisualizacaoTempo(
    modoAtual: ModoVisualizacaoTempo,
    cor: Color
) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val stroke = 2.dp.toPx()
        if (modoAtual == ModoVisualizacaoTempo.LISTA) {
            // Mostra ícone de grade 2x3 para indicar "ir para Grade 24h"
            val cols = 2
            val rows = 3
            val gap = 2.5.dp.toPx()
            val cellW = (size.width - gap * (cols - 1)) / cols
            val cellH = (size.height - gap * (rows - 1)) / rows
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    drawRoundRect(
                        color = cor,
                        topLeft = Offset(c * (cellW + gap), r * (cellH + gap)),
                        size = Size(cellW, cellH),
                        cornerRadius = CornerRadius(1.5.dp.toPx()),
                        style = Stroke(width = stroke)
                    )
                }
            }
        } else {
            // Mostra ícone de lista para indicar "voltar para Lista"
            val ys = listOf(size.height * 0.20f, size.height * 0.50f, size.height * 0.80f)
            ys.forEach { y ->
                drawCircle(
                    color = cor,
                    radius = 1.6.dp.toPx(),
                    center = Offset(size.width * 0.14f, y)
                )
                drawLine(
                    color = cor,
                    start = Offset(size.width * 0.32f, y),
                    end = Offset(size.width * 0.92f, y),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private data class MiniBarraSubGrade(
    val subId: String,
    val titulo: String,
    val cor: Color,
    val inicioMin: Int,
    val fimMin: Int,
    val progresso: Float,
    val segundosFeitos: Long
)

private data class BlocoGrade24h(
    val id: String,
    val alvo: AlvoFoco,
    val titulo: String,
    val cor: Color,
    val inicioMin: Int,
    val fimMin: Int,
    val progresso: Float,
    val segundosFeitos: Long,
    val ehSimples: Boolean,
    val subBarras: List<MiniBarraSubGrade> = emptyList()
)

@Composable
private fun TelaTempoAtividades(
    tarefas: List<Tarefa>,
    registrosTempo: List<RegistroTempoDia>,
    hojeIso: String,
    modoVisualizacao: ModoVisualizacaoTempo,
    alvoEmAndamento: AlvoFoco?,
    segundosEmAndamento: Long,
    onIrParaFoco: (AlvoFoco) -> Unit
) {
    val en = LocalEhIngles.current
    val hojeCal = remember(hojeIso) {
        val partes = hojeIso.split("-")
        Calendar.getInstance().apply {
            if (partes.size == 3) {
                partes[0].toIntOrNull()?.let { set(Calendar.YEAR, it) }
                partes[1].toIntOrNull()?.let { set(Calendar.MONTH, it - 1) }
                partes[2].toIntOrNull()?.let { set(Calendar.DAY_OF_MONTH, it) }
            }
        }
    }
    var diasAtras by remember { mutableIntStateOf(0) }

    val dataSelecionadaCal = remember(hojeIso, diasAtras) {
        (hojeCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, -diasAtras)
        }
    }
    val dataSelecionadaIso = remember(hojeIso, diasAtras) { formatarDataIso(dataSelecionadaCal) }
    val ehHoje = dataSelecionadaIso == hojeIso

    val registrosDoDia = remember(registrosTempo, dataSelecionadaIso) {
        registrosTempo.filter { it.dataIso == dataSelecionadaIso }
    }

    fun tempoSubNoDia(tarefaId: String, subId: String): Long {
        val salvo = registrosDoDia
            .filter { it.tarefaId == tarefaId && it.subAtividadeId == subId }
            .sumOf { it.segundos }
        val extra = if (ehHoje && alvoEmAndamento == AlvoFoco(tarefaId, subId)) segundosEmAndamento else 0L
        return salvo + extra
    }

    fun tempoTarefaNoDia(tarefa: Tarefa): Long {
        val salvo = registrosDoDia
            .filter { it.tarefaId == tarefa.id }
            .sumOf { it.segundos }
        val extra = if (ehHoje && alvoEmAndamento?.tarefaId == tarefa.id) segundosEmAndamento else 0L
        return salvo + extra
    }

    val totalDia = tarefas.sumOf { tempoTarefaNoDia(it) }
    val diaSemanaSelecionado = remember(dataSelecionadaIso) { diaDaSemanaDeIso(dataSelecionadaIso) }
    val ordenadas = remember(tarefas, registrosDoDia, dataSelecionadaIso, diaSemanaSelecionado, ehHoje, alvoEmAndamento, segundosEmAndamento) {
        val base = tarefas.filter {
            it.ocorreNaData(dataSelecionadaIso, diaSemanaSelecionado) || tempoTarefaNoDia(it) > 0L
        }
        base.sortedByDescending { tempoTarefaNoDia(it) }
    }
    val maiorTempo = ordenadas.maxOfOrNull { tempoTarefaNoDia(it) }?.coerceAtLeast(1L) ?: 1L

    val blocosGrade24h = remember(tarefas, registrosDoDia, dataSelecionadaIso, diaSemanaSelecionado, ehHoje, alvoEmAndamento, segundosEmAndamento) {
        buildList {
            // 1) Eventos (Compostas) do dia selecionado
            tarefas.filter {
                it.ocorreNaData(dataSelecionadaIso, diaSemanaSelecionado) &&
                    it.tipo == TipoAtividade.COMPOSTA &&
                    it.fimEmMinutos() > it.inicioEmMinutos()
            }.forEach { tarefa ->
                val ini = tarefa.inicioEmMinutos().coerceIn(0, 1439)
                val fim = tarefa.fimEmMinutos().coerceIn(ini + 1, 1440)
                val planejadoSeg = ((fim - ini) * 60L).coerceAtLeast(60L)
                val feitoSeg = tempoTarefaNoDia(tarefa)
                val progresso = (feitoSeg.toFloat() / planejadoSeg.toFloat()).coerceIn(0f, 1f)
                val corEvento = corParaAtividade(tarefa.id)

                val subBarras = tarefa.subAtividades.mapNotNull { sub ->
                    val subFeitoSeg = tempoSubNoDia(tarefa.id, sub.id)
                    if (!sub.ehSimples && sub.fimEmMinutos() > sub.inicioEmMinutos()) {
                        val sIni = sub.inicioEmMinutos().coerceIn(ini, fim - 1)
                        val sFim = sub.fimEmMinutos().coerceIn(sIni + 1, fim)
                        val sPlanejado = ((sFim - sIni) * 60L).coerceAtLeast(60L)
                        MiniBarraSubGrade(
                            subId = sub.id,
                            titulo = sub.titulo,
                            cor = corParaAtividade("${tarefa.id}_${sub.id}"),
                            inicioMin = sIni,
                            fimMin = sFim,
                            progresso = (subFeitoSeg.toFloat() / sPlanejado.toFloat()).coerceIn(0f, 1f),
                            segundosFeitos = subFeitoSeg
                        )
                    } else {
                        // Sub-atividade simples só entra se foi focada com intervalo real
                        val regSub = registrosDoDia.lastOrNull {
                            it.tarefaId == tarefa.id && it.subAtividadeId == sub.id &&
                                it.inicioMinutoDia != null && it.fimMinutoDia != null
                        }
                        if (regSub != null) {
                            MiniBarraSubGrade(
                                subId = sub.id,
                                titulo = sub.titulo,
                                cor = corParaAtividade("${tarefa.id}_${sub.id}"),
                                inicioMin = regSub.inicioMinutoDia!!,
                                fimMin = regSub.fimMinutoDia!!,
                                progresso = 1f,
                                segundosFeitos = subFeitoSeg
                            )
                        } else null
                    }
                }

                add(
                    BlocoGrade24h(
                        id = "evento_${tarefa.id}",
                        alvo = AlvoFoco(tarefa.id),
                        titulo = tarefa.titulo,
                        cor = corEvento,
                        inicioMin = ini,
                        fimMin = fim,
                        progresso = progresso,
                        segundosFeitos = feitoSeg,
                        ehSimples = false,
                        subBarras = subBarras
                    )
                )
            }

            // 2) Atividades Simples que foram focadas no dia (cada sessão no horário real)
            val tarefasPorId = tarefas.associateBy { it.id }
            registrosDoDia
                .filter { it.subAtividadeId == null && it.inicioMinutoDia != null && it.fimMinutoDia != null }
                .forEachIndexed { index, reg ->
                    val tarefa = tarefasPorId[reg.tarefaId] ?: return@forEachIndexed
                    if (tarefa.tipo != TipoAtividade.SIMPLES) return@forEachIndexed
                    val ini = reg.inicioMinutoDia!!.coerceIn(0, 1439)
                    val fim = reg.fimMinutoDia!!.coerceIn(ini + 1, 1440)
                    add(
                        BlocoGrade24h(
                            id = "simples_${tarefa.id}_${ini}_${fim}_$index",
                            alvo = AlvoFoco(tarefa.id),
                            titulo = tarefa.titulo,
                            cor = corParaAtividade(tarefa.id),
                            inicioMin = ini,
                            fimMin = fim,
                            progresso = 1f,
                            segundosFeitos = reg.segundos,
                            ehSimples = true
                        )
                    )
                }

            // 3) Sessão em andamento agora para uma atividade Simples
            if (ehHoje && alvoEmAndamento != null && segundosEmAndamento > 0L && alvoEmAndamento.subAtividadeId == null) {
                val tarefaAtiva = tarefasPorId[alvoEmAndamento.tarefaId]
                if (tarefaAtiva != null && tarefaAtiva.tipo == TipoAtividade.SIMPLES) {
                    val agoraMin = minutoDoDiaAtual().coerceIn(1, 1440)
                    val durMin = ((segundosEmAndamento + 59L) / 60L).toInt().coerceAtLeast(1)
                    val iniMin = (agoraMin - durMin).coerceIn(0, (agoraMin - 1).coerceAtLeast(0))
                    add(
                        BlocoGrade24h(
                            id = "simples_ativa_${tarefaAtiva.id}",
                            alvo = AlvoFoco(tarefaAtiva.id),
                            titulo = tarefaAtiva.titulo,
                            cor = corParaAtividade(tarefaAtiva.id),
                            inicioMin = iniMin,
                            fimMin = agoraMin,
                            progresso = 1f,
                            segundosFeitos = segundosEmAndamento,
                            ehSimples = true
                        )
                    )
                }
            }
        }
    }

    if (tarefas.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = t(en, "Nenhuma atividade registrada", "No activities recorded"),
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = t(
                    en,
                    "Quando você cronometrar suas atividades, o tempo dedicado a cada uma aparecerá aqui.",
                    "When you track your activities, the time dedicated to each one will appear here."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = { diasAtras += 1 }) {
                        Text(
                            text = "◀",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = tituloDataSeletor(dataSelecionadaCal, hojeCal, en),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(
                        onClick = { if (diasAtras > 0) diasAtras -= 1 },
                        enabled = diasAtras > 0
                    ) {
                        Text(
                            text = "▶",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (ehHoje) {
                            t(en, "Tempo cronometrado hoje", "Time tracked today")
                        } else {
                            t(en, "Tempo cronometrado no dia", "Time tracked on this day")
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = formatarDuracao(totalDia),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        if (modoVisualizacao == ModoVisualizacaoTempo.GRADE_24H) {
            item {
                Grade24HorasCard(
                    blocos = blocosGrade24h,
                    onSelecionarAlvo = onIrParaFoco
                )
            }
            if (blocosGrade24h.isNotEmpty()) {
                item {
                    LegendaGrade24hCard(
                        blocos = blocosGrade24h,
                        onSelecionarAlvo = onIrParaFoco
                    )
                }
            }
            return@LazyColumn
        }

        if (ordenadas.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    )
                ) {
                    Text(
                        text = t(en, "Nenhum tempo registrado neste dia.", "No time recorded on this day."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }

        items(ordenadas, key = { it.id }) { tarefa ->
            val segundos = tempoTarefaNoDia(tarefa)
            val progresso = (segundos.toFloat() / maiorTempo.toFloat()).coerceIn(0f, 1f)
            val corAtividade = corParaAtividade(tarefa.id)

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onIrParaFoco(AlvoFoco(tarefa.id)) },
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(corAtividade)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tarefa.titulo,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (tarefa.tipo == TipoAtividade.COMPOSTA) {
                                    "${tarefa.dataCurtaFormatada()} (${tarefa.diaDaSemana.siglaLocalizada(en)}) • ${tarefa.intervaloFormatado()} • ${t(en, "Evento", "Event")}"
                                } else {
                                    "${tarefa.dataCurtaFormatada()} (${tarefa.diaDaSemana.siglaLocalizada(en)}) • ${t(en, "Simples", "Simple")}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = formatarDuracao(segundos),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    LinearProgressIndicator(
                        progress = { progresso },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(MaterialTheme.shapes.extraSmall),
                        color = corAtividade,
                        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
                    )

                    if (tarefa.tipo == TipoAtividade.COMPOSTA && tarefa.subAtividades.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(8.dp))
                        tarefa.subAtividades.forEach { sub ->
                            val subSegundos = tempoSubNoDia(tarefa.id, sub.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onIrParaFoco(AlvoFoco(tarefa.id, sub.id)) }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (sub.ehSimples) {
                                        "• ${sub.titulo}"
                                    } else {
                                        "• ${sub.titulo} (${sub.intervaloFormatado()})"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = formatarDuracao(subSegundos),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Grade24HorasCard(
    blocos: List<BlocoGrade24h>,
    onSelecionarAlvo: (AlvoFoco) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val en = LocalEhIngles.current
            Text(
                text = t(en, "Planilha do dia (12 × 2h • cada célula = 1h)", "Daily 24h sheet (12 × 2h • each cell = 1h)"),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 12 linhas x 2 colunas = 24 células de 1 hora (00:00 até 23:59)
            for (linha in 0 until 12) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (coluna in 0 until 2) {
                        val hora = linha * 2 + coluna
                        val inicioCelula = hora * 60
                        val fimCelula = (hora + 1) * 60
                        val labelHora = if (hora == 23) {
                            "23:00 – 23:59"
                        } else {
                            "${hora.toString().padStart(2, '0')}:00 – ${(hora + 1).toString().padStart(2, '0')}:00"
                        }

                        val blocosDaHora = blocos.filter {
                            it.inicioMin < fimCelula && it.fimMin > inicioCelula
                        }

                        CelulaHoraGrade(
                            labelHora = labelHora,
                            inicioCelula = inicioCelula,
                            fimCelula = fimCelula,
                            blocos = blocosDaHora,
                            onSelecionarAlvo = onSelecionarAlvo,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CelulaHoraGrade(
    labelHora: String,
    inicioCelula: Int,
    fimCelula: Int,
    blocos: List<BlocoGrade24h>,
    onSelecionarAlvo: (AlvoFoco) -> Unit,
    modifier: Modifier = Modifier
) {
    val primeiroAlvo = blocos.firstOrNull()?.alvo
    val borderColor = MaterialTheme.colorScheme.outlineVariant
    val fundoVazio = MaterialTheme.colorScheme.background

    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(fundoVazio)
            .border(1.dp, borderColor, MaterialTheme.shapes.small)
            .then(
                if (primeiroAlvo != null) {
                    Modifier.clickable { onSelecionarAlvo(primeiroAlvo) }
                } else Modifier
            )
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = labelHora,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false
        )

        // Barra visual proporcional aos 60 minutos desta célula
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .clip(MaterialTheme.shapes.extraSmall)
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val larguraTotal = size.width
                val alturaTotal = size.height

                blocos.forEach { bloco ->
                    val segIni = bloco.inicioMin.coerceIn(inicioCelula, fimCelula)
                    val segFim = bloco.fimMin.coerceIn(inicioCelula, fimCelula)
                    if (segFim <= segIni) return@forEach

                    val xIni = ((segIni - inicioCelula) / 60f) * larguraTotal
                    val xFim = ((segFim - inicioCelula) / 60f) * larguraTotal
                    val w = (xFim - xIni).coerceAtLeast(2f)

                    // 1) Fundo planejado da atividade (cor suave)
                    drawRect(
                        color = bloco.cor.copy(alpha = 0.24f),
                        topLeft = Offset(xIni, 0f),
                        size = Size(w, alturaTotal)
                    )

                    // 2) Preenchimento cumprido da atividade (vai enchendo proporcionalmente)
                    val preenchidoMinGlobal = bloco.inicioMin + ((bloco.fimMin - bloco.inicioMin) * bloco.progresso)
                    val preenchidoCelula = preenchidoMinGlobal.coerceIn(segIni.toFloat(), segFim.toFloat())
                    val xPreenchidoFim = ((preenchidoCelula - inicioCelula) / 60f) * larguraTotal
                    val wPreenchido = (xPreenchidoFim - xIni).coerceAtLeast(0f)

                    val temSubBarrasNaHora = bloco.subBarras.any {
                        it.inicioMin < fimCelula && it.fimMin > inicioCelula
                    }
                    val alturaEvento = if (temSubBarrasNaHora) alturaTotal * 0.48f else alturaTotal

                    if (wPreenchido > 0f) {
                        drawRect(
                            color = bloco.cor.copy(alpha = 0.85f),
                            topLeft = Offset(xIni, 0f),
                            size = Size(wPreenchido, alturaEvento)
                        )
                    }

                    // Borda esquerda marcando início da barra
                    drawRect(
                        color = bloco.cor,
                        topLeft = Offset(xIni, 0f),
                        size = Size(2.dp.toPx().coerceAtMost(w), alturaTotal)
                    )

                    // 3) Sub-atividades separadas dentro da barra do evento (faixa inferior)
                    if (temSubBarrasNaHora) {
                        val subTop = alturaTotal * 0.54f
                        val subAltura = alturaTotal * 0.40f
                        bloco.subBarras.forEach { sub ->
                            val sIni = sub.inicioMin.coerceIn(inicioCelula, fimCelula)
                            val sFim = sub.fimMin.coerceIn(inicioCelula, fimCelula)
                            if (sFim <= sIni) return@forEach

                            val sxIni = ((sIni - inicioCelula) / 60f) * larguraTotal
                            val sxFim = ((sFim - inicioCelula) / 60f) * larguraTotal
                            val sw = (sxFim - sxIni).coerceAtLeast(2f)

                            // Fundo planejado da sub-atividade
                            drawRoundRect(
                                color = sub.cor.copy(alpha = 0.35f),
                                topLeft = Offset(sxIni, subTop),
                                size = Size(sw, subAltura),
                                cornerRadius = CornerRadius(2.dp.toPx())
                            )

                            // Preenchimento individual da sub-atividade
                            val subPreenchidoGlobal = sub.inicioMin + ((sub.fimMin - sub.inicioMin) * sub.progresso)
                            val subPreenchidoCelula = subPreenchidoGlobal.coerceIn(sIni.toFloat(), sFim.toFloat())
                            val sxFillFim = ((subPreenchidoCelula - inicioCelula) / 60f) * larguraTotal
                            val swFill = (sxFillFim - sxIni).coerceAtLeast(0f)
                            if (swFill > 0f) {
                                drawRoundRect(
                                    color = sub.cor,
                                    topLeft = Offset(sxIni, subTop),
                                    size = Size(swFill, subAltura),
                                    cornerRadius = CornerRadius(2.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }
        }

        val en = LocalEhIngles.current
        val textoResumo = when {
            blocos.isEmpty() -> t(en, "Livre", "Free")
            blocos.size == 1 -> blocos.first().titulo
            else -> "${blocos.first().titulo} +${blocos.size - 1}"
        }
        Text(
            text = textoResumo,
            style = MaterialTheme.typography.labelSmall,
            color = if (blocos.isEmpty()) {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LegendaGrade24hCard(
    blocos: List<BlocoGrade24h>,
    onSelecionarAlvo: (AlvoFoco) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val en = LocalEhIngles.current
            Text(
                text = t(en, "Legenda das atividades no dia", "Day activity legend"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            blocos.forEach { bloco ->
                val pct = (bloco.progresso * 100).toInt().coerceIn(0, 100)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelecionarAlvo(bloco.alvo) }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(bloco.cor)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bloco.titulo,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatarMinutoDia(bloco.inicioMin)} – ${formatarMinutoDia(bloco.fimMin)}" +
                                    if (bloco.ehSimples) {
                                        " • ${t(en, "Simples (Foco)", "Simple (Focus)")}"
                                    } else {
                                        " • $pct% ${t(en, "cumprido", "completed")}"
                                    },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = formatarDuracao(bloco.segundosFeitos),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    bloco.subBarras.forEach { sub ->
                        val subPct = (sub.progresso * 100).toInt().coerceIn(0, 100)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelecionarAlvo(AlvoFoco(bloco.alvo.tarefaId, sub.subId)) }
                                .padding(start = 18.dp, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(sub.cor)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${sub.titulo} (${formatarMinutoDia(sub.inicioMin)}–${formatarMinutoDia(sub.fimMin)}) • $subPct%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = formatarDuracao(sub.segundosFeitos),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TelaFocoPrincipal(
    tarefas: List<Tarefa>,
    hojeIso: String,
    alvoSelecionado: AlvoFoco?,
    cronometroRodando: Boolean,
    segundosSessao: Long,
    modoTemporizador: Boolean,
    duracaoTemporizadorSegundos: Long,
    mensagemTemporizador: String?,
    onLimparMensagemTemporizador: () -> Unit,
    onSelecionarTarefa: (Tarefa) -> Unit,
    onSelecionarSubAtividade: (String?) -> Unit,
    onAlternarCronometro: () -> Unit,
    onAlternarModoTemporizador: () -> Unit,
    onDefinirDuracaoTemporizador: (Long) -> Unit,
    onReiniciarTemporizador: () -> Unit,
    onIrParaAgenda: () -> Unit
) {
    val en = LocalEhIngles.current
    var menuTarefaAberto by remember { mutableStateOf(false) }
    var menuSubAberto by remember { mutableStateOf(false) }
    var mostrarDialogTempoCustom by remember { mutableStateOf(false) }

    val diaHoje = remember(hojeIso) { diaDaSemanaDeIso(hojeIso) }
    val tarefaAtual = tarefas.firstOrNull { it.id == alvoSelecionado?.tarefaId }
    val subAtual = tarefaAtual?.subAtividades?.firstOrNull { it.id == alvoSelecionado?.subAtividadeId }

    val tarefasDeHoje = remember(tarefas, hojeIso, diaHoje, tarefaAtual, cronometroRodando, segundosSessao) {
        tarefas
            .filter {
                it.ocorreNaData(hojeIso, diaHoje) ||
                    (it.id == tarefaAtual?.id && (cronometroRodando || segundosSessao > 0L))
            }
            .sortedWith(
                compareBy<Tarefa> { it.tipo == TipoAtividade.SIMPLES }
                    .thenBy { it.hora }
                    .thenBy { it.minuto }
            )
    }

    val tempoAcumuladoAtual = when {
        subAtual != null -> subAtual.tempoRegistradoSegundos
        tarefaAtual != null -> tarefaAtual.tempoTotalSegundos()
        else -> 0L
    }

    val tempoExibido = if (modoTemporizador) {
        (duracaoTemporizadorSegundos - segundosSessao).coerceAtLeast(0L)
    } else {
        segundosSessao
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!modoTemporizador && tarefasDeHoje.isEmpty()) {
            Text(
                text = t(en, "Nenhuma atividade programada para hoje", "No activities scheduled for today"),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = t(
                    en,
                    "Cadastre uma atividade para hoje na Agenda ou use o Temporizador regressivo para definir um tempo limite.",
                    "Add an activity for today in Schedule or use the countdown Timer to set a time limit."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onIrParaAgenda,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(t(en, "Adicionar atividade para hoje", "Add activity for today"))
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onAlternarModoTemporizador,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(t(en, "Modo Temporizador (decrescente)", "Countdown Timer Mode"))
            }
            return
        }

        if (mensagemTemporizador != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onLimparMensagemTemporizador() },
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Text(
                    text = mensagemTemporizador,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
        }

        if (tarefasDeHoje.isNotEmpty()) {
            // 1ª caixa de seleção: Evento / Atividade principal
            ExposedDropdownMenuBox(
                expanded = menuTarefaAberto,
                onExpandedChange = { menuTarefaAberto = !menuTarefaAberto },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = tarefaAtual?.titulo ?: t(en, "Temporizador livre", "Free timer"),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(t(en, "Evento / Atividade de hoje", "Today's Event / Activity")) },
                    supportingText = tarefaAtual?.let { tItem ->
                        {
                            Text(
                                if (tItem.tipo == TipoAtividade.COMPOSTA) {
                                    "${tItem.dataCurtaFormatada()} (${tItem.diaDaSemana.siglaLocalizada(en)}) • ${tItem.intervaloFormatado()}"
                                } else {
                                    "${tItem.dataCurtaFormatada()} (${tItem.diaDaSemana.siglaLocalizada(en)}) • ${t(en, "Simples", "Simple")}"
                                }
                            )
                        }
                    },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuTarefaAberto) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )

                ExposedDropdownMenu(
                    expanded = menuTarefaAberto,
                    onDismissRequest = { menuTarefaAberto = false }
                ) {
                    tarefasDeHoje.forEach { tarefa ->
                        DropdownMenuItem(
                            text = {
                                Column {
                                    Text(tarefa.titulo, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = if (tarefa.tipo == TipoAtividade.COMPOSTA) {
                                            "${tarefa.dataCurtaFormatada()} (${tarefa.diaDaSemana.siglaLocalizada(en)}) • ${tarefa.intervaloFormatado()}"
                                        } else {
                                            "${tarefa.dataCurtaFormatada()} (${tarefa.diaDaSemana.siglaLocalizada(en)}) • ${t(en, "Simples", "Simple")}"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            onClick = {
                                onSelecionarTarefa(tarefa)
                                menuTarefaAberto = false
                            }
                        )
                    }
                }
            }

            // 2ª caixa de seleção embaixo: Atividades do Evento (quando Composta)
            if (tarefaAtual != null && tarefaAtual.tipo == TipoAtividade.COMPOSTA && tarefaAtual.subAtividades.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                ExposedDropdownMenuBox(
                    expanded = menuSubAberto,
                    onExpandedChange = { menuSubAberto = !menuSubAberto },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = subAtual?.let { "${it.titulo} (${it.intervaloFormatado()})" } ?: t(en, "Evento geral", "Whole event"),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(t(en, "Atividade do evento", "Event sub-activity")) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = menuSubAberto) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )

                    ExposedDropdownMenu(
                        expanded = menuSubAberto,
                        onDismissRequest = { menuSubAberto = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(t(en, "Evento geral", "Whole event")) },
                            onClick = {
                                onSelecionarSubAtividade(null)
                                menuSubAberto = false
                            }
                        )
                        tarefaAtual.subAtividades.forEach { sub ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(sub.titulo, fontWeight = FontWeight.Medium)
                                        Text(
                                            text = sub.intervaloFormatado(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                onClick = {
                                    onSelecionarSubAtividade(sub.id)
                                    menuSubAberto = false
                                }
                            )
                        }
                    }
                }
            }
        } else {
            Text(
                text = t(en, "Temporizador livre", "Free timer"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (modoTemporizador) {
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(15L to "15m", 30L to "30m", 45L to "45m", 60L to "60m").forEach { (minutos, label) ->
                    val segs = minutos * 60L
                    FilterChip(
                        selected = duracaoTemporizadorSegundos == segs,
                        enabled = !cronometroRodando,
                        onClick = { onDefinirDuracaoTemporizador(segs) },
                        modifier = Modifier.weight(1f),
                        label = {
                            Text(
                                text = label,
                                maxLines = 1,
                                softWrap = false,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    )
                }
            }
            TextButton(
                enabled = !cronometroRodando,
                onClick = { mostrarDialogTempoCustom = true }
            ) {
                Text(t(en, "Definir outro tempo", "Set custom time"))
            }
        }

        Spacer(Modifier.height(20.dp))

        Text(
            text = formatarDuracao(tempoExibido),
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Bold
        )

        if (tarefaAtual != null) {
            Spacer(Modifier.height(8.dp))
            val totalComSessao = if (modoTemporizador) {
                tempoAcumuladoAtual + if (cronometroRodando) (segundosSessao - (segundosSessao.coerceAtMost(duracaoTemporizadorSegundos))).coerceAtLeast(0L) else 0L
            } else {
                tempoAcumuladoAtual + segundosSessao
            }
            Text(
                text = if (modoTemporizador) {
                    "${t(en, "Tempo salvo na atividade", "Saved activity time")}: ${formatarDuracao(tempoAcumuladoAtual)}"
                } else {
                    "${t(en, "Total acumulado", "Total accumulated")}: ${formatarDuracao(totalComSessao)}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (!modoTemporizador) {
            Text(
                text = t(en, "O tempo é salvo automaticamente ao pausar.", "Time is saved automatically when paused."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(28.dp))

        Button(
            onClick = onAlternarCronometro,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(
                text = when {
                    modoTemporizador && cronometroRodando -> t(en, "Pausar temporizador", "Pause timer")
                    modoTemporizador && segundosSessao > 0 -> t(en, "Retomar temporizador", "Resume timer")
                    modoTemporizador -> t(en, "Iniciar temporizador", "Start timer")
                    cronometroRodando -> t(en, "Pausar e salvar", "Pause & save")
                    else -> t(en, "Iniciar cronômetro", "Start stopwatch")
                },
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (modoTemporizador && segundosSessao > 0) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onReiniciarTemporizador,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(t(en, "Reiniciar temporizador", "Reset timer"))
            }
        }

        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onAlternarModoTemporizador,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (modoTemporizador) {
                    t(en, "Mudar para Cronômetro (crescente)", "Switch to Stopwatch (count up)")
                } else {
                    t(en, "Mudar para Temporizador (decrescente)", "Switch to Timer (countdown)")
                },
                maxLines = 1,
                softWrap = false
            )
        }
    }

    if (mostrarDialogTempoCustom) {
        var horasTxt by remember { mutableStateOf((duracaoTemporizadorSegundos / 3600L).toString()) }
        var minTxt by remember { mutableStateOf(((duracaoTemporizadorSegundos % 3600L) / 60L).toString()) }
        val hVal = horasTxt.toIntOrNull()?.coerceIn(0, 12) ?: 0
        val mVal = minTxt.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val totalSeg = (hVal * 3600L) + (mVal * 60L)

        AlertDialog(
            onDismissRequest = { mostrarDialogTempoCustom = false },
            title = { Text(t(en, "Tempo limite", "Time limit")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = t(
                            en,
                            "Defina quanto tempo o temporizador vai contar de forma decrescente:",
                            "Set how long the countdown timer should run:"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = horasTxt,
                            onValueChange = { if (it.length <= 2) horasTxt = it.filter(Char::isDigit) },
                            label = { Text(t(en, "Horas", "Hours")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minTxt,
                            onValueChange = { if (it.length <= 2) minTxt = it.filter(Char::isDigit) },
                            label = { Text(t(en, "Minutos", "Minutes")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = totalSeg >= 60L,
                    shape = MaterialTheme.shapes.medium,
                    onClick = {
                        onDefinirDuracaoTemporizador(totalSeg)
                        mostrarDialogTempoCustom = false
                    }
                ) {
                    Text(t(en, "Aplicar", "Apply"))
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogTempoCustom = false }) {
                    Text(t(en, "Cancelar", "Cancel"))
                }
            }
        )
    }
}

private data class ResultadoCopiaTarefas(
    val copiadas: List<Tarefa>,
    val ignoradasPorConflito: Int
)

private fun clonarTarefasParaData(
    tarefasOrigem: List<Tarefa>,
    dataDestinoIso: String,
    tarefasExistentes: List<Tarefa>
): ResultadoCopiaTarefas {
    val diaDestino = diaDaSemanaDeIso(dataDestinoIso)
    val compostasOcupadas = tarefasExistentes
        .filter { it.ocorreNaData(dataDestinoIso, diaDestino) && it.tipo == TipoAtividade.COMPOSTA }
        .toMutableList()

    val novas = mutableListOf<Tarefa>()
    var conflitos = 0

    tarefasOrigem.forEach { origem ->
        if (origem.tipo == TipoAtividade.COMPOSTA) {
            val conflita = compostasOcupadas.any {
                intervalosConflitam(
                    origem.inicioEmMinutos(),
                    origem.fimEmMinutos(),
                    it.inicioEmMinutos(),
                    it.fimEmMinutos()
                )
            }
            if (conflita) {
                conflitos += 1
                return@forEach
            }
        }

        val clone = origem.copy(
            id = UUID.randomUUID().toString(),
            diaDaSemana = diaDestino,
            dataIso = dataDestinoIso,
            tempoRegistradoSegundos = 0L,
            concluida = false,
            tipoRepeticao = TipoRepeticao.NENHUMA,
            diasRepeticao = emptySet(),
            datasConcluidas = emptySet(),
            datasExcluidas = emptySet(),
            repetirAteIso = null,
            subAtividades = origem.subAtividades.map { sub ->
                sub.copy(
                    id = UUID.randomUUID().toString(),
                    tempoRegistradoSegundos = 0L,
                    concluida = false
                )
            }
        )
        novas.add(clone)
        if (clone.tipo == TipoAtividade.COMPOSTA) {
            compostasOcupadas.add(clone)
        }
    }

    return ResultadoCopiaTarefas(copiadas = novas, ignoradasPorConflito = conflitos)
}

@Composable
private fun TelaAgendaCalendario(
    tarefas: List<Tarefa>,
    hojeIso: String,
    dataSelecionadaIso: String,
    mensagemAgenda: String?,
    onLimparMensagem: () -> Unit,
    onSelecionarDataIso: (String) -> Unit,
    onAbrirCopiarDia: () -> Unit,
    onAbrirComposta: (Tarefa) -> Unit,
    onIniciarFoco: (Tarefa) -> Unit,
    onAlternarConcluida: (Tarefa, Boolean) -> Unit,
    onEditar: (Tarefa) -> Unit,
    onCopiarTarefa: (Tarefa) -> Unit
) {
    val en = LocalEhIngles.current
    val hoje = remember(hojeIso) { Calendar.getInstance() }
    val partesIniciais = remember(dataSelecionadaIso) {
        val p = dataSelecionadaIso.split("-")
        if (p.size == 3) {
            Triple(
                p[0].toIntOrNull() ?: hoje.get(Calendar.YEAR),
                (p[1].toIntOrNull() ?: (hoje.get(Calendar.MONTH) + 1)) - 1,
                p[2].toIntOrNull() ?: hoje.get(Calendar.DAY_OF_MONTH)
            )
        } else {
            Triple(hoje.get(Calendar.YEAR), hoje.get(Calendar.MONTH), hoje.get(Calendar.DAY_OF_MONTH))
        }
    }
    var anoExibido by remember(partesIniciais.first) { mutableIntStateOf(partesIniciais.first) }
    var mesExibido by remember(partesIniciais.second) { mutableIntStateOf(partesIniciais.second) }

    val diaSelecionadoSemana = remember(dataSelecionadaIso) {
        diaDaSemanaDeIso(dataSelecionadaIso)
    }

    val tarefasDoDia = remember(tarefas, dataSelecionadaIso, diaSelecionadoSemana) {
        tarefas
            .filter { it.ocorreNaData(dataSelecionadaIso, diaSelecionadoSemana) }
            .sortedWith(
                compareBy<Tarefa> { it.tipo == TipoAtividade.SIMPLES }
                    .thenBy { it.hora }
                    .thenBy { it.minuto }
            )
    }

    val tituloDataSelecionada = remember(dataSelecionadaIso, en) {
        formatarDataIsoBrCompleta(dataSelecionadaIso, en)
    }

    val onMesAnterior: () -> Unit = {
        if (mesExibido == 0) {
            mesExibido = 11
            anoExibido -= 1
        } else {
            mesExibido -= 1
        }
        onSelecionarDataIso(formatarDataIso(anoExibido, mesExibido, 1))
    }

    val onProximoMes: () -> Unit = {
        if (mesExibido == 11) {
            mesExibido = 0
            anoExibido += 1
        } else {
            mesExibido += 1
        }
        onSelecionarDataIso(formatarDataIso(anoExibido, mesExibido, 1))
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val ehLadoALado = maxWidth >= 680.dp && maxWidth > maxHeight
        val larguraCalendarioLadoALado = (maxWidth * 0.36f).coerceIn(290.dp, 350.dp)

        if (ehLadoALado) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .width(larguraCalendarioLadoALado)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CalendarioMensalCard(
                        ano = anoExibido,
                        mes = mesExibido,
                        dataSelecionadaIso = dataSelecionadaIso,
                        hojeIso = hojeIso,
                        tarefas = tarefas,
                        onMesAnterior = onMesAnterior,
                        onProximoMes = onProximoMes,
                        onSelecionarData = { novaIso -> onSelecionarDataIso(novaIso) }
                    )

                    if (mensagemAgenda != null) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLimparMensagem() },
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        ) {
                            Text(
                                text = mensagemAgenda,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${t(en, "Atividades", "Activities")} • $tituloDataSelecionada",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            if (tarefasDoDia.isNotEmpty()) {
                                TextButton(onClick = onAbrirCopiarDia) {
                                    Text(
                                        text = t(en, "Copiar dia", "Copy day"),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    if (tarefasDoDia.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = t(en, "Nenhuma atividade neste dia", "No activities on this day"),
                                        style = MaterialTheme.typography.bodyLarge,
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = t(
                                            en,
                                            "Toque no botão + para adicionar uma atividade em $tituloDataSelecionada.",
                                            "Tap + to add an activity on $tituloDataSelecionada."
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items(tarefasDoDia, key = { it.id }) { tarefa ->
                            TarefaCard(
                                tarefa = tarefa,
                                dataExibicaoIso = dataSelecionadaIso,
                                onAbrirComposta = { onAbrirComposta(tarefa) },
                                onIniciarFoco = { onIniciarFoco(tarefa) },
                                onAlternarConcluida = { marcada -> onAlternarConcluida(tarefa, marcada) },
                                onEditar = { onEditar(tarefa) },
                                onCopiar = { onCopiarTarefa(tarefa) }
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CalendarioMensalCard(
                            ano = anoExibido,
                            mes = mesExibido,
                            dataSelecionadaIso = dataSelecionadaIso,
                            hojeIso = hojeIso,
                            tarefas = tarefas,
                            onMesAnterior = onMesAnterior,
                            onProximoMes = onProximoMes,
                            onSelecionarData = { novaIso ->
                                onSelecionarDataIso(novaIso)
                            },
                            modifier = Modifier.widthIn(max = 380.dp)
                        )
                    }
                }

                if (mensagemAgenda != null) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLimparMensagem() },
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        ) {
                            Text(
                                text = mensagemAgenda,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${t(en, "Atividades", "Activities")} • $tituloDataSelecionada",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (tarefasDoDia.isNotEmpty()) {
                            TextButton(onClick = onAbrirCopiarDia) {
                                Text(
                                    text = t(en, "Copiar dia", "Copy day"),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                if (tarefasDoDia.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                            )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = t(en, "Nenhuma atividade neste dia", "No activities on this day"),
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = t(
                                        en,
                                        "Toque no botão + para adicionar uma atividade em $tituloDataSelecionada.",
                                        "Tap + to add an activity on $tituloDataSelecionada."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(tarefasDoDia, key = { it.id }) { tarefa ->
                        TarefaCard(
                            tarefa = tarefa,
                            dataExibicaoIso = dataSelecionadaIso,
                            onAbrirComposta = { onAbrirComposta(tarefa) },
                            onIniciarFoco = { onIniciarFoco(tarefa) },
                            onAlternarConcluida = { marcada -> onAlternarConcluida(tarefa, marcada) },
                            onEditar = { onEditar(tarefa) },
                            onCopiar = { onCopiarTarefa(tarefa) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarioMensalCard(
    ano: Int,
    mes: Int,
    dataSelecionadaIso: String,
    hojeIso: String,
    tarefas: List<Tarefa>,
    onMesAnterior: () -> Unit,
    onProximoMes: () -> Unit,
    onSelecionarData: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val en = LocalEhIngles.current
    val nomesMeses = nomesMesesLocalizados(en)
    val letrasSemana = letrasSemanaLocalizadas(en)
    val primeiroDiaCal = remember(ano, mes) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, ano)
            set(Calendar.MONTH, mes)
            set(Calendar.DAY_OF_MONTH, 1)
        }
    }
    val offsetInicio = primeiroDiaCal.get(Calendar.DAY_OF_WEEK) - 1
    val totalDiasMes = primeiroDiaCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val totalCelulas = ((offsetInicio + totalDiasMes + 6) / 7) * 7

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onMesAnterior) { Text("◀") }
                Text(
                    text = "${nomesMeses[mes]} $ano",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onProximoMes) { Text("▶") }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                letrasSemana.forEach { letra ->
                    Text(
                        text = letra,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            for (linha in 0 until (totalCelulas / 7)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (coluna in 0 until 7) {
                        val indice = linha * 7 + coluna
                        val diaDoMes = indice - offsetInicio + 1
                        if (diaDoMes in 1..totalDiasMes) {
                            val celulaIso = formatarDataIso(ano, mes, diaDoMes)
                            val diaSemanaCelula = DiaDaSemana.fromCalendarDayOfWeek(coluna + 1)
                            val ehSelecionado = celulaIso == dataSelecionadaIso
                            val ehHoje = celulaIso == hojeIso
                            val temTarefa = tarefas.any { it.ocorreNaData(celulaIso, diaSemanaCelula) }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 1.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .sizeIn(maxWidth = 38.dp, maxHeight = 38.dp)
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                ehSelecionado -> MaterialTheme.colorScheme.primary
                                                ehHoje -> MaterialTheme.colorScheme.secondaryContainer
                                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                                            }
                                        )
                                        .clickable { onSelecionarData(celulaIso) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = diaDoMes.toString(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (ehSelecionado || ehHoje) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                ehSelecionado -> MaterialTheme.colorScheme.onPrimary
                                                ehHoje -> MaterialTheme.colorScheme.onSecondaryContainer
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                        if (temTarefa) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (ehSelecionado) MaterialTheme.colorScheme.onPrimary
                                                        else MaterialTheme.colorScheme.primary
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TarefaCard(
    tarefa: Tarefa,
    dataExibicaoIso: String,
    onAbrirComposta: () -> Unit,
    onIniciarFoco: () -> Unit,
    onAlternarConcluida: (Boolean) -> Unit,
    onEditar: () -> Unit,
    onCopiar: () -> Unit
) {
    val en = LocalEhIngles.current
    val ehComposta = tarefa.tipo == TipoAtividade.COMPOSTA
    val concluidaNesteDia = tarefa.estaConcluidaNaData(dataExibicaoIso)
    val descRepeticao = tarefa.descricaoRepeticaoLocalizada(en)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (ehComposta) Modifier.clickable { onAbrirComposta() } else Modifier),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = concluidaNesteDia,
                    onCheckedChange = onAlternarConcluida
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tarefa.titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (concluidaNesteDia) TextDecoration.LineThrough else null
                    )
                    Text(
                        text = if (ehComposta) {
                            buildString {
                                append(tarefa.intervaloFormatado())
                                append(" • ${t(en, "Evento", "Event")} (${tarefa.subAtividades.size} ${t(en, "itens", "items")})")
                                if (tarefa.lembreteAtivo) append(" • 🔔")
                                if (descRepeticao.isNotBlank()) append(" • 🔁 $descRepeticao")
                            }
                        } else {
                            buildString {
                                append(t(en, "Atividade simples", "Simple activity"))
                                if (descRepeticao.isNotBlank()) append(" • 🔁 $descRepeticao")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (tarefa.tempoTotalSegundos() > 0) {
                        Text(
                            text = "${t(en, "Tempo cronometrado", "Tracked time")}: ${formatarDuracao(tarefa.tempoTotalSegundos())}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (ehComposta) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onEditar,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(t(en, "Editar", "Edit"), maxLines = 1, softWrap = false)
                    }
                    TextButton(
                        onClick = onCopiar,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(t(en, "Copiar", "Copy"), maxLines = 1, softWrap = false)
                    }
                    Spacer(Modifier.weight(1f))
                    OutlinedButton(
                        onClick = onAbrirComposta,
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(t(en, "Itens", "Items"), maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = onIniciarFoco,
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(t(en, "Foco", "Focus"), maxLines = 1, softWrap = false)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onCopiar) {
                        Text(t(en, "Copiar", "Copy"), maxLines = 1, softWrap = false)
                    }
                    TextButton(onClick = onEditar) {
                        Text(t(en, "Editar", "Edit"), maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun CopiarAtividadesDialog(
    tituloDialog: String,
    dataOrigemIso: String,
    tarefasParaCopiar: List<Tarefa>,
    todasTarefas: List<Tarefa>,
    onDismiss: () -> Unit,
    onConfirmarDestino: (String) -> Unit
) {
    val en = LocalEhIngles.current
    val calInicial = remember(dataOrigemIso) {
        val partes = dataOrigemIso.split("-")
        Calendar.getInstance().apply {
            if (partes.size == 3) {
                partes[0].toIntOrNull()?.let { set(Calendar.YEAR, it) }
                partes[1].toIntOrNull()?.let { set(Calendar.MONTH, it - 1) }
                partes[2].toIntOrNull()?.let { set(Calendar.DAY_OF_MONTH, it) }
            }
            add(Calendar.DAY_OF_MONTH, 1)
        }
    }

    var anoExibido by remember { mutableIntStateOf(calInicial.get(Calendar.YEAR)) }
    var mesExibido by remember { mutableIntStateOf(calInicial.get(Calendar.MONTH)) }
    var dataDestinoIso by remember { mutableStateOf(formatarDataIso(calInicial)) }

    val hojeIso = remember { formatarDataIso(Calendar.getInstance()) }
    val mesmoDiaOrigem = dataDestinoIso == dataOrigemIso
    val conflitosDestino = remember(tarefasParaCopiar, todasTarefas, dataDestinoIso) {
        val diaDest = diaDaSemanaDeIso(dataDestinoIso)
        val compostasDestino = todasTarefas.filter {
            it.ocorreNaData(dataDestinoIso, diaDest) && it.tipo == TipoAtividade.COMPOSTA
        }
        tarefasParaCopiar.count { origem ->
            origem.tipo == TipoAtividade.COMPOSTA && compostasDestino.any {
                intervalosConflitam(
                    origem.inicioEmMinutos(),
                    origem.fimEmMinutos(),
                    it.inicioEmMinutos(),
                    it.fimEmMinutos()
                )
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(tituloDialog)
                Text(
                    text = "${t(en, "Origem", "Source")}: ${formatarDataIsoBrCompleta(dataOrigemIso, en)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = t(en, "Selecione o dia de destino no calendário:", "Select the destination day on the calendar:"),
                    style = MaterialTheme.typography.labelMedium
                )
                CalendarioMensalCard(
                    ano = anoExibido,
                    mes = mesExibido,
                    dataSelecionadaIso = dataDestinoIso,
                    hojeIso = hojeIso,
                    tarefas = todasTarefas,
                    onMesAnterior = {
                        if (mesExibido == 0) {
                            mesExibido = 11
                            anoExibido -= 1
                        } else {
                            mesExibido -= 1
                        }
                        dataDestinoIso = formatarDataIso(anoExibido, mesExibido, 1)
                    },
                    onProximoMes = {
                        if (mesExibido == 11) {
                            mesExibido = 0
                            anoExibido += 1
                        } else {
                            mesExibido += 1
                        }
                        dataDestinoIso = formatarDataIso(anoExibido, mesExibido, 1)
                    },
                    onSelecionarData = { novaIso ->
                        dataDestinoIso = novaIso
                    }
                )
                Text(
                    text = "${t(en, "Destino", "Destination")}: ${formatarDataIsoBrCompleta(dataDestinoIso, en)}",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (mesmoDiaOrigem) {
                    Text(
                        text = t(en, "Escolha um dia diferente do dia de origem.", "Choose a different day from the source."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (conflitosDestino > 0) {
                    Text(
                        text = if (tarefasParaCopiar.size == 1) {
                            t(
                                en,
                                "Já existe um evento conflitante neste horário no dia escolhido.",
                                "There is already a conflicting event at this time on the chosen day."
                            )
                        } else {
                            t(
                                en,
                                "$conflitosDestino evento(s) conflita(m) com horários já ocupados neste dia e será(ão) ignorado(s).",
                                "$conflitosDestino event(s) conflict with occupied times on this day and will be skipped."
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !mesmoDiaOrigem && conflitosDestino < tarefasParaCopiar.size,
                shape = MaterialTheme.shapes.medium,
                onClick = { onConfirmarDestino(dataDestinoIso) }
            ) {
                Text(t(en, "Copiar", "Copy"), maxLines = 1, softWrap = false)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(t(en, "Cancelar", "Cancel"), maxLines = 1, softWrap = false)
            }
        }
    )
}

@Composable
private fun SeletorRepeticaoAtividade(
    tipoRepeticao: TipoRepeticao,
    diasSelecionados: Set<DiaDaSemana>,
    diaPadrao: DiaDaSemana,
    onAlterarTipo: (TipoRepeticao) -> Unit,
    onAlternarDia: (DiaDaSemana) -> Unit
) {
    val en = LocalEhIngles.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(t(en, "Repetir", "Repeat"), style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = tipoRepeticao == TipoRepeticao.NENHUMA,
                onClick = { onAlterarTipo(TipoRepeticao.NENHUMA) },
                modifier = Modifier.weight(1f),
                label = {
                    Text(
                        text = t(en, "Não", "No"),
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            )
            FilterChip(
                selected = tipoRepeticao == TipoRepeticao.DIARIA,
                onClick = { onAlterarTipo(TipoRepeticao.DIARIA) },
                modifier = Modifier.weight(1f),
                label = {
                    Text(
                        text = t(en, "Todo dia", "Daily"),
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            )
            FilterChip(
                selected = tipoRepeticao == TipoRepeticao.DIAS_SEMANA,
                onClick = {
                    onAlterarTipo(TipoRepeticao.DIAS_SEMANA)
                    if (diasSelecionados.isEmpty()) {
                        onAlternarDia(diaPadrao)
                    }
                },
                modifier = Modifier.weight(1f),
                label = {
                    Text(
                        text = t(en, "Semana", "Weekly"),
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            )
        }

        if (tipoRepeticao == TipoRepeticao.DIAS_SEMANA) {
            val primeiraLinha = listOf(
                DiaDaSemana.SEGUNDA,
                DiaDaSemana.TERCA,
                DiaDaSemana.QUARTA,
                DiaDaSemana.QUINTA
            )
            val segundaLinha = listOf(
                DiaDaSemana.SEXTA,
                DiaDaSemana.SABADO,
                DiaDaSemana.DOMINGO
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                primeiraLinha.forEach { dia ->
                    FilterChip(
                        selected = dia in diasSelecionados,
                        onClick = { onAlternarDia(dia) },
                        modifier = Modifier.weight(1f),
                        label = {
                            Text(
                                text = dia.siglaLocalizada(en),
                                maxLines = 1,
                                softWrap = false,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                segundaLinha.forEach { dia ->
                    FilterChip(
                        selected = dia in diasSelecionados,
                        onClick = { onAlternarDia(dia) },
                        modifier = Modifier.weight(1f),
                        label = {
                            Text(
                                text = dia.siglaLocalizada(en),
                                maxLines = 1,
                                softWrap = false,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    )
                }
                Spacer(Modifier.weight(1f))
            }
            if (diasSelecionados.isEmpty()) {
                Text(
                    text = t(en, "Selecione pelo menos um dia da semana.", "Select at least one weekday."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun EditarTarefaDialog(
    tarefa: Tarefa,
    dataExibicaoIso: String,
    outrasCompostasNoDia: List<Tarefa>,
    onDismiss: () -> Unit,
    onExcluirSomenteEsteDia: () -> Unit,
    onPararRepeticao: () -> Unit,
    onExcluir: () -> Unit,
    onCopiar: () -> Unit,
    onConfirm: (
        titulo: String,
        horaInicio: Int,
        minInicio: Int,
        horaFim: Int,
        minFim: Int,
        lembreteAtivo: Boolean,
        tipoRepeticao: TipoRepeticao,
        diasRepeticao: Set<DiaDaSemana>
    ) -> Unit
) {
    val en = LocalEhIngles.current
    val ehComposta = tarefa.tipo == TipoAtividade.COMPOSTA
    var titulo by remember(tarefa.id) { mutableStateOf(tarefa.titulo) }
    var horaInicioTexto by remember(tarefa.id) { mutableStateOf(tarefa.hora.toString().padStart(2, '0')) }
    var minInicioTexto by remember(tarefa.id) { mutableStateOf(tarefa.minuto.toString().padStart(2, '0')) }
    var horaFimTexto by remember(tarefa.id) { mutableStateOf(tarefa.horaFim.toString().padStart(2, '0')) }
    var minFimTexto by remember(tarefa.id) { mutableStateOf(tarefa.minutoFim.toString().padStart(2, '0')) }
    var lembreteAtivo by remember(tarefa.id) { mutableStateOf(tarefa.lembreteAtivo) }
    var tipoRepeticao by remember(tarefa.id) { mutableStateOf(tarefa.tipoRepeticao) }
    var diasRepeticao by remember(tarefa.id) { mutableStateOf(tarefa.diasRepeticao) }
    var confirmarExclusao by remember(tarefa.id) { mutableStateOf(false) }

    val horaInicio = horaInicioTexto.toIntOrNull()?.takeIf { it in 0..23 }
    val minInicio = minInicioTexto.toIntOrNull()?.takeIf { it in 0..59 }
    val horaFim = horaFimTexto.toIntOrNull()?.takeIf { it in 0..23 }
    val minFim = minFimTexto.toIntOrNull()?.takeIf { it in 0..59 }

    val erroHorario: String? = if (
        ehComposta &&
        horaInicio != null && minInicio != null && horaFim != null && minFim != null
    ) {
        val iniMin = horaInicio * 60 + minInicio
        val fimMin = horaFim * 60 + minFim
        when {
            fimMin <= iniMin -> t(en, "A hora de fim deve ser maior que a de início.", "End time must be after start time.")
            outrasCompostasNoDia.any {
                intervalosConflitam(iniMin, fimMin, it.inicioEmMinutos(), it.fimEmMinutos())
            } -> t(en, "Já existe outra atividade composta neste horário.", "Another event already exists at this time.")
            else -> null
        }
    } else null

    val repeticaoValida = tipoRepeticao != TipoRepeticao.DIAS_SEMANA || diasRepeticao.isNotEmpty()
    val podeSalvar = titulo.isNotBlank() && repeticaoValida && (
        !ehComposta ||
            (horaInicio != null && minInicio != null && horaFim != null && minFim != null && erroHorario == null)
        )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(t(en, "Editar atividade", "Edit activity"))
                Text(
                    text = formatarDataIsoBrCompleta(dataExibicaoIso, en),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = titulo,
                    onValueChange = { titulo = it },
                    label = { Text(t(en, "Nome da atividade ou evento", "Activity or event name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (ehComposta) {
                    Text(t(en, "Início", "Start"), style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = horaInicioTexto,
                            onValueChange = { if (it.length <= 2) horaInicioTexto = it.filter(Char::isDigit) },
                            label = { Text(t(en, "Hora", "Hour")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minInicioTexto,
                            onValueChange = { if (it.length <= 2) minInicioTexto = it.filter(Char::isDigit) },
                            label = { Text("Min") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(t(en, "Fim", "End"), style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = horaFimTexto,
                            onValueChange = { if (it.length <= 2) horaFimTexto = it.filter(Char::isDigit) },
                            label = { Text(t(en, "Hora", "Hour")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minFimTexto,
                            onValueChange = { if (it.length <= 2) minFimTexto = it.filter(Char::isDigit) },
                            label = { Text("Min") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (erroHorario != null) {
                        Text(
                            text = erroHorario,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = t(en, "Lembrete no horário", "Remind at start time"),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Switch(checked = lembreteAtivo, onCheckedChange = { lembreteAtivo = it })
                    }
                }

                SeletorRepeticaoAtividade(
                    tipoRepeticao = tipoRepeticao,
                    diasSelecionados = diasRepeticao,
                    diaPadrao = diaDaSemanaDeIso(dataExibicaoIso),
                    onAlterarTipo = { tipoRepeticao = it },
                    onAlternarDia = { dia ->
                        diasRepeticao = if (dia in diasRepeticao) diasRepeticao - dia else diasRepeticao + dia
                    }
                )

                HorizontalDivider()

                if (tarefa.ehRecorrente()) {
                    OutlinedButton(
                        onClick = onPararRepeticao,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(t(en, "Parar de repetir", "Stop repeating"), maxLines = 1, softWrap = false)
                    }
                }

                OutlinedButton(
                    onClick = onCopiar,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(t(en, "Copiar para outro dia", "Copy to another day"), maxLines = 1, softWrap = false)
                }

                if (!confirmarExclusao) {
                    OutlinedButton(
                        onClick = { confirmarExclusao = true },
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = t(en, "Excluir atividade", "Delete activity"),
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                } else if (tarefa.ehRecorrente()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = t(en, "Esta atividade se repete. Como deseja excluir?", "This activity repeats. How do you want to delete it?"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        OutlinedButton(
                            onClick = onExcluirSomenteEsteDia,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(t(en, "Apagar só este dia", "Delete only this day"), maxLines = 1, softWrap = false)
                        }
                        Button(
                            onClick = onExcluir,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(t(en, "Apagar todas as repetições", "Delete all repetitions"), maxLines = 1, softWrap = false)
                        }
                        TextButton(
                            onClick = { confirmarExclusao = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(t(en, "Manter", "Keep"), maxLines = 1, softWrap = false)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = t(en, "Tem certeza que deseja excluir esta atividade?", "Are you sure you want to delete this activity?"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { confirmarExclusao = false },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(t(en, "Manter", "Keep"), maxLines = 1, softWrap = false)
                            }
                            Button(
                                onClick = onExcluir,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(t(en, "Confirmar", "Confirm"), maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = podeSalvar,
                shape = MaterialTheme.shapes.medium,
                onClick = {
                    onConfirm(
                        titulo,
                        horaInicio ?: 0,
                        minInicio ?: 0,
                        horaFim ?: 0,
                        minFim ?: 0,
                        lembreteAtivo,
                        tipoRepeticao,
                        diasRepeticao
                    )
                }
            ) {
                Text(t(en, "Salvar", "Save"), maxLines = 1, softWrap = false)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(t(en, "Cancelar", "Cancel"), maxLines = 1, softWrap = false)
            }
        }
    )
}

@Composable
private fun NovaTarefaDialog(
    diaInicial: DiaDaSemana,
    dataIso: String,
    compostasExistentesNoDia: List<Tarefa>,
    onDismiss: () -> Unit,
    onConfirm: (
        titulo: String,
        dia: DiaDaSemana,
        horaInicio: Int,
        minInicio: Int,
        horaFim: Int,
        minFim: Int,
        tipo: TipoAtividade,
        lembreteAtivo: Boolean,
        tipoRepeticao: TipoRepeticao,
        diasRepeticao: Set<DiaDaSemana>
    ) -> Unit
) {
    val en = LocalEhIngles.current
    var titulo by remember { mutableStateOf("") }
    var tipoSelecionado by remember { mutableStateOf(TipoAtividade.SIMPLES) }
    var horaInicioTexto by remember { mutableStateOf("00") }
    var minInicioTexto by remember { mutableStateOf("00") }
    var horaFimTexto by remember { mutableStateOf("00") }
    var minFimTexto by remember { mutableStateOf("00") }
    var lembreteAtivo by remember { mutableStateOf(true) }
    var tipoRepeticao by remember { mutableStateOf(TipoRepeticao.NENHUMA) }
    var diasRepeticao by remember { mutableStateOf(setOf(diaInicial)) }

    val horaInicio = horaInicioTexto.toIntOrNull()?.takeIf { it in 0..23 }
    val minInicio = minInicioTexto.toIntOrNull()?.takeIf { it in 0..59 }
    val horaFim = horaFimTexto.toIntOrNull()?.takeIf { it in 0..23 }
    val minFim = minFimTexto.toIntOrNull()?.takeIf { it in 0..59 }

    val erroHorario: String? = if (
        tipoSelecionado == TipoAtividade.COMPOSTA &&
        horaInicio != null && minInicio != null && horaFim != null && minFim != null
    ) {
        val iniMin = horaInicio * 60 + minInicio
        val fimMin = horaFim * 60 + minFim
        when {
            fimMin <= iniMin -> t(en, "A hora de fim deve ser maior que a de início.", "End time must be after start time.")
            compostasExistentesNoDia.any {
                intervalosConflitam(iniMin, fimMin, it.inicioEmMinutos(), it.fimEmMinutos())
            } -> t(en, "Já existe outra atividade composta neste horário.", "Another event already exists at this time.")
            else -> null
        }
    } else null

    val repeticaoValida = tipoRepeticao != TipoRepeticao.DIAS_SEMANA || diasRepeticao.isNotEmpty()
    val podeSalvar = titulo.isNotBlank() && repeticaoValida && (
        tipoSelecionado == TipoAtividade.SIMPLES ||
            (horaInicio != null && minInicio != null && horaFim != null && minFim != null && erroHorario == null)
        )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(t(en, "Nova atividade", "New activity"))
                Text(
                    text = formatarDataIsoBrCompleta(dataIso, en),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = titulo,
                    onValueChange = { titulo = it },
                    label = { Text(t(en, "Nome da atividade ou evento", "Activity or event name")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TipoAtividade.entries.forEach { tipo ->
                        FilterChip(
                            selected = tipo == tipoSelecionado,
                            onClick = { tipoSelecionado = tipo },
                            modifier = Modifier.weight(1f),
                            label = {
                                Text(
                                    text = if (tipo == TipoAtividade.SIMPLES) {
                                        t(en, "Simples", "Simple")
                                    } else {
                                        t(en, "Evento", "Event")
                                    },
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }

                if (tipoSelecionado == TipoAtividade.COMPOSTA) {
                    Text(t(en, "Início", "Start"), style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = horaInicioTexto,
                            onValueChange = { if (it.length <= 2) horaInicioTexto = it.filter(Char::isDigit) },
                            label = { Text(t(en, "Hora", "Hour")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minInicioTexto,
                            onValueChange = { if (it.length <= 2) minInicioTexto = it.filter(Char::isDigit) },
                            label = { Text("Min") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(t(en, "Fim", "End"), style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = horaFimTexto,
                            onValueChange = { if (it.length <= 2) horaFimTexto = it.filter(Char::isDigit) },
                            label = { Text(t(en, "Hora", "Hour")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = minFimTexto,
                            onValueChange = { if (it.length <= 2) minFimTexto = it.filter(Char::isDigit) },
                            label = { Text("Min") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (erroHorario != null) {
                        Text(
                            text = erroHorario,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = t(en, "Avisar no início", "Remind at start"),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = lembreteAtivo,
                            onCheckedChange = { lembreteAtivo = it }
                        )
                    }
                } else {
                    Text(
                        text = t(
                            en,
                            "Atividade simples: apenas um item com check (feito / não feito), sem horário fixo.",
                            "Simple activity: a checkable item (done / not done), with no fixed time."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SeletorRepeticaoAtividade(
                    tipoRepeticao = tipoRepeticao,
                    diasSelecionados = diasRepeticao,
                    diaPadrao = diaInicial,
                    onAlterarTipo = { tipoRepeticao = it },
                    onAlternarDia = { dia ->
                        diasRepeticao = if (dia in diasRepeticao) diasRepeticao - dia else diasRepeticao + dia
                    }
                )
            }
        },
        confirmButton = {
            Button(
                enabled = podeSalvar,
                shape = MaterialTheme.shapes.medium,
                onClick = {
                    onConfirm(
                        titulo,
                        diaInicial,
                        horaInicio ?: 0,
                        minInicio ?: 0,
                        horaFim ?: 0,
                        minFim ?: 0,
                        tipoSelecionado,
                        lembreteAtivo,
                        tipoRepeticao,
                        diasRepeticao
                    )
                }
            ) {
                Text(t(en, "Salvar", "Save"), maxLines = 1, softWrap = false)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(t(en, "Cancelar", "Cancel"), maxLines = 1, softWrap = false)
            }
        }
    )
}

package com.tempotarefa.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.tempotarefa.domain.AgendadorLembrete
import com.tempotarefa.domain.DiaDaSemana
import com.tempotarefa.domain.SubAtividade
import com.tempotarefa.domain.Tarefa
import com.tempotarefa.domain.TarefaRepository
import com.tempotarefa.domain.TemaCustomizado
import com.tempotarefa.domain.TemasPadrao
import com.tempotarefa.domain.TipoAtividade
import com.tempotarefa.domain.formatarDuracao
import com.tempotarefa.domain.intervalosConflitam
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.UUID
import kotlin.math.abs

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

private fun encontrarAlvoParaAgora(tarefas: List<Tarefa>): AlvoFoco? {
    if (tarefas.isEmpty()) return null
    val agora = Calendar.getInstance()
    val diaAtual = DiaDaSemana.fromCalendarDayOfWeek(agora.get(Calendar.DAY_OF_WEEK))
    val minutosAgora = agora.get(Calendar.HOUR_OF_DAY) * 60 + agora.get(Calendar.MINUTE)

    val compostasHoje = tarefas.filter {
        it.diaDaSemana == diaAtual && it.tipo == TipoAtividade.COMPOSTA && !it.concluida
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

    val primeira = tarefas.firstOrNull { it.tipo == TipoAtividade.COMPOSTA && !it.concluida }
        ?: tarefas.firstOrNull { !it.concluida }
        ?: tarefas.first()
    return AlvoFoco(primeira.id, primeira.subAtividades.firstOrNull()?.id)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TempoTarefaApp(
    repository: TarefaRepository,
    agendador: AgendadorLembrete,
    tarefaInicialId: String? = null,
    temasDisponiveis: List<TemaCustomizado> = TemasPadrao.TODOS,
    temaAtual: TemaCustomizado = TemasPadrao.CLARO,
    mensagemTema: String? = null,
    onSelecionarTema: (TemaCustomizado) -> Unit = {},
    onImportarTemaJson: () -> Unit = {},
    onExcluirTemaImportado: (TemaCustomizado) -> Unit = {}
) {
    val hojeCal = remember { Calendar.getInstance() }
    val diaHoje = remember {
        DiaDaSemana.fromCalendarDayOfWeek(hojeCal.get(Calendar.DAY_OF_WEEK))
    }

    var tarefas by remember { mutableStateOf(repository.listarTodas()) }
    var abaAtual by remember { mutableStateOf(AbaPrincipal.FOCO) }
    var diaSelecionadoAgenda by remember { mutableStateOf(diaHoje) }
    var mostrarDialogNovaTarefa by remember { mutableStateOf(false) }
    var tarefaCompostaAbertaId by remember { mutableStateOf<String?>(null) }
    var mostrarConfiguracoes by remember { mutableStateOf(false) }

    var alvoSelecionado by remember {
        mutableStateOf(
            if (tarefaInicialId != null) AlvoFoco(tarefaInicialId)
            else encontrarAlvoParaAgora(tarefas)
        )
    }

    var cronometroRodando by remember { mutableStateOf(false) }
    var segundosSessao by remember { mutableLongStateOf(0L) }

    LaunchedEffect(cronometroRodando) {
        while (cronometroRodando) {
            delay(1000L)
            segundosSessao += 1L
        }
    }

    LaunchedEffect(tarefas) {
        val atual = alvoSelecionado
        val tarefaExiste = atual != null && tarefas.any { it.id == atual.tarefaId }
        if (!tarefaExiste) {
            alvoSelecionado = encontrarAlvoParaAgora(tarefas)
        } else if (atual != null && atual.subAtividadeId != null) {
            val tarefa = tarefas.first { it.id == atual.tarefaId }
            if (tarefa.subAtividades.none { it.id == atual.subAtividadeId }) {
                alvoSelecionado = AlvoFoco(tarefa.id, null)
            }
        }
    }

    fun atualizarTarefas(novaLista: List<Tarefa>) {
        tarefas = novaLista
        repository.salvarTodas(novaLista)
    }

    fun salvarTempoAtual() {
        val alvo = alvoSelecionado ?: return
        if (segundosSessao > 0) {
            val atualizadas = tarefas.map { tarefa ->
                if (tarefa.id != alvo.tarefaId) {
                    tarefa
                } else if (alvo.subAtividadeId == null) {
                    tarefa.copy(tempoRegistradoSegundos = tarefa.tempoRegistradoSegundos + segundosSessao)
                } else {
                    tarefa.copy(
                        subAtividades = tarefa.subAtividades.map { sub ->
                            if (sub.id == alvo.subAtividadeId) {
                                sub.copy(tempoRegistradoSegundos = sub.tempoRegistradoSegundos + segundosSessao)
                            } else sub
                        }
                    )
                }
            }
            atualizarTarefas(atualizadas)
            segundosSessao = 0L
        }
        cronometroRodando = false
    }

    if (mostrarConfiguracoes) {
        TelaConfiguracoes(
            temasDisponiveis = temasDisponiveis,
            temaAtual = temaAtual,
            mensagemTema = mensagemTema,
            onSelecionarTema = onSelecionarTema,
            onImportarTemaJson = onImportarTemaJson,
            onExcluirTemaImportado = onExcluirTemaImportado,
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
                    cronometroRodando = false
                    segundosSessao = 0L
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
                                AbaPrincipal.TEMPO -> "Tempo por Atividade"
                                AbaPrincipal.FOCO -> "Modo Foco"
                                AbaPrincipal.AGENDA -> "Agenda • ${diaSelecionadoAgenda.nomeCompleto}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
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
                        label = { Text(aba.titulo) },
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
                        alvoSelecionado = alvoSelecionado,
                        cronometroRodando = cronometroRodando,
                        segundosSessao = segundosSessao,
                        onSelecionarTarefa = { novaTarefa ->
                            val novoAlvo = AlvoFoco(
                                tarefaId = novaTarefa.id,
                                subAtividadeId = novaTarefa.subAtividades.firstOrNull()?.id
                            )
                            if (novoAlvo != alvoSelecionado) {
                                salvarTempoAtual()
                                alvoSelecionado = novoAlvo
                            }
                        },
                        onSelecionarSubAtividade = { subId ->
                            val tarefaId = alvoSelecionado?.tarefaId ?: return@TelaFocoPrincipal
                            val novoAlvo = AlvoFoco(tarefaId, subId)
                            if (novoAlvo != alvoSelecionado) {
                                salvarTempoAtual()
                                alvoSelecionado = novoAlvo
                            }
                        },
                        onAlternarCronometro = {
                            if (alvoSelecionado != null) {
                                cronometroRodando = !cronometroRodando
                            }
                        },
                        onSalvarTempo = { salvarTempoAtual() },
                        onIrParaAgenda = {
                            abaAtual = AbaPrincipal.AGENDA
                            mostrarDialogNovaTarefa = true
                        }
                    )
                }

                AbaPrincipal.AGENDA -> {
                    TelaAgendaCalendario(
                        tarefas = tarefas,
                        diaSelecionado = diaSelecionadoAgenda,
                        onSelecionarDia = { diaSelecionadoAgenda = it },
                        onAbrirComposta = { tarefa ->
                            tarefaCompostaAbertaId = tarefa.id
                        },
                        onIniciarFoco = { tarefa ->
                            val novoAlvo = AlvoFoco(
                                tarefaId = tarefa.id,
                                subAtividadeId = tarefa.subAtividades.firstOrNull()?.id
                            )
                            if (novoAlvo != alvoSelecionado) {
                                salvarTempoAtual()
                                alvoSelecionado = novoAlvo
                            }
                            abaAtual = AbaPrincipal.FOCO
                        },
                        onAlternarConcluida = { tarefa, marcada ->
                            val atualizadas = tarefas.map {
                                if (it.id == tarefa.id) it.copy(concluida = marcada) else it
                            }
                            atualizarTarefas(atualizadas)
                        },
                        onExcluir = { tarefa ->
                            if (alvoSelecionado?.tarefaId == tarefa.id) {
                                cronometroRodando = false
                                segundosSessao = 0L
                            }
                            agendador.cancelar(tarefa.id)
                            atualizarTarefas(tarefas.filterNot { it.id == tarefa.id })
                        }
                    )
                }
            }
        }
    }

    if (mostrarDialogNovaTarefa) {
        val compostasDoDia = remember(tarefas, diaSelecionadoAgenda) {
            tarefas.filter {
                it.diaDaSemana == diaSelecionadoAgenda && it.tipo == TipoAtividade.COMPOSTA
            }
        }
        NovaTarefaDialog(
            diaInicial = diaSelecionadoAgenda,
            compostasExistentesNoDia = compostasDoDia,
            onDismiss = { mostrarDialogNovaTarefa = false },
            onConfirm = { titulo, dia, horaInicio, minInicio, horaFim, minFim, tipo, lembreteAtivo ->
                val nova = Tarefa(
                    id = UUID.randomUUID().toString(),
                    titulo = titulo.trim(),
                    diaDaSemana = dia,
                    hora = if (tipo == TipoAtividade.COMPOSTA) horaInicio else 0,
                    minuto = if (tipo == TipoAtividade.COMPOSTA) minInicio else 0,
                    horaFim = if (tipo == TipoAtividade.COMPOSTA) horaFim else 0,
                    minutoFim = if (tipo == TipoAtividade.COMPOSTA) minFim else 0,
                    tipo = tipo,
                    lembreteAtivo = tipo == TipoAtividade.COMPOSTA && lembreteAtivo
                )
                val novaLista = tarefas + nova
                atualizarTarefas(novaLista)
                if (nova.lembreteAtivo) {
                    agendador.agendar(nova)
                }
                if (alvoSelecionado == null) {
                    alvoSelecionado = encontrarAlvoParaAgora(novaLista) ?: AlvoFoco(nova.id)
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
    mensagemTema: String?,
    onSelecionarTema: (TemaCustomizado) -> Unit,
    onImportarTemaJson: () -> Unit,
    onExcluirTemaImportado: (TemaCustomizado) -> Unit,
    onVoltar: () -> Unit
) {
    var abaConfig by remember { mutableIntStateOf(0) } // 0 = Doação, 1 = Temas
    var mostrarModeloJson by remember { mutableStateOf(false) }
    var apoiosAnuncio by remember { mutableIntStateOf(0) }
    var mensagemDoacao by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Configurações", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    TextButton(onClick = onVoltar) { Text("← Voltar") }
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
                    text = { Text("Doação") }
                )
                Tab(
                    selected = abaConfig == 1,
                    onClick = { abaConfig = 1 },
                    text = { Text("Temas") }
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
                                containerColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Apoie o TempoTarefa",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Este app é gratuito e de código aberto (Apache 2.0). Você pode apoiar o desenvolvimento sem gastar nada assistindo a um anúncio voluntário ou fazendo uma doação direta.",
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
                                    text = "Doação gratuita (Anúncio)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Assista a um anúncio curto opcional para apoiar o projeto sem pagar nada.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (apoiosAnuncio > 0) {
                                    Text(
                                        text = "Apoios nesta sessão: $apoiosAnuncio",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Button(
                                    onClick = {
                                        apoiosAnuncio += 1
                                        mensagemDoacao = "Obrigado pelo apoio! (Modo de teste: conecte o ID do AdMob quando publicar.)"
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Assistir anúncio para apoiar")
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
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Doação direta",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Em breve você poderá adicionar aqui sua chave Pix, GitHub Sponsors ou Ko-fi.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Sobre o TempoTarefa",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Código aberto • Licença Apache 2.0 • Copyright 2026 Marcos.",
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
                                        text = tema.nome,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = buildString {
                                            append("Cantos: ${tema.cornerRadiusDp}dp")
                                            if (tema.fonteMonoespacada) append(" • Fonte Terminal")
                                            if (tema.importado) append(" • Importado")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (tema.importado) {
                                    TextButton(onClick = { onExcluirTemaImportado(tema) }) {
                                        Text("Excluir", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                                if (selecionado) {
                                    Text(
                                        text = "Ativo",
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
                                Text("Importar .json")
                            }
                            OutlinedButton(
                                onClick = { mostrarModeloJson = true },
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Ver modelo")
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
            title = { Text("Modelo de tema (.json)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Crie um arquivo .json com este formato (cornerRadiusDp = 0 deixa quadrado, 16-24 deixa bem redondo):",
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
                    Text("Fechar")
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
    var mostrarDialogNovaSub by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(tarefa.titulo, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${tarefa.diaDaSemana.nomeCompleto} • ${tarefa.intervaloFormatado()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    TextButton(onClick = onVoltar) { Text("← Voltar") }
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
                            text = "Tempo total no evento",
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
                        Text("Focar evento")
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
                        text = "Toque no + para adicionar atividades com horário dentro de ${tarefa.intervaloFormatado()}.",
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
                                        text = if (sub.ehSimples) "Simples" else sub.intervaloFormatado(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (sub.tempoRegistradoSegundos > 0) {
                                        Text(
                                            text = "Tempo: ${formatarDuracao(sub.tempoRegistradoSegundos)}",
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
                                        Text("Focar")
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
            fimMin <= iniMin -> "Informe um horário válido (fim maior que início)."
            evento.subAtividades.any {
                !it.ehSimples && intervalosConflitam(iniMin, fimMin, it.inicioEmMinutos(), it.fimEmMinutos())
            } -> "Este horário conflita com outra tarefa deste evento."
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
                Text("Novo item no evento")
                Text(
                    text = "${evento.titulo} (${evento.intervaloFormatado()})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = titulo,
                    onValueChange = { titulo = it },
                    label = { Text("Nome") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !ehSimples,
                        onClick = { ehSimples = false },
                        label = { Text("Tarefa (com horário)") }
                    )
                    FilterChip(
                        selected = ehSimples,
                        onClick = { ehSimples = true },
                        label = { Text("Simples") }
                    )
                }
                if (!ehSimples) {
                    Text("Início", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = horaInicioTexto,
                            onValueChange = { if (it.length <= 2) horaInicioTexto = it.filter(Char::isDigit) },
                            label = { Text("Hora") },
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
                    Text("Fim", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = horaFimTexto,
                            onValueChange = { if (it.length <= 2) horaFimTexto = it.filter(Char::isDigit) },
                            label = { Text("Hora") },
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
                        text = "Atividade simples: apenas nome e check (sem horário).",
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
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun TelaTempoAtividades(
    tarefas: List<Tarefa>,
    alvoEmAndamento: AlvoFoco?,
    segundosEmAndamento: Long,
    onIrParaFoco: (AlvoFoco) -> Unit
) {
    fun tempoTarefa(tarefa: Tarefa): Long {
        val extra = if (alvoEmAndamento?.tarefaId == tarefa.id) segundosEmAndamento else 0L
        return tarefa.tempoTotalSegundos() + extra
    }

    val totalGeral = tarefas.sumOf { tempoTarefa(it) }
    val ordenadas = remember(tarefas, alvoEmAndamento, segundosEmAndamento) {
        tarefas.sortedByDescending { tempoTarefa(it) }
    }
    val maiorTempo = ordenadas.maxOfOrNull { tempoTarefa(it) }?.coerceAtLeast(1L) ?: 1L

    if (tarefas.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Nenhuma atividade registrada",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Quando você cronometrar suas atividades, o tempo dedicado a cada uma aparecerá aqui.",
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
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Tempo total cronometrado",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = formatarDuracao(totalGeral),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        items(ordenadas, key = { it.id }) { tarefa ->
            val segundos = tempoTarefa(tarefa)
            val progresso = (segundos.toFloat() / maiorTempo.toFloat()).coerceIn(0f, 1f)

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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tarefa.titulo,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (tarefa.tipo == TipoAtividade.COMPOSTA) {
                                    "${tarefa.diaDaSemana.nomeCompleto} • ${tarefa.intervaloFormatado()} • Composta"
                                } else {
                                    "${tarefa.diaDaSemana.nomeCompleto} • Simples"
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
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    LinearProgressIndicator(
                        progress = { progresso },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                    )

                    if (tarefa.tipo == TipoAtividade.COMPOSTA && tarefa.subAtividades.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(8.dp))
                        tarefa.subAtividades.forEach { sub ->
                            val subSegundos = sub.tempoRegistradoSegundos +
                                if (alvoEmAndamento == AlvoFoco(tarefa.id, sub.id)) segundosEmAndamento else 0L
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onIrParaFoco(AlvoFoco(tarefa.id, sub.id)) }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "• ${sub.titulo} (${sub.intervaloFormatado()})",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(
                                    text = formatarDuracao(subSegundos),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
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
    alvoSelecionado: AlvoFoco?,
    cronometroRodando: Boolean,
    segundosSessao: Long,
    onSelecionarTarefa: (Tarefa) -> Unit,
    onSelecionarSubAtividade: (String?) -> Unit,
    onAlternarCronometro: () -> Unit,
    onSalvarTempo: () -> Unit,
    onIrParaAgenda: () -> Unit
) {
    var menuTarefaAberto by remember { mutableStateOf(false) }
    var menuSubAberto by remember { mutableStateOf(false) }

    val tarefaAtual = tarefas.firstOrNull { it.id == alvoSelecionado?.tarefaId }
    val subAtual = tarefaAtual?.subAtividades?.firstOrNull { it.id == alvoSelecionado?.subAtividadeId }

    val tempoAcumuladoAtual = when {
        subAtual != null -> subAtual.tempoRegistradoSegundos
        tarefaAtual != null -> tarefaAtual.tempoTotalSegundos()
        else -> 0L
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (tarefas.isEmpty()) {
            Text(
                text = "Nenhuma atividade programada ainda",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Cadastre sua primeira atividade na Agenda para começar a cronometrar.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onIrParaAgenda,
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Criar primeira atividade")
            }
            return
        }

        // 1ª caixa de seleção: Evento / Atividade principal
        ExposedDropdownMenuBox(
            expanded = menuTarefaAberto,
            onExpandedChange = { menuTarefaAberto = !menuTarefaAberto },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = tarefaAtual?.titulo ?: "Selecione uma atividade",
                onValueChange = {},
                readOnly = true,
                label = { Text("Evento / Atividade") },
                supportingText = tarefaAtual?.let { t ->
                    {
                        Text(
                            if (t.tipo == TipoAtividade.COMPOSTA) {
                                "${t.diaDaSemana.sigla} • ${t.intervaloFormatado()}"
                            } else {
                                "${t.diaDaSemana.sigla} • Simples"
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
                tarefas.forEach { tarefa ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(tarefa.titulo, fontWeight = FontWeight.Medium)
                                Text(
                                    text = if (tarefa.tipo == TipoAtividade.COMPOSTA) {
                                        "${tarefa.diaDaSemana.nomeCompleto} • ${tarefa.intervaloFormatado()}"
                                    } else {
                                        "${tarefa.diaDaSemana.nomeCompleto} • Simples"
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
                    value = subAtual?.let { "${it.titulo} (${it.intervaloFormatado()})" } ?: "Evento geral",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Atividade do evento") },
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
                        text = { Text("Evento geral") },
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

        Spacer(Modifier.height(28.dp))

        Text(
            text = formatarDuracao(segundosSessao),
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Bold
        )

        if (tarefaAtual != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Total acumulado: ${formatarDuracao(tempoAcumuladoAtual + segundosSessao)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(32.dp))

        Button(
            onClick = onAlternarCronometro,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
        ) {
            Text(
                text = when {
                    cronometroRodando -> "Pausar cronômetro"
                    segundosSessao > 0 -> "Retomar atividade"
                    else -> "Iniciar cronômetro"
                },
                style = MaterialTheme.typography.titleMedium
            )
        }

        if (segundosSessao > 0) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = onSalvarTempo,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Salvar tempo registrado")
            }
        }
    }
}

@Composable
private fun TelaAgendaCalendario(
    tarefas: List<Tarefa>,
    diaSelecionado: DiaDaSemana,
    onSelecionarDia: (DiaDaSemana) -> Unit,
    onAbrirComposta: (Tarefa) -> Unit,
    onIniciarFoco: (Tarefa) -> Unit,
    onAlternarConcluida: (Tarefa, Boolean) -> Unit,
    onExcluir: (Tarefa) -> Unit
) {
    val hoje = remember { Calendar.getInstance() }
    var anoExibido by remember { mutableIntStateOf(hoje.get(Calendar.YEAR)) }
    var mesExibido by remember { mutableIntStateOf(hoje.get(Calendar.MONTH)) }
    var diaMesSelecionado by remember { mutableIntStateOf(hoje.get(Calendar.DAY_OF_MONTH)) }

    val diasComTarefa = remember(tarefas) {
        tarefas.map { it.diaDaSemana }.toSet()
    }

    val tarefasDoDia = remember(tarefas, diaSelecionado) {
        tarefas
            .filter { it.diaDaSemana == diaSelecionado }
            .sortedWith(
                compareBy<Tarefa> { it.tipo == TipoAtividade.SIMPLES }
                    .thenBy { it.hora }
                    .thenBy { it.minuto }
            )
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CalendarioMensalCard(
                ano = anoExibido,
                mes = mesExibido,
                diaMesSelecionado = diaMesSelecionado,
                hojeAno = hoje.get(Calendar.YEAR),
                hojeMes = hoje.get(Calendar.MONTH),
                hojeDia = hoje.get(Calendar.DAY_OF_MONTH),
                diasDaSemanaComTarefa = diasComTarefa,
                onMesAnterior = {
                    if (mesExibido == 0) {
                        mesExibido = 11
                        anoExibido -= 1
                    } else {
                        mesExibido -= 1
                    }
                    diaMesSelecionado = 1
                },
                onProximoMes = {
                    if (mesExibido == 11) {
                        mesExibido = 0
                        anoExibido += 1
                    } else {
                        mesExibido += 1
                    }
                    diaMesSelecionado = 1
                },
                onSelecionarData = { diaDoMes, diaSemana ->
                    diaMesSelecionado = diaDoMes
                    onSelecionarDia(diaSemana)
                }
            )
        }

        item {
            Text(
                text = "Atividades de ${diaSelecionado.nomeCompleto}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 4.dp)
            )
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
                            text = "Nenhuma atividade para ${diaSelecionado.nomeCompleto}",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Toque no botão + para adicionar uma atividade neste dia.",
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
                    onAbrirComposta = { onAbrirComposta(tarefa) },
                    onIniciarFoco = { onIniciarFoco(tarefa) },
                    onAlternarConcluida = { marcada -> onAlternarConcluida(tarefa, marcada) },
                    onExcluir = { onExcluir(tarefa) }
                )
            }
        }
    }
}

@Composable
private fun CalendarioMensalCard(
    ano: Int,
    mes: Int,
    diaMesSelecionado: Int,
    hojeAno: Int,
    hojeMes: Int,
    hojeDia: Int,
    diasDaSemanaComTarefa: Set<DiaDaSemana>,
    onMesAnterior: () -> Unit,
    onProximoMes: () -> Unit,
    onSelecionarData: (Int, DiaDaSemana) -> Unit
) {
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
        modifier = Modifier.fillMaxWidth(),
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
                    text = "${NOMES_MESES[mes]} $ano",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onProximoMes) { Text("▶") }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("D", "S", "T", "Q", "Q", "S", "S").forEach { letra ->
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
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (coluna in 0 until 7) {
                        val indice = linha * 7 + coluna
                        val diaDoMes = indice - offsetInicio + 1
                        if (diaDoMes in 1..totalDiasMes) {
                            val diaSemana = DiaDaSemana.fromCalendarDayOfWeek(coluna + 1)
                            val ehSelecionado = diaDoMes == diaMesSelecionado
                            val ehHoje = ano == hojeAno && mes == hojeMes && diaDoMes == hojeDia
                            val temTarefa = diaSemana in diasDaSemanaComTarefa

                            Box(
                                modifier = Modifier
                                    .weight(1f)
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
                                    .clickable { onSelecionarData(diaDoMes, diaSemana) },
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
                        } else {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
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
    onAbrirComposta: () -> Unit,
    onIniciarFoco: () -> Unit,
    onAlternarConcluida: (Boolean) -> Unit,
    onExcluir: () -> Unit
) {
    val ehComposta = tarefa.tipo == TipoAtividade.COMPOSTA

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
                    checked = tarefa.concluida,
                    onCheckedChange = onAlternarConcluida
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tarefa.titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (tarefa.concluida) TextDecoration.LineThrough else null
                    )
                    Text(
                        text = if (ehComposta) {
                            buildString {
                                append(tarefa.intervaloFormatado())
                                append(" • Composta (${tarefa.subAtividades.size} itens)")
                                if (tarefa.lembreteAtivo) append(" • 🔔")
                            }
                        } else {
                            "Atividade simples"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (tarefa.tempoTotalSegundos() > 0) {
                        Text(
                            text = "Tempo cronometrado: ${formatarDuracao(tarefa.tempoTotalSegundos())}",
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onExcluir) {
                        Text("Excluir", color = MaterialTheme.colorScheme.error)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onAbrirComposta,
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text("Abrir itens")
                        }
                        Button(
                            onClick = onIniciarFoco,
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text("Foco")
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onExcluir) {
                        Text("Excluir", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun NovaTarefaDialog(
    diaInicial: DiaDaSemana,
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
        lembreteAtivo: Boolean
    ) -> Unit
) {
    var titulo by remember { mutableStateOf("") }
    var tipoSelecionado by remember { mutableStateOf(TipoAtividade.SIMPLES) }
    var horaInicioTexto by remember { mutableStateOf("00") }
    var minInicioTexto by remember { mutableStateOf("00") }
    var horaFimTexto by remember { mutableStateOf("00") }
    var minFimTexto by remember { mutableStateOf("00") }
    var lembreteAtivo by remember { mutableStateOf(true) }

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
            fimMin <= iniMin -> "A hora de fim deve ser maior que a de início."
            compostasExistentesNoDia.any {
                intervalosConflitam(iniMin, fimMin, it.inicioEmMinutos(), it.fimEmMinutos())
            } -> "Já existe outra atividade composta neste horário."
            else -> null
        }
    } else null

    val podeSalvar = titulo.isNotBlank() && (
        tipoSelecionado == TipoAtividade.SIMPLES ||
            (horaInicio != null && minInicio != null && horaFim != null && minFim != null && erroHorario == null)
        )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Nova atividade")
                Text(
                    text = diaInicial.nomeCompleto,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = titulo,
                    onValueChange = { titulo = it },
                    label = { Text("Nome da atividade ou evento") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TipoAtividade.entries.forEach { tipo ->
                        FilterChip(
                            selected = tipo == tipoSelecionado,
                            onClick = { tipoSelecionado = tipo },
                            label = {
                                Text(
                                    if (tipo == TipoAtividade.SIMPLES) "Simples"
                                    else "Composta (Evento)"
                                )
                            }
                        )
                    }
                }

                if (tipoSelecionado == TipoAtividade.COMPOSTA) {
                    Text("Início", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = horaInicioTexto,
                            onValueChange = { if (it.length <= 2) horaInicioTexto = it.filter(Char::isDigit) },
                            label = { Text("Hora") },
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

                    Text("Fim", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = horaFimTexto,
                            onValueChange = { if (it.length <= 2) horaFimTexto = it.filter(Char::isDigit) },
                            label = { Text("Hora") },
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
                        Text("Avisar no horário de início")
                        Switch(
                            checked = lembreteAtivo,
                            onCheckedChange = { lembreteAtivo = it }
                        )
                    }
                } else {
                    Text(
                        text = "Atividade simples: apenas um item com check (feito / não feito), sem horário fixo.",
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
                    onConfirm(
                        titulo,
                        diaInicial,
                        horaInicio ?: 0,
                        minInicio ?: 0,
                        horaFim ?: 0,
                        minFim ?: 0,
                        tipoSelecionado,
                        lembreteAtivo
                    )
                }
            ) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

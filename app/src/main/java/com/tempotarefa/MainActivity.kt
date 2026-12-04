package com.tempotarefa

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.tempotarefa.data.AdMobRewardedManager
import com.tempotarefa.data.AndroidAgendadorLembrete
import com.tempotarefa.data.LembreteReceiver
import com.tempotarefa.data.PrefsTarefaRepository
import com.tempotarefa.domain.TemasPadrao
import com.tempotarefa.ui.IdiomaApp
import com.tempotarefa.ui.TempoTarefaApp
import com.tempotarefa.ui.resolverEhIngles
import com.tempotarefa.ui.theme.TempoTarefaTheme

class MainActivity : ComponentActivity() {
    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        solicitarPermissaoNotificacaoSeNecessario()

        val repository = PrefsTarefaRepository(applicationContext)
        val agendador = AndroidAgendadorLembrete(applicationContext)
        val adMobManager = AdMobRewardedManager(applicationContext).apply { inicializar() }
        repository.listarTodas()
            .filter { it.lembreteAtivo }
            .forEach { agendador.agendar(it) }
        val tarefaInicialId = intent?.getStringExtra(LembreteReceiver.EXTRA_TAREFA_ID)

        setContent {
            val temaSistemaEscuro = isSystemInDarkTheme()
            var temasImportados by remember { mutableStateOf(repository.listarTemasImportados()) }
            val todosTemas = remember(temasImportados) { TemasPadrao.TODOS + temasImportados }

            var temaSelecionadoId by remember {
                val salvo = repository.lerTemaSelecionadoId()
                val inicial = when (salvo) {
                    "padrao_claro" -> TemasPadrao.AZUL_TERRA.id
                    "padrao_escuro" -> TemasPadrao.AZUL_COSMICO.id
                    null -> if (temaSistemaEscuro) TemasPadrao.AZUL_COSMICO.id else TemasPadrao.AZUL_TERRA.id
                    else -> salvo
                }
                mutableStateOf(inicial)
            }
            var mensagemImportacao by remember { mutableStateOf<String?>(null) }
            var idiomaApp by remember {
                mutableStateOf(IdiomaApp.fromCodigo(repository.lerIdiomaCodigo()))
            }
            val ehIngles = resolverEhIngles(idiomaApp)

            val temaAtual = todosTemas.firstOrNull { it.id == temaSelecionadoId }
                ?: if (temaSistemaEscuro) TemasPadrao.AZUL_COSMICO else TemasPadrao.AZUL_TERRA

            val seletorArquivoTema = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri != null) {
                    val texto = runCatching {
                        contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    }.getOrNull()

                    val temaNovo = texto?.let { repository.parsearTemaJson(it) }
                    if (temaNovo != null) {
                        val novaLista = temasImportados + temaNovo
                        temasImportados = novaLista
                        repository.salvarTemasImportados(novaLista)
                        temaSelecionadoId = temaNovo.id
                        repository.salvarTemaSelecionadoId(temaNovo.id)
                        mensagemImportacao = if (ehIngles) {
                            "Theme \"${temaNovo.nome}\" imported and activated!"
                        } else {
                            "Tema \"${temaNovo.nome}\" importado e ativado!"
                        }
                    } else {
                        mensagemImportacao = if (ehIngles) {
                            "Could not read the theme .json file."
                        } else {
                            "Não foi possível ler o arquivo .json do tema."
                        }
                    }
                }
            }

            TempoTarefaTheme(tema = temaAtual) {
                TempoTarefaApp(
                    repository = repository,
                    agendador = agendador,
                    tarefaInicialId = tarefaInicialId,
                    temasDisponiveis = todosTemas,
                    temaAtual = temaAtual,
                    idiomaAtual = idiomaApp,
                    onSelecionarIdioma = { novoIdioma ->
                        idiomaApp = novoIdioma
                        repository.salvarIdiomaCodigo(novoIdioma.codigo)
                    },
                    mensagemTema = mensagemImportacao,
                    onSelecionarTema = { tema ->
                        temaSelecionadoId = tema.id
                        repository.salvarTemaSelecionadoId(tema.id)
                        mensagemImportacao = null
                    },
                    onImportarTemaJson = {
                        seletorArquivoTema.launch(arrayOf("application/json", "text/plain", "*/*"))
                    },
                    onExcluirTemaImportado = { tema ->
                        val novaLista = temasImportados.filterNot { it.id == tema.id }
                        temasImportados = novaLista
                        repository.salvarTemasImportados(novaLista)
                        if (temaSelecionadoId == tema.id) {
                            temaSelecionadoId = TemasPadrao.CLARO.id
                            repository.salvarTemaSelecionadoId(TemasPadrao.CLARO.id)
                        }
                    },
                    onAssistirAnuncioApoio = { onRecompensa, onMensagem ->
                        adMobManager.exibirAnuncio(
                            activity = this@MainActivity,
                            onRecompensa = onRecompensa,
                            onMensagem = onMensagem
                        )
                    }
                )
            }
        }
    }

    private fun solicitarPermissaoNotificacaoSeNecessario() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val jaPermitido = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!jaPermitido) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

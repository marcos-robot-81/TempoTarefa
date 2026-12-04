package com.tempotarefa.data

import android.content.Context
import com.tempotarefa.domain.DiaDaSemana
import com.tempotarefa.domain.EstadoCronometro
import com.tempotarefa.domain.RegistroTempoDia
import com.tempotarefa.domain.SubAtividade
import com.tempotarefa.domain.Tarefa
import com.tempotarefa.domain.TarefaRepository
import com.tempotarefa.domain.TemaCustomizado
import com.tempotarefa.domain.TipoAtividade
import com.tempotarefa.domain.TipoRepeticao
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

class PrefsTarefaRepository(context: Context) : TarefaRepository {
    private val prefs = context.getSharedPreferences("tempo_tarefa_prefs", Context.MODE_PRIVATE)

    override fun listarTodas(): List<Tarefa> {
        val raw = prefs.getString(KEY_TAREFAS, null) ?: return emptyList()
        return runCatching {
            val registrosSalvos = listarRegistrosTempo()
            val array = JSONArray(raw)
            var precisouMigrarData = false
            val lista = buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val idTarefa = obj.getString("id")
                    val diaNome = obj.optString("diaDaSemana", DiaDaSemana.SEGUNDA.name)
                    val dia = DiaDaSemana.entries.firstOrNull { it.name == diaNome } ?: DiaDaSemana.SEGUNDA
                    val dataNoJson = obj.optString("dataIso", "")
                    val dataIsoSalva = if (dataNoJson.isNotBlank()) {
                        dataNoJson
                    } else {
                        precisouMigrarData = true
                        registrosSalvos
                            .filter { it.tarefaId == idTarefa && it.dataIso.isNotBlank() }
                            .maxByOrNull { it.dataIso }
                            ?.dataIso
                            ?: dataIsoMaisRecenteParaDia(dia)
                    }
                    val horaInicio = obj.optInt("hora", 0)
                    val minutoInicio = obj.optInt("minuto", 0)
                    val tipoNome = obj.optString("tipo", TipoAtividade.SIMPLES.name)
                    val tipo = TipoAtividade.entries.firstOrNull { it.name == tipoNome } ?: TipoAtividade.SIMPLES

                    val subsJson = obj.optJSONArray("subAtividades")
                    val subs = buildList {
                        if (subsJson != null) {
                            for (j in 0 until subsJson.length()) {
                                val subObj = subsJson.getJSONObject(j)
                                val subHora = subObj.optInt("hora", horaInicio)
                                val subMin = subObj.optInt("minuto", minutoInicio)
                                add(
                                    SubAtividade(
                                        id = subObj.getString("id"),
                                        titulo = subObj.getString("titulo"),
                                        ehSimples = subObj.optBoolean("ehSimples", false),
                                        hora = subHora,
                                        minuto = subMin,
                                        horaFim = subObj.optInt("horaFim", (subHora + 1).coerceAtMost(23)),
                                        minutoFim = subObj.optInt("minutoFim", subMin),
                                        tempoRegistradoSegundos = subObj.optLong("tempoRegistradoSegundos", 0L),
                                        concluida = subObj.optBoolean("concluida", false)
                                    )
                                )
                            }
                        }
                    }

                    val tipoRepeticaoNome = obj.optString("tipoRepeticao", TipoRepeticao.NENHUMA.name)
                    val tipoRepeticao = TipoRepeticao.entries.firstOrNull { it.name == tipoRepeticaoNome }
                        ?: TipoRepeticao.NENHUMA

                    val diasRepJson = obj.optJSONArray("diasRepeticao")
                    val diasRep = buildSet {
                        if (diasRepJson != null) {
                            for (k in 0 until diasRepJson.length()) {
                                val nome = diasRepJson.optString(k, "")
                                DiaDaSemana.entries.firstOrNull { it.name == nome }?.let { add(it) }
                            }
                        }
                    }

                    val datasConcJson = obj.optJSONArray("datasConcluidas")
                    val datasConc = buildSet {
                        if (datasConcJson != null) {
                            for (k in 0 until datasConcJson.length()) {
                                val d = datasConcJson.optString(k, "")
                                if (d.isNotBlank()) add(d)
                            }
                        }
                    }

                    val datasExclJson = obj.optJSONArray("datasExcluidas")
                    val datasExcl = buildSet {
                        if (datasExclJson != null) {
                            for (k in 0 until datasExclJson.length()) {
                                val d = datasExclJson.optString(k, "")
                                if (d.isNotBlank()) add(d)
                            }
                        }
                    }

                    val repetirAte = obj.optString("repetirAteIso", "").ifBlank { null }

                    add(
                        Tarefa(
                            id = idTarefa,
                            titulo = obj.getString("titulo"),
                            diaDaSemana = dia,
                            dataIso = dataIsoSalva,
                            hora = horaInicio,
                            minuto = minutoInicio,
                            horaFim = obj.optInt("horaFim", (horaInicio + 1).coerceAtMost(23)),
                            minutoFim = obj.optInt("minutoFim", minutoInicio),
                            tipo = tipo,
                            lembreteAtivo = obj.optBoolean("lembreteAtivo", false),
                            tempoRegistradoSegundos = obj.optLong("tempoRegistradoSegundos", 0L),
                            concluida = obj.optBoolean("concluida", false),
                            subAtividades = subs,
                            tipoRepeticao = tipoRepeticao,
                            diasRepeticao = diasRep,
                            datasConcluidas = datasConc,
                            datasExcluidas = datasExcl,
                            repetirAteIso = repetirAte
                        )
                    )
                }
            }
            if (precisouMigrarData) {
                salvarTodas(lista)
            }
            lista
        }.getOrDefault(emptyList())
    }

    override fun salvarTodas(tarefas: List<Tarefa>) {
        val array = JSONArray()
        tarefas.forEach { t ->
            val subsArray = JSONArray()
            t.subAtividades.forEach { s ->
                subsArray.put(
                    JSONObject().apply {
                        put("id", s.id)
                        put("titulo", s.titulo)
                        put("ehSimples", s.ehSimples)
                        put("hora", s.hora)
                        put("minuto", s.minuto)
                        put("horaFim", s.horaFim)
                        put("minutoFim", s.minutoFim)
                        put("tempoRegistradoSegundos", s.tempoRegistradoSegundos)
                        put("concluida", s.concluida)
                    }
                )
            }

            val diasRepArray = JSONArray().apply {
                t.diasRepeticao.forEach { put(it.name) }
            }
            val datasConcArray = JSONArray().apply {
                t.datasConcluidas.forEach { put(it) }
            }
            val datasExclArray = JSONArray().apply {
                t.datasExcluidas.forEach { put(it) }
            }

            val obj = JSONObject().apply {
                put("id", t.id)
                put("titulo", t.titulo)
                put("diaDaSemana", t.diaDaSemana.name)
                put("dataIso", t.dataIso)
                put("hora", t.hora)
                put("minuto", t.minuto)
                put("horaFim", t.horaFim)
                put("minutoFim", t.minutoFim)
                put("tipo", t.tipo.name)
                put("lembreteAtivo", t.lembreteAtivo)
                put("tempoRegistradoSegundos", t.tempoRegistradoSegundos)
                put("concluida", t.concluida)
                put("subAtividades", subsArray)
                put("tipoRepeticao", t.tipoRepeticao.name)
                put("diasRepeticao", diasRepArray)
                put("datasConcluidas", datasConcArray)
                put("datasExcluidas", datasExclArray)
                put("repetirAteIso", t.repetirAteIso ?: "")
            }
            array.put(obj)
        }
        prefs.edit().putString(KEY_TAREFAS, array.toString()).apply()
    }

    override fun lerEstadoCronometro(): EstadoCronometro? {
        val raw = prefs.getString(KEY_ESTADO_CRONOMETRO, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val subId = obj.optString("subAtividadeId", "").ifBlank { null }
            EstadoCronometro(
                tarefaId = obj.optString("tarefaId", ""),
                subAtividadeId = subId,
                rodando = obj.optBoolean("rodando", false),
                segundosAcumulados = obj.optLong("segundosAcumulados", 0L),
                inicioRodandoMs = obj.optLong("inicioRodandoMs", 0L),
                modoTemporizador = obj.optBoolean("modoTemporizador", false),
                duracaoTemporizadorSegundos = obj.optLong("duracaoTemporizadorSegundos", 1800L)
            )
        }.getOrNull()
    }

    override fun salvarEstadoCronometro(estado: EstadoCronometro?) {
        if (estado == null) {
            prefs.edit().remove(KEY_ESTADO_CRONOMETRO).apply()
            return
        }
        val obj = JSONObject().apply {
            put("tarefaId", estado.tarefaId)
            put("subAtividadeId", estado.subAtividadeId ?: "")
            put("rodando", estado.rodando)
            put("segundosAcumulados", estado.segundosAcumulados)
            put("inicioRodandoMs", estado.inicioRodandoMs)
            put("modoTemporizador", estado.modoTemporizador)
            put("duracaoTemporizadorSegundos", estado.duracaoTemporizadorSegundos)
        }
        prefs.edit().putString(KEY_ESTADO_CRONOMETRO, obj.toString()).apply()
    }

    override fun listarRegistrosTempo(): List<RegistroTempoDia> {
        val raw = prefs.getString(KEY_REGISTROS_TEMPO, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val subId = obj.optString("subAtividadeId", "").ifBlank { null }
                    val inicioMin = if (obj.has("inicioMinutoDia") && !obj.isNull("inicioMinutoDia")) {
                        obj.optInt("inicioMinutoDia", -1).takeIf { it in 0..1439 }
                    } else null
                    val fimMin = if (obj.has("fimMinutoDia") && !obj.isNull("fimMinutoDia")) {
                        obj.optInt("fimMinutoDia", -1).takeIf { it in 1..1440 }
                    } else null
                    add(
                        RegistroTempoDia(
                            dataIso = obj.getString("dataIso"),
                            tarefaId = obj.getString("tarefaId"),
                            subAtividadeId = subId,
                            segundos = obj.optLong("segundos", 0L),
                            inicioMinutoDia = inicioMin,
                            fimMinutoDia = fimMin
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    override fun salvarRegistrosTempo(registros: List<RegistroTempoDia>) {
        val array = JSONArray()
        registros.forEach { r ->
            array.put(
                JSONObject().apply {
                    put("dataIso", r.dataIso)
                    put("tarefaId", r.tarefaId)
                    put("subAtividadeId", r.subAtividadeId ?: "")
                    put("segundos", r.segundos)
                    if (r.inicioMinutoDia != null) put("inicioMinutoDia", r.inicioMinutoDia)
                    if (r.fimMinutoDia != null) put("fimMinutoDia", r.fimMinutoDia)
                }
            )
        }
        prefs.edit().putString(KEY_REGISTROS_TEMPO, array.toString()).apply()
    }

    fun lerTemaSelecionadoId(): String? = prefs.getString(KEY_TEMA_SELECIONADO, null)

    fun salvarTemaSelecionadoId(id: String) {
        prefs.edit().putString(KEY_TEMA_SELECIONADO, id).apply()
    }

    fun lerIdiomaCodigo(): String? = prefs.getString(KEY_IDIOMA_APP, null)

    fun salvarIdiomaCodigo(codigo: String) {
        prefs.edit().putString(KEY_IDIOMA_APP, codigo).apply()
    }

    fun listarTemasImportados(): List<TemaCustomizado> {
        val raw = prefs.getString(KEY_TEMAS_IMPORTADOS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        TemaCustomizado(
                            id = obj.getString("id"),
                            nome = obj.getString("nome"),
                            escuro = obj.optBoolean("escuro", true),
                            primaryHex = obj.getString("primary"),
                            secondaryHex = obj.optString("secondary", obj.getString("primary")),
                            backgroundHex = obj.getString("background"),
                            surfaceHex = obj.getString("surface"),
                            onBackgroundHex = obj.getString("onBackground"),
                            onSurfaceHex = obj.optString("onSurface", obj.getString("onBackground")),
                            cornerRadiusDp = obj.optInt("cornerRadiusDp", 12),
                            fonteMonoespacada = obj.optBoolean("fonteMonoespacada", false),
                            importado = true
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun salvarTemasImportados(temas: List<TemaCustomizado>) {
        val array = JSONArray()
        temas.forEach { t ->
            array.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("nome", t.nome)
                    put("escuro", t.escuro)
                    put("primary", t.primaryHex)
                    put("secondary", t.secondaryHex)
                    put("background", t.backgroundHex)
                    put("surface", t.surfaceHex)
                    put("onBackground", t.onBackgroundHex)
                    put("onSurface", t.onSurfaceHex)
                    put("cornerRadiusDp", t.cornerRadiusDp)
                    put("fonteMonoespacada", t.fonteMonoespacada)
                }
            )
        }
        prefs.edit().putString(KEY_TEMAS_IMPORTADOS, array.toString()).apply()
    }

    fun parsearTemaJson(jsonTexto: String): TemaCustomizado? = runCatching {
        val obj = JSONObject(jsonTexto)
        val primary = obj.getString("primary")
        val onBackground = obj.getString("onBackground")
        TemaCustomizado(
            id = "custom_${UUID.randomUUID()}",
            nome = obj.getString("nome").ifBlank { "Tema Importado" },
            escuro = obj.optBoolean("escuro", true),
            primaryHex = primary,
            secondaryHex = obj.optString("secondary", primary),
            backgroundHex = obj.getString("background"),
            surfaceHex = obj.getString("surface"),
            onBackgroundHex = onBackground,
            onSurfaceHex = obj.optString("onSurface", onBackground),
            cornerRadiusDp = obj.optInt("cornerRadiusDp", 12).coerceIn(0, 32),
            fonteMonoespacada = obj.optBoolean("fonteMonoespacada", false),
            importado = true
        )
    }.getOrNull()

    private fun dataIsoMaisRecenteParaDia(diaAlvo: DiaDaSemana): String {
        val cal = Calendar.getInstance()
        val diaHoje = cal.get(Calendar.DAY_OF_WEEK)
        val diasAtras = (diaHoje - diaAlvo.calendarDayOfWeek + 7) % 7
        cal.add(Calendar.DAY_OF_YEAR, -diasAtras)
        val ano = cal.get(Calendar.YEAR)
        val mes = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        val dia = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        return "$ano-$mes-$dia"
    }

    companion object {
        private const val KEY_TAREFAS = "tarefas_json"
        private const val KEY_ESTADO_CRONOMETRO = "estado_cronometro_json"
        private const val KEY_REGISTROS_TEMPO = "registros_tempo_json"
        private const val KEY_TEMA_SELECIONADO = "tema_selecionado_id"
        private const val KEY_TEMAS_IMPORTADOS = "temas_importados_json"
        private const val KEY_IDIOMA_APP = "idioma_app_codigo"
    }
}

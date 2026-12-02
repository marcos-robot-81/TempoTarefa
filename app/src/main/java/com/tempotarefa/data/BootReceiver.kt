package com.tempotarefa.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val repository = PrefsTarefaRepository(context.applicationContext)
        val agendador = AndroidAgendadorLembrete(context.applicationContext)
        repository.listarTodas()
            .filter { it.lembreteAtivo }
            .forEach { agendador.agendar(it) }
    }
}

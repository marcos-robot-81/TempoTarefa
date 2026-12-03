package com.tempotarefa.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.tempotarefa.MainActivity
import com.tempotarefa.R

class LembreteReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val tarefaId = intent.getStringExtra(EXTRA_TAREFA_ID) ?: return
        val titulo = intent.getStringExtra(EXTRA_TAREFA_TITULO) ?: "Hora da sua tarefa"

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val canal = NotificationChannel(
            CHANNEL_ID,
            "Lembretes de Tarefas",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Avisa quando chega o horário planejado de uma tarefa"
        }
        manager.createNotificationChannel(canal)

        val abrirFocoIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TAREFA_ID, tarefaId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            tarefaId.hashCode(),
            abrirFocoIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Hora de focar: $titulo")
            .setContentText("Toque para abrir o Modo Foco e iniciar o cronômetro.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(tarefaId.hashCode(), notification)

        val repository = PrefsTarefaRepository(context.applicationContext)
        val tarefa = repository.listarTodas().firstOrNull { it.id == tarefaId }
        if (tarefa != null && tarefa.lembreteAtivo && (tarefa.ehRecorrente() || tarefa.dataIso.isBlank())) {
            AndroidAgendadorLembrete(context.applicationContext).agendar(tarefa)
        }
    }

    companion object {
        const val CHANNEL_ID = "tempo_tarefa_lembretes"
        const val EXTRA_TAREFA_ID = "extra_tarefa_id"
        const val EXTRA_TAREFA_TITULO = "extra_tarefa_titulo"
    }
}

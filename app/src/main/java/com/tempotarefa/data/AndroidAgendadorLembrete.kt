package com.tempotarefa.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.tempotarefa.domain.AgendadorLembrete
import com.tempotarefa.domain.Tarefa
import java.util.Calendar

class AndroidAgendadorLembrete(private val context: Context) : AgendadorLembrete {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    override fun agendar(tarefa: Tarefa) {
        if (!tarefa.lembreteAtivo) {
            cancelar(tarefa.id)
            return
        }

        val agora = Calendar.getInstance()
        val disparo = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, tarefa.diaDaSemana.calendarDayOfWeek)
            set(Calendar.HOUR_OF_DAY, tarefa.hora)
            set(Calendar.MINUTE, tarefa.minuto)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= agora.timeInMillis) {
                add(Calendar.WEEK_OF_YEAR, 1)
            }
        }

        val intent = Intent(context, LembreteReceiver::class.java).apply {
            putExtra(LembreteReceiver.EXTRA_TAREFA_ID, tarefa.id)
            putExtra(LembreteReceiver.EXTRA_TAREFA_TITULO, tarefa.titulo)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            tarefa.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            disparo.timeInMillis,
            pendingIntent
        )
    }

    override fun cancelar(tarefaId: String) {
        val intent = Intent(context, LembreteReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            tarefaId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }
}

package com.tempotarefa.data

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.tempotarefa.domain.AgendadorLembrete
import com.tempotarefa.domain.DiaDaSemana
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
        val disparo: Calendar = if (tarefa.ehRecorrente()) {
            encontrarProximoDisparoRecorrente(tarefa, agora) ?: run {
                cancelar(tarefa.id)
                return
            }
        } else {
            val partesData = tarefa.dataIso.split("-")
            if (partesData.size == 3) {
                val ano = partesData[0].toIntOrNull()
                val mes = partesData[1].toIntOrNull()
                val dia = partesData[2].toIntOrNull()
                if (ano == null || mes == null || dia == null) {
                    cancelar(tarefa.id)
                    return
                }
                Calendar.getInstance().apply {
                    set(Calendar.YEAR, ano)
                    set(Calendar.MONTH, mes - 1)
                    set(Calendar.DAY_OF_MONTH, dia)
                    set(Calendar.HOUR_OF_DAY, tarefa.hora)
                    set(Calendar.MINUTE, tarefa.minuto)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.also {
                    if (it.timeInMillis <= agora.timeInMillis) {
                        cancelar(tarefa.id)
                        return
                    }
                }
            } else {
                val diaAtual = agora.get(Calendar.DAY_OF_WEEK)
                val diaAlvo = tarefa.diaDaSemana.calendarDayOfWeek
                val diffDias = (diaAlvo - diaAtual + 7) % 7
                Calendar.getInstance().apply {
                    add(Calendar.DAY_OF_YEAR, diffDias)
                    set(Calendar.HOUR_OF_DAY, tarefa.hora)
                    set(Calendar.MINUTE, tarefa.minuto)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    if (timeInMillis <= agora.timeInMillis) {
                        add(Calendar.DAY_OF_YEAR, 7)
                    }
                }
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

        val podeAlarmeExato = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()

        if (podeAlarmeExato) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                disparo.timeInMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                disparo.timeInMillis,
                pendingIntent
            )
        }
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

    private fun encontrarProximoDisparoRecorrente(tarefa: Tarefa, agora: Calendar): Calendar? {
        for (offsetDias in 0..366) {
            val candidato = (agora.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offsetDias)
                set(Calendar.HOUR_OF_DAY, tarefa.hora)
                set(Calendar.MINUTE, tarefa.minuto)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (candidato.timeInMillis <= agora.timeInMillis) continue
            val ano = candidato.get(Calendar.YEAR)
            val mes = (candidato.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
            val dia = candidato.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
            val iso = "$ano-$mes-$dia"
            val diaSem = DiaDaSemana.fromCalendarDayOfWeek(candidato.get(Calendar.DAY_OF_WEEK))
            if (tarefa.ocorreNaData(iso, diaSem)) {
                return candidato
            }
        }
        return null
    }
}

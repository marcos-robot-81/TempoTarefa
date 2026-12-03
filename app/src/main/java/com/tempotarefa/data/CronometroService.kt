package com.tempotarefa.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.tempotarefa.MainActivity
import com.tempotarefa.R

class CronometroService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_PARAR) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val tarefaId = intent?.getStringExtra(EXTRA_TAREFA_ID).orEmpty()
        val titulo = intent?.getStringExtra(EXTRA_TITULO).orEmpty().ifBlank { "Atividade em andamento" }
        val segundosAtuais = intent?.getLongExtra(EXTRA_SEGUNDOS_ATUAIS, 0L) ?: 0L
        val contagemRegressiva = intent?.getBooleanExtra(EXTRA_CONTAGEM_REGRESSIVA, false) ?: false

        garantirCanalNotificacao()

        val abrirIntent = Intent(this, MainActivity::class.java).apply {
            this.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (tarefaId.isNotBlank()) {
                putExtra(LembreteReceiver.EXTRA_TAREFA_ID, tarefaId)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            NOTIFICATION_ID,
            abrirIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val tempoBaseMs = if (contagemRegressiva) {
            System.currentTimeMillis() + (segundosAtuais.coerceAtLeast(0L) * 1000L)
        } else {
            System.currentTimeMillis() - (segundosAtuais.coerceAtLeast(0L) * 1000L)
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(titulo)
            .setContentText(
                if (contagemRegressiva) "Temporizador em contagem regressiva"
                else "Cronômetro em andamento"
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(contagemRegressiva)
            .setWhen(tempoBaseMs)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setContentIntent(pendingIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        return START_STICKY
    }

    private fun garantirCanalNotificacao() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val canal = NotificationChannel(
            CHANNEL_ID,
            "Cronômetro em andamento",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Mantém o cronômetro ativo mesmo com a tela desligada"
            setShowBadge(false)
        }
        manager.createNotificationChannel(canal)
    }

    companion object {
        private const val CHANNEL_ID = "tempo_tarefa_cronometro"
        private const val CHANNEL_FIM_ID = "tempo_tarefa_temporizador_fim"
        private const val NOTIFICATION_ID = 2001
        private const val NOTIFICATION_FIM_ID = 2002
        private const val ACTION_INICIAR = "com.tempotarefa.action.INICIAR_CRONOMETRO"
        private const val ACTION_PARAR = "com.tempotarefa.action.PARAR_CRONOMETRO"
        private const val EXTRA_TAREFA_ID = "extra_tarefa_id"
        private const val EXTRA_TITULO = "extra_titulo"
        private const val EXTRA_SEGUNDOS_ATUAIS = "extra_segundos_atuais"
        private const val EXTRA_CONTAGEM_REGRESSIVA = "extra_contagem_regressiva"

        fun iniciar(
            context: Context,
            tarefaId: String,
            titulo: String,
            segundosAtuais: Long,
            contagemRegressiva: Boolean = false
        ) {
            val intent = Intent(context, CronometroService::class.java).apply {
                action = ACTION_INICIAR
                putExtra(EXTRA_TAREFA_ID, tarefaId)
                putExtra(EXTRA_TITULO, titulo)
                putExtra(EXTRA_SEGUNDOS_ATUAIS, segundosAtuais)
                putExtra(EXTRA_CONTAGEM_REGRESSIVA, contagemRegressiva)
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun notificarFimTemporizador(context: Context, titulo: String) {
            runCatching {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val canal = NotificationChannel(
                    CHANNEL_FIM_ID,
                    "Fim do Temporizador",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Avisa quando a contagem regressiva termina"
                }
                manager.createNotificationChannel(canal)

                val abrirIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    NOTIFICATION_FIM_ID,
                    abrirIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val notification = NotificationCompat.Builder(context, CHANNEL_FIM_ID)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle("Tempo esgotado!")
                    .setContentText("$titulo chegou a 00:00.")
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent)
                    .build()

                manager.notify(NOTIFICATION_FIM_ID, notification)
            }
        }

        fun parar(context: Context) {
            val intent = Intent(context, CronometroService::class.java).apply {
                action = ACTION_PARAR
            }
            runCatching {
                context.stopService(intent)
            }
        }
    }
}

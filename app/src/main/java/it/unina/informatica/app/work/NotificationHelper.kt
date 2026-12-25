package it.unina.informatica.app.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import it.unina.informatica.app.MainActivity
import it.unina.informatica.app.R
import it.unina.informatica.app.UninaApp

object NotificationHelper {
    const val CHANNEL_FILES = "unina_new_files"
    const val CHANNEL_EXAMS = "unina_exams"
    const val CHANNEL_STATUS = "unina_status"
    const val CHANNEL_UPDATES = "unina_app_updates"
    const val CHANNEL_STUDY = "unina_pomodoro"

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(
                    CHANNEL_FILES,
                    "Nuovi materiali didattici",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "Avvisi quando vengono aggiunte nuove slide o appunti ai tuoi corsi fissati."
                },
                NotificationChannel(
                    CHANNEL_EXAMS,
                    "Esami e Calendario DIETI",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Promemoria pre-appello e modifiche al calendario esami DIETI."
                },
                NotificationChannel(
                    CHANNEL_STATUS,
                    "Stato servizi UNINA",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Avvisi quando il sito DIETI torna online dopo un down."
                },
                NotificationChannel(
                    CHANNEL_UPDATES,
                    "Aggiornamenti app",
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = "Avvisi quando è disponibile una nuova versione dell'app."
                },
                NotificationChannel(
                    CHANNEL_STUDY,
                    "Timer Pomodoro",
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "Avvisi con vibrazione al termine di una sessione di studio Pomodoro."
                    enableVibration(true)
                },
            )
        )
    }

    fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        destination: String = "home",
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val intent = Intent(context, MainActivity::class.java).apply {
            action = UninaApp.ACTION_SHORTCUT
            putExtra(UninaApp.EXTRA_DESTINATION, destination)
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_unina)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(notificationId, notif) }
    }
}

package it.unina.informatica.app.work

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import it.unina.informatica.app.BuildConfig
import it.unina.informatica.app.UninaApp
import it.unina.informatica.app.data.repository.ContentHelpers
import it.unina.informatica.app.widget.NextExamGlanceWidget
import it.unina.informatica.app.widget.TodayScheduleGlanceWidget
import kotlinx.coroutines.flow.first

class SyncAndNotifyWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    private suspend fun refreshWidgets() {
        runCatching { NextExamGlanceWidget().updateAll(applicationContext) }
        runCatching { TodayScheduleGlanceWidget().updateAll(applicationContext) }
    }

    override suspend fun doWork(): Result {
        val app = applicationContext as? UninaApp ?: return Result.success()
        val repo = app.container.repository
        val profile = repo.prefs.getProfile()

        runCatching { repo.prefs.pruneNotifiedExamKeys() }

        val diff = runCatching { repo.syncAll(force = false) }.getOrElse {
            // Aggiorna comunque i widget dalla cache locale (es. dopo mezzanotte o offline)
            refreshWidgets()
            return Result.retry()
        }

        if (profile.notificationsEnabled) {
            // 1. Nuovi materiali nei corsi fissati
            if (profile.notifyNewFiles && diff.newFilesInPinnedCourses.isNotEmpty()) {
                val grouped = diff.newFilesInPinnedCourses.groupBy { it.course }
                val summary = grouped.entries.joinToString(" • ") { "${it.key} (+${it.value.size})" }
                NotificationHelper.postNotification(
                    context = applicationContext,
                    channelId = NotificationHelper.CHANNEL_FILES,
                    notificationId = 1001,
                    title = "Nuovi materiali nei tuoi corsi",
                    body = summary,
                    destination = "courses",
                )
            }

            // 2. Aggiornamento calendario DIETI
            if (profile.notifyExamReminders && diff.calendarChanged) {
                NotificationHelper.postNotification(
                    context = applicationContext,
                    channelId = NotificationHelper.CHANNEL_EXAMS,
                    notificationId = 1002,
                    title = "Calendario Esami DIETI aggiornato",
                    body = "Sono state rilevate nuove date o variazioni sul calendario ufficiale. Controlla i tuoi appelli.",
                    destination = "agenda",
                )
            }

            // 3. Promemoria pre-appello (7 giorni e 1 giorno prima per esami salvati)
            if (profile.notifyExamReminders && profile.savedExamIds.isNotEmpty()) {
                val cal = repo.calendarPayloadFlow.first()
                val alreadyNotified = repo.prefs.getNotifiedExamKeys()
                cal.entries
                    .filter { it.id in profile.savedExamIds }
                    .forEach { entry ->
                        entry.dates.forEach { date ->
                            val days = ContentHelpers.daysUntilIsoDate(date.iso) ?: return@forEach
                            val milestone = when (days) {
                                7L -> "7d"
                                1L -> "1d"
                                0L -> "0d"
                                else -> null
                            } ?: return@forEach
                            val key = "${entry.id}:${date.iso}:$milestone"
                            if (key !in alreadyNotified) {
                                val whenText = when (milestone) {
                                    "0d" -> "OGGI (${date.display})"
                                    "1d" -> "Domani (${date.display})"
                                    else -> "Tra 7 giorni (${date.display})"
                                }
                                NotificationHelper.postNotification(
                                    context = applicationContext,
                                    channelId = NotificationHelper.CHANNEL_EXAMS,
                                    notificationId = key.hashCode(),
                                    title = "Promemoria esame: ${entry.course}",
                                    body = ContentHelpers.buildExamReminderNotificationBody(
                                        whenText = whenText,
                                        prof = entry.prof,
                                        channel = entry.channel,
                                    ),
                                    destination = "agenda",
                                )
                                repo.prefs.markExamNotified(key)
                            }
                        }
                    }
            }

            // 4. Ripristino sito DIETI
            if (profile.notifyDietiRecovery && diff.dietiRecovered) {
                NotificationHelper.postNotification(
                    context = applicationContext,
                    channelId = NotificationHelper.CHANNEL_STATUS,
                    notificationId = 1003,
                    title = "Sito DIETI tornato online",
                    body = "informatica.dieti.unina.it è nuovamente raggiungibile.",
                    destination = "status",
                )
            }

            // 5. Nuova versione app disponibile (solo flavor con self-update abilitato, una tantum per versionCode)
            if (BuildConfig.ENABLE_SELF_UPDATE) {
                val appRelease = repo.appReleaseFlow.first()
                val lastNotifiedRelease = repo.prefs.getLastNotifiedReleaseCode()
                if (ContentHelpers.hasNewerRelease(appRelease, BuildConfig.VERSION_CODE) &&
                    appRelease.versionCode > lastNotifiedRelease
                ) {
                    val versionLabel = appRelease.versionName.ifBlank { appRelease.tagName.trimStart('v') }
                    NotificationHelper.postNotification(
                        context = applicationContext,
                        channelId = NotificationHelper.CHANNEL_UPDATES,
                        notificationId = 1004,
                        title = "Aggiornamento disponibile: v$versionLabel",
                        body = "Tocca per leggere le novità e aggiornare.",
                        destination = "home",
                    )
                    repo.prefs.setLastNotifiedReleaseCode(appRelease.versionCode)
                }
            }
        }

        // Aggiorna widget Home
        refreshWidgets()

        return Result.success()
    }

    companion object {
        const val WORK_NAME = "unina_periodic_sync_notify"
    }
}

package org.example.yesilayhareket

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class SportReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : Worker(appContext, workerParams) {

    private val prompts = listOf(
        "Temiz hava ve hareketli bir gun icin harika bir an! Civardaki bisiklet parkurlarindan birini sec ve pedal cevir.",
        "Bagimsiz ve saglikli bir yasam icin gunluk hareket molasi ver. Kisa bir kosu veya tempolu yuruyus seni bekler.",
        "Ekran basinda gecen sureye kisa bir ara ver; acik havada spor yaparak enerjini tazele.",
        "Bugunku rotan hazir mi? Cevrimdisi haritani indir, kaskini tak ve saglikli bir tur icin yola cik."
    )

    override fun doWork(): Result {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        val channelId = "yesilay_spor_daveti"
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "YesilAy Spor ve Bisiklet Davetleri",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager.createNotificationChannel(channel)
        }

        val message = prompts.random()
        val notification = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.drawable.ic_yesilay_logo)
            .setContentTitle("Spor ve Bisiklet Vakti")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        manager.notify(1001, notification)
        return Result.success()
    }

    companion object {
        fun schedule(context: Context, intervalHours: Long = 6L) {
            val request = PeriodicWorkRequestBuilder<SportReminderWorker>(intervalHours, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "yesilay_spor_daveti_work",
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}

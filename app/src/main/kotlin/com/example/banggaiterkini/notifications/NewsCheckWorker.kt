package com.example.banggaiterkini.notifications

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
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.banggaiterkini.BanggaiTerkiniApp
import com.example.banggaiterkini.MainActivity
import com.example.banggaiterkini.R
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class NewsCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? BanggaiTerkiniApp ?: return Result.failure()
        val prefs = app.container.preferencesStore
        if (!prefs.notificationsEnabled.first()) return Result.success()

        return runCatching {
            val latest = app.container.newsRepository.getPosts(page = 1, perPage = 1).articles.firstOrNull()
                ?: return Result.success()

            val lastId = prefs.getLastNotifiedPostId()
            if (lastId == 0L) {
                prefs.setLastNotifiedPostId(latest.id)
                return Result.success()
            }

            if (latest.id > lastId) {
                prefs.setLastNotifiedPostId(latest.id)
                showNotification(
                    articleId = latest.id,
                    title = latest.title,
                    category = latest.categoryNames.firstOrNull() ?: "Berita Terbaru",
                )
            }
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    private fun showNotification(articleId: Long, title: String, category: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        NewsNotificationScheduler.ensureChannel(applicationContext)

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ARTICLE_ID, articleId)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            articleId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(category.uppercase())
            .setContentText(title)
            .setStyle(NotificationCompat.BigTextStyle().bigText(title))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(applicationContext).notify(articleId.toInt(), notification)
    }

    companion object {
        const val CHANNEL_ID = "banggai_terkini_news"
        const val EXTRA_ARTICLE_ID = "extra_article_id"
    }
}

object NewsNotificationScheduler {
    private const val WORK_NAME = "banggai_terkini_news_check"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java)
            val channel = NotificationChannel(
                NewsCheckWorker.CHANNEL_ID,
                "Berita Terbaru",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Pemberitahuan saat berita baru terbit di Banggai Terkini"
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun sync(context: Context, enabled: Boolean) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }
        ensureChannel(context)
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<NewsCheckWorker>(3, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        workManager.enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }
}

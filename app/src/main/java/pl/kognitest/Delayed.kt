package pl.kognitest

import android.Manifest
import android.annotation.SuppressLint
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
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

const val EXTRA_DELAYED_TS = "pl.kognitest.DELAYED_TS"

/** Uruchamiany przez WorkManager po zadanym czasie (działa też po restarcie telefonu). */
class DelayedRecallWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        DelayedRecall.notify(applicationContext, inputData.getLong("ts", 0L), inputData.getInt("idx", 0))
        return Result.success()
    }
}

object DelayedRecall {
    private const val CHANNEL = "delayed_recall"

    private fun notificationId(ts: Long, index: Int) = ts.hashCode() * 31 + index

    /** Planuje powtórkę [index] treningu [ts]; powiadomienie przyjdzie po [delayMs]. */
    fun schedule(context: Context, ts: Long, index: Int, delayMs: Long) {
        val request = OneTimeWorkRequestBuilder<DelayedRecallWorker>()
            .setInitialDelay(delayMs.coerceAtLeast(0L), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf("ts" to ts, "idx" to index))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("delayed-$ts-$index", ExistingWorkPolicy.REPLACE, request)
    }

    fun cancel(context: Context, ts: Long, index: Int) {
        WorkManager.getInstance(context).cancelUniqueWork("delayed-$ts-$index")
        NotificationManagerCompat.from(context).cancel(notificationId(ts, index))
    }

    fun canNotify(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun notify(context: Context, ts: Long, index: Int) {
        if (!canNotify(context)) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL, "Odroczone przypomnienia", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_DELAYED_TS, ts)
        }
        val pending = PendingIntent.getActivity(
            context, notificationId(ts, index), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Czas na powtórkę")
            .setContentText("Ile pamiętasz z treningu? Przypomnij sobie – zajmie to minutę, a utrwali pamięć na dłużej.")
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(notificationId(ts, index), notification)
    }
}

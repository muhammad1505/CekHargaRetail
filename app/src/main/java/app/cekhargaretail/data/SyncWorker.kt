package app.cekhargaretail.data

import android.content.Context
import androidx.annotation.Keep
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import app.cekhargaretail.CekHargaApplication

/**
 * Refreshes stale Open Food Facts metadata while online. It does not pretend to
 * upload local user reports: no public report backend is configured.
 */
@Keep
class SyncWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {
    override suspend fun doWork(): Result {
        val application = applicationContext as? CekHargaApplication
            ?: return Result.failure()
        return try {
            application.container.productRepository.refreshStaleProducts().fold(
                onSuccess = {
                    application.container.settingsRepository.setLastProductSyncAt(
                        System.currentTimeMillis(),
                    )
                    Result.success()
                },
                onFailure = {
                    if (runAttemptCount < 2) Result.retry() else Result.failure()
                },
            )
        } catch (_: Exception) {
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }
}

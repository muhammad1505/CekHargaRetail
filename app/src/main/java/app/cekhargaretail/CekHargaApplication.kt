package app.cekhargaretail

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import app.cekhargaretail.data.SyncWorker
import app.cekhargaretail.di.AppContainer
import java.util.concurrent.TimeUnit

class CekHargaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        scheduleMetadataSync()
    }

    private fun scheduleMetadataSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<SyncWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "metadata-sync",
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }
}

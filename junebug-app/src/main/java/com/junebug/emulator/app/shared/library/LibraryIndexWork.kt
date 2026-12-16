package com.junebug.emulator.app.shared.library

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import com.junebug.emulator.app.mobile.shared.NotificationsManager
import com.junebug.emulator.app.utils.android.createSyncForegroundInfo
import com.junebug.emulator.lib.injection.AndroidWorkerInjection
import com.junebug.emulator.lib.injection.WorkerKey
import com.junebug.emulator.lib.library.JunebugLibrary
import dagger.Binds
import dagger.android.AndroidInjector
import dagger.multibindings.IntoMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

class LibraryIndexWork(context: Context, workerParams: WorkerParameters) :
    CoroutineWorker(context, workerParams) {
    @Inject
    lateinit var junebugLibrary: JunebugLibrary

    override suspend fun doWork(): Result {
        AndroidWorkerInjection.inject(this)

        val notificationsManager = NotificationsManager(applicationContext)

        val foregroundInfo =
            createSyncForegroundInfo(
                NotificationsManager.LIBRARY_INDEXING_NOTIFICATION_ID,
                notificationsManager.libraryIndexingNotification(),
            )

        setForegroundAsync(foregroundInfo)

        val indexingSucceeded =
            withContext(Dispatchers.IO) {
                try {
                    junebugLibrary.indexLibrary()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.e("Library indexing work terminated with an exception:", e)
                    false
                }
            }

        LibraryIndexScheduler.scheduleCoreUpdate(applicationContext)

        return if (indexingSucceeded) Result.success() else Result.retry()
    }

    @dagger.Module(subcomponents = [Subcomponent::class])
    abstract class Module {
        @Binds
        @IntoMap
        @WorkerKey(LibraryIndexWork::class)
        abstract fun bindMyWorkerFactory(builder: Subcomponent.Builder): AndroidInjector.Factory<out ListenableWorker>
    }

    @dagger.Subcomponent
    interface Subcomponent : AndroidInjector<LibraryIndexWork> {
        @dagger.Subcomponent.Builder
        abstract class Builder : AndroidInjector.Builder<LibraryIndexWork>()
    }
}

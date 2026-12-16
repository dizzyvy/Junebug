package com.junebug.emulator.ext.feature.core

import android.content.Context
import android.util.Log
import com.google.android.play.core.ktx.hasTerminalStatus
import com.google.android.play.core.ktx.requestCancelInstall
import com.google.android.play.core.ktx.requestInstall
import com.google.android.play.core.ktx.requestProgressFlow
import com.google.android.play.core.ktx.requestSessionStates
import com.google.android.play.core.ktx.sessionId
import com.google.android.play.core.splitinstall.SplitInstallManager
import com.google.android.play.core.splitinstall.SplitInstallManagerFactory
import com.junebug.emulator.common.coroutines.retry
import com.junebug.emulator.lib.core.CoreUpdater
import com.junebug.emulator.lib.library.CoreID
import com.junebug.emulator.lib.preferences.SharedPreferencesHelper
import com.junebug.emulator.lib.storage.DirectoriesManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.takeWhile
import retrofit2.Retrofit
import kotlin.time.Duration.Companion.seconds

class CoreUpdaterImpl(
    private val directoriesManager: DirectoriesManager,
    retrofit: Retrofit,
) : CoreUpdater {
    private val api = retrofit.create(CoreUpdater.CoreManagerApi::class.java)

    override suspend fun downloadCores(
        context: Context,
        coreIDs: List<CoreID>,
    ) {
        val installManager = SplitInstallManagerFactory.create(context)
        val installSession = installCores(installManager, coreIDs, context)

        try {
            cancelPendingInstalls(installManager, installSession)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log("Error while canceling pending installs: ${e.message}")
        }

        log("downloadCores has terminated")
    }

    private suspend fun installCores(
        installManager: SplitInstallManager,
        coreIDs: List<CoreID>,
        context: Context,
    ): Int? {
        val installSession = requestCoresInstall(installManager, coreIDs)
        if (installSession != null) {
            waitForCompletion(installSession, installManager)
            val missingModules =
                coreIDs
                    .map { computePlayModuleName(it) }
                    .filter { it !in installManager.installedModules }
            if (missingModules.isNotEmpty()) {
                throw IllegalStateException("Core modules were not installed: $missingModules")
            }
        }

        installAssets(context, coreIDs)

        return installSession
    }

    private fun computePlayModuleName(it: CoreID) = "lemuroid_core_${it.coreName}"

    private suspend fun waitForCompletion(
        sessionId: Int,
        installManager: SplitInstallManager,
    ) {
        installManager.requestProgressFlow()
            .filter { it.sessionId() == sessionId }
            .onEach { log("Session status for id $sessionId updated to $it") }
            .takeWhile { !it.hasTerminalStatus }
            .catch { throw it }
            .onCompletion { log("Terminating waitingForCompletion for session: $sessionId") }
            .collect()
    }

    private suspend fun requestCoresInstall(
        installManager: SplitInstallManager,
        coreIDs: List<CoreID>,
    ): Int? {
        val modulesToInstall =
            coreIDs
                .map { computePlayModuleName(it) }
                .filter { it !in installManager.installedModules }

        if (modulesToInstall.isEmpty()) {
            return null
        }

        log("Starting request install for the following modules: $modulesToInstall")

        val result =
            retry(RETRY_ATTEMPTS, RETRY_DELAY) {
                installManager.requestInstall(modulesToInstall)
            }

        return result.getOrThrow()
    }

    private suspend fun installAssets(
        context: Context,
        coreIDs: List<CoreID>,
    ) {
        val sharedPreferences = SharedPreferencesHelper.getSharedPreferences(context.applicationContext)
        coreIDs.asFlow()
            .map { CoreID.getAssetManager(it) }
            .onEach { it.retrieveAssetsIfNeeded(api, directoriesManager, sharedPreferences) }
            .collect()
    }

    private suspend fun cancelPendingInstalls(
        installManager: SplitInstallManager,
        currentSession: Int?,
    ) {
        log("Starting cancelPendingInstalls")

        val pending =
            retry(RETRY_ATTEMPTS, RETRY_DELAY) { installManager.requestSessionStates() }
                .getOrNull() ?: return

        pending
            .asFlow()
            .filter { !it.hasTerminalStatus && it.sessionId != currentSession }
            .onEach { cancelPendingInstall(installManager, it.sessionId) }
            .catch { log("Failed to cancel pending installs: ${it.message}") }
            .collect()

        log("Terminating cancelPendingInstalls")
    }

    private suspend fun cancelPendingInstall(
        installManager: SplitInstallManager,
        sessionId: Int,
    ) {
        try {
            installManager.requestCancelInstall(sessionId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            log("Failed to cancel pending install for session: $sessionId")
        }
        log("Terminated cancel for session: $sessionId")
    }

    private fun log(message: String) {
        if (VERBOSE) {
            Log.i(TAG_LOG, message)
        }
    }

    companion object {
        // Sadly dynamic features need to be tested directly on GooglePlay. Let's leave logging on.
        private const val TAG_LOG = "CoreUpdaterImpl"
        private const val VERBOSE = true
        private const val RETRY_ATTEMPTS = 5
        private val RETRY_DELAY = 2.seconds
    }
}

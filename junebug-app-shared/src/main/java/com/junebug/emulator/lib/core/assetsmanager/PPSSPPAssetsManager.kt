package com.junebug.emulator.lib.core.assetsmanager

import android.content.SharedPreferences
import android.net.Uri
import com.junebug.emulator.lib.core.CoreUpdater
import com.junebug.emulator.lib.library.CoreID
import com.junebug.emulator.lib.storage.DirectoriesManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import retrofit2.Response
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import java.util.zip.ZipInputStream

class PPSSPPAssetsManager : CoreID.AssetsManager {
    override suspend fun clearAssets(directoriesManager: DirectoriesManager) {
        getAssetsDirectory(directoriesManager).deleteRecursively()
    }

    override suspend fun retrieveAssetsIfNeeded(
        coreUpdaterApi: CoreUpdater.CoreManagerApi,
        directoriesManager: DirectoriesManager,
        sharedPreferences: SharedPreferences,
    ) {
        if (!updatedRequested(directoriesManager, sharedPreferences)) {
            return
        }

        val assetsDirectory = getAssetsDirectory(directoriesManager)
        val stagingDirectory = File(assetsDirectory.parentFile, "${assetsDirectory.name}.staging-${UUID.randomUUID()}")
        try {
            val response = coreUpdaterApi.downloadZip(PPSSPP_ASSETS_URL.toString())
            withContext(Dispatchers.IO) {
                extractAssets(response, stagingDirectory)
                currentCoroutineContext().ensureActive()
                replaceAssetsDirectory(stagingDirectory, assetsDirectory)
            }
            if (!sharedPreferences.edit()
                    .putString(PPSSPP_ASSETS_VERSION_KEY, PPSSPP_ASSETS_VERSION)
                    .commit()
            ) {
                Timber.w("Could not persist the PPSSPP assets version")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Failed to update PPSSPP assets")
            throw e
        } finally {
            stagingDirectory.deleteRecursively()
        }
    }

    private fun extractAssets(
        response: Response<ZipInputStream>,
        stagingDirectory: File,
    ) {
        if (!response.isSuccessful) {
            throw IOException("PPSSPP asset download failed with HTTP ${response.code()}")
        }
        if (!stagingDirectory.mkdirs() && !stagingDirectory.isDirectory) {
            throw IOException("Could not create PPSSPP asset staging directory")
        }

        var extractedFiles = 0
        response.body()?.use { zipInputStream ->
            while (true) {
                val entry = zipInputStream.nextEntry ?: break
                val destFile = File(stagingDirectory, entry.name).canonicalFile
                val stagingPath = stagingDirectory.canonicalPath + File.separator
                if (!destFile.path.startsWith(stagingPath)) {
                    throw IOException("PPSSPP asset archive contains an invalid path: ${entry.name}")
                }
                if (entry.isDirectory) {
                    if (!destFile.mkdirs() && !destFile.isDirectory) {
                        throw IOException("Could not create PPSSPP asset directory ${entry.name}")
                    }
                } else {
                    if (!destFile.parentFile.mkdirs() && !destFile.parentFile.isDirectory) {
                        throw IOException("Could not create parent directory for PPSSPP asset ${entry.name}")
                    }
                    FileOutputStream(destFile).use { output -> zipInputStream.copyTo(output) }
                    extractedFiles++
                }
            }
        } ?: throw IOException("PPSSPP asset download response was empty")

        if (extractedFiles == 0) {
            throw IOException("PPSSPP asset archive contained no files")
        }
    }

    private fun replaceAssetsDirectory(
        stagingDirectory: File,
        assetsDirectory: File,
    ) {
        val backupDirectory = File(assetsDirectory.parentFile, "${assetsDirectory.name}.backup-${UUID.randomUUID()}")
        val hadPreviousAssets = assetsDirectory.exists()
        if (hadPreviousAssets && !assetsDirectory.renameTo(backupDirectory)) {
            throw IOException("Could not preserve the existing PPSSPP assets")
        }

        if (!stagingDirectory.renameTo(assetsDirectory)) {
            if (hadPreviousAssets && !backupDirectory.renameTo(assetsDirectory)) {
                Timber.e("Could not restore PPSSPP assets from ${backupDirectory.absolutePath}")
                throw IOException("Could not install or restore PPSSPP assets")
            }
            throw IOException("Could not install the downloaded PPSSPP assets")
        }

        if (hadPreviousAssets && !backupDirectory.deleteRecursively()) {
            Timber.w("Could not remove previous PPSSPP assets at ${backupDirectory.absolutePath}")
        }
    }

    private suspend fun updatedRequested(
        directoriesManager: DirectoriesManager,
        sharedPreferences: SharedPreferences,
    ): Boolean =
        withContext(Dispatchers.IO) {
            val directoryExists = getAssetsDirectory(directoriesManager).exists()

            val currentVersion = sharedPreferences.getString(PPSSPP_ASSETS_VERSION_KEY, "none")
            val hasCurrentVersion = currentVersion == PPSSPP_ASSETS_VERSION

            !directoryExists || !hasCurrentVersion
        }

    private suspend fun getAssetsDirectory(directoriesManager: DirectoriesManager): File {
        return withContext(Dispatchers.IO) {
            File(directoriesManager.getSystemDirectory(), PPSSPP_ASSETS_FOLDER_NAME)
        }
    }

    companion object {
        const val PPSSPP_ASSETS_VERSION = "1.15"

        val PPSSPP_ASSETS_URL: Uri =
            Uri.parse("https://github.com/Swordfish90/LemuroidCores/")
                .buildUpon()
                .appendEncodedPath("raw/$PPSSPP_ASSETS_VERSION/assets/ppsspp.zip")
                .build()

        const val PPSSPP_ASSETS_VERSION_KEY = "ppsspp_assets_version_key"

        const val PPSSPP_ASSETS_FOLDER_NAME = "PPSSPP"
    }
}

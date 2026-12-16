package com.junebug.emulator.lib.library.covers

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import com.junebug.emulator.lib.library.db.entity.Game
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Manages custom cover artwork files stored in the app's private external storage.
 *
 * Images are copied into [getCoversDirectory] with a private filename associated with the
 * game's database id so that:
 *   - The URI never expires (it's a local file we own).
 *   - Cleanup is trivial: delete the file when the game or the custom artwork is removed.
 */
class CustomCoverManager(private val appContext: Context) {
    private val coverMutex = Mutex()

    /** Returns (and creates if necessary) the directory for custom covers. */
    fun getCoversDirectory(): File =
        File(appContext.getExternalFilesDir(null), "custom-covers").apply {
            mkdirs()
        }

    /**
     * Resolves a file extension from the source URI's MIME type.
     * Falls back to "png" if the type can't be determined.
     */
    private fun extensionForUri(sourceUri: Uri): String {
        val mimeType = appContext.contentResolver.getType(sourceUri)
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
        return ext ?: "png"
    }

    /** Build a unique cover file path so a failed replacement leaves the previous cover intact. */
    private fun coverFileForGame(
        gameId: Int,
        extension: String,
    ): File =
        File(getCoversDirectory(), "cover_${gameId}_${UUID.randomUUID()}.$extension")

    /**
     * Copies the image at [sourceUri] into private storage and returns the local
     * file:// URI string that should be persisted in [Game.customCoverUri].
     *
     * Existing covers are retained until the returned URI has been persisted by the caller.
     */
    suspend fun replaceCover(
        gameId: Int,
        sourceUri: Uri,
        persistCoverUri: suspend (String) -> Unit,
    ) = coverMutex.withLock {
        val importedUri = importCover(gameId, sourceUri)
        try {
            persistCoverUri(importedUri)
        } catch (e: CancellationException) {
            // The database write may have committed before cancellation was observed.
            // Keep the new file so the persisted URI cannot become dangling.
            throw e
        } catch (e: Exception) {
            deleteImportedCover(importedUri)
            throw e
        }

        try {
            deleteOtherCovers(gameId, importedUri)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Could not remove previous custom covers for game $gameId")
        }
    }

    /** Clears the persisted URI before removing files, serialized with cover replacement. */
    suspend fun clearCover(
        gameId: Int,
        clearPersistedCoverUri: suspend () -> Unit,
    ) = coverMutex.withLock {
        clearPersistedCoverUri()
        deleteCover(gameId)
    }

    private suspend fun importCover(
        gameId: Int,
        sourceUri: Uri,
    ): String =
        withContext(Dispatchers.IO) {
            val ext = extensionForUri(sourceUri)
            val destFile = coverFileForGame(gameId, ext)
            try {
                appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: throw IllegalStateException("Cannot open input stream for $sourceUri")
                Uri.fromFile(destFile).toString()
            } catch (e: Throwable) {
                destFile.delete()
                throw e
            }
        }

    /** Removes older covers only after [keepUri] has been persisted successfully. */
    fun deleteOtherCovers(
        gameId: Int,
        keepUri: String,
    ) {
        val keepFileName = Uri.parse(keepUri).lastPathSegment
        try {
            deleteCoversForGameId(gameId, keepFileName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.w(e, "Could not remove previous custom covers for game $gameId")
        }
    }

    /** Deletes a newly imported cover if persisting its URI failed. */
    fun deleteImportedCover(uri: String) {
        Uri.parse(uri).path?.let(::File)?.let { file ->
            if (!file.delete() && file.exists()) {
                Timber.w("Could not remove unpersisted custom cover ${file.name}")
            }
        }
    }

    /** Deletes the locally-stored cover for [gameId], regardless of extension. */
    fun deleteCover(gameId: Int) {
        deleteCoversForGameId(gameId)
    }

    /** Batch-deletes covers for a list of games. Called during library cleanup. */
    fun deleteCoversForGames(games: List<Game>) {
        games.forEach { game ->
            if (game.customCoverUri != null) {
                deleteCoversForGameId(game.id)
            }
        }
    }

    /** Deletes matching legacy and uniquely-named cover files except [keepFileName]. */
    private fun deleteCoversForGameId(
        gameId: Int,
        keepFileName: String? = null,
    ) {
        val legacyPrefix = "cover_$gameId."
        val uniquePrefix = "cover_${gameId}_"
        val files = getCoversDirectory().listFiles()
        if (files == null) {
            Timber.w("Could not list custom covers for game $gameId")
            return
        }

        files
            .filter {
                (it.name.startsWith(legacyPrefix) || it.name.startsWith(uniquePrefix)) && it.name != keepFileName
            }.forEach { file ->
                if (!file.delete() && file.exists()) {
                    Timber.w("Could not remove previous custom cover ${file.name}")
                }
            }
    }
}

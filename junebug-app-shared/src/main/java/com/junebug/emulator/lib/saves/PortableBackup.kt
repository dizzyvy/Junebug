package com.junebug.emulator.lib.saves

import com.junebug.emulator.lib.library.CoreID
import com.junebug.emulator.lib.library.db.entity.Game
import com.junebug.emulator.lib.storage.DirectoriesManager
import java.io.Closeable
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** A validated, versioned archive for Junebug save RAM and save-state files. */
class PortableBackup private constructor(private val paths: StoragePaths) {
    @Inject
    constructor(directoriesManager: DirectoriesManager) :
        this(
            StoragePaths(
                directoriesManager.getSavesDirectory(),
                directoriesManager.getStatesDirectory(),
            ),
        )

    internal constructor(savesDirectory: File, statesDirectory: File) :
        this(StoragePaths(savesDirectory, statesDirectory))

    suspend fun export(games: List<Game>, output: OutputStream) = withContext(Dispatchers.IO) {
        val sources = findFiles(games)
        require(sources.size <= MAX_PAYLOAD_ENTRIES) { "Too many save files for one backup" }
        val manifest = mutableListOf<ManifestEntry>()
        var totalCopied = 0L
        ZipOutputStream(BoundedOutputStream(output, MAX_ARCHIVE_BYTES)).use { zip ->
            sources.forEachIndexed { index, source ->
                currentCoroutineContext().ensureActive()
                val path = "data/$index"
                val digest = MessageDigest.getInstance("SHA-256")
                var copied = 0L
                zip.putNextEntry(ZipEntry(path))
                FileInputStream(source.file).use { input ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        copied += count
                        totalCopied += count
                        require(copied <= MAX_FILE_BYTES && totalCopied <= MAX_TOTAL_BYTES) {
                            "Save data is too large to back up"
                        }
                        digest.update(buffer, 0, count)
                        zip.write(buffer, 0, count)
                    }
                }
                zip.closeEntry()
                manifest += source.toManifest(path, copied, digest.digest().toHex())
            }
            val archiveManifest = Manifest(FORMAT_VERSION, "Junebug", manifest)
            val bytes =
                Json.encodeToString(Manifest.serializer(), archiveManifest)
                    .toByteArray(Charsets.UTF_8)
            require(bytes.size <= MAX_MANIFEST_BYTES) { "Backup manifest is too large" }
            zip.putNextEntry(ZipEntry(MANIFEST_PATH))
            zip.write(bytes)
            zip.closeEntry()
        }
    }

    /** Validates every archive member and stages payloads before any live save can be changed. */
    suspend fun inspect(input: InputStream, games: List<Game>): ValidatedBackup = withContext(Dispatchers.IO) {
        val stagingDir = File(paths.statesDirectory, ".junebug-backup-${UUID.randomUUID()}")
        require(stagingDir.mkdirs()) { "Could not create private backup staging directory" }
        try {
            val archiveFile = File(stagingDir, "import.zip")
            input.use { source -> copyInputBounded(source, archiveFile, MAX_ARCHIVE_BYTES) }
            val payloads = linkedMapOf<String, StagedPayload>()
            var manifestBytes: ByteArray? = null
            var totalBytes = 0L
            ZipFile(archiveFile).use { zip ->
                val entries = zip.entries()
                var index = 0
                while (entries.hasMoreElements()) {
                    currentCoroutineContext().ensureActive()
                    val entry = entries.nextElement()
                    require(!entry.isDirectory && safeArchivePath(entry.name)) { "Invalid backup entry path" }
                    require(entry.name != MANIFEST_PATH || manifestBytes == null) { "Duplicate backup manifest" }
                    require(entry.name !in payloads && index < MAX_ENTRIES) { "Duplicate or excessive backup entries" }
                    if (entry.name == MANIFEST_PATH) {
                        manifestBytes = zip.getInputStream(entry).use { it.readBounded(MAX_MANIFEST_BYTES) }
                    } else {
                        val file = File(stagingDir, "payload-$index.tmp")
                        val digest = MessageDigest.getInstance("SHA-256")
                        var size = 0L
                        zip.getInputStream(entry).use { inputStream ->
                            FileOutputStream(file).use { output ->
                                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                                while (true) {
                                    currentCoroutineContext().ensureActive()
                                    val count = inputStream.read(buffer)
                                    if (count < 0) break
                                    size += count
                                    totalBytes += count
                                    require(size <= MAX_FILE_BYTES && totalBytes <= MAX_TOTAL_BYTES) {
                                        "Backup is too large"
                                    }
                                    digest.update(buffer, 0, count)
                                    output.write(buffer, 0, count)
                                }
                                output.fd.sync()
                            }
                        }
                        payloads[entry.name] = StagedPayload(file, size, digest.digest().toHex())
                    }
                    index++
                }
            }

            val bytes = requireNotNull(manifestBytes) { "Backup manifest is missing" }
            val manifest = json.decodeFromString(Manifest.serializer(), bytes.toString(Charsets.UTF_8))
            require(manifest.version == FORMAT_VERSION) { "Unsupported backup version: ${manifest.version}" }
            require(manifest.app == "Junebug") { "This archive was not created by Junebug" }
            require(manifest.files.size <= MAX_PAYLOAD_ENTRIES) { "Too many backup files" }
            require(manifest.files.map { it.path }.toSet().size == manifest.files.size) { "Duplicate manifest path" }
            require(payloads.keys == manifest.files.map { it.path }.toSet()) { "Unexpected or missing archive entries" }

            val gameIndex = games.groupBy { it.systemId to it.fileName }
            val targets = manifest.files.map { item ->
                validateManifestEntry(item)
                val matches = gameIndex[item.systemId to item.fileName].orEmpty()
                require(matches.size == 1) { "Game is missing or ambiguous: ${item.fileName}" }
                val game = matches.single()
                val payload = requireNotNull(payloads[item.path])
                require(payload.size == item.size && payload.sha256 == item.sha256) {
                    "Backup checksum or size mismatch"
                }
                val destination = destination(game, item)
                RestoreTarget(item.identity(), payload.file, destination, item)
            }
            require(targets.map { it.destination.canonicalPath }.toSet().size == targets.size) {
                "Backup maps multiple entries to the same save file"
            }
            requireMetadataPairs(targets)
            ValidatedBackup(stagingDir, targets)
        } catch (error: Throwable) {
            stagingDir.deleteRecursively()
            throw error
        }
    }

    /** Applies only explicitly approved replacements, retaining originals until all writes succeed. */
    suspend fun restore(
        backup: ValidatedBackup,
        replaceExisting: Set<String>,
    ): RestoreResult = withContext(Dispatchers.IO) {
        val targets = backup.targets
        require(replaceExisting.all { selected -> targets.any { it.identity == selected } }) {
            "Unknown restore choice"
        }
        val conflicts = targets.filter { it.destination.exists() }.map { it.identity }.toSet()
        val skipped = conflicts - replaceExisting
        val restoreTargets = targets.filterNot { it.identity in skipped }
        if (restoreTargets.isEmpty()) return@withContext RestoreResult.Success(0, skipped.size)

        val transactionDir = File(backup.stagingDir, "restore-${UUID.randomUUID()}")
        if (!transactionDir.mkdirs()) return@withContext RestoreResult.Failure("Could not stage restore")
        val originals = linkedMapOf<File, File?>()
        val originalHashes = mutableMapOf<File, String>()
        val pending = mutableListOf<Pair<RestoreTarget, File>>()
        val applied = mutableListOf<RestoreTarget>()
        try {
            // Prepare every replacement and every original copy before changing any live save.
            restoreTargets.forEachIndexed { index, target ->
                currentCoroutineContext().ensureActive()
                val parent = target.destination.parentFile
                require(parent != null && parent.mkdirsOrExists()) { "Save location is unavailable" }
                require(target.destination.canonicalFile.parentFile == parent.canonicalFile) {
                    "Unsafe save destination"
                }
                val temp = File(parent, ".${target.destination.name}.junebug-${UUID.randomUUID()}.tmp")
                copyAndSync(target.payload, temp)
                pending += target to temp
                if (target.destination.exists()) {
                    val original = File(transactionDir, "original-$index.tmp")
                    copyAndSync(target.destination, original)
                    originals[target.destination] = original
                    originalHashes[target.destination] = sha256File(original)
                } else {
                    originals[target.destination] = null
                }
            }

            pending.forEach { (target, temp) ->
                currentCoroutineContext().ensureActive()
                if (originals[target.destination] == null && target.destination.exists()) {
                    throw IllegalStateException("A save appeared during restore; no files were replaced")
                }
                val originalHash = originalHashes[target.destination]
                if (originalHash != null && sha256File(target.destination) != originalHash) {
                    throw IllegalStateException("A save changed during restore; no further files were replaced")
                }
                if (!temp.renameTo(target.destination)) {
                    throw IllegalStateException("Could not replace ${target.destination.name}")
                }
                applied += target
            }
            transactionDir.deleteRecursively()
            RestoreResult.Success(restoreTargets.size, skipped.size)
        } catch (error: Throwable) {
            val recovery = mutableListOf<Pair<File, File?>>()
            kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable + Dispatchers.IO) {
                applied.asReversed().forEach { target ->
                    val original = originals[target.destination]
                    if (original == null) {
                        if (target.destination.exists() && !target.destination.delete()) {
                            recovery += target.destination to null
                        }
                    } else {
                        val rollback =
                            File(
                                target.destination.parentFile,
                                ".${target.destination.name}.junebug-rollback-${UUID.randomUUID()}.tmp",
                            )
                        try {
                            copyAndSync(original, rollback)
                            if (target.destination.exists() && !target.destination.delete()) {
                                throw IllegalStateException("Could not remove partial restore")
                            }
                            if (!rollback.renameTo(target.destination)) {
                                throw IllegalStateException("Could not restore original")
                            }
                        } catch (_: Exception) {
                            recovery += target.destination to original
                            rollback.takeIf { it.exists() }?.let { recovery += target.destination to it }
                        }
                    }
                }
            }
            pending.forEach { (_, file) -> file.delete() }
            if (recovery.isNotEmpty()) {
                backup.retainForRecovery = true
                val journal = File(transactionDir, "recovery.txt")
                val journalEntries = mutableListOf<Triple<File, File?, String>>()
                for ((destination, source) in recovery) {
                    val currentHash =
                        if (!destination.exists()) {
                            "MISSING"
                        } else {
                            try {
                                sha256File(destination)
                            } catch (_: Exception) {
                                "UNREADABLE"
                            }
                        }
                    journalEntries += Triple(destination, source, currentHash)
                }
                journal.writeText(
                    journalEntries.joinToString("\n") { (destination, source, currentHash) ->
                        "${encodeJournalField(destination.absolutePath)}\t" +
                            "${source?.let { encodeJournalField(it.absolutePath) } ?: "DELETE"}\t$currentHash"
                    },
                )
                RestoreResult.RecoveryRequired(
                    error.message ?: "Restore failed",
                    recovery.map { it.first.absolutePath }.distinct(),
                    journal.absolutePath,
                )
            } else {
                transactionDir.deleteRecursively()
                if (error is CancellationException) throw error
                RestoreResult.Failure(error.message ?: "Restore failed; original files were restored")
            }
        } finally {
            pending.forEach { (_, file) -> file.takeIf { it.exists() }?.delete() }
        }
    }

    suspend fun pendingRecoveryJournals(): List<String> = withContext(Dispatchers.IO) {
        paths.statesDirectory.listFiles()
            .orEmpty()
            .filter { it.isDirectory && it.name.startsWith(".junebug-backup-") }
            .flatMap { root ->
                root.walkTopDown()
                    .filter { it.isFile && it.name == "recovery.txt" }
                    .map(File::getAbsolutePath)
                    .toList()
            }
    }

    /** Retries a retained rollback journal without changing any unrelated save paths. */
    suspend fun recover(journalPath: String): RecoveryResult = withContext(Dispatchers.IO) {
        try {
            val journal = File(journalPath).canonicalFile
            val statesRoot = paths.statesDirectory.canonicalFile
            val transactionDir = journal.parentFile ?: error("Invalid recovery journal")
            val stagingDir = transactionDir.parentFile ?: error("Invalid recovery journal")
            require(
                journal.name == "recovery.txt" &&
                    transactionDir.name.startsWith("restore-") &&
                    stagingDir.name.startsWith(".junebug-backup-"),
            ) {
                "Invalid recovery location"
            }
            require(stagingDir.parentFile?.canonicalFile == statesRoot) {
                "Recovery journal is outside Junebug storage"
            }
            val entries = journal.readLines().filter { it.isNotBlank() }.map { line ->
                val columns = line.split('\t')
                require(columns.size == 3) { "Invalid recovery journal entry" }
                val destination = File(decodeJournalField(columns[0])).canonicalFile
                val source =
                    columns[1]
                        .takeUnless { it == "DELETE" }
                        ?.let(::decodeJournalField)
                        ?.let(::File)
                        ?.canonicalFile
                val expectedHash = columns[2]
                require(
                    destination.isWithin(paths.savesDirectory.canonicalFile) ||
                        destination.isWithin(statesRoot),
                ) {
                    "Unsafe recovery destination"
                }
                require(source == null || source.isWithin(transactionDir.canonicalFile)) { "Unsafe recovery source" }
                require(expectedHash == "MISSING" || expectedHash.matches(Regex("[0-9a-f]{64}"))) {
                    "Recovery destination changed or could not be read"
                }
                val actualHash = if (destination.exists()) sha256File(destination) else "MISSING"
                require(actualHash == expectedHash) {
                    "A save changed after the interrupted restore; recovery stopped"
                }
                RecoveryEntry(destination, source, expectedHash)
            }
            require(entries.isNotEmpty()) { "Recovery journal is empty" }
            val staged = mutableListOf<Pair<RecoveryEntry, File?>>()
            val currentCopies = mutableMapOf<File, File?>()
            try {
                entries.forEachIndexed { index, entry ->
                    currentCoroutineContext().ensureActive()
                    val parent = entry.destination.parentFile ?: error("Invalid recovery destination")
                    require(parent.mkdirsOrExists()) { "Save location is unavailable" }
                    val currentCopy =
                        if (entry.destination.exists()) {
                            File(transactionDir, "recovery-current-$index.tmp").also {
                                copyAndSync(entry.destination, it)
                            }
                        } else {
                            null
                        }
                    currentCopies[entry.destination] = currentCopy
                    val original =
                        entry.source?.let { source ->
                            require(source.isFile) { "Recovery copy is missing: ${source.name}" }
                            File(parent, ".${entry.destination.name}.junebug-recovery-${UUID.randomUUID()}.tmp").also {
                                try {
                                    copyAndSync(source, it)
                                } catch (error: Throwable) {
                                    it.delete()
                                    throw error
                                }
                            }
                        }
                    staged += entry to original
                }
            } catch (error: Throwable) {
                staged.mapNotNull { it.second }.forEach { it.delete() }
                throw error
            }
            val applied = mutableListOf<RecoveryEntry>()
            try {
                staged.forEach { (entry, original) ->
                    currentCoroutineContext().ensureActive()
                    val actualHash = if (entry.destination.exists()) sha256File(entry.destination) else "MISSING"
                    require(actualHash == entry.expectedHash) {
                        "A save changed during recovery; no further files were replaced"
                    }
                    applied += entry
                    if (entry.destination.exists() && !entry.destination.delete()) {
                        error("Could not replace partially restored file ${entry.destination.name}")
                    }
                    if (original != null && !original.renameTo(entry.destination)) {
                        error("Could not recover original file ${entry.destination.name}")
                    }
                }
            } catch (error: Throwable) {
                var rollbackSucceeded = true
                kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable + Dispatchers.IO) {
                    applied.asReversed().forEach { entry ->
                        val currentCopy = currentCopies[entry.destination]
                        if (currentCopy == null) {
                            if (entry.destination.exists() && !entry.destination.delete()) rollbackSucceeded = false
                        } else {
                            val rollback =
                                File(
                                    entry.destination.parentFile,
                                    ".${entry.destination.name}.junebug-recovery-rollback-${UUID.randomUUID()}.tmp",
                                )
                            try {
                                copyAndSync(currentCopy, rollback)
                                if (entry.destination.exists() && !entry.destination.delete()) {
                                    error("Could not roll back recovery")
                                }
                                if (!rollback.renameTo(entry.destination)) {
                                    error("Could not roll back recovery")
                                }
                            } catch (_: Exception) {
                                rollbackSucceeded = false
                            } finally {
                                rollback.takeIf { it.exists() }?.delete()
                            }
                        }
                    }
                }
                staged.mapNotNull { it.second }.forEach { it.delete() }
                if (error is CancellationException) throw error
                if (!rollbackSucceeded) {
                    return@withContext RecoveryResult.Failure(
                        "Recovery stopped partway. Retained copies remain in $transactionDir",
                    )
                }
                return@withContext RecoveryResult.Failure(
                    error.message ?: "Recovery failed; previous files were restored",
                )
            }
            transactionDir.deleteRecursively()
            stagingDir.deleteRecursively()
            RecoveryResult.Success
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            RecoveryResult.Failure(error.message ?: "Recovery could not be completed")
        }
    }

    private fun findFiles(games: List<Game>): List<Source> {
        require(games.groupBy { it.systemId to it.fileName }.values.none { it.size > 1 }) {
            "Ambiguous game identities"
        }
        val saves = paths.savesDirectory
        val states = paths.statesDirectory
        val sources = buildList {
            games.forEach { game ->
                val saveName = "${game.fileName.substringBeforeLast(".")}.srm"
                File(saves, saveName).takeIf { it.isFile && it.canonicalFile.parentFile == saves.canonicalFile }?.let {
                    add(Source(game, null, "save", saveName, it))
                }
                states.listFiles()?.filter(File::isDirectory)?.forEach { coreDirectory ->
                    val core = coreDirectory.name
                    if (CoreID.values().none { it.coreName == core }) return@forEach
                    val stateNames = stateNames(game.fileName)
                    stateNames.forEach { stateName ->
                        val state = File(coreDirectory, stateName)
                        if (state.isFile && state.canonicalFile.parentFile == coreDirectory.canonicalFile) {
                            add(Source(game, core, "state", stateName, state))
                            File(coreDirectory, "$stateName.metadata")
                                .takeIf { it.isFile && it.canonicalFile.parentFile == coreDirectory.canonicalFile }
                                ?.let {
                                    add(Source(game, core, "metadata", "$stateName.metadata", it))
                                }
                        }
                    }
                }
            }
        }
        require(sources.map { it.file.canonicalPath }.toSet().size == sources.size) {
            "Multiple games map to the same save file"
        }
        return sources
    }

    private fun destination(game: Game, item: ManifestEntry): File {
        val expected = when (item.kind) {
            "save" -> "${game.fileName.substringBeforeLast(".")}.srm"
            "state" -> item.name.takeIf { it in stateNames(game.fileName) }
            "metadata" ->
                item.name.takeIf {
                    it.removeSuffix(".metadata") in stateNames(game.fileName) && it.endsWith(".metadata")
                }
            else -> null
        } ?: throw IllegalArgumentException("Invalid save filename")
        require(item.name == expected) { "Backup filename does not match its game" }
        val base = if (item.kind == "save") paths.savesDirectory else {
            File(paths.statesDirectory, requireNotNull(item.core))
        }
        return File(base, expected)
    }

    private fun validateManifestEntry(item: ManifestEntry) {
        require(item.systemId.isNotBlank() && item.fileName.isNotBlank()) { "Missing game identity" }
        require(
            !item.fileName.contains('/') &&
                !item.fileName.contains('\\') &&
                item.fileName !in setOf(".", ".."),
        ) {
            "Invalid game filename"
        }
        require(!item.name.contains('/') && !item.name.contains('\\') && item.name !in setOf(".", "..")) {
            "Invalid save filename"
        }
        require(item.path.matches(Regex("data/[0-9]+"))) { "Invalid payload path" }
        require(item.size in 0..MAX_FILE_BYTES) { "Invalid save size" }
        require(item.sha256.matches(Regex("[0-9a-f]{64}"))) { "Invalid checksum" }
        require(item.kind in setOf("save", "state", "metadata")) { "Unsupported save type" }
        require(if (item.kind == "save") item.core == null else CoreID.values().any { it.coreName == item.core }) {
            "Invalid core identity"
        }
        require(item.kind != "save" || item.name == "${item.fileName.substringBeforeLast(".")}.srm") {
            "Invalid save filename"
        }
        require(
            item.kind == "save" ||
                item.name in stateNames(item.fileName) ||
                (item.kind == "metadata" &&
                    item.name.removeSuffix(".metadata") in stateNames(item.fileName) &&
                    item.name.endsWith(".metadata")),
        ) {
            "Invalid state filename"
        }
    }

    private fun requireMetadataPairs(targets: List<RestoreTarget>) {
        val states = targets.filter { it.entry.kind == "state" }.map { it.entry.identity() }.toSet()
        targets.filter { it.entry.kind == "metadata" }.forEach { metadata ->
            val stateName = metadata.entry.name.removeSuffix(".metadata")
            val stateIdentity = metadata.entry.copy(kind = "state", name = stateName).identity()
            require(stateIdentity in states) { "State metadata has no matching state" }
        }
    }

    private fun Source.toManifest(path: String, size: Long, sha256: String) =
        ManifestEntry(game.systemId, game.fileName, core, kind, name, size, sha256, path)
    private data class Source(val game: Game, val core: String?, val kind: String, val name: String, val file: File)
    private data class StoragePaths(val savesDirectory: File, val statesDirectory: File)
    private data class StagedPayload(val file: File, val size: Long, val sha256: String)
    private data class RecoveryEntry(val destination: File, val source: File?, val expectedHash: String)
    internal data class RestoreTarget(
        val identity: String,
        val payload: File,
        val destination: File,
        val entry: ManifestEntry,
    )

    class ValidatedBackup internal constructor(
        internal val stagingDir: File,
        internal val targets: List<RestoreTarget>,
    ) : Closeable {
        internal var retainForRecovery = false
        val conflicts: List<String> get() = targets.filter { it.destination.exists() }.map { it.identity }
        override fun close() {
            // Recovery material is intentionally retained when a failed restore needs manual recovery.
            if (retainForRecovery || stagingDir.walkTopDown().any { it.name == "recovery.txt" }) return
            stagingDir.deleteRecursively()
        }
    }

    sealed interface RestoreResult {
        data class Success(val restored: Int, val keptExisting: Int) : RestoreResult
        data class Failure(val message: String) : RestoreResult
        data class RecoveryRequired(
            val message: String,
            val affectedFiles: List<String>,
            val journalPath: String,
        ) : RestoreResult
    }

    sealed interface RecoveryResult {
        data object Success : RecoveryResult
        data class Failure(val message: String) : RecoveryResult
    }

    @Serializable private data class Manifest(val version: Int, val app: String, val files: List<ManifestEntry>)
    @Serializable
    internal data class ManifestEntry(
        val systemId: String,
        val fileName: String,
        val core: String?,
        val kind: String,
        val name: String,
        val size: Long,
        val sha256: String,
        val path: String,
    ) {
        fun identity() = "$systemId:$fileName:${core.orEmpty()}:$kind:$name"
    }

    companion object {
        private const val FORMAT_VERSION = 1
        private const val MANIFEST_PATH = "junebug/manifest.json"
        private const val MAX_ENTRIES = 2049
        private const val MAX_PAYLOAD_ENTRIES = 2048
        private const val MAX_MANIFEST_BYTES = 4L * 1024 * 1024
        private const val MAX_ARCHIVE_BYTES = 2L * 1024 * 1024 * 1024
        private const val MAX_FILE_BYTES = 512L * 1024 * 1024
        private const val MAX_TOTAL_BYTES = 2L * 1024 * 1024 * 1024
        private val json = Json { ignoreUnknownKeys = false }

        private fun stateNames(fileName: String) =
            listOf("$fileName.state", "$fileName.slot1", "$fileName.slot2", "$fileName.slot3", "$fileName.slot4")

        private fun safeArchivePath(path: String) =
            !path.startsWith('/') &&
                !path.contains('\\') &&
                path.split('/').none { it.isEmpty() || it == "." || it == ".." }

        private suspend fun InputStream.readBounded(maxBytes: Long): ByteArray {
            val out = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var total = 0L
            while (true) {
                currentCoroutineContext().ensureActive()
                val count = read(buffer)
                if (count < 0) break
                total += count
                require(total <= maxBytes) { "Backup manifest is too large" }
                out.write(buffer, 0, count)
            }
            return out.toByteArray()
        }

        private suspend fun copyInputBounded(input: InputStream, destination: File, maxBytes: Long) {
            FileOutputStream(destination).use { output ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var total = 0L
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= maxBytes) { "Backup archive is too large" }
                    output.write(buffer, 0, count)
                }
                output.fd.sync()
            }
        }

        private suspend fun copyAndSync(source: File, destination: File) {
            FileInputStream(source).use { input ->
                FileOutputStream(destination).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                    }
                    output.fd.sync()
                }
            }
        }

        private class BoundedOutputStream(
            private val output: OutputStream,
            private val maximumBytes: Long,
        ) : OutputStream() {
            private var written = 0L

            override fun write(value: Int) {
                require(written < maximumBytes) { "Backup archive is too large" }
                output.write(value)
                written++
            }

            override fun write(buffer: ByteArray, offset: Int, length: Int) {
                require(length.toLong() <= maximumBytes - written) { "Backup archive is too large" }
                output.write(buffer, offset, length)
                written += length
            }

            override fun flush() = output.flush()

            override fun close() = output.close()
        }

        private suspend fun sha256File(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { input ->
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            return digest.digest().toHex()
        }

        private fun File.mkdirsOrExists() = isDirectory || mkdirs()
        private fun encodeJournalField(value: String) =
            value
                .replace("%", "%25")
                .replace("\t", "%09")
                .replace("\n", "%0A")
                .replace("\r", "%0D")

        private fun decodeJournalField(value: String) =
            value
                .replace("%09", "\t")
                .replace("%0A", "\n")
                .replace("%0D", "\r")
                .replace("%25", "%")

        private fun File.isWithin(parent: File): Boolean {
            val parentPath = parent.canonicalPath
            val path = canonicalPath
            return path.startsWith("$parentPath${File.separator}")
        }
        private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
    }
}

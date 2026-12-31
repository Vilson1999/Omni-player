package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

sealed class VaultOperationResult {
    data class Success(val item: MediaItemEntity) : VaultOperationResult()
    data object NeedsAllFilesAccess : VaultOperationResult()
    data class Failed(val reason: String) : VaultOperationResult()
}

class MediaRepository(
    private val context: Context,
    private val dao: VortexDao,
) {
    val thumbsDir: File = File(context.filesDir, "thumbnails").apply { mkdirs() }
    private val videoCacheFile: File = File(context.cacheDir, "media_cache_videos.json")
    private val audioCacheFile: File = File(context.cacheDir, "media_cache_audio.json")
    private val isLowRamDevice: Boolean = RamDetector.inspect(context).recommendedLite
    private val vaultDir: File = File(context.filesDir, "vault").apply {
        mkdirs()
        File(this, ".nomedia").apply { if (!exists()) createNewFile() }
    }

    val publicVideos: Flow<List<MediaItemEntity>> = dao.observePublicVideos()
    val publicAudio: Flow<List<MediaItemEntity>> = dao.observePublicAudio()
    val vaultItems: Flow<List<MediaItemEntity>> = dao.observeVaultItems()
    val lastPlayedPublic: Flow<MediaItemEntity?> = dao.observeLastPlayedPublic()
    val playlists: Flow<List<PlaylistEntity>> = dao.observePlaylists()
    val allPlaylistEntries: Flow<List<PlaylistEntryEntity>> = dao.observeAllPlaylistEntries()
    val linkedFolders: Flow<List<LinkedFolderEntity>> = dao.observeLinkedFolders()
    val vaultCount: Flow<Int> = dao.observeVaultCount()
    val vaultBytes: Flow<Long> = dao.observeVaultBytes()

    suspend fun loadCachedVideos(): List<MediaItemEntity> = withContext(Dispatchers.IO) {
        readMediaCache(videoCacheFile)
    }

    suspend fun loadCachedAudio(): List<MediaItemEntity> = withContext(Dispatchers.IO) {
        readMediaCache(audioCacheFile)
    }

    suspend fun saveCachedVideos(items: List<MediaItemEntity>) = withContext(Dispatchers.IO) {
        writeMediaCache(videoCacheFile, items)
    }

    suspend fun saveCachedAudio(items: List<MediaItemEntity>) = withContext(Dispatchers.IO) {
        writeMediaCache(audioCacheFile, items)
    }

    fun observeBookmarks(mediaId: String): Flow<List<BookmarkEntity>> = dao.observeBookmarksForMedia(mediaId)
    fun observePlaylistItems(playlistId: String): Flow<List<MediaItemEntity>> = dao.observePlaylistItems(playlistId)

    suspend fun getMediaById(id: String): MediaItemEntity? = dao.getMediaById(id)

    suspend fun importMediaUri(
        uri: Uri,
        forcedKind: MediaKind? = null,
        folderName: String = "Imported",
    ): MediaItemEntity? = withContext(Dispatchers.IO) {
        tryPersistPermission(uri)
        val existing = dao.getMediaByUri(uri.toString())
        if (existing != null) return@withContext existing

        val (displayName, sizeBytes) = queryDisplayNameAndSize(uri)
        val mime = context.contentResolver.getType(uri).orEmpty()
        val ext = extractExtension(displayName, uri.toString(), mime)
        val kind = forcedKind ?: inferKind(mime, ext)
        val id = UUID.randomUUID().toString()
        val meta = extractMetadata(uri, kind, id)

        val entity = MediaItemEntity(
            id = id,
            title = cleanTitle(displayName),
            uriString = uri.toString(),
            kind = kind.name,
            folderName = folderName,
            mimeType = mime.ifBlank { meta.mimeType },
            containerExt = ext,
            videoCodec = meta.videoCodec,
            audioCodec = meta.audioCodec,
            durationMs = meta.durationMs,
            sizeBytes = sizeBytes,
            width = meta.width,
            height = meta.height,
            artist = meta.artist,
            album = meta.album,
            thumbnailPath = meta.thumbnailPath,
        )
        dao.upsertMedia(entity)
        entity
    }

    suspend fun linkAndScanFolder(treeUri: Uri): Int = withContext(Dispatchers.IO) {
        try {
            val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
            context.contentResolver.takePersistableUriPermission(treeUri, flags)
        } catch (_: SecurityException) {
        }

        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val folderDisplay = docId.substringAfterLast(':').substringAfterLast('/').ifBlank { "Folder" }
        val found = mutableListOf<MediaItemEntity>()
        scanDocumentTree(treeUri, docId, folderDisplay, found, depth = 0)
        if (found.isNotEmpty()) {
            dao.upsertMediaList(found)
        }
        dao.upsertLinkedFolder(
            LinkedFolderEntity(
                treeUri = treeUri.toString(),
                displayName = folderDisplay,
                mediaCount = found.size,
            )
        )
        found.size
    }

    suspend fun rescanLinkedFolders(): Int = withContext(Dispatchers.IO) {
        var total = 0
        linkedFolders.collectFirstOrEmpty().forEach { folder ->
            total += linkAndScanFolder(Uri.parse(folder.treeUri))
        }
        total
    }

    suspend fun removeLinkedFolder(treeUri: String) = dao.deleteLinkedFolder(treeUri)

    suspend fun cleanupMissingFiles(): Int = withContext(Dispatchers.IO) {
        val items = dao.getAllPublicMedia()
        var removed = 0
        items.forEach { item ->
            val exists = runCatching {
                val uri = Uri.parse(item.uriString)
                when (uri.scheme?.lowercase(Locale.US)) {
                    "file" -> uri.path?.let { File(it).exists() } ?: false
                    "content" -> context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
                    else -> false
                }
            }.getOrDefault(false)
            if (!exists) {
                item.thumbnailPath?.let { runCatching { File(it).delete() } }
                dao.deleteMediaById(item.id)
                removed++
            }
        }
        removed
    }

    private fun scanDocumentTree(
        treeUri: Uri,
        parentDocId: String,
        folderName: String,
        out: MutableList<MediaItemEntity>,
        depth: Int,
    ) {
        if (depth > 3 || out.size >= 400) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
        )
        val mediaRows = mutableListOf<Triple<String, String, Pair<String, Long>>>()
        val subtitleByBase = mutableMapOf<String, String>()
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    val childId = cursor.getString(0) ?: continue
                    val name = cursor.getString(1) ?: "Media"
                    val mime = cursor.getString(2).orEmpty()
                    val size = cursor.getLong(3)
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        scanDocumentTree(treeUri, childId, name, out, depth + 1)
                    } else {
                        val ext = extractExtension(name, "", mime)
                        if (ext in SUBTITLE_EXTENSIONS) {
                            val base = name.substringBeforeLast('.').lowercase(Locale.US)
                            val subUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                            subtitleByBase.putIfAbsent(base, subUri.toString())
                        } else if (mime.startsWith("video/") || mime.startsWith("audio/") ||
                            ext in VIDEO_EXTENSIONS || ext in AUDIO_EXTENSIONS
                        ) {
                            mediaRows.add(Triple(childId, name, mime to size))
                        }
                    }
                }
            }
        }
        mediaRows.forEach { (childId, name, metaPair) ->
            if (out.size >= 400) return
            val (mime, size) = metaPair
            val ext = extractExtension(name, "", mime)
            val itemUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
            val kind = inferKind(mime, ext)
            val id = "saf_" + itemUri.toString().hashCode().toUInt().toString(16)
            val thumb = extractQuickThumbnail(itemUri, kind, id)
            val base = name.substringBeforeLast('.').lowercase(Locale.US)
            val matchedSub = if (kind == MediaKind.VIDEO) {
                subtitleByBase[base] ?: subtitleByBase.entries.firstOrNull { it.key.startsWith("$base.") }?.value
            } else null
            out.add(
                MediaItemEntity(
                    id = id,
                    title = cleanTitle(name),
                    uriString = itemUri.toString(),
                    kind = kind.name,
                    folderName = folderName,
                    mimeType = mime,
                    containerExt = ext,
                    sizeBytes = size,
                    thumbnailPath = thumb,
                    subtitleUriString = matchedSub,
                )
            )
        }
    }

    suspend fun importIntoPrivateVault(uri: Uri, forcedKind: MediaKind? = null): VaultOperationResult =
        withContext(Dispatchers.IO) {
            val (displayName, queriedSize) = queryDisplayNameAndSize(uri)
            val mime = context.contentResolver.getType(uri).orEmpty()
            val ext = extractExtension(displayName, uri.toString(), mime).ifBlank { "mp4" }
            val kind = forcedKind ?: inferKind(mime, ext)
            val id = "vault_" + UUID.randomUUID().toString()
            val hasAllFiles = MediaPermissionsHelper.inspect(context).hasAllFilesAccess

            val sourcePath = resolveRealFilePath(uri)
            if (!sourcePath.isNullOrBlank()) {
                val sourceFile = File(sourcePath)
                val parentDir = sourceFile.parentFile
                if (sourceFile.exists() && parentDir != null) {
                    val origName = sourceFile.name.ifBlank { displayName }
                    val origFolder = parentDir.name.ifBlank { "Internal" }
                    val destFile = if (PrivateNameHelper.isPrivateHiddenName(sourceFile.name)) {
                        sourceFile
                    } else {
                        PrivateNameHelper.generateUniqueHiddenFile(parentDir)
                    }

                    val renamed = destFile === sourceFile || runCatching { sourceFile.renameTo(destFile) }.getOrDefault(false)
                    if (renamed) {
                        if (destFile !== sourceFile) {
                            removeOldMediaStoreEntry(uri, sourceFile.absolutePath)
                        }
                        val destUri = Uri.fromFile(destFile)
                        val meta = extractMetadata(destUri, kind, id)
                        val entity = MediaItemEntity(
                            id = id,
                            title = cleanTitle(origName),
                            uriString = destUri.toString(),
                            kind = kind.name,
                            folderName = origFolder,
                            mimeType = mime.ifBlank { meta.mimeType },
                            containerExt = ext,
                            videoCodec = meta.videoCodec,
                            audioCodec = meta.audioCodec,
                            durationMs = meta.durationMs,
                            sizeBytes = destFile.length().takeIf { it > 0L } ?: queriedSize,
                            width = meta.width,
                            height = meta.height,
                            artist = meta.artist,
                            album = meta.album,
                            thumbnailPath = meta.thumbnailPath,
                            isPrivateVault = true,
                            vaultFilePath = destFile.absolutePath,
                            originalFileName = origName,
                            originalFolderName = origFolder,
                        )
                        dao.upsertMedia(entity)
                        return@withContext VaultOperationResult.Success(entity)
                    }
                }
            }

            // Fallback: try in-place SAF rename (never copies or moves the file)
            val safResult = tryRenameDocumentInPlace(
                uri = uri,
                originalName = displayName,
                mime = mime,
                ext = ext,
                kind = kind,
                sizeBytes = queriedSize,
                existingItem = null,
                newId = id,
            )
            if (safResult != null) {
                return@withContext VaultOperationResult.Success(safResult)
            }

            if (!hasAllFiles) {
                VaultOperationResult.NeedsAllFilesAccess
            } else {
                VaultOperationResult.Failed("Could not rename file in place")
            }
        }

    suspend fun moveExistingToPrivateVault(item: MediaItemEntity): VaultOperationResult =
        withContext(Dispatchers.IO) {
            val origUri = Uri.parse(item.uriString)
            val hasAllFiles = MediaPermissionsHelper.inspect(context).hasAllFilesAccess
            val sourcePath = resolveRealFilePath(origUri)

            if (!sourcePath.isNullOrBlank()) {
                val sourceFile = File(sourcePath)
                val parentDir = sourceFile.parentFile
                if (sourceFile.exists() && parentDir != null) {
                    val origName = PrivateNameHelper.buildOriginalFileName(
                        title = item.title,
                        ext = item.containerExt,
                        storedOriginalName = sourceFile.name.takeUnless { PrivateNameHelper.isPrivateHiddenName(it) }
                            ?: item.originalFileName,
                    )
                    val origFolder = item.originalFolderName?.takeIf { it.isNotBlank() }
                        ?: parentDir.name.ifBlank { item.folderName }
                    val destFile = if (PrivateNameHelper.isPrivateHiddenName(sourceFile.name)) {
                        sourceFile
                    } else {
                        PrivateNameHelper.generateUniqueHiddenFile(parentDir)
                    }

                    val renamed = destFile === sourceFile || runCatching { sourceFile.renameTo(destFile) }.getOrDefault(false)
                    if (renamed) {
                        if (destFile !== sourceFile) {
                            removeOldMediaStoreEntry(origUri, sourceFile.absolutePath)
                        }
                        val destUri = Uri.fromFile(destFile)
                        val thumb = item.thumbnailPath?.takeIf { File(it).exists() }
                            ?: extractQuickThumbnail(destUri, item.mediaKind, item.id)
                        val updated = item.copy(
                            title = item.title.ifBlank { cleanTitle(origName) },
                            uriString = destUri.toString(),
                            folderName = origFolder,
                            sizeBytes = destFile.length().takeIf { it > 0L } ?: item.sizeBytes,
                            thumbnailPath = thumb,
                            isPrivateVault = true,
                            vaultFilePath = destFile.absolutePath,
                            originalFileName = origName,
                            originalFolderName = origFolder,
                            lastPlayedAt = 0L,
                        )
                        dao.upsertMedia(updated)
                        return@withContext VaultOperationResult.Success(updated)
                    }
                }
            }

            // Fallback: try in-place SAF rename (never copies or moves the file)
            val fallbackOrigName = PrivateNameHelper.buildOriginalFileName(
                title = item.title,
                ext = item.containerExt,
                storedOriginalName = item.originalFileName,
            )
            val safResult = tryRenameDocumentInPlace(
                uri = origUri,
                originalName = fallbackOrigName,
                mime = item.mimeType,
                ext = item.containerExt,
                kind = item.mediaKind,
                sizeBytes = item.sizeBytes,
                existingItem = item,
                newId = item.id,
            )
            if (safResult != null) {
                return@withContext VaultOperationResult.Success(safResult)
            }

            if (!hasAllFiles) {
                VaultOperationResult.NeedsAllFilesAccess
            } else {
                VaultOperationResult.Failed("Could not rename file in place")
            }
        }

    suspend fun exportVaultItemToUri(item: MediaItemEntity, targetUri: Uri): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val srcFile = item.vaultFilePath?.let { File(it) }?.takeIf { it.exists() }
                if (srcFile != null) {
                    srcFile.inputStream().use { input ->
                        context.contentResolver.openOutputStream(targetUri)?.use { output ->
                            input.copyTo(output, bufferSize = 64 * 1024)
                        }
                    }
                } else {
                    context.contentResolver.openInputStream(Uri.parse(item.uriString))?.use { input ->
                        context.contentResolver.openOutputStream(targetUri)?.use { output ->
                            input.copyTo(output, bufferSize = 64 * 1024)
                        }
                    } ?: return@runCatching false
                }
                true
            }.getOrDefault(false)
        }

    suspend fun restoreVaultItemToPublic(item: MediaItemEntity): VaultOperationResult = withContext(Dispatchers.IO) {
        val targetName = PrivateNameHelper.buildOriginalFileName(
            title = item.title,
            ext = item.containerExt,
            storedOriginalName = item.originalFileName,
        )
        val hasAllFiles = MediaPermissionsHelper.inspect(context).hasAllFilesAccess
        val vaultPath = item.vaultFilePath

        if (!vaultPath.isNullOrBlank()) {
            val hiddenFile = File(vaultPath)
            // Legacy items copied into app-private filesDir/vault/ still restore gracefully
            val isLegacyVaultCopy = runCatching {
                hiddenFile.canonicalPath.startsWith(vaultDir.canonicalPath)
            }.getOrDefault(false)
            if (isLegacyVaultCopy) {
                val restored = item.copy(isPrivateVault = false, folderName = "Restored")
                dao.upsertMedia(restored)
                return@withContext VaultOperationResult.Success(restored)
            }

            if (!hiddenFile.exists()) {
                return@withContext VaultOperationResult.Failed("Hidden file not found on storage")
            }
            val parentDir = hiddenFile.parentFile
                ?: return@withContext VaultOperationResult.Failed("Parent folder unavailable")
            val restoredFile = PrivateNameHelper.resolveUniqueRestoreFile(parentDir, targetName)
            val renamed = runCatching { hiddenFile.renameTo(restoredFile) }.getOrDefault(false)
            if (!renamed) {
                return@withContext if (!hasAllFiles) {
                    VaultOperationResult.NeedsAllFilesAccess
                } else {
                    VaultOperationResult.Failed("Could not restore original filename")
                }
            }
            MediaScannerConnection.scanFile(context, arrayOf(restoredFile.absolutePath), null, null)
            val restored = item.copy(
                uriString = Uri.fromFile(restoredFile).toString(),
                folderName = item.originalFolderName?.takeIf { it.isNotBlank() } ?: parentDir.name.ifBlank { "Restored" },
                isPrivateVault = false,
                vaultFilePath = null,
                originalFileName = null,
                originalFolderName = null,
            )
            dao.upsertMedia(restored)
            return@withContext VaultOperationResult.Success(restored)
        }

        val uri = Uri.parse(item.uriString)
        if (uri.scheme == "content" && runCatching { DocumentsContract.isDocumentUri(context, uri) }.getOrDefault(false)) {
            val renamedUri = runCatching {
                DocumentsContract.renameDocument(context.contentResolver, uri, targetName)
            }.getOrNull()
            if (renamedUri != null) {
                val restored = item.copy(
                    uriString = renamedUri.toString(),
                    folderName = item.originalFolderName?.takeIf { it.isNotBlank() } ?: item.folderName,
                    isPrivateVault = false,
                    vaultFilePath = null,
                    originalFileName = null,
                    originalFolderName = null,
                )
                dao.upsertMedia(restored)
                return@withContext VaultOperationResult.Success(restored)
            }
        }

        if (!hasAllFiles) {
            VaultOperationResult.NeedsAllFilesAccess
        } else {
            VaultOperationResult.Failed("Could not restore original filename")
        }
    }

    suspend fun deleteMedia(item: MediaItemEntity) = withContext(Dispatchers.IO) {
        dao.deleteMediaById(item.id)
        item.thumbnailPath?.let { File(it).delete() }
        if (item.isPrivateVault) {
            if (!item.vaultFilePath.isNullOrBlank()) {
                val file = File(item.vaultFilePath)
                if (file.exists()) {
                    file.delete()
                    MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), null, null)
                }
            } else {
                val uri = Uri.parse(item.uriString)
                if (uri.scheme == "content" && runCatching { DocumentsContract.isDocumentUri(context, uri) }.getOrDefault(false)) {
                    runCatching { DocumentsContract.deleteDocument(context.contentResolver, uri) }
                }
            }
        }
    }

    private fun resolveRealFilePath(uri: Uri): String? {
        if (uri.scheme.equals("file", ignoreCase = true)) {
            return uri.path?.takeIf { it.isNotBlank() }
        }
        if (uri.scheme.equals("content", ignoreCase = true)) {
            PrivateNameHelper.resolvePathFromDocumentUri(uri.toString())?.let { resolved ->
                if (File(resolved).exists()) return resolved
            }
            val queried = runCatching {
                context.contentResolver.query(
                    uri,
                    arrayOf(MediaStore.MediaColumns.DATA),
                    null,
                    null,
                    null,
                )?.use { cursor ->
                    val idx = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
                    if (idx >= 0 && cursor.moveToFirst() && !cursor.isNull(idx)) {
                        cursor.getString(idx)
                    } else null
                }
            }.getOrNull()
            if (!queried.isNullOrBlank() && File(queried).exists()) {
                return queried
            }
        }
        return null
    }

    private fun removeOldMediaStoreEntry(origUri: Uri, oldPath: String) {
        // Safe to remove stale MediaStore row only after sourceFile.renameTo(destFile) succeeded.
        if (origUri.scheme.equals("content", ignoreCase = true) && origUri.authority.equals(MediaStore.AUTHORITY, ignoreCase = true)) {
            runCatching { context.contentResolver.delete(origUri, null, null) }
        }
        MediaScannerConnection.scanFile(context, arrayOf(oldPath), null, null)
    }

    private suspend fun tryRenameDocumentInPlace(
        uri: Uri,
        originalName: String,
        mime: String,
        ext: String,
        kind: MediaKind,
        sizeBytes: Long,
        existingItem: MediaItemEntity?,
        newId: String,
    ): MediaItemEntity? {
        if (!uri.scheme.equals("content", ignoreCase = true)) return null
        if (!runCatching { DocumentsContract.isDocumentUri(context, uri) }.getOrDefault(false)) return null
        val hiddenName = PrivateNameHelper.generateHiddenName()
        val renamedUri = runCatching {
            DocumentsContract.renameDocument(context.contentResolver, uri, hiddenName)
        }.getOrNull() ?: return null

        val (actualName, _) = queryDisplayNameAndSize(renamedUri)
        if (!PrivateNameHelper.isPrivateHiddenName(actualName)) {
            // Provider refused or modified the dot-filename; avoid leaving a mismatched state
            runCatching { DocumentsContract.renameDocument(context.contentResolver, renamedUri, originalName) }
            return null
        }

        val thumb = existingItem?.thumbnailPath?.takeIf { File(it).exists() }
            ?: extractMetadata(renamedUri, kind, newId).thumbnailPath
        val origFolder = existingItem?.originalFolderName?.takeIf { it.isNotBlank() }
            ?: existingItem?.folderName?.takeIf { it.isNotBlank() }
            ?: "Device Storage"

        val entity = existingItem?.copy(
            uriString = renamedUri.toString(),
            folderName = origFolder,
            thumbnailPath = thumb,
            isPrivateVault = true,
            vaultFilePath = null,
            originalFileName = originalName,
            originalFolderName = origFolder,
            lastPlayedAt = 0L,
        ) ?: MediaItemEntity(
            id = newId,
            title = cleanTitle(originalName),
            uriString = renamedUri.toString(),
            kind = kind.name,
            folderName = origFolder,
            mimeType = mime,
            containerExt = ext,
            sizeBytes = sizeBytes,
            thumbnailPath = thumb,
            isPrivateVault = true,
            vaultFilePath = null,
            originalFileName = originalName,
            originalFolderName = origFolder,
        )
        dao.upsertMedia(entity)
        return entity
    }

    suspend fun saveProgress(id: String, positionMs: Long, isPrivate: Boolean) {
        if (isPrivate) {
            dao.updatePlaybackProgress(id, positionMs, 0L)
        } else {
            dao.updatePlaybackProgress(id, positionMs, System.currentTimeMillis())
        }
    }

    suspend fun setFavorite(id: String, favorite: Boolean) = dao.setFavorite(id, favorite)
    suspend fun renameMedia(id: String, newTitle: String) = dao.renameMedia(id, newTitle.trim())
    suspend fun updateSubtitle(id: String, subtitleUri: String?, delayMs: Long) =
        dao.updateSubtitle(id, subtitleUri, delayMs)

    suspend fun clearPublicHistory() = dao.clearPublicHistory()

    suspend fun createPlaylist(name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        dao.upsertPlaylist(PlaylistEntity(id = UUID.randomUUID().toString(), name = trimmed))
    }

    suspend fun deletePlaylist(id: String) {
        dao.clearPlaylistEntries(id)
        dao.deletePlaylist(id)
    }

    suspend fun addToPlaylist(playlistId: String, mediaId: String) {
        dao.insertPlaylistEntry(
            PlaylistEntryEntity(
                playlistId = playlistId,
                mediaId = mediaId,
                sortIndex = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
            )
        )
    }

    suspend fun removeFromPlaylist(playlistId: String, mediaId: String) {
        dao.removePlaylistEntry(playlistId, mediaId)
    }

    suspend fun addBookmark(mediaId: String, positionMs: Long, label: String) {
        dao.upsertBookmark(
            BookmarkEntity(
                id = UUID.randomUUID().toString(),
                mediaId = mediaId,
                positionMs = positionMs,
                label = label.trim().ifBlank { "Marker ${formatDuration(positionMs)}" },
            )
        )
    }

    suspend fun deleteBookmark(id: String) = dao.deleteBookmark(id)

    suspend fun getThumbnailCacheBytes(): Long = withContext(Dispatchers.IO) {
        thumbsDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    suspend fun clearThumbnailCache() = withContext(Dispatchers.IO) {
        thumbsDir.listFiles()?.forEach { it.delete() }
        runCatching { videoCacheFile.delete() }
        runCatching { audioCacheFile.delete() }
    }

    private fun writeMediaCache(file: File, items: List<MediaItemEntity>) {
        runCatching {
            val arr = JSONArray()
            items.forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("title", item.title)
                        put("uriString", item.uriString)
                        put("kind", item.kind)
                        put("folderName", item.folderName)
                        put("mimeType", item.mimeType)
                        put("containerExt", item.containerExt)
                        put("videoCodec", item.videoCodec)
                        put("audioCodec", item.audioCodec)
                        put("durationMs", item.durationMs)
                        put("sizeBytes", item.sizeBytes)
                        put("width", item.width)
                        put("height", item.height)
                        put("artist", item.artist)
                        put("album", item.album)
                        put("thumbnailPath", item.thumbnailPath ?: JSONObject.NULL)
                        put("subtitleUriString", item.subtitleUriString ?: JSONObject.NULL)
                        put("subtitleDelayMs", item.subtitleDelayMs)
                        put("lastPositionMs", item.lastPositionMs)
                        put("lastPlayedAt", item.lastPlayedAt)
                        put("addedAt", item.addedAt)
                        put("isFavorite", item.isFavorite)
                    },
                )
            }
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(arr.toString())
            tmp.renameTo(file)
        }
    }

    private fun readMediaCache(file: File): List<MediaItemEntity> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id")
                    val uri = o.optString("uriString")
                    if (id.isBlank() || uri.isBlank()) continue
                    add(
                        MediaItemEntity(
                            id = id,
                            title = o.optString("title", "Media"),
                            uriString = uri,
                            kind = o.optString("kind", MediaKind.VIDEO.name),
                            folderName = o.optString("folderName", "Internal"),
                            mimeType = o.optString("mimeType", ""),
                            containerExt = o.optString("containerExt", ""),
                            videoCodec = o.optString("videoCodec", ""),
                            audioCodec = o.optString("audioCodec", ""),
                            durationMs = o.optLong("durationMs", 0L),
                            sizeBytes = o.optLong("sizeBytes", 0L),
                            width = o.optInt("width", 0),
                            height = o.optInt("height", 0),
                            artist = o.optString("artist", ""),
                            album = o.optString("album", ""),
                            thumbnailPath = o.optString("thumbnailPath").takeIf { it.isNotBlank() && it != "null" },
                            subtitleUriString = o.optString("subtitleUriString").takeIf { it.isNotBlank() && it != "null" },
                            subtitleDelayMs = o.optLong("subtitleDelayMs", 0L),
                            lastPositionMs = o.optLong("lastPositionMs", 0L),
                            lastPlayedAt = o.optLong("lastPlayedAt", 0L),
                            addedAt = o.optLong("addedAt", 0L),
                            isFavorite = o.optBoolean("isFavorite", false),
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun tryPersistPermission(uri: Uri) {
        if (uri.scheme != "content") return
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION,
            )
        }
    }

    private fun queryDisplayNameAndSize(uri: Uri): Pair<String, Long> {
        if (uri.scheme == "file") {
            val file = File(uri.path.orEmpty())
            return file.name.ifBlank { "Media" } to file.length()
        }
        var name = uri.lastPathSegment?.substringAfterLast('/') ?: "Media"
        var size = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                }
            }
        }
        return name to size
    }

    private data class ExtractedMeta(
        val durationMs: Long = 0L,
        val width: Int = 0,
        val height: Int = 0,
        val mimeType: String = "",
        val videoCodec: String = "",
        val audioCodec: String = "",
        val artist: String = "",
        val album: String = "",
        val thumbnailPath: String? = null,
    )

    private fun extractMetadata(uri: Uri, kind: MediaKind, id: String): ExtractedMeta {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val mime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE).orEmpty()
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty()
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM).orEmpty()

            val thumbFile = File(thumbsDir, "$id.jpg")
            val savedThumb = if (kind == MediaKind.VIDEO) {
                val frame = retriever.getFrameAtTime(duration.coerceAtMost(5_000L) * 500L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                if (frame != null) {
                    saveScaledBitmap(
                        frame,
                        thumbFile,
                        maxWidth = if (isLowRamDevice) 280 else 420,
                        quality = if (isLowRamDevice) 60 else 76,
                    )
                    frame.recycle()
                    thumbFile.absolutePath
                } else null
            } else {
                val art = retriever.embeddedPicture
                if (art != null && art.isNotEmpty()) {
                    FileOutputStream(thumbFile).use { it.write(art) }
                    thumbFile.absolutePath
                } else null
            }

            ExtractedMeta(
                durationMs = duration,
                width = width,
                height = height,
                mimeType = mime,
                artist = artist,
                album = album,
                thumbnailPath = savedThumb,
            )
        } catch (_: Throwable) {
            ExtractedMeta()
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun extractQuickThumbnail(uri: Uri, kind: MediaKind, id: String): String? {
        val thumbFile = File(thumbsDir, "$id.jpg")
        if (thumbFile.exists()) return thumbFile.absolutePath
        if (kind == MediaKind.AUDIO) return null
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val frame = retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            if (frame != null) {
                saveScaledBitmap(
                    frame,
                    thumbFile,
                    maxWidth = if (isLowRamDevice) 260 else 360,
                    quality = if (isLowRamDevice) 58 else 72,
                )
                frame.recycle()
                thumbFile.absolutePath
            } else null
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun saveScaledBitmap(bitmap: Bitmap, dest: File, maxWidth: Int, quality: Int = 78) {
        val scaled = if (bitmap.width > maxWidth) {
            val ratio = maxWidth.toFloat() / bitmap.width.toFloat()
            Bitmap.createScaledBitmap(bitmap, maxWidth, (bitmap.height * ratio).toInt().coerceAtLeast(1), true)
        } else bitmap
        FileOutputStream(dest).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        }
        if (scaled !== bitmap) scaled.recycle()
    }

    private fun inferKind(mime: String, ext: String): MediaKind {
        return when {
            mime.startsWith("audio/") -> MediaKind.AUDIO
            mime.startsWith("video/") -> MediaKind.VIDEO
            ext in VIDEO_EXTENSIONS -> MediaKind.VIDEO
            ext in AUDIO_EXTENSIONS -> MediaKind.AUDIO
            else -> MediaKind.VIDEO
        }
    }

    private fun extractExtension(name: String, uri: String, mime: String): String {
        val fromName = name.substringBefore('?').substringAfterLast('.', "")
        if (fromName.length in 2..5 && fromName.all { it.isLetterOrDigit() }) {
            return fromName.lowercase(Locale.US)
        }
        val fromUri = uri.substringBefore('?').substringAfterLast('.', "")
        if (fromUri.length in 2..5 && fromUri.all { it.isLetterOrDigit() }) {
            return fromUri.lowercase(Locale.US)
        }
        return mime.substringAfter('/', "").substringBefore(';').lowercase(Locale.US)
    }

    private fun cleanTitle(raw: String): String {
        return raw.substringBeforeLast('.').replace('_', ' ').trim().ifBlank { raw }
    }

    private suspend fun <T> Flow<List<T>>.collectFirstOrEmpty(): List<T> {
        var out: List<T> = emptyList()
        runCatching {
            this.collect {
                out = it
                throw AbortCollectException()
            }
        }
        return out
    }

    private class AbortCollectException : RuntimeException()

    companion object {
        val VIDEO_EXTENSIONS = setOf(
            "mp4", "mkv", "avi", "mov", "webm", "flv", "ts", "m2ts", "mts", "wmv", "3gp", "m4v", "mpg", "mpeg", "ogv", "vob"
        )
        val AUDIO_EXTENSIONS = setOf(
            "mp3", "mp2", "mp1", "mpa", "m4a", "m4b", "m4p", "m4r", "aac", "adts", "adif",
            "flac", "alac", "wav", "aiff", "aif", "aifc", "caf", "opus", "ogg", "oga", "spx",
            "weba", "webm", "mka", "wma", "amr", "awb", "3ga", "ac3", "eac3", "ec3", "ac4",
            "dts", "dtshd", "truehd", "thd", "mlp", "iamf", "mha1", "mhm1",
            "ape", "wv", "tta", "tak", "mpc", "dsf", "dff", "ra", "rm", "mid", "midi"
        )
        val SUBTITLE_EXTENSIONS = setOf("srt", "ass", "ssa", "vtt", "ttml", "lrc")
    }
}

package com.example.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

/**
 * Pure filtering rules for media scanning (hidden folders & .nomedia behavior).
 */
object MediaScanPolicy {
    val VIDEO_EXTENSIONS = setOf(
        "mp4", "mkv", "webm", "avi", "mov", "flv", "wmv", "m4v", "3gp", "3g2",
        "ts", "m2ts", "mts", "vob", "ogv", "mpg", "mpeg", "rmvb", "asf", "divx",
    )

    val AUDIO_EXTENSIONS = setOf(
        "mp3", "flac", "m4a", "aac", "wav", "ogg", "opus", "wma", "alac",
        "aiff", "ape", "ac3", "eac3", "dts", "mka", "amr", "mid", "midi",
    )

    fun inferKindFromExtension(ext: String): MediaKind? {
        val clean = ext.lowercase(Locale.US).trimStart('.')
        return when {
            clean in VIDEO_EXTENSIONS -> MediaKind.VIDEO
            clean in AUDIO_EXTENSIONS -> MediaKind.AUDIO
            else -> null
        }
    }

    fun isHiddenName(name: String): Boolean {
        return name.startsWith(".") && name != "." && name != ".."
    }

    fun shouldSkipDirectory(
        dirName: String,
        containsNoMediaFile: Boolean,
        showHidden: Boolean,
        recognizeNoMedia: Boolean,
    ): Boolean {
        if (dirName.equals("data", ignoreCase = true) || dirName.equals("obb", ignoreCase = true)) {
            return false // Checked with full path prefix in scanner
        }
        if (!showHidden && isHiddenName(dirName)) return true
        if (recognizeNoMedia && containsNoMediaFile) return true
        return false
    }

    fun isHiddenPath(path: String): Boolean {
        return path.split('/', '\\').any { segment -> isHiddenName(segment) }
    }
}

data class ScanSummary(
    val videosFound: Int = 0,
    val audioFound: Int = 0,
    val foldersCount: Int = 0,
    val usedAllFilesWalk: Boolean = false,
) {
    val totalFound: Int get() = videosFound + audioFound
}

class DeviceMediaScanner(
    private val context: Context,
    private val dao: VortexDao,
) {
    suspend fun scanAll(
        showHidden: Boolean,
        recognizeNoMedia: Boolean,
    ): ScanSummary = withContext(Dispatchers.IO) {
        val perms = MediaPermissionsHelper.inspect(context)
        if (!perms.hasAnyMediaAccess) {
            return@withContext ScanSummary()
        }

        val existingByUri = dao.getAllPublicMedia().associateBy { it.uriString }.toMutableMap()
        val existingByPath = dao.getAllPublicMedia()
            .filter { it.uriString.startsWith("file://") }
            .associateBy { runCatching { Uri.parse(it.uriString).path.orEmpty() }.getOrDefault("") }
            .filterKeys { it.isNotBlank() }
            .toMutableMap()

        val discovered = LinkedHashMap<String, MediaItemEntity>()
        val discoveredPaths = HashSet<String>()

        // Pass 1: Deep filesystem walk across all storage volumes (captures hidden & .nomedia folders!)
        if (perms.hasAllFilesAccess) {
            val roots = resolveStorageRoots()
            roots.forEach { root ->
                walkDirectory(
                    dir = root,
                    showHidden = showHidden,
                    recognizeNoMedia = recognizeNoMedia,
                    depth = 0,
                    existingByUri = existingByUri,
                    existingByPath = existingByPath,
                    out = discovered,
                    outPaths = discoveredPaths,
                )
            }
        }

        // Pass 2: MediaStore query (fills duration, artist, album, resolution & works without All Files Access)
        if (perms.hasVideoAccess) {
            queryMediaStoreVideos(showHidden, existingByUri, existingByPath, discovered, discoveredPaths)
        }
        if (perms.hasAudioAccess) {
            queryMediaStoreAudio(showHidden, existingByUri, existingByPath, discovered, discoveredPaths)
        }

        if (discovered.isNotEmpty()) {
            dao.upsertMediaList(discovered.values.toList())
        }

        val allValues = discovered.values
        ScanSummary(
            videosFound = allValues.count { it.mediaKind != MediaKind.AUDIO },
            audioFound = allValues.count { it.mediaKind == MediaKind.AUDIO },
            foldersCount = allValues.map { it.folderName }.distinct().size,
            usedAllFilesWalk = perms.hasAllFilesAccess,
        )
    }

    private fun resolveStorageRoots(): List<File> {
        val roots = LinkedHashSet<File>()
        runCatching {
            val primary = Environment.getExternalStorageDirectory()
            if (primary.exists() && primary.canRead()) roots.add(primary.canonicalFile)
        }
        runCatching {
            context.getExternalFilesDirs(null).forEach { appDir ->
                val path = appDir?.absolutePath ?: return@forEach
                val idx = path.indexOf("/Android/")
                if (idx > 0) {
                    val volumeRoot = File(path.substring(0, idx))
                    if (volumeRoot.exists() && volumeRoot.canRead()) {
                        roots.add(volumeRoot.canonicalFile)
                    }
                }
            }
        }
        return roots.toList()
    }

    private fun walkDirectory(
        dir: File,
        showHidden: Boolean,
        recognizeNoMedia: Boolean,
        depth: Int,
        existingByUri: Map<String, MediaItemEntity>,
        existingByPath: Map<String, MediaItemEntity>,
        out: MutableMap<String, MediaItemEntity>,
        outPaths: MutableSet<String>,
    ) {
        if (depth > 8 || !dir.isDirectory || !dir.canRead()) return

        val absPath = dir.absolutePath
        // Skip Android scoped system folders to stay clean and fast
        if (absPath.endsWith("/Android/data") || absPath.endsWith("/Android/obb") ||
            absPath.contains("/Android/data/") || absPath.contains("/Android/obb/")
        ) {
            return
        }

        val children = dir.listFiles() ?: return
        val hasNoMedia = children.any { it.isFile && it.name.equals(".nomedia", ignoreCase = true) }
        if (MediaScanPolicy.shouldSkipDirectory(dir.name, hasNoMedia, showHidden, recognizeNoMedia)) {
            return
        }

        val folderName = dir.name.ifBlank { "Internal Storage" }
        for (child in children) {
            if (child.isDirectory) {
                walkDirectory(child, showHidden, recognizeNoMedia, depth + 1, existingByUri, existingByPath, out, outPaths)
            } else if (child.isFile) {
                if (PrivateNameHelper.isPrivateHiddenName(child.name)) continue
                if (!showHidden && MediaScanPolicy.isHiddenName(child.name)) continue
                val ext = child.extension.lowercase(Locale.US)
                val kind = MediaScanPolicy.inferKindFromExtension(ext) ?: continue
                if (child.length() < 1024L) continue // Skip tiny corrupt/stub files

                val path = child.absolutePath
                val uriStr = Uri.fromFile(child).toString()
                val existing = existingByPath[path] ?: existingByUri[uriStr]
                val entity = existing?.copy(
                    folderName = existing.folderName.ifBlank { folderName },
                    sizeBytes = if (existing.sizeBytes > 0L) existing.sizeBytes else child.length(),
                ) ?: MediaItemEntity(
                    id = UUID.nameUUIDFromBytes("file:$path".toByteArray()).toString(),
                    title = child.nameWithoutExtension.ifBlank { child.name },
                    uriString = uriStr,
                    kind = kind.name,
                    folderName = folderName,
                    mimeType = if (kind == MediaKind.VIDEO) "video/*" else "audio/*",
                    containerExt = ext,
                    sizeBytes = child.length(),
                    addedAt = child.lastModified().takeIf { it > 0L } ?: System.currentTimeMillis(),
                )
                out[uriStr] = entity
                outPaths.add(path)
            }
        }
    }

    private fun queryMediaStoreVideos(
        showHidden: Boolean,
        existingByUri: Map<String, MediaItemEntity>,
        existingByPath: Map<String, MediaItemEntity>,
        out: MutableMap<String, MediaItemEntity>,
        outPaths: MutableSet<String>,
    ) {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.MIME_TYPE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
        )
        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                "${MediaStore.Video.Media.DATE_ADDED} DESC",
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val wCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val hCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val mimeCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val dateCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val dataCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
                val bucketCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)

                while (c.moveToNext()) {
                    val dataPath = c.getString(dataCol).orEmpty()
                    if (dataPath.isNotBlank() && PrivateNameHelper.isPrivateHiddenName(File(dataPath).name)) continue
                    if (!showHidden && dataPath.isNotBlank() && MediaScanPolicy.isHiddenPath(dataPath)) continue

                    val contentUri = ContentUris.withAppendedId(collection, c.getLong(idCol)).toString()
                    val displayName = c.getString(nameCol).orEmpty()
                    val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)
                    val folder = c.getString(bucketCol).orEmpty().ifBlank {
                        dataPath.substringBeforeLast('/').substringAfterLast('/').ifBlank { "Videos" }
                    }
                    val duration = c.getLong(durCol).coerceAtLeast(0L)
                    val size = c.getLong(sizeCol).coerceAtLeast(0L)
                    val width = c.getInt(wCol).coerceAtLeast(0)
                    val height = c.getInt(hCol).coerceAtLeast(0)
                    val mime = c.getString(mimeCol).orEmpty()
                    val addedMs = (c.getLong(dateCol) * 1000L).takeIf { it > 0L } ?: System.currentTimeMillis()

                    // Enrich file-walked entry if same file path was already discovered
                    val matchedKey = if (dataPath.isNotBlank() && dataPath in outPaths) {
                        Uri.fromFile(File(dataPath)).toString()
                    } else null
                    val existing = matchedKey?.let { out[it] } ?: existingByPath[dataPath] ?: existingByUri[contentUri]

                    val finalKey = matchedKey ?: contentUri
                    val entity = (existing ?: MediaItemEntity(
                        id = UUID.nameUUIDFromBytes("msv:$contentUri".toByteArray()).toString(),
                        title = displayName.substringBeforeLast('.').ifBlank { displayName.ifBlank { "Video" } },
                        uriString = finalKey,
                        kind = MediaKind.VIDEO.name,
                        folderName = folder,
                        mimeType = mime,
                        containerExt = ext,
                        durationMs = duration,
                        sizeBytes = size,
                        width = width,
                        height = height,
                        addedAt = addedMs,
                    )).copy(
                        durationMs = if (duration > 0L) duration else existing?.durationMs ?: 0L,
                        sizeBytes = if (size > 0L) size else existing?.sizeBytes ?: 0L,
                        width = if (width > 0) width else existing?.width ?: 0,
                        height = if (height > 0) height else existing?.height ?: 0,
                        mimeType = mime.ifBlank { existing?.mimeType.orEmpty() },
                        containerExt = ext.ifBlank { existing?.containerExt.orEmpty() },
                        folderName = folder,
                        addedAt = addedMs,
                    )
                    out[finalKey] = entity
                }
            }
        }
    }

    private fun queryMediaStoreAudio(
        showHidden: Boolean,
        existingByUri: Map<String, MediaItemEntity>,
        existingByPath: Map<String, MediaItemEntity>,
        out: MutableMap<String, MediaItemEntity>,
        outPaths: MutableSet<String>,
    ) {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.BUCKET_DISPLAY_NAME,
        )
        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DURATION} > 5000",
                null,
                "${MediaStore.Audio.Media.TITLE} ASC",
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val titleCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val mimeCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val dateCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val dataCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val bucketCol = c.getColumnIndexOrThrow(MediaStore.Audio.Media.BUCKET_DISPLAY_NAME)

                while (c.moveToNext()) {
                    val dataPath = c.getString(dataCol).orEmpty()
                    if (dataPath.isNotBlank() && PrivateNameHelper.isPrivateHiddenName(File(dataPath).name)) continue
                    if (!showHidden && dataPath.isNotBlank() && MediaScanPolicy.isHiddenPath(dataPath)) continue

                    val contentUri = ContentUris.withAppendedId(collection, c.getLong(idCol)).toString()
                    val displayName = c.getString(nameCol).orEmpty()
                    val rawTitle = c.getString(titleCol).orEmpty()
                    val artist = c.getString(artistCol).orEmpty().takeUnless { it == "<unknown>" }.orEmpty()
                    val album = c.getString(albumCol).orEmpty().takeUnless { it == "<unknown>" }.orEmpty()
                    val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)
                    val folder = c.getString(bucketCol).orEmpty().ifBlank {
                        dataPath.substringBeforeLast('/').substringAfterLast('/').ifBlank { "Music" }
                    }
                    val duration = c.getLong(durCol).coerceAtLeast(0L)
                    val size = c.getLong(sizeCol).coerceAtLeast(0L)
                    val mime = c.getString(mimeCol).orEmpty()
                    val addedMs = (c.getLong(dateCol) * 1000L).takeIf { it > 0L } ?: System.currentTimeMillis()

                    val matchedKey = if (dataPath.isNotBlank() && dataPath in outPaths) {
                        Uri.fromFile(File(dataPath)).toString()
                    } else null
                    val existing = matchedKey?.let { out[it] } ?: existingByPath[dataPath] ?: existingByUri[contentUri]

                    val finalKey = matchedKey ?: contentUri
                    val entity = (existing ?: MediaItemEntity(
                        id = UUID.nameUUIDFromBytes("msa:$contentUri".toByteArray()).toString(),
                        title = rawTitle.ifBlank { displayName.substringBeforeLast('.').ifBlank { "Audio" } },
                        uriString = finalKey,
                        kind = MediaKind.AUDIO.name,
                        folderName = folder,
                        mimeType = mime,
                        containerExt = ext,
                        durationMs = duration,
                        sizeBytes = size,
                        artist = artist,
                        album = album,
                        addedAt = addedMs,
                    )).copy(
                        durationMs = if (duration > 0L) duration else existing?.durationMs ?: 0L,
                        sizeBytes = if (size > 0L) size else existing?.sizeBytes ?: 0L,
                        artist = artist.ifBlank { existing?.artist.orEmpty() },
                        album = album.ifBlank { existing?.album.orEmpty() },
                        mimeType = mime.ifBlank { existing?.mimeType.orEmpty() },
                        containerExt = ext.ifBlank { existing?.containerExt.orEmpty() },
                        folderName = folder,
                        addedAt = addedMs,
                    )
                    out[finalKey] = entity
                }
            }
        }
    }
}

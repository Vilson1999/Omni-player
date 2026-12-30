package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VortexDao {
    @Query("SELECT * FROM media_items WHERE isPrivateVault = 0 AND kind != 'AUDIO' ORDER BY addedAt DESC")
    fun observePublicVideos(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isPrivateVault = 0 AND kind = 'AUDIO' ORDER BY addedAt DESC")
    fun observePublicAudio(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isPrivateVault = 1 ORDER BY addedAt DESC")
    fun observeVaultItems(): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM media_items WHERE isPrivateVault = 0 AND lastPlayedAt > 0 ORDER BY lastPlayedAt DESC LIMIT 1")
    fun observeLastPlayedPublic(): Flow<MediaItemEntity?>

    @Query("SELECT * FROM media_items WHERE id = :id LIMIT 1")
    suspend fun getMediaById(id: String): MediaItemEntity?

    @Query("SELECT * FROM media_items WHERE uriString = :uri LIMIT 1")
    suspend fun getMediaByUri(uri: String): MediaItemEntity?

    @Query("SELECT * FROM media_items WHERE isPrivateVault = 0")
    suspend fun getAllPublicMedia(): List<MediaItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMedia(item: MediaItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMediaList(items: List<MediaItemEntity>)

    @Update
    suspend fun updateMedia(item: MediaItemEntity)

    @Query("UPDATE media_items SET lastPositionMs = :positionMs, lastPlayedAt = :playedAt WHERE id = :id")
    suspend fun updatePlaybackProgress(id: String, positionMs: Long, playedAt: Long)

    @Query("UPDATE media_items SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE media_items SET title = :title WHERE id = :id")
    suspend fun renameMedia(id: String, title: String)

    @Query("UPDATE media_items SET subtitleUriString = :subtitleUri, subtitleDelayMs = :delayMs WHERE id = :id")
    suspend fun updateSubtitle(id: String, subtitleUri: String?, delayMs: Long)

    @Query("UPDATE media_items SET lastPositionMs = 0, lastPlayedAt = 0 WHERE isPrivateVault = 0")
    suspend fun clearPublicHistory()

    @Query("DELETE FROM media_items WHERE id = :id")
    suspend fun deleteMediaById(id: String)

    @Query("SELECT COUNT(*) FROM media_items WHERE isPrivateVault = 1")
    fun observeVaultCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(sizeBytes), 0) FROM media_items WHERE isPrivateVault = 1")
    fun observeVaultBytes(): Flow<Long>

    // Playlists
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: String)

    @Query("DELETE FROM playlist_entries WHERE playlistId = :playlistId")
    suspend fun clearPlaylistEntries(playlistId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistEntry(entry: PlaylistEntryEntity)

    @Query("DELETE FROM playlist_entries WHERE playlistId = :playlistId AND mediaId = :mediaId")
    suspend fun removePlaylistEntry(playlistId: String, mediaId: String)

    @Query(
        """
        SELECT m.* FROM media_items m
        INNER JOIN playlist_entries p ON m.id = p.mediaId
        WHERE p.playlistId = :playlistId AND m.isPrivateVault = 0
        ORDER BY p.sortIndex ASC
        """
    )
    fun observePlaylistItems(playlistId: String): Flow<List<MediaItemEntity>>

    @Query("SELECT * FROM playlist_entries")
    fun observeAllPlaylistEntries(): Flow<List<PlaylistEntryEntity>>

    // Bookmarks
    @Query("SELECT * FROM bookmarks WHERE mediaId = :mediaId ORDER BY positionMs ASC")
    fun observeBookmarksForMedia(mediaId: String): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: String)

    // Linked SAF Folders
    @Query("SELECT * FROM linked_folders ORDER BY addedAt DESC")
    fun observeLinkedFolders(): Flow<List<LinkedFolderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLinkedFolder(folder: LinkedFolderEntity)

    @Query("DELETE FROM linked_folders WHERE treeUri = :treeUri")
    suspend fun deleteLinkedFolder(treeUri: String)
}

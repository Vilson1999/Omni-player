package com.example

import com.example.data.MediaItemEntity
import com.example.data.MediaListSorter
import com.example.data.MediaSortField
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaListSorterTest {

    private val alpha = MediaItemEntity(
        id = "1",
        title = "Alpha",
        uriString = "file:///a.mp4",
        folderName = "Movies",
        containerExt = "mp4",
        durationMs = 120_000L,
        sizeBytes = 50_000_000L,
        width = 1920,
        height = 1080,
        addedAt = 100L,
        lastPlayedAt = 200L,
        lastPositionMs = 30_000L,
    )
    private val beta = MediaItemEntity(
        id = "2",
        title = "Beta",
        uriString = "file:///b.mkv",
        folderName = "Anime",
        containerExt = "mkv",
        durationMs = 300_000L,
        sizeBytes = 200_000_000L,
        width = 3840,
        height = 2160,
        addedAt = 300L,
        lastPlayedAt = 0L,
    )
    private val gamma = MediaItemEntity(
        id = "3",
        title = "Gamma",
        uriString = "file:///c.avi",
        folderName = "Camera",
        containerExt = "avi",
        durationMs = 60_000L,
        sizeBytes = 10_000_000L,
        width = 1280,
        height = 720,
        addedAt = 200L,
        lastPlayedAt = 500L,
        lastPositionMs = 60_000L,
    )

    private val all = listOf(beta, gamma, alpha)

    @Test
    fun `sort by title ascending and descending`() {
        assertEquals(listOf("1", "2", "3"), MediaListSorter.sort(all, MediaSortField.TITLE, true).map { it.id })
        assertEquals(listOf("3", "2", "1"), MediaListSorter.sort(all, MediaSortField.TITLE, false).map { it.id })
    }

    @Test
    fun `sort by date, length, size, resolution`() {
        assertEquals(listOf("1", "3", "2"), MediaListSorter.sort(all, MediaSortField.DATE, true).map { it.id })
        assertEquals(listOf("2", "1", "3"), MediaListSorter.sort(all, MediaSortField.LENGTH, false).map { it.id })
        assertEquals(listOf("3", "1", "2"), MediaListSorter.sort(all, MediaSortField.SIZE, true).map { it.id })
        assertEquals(listOf("2", "1", "3"), MediaListSorter.sort(all, MediaSortField.RESOLUTION, false).map { it.id })
    }

    @Test
    fun `sort by status puts watching then unplayed then finished`() {
        assertEquals(listOf("1", "2", "3"), MediaListSorter.sort(all, MediaSortField.STATUS, true).map { it.id })
    }

    @Test
    fun `sort by type orders by container extension`() {
        assertEquals(listOf("3", "2", "1"), MediaListSorter.sort(all, MediaSortField.TYPE, true).map { it.id })
    }
}

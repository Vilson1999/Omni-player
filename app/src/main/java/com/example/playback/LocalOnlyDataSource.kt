package com.example.playback

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.AssetDataSource
import androidx.media3.datasource.ContentDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.FileDataSource
import androidx.media3.datasource.RawResourceDataSource
import androidx.media3.datasource.TransferListener
import java.io.IOException

/**
 * Strictly offline Media3 DataSource that allows only on-device URIs
 * (content, file, asset, android.resource) and blocks all network schemes.
 */
@OptIn(UnstableApi::class)
class LocalOnlyDataSource(context: Context) : DataSource {

    private val appContext = context.applicationContext
    private val listeners = mutableListOf<TransferListener>()
    private var activeSource: DataSource? = null

    private fun isLocalScheme(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase() ?: return true
        return scheme == "file" ||
            scheme == "content" ||
            scheme == "asset" ||
            scheme == "android.resource" ||
            scheme == "rawresource"
    }

    private fun selectSource(uri: Uri): DataSource {
        if (!isLocalScheme(uri)) {
            throw IOException("Offline mode: network media (${uri.scheme}) is not supported.")
        }
        val source = when (uri.scheme?.lowercase()) {
            "content" -> ContentDataSource(appContext)
            "asset" -> AssetDataSource(appContext)
            "android.resource", "rawresource" -> RawResourceDataSource(appContext)
            else -> FileDataSource()
        }
        listeners.forEach { source.addTransferListener(it) }
        return source
    }

    override fun addTransferListener(transferListener: TransferListener) {
        listeners.add(transferListener)
        activeSource?.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        val source = selectSource(dataSpec.uri)
        activeSource = source
        return source.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        return activeSource?.read(buffer, offset, length)
            ?: throw IOException("LocalOnlyDataSource is not open.")
    }

    override fun getUri(): Uri? = activeSource?.uri

    override fun close() {
        try {
            activeSource?.close()
        } finally {
            activeSource = null
        }
    }

    class Factory(context: Context) : DataSource.Factory {
        private val appContext = context.applicationContext
        override fun createDataSource(): DataSource = LocalOnlyDataSource(appContext)
    }
}

fun isLocalMediaUri(uriString: String): Boolean {
    val trimmed = uriString.trim()
    if (trimmed.isEmpty()) return false
    val scheme = Uri.parse(trimmed).scheme?.lowercase() ?: return true
    return scheme == "file" ||
        scheme == "content" ||
        scheme == "asset" ||
        scheme == "android.resource" ||
        scheme == "rawresource"
}

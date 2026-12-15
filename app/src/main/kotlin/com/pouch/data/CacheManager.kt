package com.pouch.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The app's cache folder: receipt photos from the camera (cache/receipts) and other temporary files.
 * Groups, receipts and balances are stored elsewhere, so clearing it never deletes user data.
 */
class CacheManager(context: Context) {

    private val cacheDir: File = context.applicationContext.cacheDir

    /** Total size of the cache folder in bytes. */
    suspend fun sizeBytes(): Long = withContext(Dispatchers.IO) {
        cacheDir.walkBottomUp().filter { it.isFile }.sumOf { it.length() }
    }

    /** Deletes everything inside the cache folder (not the folder itself). Returns the bytes freed. */
    suspend fun clear(): Long = withContext(Dispatchers.IO) {
        val before = sizeBytes()
        cacheDir.listFiles()?.forEach { it.deleteRecursively() }
        (before - sizeBytes()).coerceAtLeast(0)
    }
}

/** 0 B, 512 KB, 12.4 MB */
fun Long.formatBytes(): String = when {
    this < 1024 -> "$this B"
    this < 1024 * 1024 -> "${this / 1024} KB"
    else -> String.format(java.util.Locale.US, "%.1f MB", this / (1024.0 * 1024.0))
}

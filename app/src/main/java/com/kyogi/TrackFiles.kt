package com.kyogi

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

class TrackFiles(private val context: Context) {

    private val folder = File(context.filesDir, "tracks").apply { mkdirs() }

    fun pending(id: String) = File(folder, "$id.pending")

    fun final(id: String) = File(folder, id)

    fun importPending(id: String, uri: Uri) {
        context.contentResolver.openInputStream(uri)!!.use { input ->
            pending(id).outputStream().use { input.copyTo(it) }
        }
    }

    fun commit(id: String): Sound.File {
        val target = final(id)
        pending(id).takeIf { it.exists() }?.let {
            target.delete()
            it.renameTo(target)
        }
        return Sound.File(target.path)
    }

    fun discardPending(id: String) {
        pending(id).delete()
    }

    fun delete(id: String) {
        discardPending(id)
        final(id).delete()
    }

    fun durationMinutes(id: String): Int? = runCatching {
        MediaMetadataRetriever().run {
            setDataSource(pending(id).path)
            val ms = extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong()
            release()
            ms?.let { ((it + 59_999) / 60_000).toInt() }
        }
    }.getOrNull()

    fun displayName(uri: Uri): String? = context.contentResolver
        .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { if (it.moveToFirst()) it.getString(0) else null }
}

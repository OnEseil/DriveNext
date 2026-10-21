package dev.bogda.drivenext.data.local

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object UserAvatarStorage {
    suspend fun copyFromUri(context: Context, sourceUri: Uri?): String? =
        withContext(Dispatchers.IO) {
            if (sourceUri == null) return@withContext null
            runCatching {
                val input = context.contentResolver.openInputStream(sourceUri)
                    ?: return@runCatching null
                save(context) { destination ->
                    input.use { source -> source.copyTo(destination) }
                }
            }.getOrNull()
        }

    suspend fun download(context: Context, sourceUri: Uri?): String? =
        withContext(Dispatchers.IO) {
            if (sourceUri?.scheme != "https") return@withContext null
            runCatching {
                val connection = URL(sourceUri.toString()).openConnection() as HttpURLConnection
                connection.connectTimeout = CONNECTION_TIMEOUT_MILLIS
                connection.readTimeout = READ_TIMEOUT_MILLIS
                connection.instanceFollowRedirects = true
                try {
                    connection.inputStream.use { source ->
                        save(context) { destination -> source.copyTo(destination) }
                    }
                } finally {
                    connection.disconnect()
                }
            }.getOrNull()
        }

    private inline fun save(
        context: Context,
        write: (java.io.OutputStream) -> Unit
    ): String {
        val profileDirectory = File(context.filesDir, PROFILE_DIRECTORY).apply { mkdirs() }
        val avatarFile = File(profileDirectory, AVATAR_FILE_NAME)
        avatarFile.outputStream().use(write)
        return avatarFile.absolutePath
    }

    private const val PROFILE_DIRECTORY = "profile"
    private const val AVATAR_FILE_NAME = "avatar_image"
    private const val CONNECTION_TIMEOUT_MILLIS = 5_000
    private const val READ_TIMEOUT_MILLIS = 5_000
}

package net.robertoaiello.spiagge_italia_v2.ui.components

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

object UserPhotoStorage {

    fun createCameraPhoto(
        context: Context,
        prefix: String = "beach",
    ): Pair<File, Uri> {
        val dir = File(context.filesDir, "user_photos").apply { mkdirs() }
        val file = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        return file to uri
    }

    suspend fun copyFromUri(
        context: Context,
        uri: Uri,
        prefix: String = "beach",
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "user_photos").apply { mkdirs() }
            val destFile = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            destFile.absolutePath.takeIf { destFile.exists() && destFile.length() > 0L }
        }.getOrNull()
    }
}

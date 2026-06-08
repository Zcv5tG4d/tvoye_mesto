package com.example.regina_app.util

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Утилита для копирования изображений из временных content:// URI
 * во внутреннее хранилище приложения, чтобы они сохранялись навсегда.
 */
@Singleton
class ImageStorage @Inject constructor(
    @ApplicationContext context: Context
) {
    private val context = context
    private val imagesDir: File
        get() = File(context.filesDir, "images").also { it.mkdirs() }

    /**
     * Копирует изображение из [uri] во внутреннее хранилище.
     * Возвращает абсолютный путь к сохранённому файлу.
     */
    suspend fun saveImage(uri: Uri): String = withContext(Dispatchers.IO) {
        val extension = getExtension(uri)
        val fileName = "${UUID.randomUUID()}.$extension"
        val destFile = File(imagesDir, fileName)

        context.contentResolver.openInputStream(uri)?.use { inputStream ->
            destFile.outputStream().use { outputStream ->
                inputStream.copyTo(outputStream)
            }
        } ?: throw IllegalStateException("Cannot open input stream for URI: $uri")

        destFile.absolutePath
    }

    /**
     * Удаляет локально сохранённый файл изображения по пути [path].
     */
    suspend fun deleteImage(path: String) = withContext(Dispatchers.IO) {
        val file = File(path)
        if (file.exists() && file.absolutePath.startsWith(imagesDir.absolutePath)) {
            file.delete()
        }
    }

    /**
     * Удаляет все локально сохранённые изображения.
     */
    suspend fun clearAllImages() = withContext(Dispatchers.IO) {
        try {
            if (imagesDir.exists()) {
                imagesDir.listFiles()?.forEach { file ->
                    file.delete()
                }
            }
        } catch (_: Exception) {}
    }

    private fun getExtension(uri: Uri): String {
        val mimeType = context.contentResolver.getType(uri)
        return when {
            mimeType?.contains("png") == true -> "png"
            mimeType?.contains("webp") == true -> "webp"
            mimeType?.contains("gif") == true -> "gif"
            else -> "jpg"
        }
    }
}

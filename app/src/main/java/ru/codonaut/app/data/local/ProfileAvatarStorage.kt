package ru.codonaut.app.data.local

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.util.UUID

/** Stores one resized avatar per local profile in app-private storage. */
class ProfileAvatarStorage(private val filesDir: File) {
    fun import(resolver: ContentResolver, uri: Uri, profileId: String): String {
        require(profileId.isNotBlank())
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsStream = resolver.openInputStream(uri)
        checkNotNull(boundsStream) { "Unable to open selected image" }.use { BitmapFactory.decodeStream(it, null, bounds) }
        require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Файл не является изображением" }

        val sampleSize = sampleSize(bounds.outWidth, bounds.outHeight)
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
            ?: error("Не удалось прочитать выбранное изображение")

        val scaled = if (maxOf(bitmap.width, bitmap.height) > MAX_SIDE) {
            val scale = MAX_SIDE.toFloat() / maxOf(bitmap.width, bitmap.height)
            Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1), (bitmap.height * scale).toInt().coerceAtLeast(1), true)
        } else bitmap
        val directory = File(filesDir, DIRECTORY)
        check(directory.exists() || directory.mkdirs()) { "Не удалось создать каталог аватаров" }
        val fileToken = UUID.randomUUID().toString()
        val relativePath = "$DIRECTORY/$profileId-$fileToken.jpg"
        val destination = safeFile(relativePath)
        val temp = File(directory, "$profileId-$fileToken.tmp")
        try {
            temp.outputStream().buffered().use { output ->
                check(scaled.compress(Bitmap.CompressFormat.JPEG, 86, output)) {
                    "Не удалось обработать изображение"
                }
            }
            check(temp.renameTo(destination)) { "Не удалось сохранить обработанное фото" }
        } finally {
            if (scaled !== bitmap) scaled.recycle()
            bitmap.recycle()
            if (temp.exists()) temp.delete()
        }
        return relativePath
    }

    fun delete(relativePath: String?) {
        if (relativePath.isNullOrBlank()) return
        safeFile(relativePath).takeIf { it.isFile }?.delete()
    }

    fun resolve(relativePath: String): File = safeFile(relativePath)

    private fun safeFile(relativePath: String): File {
        val root = filesDir.canonicalFile
        val file = File(root, relativePath).canonicalFile
        require(file.path.startsWith(root.path + File.separator)) { "Некорректный путь аватара" }
        return file
    }

    private fun sampleSize(width: Int, height: Int): Int {
        var sample = 1
        while (maxOf(width / sample, height / sample) > MAX_SIDE * 2) sample *= 2
        return sample
    }

    private companion object {
        const val DIRECTORY = "avatars"
        const val MAX_SIDE = 512
    }
}

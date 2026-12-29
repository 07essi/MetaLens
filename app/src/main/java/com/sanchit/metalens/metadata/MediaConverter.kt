package com.sanchit.metalens.metadata

import android.content.Context
import android.net.Uri
import android.webkit.MimeTypeMap
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class ConvertedMediaResult(
    val file: File,
    val isVideo: Boolean
)

/**
 * Shared converter pipeline for gallery-picked and ACTION_SEND-shared photos and videos.
 */
object MediaConverter {

    fun isVideoUri(context: Context, uri: Uri): Boolean {
        val mime = context.contentResolver.getType(uri)
        if (!mime.isNullOrBlank()) {
            return mime.startsWith("video/")
        }
        val ext = MimeTypeMap.getFileExtensionFromUrl(uri.toString())?.lowercase(Locale.US)
        return ext in setOf("mp4", "mov", "m4v", "3gp", "mkv", "webm")
    }

    fun convertUri(
        context: Context,
        uri: Uri,
        preset: MetaGlassesPreset = MetaExifInjector.selectedPreset
    ): ConvertedMediaResult? {
        val isVideo = isVideoUri(context, uri)
        return if (isVideo) {
            convertVideoUri(context, uri, preset)
        } else {
            val photo = MetaExifInjector.convertGalleryPhotoToMeta(
                context = context,
                inputUri = uri,
                autoCrop = MetaExifInjector.autoCrop3by4,
                preset = preset
            ) ?: return null
            ConvertedMediaResult(file = photo, isVideo = false)
        }
    }

    private fun convertVideoUri(
        context: Context,
        uri: Uri,
        preset: MetaGlassesPreset
    ): ConvertedMediaResult? {
        return try {
            val ext = if (MetaExifInjector.exportVideoAsMov) "mov" else "mp4"
            val tempVideo = File(
                context.cacheDir,
                "${preset.filePrefix}_${System.currentTimeMillis()}.$ext"
            )
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempVideo).use { output ->
                    input.copyTo(output)
                }
            } ?: return null

            VideoMetadataInjector.injectVideoMetadata(
                videoFile = tempVideo,
                preset = preset,
                asQuickTimeBrand = MetaExifInjector.exportVideoAsMov
            )
            MetaExifInjector.saveToMetaViewAlbum(
                context = context,
                file = tempVideo,
                isVideo = true,
                preset = preset
            )
            ConvertedMediaResult(file = tempVideo, isVideo = true)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}

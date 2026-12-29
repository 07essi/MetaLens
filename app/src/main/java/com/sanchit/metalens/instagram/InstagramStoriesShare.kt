package com.sanchit.metalens.instagram

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.sanchit.metalens.metadata.MetaExifInjector
import java.io.File

object InstagramStoriesShare {

    private const val INSTAGRAM_PACKAGE = "com.instagram.android"
    private const val ACTION_INSTAGRAM_STORY = "com.instagram.share.ADD_TO_STORY"

    private const val FACEBOOK_PACKAGE = "com.facebook.katana"
    private const val ACTION_FACEBOOK_STORY = "com.facebook.stories.ADD_TO_STORY"

    fun isInstagramInstalled(context: Context): Boolean = isPackageInstalled(context, INSTAGRAM_PACKAGE)

    fun isFacebookInstalled(context: Context): Boolean = isPackageInstalled(context, FACEBOOK_PACKAGE)

    private fun isPackageInstalled(context: Context, packageName: String): Boolean {
        return try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    private fun resolveMimeType(mediaFile: File, isVideo: Boolean): String {
        return when {
            isVideo && mediaFile.extension.equals("mov", ignoreCase = true) -> "video/quicktime"
            isVideo -> "video/mp4"
            else -> "image/jpeg"
        }
    }

    fun shareMediaToInstagramStory(
        context: Context,
        mediaFile: File,
        isVideo: Boolean = false
    ) {
        val authority = "${context.packageName}.fileprovider"
        val contentUri: Uri = try {
            FileProvider.getUriForFile(context, authority, mediaFile)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error getting media URI: ${e.message}", Toast.LENGTH_SHORT).show()
            return
        }

        val mimeType = resolveMimeType(mediaFile, isVideo)

        if (isInstagramInstalled(context)) {
            val storyIntent = Intent(ACTION_INSTAGRAM_STORY).apply {
                setDataAndType(contentUri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra("top_background_color", "#000000")
                putExtra("bottom_background_color", "#000000")
                if (MetaExifInjector.metaAppId.isNotBlank()) {
                    putExtra("source_application", MetaExifInjector.metaAppId)
                }
                setPackage(INSTAGRAM_PACKAGE)
            }

            context.grantUriPermission(
                INSTAGRAM_PACKAGE,
                contentUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )

            try {
                context.startActivity(storyIntent)
            } catch (e: Exception) {
                e.printStackTrace()
                fallbackGeneralShare(context, contentUri, mimeType)
            }
        } else {
            Toast.makeText(
                context,
                "Instagram not installed. Opening share sheet...",
                Toast.LENGTH_SHORT
            ).show()
            fallbackGeneralShare(context, contentUri, mimeType)
        }
    }

    fun shareMediaToFacebookStory(
        context: Context,
        mediaFile: File,
        isVideo: Boolean = false
    ) {
        val authority = "${context.packageName}.fileprovider"
        val contentUri: Uri = try {
            FileProvider.getUriForFile(context, authority, mediaFile)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(context, "Error getting media URI: ${e.message}", Toast.LENGTH_SHORT).show()
            return
        }

        val mimeType = resolveMimeType(mediaFile, isVideo)

        if (isFacebookInstalled(context)) {
            val storyIntent = Intent(ACTION_FACEBOOK_STORY).apply {
                setDataAndType(contentUri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra("top_background_color", "#000000")
                putExtra("bottom_background_color", "#000000")
                if (MetaExifInjector.metaAppId.isNotBlank()) {
                    putExtra("com.facebook.platform.extra.APPLICATION_ID", MetaExifInjector.metaAppId)
                }
                setPackage(FACEBOOK_PACKAGE)
            }

            context.grantUriPermission(
                FACEBOOK_PACKAGE,
                contentUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )

            try {
                context.startActivity(storyIntent)
            } catch (e: Exception) {
                e.printStackTrace()
                fallbackGeneralShare(context, contentUri, mimeType)
            }
        } else {
            Toast.makeText(
                context,
                "Facebook app not installed. Opening share sheet...",
                Toast.LENGTH_SHORT
            ).show()
            fallbackGeneralShare(context, contentUri, mimeType)
        }
    }

    private fun fallbackGeneralShare(context: Context, uri: Uri, mimeType: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(shareIntent, "Share Meta Media via...")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}

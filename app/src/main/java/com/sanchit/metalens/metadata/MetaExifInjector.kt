package com.sanchit.metalens.metadata

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object MetaExifInjector {

    var selectedPreset: MetaGlassesPreset = MetaGlassesPresets.OAKLEY_META_VANGUARD
    var metaAppId: String = ""
    var burnInPillBadge: Boolean = false // Off by default so Instagram's native badge/XMP triggers cleanly
    var autoCrop3by4: Boolean = true
    var exportVideoAsMov: Boolean = false

    val selectedModel: String
        get() = selectedPreset.model

    /**
     * Injects full Meta Smart Glasses EXIF + Adobe/Meta XMP signatures into a JPEG file.
     */
    fun injectPhotoMetadata(
        file: File,
        preset: MetaGlassesPreset = selectedPreset,
        width: Int = preset.targetWidth,
        height: Int = preset.targetHeight
    ) {
        val nowDate = Date()
        try {
            val exif = ExifInterface(file.absolutePath)
            val now = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).format(nowDate)
            val uniqueId = UUID.randomUUID().toString()

            // Clear residue from phone/camera apps and GPS
            exif.setAttribute(ExifInterface.TAG_GPS_LATITUDE, null)
            exif.setAttribute(ExifInterface.TAG_GPS_LONGITUDE, null)
            exif.setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, null)
            exif.setAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF, null)
            exif.setAttribute(ExifInterface.TAG_GPS_ALTITUDE, null)
            exif.setAttribute(ExifInterface.TAG_GPS_ALTITUDE_REF, null)
            exif.setAttribute(ExifInterface.TAG_GPS_TIMESTAMP, null)
            exif.setAttribute(ExifInterface.TAG_GPS_DATESTAMP, null)
            exif.setAttribute(ExifInterface.TAG_MAKER_NOTE, null)

            exif.setAttribute(ExifInterface.TAG_MAKE, preset.make)
            exif.setAttribute(ExifInterface.TAG_MODEL, preset.model)
            exif.setAttribute(ExifInterface.TAG_SOFTWARE, preset.software)
            exif.setAttribute(ExifInterface.TAG_ARTIST, preset.artist)
            exif.setAttribute(ExifInterface.TAG_COPYRIGHT, preset.copyright)
            exif.setAttribute(ExifInterface.TAG_IMAGE_DESCRIPTION, preset.copyright)
            exif.setAttribute(ExifInterface.TAG_USER_COMMENT, preset.stellaPayload)
            exif.setAttribute(ExifInterface.TAG_DATETIME, now)
            exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, now)
            exif.setAttribute(ExifInterface.TAG_DATETIME_DIGITIZED, now)
            exif.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())

            exif.setAttribute(ExifInterface.TAG_IMAGE_WIDTH, width.toString())
            exif.setAttribute(ExifInterface.TAG_IMAGE_LENGTH, height.toString())
            exif.setAttribute(ExifInterface.TAG_PIXEL_X_DIMENSION, width.toString())
            exif.setAttribute(ExifInterface.TAG_PIXEL_Y_DIMENSION, height.toString())
            exif.setAttribute(ExifInterface.TAG_COLOR_SPACE, "1")

            val focalTimes100 = (preset.focalLengthMm * 100).toInt()
            val fNumTimes10 = (preset.fNumber * 10).toInt()
            exif.setAttribute(ExifInterface.TAG_F_NUMBER, preset.fNumber.toString())
            exif.setAttribute(ExifInterface.TAG_FOCAL_LENGTH, "$focalTimes100/100")
            exif.setAttribute(ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM, preset.focalLength35mm.toString())
            exif.setAttribute(ExifInterface.TAG_EXPOSURE_TIME, "${preset.exposureNumerator}/${preset.exposureDenominator}")
            exif.setAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY, preset.defaultIso.toString())
            exif.setAttribute(ExifInterface.TAG_METERING_MODE, "5")
            exif.setAttribute(ExifInterface.TAG_LENS_MAKE, preset.lensMake)
            exif.setAttribute(ExifInterface.TAG_LENS_MODEL, preset.lensModel)
            exif.setAttribute(
                ExifInterface.TAG_LENS_SPECIFICATION,
                "$focalTimes100/100,$focalTimes100/100,$fNumTimes10/10,$fNumTimes10/10"
            )
            exif.setAttribute(ExifInterface.TAG_BODY_SERIAL_NUMBER, preset.bodySerial)
            exif.setAttribute(ExifInterface.TAG_IMAGE_UNIQUE_ID, uniqueId)
            exif.setAttribute(ExifInterface.TAG_EXIF_VERSION, "0232")

            exif.saveAttributes()

            // Inject Meta / Stella XMP APP1 packet alongside EXIF
            XmpInjector.injectXmpIntoFile(
                file = file,
                preset = preset,
                width = width,
                height = height,
                captureType = "photo",
                captureDate = nowDate
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Optional semi-transparent pill badge overlay matching the selected glasses preset.
     */
    fun addGlassesPillBadge(bitmap: Bitmap, preset: MetaGlassesPreset = selectedPreset): Bitmap {
        val result = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(result)

        val density = bitmap.width / 1080f

        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(175, 14, 16, 20)
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(55, 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = 2.5f * density
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 21f * density
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }

        val text = "🕶️ ${preset.socialAttribution}"
        val textWidth = textPaint.measureText(text)
        val paddingX = 22f * density
        val pillWidth = textWidth + (paddingX * 2)
        val pillHeight = 48f * density
        val cornerRadius = pillHeight / 2f

        val marginX = 48f * density
        val marginY = 115f * density

        val rect = RectF(marginX, marginY, marginX + pillWidth, marginY + pillHeight)
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, badgePaint)
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint)

        val textY = marginY + (pillHeight / 2f) - ((textPaint.descent() + textPaint.ascent()) / 2f)
        canvas.drawText(text, marginX + paddingX, textY, textPaint)

        return result
    }

    /**
     * Applies EXIF orientation so rotated gallery photos are upright before cropping/tagging.
     */
    fun applyExifOrientation(bitmap: Bitmap, file: File): Bitmap {
        val orientation = try {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return bitmap
        }

        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated != bitmap) {
            bitmap.recycle()
        }
        return rotated
    }

    /**
     * Crops and scales bitmap to the preset's native glasses sensor dimensions (3024 × 4032 for Vanguard/HSTN/Gen2).
     */
    fun cropToGlassesAspect(bitmap: Bitmap, preset: MetaGlassesPreset = selectedPreset): Bitmap {
        val targetWidth = preset.targetWidth
        val targetHeight = preset.targetHeight
        val targetRatio = targetWidth.toDouble() / targetHeight.toDouble()
        val currentRatio = bitmap.width.toDouble() / bitmap.height.toDouble()

        val cropWidth: Int
        val cropHeight: Int
        val xOffset: Int
        val yOffset: Int

        if (currentRatio > targetRatio) {
            cropHeight = bitmap.height
            cropWidth = (bitmap.height * targetRatio).toInt().coerceAtMost(bitmap.width)
            xOffset = ((bitmap.width - cropWidth) / 2).coerceAtLeast(0)
            yOffset = 0
        } else {
            cropWidth = bitmap.width
            cropHeight = (bitmap.width / targetRatio).toInt().coerceAtMost(bitmap.height)
            xOffset = 0
            yOffset = ((bitmap.height - cropHeight) / 2).coerceAtLeast(0)
        }

        val cropped = Bitmap.createBitmap(bitmap, xOffset, yOffset, cropWidth, cropHeight)
        val scaled = Bitmap.createScaledBitmap(cropped, targetWidth, targetHeight, true)
        if (scaled != cropped) {
            cropped.recycle()
        }
        return scaled
    }

    /**
     * Saves the photo or video to the phone's native gallery under Pictures/Meta View.
     */
    fun saveToMetaViewAlbum(
        context: Context,
        file: File,
        isVideo: Boolean = false,
        preset: MetaGlassesPreset = selectedPreset
    ): Uri? {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val isMov = isVideo && file.extension.equals("mov", ignoreCase = true)
        val fileName = if (isVideo) {
            val ext = if (isMov) "MOV" else "mp4"
            "${preset.filePrefix}_${timestamp}.$ext"
        } else {
            "IMG_${timestamp}_${preset.filePrefix.lowercase(Locale.US)}.jpg"
        }
        val mimeType = when {
            isMov -> "video/quicktime"
            isVideo -> "video/mp4"
            else -> "image/jpeg"
        }
        val relativePath = Environment.DIRECTORY_PICTURES + File.separator + "Meta View"

        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.TITLE, "${preset.displayName} Capture $timestamp")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        }

        val collection = if (isVideo) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }

        val uri = context.contentResolver.insert(collection, values) ?: return null

        return try {
            context.contentResolver.openOutputStream(uri)?.use { output ->
                file.inputStream().use { input ->
                    input.copyTo(output)
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                context.contentResolver.update(uri, values, null, null)
            }
            uri
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Converts any gallery photo into the selected Meta Smart Glasses format with EXIF + XMP + Meta View album save.
     */
    fun convertGalleryPhotoToMeta(
        context: Context,
        inputUri: Uri,
        autoCrop: Boolean = autoCrop3by4,
        preset: MetaGlassesPreset = selectedPreset
    ): File? {
        return try {
            val originalFile = File(context.cacheDir, "input_orig_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(inputUri)?.use { input ->
                FileOutputStream(originalFile).use { output ->
                    input.copyTo(output)
                }
            }

            val outputFile = File(
                context.cacheDir,
                "IMG_${System.currentTimeMillis()}_${preset.filePrefix.lowercase(Locale.US)}.jpg"
            )

            var outWidth = preset.targetWidth
            var outHeight = preset.targetHeight

            val decoded = BitmapFactory.decodeFile(originalFile.absolutePath)
            if (decoded != null) {
                val upright = applyExifOrientation(decoded, originalFile)
                var processed = if (autoCrop) {
                    cropToGlassesAspect(upright, preset)
                } else {
                    upright
                }

                if (burnInPillBadge) {
                    val withBadge = addGlassesPillBadge(processed, preset)
                    if (withBadge != processed && processed != upright) {
                        processed.recycle()
                    }
                    processed = withBadge
                }

                outWidth = processed.width
                outHeight = processed.height

                FileOutputStream(outputFile).use { out ->
                    processed.compress(Bitmap.CompressFormat.JPEG, 96, out)
                }

                if (processed != upright) {
                    processed.recycle()
                }
                if (!upright.isRecycled) {
                    upright.recycle()
                }
            } else {
                originalFile.copyTo(outputFile, overwrite = true)
            }

            injectPhotoMetadata(outputFile, preset, outWidth, outHeight)
            saveToMetaViewAlbum(context, outputFile, isVideo = false, preset = preset)

            originalFile.delete()
            outputFile
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}

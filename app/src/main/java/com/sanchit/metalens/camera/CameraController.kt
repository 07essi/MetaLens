package com.sanchit.metalens.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaActionSound
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.sanchit.metalens.metadata.MetaExifInjector
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class CameraController(private val context: Context) {

    private var imageCapture: ImageCapture? = null
    private var cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    private var lensFacing: Int = CameraSelector.LENS_FACING_BACK
    private val sound = MediaActionSound()

    init {
        try {
            sound.load(MediaActionSound.SHUTTER_CLICK)
            sound.load(MediaActionSound.START_VIDEO_RECORDING)
            sound.load(MediaActionSound.STOP_VIDEO_RECORDING)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun startCamera(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        onCameraReady: () -> Unit = {}
    ) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({
            val cameraProvider: ProcessCameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder()
                .build()
                .also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

            imageCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                .build()

            val cameraSelector = CameraSelector.Builder()
                .requireLensFacing(lensFacing)
                .build()

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    imageCapture
                )
                onCameraReady()
            } catch (exc: Exception) {
                exc.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun switchCamera(lifecycleOwner: LifecycleOwner, previewView: PreviewView) {
        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
            CameraSelector.LENS_FACING_FRONT
        } else {
            CameraSelector.LENS_FACING_BACK
        }
        startCamera(lifecycleOwner, previewView)
    }

    fun takePhoto(
        onSuccess: (File) -> Unit,
        onError: (ImageCaptureException) -> Unit
    ) {
        val imageCapture = imageCapture ?: return
        val preset = MetaExifInjector.selectedPreset

        try {
            sound.play(MediaActionSound.SHUTTER_CLICK)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val photoFile = File(
            context.cacheDir,
            "IMG_${timestamp}_${preset.filePrefix.lowercase(Locale.US)}.jpg"
        )

        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    cameraExecutor.execute {
                        var outWidth = preset.targetWidth
                        var outHeight = preset.targetHeight
                        try {
                            val decoded = BitmapFactory.decodeFile(photoFile.absolutePath)
                            if (decoded != null) {
                                val upright = MetaExifInjector.applyExifOrientation(decoded, photoFile)
                                var processed = if (MetaExifInjector.autoCrop3by4) {
                                    MetaExifInjector.cropToGlassesAspect(upright, preset)
                                } else {
                                    upright
                                }
                                if (MetaExifInjector.burnInPillBadge) {
                                    val badged = MetaExifInjector.addGlassesPillBadge(processed, preset)
                                    if (badged != processed && processed != upright) {
                                        processed.recycle()
                                    }
                                    processed = badged
                                }
                                outWidth = processed.width
                                outHeight = processed.height
                                FileOutputStream(photoFile).use { out ->
                                    processed.compress(Bitmap.CompressFormat.JPEG, 96, out)
                                }
                                if (processed != upright) processed.recycle()
                                if (!upright.isRecycled) upright.recycle()
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }

                        MetaExifInjector.injectPhotoMetadata(photoFile, preset, outWidth, outHeight)
                        MetaExifInjector.saveToMetaViewAlbum(context, photoFile, isVideo = false, preset = preset)

                        ContextCompat.getMainExecutor(context).execute {
                            onSuccess(photoFile)
                        }
                    }
                }

                override fun onError(exc: ImageCaptureException) {
                    onError(exc)
                }
            }
        )
    }

    fun shutdown() {
        sound.release()
        cameraExecutor.shutdown()
    }
}

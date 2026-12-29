package com.sanchit.metalens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.sanchit.metalens.metadata.MediaConverter
import com.sanchit.metalens.metadata.MetaExifInjector
import com.sanchit.metalens.metadata.MetaSettingsStore
import com.sanchit.metalens.ui.CameraScreen
import com.sanchit.metalens.ui.StoryViewerScreen
import com.sanchit.metalens.ui.theme.Black
import com.sanchit.metalens.ui.theme.MetaBlue
import com.sanchit.metalens.ui.theme.MetaLensTheme
import java.io.File

class MainActivity : ComponentActivity() {

    private var pendingSharedUri by mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MetaSettingsStore.load(this)
        pendingSharedUri = extractSharedUri(intent)

        setContent {
            MetaLensTheme {
                var hasCameraPermission by remember {
                    mutableStateOf(
                        ContextCompat.checkSelfPermission(
                            this,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                    )
                }

                val permissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) { permissions ->
                    hasCameraPermission = permissions[Manifest.permission.CAMERA] == true
                }

                LaunchedEffect(Unit) {
                    val permissionsToRequest = mutableListOf(Manifest.permission.CAMERA)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionsToRequest.add(Manifest.permission.READ_MEDIA_IMAGES)
                        permissionsToRequest.add(Manifest.permission.READ_MEDIA_VIDEO)
                    } else {
                        permissionsToRequest.add(Manifest.permission.READ_EXTERNAL_STORAGE)
                        permissionsToRequest.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    }

                    val notGranted = permissionsToRequest.filter {
                        ContextCompat.checkSelfPermission(this@MainActivity, it) != PackageManager.PERMISSION_GRANTED
                    }

                    if (notGranted.isNotEmpty()) {
                        permissionLauncher.launch(notGranted.toTypedArray())
                    }
                }

                var currentStoryFile by remember { mutableStateOf<File?>(null) }
                var isCurrentVideo by remember { mutableStateOf(false) }
                var isImportingShared by remember { mutableStateOf(false) }

                LaunchedEffect(pendingSharedUri) {
                    val uri = pendingSharedUri ?: return@LaunchedEffect
                    pendingSharedUri = null
                    isImportingShared = true
                    val preset = MetaExifInjector.selectedPreset
                    Thread {
                        val result = MediaConverter.convertUri(this@MainActivity, uri, preset)
                        Handler(Looper.getMainLooper()).post {
                            isImportingShared = false
                            if (result != null) {
                                currentStoryFile = result.file
                                isCurrentVideo = result.isVideo
                                Toast.makeText(
                                    this@MainActivity,
                                    "✨ Tagged as ${preset.displayName}!",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Could not convert shared media",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }.start()
                }

                when {
                    isImportingShared -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Black),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = MetaBlue)
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "🕶️ Injecting ${MetaExifInjector.selectedPreset.displayName} metadata...",
                                    color = Color.White,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }

                    currentStoryFile != null -> {
                        StoryViewerScreen(
                            mediaFile = currentStoryFile!!,
                            isVideo = isCurrentVideo,
                            onBack = { currentStoryFile = null }
                        )
                    }

                    hasCameraPermission -> {
                        CameraScreen(
                            onMediaReady = { file, isVideo ->
                                currentStoryFile = file
                                isCurrentVideo = isVideo
                            }
                        )
                    }

                    else -> {
                        PermissionRequestScreen(
                            onRequestPermission = {
                                val perms = mutableListOf(Manifest.permission.CAMERA)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    perms.add(Manifest.permission.READ_MEDIA_IMAGES)
                                    perms.add(Manifest.permission.READ_MEDIA_VIDEO)
                                }
                                permissionLauncher.launch(perms.toTypedArray())
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractSharedUri(intent)?.let { uri ->
            pendingSharedUri = uri
        }
    }

    @Suppress("DEPRECATION")
    private fun extractSharedUri(intent: Intent?): Uri? {
        if (intent?.action != Intent.ACTION_SEND) return null
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
    }
}

@Composable
fun PermissionRequestScreen(onRequestPermission: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Black)
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "🕶️",
                fontSize = 54.sp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Oakley & Ray-Ban Meta POV",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Capture or convert photos & videos with Oakley Meta Vanguard & Ray-Ban Meta EXIF, XMP, and QuickTime signatures for Instagram Stories.",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(28.dp))
            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(containerColor = MetaBlue),
                shape = RoundedCornerShape(24.dp)
            ) {
                Text(
                    text = "Grant Permissions",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }
    }
}

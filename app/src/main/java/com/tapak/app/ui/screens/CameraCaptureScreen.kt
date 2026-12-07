package com.tapak.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.tapak.app.ui.i18n.LocalAppStrings
import com.tapak.app.ui.viewmodel.HabitDetailViewModel
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraCaptureScreen(
  viewModel: HabitDetailViewModel,
  targetEpochDay: Long,
  onNavigateBack: () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val strings = LocalAppStrings.current
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val targetDate = remember(targetEpochDay) { LocalDate.ofEpochDay(targetEpochDay) }

  var hasCameraPermission by remember {
    mutableStateOf(
      ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
    )
  }

  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      hasCameraPermission = granted
    }

  var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
  var showGhostOverlay by remember { mutableStateOf(state.baselinePhoto != null) }
  var caption by remember { mutableStateOf("") }
  var isCapturing by remember { mutableStateOf(false) }

  val imageCapture = remember {
    ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
  }

  Scaffold(
    topBar = {
      TopAppBar(
        title = {
          Text(targetDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy")))
        },
        navigationIcon = {
          IconButton(onClick = onNavigateBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (state.baselinePhoto != null) {
            FilterChip(
              selected = showGhostOverlay,
              onClick = { showGhostOverlay = !showGhostOverlay },
              label = { Text(strings.ghostOverlayToggle) },
              leadingIcon = {
                Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
              },
              modifier = Modifier.padding(end = 8.dp),
            )
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
          ),
      )
    }
  ) { innerPadding ->
    if (!hasCameraPermission) {
      Column(
        modifier = Modifier.fillMaxSize().padding(innerPadding).padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Icon(
          Icons.Rounded.CameraAlt,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(56.dp),
        )
        Spacer(Modifier.height(14.dp))
        Text(strings.cameraPermissionTitle, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(6.dp))
        Text(
          strings.cameraPermissionBody,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(18.dp))
        Button(
          onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
          modifier = Modifier.testTag("grant_camera_permission_button"),
        ) {
          Text(strings.grantPermission)
        }
      }
    } else {
      val previewView = remember { PreviewView(context) }

      DisposableEffect(lensFacing, lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        val listener = Runnable {
          runCatching {
            val provider = providerFuture.get()
            val preview =
              Preview.Builder().build().also {
                it.surfaceProvider = previewView.surfaceProvider
              }
            val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
            provider.unbindAll()
            provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
          }
        }
        providerFuture.addListener(listener, executor)
        onDispose {
          runCatching { providerFuture.get().unbindAll() }
        }
      }

      Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        Box(
          modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black),
          contentAlignment = Alignment.Center,
        ) {
          AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

          if (showGhostOverlay && state.baselinePhoto != null) {
            AsyncImage(
              model = File(state.baselinePhoto!!.localFilePath),
              contentDescription = strings.ghostOverlayToggle,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize().alpha(0.28f),
            )
          }
        }

        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            OutlinedTextField(
              value = caption,
              onValueChange = { caption = it },
              label = { Text(strings.captionMetricHint) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              IconButton(
                onClick = {
                  lensFacing =
                    if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                      CameraSelector.LENS_FACING_FRONT
                    } else {
                      CameraSelector.LENS_FACING_BACK
                    }
                },
                modifier = Modifier.size(48.dp),
              ) {
                Icon(Icons.Rounded.Cameraswitch, contentDescription = "Switch camera")
              }

              Button(
                onClick = {
                  if (isCapturing) return@Button
                  isCapturing = true
                  val tempDir = File(context.cacheDir, "camera_temp").apply { mkdirs() }
                  val tempFile = File(tempDir, "cap_${System.currentTimeMillis()}.jpg")
                  val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()
                  imageCapture.takePicture(
                    outputOptions,
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageSavedCallback {
                      override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                        viewModel.saveCameraCapture(tempFile, targetDate, caption)
                        isCapturing = false
                        onNavigateBack()
                      }

                      override fun onError(exception: ImageCaptureException) {
                        isCapturing = false
                      }
                    },
                  )
                },
                enabled = !isCapturing,
                shape = CircleShape,
                modifier = Modifier.height(54.dp).testTag("camera_shutter_button"),
              ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = strings.capturePhotoBtn)
                Spacer(Modifier.size(8.dp))
                Text(strings.capturePhotoBtn)
              }

              Spacer(Modifier.size(48.dp))
            }
          }
        }
      }
    }
  }
}

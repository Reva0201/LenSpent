package org.umn.lensspent

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.umn.lensspent.data.model.CaptureSource
import org.umn.lensspent.ui.components.*
import org.umn.lensspent.ui.theme.*

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CameraScreen(
    onBack: () -> Unit,
    onNavigateToReview: (Long) -> Unit,
    viewModel: CameraViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val permission = rememberPermissionState(Manifest.permission.CAMERA)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pending by viewModel.pendingCaptureId.collectAsStateWithLifecycle()
    val recording by viewModel.recordingStatus.collectAsStateWithLifecycle()
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf<String?>(null) }
    var thumbnailUri by remember { mutableStateOf<Uri?>(null) }
    val thumbnail by produceState<ImageBitmap?>(null, thumbnailUri) {
        value = thumbnailUri?.let { uri ->
            withContext(Dispatchers.IO) { decodeSampledBitmap(context, uri, 144) }
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            busy = true
            failure = null
            scope.launch {
                val copy = ImageStorage.importToPrivateStorage(context, uri)
                busy = false
                if (copy != null) viewModel.onImageCaptured(copy.toString(), CaptureSource.PICKER)
                else failure = "Could not open that image. Choose another photo."
            }
        }
    }
    val choosePhoto: () -> Unit = {
        viewModel.clearRecordingStatus()
        failure = null
        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    LaunchedEffect(pending) {
        pending?.let { captureId ->
            viewModel.consumePendingCapture()
            onNavigateToReview(captureId)
        }
    }
    LaunchedEffect(Unit) {
        if (!permission.status.isGranted) permission.launchPermissionRequest()
    }

    val message = failure ?: if (recording == CameraRecordingStatus.Failed)
        "Could not prepare that receipt. Try another photo." else null
    val working = busy || recording == CameraRecordingStatus.Recording

    if (!permission.status.isGranted) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .padding(Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.lg)
        ) {
            LensHeader("Scan a receipt", onBack = onBack)
            if (working) LensLoading("Opening receipt")
            LensState("Camera access needed",
                message ?: "Allow camera access or choose an existing photo to read on this phone.",
                error = message != null) {
                LensButton("Allow camera", { permission.launchPermissionRequest() }, enabled = !working)
                LensButton("Choose a photo instead", choosePhoto, primary = true, enabled = !working)
            }
        }
        return
    }

    val lifecycle = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    var ready by remember { mutableStateOf(false) }
    var framed by remember { mutableStateOf(false) }
    var lens by rememberSaveable { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var tips by rememberSaveable { mutableStateOf(true) }
    val controller = remember(context) {
        LifecycleCameraController(context).apply {
            setImageCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
        }
    }
    val finder = remember(context, controller) {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            this.controller = controller
        }
    }

    DisposableEffect(lifecycle, controller, finder) {
        val analysisExecutor = Executors.newSingleThreadExecutor()
        val analyzer = ReceiptFramingGuide { centered -> mainExecutor.execute { framed = centered } }
        val bound = runCatching {
            controller.bindToLifecycle(lifecycle)
            controller.setImageAnalysisAnalyzer(analysisExecutor, analyzer)
            finder.previewStreamState.observe(lifecycle) { ready = it == PreviewView.StreamState.STREAMING }
        }
        if (bound.isFailure) failure = "Camera unavailable. You can choose a photo instead."
        onDispose {
            finder.previewStreamState.removeObservers(lifecycle)
            controller.clearImageAnalysisAnalyzer()
            controller.unbind()
            analysisExecutor.shutdown()
        }
    }
    LaunchedEffect(lens) {
        runCatching { controller.cameraSelector = CameraSelector.Builder().requireLensFacing(lens).build() }
            .onFailure { failure = "That lens is unavailable. Try the other lens or choose a photo." }
    }

    val capture: () -> Unit = {
        busy = true
        failure = null
        viewModel.clearRecordingStatus()
        val file = ImageStorage.newReceiptFile(context)
        val output = ImageCapture.OutputFileOptions.Builder(file).build()
        val result = runCatching {
            controller.takePicture(output, mainExecutor, object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    val uri = Uri.fromFile(file)
                    busy = false
                    thumbnailUri = uri
                    viewModel.onImageCaptured(uri.toString(), CaptureSource.CAMERA)
                }

                override fun onError(exception: ImageCaptureException) {
                    file.delete()
                    busy = false
                    failure = "Could not take the photo. Try again or choose one from your gallery."
                    AppLog.warn("A receipt photo could not be captured")
                }
            })
        }
        if (result.isFailure) {
            file.delete()
            busy = false
            failure = "Camera unavailable. You can choose a photo instead."
        }
    }

    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxSize().background(scheme.background).safeDrawingPadding().padding(Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Text("Viewfinder", style = LensType.section)
        Box(Modifier.weight(1f).fillMaxWidth().clip(LensShape.panel)
            .background(scheme.surfaceContainer)) {
            AndroidView(factory = { finder }, modifier = Modifier.fillMaxSize())
            Box(Modifier.align(Alignment.Center).fillMaxWidth(0.72f).fillMaxHeight(0.78f)
                .registrationCorners(if (framed) scheme.inversePrimary else scheme.inverseSurface))
        }
        Text(message ?: when {
            working -> "Opening receipt"
            !ready -> "Starting camera"
            framed -> "Hold steady"
            else -> "Fit the whole receipt inside the corners"
        }, style = LensType.supporting, color = if (message != null) scheme.error else scheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            LensAction(choosePhoto, Modifier.size(Sizes.fab), enabled = !working) {
                val bitmap = thumbnail
                if (bitmap == null) Icon(LensIcons.Gallery, "Choose a photo", Modifier.size(Sizes.icon))
                else Image(bitmap, "Choose a photo", Modifier.size(Sizes.iconLarge).clip(LensShape.field),
                    contentScale = ContentScale.Crop)
            }
            LensIconButton(LensIcons.Scan, "Take a photo of the receipt", capture,
                Modifier.size(Sizes.shutter), primary = true, enabled = ready && !working)
            LensIconButton(LensIcons.Lens, "Switch camera", {
                failure = null
                framed = false
                lens = if (lens == CameraSelector.LENS_FACING_BACK) CameraSelector.LENS_FACING_FRONT
                    else CameraSelector.LENS_FACING_BACK
            }, Modifier.size(Sizes.fab), enabled = !working)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            LensBack(onBack)
            LensButton("Tips", { tips = true })
        }
    }

    if (tips) {
        ModalBottomSheet(onDismissRequest = { tips = false }, shape = LensShape.sheet,
            containerColor = scheme.surfaceContainer) {
            Column(Modifier.navigationBarsPadding().padding(Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                Text("Frame the receipt", style = LensType.section)
                Text("Lay it flat. Keep all four corners in view and avoid glare.", style = LensType.body)
                Text("Tap to focus and pinch to zoom. You can also choose a photo from your gallery.",
                    style = LensType.supporting)
                LensButton("Got it", { tips = false }, primary = true)
            }
        }
    }
}

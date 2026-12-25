package com.shorainrohit.armodelviewer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.ar.core.Anchor
import com.google.ar.core.AugmentedImage
import com.google.ar.core.AugmentedImageDatabase
import com.google.ar.core.Config
import com.google.ar.core.Pose
import com.google.ar.core.Frame
import com.google.ar.core.TrackingFailureReason
import com.google.ar.core.TrackingState
import com.google.ar.core.Session
import io.github.sceneview.ar.ARSceneView
import io.github.sceneview.rememberOnGestureListener
import io.github.sceneview.loaders.ModelLoader
import io.github.sceneview.model.ModelInstance
import io.github.sceneview.model.model
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.math.Scale
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberModelLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicReference


private const val MARKER_NAME = "SHORAA_ORANGE_FLOOR_MARKER"
private const val MARKER_WIDTH_METERS = 0.20f

/**
 * High-contrast asymmetric image target. Keep this pattern in sync with
 * android-native/app/src/main/assets/SHORAA_AR_MARKER.svg.
 */
private fun createShoraaMarkerBitmap(): Bitmap {
    val rows = listOf(
        "111111110011011111111",
        "100000101010111000001",
        "101110111111001011101",
        "101110111101111011101",
        "101110111001001011101",
        "100000111011111000001",
        "111111101100111111111",
        "110000101000110000010",
        "010010101111011011010",
        "000000011101001111001",
        "101111010001101111010",
        "101001001001001110001",
        "001000010110010001100",
        "000100100000110100000",
        "111111101111010000000",
        "100000110010110100001",
        "101110111100001010110",
        "101110110000000100110",
        "101110100111100111000",
        "100000100001110011001",
        "111111100110100000011"
    )
    val bitmap = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    canvas.drawColor(android.graphics.Color.WHITE)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    paint.color = android.graphics.Color.rgb(252, 116, 0)
    canvas.drawRoundRect(RectF(8f, 8f, 504f, 504f), 14f, 14f, paint)
    paint.color = android.graphics.Color.WHITE
    canvas.drawRect(28f, 28f, 484f, 484f, paint)
    paint.color = android.graphics.Color.rgb(9, 11, 16)
    canvas.drawRect(40f, 40f, 472f, 472f, paint)
    paint.color = android.graphics.Color.WHITE
    canvas.drawRect(54f, 54f, 458f, 458f, paint)
    val cell = 18f
    val start = 67f
    paint.color = android.graphics.Color.rgb(9, 11, 16)
    rows.forEachIndexed { y, row ->
        row.forEachIndexed { x, value ->
            if (value == '1') {
                val left = start + x * cell
                val top = start + y * cell
                canvas.drawRect(left, top, left + cell, top + cell, paint)
            }
        }
    }
    // Brand centre badge, identical position and colours to the printable SVG.
    paint.color = android.graphics.Color.rgb(252, 116, 0)
    canvas.drawRect(202f, 202f, 310f, 310f, paint)
    paint.color = android.graphics.Color.rgb(9, 11, 16)
    paint.style = Paint.Style.STROKE
    paint.strokeWidth = 14f
    canvas.drawLine(230f, 284f, 256f, 226f, paint)
    canvas.drawLine(256f, 226f, 282f, 284f, paint)
    paint.strokeWidth = 12f
    canvas.drawLine(242f, 264f, 270f, 264f, paint)
    return bitmap
}

private val Orange = Color(0xFFFC7400)
private val Background = Color(0xFF090B10)
private val Panel = Color(0xFF11151D)
private val Muted = Color(0xFF9AA3B2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(9, 11, 16)
        window.navigationBarColor = android.graphics.Color.rgb(9, 11, 16)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Orange,
                    secondary = Orange,
                    background = Background,
                    surface = Panel,
                    onPrimary = Color.Black,
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                ARViewerApp()
            }
        }
    }
}

@Composable
private fun ARViewerApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedFile by remember { mutableStateOf<File?>(null) }
    var screenStatus by remember { mutableStateOf("Preparing the test model…") }
    var showAR by remember { mutableStateOf(false) }

    // Every fresh install includes a known-good orange GLB so the AR pipeline can be tested
    // before importing a production model.
    LaunchedEffect(Unit) {
        try {
            val testFile = withContext(Dispatchers.IO) {
                val folder = File(context.cacheDir, "models").apply { mkdirs() }
                val file = File(folder, "signature_orange_box.glb")
                if (!file.exists() || file.length() == 0L) {
                    context.assets.open("models/signature_orange_box.glb").use { input ->
                        file.outputStream().use { output -> input.copyTo(output) }
                    }
                }
                file
            }
            selectedFile = testFile
            screenStatus = "Test model ready. Import your own GLB or start with the orange box."
        } catch (error: Exception) {
            screenStatus = "Could not prepare the test model: ${error.message ?: "unknown error"}"
        }
    }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val displayName = queryDisplayName(context, uri) ?: "model.glb"
                    if (!displayName.endsWith(".glb", ignoreCase = true)) {
                        screenStatus = "Choose a self-contained .glb file. Local .gltf bundles are not supported yet."
                        return@launch
                    }
                    val imported = withContext(Dispatchers.IO) {
                        val folder = File(context.cacheDir, "imports").apply { mkdirs() }
                        val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                        val destination = File(folder, "${System.currentTimeMillis()}_$safeName")
                        val input = context.contentResolver.openInputStream(uri)
                            ?: throw IOException("Android could not open the selected file.")
                        input.use { source ->
                            destination.outputStream().use { output -> source.copyTo(output) }
                        }
                        if (destination.length() < 20L) {
                            destination.delete()
                            throw IOException("The selected file is empty or incomplete.")
                        }
                        destination
                    }
                    selectedFile = imported
                    screenStatus = "Imported $displayName"
                } catch (error: Exception) {
                    screenStatus = "Import failed: ${error.message ?: "unknown error"}"
                }
            }
        }
    }

    if (showAR && selectedFile != null) {
        key(selectedFile!!.absolutePath) {
            ARPlacementScreen(
                modelFile = selectedFile!!,
                onBack = { showAR = false }
            )
        }
    } else {
        HomeScreen(
            selectedFile = selectedFile,
            status = screenStatus,
            onPickModel = { picker.launch(arrayOf("*/*")) },
            onUseTestModel = {
                scope.launch {
                    try {
                        val file = withContext(Dispatchers.IO) {
                            val folder = File(context.cacheDir, "models").apply { mkdirs() }
                            val target = File(folder, "signature_orange_box.glb")
                            if (!target.exists() || target.length() == 0L) {
                                context.assets.open("models/signature_orange_box.glb").use { input ->
                                    target.outputStream().use { output -> input.copyTo(output) }
                                }
                            }
                            target
                        }
                        selectedFile = file
                        screenStatus = "Signature orange test box selected."
                    } catch (error: Exception) {
                        screenStatus = "Test model error: ${error.message}"
                    }
                }
            },
            onStartAR = { if (selectedFile != null) showAR = true }
        )
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    return context.contentResolver.query(
        uri,
        arrayOf(OpenableColumns.DISPLAY_NAME),
        null,
        null,
        null
    )?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
}

@Composable
private fun HomeScreen(
    selectedFile: File?,
    status: String,
    onPickModel: () -> Unit,
    onUseTestModel: () -> Unit,
    onStartAR: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 26.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                modifier = Modifier.size(58.dp),
                color = Orange,
                shape = RoundedCornerShape(16.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("AR", color = Color.Black, fontSize = 22.sp, fontWeight = FontWeight.Black)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text("AR MODEL VIEWER", fontSize = 19.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Text("WORLD-ANCHORED • GLB • ARCORE", color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
            }
        }

        Spacer(Modifier.height(8.dp))
        Text("Place your model in the real world.", fontSize = 27.sp, fontWeight = FontWeight.Bold, lineHeight = 33.sp)
        Text(
            "Display or print the SHORAA marker at any practical size, place it flat and scan the complete image. ARCore estimates its physical size. Your model appears above the marker and stays anchored to its location.",
            color = Muted,
            fontSize = 14.sp,
            lineHeight = 21.sp
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Panel),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SELECTED MODEL", color = Orange, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Text(
                    selectedFile?.name ?: "Preparing test model…",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(status, color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
            }
        }

        Button(
            onClick = onPickModel,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Panel, contentColor = Color.White)
        ) {
            Text("CHOOSE GLB FROM DEVICE", fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
        }

        OutlinedButton(
            onClick = onUseTestModel,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("USE SIGNATURE ORANGE TEST BOX")
        }

        Button(
            onClick = onStartAR,
            enabled = selectedFile != null,
            modifier = Modifier.fillMaxWidth().height(58.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black)
        ) {
            Text("PLACE MODEL IN AR", fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = Color(0xFF151A22)),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("HOW PLACEMENT WORKS", color = Orange, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text("1. Display or print the included SHORAA marker at a practical size; no fixed dimensions are required.")
                Text("2. Place the marker flat on the floor and scan it with the camera.")
                Text("3. The model appears above the marker. Walk around it; ARCore keeps its marker-relative anchor.")
                Text("4. Move the marker only if you want to move the model; use Reset marker to scan again.")
                Text("The GLB's authored local rotation and scale are left untouched. Correct real-world size depends on exporting the model in metres.")
            }
        }

        Text(
            "Local import: self-contained .glb. Requires an ARCore-compatible Android phone and camera permission.",
            color = Muted,
            fontSize = 11.sp,
            lineHeight = 16.sp
        )
    }
}

private sealed interface LocalModelState {
    data object Loading : LocalModelState
    data class Ready(val instance: ModelInstance) : LocalModelState
    data class Failed(val message: String) : LocalModelState
}

@Composable
private fun rememberLocalModelState(
    modelLoader: ModelLoader,
    file: File
): LocalModelState {
    val state by produceState<LocalModelState>(
        initialValue = LocalModelState.Loading,
        key1 = modelLoader,
        key2 = file.absolutePath
    ) {
        value = LocalModelState.Loading
        value = try {
            val instance = modelLoader.loadModelInstance("file://${file.absolutePath}")
            if (instance != null) {
                LocalModelState.Ready(instance)
            } else {
                LocalModelState.Failed("SceneView could not parse this GLB. Check the file structure and buffers.")
            }
        } catch (error: Exception) {
            LocalModelState.Failed(error.message ?: error.javaClass.simpleName)
        }
    }

    DisposableEffect(state) {
        val instance = (state as? LocalModelState.Ready)?.instance
        onDispose {
            instance?.let { modelLoader.destroyModel(it.model) }
        }
    }
    return state
}

@Composable
private fun ARPlacementScreen(
    modelFile: File,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val modelState = rememberLocalModelState(modelLoader, modelFile)
    var placedAnchor by remember { mutableStateOf<Anchor?>(null) }
    var status by remember { mutableStateOf("Scan the SHORAA marker at any practical size.") }
    var trackingMessage by remember { mutableStateOf<String?>(null) }
    var markerSeen by remember { mutableStateOf(false) }
    var modelScale by remember { mutableStateOf(0.5f) }
    var modelRotation by remember { mutableStateOf(0f) }
    var modelHeight by remember { mutableStateOf(0.01f) }
    var modelOffsetX by remember { mutableStateOf(0f) }
    var modelOffsetZ by remember { mutableStateOf(0f) }

    val latestAnchor by rememberUpdatedState(placedAnchor)
    DisposableEffect(Unit) {
        onDispose { latestAnchor?.detach() }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        ARSceneView(
            modifier = Modifier.fillMaxSize(),
            engine = engine,
            modelLoader = modelLoader,
            planeFindingMode = Config.PlaneFindingMode.DISABLED,
            planeRenderer = false,
            sessionConfiguration = { session, config ->
                val database = AugmentedImageDatabase(session)
                database.addImage(MARKER_NAME, createShoraaMarkerBitmap(), MARKER_WIDTH_METERS)
                config.augmentedImageDatabase = database
                config.planeFindingMode = Config.PlaneFindingMode.DISABLED
            },
            onSessionUpdated = { session, frame ->
                if (frame.camera.trackingState == TrackingState.TRACKING) {
                    trackingMessage = null
                }
                val image = frame.getUpdatedTrackables(AugmentedImage::class.java)
                    .firstOrNull { it.name == MARKER_NAME }
                if (image != null && image.trackingState == TrackingState.TRACKING) {
                    markerSeen = true
                    if (placedAnchor == null &&
                        image.trackingMethod == AugmentedImage.TrackingMethod.FULL_TRACKING
                    ) {
                        val modelPose = image.centerPose.compose(Pose.makeTranslation(0f, 0.006f, 0f))
                        // Create a session-owned world anchor from the marker's world pose.
                        // Do not parent the model to the camera or continually copy the image pose.
                        placedAnchor = runCatching { image.createAnchor(modelPose) }.getOrNull()
                        status = if (placedAnchor != null) {
                            "Marker locked. Model anchored just above its surface. Walk around it."
                        } else {
                            "Marker detected, but anchor creation failed. Keep the marker visible and retry."
                        }
                    } else if (placedAnchor == null) {
                        status = "Marker recognised. Hold the phone steady while ARCore locks its pose…"
                    }
                }
            },
            onTrackingFailureChanged = { reason: TrackingFailureReason? ->
                trackingMessage = reason?.name?.lowercase()?.replace('_', ' ')
            },
            onSessionFailed = { error ->
                status = "AR session failed: ${error.message ?: error.javaClass.simpleName}"
            },
            onSessionPaused = {
                if (placedAnchor == null) markerSeen = false
            }
        ) {
            val ready = modelState as? LocalModelState.Ready
            val anchor = placedAnchor
            if (ready != null && anchor != null) {
                key(anchor) {
                    AnchorNode(anchor = anchor) {
                        // The GLB hierarchy, authored rotation and exported scale are preserved.
                        // For floor contact, author the Maya pivot at the bottom centre of the asset.
                        ModelNode(modelInstance = ready.instance, autoAnimate = false, centerOrigin = Position(0f, -1f, 0f), position = Position(modelOffsetX, modelHeight, modelOffsetZ), rotation = Rotation(0f, modelRotation, 0f), scale = Scale(modelScale))
                    }
                }
            }
        }

        Surface(
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(14.dp),
            color = Color(0xCC10141C),
            shape = RoundedCornerShape(18.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("SHORAA MARKER AR", color = Orange, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(modelFile.name, color = Color.White, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TextButton(onClick = onBack) { Text("CLOSE", color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }

        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = Color(0xDD10141C),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    val modelStatus = when (modelState) {
                        LocalModelState.Loading -> "Loading GLB…"
                        is LocalModelState.Ready -> if (placedAnchor == null) "Model ready • Scan marker" else "Model anchored to marker"
                        is LocalModelState.Failed -> "Model could not be loaded"
                    }
                    Text(modelStatus, color = Orange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(
                        (modelState as? LocalModelState.Failed)?.message ?: trackingMessage ?: status,
                        color = Color.White,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                    Text(
                        if (placedAnchor != null)
                            "Marker tracking can continue from its last known pose after it leaves view. Keep the room well lit and move slowly."
                        else
                            "Use the supplied marker at 20 cm wide. Keep the complete image flat, still, in focus and well lit; it should fill at least a quarter of the camera view.",
                        color = Color(0xFFFFD2B0),
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }
            Surface(color = Color(0xEE10141C), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("MODEL SCALE", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(String.format("%.2f×", modelScale), color = Orange, fontSize = 11.sp)
                    }
                    androidx.compose.material3.Slider(value = modelScale, onValueChange = { modelScale = it }, valueRange = 0.05f..2f)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("ROTATION", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("${modelRotation.toInt()}°", color = Orange, fontSize = 11.sp)
                    }
                    androidx.compose.material3.Slider(value = modelRotation, onValueChange = { modelRotation = it }, valueRange = 0f..360f)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("HEIGHT", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(String.format("%.2f m", modelHeight), color = Orange, fontSize = 11.sp)
                    }
                    androidx.compose.material3.Slider(value = modelHeight, onValueChange = { modelHeight = it }, valueRange = 0f..1f)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("OFFSET X", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(String.format("%.2f m", modelOffsetX), color = Orange, fontSize = 11.sp)
                    }
                    androidx.compose.material3.Slider(value = modelOffsetX, onValueChange = { modelOffsetX = it }, valueRange = -1f..1f)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("OFFSET Z", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(String.format("%.2f m", modelOffsetZ), color = Orange, fontSize = 11.sp)
                    }
                    androidx.compose.material3.Slider(value = modelOffsetZ, onValueChange = { modelOffsetZ = it }, valueRange = -1f..1f)
                    TextButton(onClick = {
                        modelScale = 0.5f
                        modelRotation = 0f
                        modelHeight = 0.01f
                        modelOffsetX = 0f
                        modelOffsetZ = 0f
                    }) { Text("RESET MODEL ADJUSTMENTS", color = Orange, fontSize = 10.sp) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = {
                        placedAnchor?.detach()
                        placedAnchor = null
                        markerSeen = false
                        status = "Reset. Scan the printed SHORAA marker again."
                    },
                    enabled = placedAnchor != null,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black)
                ) {
                    Text("RESET MARKER", fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

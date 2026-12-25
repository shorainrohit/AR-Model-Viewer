package com.shorainrohit.armodelviewer

import android.content.Context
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
import com.google.ar.core.Config
import com.google.ar.core.Frame
import com.google.ar.core.TrackingFailureReason
import com.google.ar.core.TrackingState
import com.google.ar.core.Session
import io.github.sceneview.ar.ARSceneView
import io.github.sceneview.ar.placementHit
import io.github.sceneview.rememberOnGestureListener
import io.github.sceneview.loaders.ModelLoader
import io.github.sceneview.model.ModelInstance
import io.github.sceneview.model.model
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberModelLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.concurrent.atomic.AtomicReference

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
            "Scan a floor or table, tap once to place your model, then walk around it. The model is anchored to the room, not the camera.",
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
                Text("1. Move the phone slowly until detected floor or table planes appear.")
                Text("2. Tap the surface where the model should stand.")
                Text("3. Walk around it. It stays attached to its ARCore world anchor while tracking is maintained.")
                Text("4. Use Reset placement to move it somewhere else.")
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

    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val modelState = rememberLocalModelState(modelLoader, modelFile)
    val latestFrame = remember { AtomicReference<Frame?>(null) }
    val latestSession = remember { AtomicReference<Session?>(null) }
    var placedAnchor by remember { mutableStateOf<Anchor?>(null) }
    var status by remember { mutableStateOf("Move the phone slowly to find a floor or table.") }
    var trackingMessage by remember { mutableStateOf<String?>(null) }

    val latestAnchor by rememberUpdatedState(placedAnchor)
    DisposableEffect(Unit) {
        onDispose {
            latestAnchor?.detach()
            latestFrame.set(null)
            latestSession.set(null)
        }
    }

    val tapListener = rememberOnGestureListener(
        onSingleTapConfirmed = { event, touchedNode ->
            if (touchedNode != null) return@rememberOnGestureListener
            if (modelState !is LocalModelState.Ready) {
                status = "The model is still loading. Try again when it is ready."
                return@rememberOnGestureListener
            }
            val frame = latestFrame.get()
            if (frame == null || frame.camera.trackingState != TrackingState.TRACKING) {
                status = "AR tracking is not ready. Move the phone slowly and try again."
                return@rememberOnGestureListener
            }
            val session = latestSession.get()
            if (session == null) {
                status = "AR session is not ready. Wait for the camera to start tracking."
                return@rememberOnGestureListener
            }
            val hit = placementHit(
                frame,
                event.x,
                event.y,
                instantPlacement = false
            )
            // A session anchor is world-space. HitResult.createAnchor() instead creates an
            // anchor associated with the detected trackable plane.
            val anchor = hit?.let { result ->
                runCatching { session.createAnchor(result.hitPose) }.getOrNull()
            }

            if (anchor != null) {
                placedAnchor?.detach()
                placedAnchor = anchor
                status = "Placed. Walk around the model; it is attached to a world anchor."
            } else {
                status = "No detected surface at that point. Aim at a visible plane and tap again."
            }
        }
    )

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        ARSceneView(
            modifier = Modifier.fillMaxSize(),
            engine = engine,
            modelLoader = modelLoader,
            planeFindingMode = Config.PlaneFindingMode.HORIZONTAL,
            planeRenderer = placedAnchor == null,
            onSessionUpdated = { session, frame ->
                latestSession.set(session)
                latestFrame.set(frame)
                if (frame.camera.trackingState == TrackingState.TRACKING) trackingMessage = null
            },
            onTrackingFailureChanged = { reason: TrackingFailureReason? ->
                trackingMessage = reason?.name?.lowercase()?.replace('_', ' ')
            },
            onSessionFailed = { error ->
                status = "AR session failed: ${error.message ?: error.javaClass.simpleName}"
            },
            onSessionPaused = {
                latestFrame.set(null)
            },
            onGestureListener = tapListener
        ) {
            val ready = modelState as? LocalModelState.Ready
            val anchor = placedAnchor
            if (ready != null && anchor != null) {
                key(anchor) {
                    AnchorNode(anchor = anchor) {
                        // No scaleToUnits, rotation or centerOrigin override: keep the GLB's
                        // own node hierarchy, authored orientation and exported real-world size.
                        ModelNode(
                            modelInstance = ready.instance,
                            autoAnimate = false
                        )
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
                    Text("AR MODEL VIEWER", color = Orange, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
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
                        is LocalModelState.Ready -> "Model ready • Tap a detected surface to place"
                        is LocalModelState.Failed -> "Model could not be loaded"
                    }
                    Text(modelStatus, color = Orange, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(
                        (modelState as? LocalModelState.Failed)?.message ?: trackingMessage ?: status,
                        color = Color.White,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                    if (placedAnchor != null) {
                        Text(
                            "WALK-AROUND TIP: Step back about 1–1.5 m, then move your phone and body sideways in a semicircle. Rotating your wrist in one spot will not show the model's sides.",
                            color = Color(0xFFFFD2B0),
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    } else {
                        Text(
                            "For a stable test, place on a hard floor or rigid table in good light. Avoid beds, cushions and moving fabric.",
                            color = Muted,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = {
                        placedAnchor?.detach()
                        placedAnchor = null
                        status = "Placement reset. Aim at a detected plane and tap."
                    },
                    enabled = placedAnchor != null,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Orange, contentColor = Color.Black)
                ) {
                    Text("RESET PLACEMENT", fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

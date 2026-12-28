package com.dawi.player.ui

import android.util.Log
import android.view.Choreographer
import android.view.Surface
import android.view.TextureView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.filament.Camera
import com.google.android.filament.Colors
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.IndirectLight
import com.google.android.filament.LightManager
import com.google.android.filament.Renderer
import com.google.android.filament.Scene
import com.google.android.filament.Skybox
import com.google.android.filament.SwapChain
import com.google.android.filament.View
import com.google.android.filament.Viewport
import com.google.android.filament.android.DisplayHelper
import com.google.android.filament.android.UiHelper
import com.google.android.filament.gltfio.AssetLoader
import com.google.android.filament.gltfio.FilamentAsset
import com.google.android.filament.gltfio.ResourceLoader
import com.google.android.filament.gltfio.UbershaderProvider
import com.google.android.filament.utils.GestureDetector
import com.google.android.filament.utils.Manipulator
import com.google.android.filament.utils.Utils
import com.google.android.filament.utils.Float3
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer
import kotlin.math.pow

@Composable
fun FilamentChessView(
    assetName: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color(0xFF12101C),
    onReady: () -> Unit = {},
    onError: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val backgroundArgb = backgroundColor.toArgb()
    val textureView = remember { TextureView(context) }
    val initialization = remember {
        try {
            Result.success(ChessRenderState(textureView, lifecycle, backgroundArgb))
        } catch (error: LinkageError) {
            Log.e(TAG, "Filament native libraries could not be loaded.", error)
            Result.failure(error)
        } catch (error: Exception) {
            Log.e(TAG, "Could not initialize the 3D chess renderer.", error)
            Result.failure(error)
        }
    }
    val renderState = initialization.getOrNull()

    AndroidView(
        modifier = modifier,
        factory = { textureView },
        update = { renderState?.setBackgroundColor(backgroundArgb) },
    )

    DisposableEffect(renderState) {
        onDispose { renderState?.destroy() }
    }

    LaunchedEffect(initialization) {
        initialization.exceptionOrNull()?.let { error ->
            onError(error.message ?: "3D renderer could not be initialized.")
        }
    }

    LaunchedEffect(renderState, assetName) {
        val state = renderState ?: return@LaunchedEffect
        try {
            val bytes = withContext(Dispatchers.IO) {
                context.assets.open(assetName).use { it.readBytes() }
            }
            state.loadModel(bytes)
            onReady()
        } catch (error: kotlinx.coroutines.CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.e(TAG, "Could not load chess model asset: $assetName", error)
            onError(error.message ?: "3D model could not be loaded.")
        }
    }
}

private const val TAG = "DAWI_3D"

private fun srgbToLinear(channel: Float): Float =
    if (channel <= 0.04045f) channel / 12.92f
    else ((channel + 0.055f) / 1.055f).pow(2.4f)

private class ChessRenderState(
    private val textureView: TextureView,
    private val lifecycle: Lifecycle,
    backgroundColor: Int,
) {
    private val engine: Engine
    private val renderer: Renderer
    private val scene: Scene
    private val view: View
    private val camera: Camera
    private val cameraEntity: Int
    private val uiHelper: UiHelper
    private val displayHelper: DisplayHelper
    private val materialProvider: UbershaderProvider
    private val assetLoader: AssetLoader
    private val resourceLoader: ResourceLoader
    private val indirectLight: IndirectLight
    private var skybox: Skybox
    private val keyLight: Int
    private val fillLight: Int
    private val rimLight: Int
    private val manipulator: Manipulator
    private val gestureDetector: GestureDetector
    private val choreographer = Choreographer.getInstance()
    private val eye = DoubleArray(3)
    private val target = DoubleArray(3)
    private val up = DoubleArray(3)

    private var swapChain: SwapChain? = null
    private var asset: FilamentAsset? = null
    private var backgroundArgb = backgroundColor
    private var modelScale = 1f
    private var modelCenter = Float3(0f, 0f, 0f)
    private var idleAngle = 0f
    private var spinBoost = 0f
    private var lastFrameNanos = 0L
    private var dragging = false
    private var destroyed = false
    private var resumed = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
    private val transformArray = FloatArray(16)

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (destroyed || !resumed) return
            renderFrame(frameTimeNanos)
            choreographer.postFrameCallback(this)
        }
    }

    private val lifecycleObserver = LifecycleEventObserver { _, event ->
        when (event) {
            Lifecycle.Event.ON_RESUME -> {
                resumed = true
                scheduleFrame()
            }
            Lifecycle.Event.ON_PAUSE -> {
                resumed = false
                choreographer.removeFrameCallback(frameCallback)
            }
            else -> Unit
        }
    }

    init {
        initializeFilament()
        engine = Engine.create()
        renderer = engine.createRenderer()
        scene = engine.createScene()
        cameraEntity = EntityManager.get().create()
        camera = engine.createCamera(cameraEntity)
        view = engine.createView()
        view.scene = scene
        view.camera = camera
        view.blendMode = View.BlendMode.OPAQUE

        val entityManager = EntityManager.get()
        keyLight = entityManager.create()
        fillLight = entityManager.create()
        rimLight = entityManager.create()
        val keyColor = Colors.cct(5_500f)
        val fillColor = Colors.cct(7_500f)
        val rimColor = Colors.cct(6_500f)
        LightManager.Builder(LightManager.Type.SUN)
            .color(keyColor[0], keyColor[1], keyColor[2])
            .intensity(100_000f)
            .direction(-0.45f, -0.8f, -0.55f)
            .castShadows(true)
            .build(engine, keyLight)
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(fillColor[0], fillColor[1], fillColor[2])
            .intensity(18_000f)
            .direction(0.7f, -0.3f, -0.4f)
            .castShadows(false)
            .build(engine, fillLight)
        LightManager.Builder(LightManager.Type.DIRECTIONAL)
            .color(rimColor[0], rimColor[1], rimColor[2])
            .intensity(24_000f)
            .direction(0.1f, -0.35f, 0.9f)
            .castShadows(false)
            .build(engine, rimLight)
        scene.addEntity(keyLight)
        scene.addEntity(fillLight)
        scene.addEntity(rimLight)

        indirectLight = IndirectLight.Builder()
            .irradiance(3, STUDIO_SH)
            .intensity(32_000f)
            .build(engine)
        scene.indirectLight = indirectLight
        skybox = Skybox.Builder()
            .color(
                srgbToLinear(android.graphics.Color.red(backgroundColor) / 255f),
                srgbToLinear(android.graphics.Color.green(backgroundColor) / 255f),
                srgbToLinear(android.graphics.Color.blue(backgroundColor) / 255f),
                1f,
            )
            .build(engine)
        scene.skybox = skybox

        materialProvider = UbershaderProvider(engine)
        assetLoader = AssetLoader(engine, materialProvider, EntityManager.get())
        resourceLoader = ResourceLoader(engine)

        manipulator = Manipulator.Builder()
            .viewport(1024, 1024)
            .targetPosition(0f, 0f, 0f)
            .orbitHomePosition(0f, 0.18f, 4.0f)
            .orbitSpeed(0.005f, 0.005f)
            .panning(false)
            .build(Manipulator.Mode.ORBIT)
        gestureDetector = GestureDetector(textureView, manipulator)
        textureView.setOnTouchListener { _, event ->
            val action = event.actionMasked
            dragging = action != android.view.MotionEvent.ACTION_UP &&
                action != android.view.MotionEvent.ACTION_CANCEL
            if (action == android.view.MotionEvent.ACTION_UP) spinBoost = 0.9f
            gestureDetector.onTouchEvent(event)
            true
        }

        displayHelper = DisplayHelper(textureView.context)
        uiHelper = UiHelper(UiHelper.ContextErrorPolicy.DONT_CHECK)
        uiHelper.renderCallback = object : UiHelper.RendererCallback {
            override fun onNativeWindowChanged(surface: Surface) {
                if (destroyed) return
                swapChain?.let { engine.destroySwapChain(it) }
                swapChain = engine.createSwapChain(surface)
                textureView.display?.let { displayHelper.attach(renderer, it) }
            }

            override fun onDetachedFromSurface() {
                displayHelper.detach()
                swapChain?.let {
                    engine.destroySwapChain(it)
                    engine.flushAndWait()
                }
                swapChain = null
            }

            override fun onResized(width: Int, height: Int) {
                if (destroyed || width <= 0 || height <= 0) return
                view.viewport = Viewport(0, 0, width, height)
                manipulator.setViewport(width, height)
                camera.setLensProjection(35.0, width.toDouble() / height.toDouble(), 0.05, 100.0)
            }
        }
        uiHelper.attachTo(textureView)
        lifecycle.addObserver(lifecycleObserver)
        scheduleFrame()
    }

    fun setBackgroundColor(argb: Int) {
        if (destroyed || argb == backgroundArgb) return
        backgroundArgb = argb
        val replacement = Skybox.Builder()
            .color(
                srgbToLinear(android.graphics.Color.red(argb) / 255f),
                srgbToLinear(android.graphics.Color.green(argb) / 255f),
                srgbToLinear(android.graphics.Color.blue(argb) / 255f),
                1f,
            )
            .build(engine)
        scene.skybox = null
        engine.destroySkybox(skybox)
        skybox = replacement
        scene.skybox = skybox
    }

    fun loadModel(bytes: ByteArray) {
        if (destroyed) return
        asset?.let { previous ->
            scene.removeEntities(previous.entities)
            assetLoader.destroyAsset(previous)
        }
        asset = null
        val loaded = assetLoader.createAsset(ByteBuffer.wrap(bytes))
        if (loaded == null) {
            Log.e(TAG, "Filament could not parse the chess model asset.")
            throw IllegalStateException("3D model could not be parsed.")
        }
        resourceLoader.loadResources(loaded)
        loaded.releaseSourceData()
        scene.addEntities(loaded.entities)
        val box = loaded.boundingBox
        modelCenter = Float3(box.center[0], box.center[1], box.center[2])
        val maxExtent = 2f * maxOf(box.halfExtent[0], box.halfExtent[1], box.halfExtent[2])
        modelScale = if (maxExtent > 0f) 2f / maxExtent else 1f
        asset = loaded
        idleAngle = 0f
        spinBoost = 0f
        applyModelTransform()
        Log.d(TAG, "Chess model loaded: ${loaded.entities.size} entities, scale=$modelScale")
    }

    private fun applyModelTransform() {
        val current = asset ?: return
        val transformManager = engine.transformManager
        val instance = transformManager.getInstance(current.root)
        if (instance == 0) return
        val s = modelScale
        val cos = kotlin.math.cos(idleAngle)
        val sin = kotlin.math.sin(idleAngle)
        val cx = modelCenter.x
        val cy = modelCenter.y
        val cz = modelCenter.z
        val m = transformArray
        m[0] = s * cos; m[1] = 0f; m[2] = -s * sin; m[3] = 0f
        m[4] = 0f; m[5] = s; m[6] = 0f; m[7] = 0f
        m[8] = s * sin; m[9] = 0f; m[10] = s * cos; m[11] = 0f
        m[12] = -s * (cos * cx + sin * cz)
        m[13] = -s * cy
        m[14] = -s * (-sin * cx + cos * cz)
        m[15] = 1f
        transformManager.setTransform(instance, m)
    }

    private fun renderFrame(frameTimeNanos: Long) {
        val chain = swapChain ?: return
        if (!uiHelper.isReadyToRender) return
        val deltaSeconds = if (lastFrameNanos == 0L) 0f
        else ((frameTimeNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
        lastFrameNanos = frameTimeNanos
        if (!dragging && asset != null) {
            idleAngle += deltaSeconds * (IDLE_SPIN_SPEED + spinBoost)
            spinBoost *= kotlin.math.exp(-deltaSeconds * 2.2f)
            if (spinBoost < 0.001f) spinBoost = 0f
            applyModelTransform()
        }
        manipulator.getLookAt(eye, target, up)
        camera.lookAt(eye[0], eye[1], eye[2], target[0], target[1], target[2], up[0], up[1], up[2])
        try {
            if (renderer.beginFrame(chain, frameTimeNanos)) {
                renderer.render(view)
                renderer.endFrame()
            }
        } catch (error: RuntimeException) {
            Log.e(TAG, "Filament frame rendering failed.", error)
        }
    }

    private fun scheduleFrame() {
        if (!destroyed && resumed) {
            choreographer.removeFrameCallback(frameCallback)
            choreographer.postFrameCallback(frameCallback)
        }
    }

    fun destroy() {
        if (destroyed) return
        destroyed = true
        lifecycle.removeObserver(lifecycleObserver)
        choreographer.removeFrameCallback(frameCallback)
        textureView.setOnTouchListener(null)
        runCatching { uiHelper.detach() }.onFailure { Log.e(TAG, "UiHelper detach failed.", it) }
        runCatching { displayHelper.detach() }.onFailure { Log.e(TAG, "DisplayHelper detach failed.", it) }
        asset?.let { current ->
            runCatching { scene.removeEntities(current.entities) }
            runCatching { assetLoader.destroyAsset(current) }
        }
        asset = null
        runCatching { resourceLoader.evictResourceData() }
        runCatching { resourceLoader.destroy() }.onFailure { Log.e(TAG, "ResourceLoader destroy failed.", it) }
        runCatching { assetLoader.destroy() }
        runCatching { materialProvider.destroyMaterials() }
        runCatching { materialProvider.destroy() }
        runCatching {
            scene.indirectLight = null
            engine.destroyIndirectLight(indirectLight)
        }
        runCatching {
            scene.skybox = null
            engine.destroySkybox(skybox)
        }
        listOf(keyLight, fillLight, rimLight).forEach { light ->
            runCatching { scene.removeEntity(light) }
            runCatching { engine.destroyEntity(light) }
        }
        runCatching { engine.destroyScene(scene) }
        runCatching { engine.destroyView(view) }
        runCatching { engine.destroyCameraComponent(cameraEntity) }
        runCatching { EntityManager.get().destroy(cameraEntity) }
        runCatching { engine.destroyRenderer(renderer) }
        runCatching { engine.destroy() }.onFailure { Log.e(TAG, "Engine destroy failed.", it) }
        Log.d(TAG, "Chess renderer released.")
    }

    companion object {
        private const val IDLE_SPIN_SPEED = 0.25f
        private val STUDIO_SH = floatArrayOf(
            0.42f, 0.42f, 0.46f,
            0.18f, 0.18f, 0.20f,
            0.06f, 0.06f, 0.07f,
            0.10f, 0.10f, 0.11f,
            0.03f, 0.03f, 0.03f,
            0.02f, 0.02f, 0.02f,
            0.04f, 0.04f, 0.04f,
            0.02f, 0.02f, 0.02f,
            0.03f, 0.03f, 0.03f,
        )
    }
}

private object FilamentInitializer {
    @Volatile
    private var initialized = false

    @Synchronized
    fun initialize() {
        if (initialized) return
        try {
            Utils.init()
            initialized = true
        } catch (error: LinkageError) {
            Log.e(TAG, "Filament JNI initialization failed.", error)
            throw error
        } catch (error: RuntimeException) {
            Log.e(TAG, "Filament initialization failed.", error)
            throw error
        }
    }
}

internal fun initializeFilament() = FilamentInitializer.initialize()

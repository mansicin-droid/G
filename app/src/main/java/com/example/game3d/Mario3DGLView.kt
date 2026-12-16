package com.example.game3d

import android.opengl.GLSurfaceView
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.CameraMode
import com.example.model.HeroAvatar
import com.example.model.HeroCostume

@Composable
fun Mario3DViewport(
    simulation: GameSimulation,
    selectedHero: HeroAvatar,
    selectedCostume: HeroCostume,
    yusufFaceVersion: Int,
    salihaFaceVersion: Int,
    cameraMode: CameraMode,
    onHudTick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val renderer = remember(simulation) {
        Mario3DRenderer(
            context = context,
            simulation = simulation,
            onHudUpdate = onHudTick
        )
    }

    LaunchedEffect(selectedHero) {
        renderer.activeHero = selectedHero
    }

    LaunchedEffect(selectedCostume) {
        renderer.activeCostume = selectedCostume
    }

    LaunchedEffect(yusufFaceVersion, salihaFaceVersion) {
        renderer.yusufFaceVersion = yusufFaceVersion
        renderer.salihaFaceVersion = salihaFaceVersion
    }

    LaunchedEffect(cameraMode) {
        renderer.cameraMode = cameraMode
        renderer.resetCameraAdjustments()
    }

    val glSurfaceView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(2)
            try {
                setEGLConfigChooser(8, 8, 8, 8, 24, 0)
            } catch (_: IllegalArgumentException) {
                setEGLConfigChooser(8, 8, 8, 8, 16, 0)
            }
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    DisposableEffect(lifecycleOwner, glSurfaceView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glSurfaceView.onResume()
                Lifecycle.Event.ON_PAUSE -> glSurfaceView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glSurfaceView.onPause()
        }
    }

    Box(
        modifier = modifier
            .pointerInput(renderer) {
                detectTransformGestures { _, pan, zoom, _ ->
                    renderer.adjustCamera(pan.x, pan.y)
                    renderer.adjustZoom(zoom)
                }
            }
            .pointerInput(renderer) {
                detectTapGestures(
                    onDoubleTap = { renderer.resetCameraAdjustments() }
                )
            }
    ) {
        AndroidView(
            factory = { glSurfaceView },
            modifier = Modifier.fillMaxSize()
        )
    }
}

package com.example.game.engine

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.abs

/**
 * High-responsiveness GLSurfaceView host with immediate single-gesture swipe recognition
 * (triggers as soon as finger drag crosses swipe threshold without waiting for finger lift).
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun RunnerGlSurfaceView(
    simulation: GameSimulation,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val glView = remember(context, simulation) {
        GameGlSurfaceView(context, simulation)
    }

    DisposableEffect(lifecycleOwner, glView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glView.onResume()
                Lifecycle.Event.ON_PAUSE -> glView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glView.onPause()
        }
    }

    AndroidView(
        factory = { glView },
        modifier = modifier
    )
}

@SuppressLint("ViewConstructor")
private class GameGlSurfaceView(
    context: Context,
    private val simulation: GameSimulation
) : GLSurfaceView(context) {

    private var downX = 0f
    private var downY = 0f
    private var gestureHandled = false
    private val swipeThresholdPx = 36f * resources.displayMetrics.density

    init {
        setEGLContextClientVersion(2)
        setRenderer(RunnerGlRenderer(simulation))
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                gestureHandled = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!gestureHandled) {
                    val dx = event.x - downX
                    val dy = event.y - downY
                    if (abs(dx) > swipeThresholdPx || abs(dy) > swipeThresholdPx) {
                        gestureHandled = true
                        if (abs(dx) > abs(dy)) {
                            if (dx > 0f) simulation.swipeRight() else simulation.swipeLeft()
                        } else {
                            if (dy < 0f) simulation.swipeUp() else simulation.swipeDown()
                        }
                    }
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}

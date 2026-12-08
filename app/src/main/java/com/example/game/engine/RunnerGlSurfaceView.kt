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
import com.example.game.model.GameScreen
import kotlin.math.abs

/**
 * High-responsiveness GLSurfaceView host with single- and chained-swipe recognition
 * guarded to active PLAYING state so menu gestures never shift lanes unintentionally.
 */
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
    private val swipeThresholdPx = 34f * resources.displayMetrics.density

    init {
        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true
        setRenderer(RunnerGlRenderer(simulation))
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (simulation.screen != GameScreen.PLAYING) {
            return false
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.x
                downY = event.y
                gestureHandled = false
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - downX
                val dy = event.y - downY
                if (!gestureHandled && (abs(dx) > swipeThresholdPx || abs(dy) > swipeThresholdPx)) {
                    gestureHandled = true
                    if (abs(dx) > abs(dy)) {
                        if (dx > 0f) simulation.swipeRight() else simulation.swipeLeft()
                    } else {
                        if (dy < 0f) simulation.swipeUp() else simulation.swipeDown()
                    }
                    // Re-anchor origin so player can chain a second quick swipe (e.g. Left then Up) without lifting
                    downX = event.x
                    downY = event.y
                } else if (gestureHandled && (abs(dx) > swipeThresholdPx * 1.35f || abs(dy) > swipeThresholdPx * 1.35f)) {
                    if (abs(dx) > abs(dy)) {
                        if (dx > 0f) simulation.swipeRight() else simulation.swipeLeft()
                    } else {
                        if (dy < 0f) simulation.swipeUp() else simulation.swipeDown()
                    }
                    downX = event.x
                    downY = event.y
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!gestureHandled) {
                    performClick()
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}

package com.diyf1wheel.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.view.Surface
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import com.diyf1wheel.engine

/** Full-screen landscape racing controller. Input is only "live" while this screen is in front. */
class DriveActivity : Activity() {
    private lateinit var view: DriveView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        view = DriveView(this, engine)
        setContentView(view)
        hideSystemBars()
    }

    @Suppress("DEPRECATION")
    private fun hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let {
                it.hide(WindowInsets.Type.systemBars())
                it.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN)
        }
    }

    override fun onResume() {
        super.onResume()
        engine.acquire()
        view.reloadSettings()
        engine.setDriving(true)
        view.post { lockToCurrentSide() }
    }

    /**
     * The manifest's sensorLandscape picks whichever landscape side the phone is held in, but
     * it ignores Android's rotation lock and would flip the screen 180° in the middle of a
     * multi-turn steer. Once the screen is up, lock it to the side it is on.
     */
    @Suppress("DEPRECATION")
    private fun lockToCurrentSide() {
        val rotation = (if (Build.VERSION.SDK_INT >= 30) display else windowManager.defaultDisplay)
            ?.rotation ?: return
        requestedOrientation = if (rotation == Surface.ROTATION_270)
            ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
        else ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
    }

    override fun onPause() {
        view.releaseAll()
        engine.setDriving(false)
        engine.release()
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars() else view.releaseAll()  // e.g. notification shade pulled down
    }
}

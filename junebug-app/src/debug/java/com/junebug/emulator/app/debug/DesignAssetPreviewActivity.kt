package com.junebug.emulator.app.debug

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import com.junebug.emulator.R

/** Minimal debug-only surface for capturing Junebug's original logo artwork. */
class DesignAssetPreviewActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(24, 34, 53)
        window.navigationBarColor = Color.rgb(24, 34, 53)
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE

        val canvas = FrameLayout(this).apply {
            setBackgroundColor(Color.rgb(24, 34, 53))
        }
        val logo = ImageView(this).apply {
            setImageResource(R.drawable.junebug_brand_header)
            contentDescription = "Junebug logo"
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        canvas.addView(
            logo,
            FrameLayout.LayoutParams(dp(330), dp(78), Gravity.CENTER),
        )
        setContentView(canvas)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}

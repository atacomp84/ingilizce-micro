package com.ingilizce.mikro.widget

import android.app.Activity
import android.os.Build
import android.os.Bundle

/**
 * Invisible, instantly closing screen that receives widget button taps.
 * Phones that block background messages to sleeping apps still let the user open an activity,
 * so taps always arrive.
 */
class WidgetActionActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val action = intent?.action
        if (action != null) {
            LearnWidget.handleTap(applicationContext, action, intent.getStringExtra(LearnWidget.EXTRA_ID))
        }
        finish()
        if (Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }
}

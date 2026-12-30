package cz.kubav.darkroomtimer

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.KeyEvent
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cz.kubav.darkroomtimer.core.KeyGate
import cz.kubav.darkroomtimer.core.KeyKind
import cz.kubav.darkroomtimer.ui.DarkroomRoot
import cz.kubav.darkroomtimer.ui.MainViewModel
import cz.kubav.darkroomtimer.ui.Overlay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val model: MainViewModel by viewModels {
        viewModelFactory {
            initializer { MainViewModel((application as DarkroomApp).container) }
        }
    }
    private val keys = KeyGate()

    override fun onCreate(savedInstanceState: Bundle?) {
        val black = SystemBarStyle.dark(android.graphics.Color.BLACK)
        enableEdgeToEdge(statusBarStyle = black, navigationBarStyle = black)
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.isHapticFeedbackEnabled = false
        window.decorView.isSoundEffectsEnabled = false
        window.decorView.defaultFocusHighlightEnabled = false
        hideSystemBars()
        lifecycleScope.launch {
            model.settings.filterNotNull().map { it.brightness }.distinctUntilChanged().collect { applyBrightness() }
        }
        // With anything focusable, Android swallows the first ENTER after a touch just to leave
        // touch mode, and a STOP would be lost.
        findViewById<ViewGroup>(android.R.id.content).descendantFocusability =
            ViewGroup.FOCUS_BLOCK_DESCENDANTS
        setContent { DarkroomRoot(model) }
    }

    override fun onStart() {
        super.onStart()
        model.setForeground(true)
    }

    override fun onResume() {
        super.onResume()
        applyBrightness()
        model.setVisible(true)
    }

    // onStop can come seconds later, too late for a lamp over open paper.
    override fun onPause() {
        model.setVisible(false)
        super.onPause()
    }

    override fun onStop() {
        model.setForeground(false)
        super.onStop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        hideSystemBars()
        applyBrightness()
    }

    /**
     * Overrides the brightness for this window only; the phone's own brightness and its adaptive
     * mode stay as they are. Repeated on resume and focus in case the system dropped the value.
     */
    private fun applyBrightness() {
        val value = model.settings.value?.brightness ?: return
        window.attributes = window.attributes.apply { screenBrightness = value.coerceIn(0.01f, 1.0f) }
    }

    private fun hideSystemBars() {
        WindowCompat.getInsetsController(window, window.decorView).run {
            systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Public Android API; lint misreads the library-internal override in androidx.core.
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val kind = when (event.keyCode) {
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER,
            KeyEvent.KEYCODE_SPACE,
            -> KeyKind.TRIGGER
            KeyEvent.KEYCODE_VOLUME_UP,
            KeyEvent.KEYCODE_VOLUME_DOWN,
            KeyEvent.KEYCODE_VOLUME_MUTE,
            -> KeyKind.VOLUME
            else -> KeyKind.OTHER
        }
        val decision = keys.onKey(
            kind = kind,
            isDown = event.action == KeyEvent.ACTION_DOWN,
            repeatCount = event.repeatCount,
            nowMs = event.eventTime,
            // STOP must work even above an open panel.
            triggersEnabled = model.screen.value.overlay == Overlay.NONE || model.canStop,
            volumeKeysTrigger = model.settings.value?.volumeKeys == true,
        )
        if (decision.trigger) model.trigger()
        if (decision.release) model.releaseDev()
        return decision.consume || super.dispatchKeyEvent(event)
    }
}

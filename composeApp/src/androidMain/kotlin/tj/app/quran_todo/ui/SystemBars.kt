package tj.app.quran_todo.ui

import android.os.Build
import android.view.Window
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat

/**
 * Edge-to-edge without androidx.activity's enableEdgeToEdge(): that helper calls Window.setStatusBarColor,
 * Window.setNavigationBarColor and LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES on older Android versions,
 * which Google Play reports as APIs not supported on Android 15.
 * Transparent bars and the cutout mode come from the window theme (values/, values-v27/, values-v29/),
 * so no code here touches bar colours.
 */
internal object SystemBars {

    /** Lets the app draw under the status and navigation bars. Call before setContent. */
    fun enable(window: Window) {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Otherwise 3-button navigation gets a grey contrast scrim outside the app palette.
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
    }

    /** Light icons on a dark bar background and dark icons on a light one. */
    fun setIcons(window: Window, statusDark: Boolean, navigationDark: Boolean) {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !statusDark
            isAppearanceLightNavigationBars = !navigationDark
        }
    }
}

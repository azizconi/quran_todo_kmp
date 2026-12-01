package tj.app.quran_todo.ui.navigation

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Opens the screen "Wallpaper" (`Dest.Wallpaper`, Android parity P7.2) on an ayah: given the surah and the ayah. The app root provides it;
 * the ayah sheet shows its "Wallpaper" row only where there is one (the previews and tests have none).
 */
val LocalWallpaperOpener = staticCompositionLocalOf<((surah: Int, ayah: Int) -> Unit)?> { null }

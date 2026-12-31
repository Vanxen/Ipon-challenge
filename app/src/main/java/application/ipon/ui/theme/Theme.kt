package application.ipon.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Dark = darkColorScheme(primary = Color(0xFF2FD69A), onPrimary = Color(0xFF00291A), background = Color(0xFF0E1614), surface = Color(0xFF0E1614),
    surfaceContainerHighest = Color(0xFF192522), surfaceContainer = Color(0xFF15201D), secondaryContainer = Color(0xFF1F4738))
private val Light = lightColorScheme(primary = Color(0xFF00734E), background = Color(0xFFF5F9F7), surface = Color(0xFFF5F9F7),
    surfaceContainerHighest = Color(0xFFFFFFFF), surfaceContainer = Color(0xFFE8F1ED), secondaryContainer = Color(0xFFCDEBDD))

@Composable
fun IponTheme(dark: Boolean, content: @Composable () -> Unit) = MaterialTheme(colorScheme = if (dark) Dark else Light, content = content)

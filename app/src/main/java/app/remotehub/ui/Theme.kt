// Mac 앱의 청록색을 바탕으로, 밝은 화면과 어두운 화면의 색을 한곳에 둡니다.
package app.remotehub.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = Color(0xFF006D77),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC3F0F3),
    onPrimaryContainer = Color(0xFF00363B),
    secondary = Color(0xFF56636B),
    secondaryContainer = Color(0xFFDFE7EB),
    onSecondaryContainer = Color(0xFF27343C),
    tertiary = Color(0xFF825500),
    tertiaryContainer = Color(0xFFFFE3A2),
    onTertiaryContainer = Color(0xFF442C00),
    background = Color(0xFFF3F6F7),
    onBackground = Color(0xFF17272E),
    surface = Color.White,
    onSurface = Color(0xFF17272E),
    surfaceVariant = Color(0xFFE7EEF1),
    onSurfaceVariant = Color(0xFF52646D),
    outline = Color(0xFF74868B),
    outlineVariant = Color(0xFFD8E1E4),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7EDAE0),
    onPrimary = Color(0xFF00363B),
    primaryContainer = Color(0xFF005159),
    onPrimaryContainer = Color(0xFFA4F1F5),
    secondary = Color(0xFFC0CBD1),
    secondaryContainer = Color(0xFF334148),
    onSecondaryContainer = Color(0xFFE2EAF0),
    tertiary = Color(0xFFF6C657),
    tertiaryContainer = Color(0xFF574100),
    onTertiaryContainer = Color(0xFFFFE3A2),
    background = Color(0xFF0F1519),
    onBackground = Color(0xFFE1EAEE),
    surface = Color(0xFF192126),
    onSurface = Color(0xFFE1EAEE),
    surfaceVariant = Color(0xFF28343B),
    onSurfaceVariant = Color(0xFFB8C6CC),
    outline = Color(0xFF82949B),
    outlineVariant = Color(0xFF35454D),
)

/** 시스템의 밝기 설정을 따라 모든 화면에 같은 색과 모서리를 씁니다. */
@Composable
fun RemoteHubTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(18.dp),
            large = RoundedCornerShape(26.dp),
        ),
        content = content,
    )
}

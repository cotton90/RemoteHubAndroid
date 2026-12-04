// Mac 창의 바탕과 타일 색을 함께 두어 폰에서도 같은 인상을 유지합니다.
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
    primary = Color(0xFF007AFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8F1FF),
    onPrimaryContainer = Color(0xFF0059BA),
    secondary = Color(0xFF6E6E73),
    secondaryContainer = Color(0xFFF2F2F4),
    onSecondaryContainer = Color(0xFF29292D),
    tertiary = Color(0xFF825500),
    tertiaryContainer = Color(0xFFFFE3A2),
    onTertiaryContainer = Color(0xFF442C00),
    background = Color.White,
    onBackground = Color(0xFF242426),
    surface = Color.White,
    onSurface = Color(0xFF242426),
    surfaceVariant = Color(0xFFF2F2F4),
    onSurfaceVariant = Color(0xFF77777C),
    outline = Color(0xFFB0B0B5),
    outlineVariant = Color(0xFFE4E4E8),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF409CFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF192D47),
    onPrimaryContainer = Color(0xFFABD2FF),
    secondary = Color(0xFFAAAAAF),
    secondaryContainer = Color(0xFF29292D),
    onSecondaryContainer = Color(0xFFE4E4E8),
    tertiary = Color(0xFFF6C657),
    tertiaryContainer = Color(0xFF574100),
    onTertiaryContainer = Color(0xFFFFE3A2),
    background = Color(0xFF18181B),
    onBackground = Color(0xFFF2F2F5),
    surface = Color(0xFF18181B),
    onSurface = Color(0xFFF2F2F5),
    surfaceVariant = Color(0xFF252529),
    onSurfaceVariant = Color(0xFFA0A0A6),
    outline = Color(0xFF66666B),
    outlineVariant = Color(0xFF38383D),
)

/** Mac의 명령별 색을 테마와 관계없이 유지합니다. */
internal object TileColors {
    val Remote = Color(0xFF007AFF)
    val Nas = Color(0xFF2AC84D)
    val Monitor = Color(0.36f, 0.40f, 0.52f)
    val LightsOn = Color(0.93f, 0.66f, 0.14f)
    val LightsOff = Color(0.30f, 0.33f, 0.42f)
    val Lock = Color(0.85f, 0.62f, 0.18f)
    val Sleep = Color(0xFF6355F5)
    val Restart = Color(0xFFFF9022)
    val Shutdown = Color(0.90f, 0.26f, 0.24f)
}

/** 시스템의 밝기 설정을 따라 모든 화면에 같은 색과 모서리를 씁니다. */
@Composable
fun RemoteHubTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        shapes = Shapes(
            small = RoundedCornerShape(8.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(18.dp),
        ),
        content = content,
    )
}

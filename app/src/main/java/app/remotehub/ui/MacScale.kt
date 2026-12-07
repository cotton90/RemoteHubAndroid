// Mac 창에서 잰 치수를 폰 화면 크기에 맞게 같은 비율로 키웁니다.
package app.remotehub.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Mac 앱 창(가로 410pt)의 치수. 폰에서도 이 비율을 그대로 씁니다. */
internal object Mac {
    const val Content = 362f      // 타일 줄의 가로 (창 양옆 여백 24pt를 뺀 값)
    const val Monitor = 184f      // 모니터 그림
    const val MonitorGap = 26f    // 모니터와 바로가기 사이
    const val Tile = 54f          // 바로가기 타일
    const val TileGap = 10f
    const val TileRadius = 14f
    const val Wave = 44f          // 물결 장식의 높이
    const val ActionHeight = 62f  // 아래 명령 타일
    const val ActionGap = 6f
    const val ActionRadius = 14f
    const val ActionIcon = 26f
    /** 모니터 + 물결 + 타일 두 줄 + 사이 간격을 합친 높이 */
    const val BoardHeight = 400f
}

/** 지금 화면에서 Mac 치수 1pt가 몇 dp인지 */
internal val LocalMacScale = compositionLocalOf { 1f }

/** Mac에서의 길이(pt)를 이 화면의 길이로 바꿉니다. */
@Composable
internal fun mac(points: Float): Dp = (points * LocalMacScale.current).dp

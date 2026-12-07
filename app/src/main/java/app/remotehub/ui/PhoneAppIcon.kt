// 폰에 설치된 앱의 아이콘을 그대로 가져와, Mac의 앱 아이콘 타일처럼 보여 줍니다.
package app.remotehub.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap

/** 패키지 이름으로 그 앱의 아이콘을 찾습니다. 설치되어 있지 않으면 null */
@Composable
internal fun rememberPhoneAppIcon(packageName: String): ImageBitmap? {
    val context = LocalContext.current
    return remember(packageName) {
        runCatching { context.packageManager.getApplicationIcon(packageName).toBitmap(192, 192).asImageBitmap() }.getOrNull()
    }
}

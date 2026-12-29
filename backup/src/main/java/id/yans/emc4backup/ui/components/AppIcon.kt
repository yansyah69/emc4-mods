package id.yans.emc4backup.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import id.yans.emc4backup.data.BackupEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AppIcon(
    packageName: String,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    labelHint: String = ""
) {
    val context = LocalContext.current
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, packageName) {
        value = withContext(Dispatchers.IO) {
            loadIcon(context.packageManager.getApplicationIconSafe(packageName))
        }
    }
    val shape = RoundedCornerShape(12.dp)
    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = labelHint.ifBlank { packageName },
            modifier = modifier
                .size(size)
                .clip(shape)
        )
    } else {
        val letter = labelHint.ifBlank { BackupEngine.appLabel(context, packageName) }
            .trim()
            .firstOrNull()
            ?.uppercaseChar()
            ?.toString()
            ?: "?"
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(MiuixTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Text(letter, style = MiuixTheme.textStyles.body1)
        }
    }
}

private fun android.content.pm.PackageManager.getApplicationIconSafe(packageName: String): Drawable? {
    if (packageName.isBlank()) return null
    return try {
        getApplicationIcon(packageName)
    } catch (_: Exception) {
        null
    }
}

private fun loadIcon(drawable: Drawable?): androidx.compose.ui.graphics.ImageBitmap? {
    if (drawable == null) return null
    return try {
        drawable.toBitmap(96, 96).asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

package cz.skeleton.notepad.ui

import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext
import cz.skeleton.notepad.security.findActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Zakáže screenshoty a náhled v přepínači aplikací, dokud je aspoň jedna
 * "secure" obrazovka v kompozici (list i editor soukromých poznámek).
 */
private var secureScreenCount = 0

@Composable
fun SecureScreen() {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val window = context.findActivity()?.window
        secureScreenCount++
        window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose {
            secureScreenCount--
            if (secureScreenCount <= 0) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
    }
}

fun formatDate(timestamp: Long): String =
    SimpleDateFormat("d. M. HH:mm", Locale.getDefault()).format(Date(timestamp))

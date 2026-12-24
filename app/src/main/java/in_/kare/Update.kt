package in_.kare

import android.content.Intent
import android.net.Uri
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val RELEASES = "https://github.com/chida9347/KARE-Samaya/releases/latest"

fun isNewer(latest: String, installed: String): Boolean {
  fun parts(v: String) = v.removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
  val a = parts(latest); val b = parts(installed)
  for (i in 0 until maxOf(a.size, b.size)) {
    val d = a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 }
    if (d != 0) return d > 0
  }
  return false
}

/** The latest-release page redirects to .../tag/vX.Y. Returns null when offline. */
private fun latestTag(): String? = runCatching {
  val c = URL(RELEASES).openConnection() as HttpURLConnection
  c.instanceFollowRedirects = false; c.connectTimeout = 5000; c.readTimeout = 5000
  try { c.getHeaderField("Location")?.takeIf { "/tag/" in it }?.substringAfterLast("/tag/") }
  finally { c.disconnect() }
}.getOrNull()

@Composable fun UpdatePrompt() {
  val context = LocalContext.current
  var tag by remember { mutableStateOf<String?>(null) }
  LaunchedEffect(Unit) {
    val installed = context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: return@LaunchedEffect
    tag = withContext(Dispatchers.IO) { latestTag() }?.takeIf { isNewer(it, installed) }
  }
  tag?.let { v -> AlertDialog(onDismissRequest = { tag = null },
    title = { Text("Update available") },
    text = { Text("KARE Samaya ${v.removePrefix("v")} is ready. Install it over this app to keep your attendance.") },
    confirmButton = { TextButton({
      runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("$RELEASES/download/app-release.apk"))) }
      tag = null }) { Text("Update") } },
    dismissButton = { TextButton({ tag = null }) { Text("Later") } }) }
}

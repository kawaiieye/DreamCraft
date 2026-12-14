package com.kawaiieye.dreamcraft

import android.content.*
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

const val VERSION = "0.1.1"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { Home() } } }
    }
}

fun saveToDownloads(context: Context, file: File): String {
    if (Build.VERSION.SDK_INT >= 29) {
        val values = ContentValues().apply {
            put(MediaStore.Downloads.DISPLAY_NAME, file.name)
            put(MediaStore.Downloads.MIME_TYPE, "application/octet-stream")
            put(MediaStore.Downloads.RELATIVE_PATH, "Download/DreamCraft")
            put(MediaStore.Downloads.IS_PENDING, 1)
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: return "Downloads save failed"
        context.contentResolver.openOutputStream(uri)?.use { out -> file.inputStream().use { it.copyTo(out) } }
        values.clear(); values.put(MediaStore.Downloads.IS_PENDING, 0)
        context.contentResolver.update(uri, values, null, null)
        return "Downloads/DreamCraft/${file.name}"
    }
    val dir = File(context.getExternalFilesDir(null), "DreamCraft").apply { mkdirs() }
    val dest = File(dir, file.name); file.copyTo(dest, overwrite = true); return dest.absolutePath
}

fun openInMinecraft(context: Context, file: File): String {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val mimes = listOf("application/octet-stream", "application/x-minecraft-addon", "application/zip")
    // 1) Explicit Minecraft package, ACTION_VIEW (Minecraft registers VIEW for .mcaddon, not SEND)
    for (mime in mimes) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                setPackage("com.mojang.minecraftpe")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                clipData = ClipData.newRawUri(file.name, uri)
            }
            context.startActivity(intent); return "Opened Minecraft directly ($mime). If import prompt appears, tap Import."
        } catch (e: Exception) { /* try next */ }
    }
    // 2) Generic VIEW chooser
    for (mime in mimes) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                clipData = ClipData.newRawUri(file.name, uri)
            }
            context.startActivity(Intent.createChooser(intent, "Open .mcaddon with")); return "Choose Minecraft in the list."
        } catch (e: Exception) { /* try next */ }
    }
    // 3) Share fallback
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "application/octet-stream"; putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        clipData = ClipData.newRawUri(file.name, uri)
    }
    context.startActivity(Intent.createChooser(send, "Share .mcaddon"))
    return "Minecraft didn't answer directly. File saved in Downloads/DreamCraft — open it from Files and choose Minecraft."
}

@Composable
fun Home() {
    val context = LocalContext.current
    var status by remember { mutableStateOf("Phase 1: starter quadruped, export proof first.") }
    var updating by remember { mutableStateOf(false) }
    val project = StarterQuadruped.project
    LazyColumn(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("DreamCraft", style = MaterialTheme.typography.headlineLarge)
            Text("Version $VERSION · Mob builder first · updateable through GitHub")
            Spacer(Modifier.height(8.dp)); Text(status)
        }
        item { Text(project.name, style = MaterialTheme.typography.titleLarge) }
        items(project.bones) { bone ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(bone.name, style = MaterialTheme.typography.titleMedium)
                    Text("parent: ${bone.parent ?: "none"} · cubes: ${bone.cubes.size}")
                }
            }
        }
        item {
            Button(onClick = {
                runCatching {
                    val file = Exporter.exportMcaddon(context)
                    val saved = saveToDownloads(context, file)
                    status = "Saved $saved (${file.length()} bytes). Opening Minecraft…"
                    status = openInMinecraft(context, file) + "\nSaved: $saved"
                }.onFailure { status = "Export failed: ${it.message}. File may still be in Downloads/DreamCraft." }
            }, modifier = Modifier.fillMaxWidth()) { Text("Export .mcaddon to Minecraft") }
        }
        item {
            OutlinedButton(onClick = {
                updating = true; status = "Checking GitHub for update…"
                thread {
                    try {
                        val conn = URL("https://api.github.com/repos/kawaiieye/DreamCraft/releases/latest")
                            .openConnection() as HttpURLConnection
                        conn.setRequestProperty("Accept", "application/vnd.github+json")
                        if (conn.responseCode == 404) {
                            status = "No release published yet (installed $VERSION). A v* tag on GitHub publishes the update APK; until then use Actions artifact."
                            updating = false; return@thread
                        }
                        val json = JSONObject(conn.inputStream.bufferedReader().readText())
                        val tag = json.optString("tag_name").removePrefix("v")
                        val assets = json.optJSONArray("assets")
                        var apkUrl: String? = null
                        if (assets != null) for (i in 0 until assets.length()) {
                            val a = assets.getJSONObject(i)
                            if (a.optString("name").endsWith(".apk")) apkUrl = a.optString("browser_download_url")
                        }
                        if (apkUrl == null) { status = "Release $tag has no APK asset yet."; updating = false; return@thread }
                        if (tag == VERSION) { status = "You're on latest release $VERSION."; updating = false; return@thread }
                        status = "Downloading DreamCraft $tag…"
                        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
                        val apk = File(dir, "dreamcraft-$tag.apk")
                        val dl = URL(apkUrl).openConnection() as HttpURLConnection
                        dl.instanceFollowRedirects = true
                        val total = dl.contentLengthLong
                        dl.inputStream.use { input ->
                            apk.outputStream().use { out ->
                                val buf = ByteArray(64 * 1024); var done = 0L; var n: Int
                                while (input.read(buf).also { n = it } > 0) {
                                    out.write(buf, 0, n); done += n
                                    if (total > 0) status = "Downloading $tag… ${done * 100 / total}%"
                                }
                            }
                        }
                        status = "Downloaded $tag. Tap Install in the system prompt — your data stays (same signing)."
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", apk)
                        val install = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, "application/vnd.android.package-archive")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                            clipData = ClipData.newRawUri(apk.name, uri)
                        }
                        context.startActivity(install)
                    } catch (e: Exception) {
                        status = "Update failed: ${e.message}. Check connection, or open GitHub releases below."
                    } finally { updating = false }
                }
            }, modifier = Modifier.fillMaxWidth(), enabled = !updating) { Text(if (updating) "Updating…" else "Check for update / Install") }
        }
        item {
            TextButton(onClick = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/kawaiieye/DreamCraft/releases")))
            }) { Text("Open GitHub releases") }
        }
    }
}

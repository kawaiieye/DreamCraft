package com.kawaiieye.dreamcraft

import android.content.Intent
import android.net.Uri
import android.os.Bundle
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
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Surface(Modifier.fillMaxSize()) { Home() } } }
    }
}

@Composable
fun Home() {
    val context = LocalContext.current
    var status by remember { mutableStateOf("Phase 1 skeleton: starter quadruped, export proof first.") }
    val project = StarterQuadruped.project
    LazyColumn(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("DreamCraft", style = MaterialTheme.typography.headlineLarge)
            Text("Version 0.1.0 · Mob builder first · updateable through GitHub")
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
                runCatching { Exporter.exportMcaddon(context) }
                    .onSuccess { file ->
                        status = "Exported ${file.name} (${file.length()} bytes). Choose Minecraft to import."
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/octet-stream"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, "Open .mcaddon with"))
                    }
                    .onFailure { status = "Export failed: ${it.message}" }
            }, Modifier.fillMaxWidth()) { Text("Export .mcaddon to Minecraft") }
        }
        item {
            OutlinedButton(onClick = {
                status = "Checking GitHub releases…"
                thread {
                    val result = runCatching {
                        URL("https://api.github.com/repos/kawaiieye/DreamCraft/releases/latest")
                            .readText().substringBefore(",").substringAfter("tag_name").trim(' ', ':', '"')
                    }
                    status = result.fold(
                        { "Latest GitHub release: $it (installed 0.1.0)" },
                        { "No release yet or offline. Updates will come from GitHub Releases." }
                    )
                }
            }, Modifier.fillMaxWidth()) { Text("Check for update") }
        }
        item {
            TextButton(onClick = {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/kawaiieye/DreamCraft/releases")))
            }) { Text("Open GitHub releases") }
        }
    }
}

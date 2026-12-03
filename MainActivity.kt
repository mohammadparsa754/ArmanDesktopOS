package com.arman.desktop

import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import android.widget.ImageView
import kotlin.math.roundToInt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DesktopBlue = Color(0xFF1A3558)
private val TaskbarColor = Color(0xE8172233)
private val WindowTitle = Color(0xFF243650)
private val AccentBlue = Color(0xFF78AFFF)

private data class InstalledApp(val label: String, val packageName: String, val icon: Drawable)
private data class DeskWindow(val id: Int, val title: String, val type: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val installedApps = queryApps()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = AccentBlue, background = DesktopBlue, surface = Color(0xFF202D42))) {
                ArmanDesktop(
                    apps = installedApps,
                    onLaunchApp = { packageName ->
                        packageManager.getLaunchIntentForPackage(packageName)?.let { startActivity(it) }
                    }
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun queryApps(): List<InstalledApp> {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(launcherIntent, 0)
            .map { InstalledApp(it.loadLabel(packageManager).toString(), it.activityInfo.packageName, it.loadIcon(packageManager)) }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }
}

@Composable
private fun ArmanDesktop(apps: List<InstalledApp>, onLaunchApp: (String) -> Unit) {
    var startOpen by remember { mutableStateOf(false) }
    var appDrawerOpen by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var nextId by remember { mutableIntStateOf(1) }
    var windows by remember { mutableStateOf(listOf<DeskWindow>()) }
    val time = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val date = remember { SimpleDateFormat("EEE, d MMM", Locale.getDefault()) }
    var clock by remember { mutableStateOf(time.format(Date())) }
    var dateText by remember { mutableStateOf(date.format(Date())) }

    BoxWithConstraints(
        Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(0xFF142743), Color(0xFF315B86), Color(0xFF101827))))
    ) {
        Column(Modifier.align(Alignment.TopStart).padding(18.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            DesktopIcon(Icons.Default.Folder, "File Explorer") { windows = windows + DeskWindow(nextId++, "File Explorer", "files") }
            DesktopIcon(Icons.Default.Notes, "Notepad") { windows = windows + DeskWindow(nextId++, "Notepad", "notes") }
            DesktopIcon(Icons.Default.Settings, "Settings") { windows = windows + DeskWindow(nextId++, "Settings", "settings") }
        }

        windows.forEachIndexed { index, window ->
            FloatingWindow(
                window = window,
                startX = 70f + index * 28f,
                startY = 45f + index * 25f,
                onClose = { windows = windows.filterNot { it.id == window.id } }
            )
        }

        if (startOpen || appDrawerOpen) {
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 72.dp).fillMaxWidth(0.9f)
                    .heightIn(max = maxHeight * 0.78f),
                shape = RoundedCornerShape(22.dp),
                color = Color(0xF21A2639),
                shadowElevation = 18.dp
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (appDrawerOpen) "All apps" else "Pinned", fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { appDrawerOpen = !appDrawerOpen; startOpen = !appDrawerOpen }) {
                            Icon(Icons.Default.KeyboardArrowDown, "Toggle app list")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth(),
                        singleLine = true, placeholder = { Text("Search apps") },
                        leadingIcon = { Icon(Icons.Default.Search, null) }
                    )
                    Spacer(Modifier.height(12.dp))
                    val filtered = apps.filter { it.label.contains(search, ignoreCase = true) }.take(60)
                    LazyVerticalGrid(columns = GridCells.Adaptive(100.dp), modifier = Modifier.heightIn(max = maxHeight * 0.48f)) {
                        items(filtered, key = { it.packageName }) { app ->
                            Column(
                                Modifier.clip(RoundedCornerShape(12.dp)).clickable {
                                    onLaunchApp(app.packageName); startOpen = false; appDrawerOpen = false
                                }.padding(9.dp), horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AppIcon(app.icon)
                                Spacer(Modifier.height(6.dp))
                                Text(app.label, fontSize = 11.sp, maxLines = 2)
                            }
                        }
                    }
                    if (filtered.isEmpty()) Text("No apps found", color = Color.LightGray, modifier = Modifier.padding(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { appDrawerOpen = true; startOpen = false }) { Text("All apps") }
                    }
                }
            }
        }

        Surface(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(64.dp), color = TaskbarColor, shadowElevation = 10.dp) {
            Row(Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { startOpen = !startOpen; appDrawerOpen = false }) {
                    Icon(Icons.Default.Home, "Start", tint = AccentBlue, modifier = Modifier.size(29.dp))
                }
                IconButton(onClick = { appDrawerOpen = true; startOpen = false }) {
                    Icon(Icons.Default.Apps, "All apps", tint = Color.White)
                }
                IconButton(onClick = { windows = windows + DeskWindow(nextId++, "File Explorer", "files") }) {
                    Icon(Icons.Default.Folder, "File Explorer", tint = Color(0xFFFFD166))
                }
                IconButton(onClick = { windows = windows + DeskWindow(nextId++, "Notepad", "notes") }) {
                    Icon(Icons.Default.Notes, "Notepad", tint = Color.White)
                }
                Spacer(Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End) {
                    Text(clock, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text(dateText, fontSize = 9.sp, color = Color.LightGray)
                }
            }
        }
    }
}

@Composable
private fun DesktopIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(Modifier.width(88.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(34.dp))
        Text(label, color = Color.White, fontSize = 11.sp, maxLines = 2)
    }
}

@Composable
private fun AppIcon(drawable: Drawable) {
    AndroidView(factory = { context -> ImageView(context).apply { setImageDrawable(drawable); scaleType = ImageView.ScaleType.FIT_CENTER } }, modifier = Modifier.size(42.dp))
}

@Composable
private fun FloatingWindow(window: DeskWindow, startX: Float, startY: Float, onClose: () -> Unit) {
    var x by remember(window.id) { mutableFloatStateOf(startX) }
    var y by remember(window.id) { mutableFloatStateOf(startY) }
    var minimized by remember(window.id) { mutableStateOf(false) }
    if (minimized) return

    Surface(
        modifier = Modifier.offset { IntOffset(x.roundToInt(), y.roundToInt()) }
            .widthIn(min = 230.dp, max = 430.dp).fillMaxWidth(0.82f),
        shape = RoundedCornerShape(15.dp), color = Color(0xFFF4F7FC), shadowElevation = 20.dp
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth().background(WindowTitle).pointerInput(window.id) {
                    detectDragGestures { change, drag -> change.consume(); x += drag.x; y += drag.y }
                }.padding(start = 13.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(window.title, color = Color.White, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                IconButton(onClick = { minimized = true }, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Minimize, null, tint = Color.White) }
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Close, null, tint = Color.White) }
            }
            when (window.type) {
                "notes" -> NotesWindow()
                "files" -> FilesWindow()
                else -> SettingsWindow()
            }
        }
    }
}

@Composable
private fun NotesWindow() {
    var content by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().padding(10.dp)) {
        BasicTextField(value = content, onValueChange = { content = it }, modifier = Modifier.fillMaxWidth().height(190.dp).padding(8.dp),
            decorationBox = { inner -> if (content.isEmpty()) Text("Start typing...", color = Color.Gray); inner() })
    }
}

@Composable
private fun FilesWindow() {
    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Quick access", color = Color(0xFF17243A), fontWeight = FontWeight.Bold)
        listOf("Internal storage", "Downloads", "Documents", "Pictures").forEach { item ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Folder, null, tint = Color(0xFF3E78C5))
                Spacer(Modifier.width(10.dp)); Text(item, color = Color(0xFF17243A))
            }
        }
        Text("Storage browsing will be connected through Android's file picker in a later build.", color = Color.Gray, fontSize = 10.sp)
    }
}

@Composable
private fun SettingsWindow() {
    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Arman Desktop Settings", color = Color(0xFF17243A), fontWeight = FontWeight.Bold)
        Text("Version 0.1.0", color = Color.DarkGray)
        Text("Android desktop shell", color = Color.DarkGray)
        Text("External APK apps open through Android. Internal tools use Arman's custom windows.", color = Color.Gray, fontSize = 11.sp)
    }
}

package com.mongo.tvlauncher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** How many apps across the grid. Raise it for a denser wall of apps. */
private const val COLUMNS = 5

private val Background = Color(0xFF101014)
private val HeaderText = Color(0xFFF2F2F2)
private val MutedText = Color(0xFF9A9AA3)

private data class TvApp(
    val label: String,
    val packageName: String,
    val activityName: String,
    val icon: Drawable,
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                LauncherScreen(loadApps(this))
            }
        }
    }
}

/** Every launchable app on the TV, Leanback apps first, self excluded. */
private fun loadApps(context: Context): List<TvApp> {
    val pm = context.packageManager
    val seen = mutableSetOf<String>()
    val apps = mutableListOf<TvApp>()
    val categories = listOf(
        Intent.CATEGORY_LEANBACK_LAUNCHER,
        Intent.CATEGORY_LAUNCHER,
    )
    for (category in categories) {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(category)
        @Suppress("DEPRECATION")
        val resolved: List<ResolveInfo> = pm.queryIntentActivities(intent, 0)
        for (info in resolved) {
            val activity = info.activityInfo ?: continue
            if (activity.packageName == context.packageName) continue
            if (!seen.add(activity.name)) continue
            apps += TvApp(
                label = info.loadLabel(pm).toString(),
                packageName = activity.packageName,
                activityName = activity.name,
                icon = info.loadIcon(pm),
            )
        }
    }
    return apps.sortedBy { it.label.lowercase(Locale.getDefault()) }
}

private fun launchApp(context: Context, app: TvApp) {
    val intent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .setComponent(ComponentName(app.packageName, app.activityName))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}

@Composable
private fun LauncherScreen(apps: List<TvApp>) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = Date()
        }
    }
    // Focus memory: tile last focused (Settings first run), restored on
    // launch and when returning from a launched app.
    var lastFocusedKey by rememberSaveable { mutableStateOf("settings") }
    val focusRequester = remember { FocusRequester() }
    val lifecycleOwner = context as ComponentActivity
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                runCatching { focusRequester.requestFocus() }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }
    val clock = remember(now) {
        SimpleDateFormat("EEEE d MMMM  •  h:mm a", Locale.getDefault()).format(now)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(horizontal = 48.dp, vertical = 32.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Mongo TV",
                    style = MaterialTheme.typography.headlineLarge,
                    color = HeaderText,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(text = clock, style = MaterialTheme.typography.titleMedium, color = MutedText)
            }

            Spacer(modifier = Modifier.height(24.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(COLUMNS),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                // Settings tile first, so it's always one D-pad move away.
                item {
                    AppCard(
                        label = "Settings",
                        icon = null,
                        modifier = if (lastFocusedKey == "settings") {
                            Modifier.focusRequester(focusRequester)
                        } else Modifier,
                        onFocused = { lastFocusedKey = "settings" },
                        onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        },
                    )
                }
                items(apps, key = { it.packageName }) { app ->
                    AppCard(
                        label = app.label,
                        icon = app.icon,
                        modifier = if (lastFocusedKey == app.packageName) {
                            Modifier.focusRequester(focusRequester)
                        } else Modifier,
                        onFocused = { lastFocusedKey = app.packageName },
                        onClick = { launchApp(context, app) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AppCard(
    label: String,
    icon: Drawable?,
    modifier: Modifier = Modifier,
    onFocused: () -> Unit = {},
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        scale = CardDefaults.scale(focusedScale = 1.1f),
        modifier = modifier
            .size(width = 200.dp, height = 150.dp)
            .onFocusChanged { if (it.isFocused) onFocused() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                val bitmap = remember(icon) { icon.toBitmap(96, 96).asImageBitmap() }
                Image(
                    bitmap = bitmap,
                    contentDescription = label,
                    modifier = Modifier.size(72.dp),
                )
            } else {
                // Settings tile: a simple glyph instead of an app icon.
                Text(
                    text = "⚙",
                    style = MaterialTheme.typography.displayMedium,
                    color = HeaderText,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = HeaderText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

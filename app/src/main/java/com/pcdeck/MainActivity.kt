package com.pcdeck

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Games
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.pcdeck.data.ContainerManager
import com.pcdeck.data.SettingsStore
import com.pcdeck.runner.RunnerActivity
import com.pcdeck.ui.L10n
import com.pcdeck.ui.LocalLang
import com.pcdeck.ui.screens.BoostScreen
import com.pcdeck.ui.screens.ControlScreen
import com.pcdeck.ui.screens.FilesScreen
import com.pcdeck.ui.screens.LibraryScreen
import com.pcdeck.ui.screens.SettingsScreen
import com.pcdeck.ui.theme.BgDeep
import com.pcdeck.ui.theme.DeckBackground
import com.pcdeck.ui.theme.PCDeckTheme
import com.pcdeck.ui.theme.SurfaceCard
import com.pcdeck.ui.tr

enum class Tab(val label: String, val icon: ImageVector) {
    LIBRARY("Library", Icons.Filled.Games),
    FILES("Files", Icons.Filled.Folder),
    CONTROL("Control", Icons.Filled.Tune),
    BOOST("Game Boost", Icons.Filled.Speed),
    SETTINGS("Settings", Icons.Filled.Settings)
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val store = SettingsStore(this)
        applyFullscreen(store.fullscreen)
        setContent {
            val context = LocalContext.current
            val settings = remember { SettingsStore(context) }
            var accent by remember { mutableStateOf(settings.accent) }
            var lang by remember { mutableStateOf(settings.language) }
            var fullscreen by remember { mutableStateOf(settings.fullscreen) }
            CompositionLocalProvider(LocalLang provides lang) {
                PCDeckTheme(accent = accent) {
                    PCDeckRoot(
                        store = settings,
                        onAccent = { accent = it; settings.accent = it },
                        onLang = { lang = it; settings.language = it },
                        fullscreen = fullscreen,
                        onFullscreen = {
                            fullscreen = it
                            settings.fullscreen = it
                            applyFullscreen(it)
                        }
                    )
                }
            }
        }
    }

    private fun applyFullscreen(enabled: Boolean) {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        if (enabled) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

@Composable
private fun PCDeckRoot(
    store: SettingsStore,
    onAccent: (String) -> Unit,
    onLang: (String) -> Unit,
    fullscreen: Boolean,
    onFullscreen: (Boolean) -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(Tab.LIBRARY) }
    var storageUri by remember { mutableStateOf(store.rootUri) }
    val manager = remember(storageUri) { ContainerManager(context, store) }

    val pickTree = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            } catch (_: Exception) { }
            store.rootUri = uri.toString()
            storageUri = uri.toString()
        }
    }

    val openGame: (String, String, String, String) -> Unit = { name, mainFile, launchType, containerUri ->
        val intent = Intent(context, RunnerActivity::class.java).apply {
            putExtra("game", name)
            putExtra("mainFile", mainFile)
            putExtra("launchType", launchType)
            putExtra("containerUri", containerUri)
        }
        context.startActivity(intent)
    }

    DeckBackground {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isWide = maxWidth > 840.dp || maxHeight < 480.dp
        val insets = if (fullscreen) WindowInsets(0, 0, 0, 0) else WindowInsets.systemBars

        if (isWide) {
            Row(Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = SurfaceCard,
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                        .clip(RoundedCornerShape(22.dp)),
                    header = {
                        Text(
                            "PC",
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                ) {
                    Tab.entries.forEach { t ->
                        NavigationRailItem(
                            selected = tab == t,
                            onClick = { tab = t },
                            icon = { Icon(t.icon, contentDescription = tr(t.label)) },
                            label = { Text(tr(t.label), style = MaterialTheme.typography.labelSmall) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            )
                        )
                    }
                }
                Box(Modifier.weight(1f).fillMaxSize().windowInsetsPadding(insets)) {
                    TabContent(tab, storageUri, manager, store, openGame, { pickTree.launch(null) }, onAccent, onLang, fullscreen, onFullscreen)
                }
            }
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    NavigationBar(
                        containerColor = SurfaceCard.copy(alpha = 0.97f),
                        tonalElevation = 0.dp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(26.dp))
                    ) {
                        Tab.entries.forEach { t ->
                            NavigationBarItem(
                                selected = tab == t,
                                onClick = { tab = t },
                                icon = { Icon(t.icon, contentDescription = tr(t.label), modifier = Modifier.size(22.dp)) },
                                label = { Text(tr(t.label), style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                )
                            )
                        }
                    }
                }
            ) { padding ->
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        val offset = if (forward) { full: Int -> full / 10 } else { full: Int -> -full / 10 }
                        (fadeIn(tween(220)) + slideInHorizontally(tween(280), initialOffsetX = offset))
                            .togetherWith(fadeOut(tween(140)) + slideOutHorizontally(tween(220), targetOffsetX = { -offset(it) }))
                    },
                    label = "tabs",
                    modifier = Modifier.fillMaxSize().padding(padding)
                ) { current ->
                    Box(Modifier.fillMaxSize()) {
                        TabContent(
                            current, storageUri, manager, store, openGame,
                            { pickTree.launch(null) }, onAccent, onLang, fullscreen, onFullscreen
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun TabContent(
    tab: Tab,
    storageUri: String?,
    manager: ContainerManager,
    store: SettingsStore,
    openGame: (String, String, String, String) -> Unit,
    pickStorage: () -> Unit,
    onAccent: (String) -> Unit,
    onLang: (String) -> Unit,
    fullscreen: Boolean,
    onFullscreen: (Boolean) -> Unit
) {
    when (tab) {
        Tab.LIBRARY -> LibraryScreen(
            storageUri = storageUri,
            manager = manager,
            store = store,
            onPickStorage = pickStorage,
            onOpenGame = openGame
        )
        Tab.FILES -> FilesScreen(
            storageUri = storageUri,
            manager = manager,
            store = store,
            onPickStorage = pickStorage
        )
        Tab.CONTROL -> ControlScreen(store = store, manager = manager, storageUri = storageUri)
        Tab.BOOST -> BoostScreen(store = store, manager = manager, storageUri = storageUri)
        Tab.SETTINGS -> SettingsScreen(
            store = store,
            onAccent = onAccent,
            onPickStorage = pickStorage,
            onLang = onLang,
            fullscreen = fullscreen,
            onFullscreen = onFullscreen
        )
    }
}

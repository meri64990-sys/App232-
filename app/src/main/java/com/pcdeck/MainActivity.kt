package com.pcdeck

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Games
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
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
import com.pcdeck.ui.tr
import com.pcdeck.ui.theme.BgDeep
import com.pcdeck.ui.theme.PCDeckTheme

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
        setContent {
            val context = LocalContext.current
            val store = remember { SettingsStore(context) }
            var accent by remember { mutableStateOf(store.accent) }
            var lang by remember { mutableStateOf(store.language) }
            CompositionLocalProvider(LocalLang provides lang) {
                PCDeckTheme(accent = accent) {
                    PCDeckRoot(
                        store = store,
                        onAccent = { accent = it; store.accent = it },
                        onLang = { lang = it; store.language = it }
                    )
                }
            }
        }
    }
}

@Composable
private fun PCDeckRoot(
    store: SettingsStore,
    onAccent: (String) -> Unit,
    onLang: (String) -> Unit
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

    BoxWithConstraints(Modifier.fillMaxSize().background(BgDeep)) {
        val isWide = maxWidth > 900.dp || maxHeight < 500.dp
        if (isWide) {
            Row(Modifier.fillMaxSize()) {
                NavigationRail(containerColor = Color(0xFF141821)) {
                    Tab.entries.forEach { t ->
                        NavigationRailItem(
                            selected = tab == t,
                            onClick = { tab = t },
                            icon = { Icon(t.icon, contentDescription = tr(t.label)) },
                            label = { Text(tr(t.label)) }
                        )
                    }
                }
                Box(Modifier.weight(1f).fillMaxSize()) {
                    TabContent(tab, storageUri, manager, store, openGame, { pickTree.launch(null) }, onAccent, onLang)
                }
            }
        } else {
            Scaffold(
                containerColor = BgDeep,
                bottomBar = {
                    NavigationBar(containerColor = Color(0xFF141821)) {
                        Tab.entries.forEach { t ->
                            NavigationBarItem(
                                selected = tab == t,
                                onClick = { tab = t },
                                icon = { Icon(t.icon, contentDescription = tr(t.label)) },
                                label = { Text(tr(t.label)) }
                            )
                        }
                    }
                }
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(padding)) {
                    TabContent(tab, storageUri, manager, store, openGame, { pickTree.launch(null) }, onAccent, onLang)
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
    onLang: (String) -> Unit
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
            onLang = onLang
        )
    }
}

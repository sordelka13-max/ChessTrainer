package com.xatabich.chess.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.xatabich.chess.data.OpeningRepository

private sealed class Nav {
    object Home : Nav()
    object Editor : Nav()
    object Settings : Nav()
    data class Trainer(val id: String) : Nav()
}

class MainActivity : ComponentActivity() {

    private var nav by mutableStateOf<Nav>(Nav.Home)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        readRoute(intent)
        setContent {
            MaterialTheme(colorScheme = AppColors) {
                AppRoot(nav) { nav = it }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readRoute(intent)
    }

    private fun readRoute(i: Intent?) {
        if (i == null) return
        val route = i.getStringExtra("route") ?: return
        val id = i.getStringExtra("opening_id")
        nav = when (route) {
            "editor" -> Nav.Editor
            "settings" -> Nav.Settings
            "trainer" -> if (id != null) Nav.Trainer(id) else Nav.Home
            else -> Nav.Home
        }
        i.removeExtra("route")
        i.removeExtra("opening_id")
    }
}

@Composable
private fun AppRoot(nav: Nav, onNav: (Nav) -> Unit) {
    val ctx = LocalContext.current
    val repo = remember { OpeningRepository(ctx) }
    var refreshKey by remember { mutableStateOf(0) }
    var look by remember { mutableStateOf(LookStore.load(ctx)) }
    val ops = remember(refreshKey) { repo.all() }

    BackHandler(enabled = nav != Nav.Home) { onNav(Nav.Home) }

    when (nav) {
        Nav.Home -> HomeScreen(
            ops = ops,
            onTrain = { onNav(Nav.Trainer(it)) },
            onAdd = { onNav(Nav.Editor) },
            onSettings = { onNav(Nav.Settings) },
            onDelete = {
                repo.deleteCustom(it)
                refreshKey++
            }
        )
        Nav.Editor -> EditorScreen(
            look = look,
            onSaved = {
                refreshKey++
                onNav(Nav.Home)
            },
            onBack = { onNav(Nav.Home) }
        )
        Nav.Settings -> SettingsScreen(
            look = look,
            onLook = {
                look = it
                LookStore.save(ctx, it)
            },
            onBack = { onNav(Nav.Home) }
        )
        is Nav.Trainer -> {
            val op = ops.firstOrNull { it.id == nav.id }
            if (op == null) {
                LaunchedEffect(nav) { onNav(Nav.Home) }
            } else {
                TrainerScreen(
                    op = op,
                    look = look,
                    onDelete = {
                        repo.deleteCustom(op.id)
                        refreshKey++
                        onNav(Nav.Home)
                    },
                    onBack = { onNav(Nav.Home) }
                )
            }
        }
    }
}

package app.copia

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp

sealed interface Screen {
    data object Library : Screen
    data object Shelves : Screen
    data object Places : Screen
    data object Journal : Screen
    data object More : Screen
    data class Item(val id: String) : Screen
    data class Shelf(val id: String) : Screen
    data class ShelfContents(val id: String) : Screen
    data class Editor(val id: String?) : Screen
    data object Lists : Screen
    data class ListDetail(val id: String) : Screen
    data object Travel : Screen
    data object Settings : Screen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Repo.init(applicationContext)
        setContent {
            AlboTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    AppRoot()
                }
            }
        }
    }
}

@Composable
fun AppRoot() {
    var screen by remember { mutableStateOf<Screen>(Screen.Library) }
    var tab by remember { mutableStateOf(0) }

    val roots = listOf(Screen.Library, Screen.Shelves, Screen.Places, Screen.Journal, Screen.More)
    val labels = listOf("Library", "Shelves", "Places", "Journal", "More")
    val glyphs = listOf("\u25A6", "\u274F", "\u25C9", "\u270E", "\u22EF")

    fun goToRoot(index: Int) {
        tab = index
        screen = roots[index]
    }

    val atRoot = roots.contains(screen)
    BackHandler(enabled = !atRoot) { screen = roots[tab] }

    val showFab = screen is Screen.Library || screen is Screen.Shelves ||
        screen is Screen.Places || screen is Screen.Journal

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
                for (i in labels.indices) {
                    NavigationBarItem(
                        selected = atRoot && tab == i,
                        onClick = { goToRoot(i) },
                        icon = { Text(glyphs[i], fontSize = 17.sp) },
                        label = { Text(labels[i], fontSize = 11.sp) },
                    )
                }
            }
        },
        floatingActionButton = {
            if (showFab) {
                FloatingActionButton(
                    onClick = { screen = Screen.Editor(null) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Text("+", fontSize = 26.sp)
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when (val s = screen) {
                is Screen.Library -> LibraryScreen(
                    onOpen = { screen = Screen.Item(it) },
                    onAdd = { screen = Screen.Editor(null) },
                )

                is Screen.Item -> ItemDetailScreen(
                    id = s.id,
                    onBack = { screen = Screen.Library },
                    onEdit = { screen = Screen.Editor(it) },
                )

                is Screen.Editor -> EditorScreen(
                    id = s.id,
                    onDone = { screen = Screen.Library },
                    onCancel = { screen = roots[tab] },
                )

                is Screen.Shelves -> ShelvesScreen(
                    onOpen = { screen = Screen.Shelf(it) },
                )

                is Screen.Shelf -> ShelfDetailScreen(
                    id = s.id,
                    onBack = { screen = Screen.Shelves },
                    onOpenItem = { screen = Screen.Item(it) },
                    onEditContents = { screen = Screen.ShelfContents(s.id) },
                )

                is Screen.ShelfContents -> ShelfContentsScreen(
                    id = s.id,
                    onBack = { screen = Screen.Shelf(s.id) },
                )

                is Screen.Places -> PlacesScreen(
                    onOpenItem = { screen = Screen.Item(it) },
                )

                is Screen.Journal -> JournalScreen()

                is Screen.More -> MoreScreen(
                    onOpenLists = { screen = Screen.Lists },
                    onOpenTravel = { screen = Screen.Travel },
                    onOpenSettings = { screen = Screen.Settings },
                )

                is Screen.Lists -> ListsScreen(
                    onOpen = { screen = Screen.ListDetail(it) },
                )

                is Screen.ListDetail -> ListDetailScreen(
                    id = s.id,
                    onBack = { screen = Screen.Lists },
                )

                is Screen.Travel -> TravelScreen(
                    onBack = { screen = Screen.More },
                )

                is Screen.Settings -> SettingsScreen(
                    onBack = { screen = Screen.More },
                )
            }
        }
    }
}

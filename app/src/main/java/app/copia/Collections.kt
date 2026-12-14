package app.copia

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/* ------------------------------------------------------------------ */
/* Shelves                                                            */
/* ------------------------------------------------------------------ */

@Composable
fun ShelvesScreen(onOpen: (String) -> Unit) {
    var showCreate by remember { mutableStateOf(false) }
    var draftTitle by remember { mutableStateOf("") }
    var draftDesc by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ScreenHeader(
                title = "Shelves",
                subtitle = if (Repo.shelves.isEmpty()) {
                    "Group your saves however you like."
                } else {
                    "${Repo.shelves.size} shelves"
                },
            )
        }

        item {
            Button(
                onClick = { showCreate = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("New shelf") }
        }

        if (Repo.shelves.isEmpty()) {
            item {
                EmptyState(
                    emoji = "\u274F",
                    title = "No shelves yet",
                    text = "A shelf holds things that belong together \u2014 \u201CTokyo trip\u201D, \u201CBooks to read\u201D, \u201CSongs for the wedding\u201D.",
                    actionLabel = "Create a shelf",
                    onAction = { showCreate = true },
                )
            }
        } else {
            items(Repo.shelves, key = { it.id }) { shelf ->
                val count = Repo.extractsInShelf(shelf.id).size
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(shelf.id) },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("\u274F", fontSize = 20.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                shelf.title.ifBlank { "Untitled shelf" },
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (shelf.description.isNotBlank()) {
                                Text(
                                    shelf.description,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                "$count item${if (count == 1) "" else "s"}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text("\u203A", fontSize = 18.sp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("New shelf") },
            text = {
                Column {
                    OutlinedTextField(
                        value = draftTitle,
                        onValueChange = { draftTitle = it },
                        label = { Text("Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = draftDesc,
                        onValueChange = { draftDesc = it },
                        label = { Text("Description (optional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val t = draftTitle.trim()
                    if (t.isNotEmpty()) {
                        Repo.saveShelf(Shelf(title = t, description = draftDesc.trim()))
                        draftTitle = ""
                        draftDesc = ""
                        showCreate = false
                    }
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun ShelfDetailScreen(
    id: String,
    onBack: () -> Unit,
    onOpenItem: (String) -> Unit,
    onEditContents: () -> Unit,
) {
    val shelf = Repo.shelfById(id)
    var confirmDelete by remember { mutableStateOf(false) }

    if (shelf == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(title = "Shelf", onBack = onBack)
            EmptyState(
                emoji = "\u274F",
                title = "Shelf not found",
                text = "It may have been deleted.",
                actionLabel = "Back to shelves",
                onAction = onBack,
            )
        }
        return
    }

    val members = Repo.extractsInShelf(id)

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 148.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            ScreenHeader(
                title = shelf.title.ifBlank { "Untitled shelf" },
                subtitle = listOf(
                    if (shelf.description.isBlank()) null else shelf.description,
                    "${members.size} item${if (members.size == 1) "" else "s"}",
                ).filterNotNull().joinToString(" \u00B7 "),
                onBack = onBack,
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onEditContents, modifier = Modifier.weight(1f)) { Text("Edit contents") }
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    modifier = Modifier.weight(1f),
                ) { Text("Delete") }
            }
        }

        if (members.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(
                    emoji = "\u274F",
                    title = "This shelf is empty",
                    text = "Pick the items that belong here.",
                    actionLabel = "Edit contents",
                    onAction = onEditContents,
                )
            }
        } else {
            items(members, key = { it.id }) { e ->
                ItemCard(e = e, onClick = { onOpenItem(e.id) })
            }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this shelf?") },
            text = { Text("The items stay in your library.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    Repo.deleteShelf(shelf.id)
                    onBack()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun ShelfContentsScreen(id: String, onBack: () -> Unit) {
    val shelf = Repo.shelfById(id)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
    ) {
        item {
            ScreenHeader(
                title = "What is on this shelf?",
                subtitle = shelf?.title ?: "",
                onBack = onBack,
            )
            Spacer(Modifier.height(8.dp))
        }

        if (Repo.extracts.isEmpty()) {
            item {
                EmptyState(
                    emoji = "\u2726",
                    title = "Nothing to add yet",
                    text = "Add something to your library first.",
                )
            }
        } else {
            items(Repo.extracts, key = { it.id }) { e ->
                val checked = e.collectionIds.contains(id)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { Repo.setInShelf(e.id, id, !checked) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { Repo.setInShelf(e.id, id, it) },
                    )
                    Spacer(Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            e.title.ifBlank { "Untitled" },
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            kindOf(e.type).label,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(kindOf(e.type).emoji, fontSize = 16.sp)
                }
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* Lists                                                              */
/* ------------------------------------------------------------------ */

@Composable
fun ListsScreen(onOpen: (String) -> Unit) {
    var showCreate by remember { mutableStateOf(false) }
    var draftTitle by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ScreenHeader(
                title = "Lists",
                subtitle = "Bags to pack, films to watch together, things to buy.",
                onBack = null,
            )
        }
        item {
            Button(onClick = { showCreate = true }, modifier = Modifier.fillMaxWidth()) { Text("New list") }
        }

        if (Repo.lists.isEmpty()) {
            item {
                EmptyState(
                    emoji = "\u2630",
                    title = "No lists yet",
                    text = "Simple checklists, kept next to everything else.",
                    actionLabel = "Create a list",
                    onAction = { showCreate = true },
                )
            }
        } else {
            items(Repo.lists, key = { it.id }) { list ->
                val done = list.items.count { it.done }
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(list.id) },
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("\u2630", fontSize = 18.sp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(list.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (list.items.isEmpty()) "Empty" else "$done/${list.items.size} done",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text("\u203A", fontSize = 18.sp, color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("New list") },
            text = {
                OutlinedTextField(
                    value = draftTitle,
                    onValueChange = { draftTitle = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val t = draftTitle.trim()
                    if (t.isNotEmpty()) {
                        Repo.saveList(CheckList(title = t))
                        draftTitle = ""
                        showCreate = false
                    }
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
fun ListDetailScreen(id: String, onBack: () -> Unit) {
    val list = Repo.listById(id)
    var newItem by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }

    if (list == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(title = "List", onBack = onBack)
            EmptyState(
                emoji = "\u2630",
                title = "List not found",
                text = "It may have been deleted.",
                actionLabel = "Back to lists",
                onAction = onBack,
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        item {
            ScreenHeader(
                title = list.title,
                subtitle = "${list.items.count { it.done }}/${list.items.size} done",
                onBack = onBack,
            )
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newItem,
                    onValueChange = { newItem = it },
                    label = { Text("Add an item") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Button(onClick = {
                    val t = newItem.trim()
                    if (t.isNotEmpty()) {
                        Repo.saveList(list.copy(items = list.items + CheckItem(text = t)))
                        newItem = ""
                    }
                }) { Text("Add") }
            }
            Spacer(Modifier.height(8.dp))
        }

        if (list.items.isEmpty()) {
            item {
                EmptyState(
                    emoji = "\u2630",
                    title = "Empty list",
                    text = "Add the first thing above.",
                )
            }
        } else {
            items(list.items, key = { it.id }) { ci ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            Repo.saveList(
                                list.copy(
                                    items = list.items.map {
                                        if (it.id == ci.id) it.copy(done = !it.done) else it
                                    }
                                )
                            )
                        }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = ci.done,
                        onCheckedChange = { checked ->
                            Repo.saveList(
                                list.copy(
                                    items = list.items.map {
                                        if (it.id == ci.id) it.copy(done = checked) else it
                                    }
                                )
                            )
                        },
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        ci.text,
                        fontSize = 15.sp,
                        modifier = Modifier.weight(1f),
                        color = if (ci.done) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                    TextButton(onClick = {
                        Repo.saveList(list.copy(items = list.items.filterNot { it.id == ci.id }))
                    }) {
                        Text("\u2715", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(20.dp))
            OutlinedButton(
                onClick = { confirmDelete = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Delete list") }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this list?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    Repo.deleteList(list.id)
                    onBack()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

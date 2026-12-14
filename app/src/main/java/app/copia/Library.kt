package app.copia

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LibraryScreen(onOpen: (String) -> Unit, onAdd: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("all") }
    var sort by remember { mutableStateOf("recent") }

    val counts = remember(Repo.extracts) { Repo.extracts.groupingBy { it.type }.eachCount() }

    val filtered = remember(query, typeFilter, sort, Repo.extracts) {
        var list = Repo.extracts
        if (typeFilter != "all") list = list.filter { it.type == typeFilter }
        if (query.isNotBlank()) list = list.filter { matchesQuery(it, query) }
        when (sort) {
            "title" -> list.sortedBy { it.title.lowercase() }
            "rating" -> list.sortedByDescending { it.rating }
            "oldest" -> list.sortedBy { it.createdAt }
            else -> list.sortedByDescending { it.createdAt }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 148.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            ScreenHeader(
                title = "Library",
                subtitle = if (Repo.extracts.isEmpty()) {
                    "Nothing saved yet."
                } else {
                    "${Repo.extracts.size} things saved"
                },
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Spacer(Modifier.height(10.dp))
            SearchField(value = query, onValueChange = { query = it })
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = typeFilter == "all",
                    onClick = { typeFilter = "all" },
                    label = { Text("All", fontSize = 13.sp) },
                )
                for (kind in KINDS) {
                    if ((counts[kind.key] ?: 0) > 0) {
                        FilterChip(
                            selected = typeFilter == kind.key,
                            onClick = { typeFilter = kind.key },
                            label = { Text("${kind.emoji} ${kind.plural}", fontSize = 13.sp) },
                        )
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (filtered.size == Repo.extracts.size) "" else "${filtered.size} shown",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = {
                    sort = when (sort) {
                        "recent" -> "oldest"
                        "oldest" -> "title"
                        "title" -> "rating"
                        else -> "recent"
                    }
                }) {
                    val label = when (sort) {
                        "oldest" -> "Oldest"
                        "title" -> "A\u2013Z"
                        "rating" -> "Top rated"
                        else -> "Recent"
                    }
                    Text("\u2195 $label", fontSize = 12.sp)
                }
            }
        }

        if (filtered.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                if (Repo.extracts.isEmpty()) {
                    EmptyState(
                        emoji = "\u2726",
                        title = "Your library is empty",
                        text = "Save a film, a book, a place you want to eat at \u2014 anything worth remembering.",
                        actionLabel = "Add something",
                        onAction = onAdd,
                    )
                } else {
                    EmptyState(
                        emoji = "\u2315",
                        title = "Nothing matches",
                        text = "Try another word, or clear the filters.",
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { e ->
                ItemCard(e = e, onClick = { onOpen(e.id) })
            }
        }
    }
}

@Composable
fun ItemDetailScreen(id: String, onBack: () -> Unit, onEdit: (String) -> Unit) {
    val item = Repo.extractById(id)
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }

    if (item == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenHeader(title = "Not found", onBack = onBack)
            EmptyState(
                emoji = "\u2315",
                title = "This item is gone",
                text = "It may have been deleted.",
                actionLabel = "Back to library",
                onAction = onBack,
            )
        }
        return
    }

    fun openUrl(url: String) {
        if (url.isBlank()) return
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (t: Throwable) {
            // No app can handle this link.
        }
    }

    val kind = kindOf(item.type)
    val attrs = kind.fields.mapNotNull { f ->
        val v = item.attributes[f.key]
        if (v.isNullOrBlank()) null else f.label to v
    }
    val extraAttrs = item.attributes.filterKeys { key -> kind.fields.none { it.key == key } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 96.dp),
    ) {
        ScreenHeader(title = "", onBack = onBack)

        CoverBox(
            coverUrl = item.coverUrl,
            emoji = kind.emoji,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f),
        )

        Spacer(Modifier.height(14.dp))
        Text(
            text = item.title.ifBlank { "Untitled" },
            fontSize = 26.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = listOf(kind.label, item.creator).filter { it.isNotBlank() }.joinToString(" \u00B7 "),
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            StarRow(item.rating)
            Spacer(Modifier.weight(1f))
            Pill("${statusOf(item.status).glyph} ${statusOf(item.status).label}")
        }

        if (item.summary.isNotBlank()) {
            Spacer(Modifier.height(14.dp))
            Text(item.summary, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (attrs.isNotEmpty() || extraAttrs.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            for ((label, value) in attrs) {
                Row(modifier = Modifier.padding(vertical = 3.dp)) {
                    Text(
                        text = label,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(110.dp),
                    )
                    Text(value, fontSize = 13.sp)
                }
            }
            for ((label, value) in extraAttrs) {
                Row(modifier = Modifier.padding(vertical = 3.dp)) {
                    Text(
                        text = label,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(110.dp),
                    )
                    Text(value, fontSize = 13.sp)
                }
            }
        }

        if (item.notes.isNotBlank()) {
            Spacer(Modifier.height(18.dp))
            Text("Notes", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(6.dp))
            Text(item.notes, fontSize = 14.sp, lineHeight = 21.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (item.tags.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (t in item.tags) Pill(t)
            }
        }

        val shelvesHere = Repo.shelves.filter { item.collectionIds.contains(it.id) }
        if (shelvesHere.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (s in shelvesHere) Pill("\u274F ${s.title}")
            }
        }

        Spacer(Modifier.height(18.dp))
        if (item.link.isNotBlank()) {
            Button(
                onClick = { openUrl(item.link) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Open link") }
            Spacer(Modifier.height(8.dp))
        }
        if (item.lat != null && item.lng != null) {
            OutlinedButton(
                onClick = { openUrl("geo:${item.lat},${item.lng}?q=${item.lat},${item.lng}") },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Open in maps") }
            Spacer(Modifier.height(8.dp))
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = "Added ${formatDate(item.createdAt)}",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { onEdit(item.id) }, modifier = Modifier.weight(1f)) { Text("Edit") }
            OutlinedButton(
                onClick = { confirmDelete = true },
                modifier = Modifier.weight(1f),
            ) { Text("Delete", color = MaterialTheme.colorScheme.primary) }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this item?") },
            text = { Text("It will be removed from your library and from every shelf.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    Repo.deleteExtract(item.id)
                    onBack()
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

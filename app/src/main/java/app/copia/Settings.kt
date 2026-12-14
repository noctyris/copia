package app.copia

import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import java.io.File

@Composable
fun MoreScreen(
    onOpenLists: () -> Unit,
    onOpenTravel: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val done = Repo.extracts.count { it.status == "done" }
    val wish = Repo.extracts.count { it.status == "wishlist" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ScreenHeader(
                title = "More",
                subtitle = "${Repo.extracts.size} saved \u00B7 $done done \u00B7 $wish on the wishlist",
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column {
                    MenuRow("\u2630", "Lists", onOpenLists)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    MenuRow("\uD83C\uDF0D", "Travel", onOpenTravel)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    MenuRow("\u2699", "Settings & backup", onOpenSettings)
                }
            }
        }

        item {
            Spacer(Modifier.height(10.dp))
            Text(
                "How this works",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Everything you save is one item with a kind \u2014 a film, a book, a place, a recipe \u2014 plus notes, a rating and a status. Group items into shelves, put them on lists, pin places on the map. It all lives on this device.",
                fontSize = 13.sp,
                lineHeight = 19.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        item {
            Spacer(Modifier.height(18.dp))
            Text(
                "Copia \u00B7 AGPL-3.0 \u00B7 made for keeping things, not for selling them.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MenuRow(glyph: String, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(glyph, fontSize = 16.sp, modifier = Modifier.width(30.dp))
        Text(label, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text("\u203A", fontSize = 18.sp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var message by remember { mutableStateOf("") }
    var confirmWipe by remember { mutableStateOf(false) }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = try {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            } catch (t: Throwable) {
                null
            }
            if (text == null) {
                message = "Could not read that file."
            } else {
                val added = Repo.importJson(text)
                message = "Imported $added item${if (added == 1) "" else "s"}."
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp),
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                ScreenHeader(
                    title = "Settings",
                    subtitle = "${Repo.extracts.size} items \u00B7 ${Repo.shelves.size} shelves \u00B7 ${Repo.lists.size} lists \u00B7 ${Repo.journal.size} entries",
                    onBack = onBack,
                )
            }

            item {
                Spacer(Modifier.height(8.dp))
                Text("Backup", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Your data never leaves this device unless you export it. Export regularly.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        exportTo(context)
                        message = "Backup shared."
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Export everything (.json)") }
            }

            item {
                Spacer(Modifier.height(10.dp))
                Text("Import", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Accepts a Copia backup, an Albo account export, or a plain JSON array of items. Nothing existing is deleted.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { importer.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Choose a file\u2026") }
            }

            item {
                Spacer(Modifier.height(10.dp))
                Text("Get started", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        Repo.demo()
                        message = "Demo library added."
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Add demo library") }
            }

            if (message.isNotBlank()) {
                item {
                    Spacer(Modifier.height(10.dp))
                    Text(message, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                }
            }

            item {
                Spacer(Modifier.height(18.dp))
                Text("Erase", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Deletes every item, shelf, list and journal entry on this device.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { confirmWipe = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Erase everything") }
            }

            item {
                Spacer(Modifier.height(22.dp))
                Text("About", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Copia is a free, local-first app for keeping the things you love \u2014 an independent take on the \u201Csave everything\u201D idea. No account, no ads, no analytics, no subscriptions. Licensed AGPL-3.0.",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Place search uses OpenStreetMap's Nominatim, only when you press the button.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("Erase everything?") },
            text = { Text("This cannot be undone. Export first if you might want it back.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmWipe = false
                    Repo.wipeAll()
                    message = "Everything erased."
                }) { Text("Erase") }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipe = false }) { Text("Cancel") }
            },
        )
    }
}

private fun exportTo(context: Context) {
    try {
        val file = File(context.cacheDir, "copia.json")
        file.writeText(Repo.exportJson())
        val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send, "Export library"))
    } catch (t: Throwable) {
        // No share target, or the provider was not found.
    }
}

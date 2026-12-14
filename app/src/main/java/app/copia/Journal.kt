package app.copia

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun JournalScreen() {
    var text by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ScreenHeader(
                title = "Journal",
                subtitle = if (Repo.journal.isEmpty()) {
                    "A line a day is enough."
                } else {
                    "${Repo.journal.size} entr${if (Repo.journal.size == 1) "y" else "ies"}"
                },
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        for (m in MOODS) {
                            FilterChip(
                                selected = mood == m,
                                onClick = { mood = if (mood == m) "" else m },
                                label = { Text(m, fontSize = 17.sp) },
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Today\u2026") },
                        minLines = 3,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val t = text.trim()
                            if (t.isNotEmpty()) {
                                Repo.saveJournal(JournalEntry(mood = mood, text = t))
                                text = ""
                                mood = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Add entry") }
                }
            }
        }

        if (Repo.journal.isEmpty()) {
            item {
                EmptyState(
                    emoji = "\u270E",
                    title = "Nothing written yet",
                    text = "What did you watch, eat, read or notice today?",
                )
            }
        } else {
            items(Repo.journal, key = { it.id }) { entry ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                formatDay(entry.date),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            Text(entry.mood, fontSize = 18.sp)
                        }
                        if (entry.text.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                entry.text,
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (entry.tags.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                for (t in entry.tags) Pill(t)
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        TextButton(
                            onClick = { Repo.deleteJournal(entry.id) },
                            contentPadding = PaddingValues(0.dp),
                        ) {
                            Text("Delete", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

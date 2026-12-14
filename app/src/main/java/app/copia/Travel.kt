package app.copia

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray

data class Country(val name: String, val code: String, val emoji: String)

private fun loadCountries(context: Context): List<Country> {
    return try {
        val text = context.assets.open("countries.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(text)
        val out = ArrayList<Country>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val code = o.optString("code", "")
            if (code.isBlank()) continue
            out.add(
                Country(
                    name = o.optString("name", code),
                    code = code,
                    emoji = o.optString("emoji", ""),
                )
            )
        }
        out
    } catch (t: Throwable) {
        emptyList()
    }
}

@Composable
fun TravelScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val countries = remember { loadCountries(context) }
    var query by remember { mutableStateOf("") }

    val visited = Repo.visitedCountries
    val filtered = remember(query, countries) {
        if (query.isBlank()) {
            countries
        } else {
            val q = query.trim().lowercase()
            countries.filter { it.name.lowercase().contains(q) }
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 168.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            ScreenHeader(
                title = "Travel",
                subtitle = "Tick the countries you have set foot in.",
                onBack = onBack,
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                StatTile("${visited.size}", "countries", Modifier.weight(1f))
                StatTile(
                    if (countries.isEmpty()) "\u2014" else "${visited.size * 100 / countries.size}%",
                    "of the world",
                    Modifier.weight(1f),
                )
                StatTile("${countries.size - visited.size}", "still to go", Modifier.weight(1f))
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            SearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = "Find a country\u2026",
            )
        }

        if (countries.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(
                    emoji = "\uD83C\uDF0D",
                    title = "Country list missing",
                    text = "assets/countries.json was not found in the app package.",
                )
            }
        } else {
            items(filtered, key = { it.code }) { country ->
                val on = visited.contains(country.code)
                FilterChip(
                    selected = on,
                    onClick = { Repo.toggleVisited(country.code) },
                    label = {
                        Text(
                            "${country.emoji} ${country.name}",
                            fontSize = 13.sp,
                            maxLines = 1,
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun StatTile(value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

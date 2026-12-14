package app.copia

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PlacesScreen(onOpenItem: (String) -> Unit) {
    val places = remember(Repo.extracts) {
        Repo.extracts.filter { it.lat != null && it.lng != null }
    }

    val grouped = remember(places) {
        places.groupBy { p ->
            val city = p.attributes["city"]?.trim().orEmpty()
            val country = p.attributes["country"]?.trim().orEmpty()
            when {
                city.isNotBlank() -> city
                country.isNotBlank() -> country
                else -> "Elsewhere"
            }
        }.toList().sortedByDescending { it.second.size }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 96.dp),
    ) {
        ScreenHeader(
            title = "Places",
            subtitle = if (places.isEmpty()) {
                "Every place you save, pinned."
            } else {
                "${places.size} place${if (places.size == 1) "" else "s"} in ${grouped.size} spot${if (grouped.size == 1) "" else "s"}"
            },
        )

        Spacer(Modifier.height(12.dp))

        if (places.isEmpty()) {
            EmptyState(
                emoji = "\u25C9",
                title = "No places yet",
                text = "Add something of kind \u201CPlace\u201D and give it coordinates \u2014 the editor can look them up from the title.",
            )
        } else {
            WorldDots(
                places = places,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .clip(RoundedCornerShape(14.dp)),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Dots are your saved places on a simple world grid.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            for ((city, list) in grouped) {
                Spacer(Modifier.height(18.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(city, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(8.dp))
                    Text("${list.size}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(6.dp))
                for (p in list) {
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .clickable { onOpenItem(p.id) },
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(kindOf(p.type).emoji, fontSize = 16.sp)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.title.ifBlank { "Untitled" }, fontSize = 15.sp)
                                val sub = p.attributes["category"]?.trim().orEmpty()
                                if (sub.isNotBlank()) {
                                    Text(
                                        sub,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (p.rating > 0) {
                                Text("\u2605 ${p.rating}", fontSize = 12.sp, color = Gold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** A dependency-free world view: graticule plus one dot per saved place. */
@Composable
private fun WorldDots(places: List<Extract>, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Canvas(modifier = modifier.background(scheme.surfaceVariant)) {
        val w = size.width
        val h = size.height
        val line = scheme.outlineVariant

        for (i in 1 until 6) {
            val x = w * i / 6f
            drawLine(color = line, start = Offset(x, 0f), end = Offset(x, h), strokeWidth = 1f)
        }
        for (i in 1 until 4) {
            val y = h * i / 4f
            drawLine(color = line, start = Offset(0f, y), end = Offset(w, y), strokeWidth = 1f)
        }
        drawLine(color = line, start = Offset(0f, h / 2f), end = Offset(w, h / 2f), strokeWidth = 2f)

        for (p in places) {
            val lat = p.lat ?: continue
            val lng = p.lng ?: continue
            val x = ((lng + 180.0) / 360.0 * w).toFloat()
            val y = ((90.0 - lat) / 180.0 * h).toFloat()
            drawCircle(color = scheme.primary.copy(alpha = 0.22f), radius = 10f, center = Offset(x, y))
            drawCircle(color = scheme.primary, radius = 4.5f, center = Offset(x, y))
        }
    }
}

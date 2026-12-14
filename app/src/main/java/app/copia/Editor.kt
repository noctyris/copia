package app.copia

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

@Composable
fun EditorScreen(id: String?, onDone: () -> Unit, onCancel: () -> Unit) {
    val existing = remember(id) { id?.let { Repo.extractById(it) } }
    val context = LocalContext.current

    var type by remember { mutableStateOf(existing?.type ?: "film") }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var creator by remember { mutableStateOf(existing?.creator ?: "") }
    var summary by remember { mutableStateOf(existing?.summary ?: "") }
    var notes by remember { mutableStateOf(existing?.notes ?: "") }
    var coverUrl by remember { mutableStateOf(existing?.coverUrl ?: "") }
    var link by remember { mutableStateOf(existing?.link ?: "") }
    var status by remember { mutableStateOf(existing?.status ?: "saved") }
    var rating by remember { mutableStateOf(existing?.rating ?: 0) }
    var tagsText by remember { mutableStateOf((existing?.tags ?: emptyList()).joinToString(", ")) }
    var latText by remember { mutableStateOf(existing?.lat?.toString() ?: "") }
    var lngText by remember { mutableStateOf(existing?.lng?.toString() ?: "") }
    var geoMessage by remember { mutableStateOf("") }
    var geoBusy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    val attrs = remember(id) {
        mutableStateMapOf<String, String>().apply {
            existing?.attributes?.forEach { (k, v) -> this[k] = v }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val saved = copyImageToFiles(context, uri)
            if (saved != null) coverUrl = saved
        }
    }

    val kind = kindOf(type)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 40.dp)
            .imePadding(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Cancel",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clickable { onCancel() }
                    .padding(end = 12.dp, top = 8.dp, bottom = 8.dp),
            )
            Spacer(Modifier.weight(1f))
            Button(onClick = {
                val cleanTitle = title.trim()
                if (cleanTitle.isEmpty()) {
                    error = "A title is required"
                    return@Button
                }
                val attributes = LinkedHashMap<String, String>()
                for (f in kindOf(type).fields) {
                    val v = attrs[f.key]?.trim().orEmpty()
                    if (v.isNotEmpty()) attributes[f.key] = v
                }
                val base = existing ?: Extract()
                Repo.saveExtract(
                    base.copy(
                        type = type,
                        title = cleanTitle,
                        creator = creator.trim(),
                        summary = summary.trim(),
                        notes = notes.trim(),
                        coverUrl = coverUrl.trim(),
                        link = link.trim(),
                        status = status,
                        rating = rating,
                        tags = tagsText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                        attributes = attributes,
                        lat = latText.trim().toDoubleOrNull(),
                        lng = lngText.trim().toDoubleOrNull(),
                    )
                )
                onDone()
            }) {
                Text(if (existing == null) "Add" else "Save")
            }
        }

        ScreenHeader(title = if (existing == null) "Add something" else "Edit")

        if (error.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(error, fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
        }

        FormLabel("Kind")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (k in KINDS) {
                FilterChip(
                    selected = type == k.key,
                    onClick = { type = k.key },
                    label = { Text("${k.emoji} ${k.label}", fontSize = 13.sp) },
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = title,
            onValueChange = { title = it; error = "" },
            label = { Text("Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = creator,
            onValueChange = { creator = it },
            label = { Text("Creator") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        for (f in kind.fields) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = attrs[f.key] ?: "",
                onValueChange = { attrs[f.key] = it },
                label = { Text(f.label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = summary,
            onValueChange = { summary = it },
            label = { Text("Short description") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Notes") },
            minLines = 4,
            maxLines = 12,
            modifier = Modifier.fillMaxWidth(),
        )

        FormLabel("Cover")
        Row(verticalAlignment = Alignment.CenterVertically) {
            CoverBox(
                coverUrl = coverUrl,
                emoji = kind.emoji,
                modifier = Modifier
                    .size(width = 76.dp, height = 100.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                OutlinedButton(
                    onClick = {
                        picker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Use a photo", fontSize = 13.sp) }
                if (coverUrl.isNotBlank()) {
                    TextButton(
                        onClick = { coverUrl = "" },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Clear cover", fontSize = 13.sp) }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = if (coverUrl.startsWith("http")) coverUrl else "",
            onValueChange = { coverUrl = it },
            label = { Text("Image URL") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        FormLabel("Link")
        OutlinedTextField(
            value = link,
            onValueChange = { link = it },
            label = { Text("https://") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        FormLabel("Status")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            for (s in STATUSES) {
                FilterChip(
                    selected = status == s.key,
                    onClick = { status = s.key },
                    label = { Text("${s.glyph} ${s.label}", fontSize = 13.sp) },
                )
            }
        }

        FormLabel("Rating")
        StarRow(value = rating, onChange = { rating = it }, size = 26.sp)

        FormLabel("Tags")
        OutlinedTextField(
            value = tagsText,
            onValueChange = { tagsText = it },
            label = { Text("comma, separated") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        FormLabel("Coordinates")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = latText,
                onValueChange = { latText = it },
                label = { Text("Latitude") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = lngText,
                onValueChange = { lngText = it },
                label = { Text("Longitude") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(
                onClick = {
                    val query = title.trim()
                    if (query.isBlank()) {
                        geoMessage = "Add a title first"
                        return@OutlinedButton
                    }
                    geoBusy = true
                    geoMessage = "Searching\u2026"
                    geocode(query) { result ->
                        geoBusy = false
                        if (result != null) {
                            latText = shortCoord(result.first)
                            lngText = shortCoord(result.second)
                            geoMessage = "Coordinates filled in"
                        } else {
                            geoMessage = "No match found"
                        }
                    }
                },
                enabled = !geoBusy,
            ) { Text("Find from title", fontSize = 13.sp) }
            Spacer(Modifier.width(10.dp))
            Text(geoMessage, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) { Text("Cancel") }
        }
    }
}

@Composable
private fun FormLabel(text: String) {
    Text(
        text = text.uppercase(),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 16.dp, bottom = 6.dp),
    )
}

/** Rounds a coordinate to 5 decimals without locale-dependent formatting. */
private fun shortCoord(value: Double): String =
    (Math.round(value * 100000.0) / 100000.0).toString()

/** Copies a picked photo into app storage and returns its absolute path. */
private fun copyImageToFiles(context: Context, uri: Uri): String? {
    return try {
        val dir = File(context.filesDir, "covers")
        if (!dir.exists()) dir.mkdirs()
        val target = File(dir, newId() + ".jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
        target.absolutePath
    } catch (t: Throwable) {
        null
    }
}

/** Nominatim lookup on a background thread; the callback runs on the main thread. */
private fun geocode(query: String, onResult: (Pair<Double, Double>?) -> Unit) {
    val handler = Handler(Looper.getMainLooper())
    val thread = Thread {
        var result: Pair<Double, Double>? = null
        try {
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = URL("https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&q=$encoded")
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            conn.setRequestProperty("Accept", "application/json")
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            val arr = JSONArray(body)
            if (arr.length() > 0) {
                val obj = arr.getJSONObject(0)
                val lat = obj.optString("lat", "").toDoubleOrNull()
                val lng = obj.optString("lon", "").toDoubleOrNull()
                if (lat != null && lng != null) result = Pair(lat, lng)
            }
        } catch (t: Throwable) {
            result = null
        }
        handler.post { onResult(result) }
    }
    thread.start()
}

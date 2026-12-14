package app.copia

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import java.util.UUID

/* ------------------------------------------------------------------ */
/* Kinds of things you can save                                        */
/* ------------------------------------------------------------------ */

data class FieldRef(val key: String, val label: String, val numeric: Boolean = false)

data class Kind(
    val key: String,
    val label: String,
    val plural: String,
    val emoji: String,
    val fields: List<FieldRef> = emptyList(),
)

val KINDS: List<Kind> = listOf(
    Kind("film", "Film", "Films", "\uD83C\uDFAC", listOf(
        FieldRef("director", "Director"), FieldRef("year", "Year", true),
        FieldRef("genre", "Genre"), FieldRef("runtime", "Runtime"),
    )),
    Kind("tvShow", "TV show", "TV shows", "\uD83D\uDCFA", listOf(
        FieldRef("creator", "Creator"), FieldRef("year", "Year", true),
        FieldRef("genre", "Genre"), FieldRef("seasons", "Seasons", true),
    )),
    Kind("book", "Book", "Books", "\uD83D\uDCDA", listOf(
        FieldRef("author", "Author"), FieldRef("year", "Year", true),
        FieldRef("genre", "Genre"), FieldRef("pages", "Pages", true),
    )),
    Kind("album", "Album", "Albums", "\uD83C\uDFB5", listOf(
        FieldRef("artist", "Artist"), FieldRef("year", "Year", true),
        FieldRef("genre", "Genre"), FieldRef("tracks", "Tracks", true),
    )),
    Kind("game", "Game", "Games", "\uD83C\uDFAE", listOf(
        FieldRef("developer", "Developer"), FieldRef("year", "Year", true),
        FieldRef("platform", "Platform"), FieldRef("genre", "Genre"),
    )),
    Kind("place", "Place", "Places", "\uD83D\uDCCD", listOf(
        FieldRef("city", "City"), FieldRef("country", "Country"),
        FieldRef("category", "Category"),
    )),
    Kind("recipe", "Recipe", "Recipes", "\uD83C\uDF73", listOf(
        FieldRef("cuisine", "Cuisine"), FieldRef("time", "Time"),
        FieldRef("servings", "Servings", true),
    )),
    Kind("product", "Product", "Products", "\uD83D\uDECD", listOf(
        FieldRef("brand", "Brand"), FieldRef("price", "Price"),
        FieldRef("category", "Category"),
    )),
    Kind("workout", "Workout", "Workouts", "\uD83C\uDFCB", listOf(
        FieldRef("focus", "Focus"), FieldRef("duration", "Duration"),
        FieldRef("equipment", "Equipment"),
    )),
    Kind("article", "Article", "Articles", "\uD83D\uDCC4", listOf(
        FieldRef("author", "Author"), FieldRef("publication", "Publication"),
    )),
    Kind("event", "Event", "Events", "\uD83C\uDF89", listOf(
        FieldRef("venue", "Venue"), FieldRef("date", "Date"), FieldRef("city", "City"),
    )),
    Kind("software", "Software", "Software", "\uD83D\uDCBE", listOf(
        FieldRef("maker", "Maker"), FieldRef("platform", "Platform"),
        FieldRef("license", "License"),
    )),
    Kind("tutorial", "Tutorial", "Tutorials", "\uD83E\uDDD1\u200D\uD83C\uDFEB", listOf(
        FieldRef("author", "Author"), FieldRef("platform", "Platform"),
    )),
    Kind("other", "Something", "Other", "\uD83D\uDDC2", emptyList()),
)

data class Status(val key: String, val label: String, val glyph: String)

val STATUSES: List<Status> = listOf(
    Status("saved", "Saved", "\u00B7"),
    Status("wishlist", "Wishlist", "\u2606"),
    Status("doing", "In progress", "\u25D0"),
    Status("done", "Done", "\u2713"),
)

val MOODS: List<String> = listOf("\uD83D\uDE04", "\uD83D\uDE42", "\uD83D\uDE10", "\uD83D\uDE15", "\uD83D\uDE29", "\uD83E\uDD29", "\uD83E\uDD71", "\uD83D\uDE22")

fun kindOf(key: String): Kind = KINDS.firstOrNull { it.key == key } ?: KINDS.last()

fun statusOf(key: String): Status = STATUSES.firstOrNull { it.key == key } ?: STATUSES.first()

/* ------------------------------------------------------------------ */
/* Records                                                            */
/* ------------------------------------------------------------------ */

data class Extract(
    val id: String = newId(),
    val type: String = "other",
    val title: String = "",
    val creator: String = "",
    val summary: String = "",
    val notes: String = "",
    val coverUrl: String = "",
    val link: String = "",
    val status: String = "saved",
    val rating: Int = 0,
    val tags: List<String> = emptyList(),
    val attributes: Map<String, String> = emptyMap(),
    val lat: Double? = null,
    val lng: Double? = null,
    val collectionIds: List<String> = emptyList(),
    val createdAt: String = nowIso(),
    val updatedAt: String = nowIso(),
)

data class Shelf(
    val id: String = newId(),
    val title: String = "",
    val description: String = "",
    val pinned: Boolean = false,
    val createdAt: String = nowIso(),
    val updatedAt: String = nowIso(),
)

data class CheckItem(
    val id: String = newId(),
    val text: String = "",
    val done: Boolean = false,
)

data class CheckList(
    val id: String = newId(),
    val title: String = "",
    val description: String = "",
    val items: List<CheckItem> = emptyList(),
    val createdAt: String = nowIso(),
    val updatedAt: String = nowIso(),
)

data class JournalEntry(
    val id: String = newId(),
    val date: String = todayIso(),
    val mood: String = "",
    val text: String = "",
    val tags: List<String> = emptyList(),
    val createdAt: String = nowIso(),
    val updatedAt: String = nowIso(),
)

/* ------------------------------------------------------------------ */
/* Helpers                                                            */
/* ------------------------------------------------------------------ */

fun newId(): String = UUID.randomUUID().toString()

fun nowIso(): String = Instant.now().toString()

fun todayIso(): String = LocalDate.now().toString()

fun subtitleOf(e: Extract): String {
    val kind = kindOf(e.type)
    for (f in kind.fields) {
        val v = e.attributes[f.key]
        if (!v.isNullOrBlank()) return v
    }
    return if (e.creator.isBlank()) kind.label else e.creator
}

fun formatDate(iso: String): String = try {
    val date = Instant.parse(iso).atZone(ZoneId.systemDefault()).toLocalDate()
    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault()))
} catch (t: Throwable) {
    iso.take(10)
}

fun formatDay(isoDate: String): String = try {
    val date = LocalDate.parse(isoDate)
    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(Locale.getDefault()))
} catch (t: Throwable) {
    isoDate
}

fun matchesQuery(e: Extract, query: String): Boolean {
    if (query.isBlank()) return true
    val q = query.trim().lowercase(Locale.getDefault())
    val hay = StringBuilder()
    hay.append(e.title).append(' ').append(e.creator).append(' ').append(e.summary)
        .append(' ').append(e.notes).append(' ').append(e.link)
    for (t in e.tags) hay.append(' ').append(t)
    for (v in e.attributes.values) hay.append(' ').append(v)
    return hay.toString().lowercase(Locale.getDefault()).contains(q)
}

/* ------------------------------------------------------------------ */
/* JSON                                                               */
/* ------------------------------------------------------------------ */

private fun JSONObject.text(key: String): String =
    if (isNull(key)) "" else optString(key, "")

private fun JSONObject.textList(key: String): List<String> {
    val arr = optJSONArray(key) ?: return emptyList()
    val out = ArrayList<String>(arr.length())
    for (i in 0 until arr.length()) {
        val s = arr.optString(i, "")
        if (s.isNotBlank()) out.add(s)
    }
    return out
}

private fun JSONObject.optDoubleOrNull(key: String): Double? {
    if (isNull(key)) return null
    val v = optDouble(key, Double.NaN)
    return if (v.isNaN()) null else v
}

fun Extract.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("type", type)
    put("title", title)
    put("creator", creator)
    put("summary", summary)
    put("notes", notes)
    put("coverUrl", coverUrl)
    put("link", link)
    put("status", status)
    put("rating", rating)
    put("tags", JSONArray(tags))
    put("attributes", JSONObject(attributes))
    put("lat", lat ?: JSONObject.NULL)
    put("lng", lng ?: JSONObject.NULL)
    put("collectionIds", JSONArray(collectionIds))
    put("createdAt", createdAt)
    put("updatedAt", updatedAt)
}

fun extractFromJson(o: JSONObject): Extract {
    val attributes = LinkedHashMap<String, String>()
    o.optJSONObject("attributes")?.let { a ->
        for (key in a.keys()) {
            val v = a.optString(key, "")
            if (v.isNotBlank()) attributes[key] = v
        }
    }
    val type = o.text("type").ifBlank { "other" }
    val status = o.text("status")
    return Extract(
        id = o.text("id").ifBlank { newId() },
        type = if (KINDS.any { it.key == type }) type else "other",
        title = o.text("title"),
        creator = o.text("creator"),
        summary = o.text("summary"),
        notes = o.text("notes"),
        coverUrl = o.text("coverUrl"),
        link = o.text("link"),
        status = if (STATUSES.any { it.key == status }) status else "saved",
        rating = o.optInt("rating", 0).coerceIn(0, 5),
        tags = o.textList("tags"),
        attributes = attributes,
        lat = o.optDoubleOrNull("lat"),
        lng = o.optDoubleOrNull("lng"),
        collectionIds = o.textList("collectionIds"),
        createdAt = o.text("createdAt").ifBlank { nowIso() },
        updatedAt = o.text("updatedAt").ifBlank { nowIso() },
    )
}

fun Shelf.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("title", title)
    put("description", description)
    put("pinned", pinned)
    put("createdAt", createdAt)
    put("updatedAt", updatedAt)
}

fun shelfFromJson(o: JSONObject): Shelf = Shelf(
    id = o.text("id").ifBlank { newId() },
    title = o.text("title"),
    description = o.text("description"),
    pinned = o.optBoolean("pinned", false),
    createdAt = o.text("createdAt").ifBlank { nowIso() },
    updatedAt = o.text("updatedAt").ifBlank { nowIso() },
)

fun CheckItem.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("text", text)
    put("done", done)
}

fun checkItemFromJson(o: JSONObject): CheckItem = CheckItem(
    id = o.text("id").ifBlank { newId() },
    text = o.text("text"),
    done = o.optBoolean("done", false),
)

fun CheckList.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("title", title)
    put("description", description)
    put("items", JSONArray().also { arr -> items.forEach { arr.put(it.toJson()) } })
    put("createdAt", createdAt)
    put("updatedAt", updatedAt)
}

fun checkListFromJson(o: JSONObject): CheckList {
    val items = ArrayList<CheckItem>()
    o.optJSONArray("items")?.let { arr ->
        for (i in 0 until arr.length()) {
            arr.optJSONObject(i)?.let { items.add(checkItemFromJson(it)) }
        }
    }
    return CheckList(
        id = o.text("id").ifBlank { newId() },
        title = o.text("title"),
        description = o.text("description"),
        items = items,
        createdAt = o.text("createdAt").ifBlank { nowIso() },
        updatedAt = o.text("updatedAt").ifBlank { nowIso() },
    )
}

fun JournalEntry.toJson(): JSONObject = JSONObject().apply {
    put("id", id)
    put("date", date)
    put("mood", mood)
    put("text", text)
    put("tags", JSONArray(tags))
    put("createdAt", createdAt)
    put("updatedAt", updatedAt)
}

fun journalFromJson(o: JSONObject): JournalEntry = JournalEntry(
    id = o.text("id").ifBlank { newId() },
    date = o.text("date").ifBlank { todayIso() },
    mood = o.text("mood"),
    text = o.text("text"),
    tags = o.textList("tags"),
    createdAt = o.text("createdAt").ifBlank { nowIso() },
    updatedAt = o.text("updatedAt").ifBlank { nowIso() },
)

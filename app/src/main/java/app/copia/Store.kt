package app.copia

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Single source of truth. Everything lives in one JSON file in the app's private
 * storage: no account, no server, no telemetry.
 */
object Repo {

    private var ctx: Context? = null

    var extracts by mutableStateOf<List<Extract>>(emptyList())
        private set

    var shelves by mutableStateOf<List<Shelf>>(emptyList())
        private set

    var lists by mutableStateOf<List<CheckList>>(emptyList())
        private set

    var journal by mutableStateOf<List<JournalEntry>>(emptyList())
        private set

    var visitedCountries by mutableStateOf<Set<String>>(emptySet())
        private set

    fun init(context: Context) {
        if (ctx != null) return
        ctx = context.applicationContext
        load()
    }

    private fun file(): File = File(ctx!!.filesDir, "library.json")

    private fun load() {
        try {
            val f = file()
            if (!f.exists()) return
            val root = JSONObject(f.readText())
            extracts = readArray(root, "extracts") { extractFromJson(it) }
            shelves = readArray(root, "shelves") { shelfFromJson(it) }
            lists = readArray(root, "lists") { checkListFromJson(it) }
            journal = readArray(root, "journal") { journalFromJson(it) }
            val codes = root.optJSONArray("visitedCountries")
            if (codes != null) {
                val set = LinkedHashSet<String>()
                for (i in 0 until codes.length()) set.add(codes.optString(i, ""))
                set.remove("")
                visitedCountries = set
            }
        } catch (t: Throwable) {
            // A corrupt file must never stop the app from opening.
        }
    }

    private fun <T> readArray(root: JSONObject, key: String, parse: (JSONObject) -> T): List<T> {
        val arr = root.optJSONArray(key) ?: return emptyList()
        val out = ArrayList<T>(arr.length())
        for (i in 0 until arr.length()) {
            arr.optJSONObject(i)?.let { out.add(parse(it)) }
        }
        return out
    }

    private fun payload(): JSONObject {
        val root = JSONObject()
        root.put("app", "copia")
        root.put("schema", 1)
        root.put("exportedAt", nowIso())
        root.put("extracts", JSONArray().also { a -> extracts.forEach { a.put(it.toJson()) } })
        root.put("shelves", JSONArray().also { a -> shelves.forEach { a.put(it.toJson()) } })
        root.put("lists", JSONArray().also { a -> lists.forEach { a.put(it.toJson()) } })
        root.put("journal", JSONArray().also { a -> journal.forEach { a.put(it.toJson()) } })
        root.put("visitedCountries", JSONArray(visitedCountries.toList()))
        return root
    }

    private fun persist() {
        val c = ctx ?: return
        try {
            File(c.filesDir, "library.json").writeText(payload().toString())
        } catch (t: Throwable) {
            // Storage full or permission problem: keep the in-memory state usable.
        }
    }

    /* ---------------- extracts ---------------- */

    fun extractById(id: String): Extract? = extracts.firstOrNull { it.id == id }

    fun shelfById(id: String): Shelf? = shelves.firstOrNull { it.id == id }

    fun listById(id: String): CheckList? = lists.firstOrNull { it.id == id }

    fun extractsInShelf(shelfId: String): List<Extract> =
        extracts.filter { it.collectionIds.contains(shelfId) }

    fun saveExtract(e: Extract) {
        val record = e.copy(updatedAt = nowIso())
        val idx = extracts.indexOfFirst { it.id == record.id }
        extracts = if (idx >= 0) {
            extracts.toMutableList().also { it[idx] = record }
        } else {
            listOf(record) + extracts
        }
        persist()
    }

    fun deleteExtract(id: String) {
        extracts = extracts.filterNot { it.id == id }
        persist()
    }

    /* ---------------- shelves ---------------- */

    fun saveShelf(s: Shelf) {
        val record = s.copy(updatedAt = nowIso())
        val idx = shelves.indexOfFirst { it.id == record.id }
        shelves = if (idx >= 0) {
            shelves.toMutableList().also { it[idx] = record }
        } else {
            shelves + record
        }
        persist()
    }

    fun deleteShelf(id: String) {
        shelves = shelves.filterNot { it.id == id }
        extracts = extracts.map { e ->
            if (e.collectionIds.contains(id)) e.copy(collectionIds = e.collectionIds - id) else e
        }
        persist()
    }

    fun setInShelf(extractId: String, shelfId: String, inShelf: Boolean) {
        extracts = extracts.map { e ->
            if (e.id != extractId) return@map e
            val ids = if (inShelf) (e.collectionIds + shelfId).distinct() else e.collectionIds - shelfId
            e.copy(collectionIds = ids, updatedAt = nowIso())
        }
        persist()
    }

    /* ---------------- lists ---------------- */

    fun saveList(l: CheckList) {
        val record = l.copy(updatedAt = nowIso())
        val idx = lists.indexOfFirst { it.id == record.id }
        lists = if (idx >= 0) {
            lists.toMutableList().also { it[idx] = record }
        } else {
            listOf(record) + lists
        }
        persist()
    }

    fun deleteList(id: String) {
        lists = lists.filterNot { it.id == id }
        persist()
    }

    /* ---------------- journal ---------------- */

    fun saveJournal(j: JournalEntry) {
        val record = j.copy(updatedAt = nowIso())
        val rest = journal.filterNot { it.id == record.id }
        journal = (rest + record).sortedByDescending { it.date }
        persist()
    }

    fun deleteJournal(id: String) {
        journal = journal.filterNot { it.id == id }
        persist()
    }

    /* ---------------- travel ---------------- */

    fun toggleVisited(code: String) {
        visitedCountries = if (visitedCountries.contains(code)) {
            visitedCountries - code
        } else {
            visitedCountries + code
        }
        persist()
    }

    /* ---------------- import / export ---------------- */

    fun exportJson(): String = payload().toString(2)

    /**
     * Accepts our own backup, an Albo account export, or a bare JSON array.
     * Existing records are never overwritten. Returns how many items were added.
     */
    fun importJson(text: String): Int {
        val parsed = try {
            JSONObject(text)
        } catch (t: Throwable) {
            null
        }
        val arr: JSONArray = when {
            parsed != null -> parsed.optJSONArray("extracts")
                ?: parsed.optJSONArray("items")
                ?: JSONArray()
            else -> try {
                JSONArray(text)
            } catch (t: Throwable) {
                JSONArray()
            }
        }

        val incoming = ArrayList<Extract>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            incoming.add(importedExtract(obj))
        }

        val fresh = incoming.filter { e ->
            extracts.none { it.id == e.id } && incoming.count { it.id == e.id } >= 1
        }
        val deduped = ArrayList<Extract>()
        val seen = HashSet<String>()
        for (e in fresh) {
            if (seen.add(e.id) && extracts.none { it.id == e.id }) deduped.add(e)
        }
        if (deduped.isNotEmpty()) extracts = deduped + extracts

        parsed?.optJSONArray("collections")?.let { addShelves(it) }
        parsed?.optJSONArray("shelves")?.let { addShelves(it) }
        parsed?.optJSONArray("lists")?.let { addLists(it) }
        parsed?.optJSONArray("journal")?.let { addJournal(it) }

        persist()
        return deduped.size
    }

    private fun addShelves(arr: JSONArray) {
        val incoming = ArrayList<Shelf>()
        for (i in 0 until arr.length()) {
            arr.optJSONObject(i)?.let { incoming.add(shelfFromJson(it)) }
        }
        val newOnes = incoming.filter { s -> shelves.none { it.id == s.id } }
        if (newOnes.isNotEmpty()) shelves = shelves + newOnes
    }

    private fun addLists(arr: JSONArray) {
        val incoming = ArrayList<CheckList>()
        for (i in 0 until arr.length()) {
            arr.optJSONObject(i)?.let { incoming.add(checkListFromJson(it)) }
        }
        val newOnes = incoming.filter { l -> lists.none { it.id == l.id } }
        if (newOnes.isNotEmpty()) lists = newOnes + lists
    }

    private fun addJournal(arr: JSONArray) {
        val incoming = ArrayList<JournalEntry>()
        for (i in 0 until arr.length()) {
            arr.optJSONObject(i)?.let { incoming.add(journalFromJson(it)) }
        }
        val newOnes = incoming.filter { j -> journal.none { it.id == j.id } }
        if (newOnes.isNotEmpty()) journal = (journal + newOnes).sortedByDescending { it.date }
    }

    /**
     * Reads our own fields first, then the names Albo's API uses, so a real
     * Albo export can be imported as-is.
     */
    private fun importedExtract(o: JSONObject): Extract {
        val typeRaw = o.optJSONObject("typeDetails")?.optString("type", "").orEmpty()
            .ifBlank { o.optString("type", "") }

        val cover = o.optString("coverUrl", "").ifBlank {
            o.optJSONObject("coverImage")?.optString("url", "").orEmpty().ifBlank {
                o.optJSONArray("coverImages")?.optJSONObject(0)?.optString("url", "").orEmpty()
            }
        }

        val tags = ArrayList<String>()
        o.optJSONArray("tags")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i)
                val value = if (obj != null) obj.optString("name", "") else arr.optString(i, "")
                if (value.isNotBlank()) tags.add(value)
            }
        }

        val coords = o.optJSONObject("coordinates")
        val lat = o.optDoubleOrNull("lat")
            ?: coords?.optDouble("latitude", Double.NaN)?.takeIf { !it.isNaN() }
        val lng = o.optDoubleOrNull("lng")
            ?: coords?.optDouble("longitude", Double.NaN)?.takeIf { !it.isNaN() }

        val statusRaw = o.optString("status", "")
        val status = when {
            statusRaw == "COMPLETED" || o.optBoolean("isDone", false) -> "done"
            o.optBoolean("wishlist", false) -> "wishlist"
            statusRaw == "IN_PROGRESS" -> "doing"
            else -> o.optString("status", "saved").let { s ->
                if (STATUSES.any { it.key == s }) s else "saved"
            }
        }

        val rating = o.optJSONObject("verdict")?.optInt("rating", 0)
            ?: o.optInt("rating", 0)

        val base = extractFromJson(o)
        return base.copy(
            type = if (KINDS.any { it.key == typeRaw }) typeRaw else "other",
            title = o.optString("title", ""),
            creator = o.optString("creator", "").ifBlank { o.optString("author", "") },
            summary = o.optString("summary", "").ifBlank { o.optString("shortDescription", "") },
            notes = o.optString("notes", "").ifBlank { o.optString("longDescription", "") },
            coverUrl = cover,
            link = o.optString("link", "").ifBlank { o.optString("website", "") }
                .ifBlank { o.optString("shareData", "") },
            status = status,
            rating = rating.coerceIn(0, 5),
            tags = tags,
            lat = lat,
            lng = lng,
            collectionIds = o.optJSONArray("currentCollectionIds")?.let { arr ->
                val ids = ArrayList<String>()
                for (i in 0 until arr.length()) ids.add(arr.optString(i, ""))
                ids.filter { it.isNotBlank() }
            } ?: base.collectionIds,
        )
    }

    /* ---------------- bulk ---------------- */

    fun wipeAll() {
        extracts = emptyList()
        shelves = emptyList()
        lists = emptyList()
        journal = emptyList()
        visitedCountries = emptySet()
        persist()
    }

    fun demo() {
        val shelfWatch = Shelf(title = "Things to watch", description = "Saved from trailers and group chats.")
        val shelfTokyo = Shelf(title = "Tokyo, April", description = "Everything to try while we are there.")
        val shelfCook = Shelf(title = "Cook this soon", description = "Recipes that looked doable on a weekday.")
        shelves = shelves + listOf(shelfWatch, shelfTokyo, shelfCook)

        val items = listOf(
            Extract(
                type = "film", title = "Perfect Days", creator = "Wim Wenders",
                attributes = mapOf("director" to "Wim Wenders", "year" to "2023", "genre" to "Drama", "runtime" to "124 min"),
                summary = "A cleaner in Tokyo, his cassette tapes, and the small rituals that make a life.",
                notes = "Watched on a rainy Sunday. The kind of film that makes you want to ride a bike at dawn.",
                status = "done", rating = 5, tags = listOf("quiet", "japan", "rewatch"),
                collectionIds = listOf(shelfWatch.id, shelfTokyo.id),
            ),
            Extract(
                type = "book", title = "The Summer Book", creator = "Tove Jansson",
                attributes = mapOf("author" to "Tove Jansson", "year" to "1972", "genre" to "Fiction", "pages" to "172"),
                summary = "A grandmother and a granddaughter on a small island in the Gulf of Finland.",
                notes = "Read it in two sittings. Nothing much happens and that is the whole point.",
                status = "done", rating = 4, tags = listOf("islands", "summer"),
            ),
            Extract(
                type = "place", title = "Kanda Matsuya",
                attributes = mapOf("city" to "Tokyo", "country" to "Japan", "category" to "Soba restaurant"),
                summary = "A 140-year-old soba shop near Kanda station.",
                notes = "Go before noon, order the seiro, sit at the counter.",
                lat = 35.6969, lng = 139.7657, status = "wishlist", tags = listOf("food", "old tokyo"),
                collectionIds = listOf(shelfTokyo.id),
            ),
            Extract(
                type = "place", title = "Todoroki Valley",
                attributes = mapOf("city" to "Tokyo", "country" to "Japan", "category" to "Walk"),
                summary = "A ravine of trees and a stream, still inside the city.",
                lat = 35.6022, lng = 139.6471, status = "wishlist", tags = listOf("walk", "green"),
                collectionIds = listOf(shelfTokyo.id),
            ),
            Extract(
                type = "place", title = "Mount Bromo",
                attributes = mapOf("city" to "East Java", "country" to "Indonesia", "category" to "Volcano"),
                summary = "An active volcano and a sunrise hike above a sea of ash.",
                lat = -7.9424, lng = 112.9532, status = "done", rating = 4,
                notes = "Cold at 4am. Worth it.", tags = listOf("hiking", "indonesia"),
            ),
            Extract(
                type = "place", title = "Barrafina Dean Street",
                attributes = mapOf("city" to "London", "country" to "United Kingdom", "category" to "Tapas"),
                lat = 51.5138, lng = -0.1329, status = "done", rating = 5,
                notes = "Sit at the counter. Order the tortilla the second it comes out.",
                tags = listOf("food", "london"),
            ),
            Extract(
                type = "recipe", title = "Miso butter pasta",
                attributes = mapOf("cuisine" to "Japanese-ish", "time" to "15 min", "servings" to "2"),
                summary = "One pan, five ingredients, no excuses.",
                notes = "1. Boil pasta. 2. Melt 30g butter with a spoon of white miso and a splash of pasta water. 3. Toss, black pepper, spring onion.",
                status = "doing", tags = listOf("weeknight", "pasta"), collectionIds = listOf(shelfCook.id),
            ),
            Extract(
                type = "recipe", title = "Cold sesame noodles",
                attributes = mapOf("cuisine" to "Sichuan", "time" to "20 min", "servings" to "2"),
                notes = "Sesame paste, soy, black vinegar, chilli oil, a little sugar. Cucumber cut thin.",
                tags = listOf("summer", "pasta"), collectionIds = listOf(shelfCook.id),
            ),
            Extract(
                type = "album", title = "Blue", creator = "Joni Mitchell",
                attributes = mapOf("artist" to "Joni Mitchell", "year" to "1971", "genre" to "Folk", "tracks" to "10"),
                notes = "A Little Green, on headphones, on a train.",
                status = "done", rating = 5, tags = listOf("rainy day"),
            ),
            Extract(
                type = "game", title = "Outer Wilds",
                attributes = mapOf("developer" to "Mobius Digital", "year" to "2019", "platform" to "PC", "genre" to "Exploration"),
                summary = "A solar system stuck in a 22-minute loop.",
                notes = "Do not read anything about it first.",
                status = "done", rating = 5, tags = listOf("space", "spoiler-free"),
            ),
            Extract(
                type = "tvShow", title = "Detectorists",
                attributes = mapOf("creator" to "Mackenzie Crook", "year" to "2014", "genre" to "Comedy", "seasons" to "3"),
                status = "doing", rating = 4, notes = "Gentle in a way that is hard to do.",
                tags = listOf("comfort"), collectionIds = listOf(shelfWatch.id),
            ),
            Extract(
                type = "product", title = "Kinto Unitea cup",
                attributes = mapOf("brand" to "Kinto", "price" to "\u20AC28", "category" to "Homeware"),
                notes = "The 250ml one, amber.", status = "wishlist",
                tags = listOf("gift idea"), collectionIds = listOf(shelfTokyo.id),
            ),
        )
        extracts = items + extracts

        lists = lists + CheckList(
            title = "Tokyo, day one",
            description = "Keep it simple: one neighbourhood, no rushing.",
            items = listOf(
                CheckItem(text = "Kanda Matsuya for soba"),
                CheckItem(text = "Walk the Todoroki valley"),
                CheckItem(text = "Buy the Kinto cup at Kappabashi"),
                CheckItem(text = "Book the train to Kamakura", done = true),
            ),
        )

        journal = (journal + JournalEntry(
            mood = "\uD83D\uDE42",
            text = "Added a few things I have been meaning to remember: a soba shop, a ravine, a cup.",
            tags = listOf("start"),
        )).sortedByDescending { it.date }

        persist()
    }
}

private fun JSONObject.optDoubleOrNull(key: String): Double? {
    if (isNull(key)) return null
    val v = optDouble(key, Double.NaN)
    return if (v.isNaN()) null else v
}

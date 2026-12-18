package io.github.striderape.bettertasks

import android.content.Context
import android.util.AtomicFile
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

enum class Priority { HIGH, MEDIUM, LOW }

data class Item(
    val id: Long,
    val title: String,
    val priority: Priority,
    val created: Long,
    val done: Boolean = false,
    val doneAt: Long = 0,
)

/** All items, kept in memory and saved to a small JSON file. Every change refreshes the widget. */
object ItemStore {
    /** Most important first, then oldest first. */
    val ORDER: Comparator<Item> = compareBy({ it.priority.ordinal }, { it.created })

    private const val TAG = "ItemStore"
    private val state = MutableStateFlow<List<Item>>(emptyList())
    val items: StateFlow<List<Item>> = state.asStateFlow()

    @Volatile
    private var file: AtomicFile? = null

    fun init(context: Context) {
        if (file != null) return
        synchronized(this) {
            if (file != null) return
            val f = AtomicFile(File(context.applicationContext.filesDir, "items.json"))
            state.value = read(f)
            file = f
        }
    }

    /** Items still to check, in widget order. */
    fun pending(context: Context): List<Item> {
        init(context)
        return state.value.filter { !it.done }.sortedWith(ORDER)
    }

    fun add(context: Context, title: String, priority: Priority) = change(context) { list ->
        val id = (list.maxOfOrNull { it.id } ?: 0) + 1
        list + Item(id, title, priority, System.currentTimeMillis())
    }

    fun update(context: Context, item: Item) = change(context) { list ->
        list.map { if (it.id == item.id) item else it }
    }

    fun setDone(context: Context, id: Long, done: Boolean) = change(context) { list ->
        val now = System.currentTimeMillis()
        list.map { if (it.id == id) it.copy(done = done, doneAt = if (done) now else 0) else it }
    }

    fun delete(context: Context, id: Long) = change(context) { list -> list.filterNot { it.id == id } }

    /**
     * Puts a deleted item back (for Undo), under a fresh id. The list keeps a swiped row's
     * "dismissed" state by its id, so coming back under the old id would delete it again at once.
     */
    fun restore(context: Context, item: Item) = change(context) { list ->
        val id = maxOf(list.maxOfOrNull { it.id } ?: 0, item.id) + 1
        list + item.copy(id = id)
    }


    private fun change(context: Context, transform: (List<Item>) -> List<Item>) {
        init(context)
        synchronized(this) {
            val next = transform(state.value)
            write(file!!, next)
            state.value = next
        }
        PriorityWidget.updateAll(context.applicationContext)
    }

    private fun read(f: AtomicFile): List<Item> = try {
        val array = JSONArray(String(f.readFully()))
        (0 until array.length()).map { array.getJSONObject(it).toItem() }
    } catch (_: FileNotFoundException) {
        emptyList()
    } catch (e: Exception) {
        Log.e(TAG, "Could not read items", e)
        emptyList()
    }

    private fun write(f: AtomicFile, items: List<Item>) {
        val json = JSONArray(items.map { it.toJson() }).toString()
        val out = f.startWrite()
        try {
            out.write(json.toByteArray())
            f.finishWrite(out)
        } catch (e: IOException) {
            f.failWrite(out)
            Log.e(TAG, "Could not save items", e)
        }
    }

    private fun Item.toJson() = JSONObject()
        .put("id", id)
        .put("title", title)
        .put("priority", priority.name)
        .put("created", created)
        .put("done", done)
        .put("doneAt", doneAt)

    private fun JSONObject.toItem() = Item(
        id = getLong("id"),
        title = getString("title"),
        priority = runCatching { Priority.valueOf(getString("priority")) }.getOrDefault(Priority.MEDIUM),
        created = optLong("created"),
        done = optBoolean("done"),
        doneAt = optLong("doneAt"),
    )
}

package net.robertoaiello.spiagge_italia_v2.data.local

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class ChecklistItem(
    val id: String,
    val label: String,
    val checked: Boolean = false,
)

class BeachChecklistStorage(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(defaultLabels: List<String>): List<ChecklistItem> {
        val raw = prefs.getString(KEY_ITEMS, null)
        if (raw == null) {
            val seeded = defaultLabels.map { label ->
                ChecklistItem(
                    id = UUID.randomUUID().toString(),
                    label = label,
                    checked = false,
                )
            }
            save(seeded)
            return seeded
        }
        return runCatching {
            json.decodeFromString(ListSerializer(ChecklistItem.serializer()), raw)
        }.getOrElse { emptyList() }
    }

    fun save(items: List<ChecklistItem>) {
        val encoded = json.encodeToString(ListSerializer(ChecklistItem.serializer()), items)
        prefs.edit().putString(KEY_ITEMS, encoded).apply()
    }

    private companion object {
        const val PREFS_NAME = "spiagge_beach_checklist"
        const val KEY_ITEMS = "items_json"
        val json = Json { ignoreUnknownKeys = true }
    }
}

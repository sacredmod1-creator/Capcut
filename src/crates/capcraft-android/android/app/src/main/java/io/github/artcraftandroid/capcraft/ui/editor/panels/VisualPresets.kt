// SPDX-License-Identifier: AGPL-3.0-or-later
package io.github.artcraftandroid.capcraft.ui.editor.panels

import java.util.Locale
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

/** Immutable on-disk records. Native effect/clip/asset paths are deliberately not stored. */
data class VisualPreset(
    val id: String,
    val name: String,
    val kind: String,
    val packageId: String,
    val values: Map<String, Double>,
)

data class PresetKnob(val key: String, val min: Double, val max: Double, val default: Double)
data class PresetPackage(val id: String, val kind: String, val name: String, val category: String, val knobs: List<PresetKnob>)

object VisualPresets {
    const val MAX_PRESETS = 80
    const val MAX_KNOBS = 16
    const val MAX_NAME = 48
    private const val MAX_JSON = 256_000
    private val packagePattern = Regex("[a-z][a-z0-9.-]{1,100}")
    private val knobPattern = Regex("[A-Za-z][A-Za-z0-9_.-]{0,63}")
    private val uuidPattern = Regex("[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}")

    fun name(input: String): String {
        val n = input.trim()
        require(n.isNotEmpty() && n.length <= MAX_NAME && n.none { it.isISOControl() }) {
            "Use a preset name of 1–$MAX_NAME characters."
        }
        return n
    }
    private fun supported(kind: String, pkg: String) =
        kind in setOf("effect", "filter") && packagePattern.matches(pkg) && !pkg.startsWith("user.")

    private fun validateSchema(p: PresetPackage): Map<String, PresetKnob> {
        require(supported(p.kind, p.id)) { "This is not a supported built-in visual effect." }
        require(p.knobs.isNotEmpty() && p.knobs.size <= MAX_KNOBS) { "No reusable numeric controls for this effect." }
        require(p.knobs.all {
            knobPattern.matches(it.key) && it.min.isFinite() && it.max.isFinite() && it.default.isFinite() &&
                it.min < it.max && it.max < 1e6 && it.default in it.min..it.max
        }) { "Effect controls are not compatible with this preset." }
        val schema = p.knobs.associateBy { it.key }
        require(schema.size == p.knobs.size) { "Effect control names are ambiguous." }
        return schema
    }

    /** Captures explicit validated controls and every editable default, not clip media or paths. */
    fun capture(p: PresetPackage, chain: JSONArray, presetName: String): VisualPreset {
        val schema = validateSchema(p)
        val matches = (0 until chain.length()).mapNotNull {
            chain.optJSONObject(it)?.takeIf { link -> link.optString("id") == p.id }
        }
        require(matches.size == 1) { "Select one instance of this effect on a video or image first." }
        val link = matches.single()
        val params = if (link.has("params")) {
            link.optJSONObject("params") ?: throw IllegalArgumentException("This effect has unsupported settings.")
        } else JSONObject()
        require(params.keys().asSequence().all { it in schema }) { "This effect has settings that cannot be saved as a numeric preset." }
        val values = schema.mapValues { (key, knob) ->
            val raw = if (params.has(key)) params.opt(key) else knob.default
            val number = (raw as? Number)?.toDouble()
            require(number != null && number.isFinite() && number in knob.min..knob.max) {
                "Effect setting “$key” is out of range."
            }
            number
        }
        return VisualPreset(UUID.randomUUID().toString(), name(presetName), p.kind, p.id, values)
    }

    /** Stale package IDs, changed control schemas, malformed or out-of-range values must not be applied. */
    fun validated(preset: VisualPreset, p: PresetPackage): JSONObject {
        require(preset.packageId == p.id && preset.kind == p.kind) { "This effect is no longer available." }
        val schema = validateSchema(p)
        require(preset.values.keys == schema.keys) { "This preset is incompatible with the current effect controls." }
        val result = JSONObject()
        for ((key, knob) in schema) {
            val v = preset.values.getValue(key)
            require(v.isFinite() && v in knob.min..knob.max) { "Saved effect setting “$key” is no longer valid." }
            result.put(key, v)
        }
        return result
    }

    /** Prepare exactly one native clip-chain update, preserving all unrelated links, order and params. */
    fun apply(chain: JSONArray, preset: VisualPreset, p: PresetPackage, filterIds: Set<String>): JSONArray {
        val values = validated(preset, p)
        require((0 until chain.length()).all { chain.optJSONObject(it) != null }) { "Clip effect chain is not valid." }
        val links = (0 until chain.length()).map { JSONObject(chain.getJSONObject(it).toString()) }
        val result = JSONArray()
        if (p.kind == "effect") {
            val matches = links.count { it.optString("id") == p.id }
            require(matches <= 1) { "This clip contains multiple instances of the effect. Remove the duplicate first." }
            if (matches == 0) require(links.size < EffectStack.MAX_EFFECTS) {
                "This clip already has ${EffectStack.MAX_EFFECTS} effects. Remove one first."
            }
            links.forEach { link ->
                if (link.optString("id") == p.id) {
                    link.put("params", values)
                }
                result.put(link)
            }
            if (matches == 0) result.put(JSONObject().put("id", p.id).put("params", values))
        } else {
            // Filters remain single-look only. Existing Adjust, video effects, masks,
            // and non-filter links stay exactly where they were.
            require(p.id in filterIds) { "This filter is no longer available." }
            val existing = links.filter { it.optString("id") in filterIds }
            if (existing.isEmpty()) require(links.size < EffectStack.MAX_EFFECTS) {
                "This clip already has ${EffectStack.MAX_EFFECTS} effects. Remove one first."
            }
            var placed = false
            links.forEach { link ->
                if (link.optString("id") in filterIds) {
                    if (!placed) {
                        if (link.optString("id") == p.id) result.put(link.put("params", values))
                        else result.put(JSONObject().put("id", p.id).put("params", values))
                        placed = true
                    }
                } else result.put(link)
            }
            if (!placed) result.put(JSONObject().put("id", p.id).put("params", values))
        }
        return result
    }

    private fun checked(record: VisualPreset): VisualPreset {
        require(uuidPattern.matches(record.id) && supported(record.kind, record.packageId))
        require(record.name == name(record.name))
        require(record.values.isNotEmpty() && record.values.size <= MAX_KNOBS &&
            record.values.all { knobPattern.matches(it.key) && it.value.isFinite() && kotlin.math.abs(it.value) < 1e6 })
        return record
    }
    private fun recordJson(r: VisualPreset): JSONObject {
        checked(r)
        val values = JSONObject()
        r.values.toSortedMap().forEach { (k, v) -> values.put(k, v) }
        return JSONObject().put("id",r.id).put("name",r.name).put("kind",r.kind).put("packageId",r.packageId).put("values",values)
    }
    private fun readRecord(o: JSONObject): VisualPreset {
        // Do not coerce strings, booleans, arrays or objects into numeric fields.
        val id = o.opt("id") as? String ?: error("id")
        val n = o.opt("name") as? String ?: error("name")
        val k = o.opt("kind") as? String ?: error("kind")
        val pkg = o.opt("packageId") as? String ?: error("packageId")
        val p = o.optJSONObject("values") ?: error("values")
        require(p.length() in 1..MAX_KNOBS)
        val values = p.keys().asSequence().associateWith { key -> (p.opt(key) as? Number ?: error("numeric")).toDouble() }
        return checked(VisualPreset(id,n,k,pkg,values))
    }
    fun encode(list: List<VisualPreset>): String {
        require(list.size <= MAX_PRESETS && list.map { it.id }.distinct().size == list.size)
        val arr = JSONArray()
        list.forEach { arr.put(recordJson(it)) }
        return JSONObject().put("schema",1).put("items",arr).toString().also { require(it.length <= MAX_JSON) }
    }
    fun decode(raw: String?): List<VisualPreset> {
        if (raw.isNullOrEmpty() || raw.length > MAX_JSON) return emptyList()
        return runCatching {
            val root = JSONObject(raw)
            require(root.opt("schema") == 1)
            val arr = root.optJSONArray("items") ?: error("items")
            require(arr.length() <= MAX_PRESETS)
            val seen = mutableSetOf<String>()
            (0 until arr.length()).mapNotNull { i ->
                runCatching { readRecord(arr.getJSONObject(i)) }.getOrNull()?.takeIf { seen.add(it.id) }
            }
        }.getOrDefault(emptyList())
    }
    private fun key(s: String) = s.lowercase(Locale.ROOT)
    fun add(list: List<VisualPreset>, value: VisualPreset): List<VisualPreset> {
        checked(value)
        require(list.size < MAX_PRESETS) { "Your preset shelf is full. Delete one first." }
        require(list.none { it.id == value.id || it.kind == value.kind && key(it.name) == key(value.name) }) {
            "A preset with that name already exists."
        }
        return listOf(value) + list
    }
    fun rename(list: List<VisualPreset>, id: String, replacement: String): List<VisualPreset> {
        val n = name(replacement)
        val current = list.firstOrNull { it.id == id } ?: throw IllegalArgumentException("Preset no longer exists.")
        require(list.none { it.id != id && it.kind == current.kind && key(it.name) == key(n) }) {
            "A preset with that name already exists."
        }
        return list.map { if (it.id == id) it.copy(name = n) else it }
    }
    fun delete(list: List<VisualPreset>, id: String) = list.filter { it.id != id }
}

/** Cross-category search using token matching rather than only one contiguous substring. */
object VisualDiscovery {
    const val MAX_RECENT = 24
    private val separators = Regex("[^\\p{L}\\p{N}]+")
    private fun tokens(s: String) = s.lowercase(Locale.ROOT).split(separators)
        .filter { it.isNotBlank() && it !in setOf("and", "the", "of") }
    /** The immutable index tokenizes catalogue metadata once, rather than on each typed search. */
    data class SearchEntry(val id: String, val name: String, val category: String)
    private data class Terms(val id: String, val name: List<String>, val all: List<String>)
    private fun indexed(e: SearchEntry): Terms {
        val n = tokens(e.name)
        return Terms(e.id, n, n + tokens(e.category) + tokens(e.id))
    }
    private fun rank(q: List<String>, n: List<String>, full: List<String>): Int? {
        if (q.isEmpty()) return 0
        if (!q.all { token -> full.any { it.contains(token) } }) return null
        val joined = q.joinToString(" ")
        val named = n.joinToString(" ")
        return when {
            named == joined -> 0
            named.startsWith(joined) -> 1
            q.all { token -> n.any { it.startsWith(token) } } -> 2
            q.all { token -> n.any { it.contains(token) } } -> 3
            q.all { token -> full.any { it.startsWith(token) } } -> 4
            else -> 5
        }
    }
    fun score(query: String, name: String, category: String, id: String): Int? {
        val terms = indexed(SearchEntry(id, name, category))
        return rank(tokens(query.take(120)), terms.name, terms.all)
    }
    class SearchIndex(entries: List<SearchEntry>) {
        private val catalogue = entries.distinctBy { it.id }.map(::indexed)
        fun find(query: String): List<String> {
            val q = tokens(query.take(120))
            if (q.isEmpty()) return catalogue.map { it.id }
            // Six stable buckets preserve catalogue order for equally ranked matches.
            val buckets = List(6) { ArrayList<String>() }
            for (entry in catalogue) rank(q, entry.name, entry.all)?.let { buckets[it].add(entry.id) }
            return buckets.flatten()
        }
    }
    fun touch(recent: List<String>, id: String): List<String> =
        (listOf(id) + recent.filter { it != id }).distinct().take(MAX_RECENT)
    fun liveRecent(recent: List<String>, installed: Set<String>): List<String> =
        recent.filter { it in installed }.distinct().take(MAX_RECENT)
}

package tj.app.quran_todo.common.tajweed

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * The tajweed data of `cpfair/quran-tajweed` (Creative Commons Attribution 4.0; https://github.com/cpfair/quran-tajweed), the source of the
 * colours on iOS (task G; the markup of api.alquran.cloud has no stated terms, so it stays on Android only).
 *
 * **The data** (`output/tajweed.hafs.uthmani-pause-sajdah.json`): a list `{surah, ayah, annotations: [{rule, start, end}]}`. `start` and
 * `end` are offsets in Unicode code points into the ayah of the Tanzil Uthmani text as it was in April 2017 (the file `quran-uthmani.txt`
 * attached to the repository), `end` exclusive (checked: `hamzat_wasl` of the first alef of the first ayah is `7..8`). Every Arabic
 * letter and mark is one UTF-16 unit, so the offsets are indices of the string. 60 057 annotations, 18 rule names; 40 of them overlap
 * another one (39 only partly: a ghunna of a noon with shadda that runs into the iqlab of the next letter).
 *
 * **What the app does with it.** That 2017 text is not the bundled one (Tanzil changed spellings since), so the same step as for the markup
 * of alquran.cloud is used: the rules are kept in THEIR text ([toAyah]: a [TajweedAyah]) and [TajweedAlignment] moves them onto the text
 * that is drawn. [encode] / [decodeSurah] are the compact file the app bundles (`files/tajweed/cpfair-v1.tsv`, made by
 * `scripts/fetch_tajweed_cpfair.sh`), one ayah per line.
 */
object CpfairTajweed {
    /** The 18 names of the data and the rule of the app each is shown as. Both madds of 4/5 counts are the "obligatory" one of the legend. */
    private val rules: Map<String, TajweedRule> = mapOf(
        "hamzat_wasl" to TajweedRule.HamzatWasl,
        "lam_shamsiyyah" to TajweedRule.LamShamsiyah,
        "silent" to TajweedRule.SilentLetter,
        "madd_2" to TajweedRule.MaddNormal,
        "madd_246" to TajweedRule.MaddPermissible,
        "madd_muttasil" to TajweedRule.MaddObligatory,
        "madd_munfasil" to TajweedRule.MaddObligatory,
        "madd_6" to TajweedRule.MaddNecessary,
        "ghunnah" to TajweedRule.Ghunna,
        "idghaam_ghunnah" to TajweedRule.IdghamWithGhunna,
        "ikhfa" to TajweedRule.Ikhfa,
        "ikhfa_shafawi" to TajweedRule.IkhfaShafawi,
        "iqlab" to TajweedRule.Iqlab,
        "qalqalah" to TajweedRule.Qalqalah,
        "idghaam_no_ghunnah" to TajweedRule.IdghamWithoutGhunna,
        "idghaam_mutajanisayn" to TajweedRule.IdghamMutajanisayn,
        "idghaam_mutaqaribayn" to TajweedRule.IdghamMutaqaribayn,
        "idghaam_shafawi" to TajweedRule.IdghamShafawi,
    )

    /** The rule of a name of the data, or null for a name this version does not know (the annotation is skipped). */
    fun ruleOf(name: String): TajweedRule? = rules[name]

    /** One annotation: [rule] on the characters [start] until [end] of the text of the ayah. */
    class Annotation(val rule: TajweedRule, val start: Int, val end: Int)

    /** The annotations of the whole data file by ayah, the key `surah * 1000 + ayah`. Null when [json] is not that file. */
    fun parseAnnotations(json: String): Map<Int, List<Annotation>>? {
        val root = try {
            reader.parseToJsonElement(json) as? JsonArray
        } catch (_: Exception) {
            null
        } ?: return null
        val result = LinkedHashMap<Int, List<Annotation>>(root.size * 2)
        for (element in root) {
            val ayah = element as? JsonObject ?: return null
            val surah = ayah["surah"]?.jsonPrimitive?.intOrNull ?: return null
            val number = ayah["ayah"]?.jsonPrimitive?.intOrNull ?: return null
            val list = ayah["annotations"]?.jsonArray ?: return null
            result[surah * 1000 + number] = list.mapNotNull { item ->
                val obj = item.jsonObject
                val rule = obj["rule"]?.jsonPrimitive?.content?.let(::ruleOf) ?: return@mapNotNull null
                val start = obj["start"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                val end = obj["end"]?.jsonPrimitive?.intOrNull ?: return@mapNotNull null
                Annotation(rule, start, end)
            }
        }
        return result
    }

    /**
     * The ayah as the aligner wants it: [text] (their text) and the pieces of the rules without overlaps (a character belongs to the
     * shortest rule that holds it, the later one on a tie). An annotation outside the text or empty is dropped.
     */
    fun toAyah(text: String, annotations: List<Annotation>): TajweedAyah {
        val valid = annotations.filter { it.start >= 0 && it.end <= text.length && it.start < it.end }
        val owner = IntArray(text.length) { -1 }
        val order = valid.indices.sortedWith(compareBy<Int>({ -(valid[it].end - valid[it].start) }, { valid[it].start }, { it }))
        for (id in order) for (position in valid[id].start until valid[id].end) owner[position] = id
        val spans = ArrayList<TajweedSpan>()
        var position = 0
        while (position < text.length) {
            val id = owner[position]
            if (id < 0) {
                position++
                continue
            }
            var next = position + 1
            while (next < text.length && owner[next] == id) next++
            spans += TajweedSpan(valid[id].rule, position until next, id)
            position = next
        }
        return TajweedAyah(text, spans, ruleCount = valid.size)
    }

    /**
     * One line of the bundled file for an ayah: `surah TAB ayah TAB text TAB spans`; spans are `{code}{start}-{end}` (end exclusive)
     * separated by commas, in reading order. No part holds a tab or a line break (the Quran text has neither).
     */
    fun encode(surah: Int, ayah: Int, theirs: TajweedAyah): String {
        val spans = theirs.spans.joinToString(",") { "${it.rule.code}${it.range.first}-${it.range.last + 1}" }
        return "$surah\t$ayah\t${theirs.plain}\t$spans"
    }

    /**
     * The ayahs of [surah] from the text of the whole bundled file, in order, or null when the file does not hold exactly [expected]
     * ayahs of that surah (a damaged or empty file is never used).
     */
    fun decodeSurah(file: String, surah: Int, expected: Int): List<TajweedAyah>? {
        val result = ArrayList<TajweedAyah>(expected)
        val prefix = "$surah\t"
        for (line in file.lineSequence()) {
            if (!line.startsWith(prefix)) continue
            val parts = line.split('\t')
            if (parts.size != 4) return null
            if (parts[1].toIntOrNull() != result.size + 1 || parts[2].isEmpty()) return null
            result += TajweedAyah(parts[2], decodeSpans(parts[3], parts[2].length) ?: return null, ruleCount = 0)
        }
        return result.takeIf { it.size == expected }
    }

    private fun decodeSpans(text: String, length: Int): List<TajweedSpan>? {
        if (text.isEmpty()) return emptyList()
        val spans = ArrayList<TajweedSpan>()
        var last = 0
        for ((index, part) in text.split(',').withIndex()) {
            val rule = part.firstOrNull()?.let(TajweedRule::fromCode) ?: return null
            val range = part.drop(1).split('-')
            if (range.size != 2) return null
            val start = range[0].toIntOrNull() ?: return null
            val end = range[1].toIntOrNull() ?: return null
            if (start < last || end <= start || end > length) return null
            spans += TajweedSpan(rule, start until end, index)
            last = end
        }
        return spans
    }

    private val reader = Json { ignoreUnknownKeys = true }
}

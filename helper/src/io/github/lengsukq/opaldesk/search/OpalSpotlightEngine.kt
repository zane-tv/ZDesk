package io.github.lengsukq.opaldesk.search

import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import java.text.Normalizer
import java.util.Locale

enum class SpotlightCategory(
    private val titleVi: String,
    private val titleEn: String,
    val basePriority: Int,
) {
    RUNNING_WINDOW("Cửa sổ đang mở", "Running Windows", 500),
    APP("Ứng dụng", "Apps", 400),
    DEX_ACTION("Lệnh bàn làm việc", "Desktop Actions", 350),
    CONSOLE_ACTION("Thao tác nhanh", "Quick Actions", 300),
    CONSOLE_SECTION("Cài đặt bảng điều khiển", "Console Settings", 250),
    WORKFLOW("Không gian làm việc", "Workspaces", 380);

    val displayTitle: String
        get() = OpalLocalePolicy.pick(vi = titleVi, en = titleEn)
}

data class SpotlightItem(
    val id: String,
    val category: SpotlightCategory,
    val title: String,
    val subtitle: String = "",
    val badge: String = "",
    val keywords: List<String> = emptyList(),
    val pinyinInitials: String = "",
    val tabIndex: Int? = null,
    val sectionKey: String? = null,
    val pinned: Boolean = false,
    val usageBoost: Int = 0,
    val payload: String = "",
)

data class SpotlightResult(
    val item: SpotlightItem,
    val score: Int,
)

/**
 * Pure JVM deterministic global search & ranking engine powering both Host Console Spotlight
 * and DeX Desktop Spotlight.
 *
 * Supports:
 * - Multi-token whitespace-separated AND matching
 * - Diacritic-insensitive matching for Vietnamese and Latin scripts
 * - Strict match-quality hierarchy: exact title > prefix > substring > initials > keyword >
 *   subtitle > badge/payload > ordered ASCII subsequence fuzzy match
 * - Category priority, recency, and usage boosts
 */
object OpalSpotlightEngine {

    private const val SCORE_TITLE_EXACT = 1200
    private const val SCORE_TITLE_PREFIX = 1000
    private const val SCORE_TITLE_SUBSTRING = 820
    private const val SCORE_PINYIN_PREFIX = 700
    private const val SCORE_PINYIN_SUBSTRING = 640
    private const val SCORE_KEYWORD_EXACT = 560
    private const val SCORE_KEYWORD_PREFIX = 520
    private const val SCORE_KEYWORD_SUBSTRING = 460
    private const val SCORE_SUBTITLE_PREFIX = 340
    private const val SCORE_SUBTITLE_SUBSTRING = 300
    private const val SCORE_META_SUBSTRING = 220
    private const val SCORE_FUZZY_BASE = 140

    fun search(
        items: List<SpotlightItem>,
        query: String,
        recentIds: List<String> = emptyList(),
        maxResults: Int = 24,
    ): List<SpotlightResult> {
        if (items.isEmpty() || maxResults <= 0) return emptyList()
        val limit = maxResults.coerceAtLeast(1)
        val recentRank = buildRecentRankMap(recentIds)
        val tokens = tokenize(query)

        if (tokens.isEmpty()) {
            return buildEmptyQuerySuggestions(items, recentRank, limit)
        }

        val results = ArrayList<SpotlightResult>(minOf(items.size, limit * 2))
        for (item in items) {
            val score = scoreItemForTokens(item, tokens, recentRank)
            if (score > 0) {
                results.add(SpotlightResult(item = item, score = score))
            }
        }

        results.sortWith(
            compareByDescending<SpotlightResult> { it.score }
                .thenByDescending { it.item.category.basePriority }
                .thenBy { it.item.title.lowercase(Locale.ROOT) }
                .thenBy { it.item.id },
        )
        return if (results.size <= limit) results else results.subList(0, limit)
    }

    /**
     * Strips combining diacritics and folds Vietnamese `đ`/`Đ` to `d`/`D` for accent-insensitive
     * search matching (lowercased in [Locale.ROOT]).
     */
    internal fun foldDiacritics(text: String): String {
        if (text.isEmpty()) return ""
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        val sb = StringBuilder(decomposed.length)
        for (ch in decomposed) {
            when {
                ch == '\u0111' || ch == '\u0110' -> sb.append('d')
                Character.getType(ch) == Character.NON_SPACING_MARK.toInt() -> Unit
                else -> sb.append(ch.lowercaseChar())
            }
        }
        return sb.toString()
    }

    /**
     * Extracts lowercase ASCII initials & digits from English or Vietnamese text (preserving
     * CamelCase boundaries, e.g. `ZDesk -> zd`, `Display Settings -> ds`, `Độ phân giải -> dpg`).
     */
    fun extractPinyinInitials(text: String): String {
        if (text.isBlank()) return ""
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        val sb = StringBuilder(decomposed.length)
        var prevWasWordChar = false
        for (rawCh in decomposed) {
            if (Character.getType(rawCh) == Character.NON_SPACING_MARK.toInt()) continue
            val ch = when (rawCh) {
                '\u0110' -> 'D'
                '\u0111' -> 'd'
                else -> rawCh
            }
            when {
                ch in 'a'..'z' || ch in '0'..'9' -> {
                    if (!prevWasWordChar) sb.append(ch)
                    prevWasWordChar = true
                }
                ch in 'A'..'Z' -> {
                    val lower = ch.lowercaseChar()
                    if (!prevWasWordChar || sb.isEmpty()) {
                        sb.append(lower)
                    } else {
                        // CamelCase boundary (e.g. ZDesk -> zd)
                        sb.append(lower)
                    }
                    prevWasWordChar = true
                }
                else -> {
                    prevWasWordChar = false
                }
            }
        }
        return sb.toString()
    }

    /**
     * Returns a compact score in [0..50] if every character of [needle] appears in order inside
     * [haystack] (ASCII subsequence fuzzy match), or -1 if it does not match.
     */
    fun fuzzySubsequenceBonus(needle: String, haystack: String): Int {
        if (needle.length < 2 || haystack.length < needle.length) return -1
        if (!isAsciiAlnum(needle)) return -1
        var nIdx = 0
        var firstMatch = -1
        var lastMatch = -1
        var consecutive = 0
        var prevMatch = -2
        for (hIdx in haystack.indices) {
            if (haystack[hIdx] == needle[nIdx]) {
                if (firstMatch < 0) firstMatch = hIdx
                if (hIdx == prevMatch + 1) consecutive++
                prevMatch = hIdx
                lastMatch = hIdx
                nIdx++
                if (nIdx == needle.length) break
            }
        }
        if (nIdx < needle.length) return -1
        val span = (lastMatch - firstMatch + 1).coerceAtLeast(needle.length)
        val densityBonus = ((needle.length * 30) / span).coerceIn(0, 30)
        val streakBonus = (consecutive * 4).coerceAtMost(20)
        return (densityBonus + streakBonus).coerceIn(0, 50)
    }

    private fun buildEmptyQuerySuggestions(
        items: List<SpotlightItem>,
        recentRank: Map<String, Int>,
        limit: Int,
    ): List<SpotlightResult> {
        val ranked = ArrayList<SpotlightResult>(items.size)
        for (item in items) {
            val rIdx = recentRank[item.id]
            val score = when {
                rIdx != null -> 10_000 - rIdx * 100 + categoryWeight(item.category)
                item.category == SpotlightCategory.RUNNING_WINDOW -> 6_500 + item.usageBoost.coerceIn(0, 120)
                item.pinned -> 5_000 + categoryWeight(item.category) + item.usageBoost.coerceIn(0, 120)
                else -> 0
            }
            if (score > 0) {
                ranked.add(SpotlightResult(item = item, score = score))
            }
        }
        if (ranked.isEmpty()) {
            // Fallback: surface top items by category priority when nothing is pinned or recent
            items.take(limit).forEachIndexed { idx, item ->
                ranked.add(SpotlightResult(item, 1_000 - idx + categoryWeight(item.category)))
            }
        }
        ranked.sortWith(
            compareByDescending<SpotlightResult> { it.score }
                .thenByDescending { it.item.category.basePriority }
                .thenBy { it.item.title.lowercase(Locale.ROOT) }
                .thenBy { it.item.id },
        )
        return if (ranked.size <= limit) ranked else ranked.subList(0, limit)
    }

    private fun scoreItemForTokens(
        item: SpotlightItem,
        tokens: List<String>,
        recentRank: Map<String, Int>,
    ): Int {
        val titleLower = item.title.lowercase(Locale.ROOT)
        val titleFolded = foldDiacritics(item.title)
        val subtitleLower = item.subtitle.lowercase(Locale.ROOT)
        val subtitleFolded = foldDiacritics(item.subtitle)
        val badgeLower = item.badge.lowercase(Locale.ROOT)
        val badgeFolded = foldDiacritics(item.badge)
        val payloadLower = item.payload.lowercase(Locale.ROOT)
        val keywordsRaw = item.keywords.map { it.trim() }.filter { it.isNotEmpty() }
        val keywordsLower = keywordsRaw.map { it.lowercase(Locale.ROOT) }
        val keywordsFolded = keywordsRaw.map { foldDiacritics(it) }
        val pinyinCandidates = buildPinyinCandidates(item)

        var tokenSum = 0
        for (token in tokens) {
            val tokenFolded = foldDiacritics(token)
            val tokenScore = scoreSingleToken(
                token = token,
                tokenFolded = tokenFolded,
                titleLower = titleLower,
                titleFolded = titleFolded,
                subtitleLower = subtitleLower,
                subtitleFolded = subtitleFolded,
                badgeLower = badgeLower,
                badgeFolded = badgeFolded,
                payloadLower = payloadLower,
                keywordsLower = keywordsLower,
                keywordsFolded = keywordsFolded,
                pinyinCandidates = pinyinCandidates,
            )
            if (tokenScore <= 0) return 0
            tokenSum += tokenScore
        }

        val recentBoost = recentRank[item.id]?.let { rank -> (160 - rank * 25).coerceAtLeast(35) } ?: 0
        val usageBoost = item.usageBoost.coerceIn(0, 60)
        return tokenSum + categoryWeight(item.category) + recentBoost + usageBoost
    }

    private fun scoreSingleToken(
        token: String,
        tokenFolded: String,
        titleLower: String,
        titleFolded: String,
        subtitleLower: String,
        subtitleFolded: String,
        badgeLower: String,
        badgeFolded: String,
        payloadLower: String,
        keywordsLower: List<String>,
        keywordsFolded: List<String>,
        pinyinCandidates: List<String>,
    ): Int {
        // 1. Title exact / prefix / substring (with diacritic-folded fallback for Vietnamese)
        if (titleLower == token || titleFolded == tokenFolded) return SCORE_TITLE_EXACT
        if (titleLower.startsWith(token) || titleFolded.startsWith(tokenFolded)) return SCORE_TITLE_PREFIX
        if (titleLower.contains(token) || titleFolded.contains(tokenFolded)) return SCORE_TITLE_SUBSTRING

        // 2. Initials (explicit catalog initials + auto-extracted title initials)
        var bestPinyin = 0
        for (py in pinyinCandidates) {
            if (py.startsWith(tokenFolded)) {
                bestPinyin = maxOf(bestPinyin, SCORE_PINYIN_PREFIX)
            } else if (py.contains(tokenFolded)) {
                bestPinyin = maxOf(bestPinyin, SCORE_PINYIN_SUBSTRING)
            }
        }
        if (bestPinyin > 0) return bestPinyin

        // 3. Keywords (English & Vietnamese synonyms, abbreviations)
        var bestKeyword = 0
        for (i in keywordsLower.indices) {
            val kw = keywordsLower[i]
            val kwFolded = keywordsFolded[i]
            when {
                kw == token || kwFolded == tokenFolded -> bestKeyword = maxOf(bestKeyword, SCORE_KEYWORD_EXACT)
                kw.startsWith(token) || kwFolded.startsWith(tokenFolded) -> bestKeyword = maxOf(bestKeyword, SCORE_KEYWORD_PREFIX)
                kw.contains(token) || kwFolded.contains(tokenFolded) -> bestKeyword = maxOf(bestKeyword, SCORE_KEYWORD_SUBSTRING)
            }
        }
        if (bestKeyword > 0) return bestKeyword

        // 4. Subtitle
        if (subtitleLower.startsWith(token) || subtitleFolded.startsWith(tokenFolded)) return SCORE_SUBTITLE_PREFIX
        if (subtitleLower.contains(token) || subtitleFolded.contains(tokenFolded)) return SCORE_SUBTITLE_SUBSTRING

        // 5. Badge / payload (e.g. package name)
        if (badgeLower.contains(token) || badgeFolded.contains(tokenFolded) || payloadLower.contains(token)) {
            return SCORE_META_SUBSTRING
        }

        // 6. Ordered ASCII subsequence fuzzy match
        var bestFuzzy = -1
        bestFuzzy = maxOf(bestFuzzy, fuzzySubsequenceBonus(tokenFolded, titleFolded))
        for (py in pinyinCandidates) {
            bestFuzzy = maxOf(bestFuzzy, fuzzySubsequenceBonus(tokenFolded, py))
        }
        for (kwFolded in keywordsFolded) {
            bestFuzzy = maxOf(bestFuzzy, fuzzySubsequenceBonus(tokenFolded, kwFolded))
        }
        if (bestFuzzy >= 0) return SCORE_FUZZY_BASE + bestFuzzy

        return 0
    }

    private fun buildPinyinCandidates(item: SpotlightItem): List<String> {
        val out = ArrayList<String>(4)
        if (item.pinyinInitials.isNotBlank()) {
            item.pinyinInitials
                .lowercase(Locale.ROOT)
                .split(',', ' ', '/', ';')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .forEach { out.add(it) }
        }
        val autoTitle = extractPinyinInitials(item.title)
        if (autoTitle.isNotEmpty() && autoTitle !in out) {
            out.add(autoTitle)
        }
        return out
    }

    private fun categoryWeight(category: SpotlightCategory): Int = when (category) {
        SpotlightCategory.RUNNING_WINDOW -> 140
        SpotlightCategory.APP -> 70
        SpotlightCategory.DEX_ACTION -> 55
        SpotlightCategory.CONSOLE_ACTION -> 45
        SpotlightCategory.CONSOLE_SECTION -> 35
        SpotlightCategory.WORKFLOW -> 85
    }

    private fun buildRecentRankMap(recentIds: List<String>): Map<String, Int> {
        if (recentIds.isEmpty()) return emptyMap()
        val map = LinkedHashMap<String, Int>(recentIds.size)
        var idx = 0
        for (raw in recentIds) {
            val id = raw.trim()
            if (id.isNotEmpty() && id !in map) {
                map[id] = idx++
            }
        }
        return map
    }

    private fun tokenize(query: String): List<String> =
        query.trim()
            .lowercase(Locale.ROOT)
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }

    private fun isAsciiAlnum(text: String): Boolean {
        for (ch in text) {
            val ok = (ch in 'a'..'z') || (ch in '0'..'9')
            if (!ok) return false
        }
        return text.isNotEmpty()
    }
}

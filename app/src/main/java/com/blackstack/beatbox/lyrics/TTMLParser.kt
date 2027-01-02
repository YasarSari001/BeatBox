/*
 * BeatBox
 *
 * Bu dosya, GPL-3.0 lisansı altında yayımlanan Metrolist projesinden
 * (https://github.com/MetrolistGroup/Metrolist) uyarlanmıştır.
 * Uyarlanmış bu dosya da GPL-3.0 koşulları altında dağıtılır.
 *
 * This file is adapted from the Metrolist project, licensed under GPL-3.0.
 * This adapted file is distributed under the terms of GPL-3.0.
 */
package com.blackstack.beatbox.lyrics
import kotlin.math.roundToLong

/**
 * TTML (Timed Text Markup Language) ayrıştırıcısı.
 *
 * Metrolist'in `parseTtmlToMlx` uygulamasından uyarlanmıştır. BeatBox, MLX
 * yerine LRC üretir; TTML içindeki `<span begin="...">` kelime zamanlamaları
 * gelişmiş LRC (`<mm:ss.xx>kelime`) etiketlerine dönüştürülür. Böylece
 * BetterLyrics, lrc.red ve Unison gibi TTML sağlayıcıları kelime bazlı
 * karaoke desteği kazanır.
 */
object TTMLParser {

    private val P_TAG = Regex(
        """<p\b([^>]*)>(.*?)</p\s*>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val SPAN_TAG = Regex("""<(/?)span\b([^>]*)>""", RegexOption.IGNORE_CASE)
    private val ATTRIBUTE = Regex("""([\w:.-]+)\s*=\s*(?:"([^"]*)"|'([^']*)')""")
    private val ANY_TAG = Regex("""<[^>]*>""")
    private val BR_TAG = Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE)
    private val TRANSLATION_BLOCK = Regex(
        """<span\b[^>]*(?:ttm:role|role)\s*=\s*["']x-(?:translation|romanization)["'][^>]*>.*?</span\s*>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val NUMERIC_ENTITY = Regex("""&#(x?[0-9a-fA-F]+);""")

    /** TTML içindeki tek bir kelimenin zaman damgası. */
    data class TTMLWord(
        val text: String,
        val timestampMs: Long
    )

    /**
     * Tek bir şarkı sözü satırı.
     *
     * @property words Boş değilse kelime metinlerinin birleşimi [text] ile aynıdır.
     */
    data class TTMLNode(
        val timestampMs: Long,
        val text: String,
        val words: List<TTMLWord> = emptyList(),
        val translation: String? = null,
        val romanization: String? = null
    )

    /**
     * TTML belgesini satır listesine çevirir.
     *
     * Çeviri/romanizasyon blokları atlanır; `<br/>` etiketleri boşluğa
     * dönüştürülür. Kelime zamanlamaları satır metniyle hizalanamazsa
     * yalnızca satır zamanlaması korunur.
     */
    fun parseTTML(ttmlContent: String): List<TTMLNode> {
        if (ttmlContent.isBlank()) return emptyList()

        val cleaned = ttmlContent
            .replace(TRANSLATION_BLOCK, "")
            .replace(BR_TAG, " ")

        val nodes = mutableListOf<TTMLNode>()
        try {
            P_TAG.findAll(cleaned).forEach { match ->
                val attributes = parseAttributes(match.groupValues[1])
                val role = roleOf(attributes)
                if (role == "x-translation" || role == "x-romanization") {
                    return@forEach
                }

                val content = match.groupValues[2]
                val text = decodeEntities(ANY_TAG.replace(content, ""))
                    .replace(Regex("""\s+"""), " ")
                    .trim()
                if (text.isEmpty()) return@forEach

                // Çeviri ve romanizasyon aynı <p> içindeki rol span'larından alınır.
                val translation = extractRoleText(content, "translation")
                val romanization = extractRoleText(content, "romanization")

                val words = parseWords(content)
                val lineStart = parseTime(attributes["begin"])
                    ?: words.firstOrNull()?.timestampMs
                    ?: return@forEach
                val alignedWords = if (words.size >= 2) alignWords(words, text) else emptyList()

                nodes.add(
                    TTMLNode(
                        timestampMs = lineStart,
                        text = text,
                        words = alignedWords,
                        translation = translation,
                        romanization = romanization
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return nodes.sortedBy { it.timestampMs }
    }

    /**
     * Satırları LRC biçimine çevirir.
     *
     * Kelime zamanlaması varsa gelişmiş LRC üretilir; LRCParser bu biçimi
     * okuyup karaoke vurgusunu kelime sınırlarına oturtur.
     */
    fun toLRC(nodes: List<TTMLNode>): String {
        val builder = StringBuilder()
        nodes.forEach { node ->
            builder.append('[')
            builder.append(formatTimestamp(node.timestampMs))
            builder.append(']')

            if (node.words.isNotEmpty()) {
                node.words.forEach { word ->
                    builder.append('<')
                    builder.append(formatTimestamp(word.timestampMs))
                    builder.append('>')
                    builder.append(word.text)
                }
            } else {
                builder.append(node.text)
            }
            builder.appendLine()

            // Çeviri ve romanizasyon, özel işaretli satırlar olarak eklenir;
            // LRCParser bunları ana satıra geri bağlar.
            node.translation?.takeIf { it.isNotBlank() }?.let { value ->
                builder.append('[').append(formatTimestamp(node.timestampMs)).append(']')
                builder.append(LRCParser.TRANSLATION_MARK).appendLine(value)
            }
            node.romanization?.takeIf { it.isNotBlank() }?.let { value ->
                builder.append('[').append(formatTimestamp(node.timestampMs)).append(']')
                builder.append(LRCParser.ROMANIZATION_MARK).appendLine(value)
            }
        }
        return builder.toString()
    }

    /** Bir <p> içindeki belirli roldeki span'ın metnini çıkarır. */
    private fun extractRoleText(content: String, role: String): String? {
        val pattern = Regex(
            """<span\b[^>]*(?:ttm:role|role)\s*=\s*["']x-$role["'][^>]*>(.*?)</span\s*>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val raw = pattern.find(content)?.groupValues?.get(1) ?: return null
        return decodeEntities(ANY_TAG.replace(raw, ""))
            .replace(Regex("""\s+"""), " ")
            .trim()
            .takeIf { it.isNotEmpty() }
    }

    private data class SpanFrame(
        val attributes: Map<String, String>,
        val contentStart: Int,
        var hasChild: Boolean = false
    )

    /** Bir `<p>` içindeki yaprak `<span>` etiketlerinden kelime listesi çıkarır. */
    private fun parseWords(content: String): List<TTMLWord> {
        val words = mutableListOf<TTMLWord>()
        val stack = ArrayDeque<SpanFrame>()

        for (match in SPAN_TAG.findAll(content)) {
            val isClosing = match.groupValues[1].isNotEmpty()
            if (!isClosing) {
                val frame = SpanFrame(
                    attributes = parseAttributes(match.groupValues[2]),
                    contentStart = match.range.last + 1
                )
                stack.addLast(frame)
                if (stack.size > 1) {
                    stack[stack.size - 2].hasChild = true
                }
                continue
            }

            val frame = stack.removeLastOrNull() ?: continue
            if (frame.hasChild) continue

            val role = roleOf(frame.attributes)
            if (role == "x-translation" || role == "x-romanization") continue

            val begin = parseTime(frame.attributes["begin"]) ?: continue
            val raw = content.substring(frame.contentStart, match.range.first)
            val text = decodeEntities(ANY_TAG.replace(raw, "")).trim()
            if (text.isNotEmpty()) {
                words.add(TTMLWord(text, begin))
            }
        }
        return words
    }

    /**
     * Kelime metinlerini satır metnine hizalar.
     *
     * TTML'de kelimeler arası boşluklar bazen span dışında kalır. Hizalama
     * başarısız olursa boş liste döner ve satır yalnızca satır zamanlamasıyla
     * gösterilir; metin asla bozulmaz.
     */
    private fun alignWords(words: List<TTMLWord>, fullText: String): List<TTMLWord> {
        val result = mutableListOf<TTMLWord>()
        var cursor = 0

        for (word in words) {
            val core = word.text.filterNot { it.isWhitespace() }
            if (core.isEmpty()) continue

            var scan = cursor
            var matched = 0
            val start = cursor
            while (scan < fullText.length && matched < core.length) {
                val character = fullText[scan]
                if (character.isWhitespace()) {
                    scan++
                    continue
                }
                if (character != core[matched]) return emptyList()
                matched++
                scan++
            }
            if (matched < core.length) return emptyList()

            var end = scan
            while (end < fullText.length && fullText[end].isWhitespace()) end++
            result.add(word.copy(text = fullText.substring(start, end)))
            cursor = end
        }

        if (cursor < fullText.length && fullText.substring(cursor).isNotBlank()) {
            return emptyList()
        }
        return result
    }

    private fun parseAttributes(raw: String): Map<String, String> =
        ATTRIBUTE.findAll(raw).associate { match ->
            val key = match.groupValues[1].lowercase()
            val value = match.groupValues[2].ifEmpty { match.groupValues[3] }
            key to value
        }

    private fun roleOf(attributes: Map<String, String>): String? =
        attributes.entries
            .firstOrNull { it.key == "role" || it.key.endsWith(":role") }
            ?.value
            ?.lowercase()

    private fun decodeEntities(raw: String): String {
        var text = raw
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")

        text = NUMERIC_ENTITY.replace(text) { match ->
            val value = match.groupValues[1]
            val code = if (value.startsWith("x", ignoreCase = true)) {
                value.drop(1).toIntOrNull(16)
            } else {
                value.toIntOrNull()
            }
            code?.takeIf { it in 1..0x10FFFF }?.let { String(Character.toChars(it)) } ?: ""
        }
        return text
    }

    /**
     * TTML zaman ifadelerini milisaniyeye çevirir.
     *
     * Desteklenen biçimler: `12.345`, `12.345s`, `00:12.345`, `00:00:12.345`.
     */
    private fun parseTime(raw: String?): Long? {
        val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return try {
            if (!value.contains(":") && value.endsWith("s", ignoreCase = true)) {
                val seconds = value.dropLast(1).toDoubleOrNull() ?: return null
                return (seconds * 1000.0).roundToLong().coerceAtLeast(0L)
            }

            val parts = value.split(":")
            when (parts.size) {
                1 -> parts[0].toDoubleOrNull()
                    ?.let { (it * 1000.0).roundToLong().coerceAtLeast(0L) }

                2 -> {
                    val minutes = parts[0].toLongOrNull() ?: return null
                    val seconds = parts[1].toDoubleOrNull() ?: return null
                    ((minutes * 60 + seconds) * 1000.0).roundToLong().coerceAtLeast(0L)
                }

                3 -> {
                    val hours = parts[0].toLongOrNull() ?: return null
                    val minutes = parts[1].toLongOrNull() ?: return null
                    val seconds = parts[2].toDoubleOrNull() ?: return null
                    ((hours * 3600 + minutes * 60 + seconds) * 1000.0)
                        .roundToLong()
                        .coerceAtLeast(0L)
                }

                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Parses a TTML document directly into a rich [SyncedLyrics] preserving Metrolist
     * metadata: word start/end timings, duet `ttm:agent` IDs, inline/standalone `x-bg`
     * backing vocals, `itunes:songPart`, songwriters, translations, and transliterations.
     */
    fun parseToSyncedLyrics(
        ttmlContent: String,
        source: String? = null,
        title: String? = null,
        artist: String? = null,
        preferredLang: String? = null,
    ): SyncedLyrics? {
        if (ttmlContent.isBlank() || ttmlContent.length > MAX_TTML_CHARS) return null
        val root = runCatching { parseXml(ttmlContent) }.getOrNull() ?: return null
        if (!root.localName.equals("tt", ignoreCase = true)) return null

        var globalOffsetSec = 0.0
        val agentTypes = mutableMapOf<String, String>()
        val songwriters = mutableListOf<String>()
        val headTranslations = mutableMapOf<String, String>()
        val headTransliterations = mutableMapOf<String, String>()

        val head = findChildEl(root, "head")
        val metadata = head?.let { findChildEl(it, "metadata") }
        if (metadata != null) {
            findChildEl(metadata, "audio")?.let { audio ->
                globalOffsetSec = audio.getAttribute("lyricOffset").toDoubleOrNull() ?: 0.0
            }
            for (child in metadata.children) {
                when (child.localName.lowercase()) {
                    "agent" -> {
                        val id = child.getAttribute("xml:id").ifEmpty { child.getAttribute("id") }
                        if (id.isNotEmpty()) {
                            agentTypes[id] = getTtmlAttr(child, "type").lowercase().ifEmpty { "person" }
                        }
                    }
                    "itunesmetadata", "songwriters", "sourcemetadata" -> {
                        extractSongwriters(child, songwriters)
                        extractHeadTranslations(child, preferredLang, headTranslations)
                        extractHeadTransliterations(child, headTransliterations)
                    }
                }
            }
        }

        val body = findChildEl(root, "body") ?: return null
        val lines = mutableListOf<SyncedLyricsLine>()

        fun walkDiv(el: XmlElement, inheritedAgent: String?, inheritedPart: String?) {
            val agent = getTtmlAttr(el, "agent").ifEmpty { inheritedAgent.orEmpty() }.takeIf { it.isNotEmpty() }
            val songPart = getTtmlAttr(el, "songPart")
                .ifEmpty { getTtmlAttr(el, "song-part") }
                .ifEmpty { inheritedPart.orEmpty() }
                .takeIf { it.isNotEmpty() }

            for (child in el.children) {
                when (child.localName.lowercase()) {
                    "div" -> walkDiv(child, agent, songPart)
                    "p" -> {
                        val p = child
                        val pAgent = getTtmlAttr(p, "agent").ifEmpty { agent.orEmpty() }.takeIf { it.isNotEmpty() }
                        val pPart = getTtmlAttr(p, "songPart")
                            .ifEmpty { getTtmlAttr(p, "song-part") }
                            .ifEmpty { songPart.orEmpty() }
                            .takeIf { it.isNotEmpty() }
                        val pKey = getTtmlAttr(p, "key")
                            .ifEmpty { getTtmlAttr(p, "for") }
                            .ifEmpty { getTtmlAttr(p, "id") }
                            .takeIf { it.isNotEmpty() }
                        val isPBackground = getTtmlAttr(p, "role").equals("x-bg", ignoreCase = true)

                        val wordSpans = mutableListOf<XmlElement>()
                        val bgSpans = mutableListOf<XmlElement>()
                        for (sub in p.children) {
                            if (!sub.localName.equals("span", ignoreCase = true)) continue
                            val role = getTtmlAttr(sub, "role").lowercase()
                            when {
                                role == "x-bg" -> {
                                    if (isPBackground) {
                                        wordSpans.addAll(sub.children.filter { it.localName.equals("span", true) }.ifEmpty { listOf(sub) })
                                    } else {
                                        bgSpans.add(sub)
                                    }
                                }
                                role == "x-translation" || role == "x-roman" || role == "x-romanization" -> Unit
                                else -> wordSpans.add(sub)
                            }
                        }

                        val pBegin = parseOffsetTime(timingAttrOf(p, "begin"), globalOffsetSec)
                        val pEnd = parseEndAttr(p, pBegin, globalOffsetSec)
                        val mainWords = parseRichWords(wordSpans, pEnd, globalOffsetSec, isBackground = isPBackground)

                        val lineStart = pBegin
                            ?: mainWords.minOfOrNull { it.startMs }
                            ?: wordSpans.mapNotNull { parseOffsetTime(timingAttrOf(it, "begin"), globalOffsetSec) }.minOrNull()
                            ?: bgSpans.mapNotNull { parseOffsetTime(timingAttrOf(it, "begin"), globalOffsetSec) }.minOrNull()
                            ?: continue

                        val lineEnd = pEnd?.takeIf { it > lineStart }
                            ?: mainWords.maxOfOrNull { it.endMs }?.takeIf { it > lineStart }

                        val mainText = if (mainWords.isNotEmpty()) {
                            mainWords.joinToString("") { it.text }.replace(MULTI_WS, " ").trim()
                        } else {
                            visibleTextOf(p).replace(MULTI_WS, " ").trim()
                        }

                        val inlineTrans = extractInlineRole(p, "x-translation")
                            ?: pKey?.let { headTranslations[it] }
                        val inlineRoman = extractInlineRole(p, "x-roman")
                            ?: extractInlineRole(p, "x-romanization")
                            ?: pKey?.let { headTransliterations[it] }

                        var bgText: String? = null
                        var bgWords: List<LyricsWord> = emptyList()
                        val extraBgLines = mutableListOf<SyncedLyricsLine>()

                        if (!isPBackground && bgSpans.isNotEmpty()) {
                            val firstBg = bgSpans.first()
                            val parsedBgEnd = parseEndAttr(firstBg, parseOffsetTime(timingAttrOf(firstBg, "begin"), globalOffsetSec), globalOffsetSec) ?: lineEnd
                            val parsedBgWords = parseRichWords(listOf(firstBg), parsedBgEnd, globalOffsetSec, isBackground = true)
                            val parsedBgText = if (parsedBgWords.isNotEmpty()) {
                                parsedBgWords.joinToString("") { it.text }.replace(MULTI_WS, " ").trim()
                            } else {
                                visibleTextOf(firstBg).replace(MULTI_WS, " ").trim()
                            }
                            if (parsedBgText.isNotEmpty()) {
                                bgText = parsedBgText
                                bgWords = parsedBgWords
                            }
                            bgSpans.drop(1).forEach { span ->
                                val bBegin = parseOffsetTime(timingAttrOf(span, "begin"), globalOffsetSec) ?: lineStart
                                val bEnd = parseEndAttr(span, bBegin, globalOffsetSec) ?: lineEnd
                                val bWords = parseRichWords(listOf(span), bEnd, globalOffsetSec, isBackground = true)
                                val bText = if (bWords.isNotEmpty()) {
                                    bWords.joinToString("") { it.text }.replace(MULTI_WS, " ").trim()
                                } else {
                                    visibleTextOf(span).replace(MULTI_WS, " ").trim()
                                }
                                if (bText.isNotEmpty()) {
                                    extraBgLines += SyncedLyricsLine(
                                        timestampMs = bBegin,
                                        text = bText,
                                        words = bWords,
                                        endTimeMs = bEnd,
                                        agent = pAgent,
                                        isBackground = true,
                                        songPart = pPart,
                                    )
                                }
                            }
                        }

                        if (mainText.isNotEmpty()) {
                            lines += SyncedLyricsLine(
                                timestampMs = lineStart,
                                text = mainText,
                                words = mainWords,
                                translation = inlineTrans,
                                romanization = inlineRoman,
                                endTimeMs = lineEnd,
                                agent = pAgent,
                                isBackground = isPBackground,
                                backgroundText = bgText,
                                backgroundWords = bgWords,
                                songPart = pPart,
                            )
                        }
                        lines.addAll(extraBgLines)
                    }
                }
            }
        }

        walkDiv(body, null, null)
        if (lines.isEmpty()) return null

        // Normalize agent IDs consistently (v1, v2, ..., v1000 for group, v2000 for other)
        lines.forEach { line ->
            val id = line.agent.orEmpty()
            if (id.isNotEmpty() && id !in agentTypes) {
                agentTypes[id] = when (id) {
                    "v1000" -> "group"
                    "v2000" -> "other"
                    else -> "person"
                }
            }
        }
        val normalizedAgents = mutableMapOf<String, String>()
        val agentIdMap = mutableMapOf<String, String>()
        var personCount = 0
        var groupCount = 0
        var otherCount = 0
        agentTypes.forEach { (rawId, type) ->
            val mapped = when (type) {
                "group" -> "v${1000 + groupCount++}"
                "other" -> "v${2000 + otherCount++}"
                else -> "v${++personCount}"
            }
            agentIdMap[rawId] = mapped
            normalizedAgents[mapped] = type
        }

        val sorted = lines.sortedBy { it.timestampMs }.map { line ->
            val mappedAgent = line.agent?.let { agentIdMap[it] }
            line.copy(agent = if (normalizedAgents.size > 1) mappedAgent else null)
        }

        return SyncedLyrics(
            lines = sorted,
            metadata = LyricsMetadata(
                title = title,
                artist = artist,
                source = source,
                songwriters = songwriters.distinct(),
                agents = if (normalizedAgents.size > 1) normalizedAgents else emptyMap(),
            ),
        )
    }

    private const val MAX_TTML_CHARS = 512 * 1024
    private val MULTI_WS = Regex("""\s+""")

    private fun findChildEl(parent: XmlElement, localName: String): XmlElement? =
        parent.children.firstOrNull { it.localName.equals(localName, ignoreCase = true) }

    private fun getTtmlAttr(el: XmlElement, localName: String): String {
        val candidates = listOf(
            "itunes:$localName",
            "lrc:$localName",
            "ttm:$localName",
            localName,
        )
        for (c in candidates) {
            val v = el.getAttribute(c)
            if (v.isNotEmpty()) return v
        }
        el.getAttributeNS("http://music.apple.com/lyric-ttml-internal", localName).takeIf { it.isNotEmpty() }?.let { return it }
        el.getAttributeNS("http://lrc.red/lyric-ttml-internal", localName).takeIf { it.isNotEmpty() }?.let { return it }
        el.getAttributeNS("http://www.w3.org/ns/ttml#metadata", localName).takeIf { it.isNotEmpty() }?.let { return it }
        return el.attributes.entries
            .firstOrNull { (k, _) -> k.substringAfter(':', "") == localName && !k.startsWith("xml") }
            ?.value
            .orEmpty()
    }

    private fun timingAttrOf(el: XmlElement, localName: String): String =
        el.getAttribute(localName).ifEmpty { getTtmlAttr(el, localName) }

    private fun parseOffsetTime(raw: String?, offsetSec: Double): Long? {
        val baseMs = parseTime(raw) ?: return null
        return (baseMs + (offsetSec * 1000.0).roundToLong()).coerceAtLeast(0L)
    }

    private fun parseEndAttr(el: XmlElement, startMs: Long?, offsetSec: Double): Long? {
        parseOffsetTime(timingAttrOf(el, "end"), offsetSec)?.let { return it }
        val durMs = parseTime(timingAttrOf(el, "dur")) ?: return null
        val beginMs = parseTime(timingAttrOf(el, "begin")) ?: return startMs?.plus(durMs)
        return (beginMs + durMs + (offsetSec * 1000.0).roundToLong()).coerceAtLeast(0L)
    }

    private fun isAsideElement(el: XmlElement): Boolean {
        val role = getTtmlAttr(el, "role").lowercase()
        if (role == "x-bg" || role == "x-translation" || role == "x-roman" || role == "x-romanization") return true
        val ruby = el.getAttribute("tts:ruby").lowercase()
        return ruby == "text" || ruby == "textcontainer" || ruby == "delimiter"
    }

    private fun visibleTextOf(el: XmlElement): String = buildString {
        for (child in el.childNodes) {
            when (child) {
                is XmlText -> append(child.value)
                is XmlElement -> {
                    if (child.localName.equals("br", ignoreCase = true)) append(' ')
                    else if (!isAsideElement(child)) append(visibleTextOf(child))
                }
            }
        }
    }

    private fun extractInlineRole(el: XmlElement, roleName: String): String? {
        for (child in el.children) {
            if (getTtmlAttr(child, "role").equals(roleName, ignoreCase = true)) {
                val text = child.textContent.replace(MULTI_WS, " ").trim()
                if (text.isNotEmpty()) return text
            }
        }
        return null
    }

    private fun extractSongwriters(node: XmlElement, out: MutableList<String>) {
        if (node.localName.equals("songwriter", ignoreCase = true)) {
            val name = node.textContent.trim()
            if (name.isNotEmpty() && name !in out) out += name
            return
        }
        node.children.forEach { extractSongwriters(it, out) }
    }

    private fun extractHeadTranslations(
        node: XmlElement,
        preferredLang: String?,
        out: MutableMap<String, String>,
    ) {
        val translationsContainer = node.children.firstOrNull { it.localName.equals("translations", true) } ?: return
        val candidates = translationsContainer.children.filter { it.localName.equals("translation", true) }
        if (candidates.isEmpty()) return
        val target = preferredLang?.lowercase()?.trim().orEmpty()
        val chosen = if (target.isNotEmpty()) {
            candidates.firstOrNull { el ->
                val lang = el.getAttribute("xml:lang").ifEmpty { el.getAttribute("lang") }.lowercase()
                lang == target || lang.startsWith("$target-")
            } ?: candidates.first()
        } else {
            candidates.first()
        }
        chosen.children.filter { it.localName.equals("text", true) }.forEach { textEl ->
            val key = textEl.getAttribute("for").ifEmpty { getTtmlAttr(textEl, "for") }
            val value = visibleTextOf(textEl).replace(MULTI_WS, " ").trim()
            if (key.isNotEmpty() && value.isNotEmpty()) out[key] = value
        }
    }

    private fun extractHeadTransliterations(
        node: XmlElement,
        out: MutableMap<String, String>,
    ) {
        val container = node.children.firstOrNull { it.localName.equals("transliterations", true) } ?: return
        val first = container.children.firstOrNull { it.localName.equals("transliteration", true) } ?: return
        first.children.filter { it.localName.equals("text", true) }.forEach { textEl ->
            val key = textEl.getAttribute("for").ifEmpty { getTtmlAttr(textEl, "for") }
            val value = visibleTextOf(textEl).replace(MULTI_WS, " ").trim()
            if (key.isNotEmpty() && value.isNotEmpty()) out[key] = value
        }
    }

    private fun parseRichWords(
        spans: List<XmlElement>,
        containerEndMs: Long?,
        offsetSec: Double,
        isBackground: Boolean,
    ): List<LyricsWord> {
        val words = mutableListOf<LyricsWord>()

        fun visit(span: XmlElement, parentEndMs: Long?) {
            val startMs = parseOffsetTime(timingAttrOf(span, "begin"), offsetSec)
            val explicitEnd = parseEndAttr(span, startMs, offsetSec)
            val childSpans = span.children.filter { it.localName.equals("span", true) && !isAsideElement(it) }

            if (startMs == null && childSpans.isNotEmpty()) {
                childSpans.forEach { visit(it, explicitEnd ?: parentEndMs) }
                return
            }
            if (startMs == null) return

            // If this span wraps timed child spans, recurse so we get leaf word timings.
            if (childSpans.any { timingAttrOf(it, "begin").isNotEmpty() }) {
                childSpans.forEach { visit(it, explicitEnd ?: parentEndMs) }
                return
            }

            val nextBegin = generateSequence(span.nextSibling) { it.nextSibling }
                .filterIsInstance<XmlElement>()
                .filterNot(::isAsideElement)
                .firstNotNullOfOrNull { parseOffsetTime(timingAttrOf(it, "begin"), offsetSec) }
            val endMs = (explicitEnd ?: nextBegin ?: parentEndMs ?: startMs).coerceAtLeast(startMs)

            val rawText = visibleTextOf(span).replace(MULTI_WS, " ")
            if (rawText.isBlank()) return

            val nextSep = span.nextSibling as? XmlText
            val needsTrailingSpace = !rawText.endsWith(' ') &&
                nextSep != null && nextSep.value.any { it == ' ' || it == '\t' }
            val finalText = if (needsTrailingSpace) "$rawText " else rawText

            words += LyricsWord(
                text = finalText,
                startMs = startMs,
                endMs = endMs,
                isBackground = isBackground,
            )
        }

        spans.forEach { visit(it, containerEndMs) }
        if (words.isNotEmpty() && words.last().text.endsWith(' ')) {
            val last = words.removeAt(words.lastIndex)
            words += last.copy(text = last.text.trimEnd(' '))
        }
        return words
    }

    private fun formatTimestamp(timestampMs: Long): String {
        val totalSeconds = timestampMs / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        val centiseconds = (timestampMs % 1000) / 10
        return "%02d:%02d.%02d".format(minutes, seconds, centiseconds)
    }
}

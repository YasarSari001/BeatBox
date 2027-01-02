package com.blackstack.beatbox.lyrics

import com.blackstack.beatbox.AppLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Keyless live lyrics translator using Google Translate's GTX endpoint.
 *
 * Uses pure-Kotlin batching and recursive split-on-mismatch so every lyric
 * timestamp stays strictly aligned. Callers persist the resulting [SyncedLyrics]
 * through `MetrolistMlxCodec` so translations remain available offline forever.
 */
object LyricsTranslator {

    private const val CONNECT_TIMEOUT_MS = 6_000
    private const val READ_TIMEOUT_MS = 10_000
    private const val MAX_BATCH_CHARS = 1_200

    suspend fun translateLyrics(
        lyrics: SyncedLyrics,
        targetLang: AppLanguage,
    ): Result<SyncedLyrics> = withContext(Dispatchers.IO) {
        runCatching {
            val targetCode = LyricsTranslationHelper.targetLanguageCode(targetLang)
            val originals = lyrics.lines.map { it.text }
            val batches = LyricsTranslationHelper.buildBatches(originals, MAX_BATCH_CHARS)
            if (batches.isEmpty()) return@runCatching lyrics

            val translatedMap = HashMap<Int, String>(originals.size)
            for (batch in batches) {
                translateBatchRecursive(batch, originals, targetCode, translatedMap)
            }
            if (translatedMap.isEmpty()) {
                error("Translation returned empty result")
            }

            val updatedLines = lyrics.lines.mapIndexed { idx, line ->
                val tr = translatedMap[idx]?.trim()?.takeIf { it.isNotEmpty() }
                val effective = if (tr != null && !tr.equals(line.text.trim(), ignoreCase = true)) tr else line.translation
                line.copy(translation = effective)
            }
            lyrics.copy(lines = updatedLines)
        }
    }

    private fun translateBatchRecursive(
        indices: List<Int>,
        originals: List<String>,
        targetCode: String,
        output: MutableMap<Int, String>,
    ) {
        if (indices.isEmpty()) return
        val texts = indices.map { originals[it] }
        val payload = LyricsTranslationHelper.joinBatch(texts)
        val rawTranslated = requestGtx(payload, targetCode)
            ?: error("Translation request failed")
        val split = LyricsTranslationHelper.splitBatchTranslation(rawTranslated, indices.size)
        if (split != null) {
            indices.forEachIndexed { pos, originalIdx ->
                output[originalIdx] = split[pos]
            }
        } else if (indices.size > 1) {
            val mid = indices.size / 2
            translateBatchRecursive(indices.subList(0, mid), originals, targetCode, output)
            translateBatchRecursive(indices.subList(mid, indices.size), originals, targetCode, output)
        } else {
            output[indices.first()] = rawTranslated.trim()
        }
    }

    private fun requestGtx(text: String, targetCode: String): String? {
        val encoded = URLEncoder.encode(text, "UTF-8")
        val urlStr =
            "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$targetCode&dt=t&q=$encoded"
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) NeuroMusic/1.0")
        }
        return try {
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            LyricsTranslationHelper.parseGtxResponse(body)
        } finally {
            runCatching { conn.disconnect() }
        }
    }
}

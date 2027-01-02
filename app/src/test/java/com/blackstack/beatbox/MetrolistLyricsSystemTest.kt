package com.blackstack.beatbox

import androidx.compose.ui.text.style.TextAlign
import com.blackstack.beatbox.lyrics.LRCParser
import com.blackstack.beatbox.lyrics.LyricsMetadata
import com.blackstack.beatbox.lyrics.LyricsRomanizer
import com.blackstack.beatbox.lyrics.LyricsTimingKind
import com.blackstack.beatbox.lyrics.LyricsWord
import com.blackstack.beatbox.lyrics.MetrolistLyricsHelpers
import com.blackstack.beatbox.lyrics.MetrolistMlxCodec
import com.blackstack.beatbox.lyrics.MultiProviderLyricsClient
import com.blackstack.beatbox.lyrics.SyncedLyrics
import com.blackstack.beatbox.lyrics.SyncedLyricsLine
import com.blackstack.beatbox.lyrics.TTMLParser
import com.blackstack.beatbox.lyrics.timingKind
import com.blackstack.beatbox.ui.player.LyricsListItem
import com.blackstack.beatbox.ui.player.assignLineAlignments
import com.blackstack.beatbox.ui.player.buildLyricsTimelineItems
import com.blackstack.beatbox.ui.player.findActiveLineIndices
import com.blackstack.beatbox.ui.player.resolveWordRanges
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe

class MetrolistLyricsSystemTest : StringSpec({

    "TTMLParser parseToSyncedLyrics extracts word endMs, duet agents, background vocals, songwriters, and translations" {
        val ttml = """
            <tt xmlns:ttm="http://www.w3.org/ns/ttml#metadata" xmlns:itunes="http://music.apple.com/lyric-ttml-internal">
              <head>
                <metadata>
                  <ttm:agent xml:id="a1" type="person"/>
                  <ttm:agent xml:id="a2" type="person"/>
                  <itunes:iTunesMetadata>
                    <songwriters><songwriter>Jane Doe</songwriter><songwriter>John Smith</songwriter></songwriters>
                    <translations>
                      <translation xml:lang="tr">
                        <text for="L1">Merhaba dünya</text>
                      </translation>
                    </translations>
                  </itunes:iTunesMetadata>
                </metadata>
              </head>
              <body>
                <div>
                  <p begin="00:01.000" end="00:03.000" ttm:agent="a1" itunes:key="L1">
                    <span begin="00:01.000" end="00:01.500">Hello</span> <span begin="00:01.500" end="00:02.200">world</span>
                    <span ttm:role="x-bg" begin="00:02.300" end="00:02.900"><span begin="00:02.300" end="00:02.900">yeah</span></span>
                  </p>
                  <p begin="00:03.500" end="00:05.000" ttm:agent="a2">
                    <span begin="00:03.500" end="00:04.200">Answer</span> <span begin="00:04.200" end="00:05.000">back</span>
                  </p>
                </div>
              </body>
            </tt>
        """.trimIndent()

        val lyrics = TTMLParser.parseToSyncedLyrics(
            ttmlContent = ttml,
            source = "BetterLyrics",
            title = "Test",
            artist = "Artists",
            preferredLang = "tr",
        ).shouldNotBeNull()

        lyrics.timingKind() shouldBe LyricsTimingKind.WORD_SYNCED
        lyrics.metadata.source shouldBe "BetterLyrics"
        lyrics.metadata.songwriters shouldBe listOf("Jane Doe", "John Smith")
        lyrics.metadata.agents.size shouldBe 2
        lyrics.lines.size shouldBe 2

        val first = lyrics.lines[0]
        first.text shouldBe "Hello world"
        first.words.size shouldBe 2
        first.words[0].startMs shouldBe 1_000L
        first.words[0].endMs shouldBe 1_500L
        first.words[1].startMs shouldBe 1_500L
        first.words[1].endMs shouldBe 2_200L
        first.backgroundText shouldBe "yeah"
        first.backgroundWords.size shouldBe 1
        first.translation shouldBe "Merhaba dünya"
        first.agent shouldBe "v1"

        val second = lyrics.lines[1]
        second.agent shouldBe "v2"
        second.endTimeMs shouldBe 5_000L
    }

    "MetrolistMlxCodec round-trips rich metadata losslessly and LRCParser delegates MLX transparently" {
        val original = SyncedLyrics(
            lines = listOf(
                SyncedLyricsLine(
                    timestampMs = 1_000L,
                    endTimeMs = 3_000L,
                    text = "Hello world",
                    words = listOf(
                        LyricsWord("Hello ", 1_000L, 1_500L),
                        LyricsWord("world", 1_500L, 2_400L),
                    ),
                    translation = "Merhaba dünya",
                    romanization = "helo werld",
                    agent = "v1",
                    backgroundText = "oh yeah",
                    backgroundWords = listOf(
                        LyricsWord("oh ", 2_400L, 2_600L, isBackground = true),
                        LyricsWord("yeah", 2_600L, 3_000L, isBackground = true),
                    ),
                ),
            ),
            metadata = LyricsMetadata(
                title = "Track",
                artist = "Singer",
                album = "Album",
                source = "BetterLyrics",
                songwriters = listOf("Alice", "Bob"),
                agents = mapOf("v1" to "person", "v2" to "person"),
            ),
        )

        val encoded = MetrolistMlxCodec.encode(original)
        MetrolistMlxCodec.isMlxFormat(encoded) shouldBe true

        val decoded = LRCParser.parse(encoded).getOrNull().shouldNotBeNull()
        decoded.metadata.source shouldBe "BetterLyrics"
        decoded.metadata.songwriters shouldBe listOf("Alice", "Bob")
        decoded.metadata.agents shouldBe mapOf("v1" to "person", "v2" to "person")

        val line = decoded.lines.single()
        line.timestampMs shouldBe 1_000L
        line.endTimeMs shouldBe 3_000L
        line.text shouldBe "Hello world"
        line.agent shouldBe "v1"
        line.translation shouldBe "Merhaba dünya"
        line.romanization shouldBe "helo werld"
        line.backgroundText shouldBe "oh yeah"
        line.words.size shouldBe 2
        line.words[0].endMs shouldBe 1_500L
        line.words[1].endMs shouldBe 2_400L
        line.backgroundWords.size shouldBe 2
    }

    "LyricsRomanizer handles Hangul, Kana, Cyrillic, Greek and returns null for Latin text" {
        LyricsRomanizer.romanize("Hello world!").shouldBeNull()
        LyricsRomanizer.romanize("Ağaçları severim").shouldBeNull()
        LyricsRomanizer.romanize("안녕").shouldNotBeNull() shouldBe "annyeong"
        LyricsRomanizer.romanize("ありがとう").shouldNotBeNull() shouldBe "arigatou"
        LyricsRomanizer.romanize("Привет").shouldNotBeNull() shouldBe "Privet"
        LyricsRomanizer.romanize("Ελλάδα").shouldNotBeNull() shouldBe "Ellada"
    }

    "assignLineAlignments alternates duet singers and centers groups" {
        val lines = listOf(
            SyncedLyricsLine(0L, "One", agent = "v1"),
            SyncedLyricsLine(1000L, "Two", agent = "v2"),
            SyncedLyricsLine(2000L, "Together", agent = "v1000"),
        )
        val agents = mapOf("v1" to "person", "v2" to "person", "v1000" to "group")
        val aligned = assignLineAlignments(lines, agents, respectAgentPositioning = true, baseAlignment = TextAlign.Center)
        aligned[0] shouldBe TextAlign.Left
        aligned[1] shouldBe TextAlign.Right
        aligned[2] shouldBe TextAlign.Center

        val flat = assignLineAlignments(lines, agents, respectAgentPositioning = false, baseAlignment = TextAlign.Center)
        flat[0] shouldBe TextAlign.Center
        flat[1] shouldBe TextAlign.Center
        flat[2] shouldBe TextAlign.Center
    }

    "buildLyricsTimelineItems inserts instrumental interval dots for gaps >= 5s and appends credits" {
        val lines = listOf(
            SyncedLyricsLine(6_000L, "Line 1", endTimeMs = 8_000L),
            SyncedLyricsLine(10_000L, "Line 2", endTimeMs = 12_000L), // 2s gap: no dot
            SyncedLyricsLine(18_500L, "Line 3", endTimeMs = 20_000L), // 6.5s gap: dot
        )
        val items = buildLyricsTimelineItems(lines, synced = true, provider = "BetterLyrics", songwriters = listOf("Writer"))
        items.filterIsInstance<LyricsListItem.Interval>().size shouldBe 2
        val credits = items.filterIsInstance<LyricsListItem.Credits>().single()
        credits.provider shouldBe "BetterLyrics"
        credits.songwriters shouldBe listOf("Writer")
    }

    "findActiveLineIndices supports overlapping duet lines" {
        val lines = listOf(
            SyncedLyricsLine(1_000L, "Lead", endTimeMs = 4_000L),
            SyncedLyricsLine(2_500L, "Harmony", endTimeMs = 5_000L),
        )
        findActiveLineIndices(lines, 3_000L) shouldBe setOf(0, 1)
    }

    "prefersLyrics prioritizes WORD_SYNCED over LINE_SYNCED over UNSYNCED when enabled" {
        val word = SyncedLyrics(
            lines = listOf(SyncedLyricsLine(1_000L, "Hi", words = listOf(LyricsWord("Hi", 1_000L, 1_800L)))),
            metadata = LyricsMetadata(source = "Unison"),
        )
        val line = SyncedLyrics(
            lines = listOf(SyncedLyricsLine(1_000L, "Hi"), SyncedLyricsLine(3_000L, "Bye")),
            metadata = LyricsMetadata(source = "BetterLyrics"),
        )
        val plain = SyncedLyrics(
            lines = listOf(SyncedLyricsLine(0L, "Hi"), SyncedLyricsLine(0L, "Bye")),
            metadata = LyricsMetadata(source = "Lyrics.ovh"),
        )
        MultiProviderLyricsClient.prefersLyrics(word, line, preferWordSynced = true) shouldBe true
        MultiProviderLyricsClient.prefersLyrics(line, plain, preferWordSynced = true) shouldBe true
        MultiProviderLyricsClient.prefersLyrics(line, word, preferWordSynced = false) shouldBe true
    }

    "Paxsenix JSON and KuGou credit filtering parse cleanly" {
        val paxJson = """
            {
              "content": [
                {
                  "timestamp": 1000,
                  "endtime": 2500,
                  "oppositeTurn": false,
                  "text": [{"text": "Hello ", "timestamp": 1000, "endtime": 1600}, {"text": "you", "timestamp": 1600, "endtime": 2400}],
                  "backgroundText": [{"text": "yeah", "timestamp": 2000, "endtime": 2500}]
                },
                {
                  "timestamp": 3000,
                  "endtime": 4500,
                  "oppositeTurn": true,
                  "text": [{"text": "Reply", "timestamp": 3000, "endtime": 4500}]
                }
              ]
            }
        """.trimIndent()
        val parsed = MetrolistLyricsHelpers.parsePaxsenixJson(paxJson, "Song", "Duo").shouldNotBeNull()
        parsed.timingKind() shouldBe LyricsTimingKind.WORD_SYNCED
        parsed.metadata.agents.size shouldBe 2
        parsed.lines[0].backgroundText shouldBe "yeah"
        parsed.lines[1].agent shouldBe "v2"

        val cleaned = MetrolistLyricsHelpers.cleanKuGouLrc(
            "[00:00.00]Composer: Test\n[00:01.00]作词: Somebody\n[00:05.00]Real lyric"
        )
        cleaned shouldBe "[00:05.00]Real lyric"
    }

    "resolveWordRanges infers missing end timestamps cleanly" {
        val ranges = resolveWordRanges(
            listOf(LyricsWord("Hi ", 1_000L, 0L), LyricsWord("there", 1_500L, 0L)),
            lineEndMs = 2_300L,
        )
        ranges shouldBe listOf(1_000L to 1_500L, 1_500L to 2_300L)
    }
})

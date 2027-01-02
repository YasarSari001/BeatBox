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
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.Room
import android.content.Context

/**
 * Kelime bazlı zaman damgası (gelişmiş LRC / TTML).
 *
 * Metrolist'in `WordTimestamp` modelinden uyarlanmıştır; yalnızca BeatBox'ın
 * karaoke ekranı için gereken alanları taşır.
 *
 * @property text Kelimenin ham metni (ayırıcı boşluklar dahil)
 * @property startMs Kelimenin söylenmeye başladığı an (milisaniye)
 */
data class LyricsWord(
    val text: String,
    val startMs: Long,
    val endMs: Long = 0L,
    val isBackground: Boolean = false,
)

/**
 * Represents a single line of synchronized lyrics with timestamp
 * 
 * @property timestampMs The timestamp in milliseconds when this line should be displayed
 * @property text The lyrics text for this line
 * @property words Optional word-level timings for karaoke highlighting
 * @property translation Optional line translation (x-translation)
 * @property romanization Optional line romanization (x-romanization)
 * @property endTimeMs Optional explicit line end timestamp in milliseconds
 * @property agent Optional singer/agent identifier (e.g., "v1", "v2", "v1000")
 * @property isBackground True when this entire line is a backing vocal
 * @property backgroundText Optional inline backing vocal text
 * @property backgroundWords Optional word-level timings for inline backing vocals
 * @property songPart Optional section label (Verse, Chorus, Bridge, ...)
 */
data class SyncedLyricsLine(
    val timestampMs: Long,
    val text: String,
    val words: List<LyricsWord> = emptyList(),
    val translation: String? = null,
    val romanization: String? = null,
    val endTimeMs: Long? = null,
    val agent: String? = null,
    val isBackground: Boolean = false,
    val backgroundText: String? = null,
    val backgroundWords: List<LyricsWord> = emptyList(),
    val songPart: String? = null,
)

/**
 * Represents complete synchronized lyrics for a song
 * 
 * @property lines List of synced lyrics lines sorted by timestamp
 * @property metadata Optional metadata extracted from LRC/TTML/MLX file
 */
data class SyncedLyrics(
    val lines: List<SyncedLyricsLine>,
    val metadata: LyricsMetadata = LyricsMetadata(),
)

/**
 * Timing precision of a lyrics document, mirroring Metrolist's `LyricsTimingKind`.
 */
enum class LyricsTimingKind {
    UNSYNCED,
    LINE_SYNCED,
    WORD_SYNCED,
}

/**
 * Determines whether [this] lyrics document has word-level, line-level, or no timing.
 */
fun SyncedLyrics.timingKind(): LyricsTimingKind {
    if (lines.any { line ->
            val allWords = line.words + line.backgroundWords
            allWords.any { it.endMs > it.startMs } || line.words.size >= 2
        }
    ) {
        return LyricsTimingKind.WORD_SYNCED
    }
    val nonEmpty = lines.filter { it.text.isNotBlank() || !it.backgroundText.isNullOrBlank() || it.words.isNotEmpty() }
    val hasLineTiming = when {
        nonEmpty.isEmpty() -> false
        nonEmpty.size == 1 -> nonEmpty.first().timestampMs > 0L || (nonEmpty.first().endTimeMs ?: 0L) > 0L
        else -> {
            val firstTs = nonEmpty.first().timestampMs
            nonEmpty.any { it.timestampMs != firstTs }
        }
    }
    return if (hasLineTiming) LyricsTimingKind.LINE_SYNCED else LyricsTimingKind.UNSYNCED
}

/**
 * Metadata extracted from LRC/TTML/MLX file tags
 * 
 * @property title Song title from [ti:] tag
 * @property artist Artist name from [ar:] tag
 * @property album Album name from [al:] tag
 * @property by Creator/author from [by:] tag
 * @property offset Timing offset in milliseconds from [offset:] tag
 * @property source Source of the lyrics (e.g., "BetterLyrics", "LRCLIB", "Paxsenix", "local")
 * @property songwriters Optional songwriter credits
 * @property agents Optional agent ID -> type map ("person", "group", "other")
 */
data class LyricsMetadata(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val by: String? = null,
    val offset: Long = 0L,
    val source: String? = null,
    val songwriters: List<String> = emptyList(),
    val agents: Map<String, String> = emptyMap(),
)

/**
 * Room database entity for caching lyrics
 * 
 * @property songId Unique identifier for the song (primary key)
 * @property lrcContent The lyrics content in LRC format
 * @property source Source of the lyrics ("local" or "api")
 * @property fetchedAt Timestamp when lyrics were fetched/cached
 */
@Entity(tableName = "lyrics_cache")
data class CachedLyrics(
    @PrimaryKey val songId: Long,
    val lrcContent: String,
    val source: String,
    val fetchedAt: Long,
)

/**
 * Data Access Object for lyrics cache operations
 */
@Dao
interface LyricsCacheDao {
    /**
     * Retrieves cached lyrics for a specific song
     * 
     * @param songId The unique identifier of the song
     * @return CachedLyrics if found, null otherwise
     */
    @Query("SELECT * FROM lyrics_cache WHERE songId = :songId")
    suspend fun getLyrics(songId: Long): CachedLyrics?
    
    /**
     * Inserts or replaces lyrics in the cache
     * 
     * @param lyrics The lyrics to cache
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLyrics(lyrics: CachedLyrics)
    
    /**
     * Deletes cached lyrics for a specific song
     * 
     * @param songId The unique identifier of the song
     */
    @Query("DELETE FROM lyrics_cache WHERE songId = :songId")
    suspend fun deleteLyrics(songId: Long)

    /** Tüm çevrimdışı söz önbelleğini temizler. */
    @Query("DELETE FROM lyrics_cache")
    suspend fun clearAll()
}

/**
 * Room database for lyrics caching
 */
@Database(entities = [CachedLyrics::class], version = 1, exportSchema = false)
abstract class LyricsDatabase : RoomDatabase() {
    /**
     * Provides access to the lyrics cache DAO
     */
    abstract fun lyricsCacheDao(): LyricsCacheDao
    
    companion object {
        @Volatile
        private var INSTANCE: LyricsDatabase? = null
        
        /**
         * Gets the singleton database instance
         * Thread-safe implementation using double-checked locking
         * 
         * @param context Application context
         * @return The LyricsDatabase instance
         */
        fun getDatabase(context: Context): LyricsDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LyricsDatabase::class.java,
                    "lyrics_database"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}

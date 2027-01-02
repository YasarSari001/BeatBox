package com.blackstack.beatbox.audio

import kotlin.math.abs
import kotlin.math.sqrt

/** Offline AI DJ mood mix categories. */
enum class MoodMixType {
    FOCUS,
    WORKOUT,
    NIGHT_CHILL,
    ENERGY_BOOST,
}

/** Per-track extracted audio metrics used for mood classification and DJ flow. */
data class TrackAudioFeatures(
    val bpm: Int = 0,
    val energy: Float = -1f,
    val dynamicRange: Float = -1f,
)

/** Generic input wrapper so Android and Desktop share the exact same engine. */
data class MoodMixInput<T>(
    val item: T,
    val title: String,
    val artist: String,
    val album: String,
    val folderName: String,
    val durationMs: Long,
    val playCount: Int = 0,
    val isFavorite: Boolean = false,
    val features: TrackAudioFeatures = TrackAudioFeatures(),
)

/** Generated smart mix ordered for smooth DJ transitions. */
data class MoodMix<T>(
    val type: MoodMixType,
    val tracks: List<T>,
    val averageBpm: Int,
    val isRecommendedNow: Boolean,
)

/**
 * Pure Kotlin offline AI DJ engine that creates mood & tempo auto-mixes
 * using BPM estimates, waveform energy/dynamic range, listening hour,
 * metadata hints, and light play-history preferences.
 */
object MoodMixEngine {

    private val FOCUS_KEYWORDS = listOf(
        "lofi", "lo-fi", "study", "focus", "piano", "ambient", "instrumental",
        "classical", "classic", "odak", "enstr", "calm", "soft", "minimal",
        "soundtrack", "score", "meditation", "deep work", "coding", "relax",
    )
    private val WORKOUT_KEYWORDS = listOf(
        "gym", "workout", "run", "phonk", "hardstyle", "metal", "trap",
        "rock", "spor", "cardio", "remix", "pump", "power", "beast",
        "drill", "techno", "bass", "heavy", "intense", "hype", "fast",
    )
    private val NIGHT_CHILL_KEYWORDS = listOf(
        "chill", "night", "sleep", "slow", "acoustic", "akustik", "gece",
        "sakin", "ballad", "jazz", "rain", "moon", "midnight", "uyku",
        "lullaby", "dream", "mellow", "late", "soul", "r&b", "breeze",
    )
    private val ENERGY_BOOST_KEYWORDS = listOf(
        "party", "dance", "club", "edm", "pop", "hit", "summer", "enerji",
        "upbeat", "disco", "funk", "groove", "happy", "vibe", "house",
        "electric", "electro", "yaz", "dans", "festival", "anthem",
    )

    fun recommendedMoodForHour(hourOfDay: Int): MoodMixType = when (hourOfDay.mod(24)) {
        in 5..10 -> MoodMixType.ENERGY_BOOST
        in 11..16 -> MoodMixType.FOCUS
        in 17..20 -> MoodMixType.WORKOUT
        else -> MoodMixType.NIGHT_CHILL
    }

    /**
     * Derives normalized energy (`0..1`) and dynamic range (`0..1`) from a
     * waveform amplitude envelope. Automatically rescales `WaveformExtractor`
     * envelopes that occupy `0.14..1.0`.
     */
    fun estimateFeaturesFromWaveform(envelope: FloatArray): TrackAudioFeatures {
        if (envelope.isEmpty()) return TrackAudioFeatures()
        val minVal = envelope.minOrNull() ?: 0f
        val rescaleFromExtractor = minVal >= 0.135f
        val samples = FloatArray(envelope.size) { idx ->
            val v = envelope[idx].coerceIn(0f, 1f)
            if (rescaleFromExtractor) ((v - 0.14f) / 0.86f).coerceIn(0f, 1f) else v
        }
        var sum = 0.0
        for (s in samples) sum += s
        val mean = (sum / samples.size).toFloat().coerceIn(0f, 1f)
        var varSum = 0.0
        for (s in samples) {
            val d = s - mean
            varSum += d * d
        }
        val stdDev = sqrt(varSum / samples.size).toFloat()
        val dynamicRange = (stdDev * 2.5f).coerceIn(0f, 1f)
        return TrackAudioFeatures(bpm = 0, energy = mean, dynamicRange = dynamicRange)
    }

    fun <T> buildMixes(
        inputs: List<MoodMixInput<T>>,
        hourOfDay: Int,
        maxTracksPerMix: Int = 25,
    ): List<MoodMix<T>> {
        if (inputs.isEmpty() || maxTracksPerMix <= 0) return emptyList()

        val recommended = recommendedMoodForHour(hourOfDay)
        val orderedTypes = buildList {
            add(recommended)
            for (type in MoodMixType.entries) {
                if (type != recommended) add(type)
            }
        }

        val usedCounts = mutableMapOf<Int, Int>()
        val useDiversityPenalty = inputs.size >= 12
        val targetSize = maxTracksPerMix.coerceAtMost(inputs.size)

        return orderedTypes.map { mood ->
            val scored = inputs.mapIndexed { idx, input ->
                val baseScore = scoreForMood(input, mood)
                val penalty = if (useDiversityPenalty) (usedCounts[idx] ?: 0) * 1.6f else 0f
                Triple(idx, input, baseScore - penalty)
            }
                .sortedWith(
                    compareByDescending<Triple<Int, MoodMixInput<T>, Float>> { it.third }
                        .thenByDescending { it.second.playCount }
                        .thenBy { it.second.title.lowercase() }
                )
                .take(targetSize)

            scored.forEach { (idx, _, _) ->
                usedCounts[idx] = (usedCounts[idx] ?: 0) + 1
            }

            val selectedInputs = orderForDjFlow(scored.map { it.second }, mood)
            val measuredBpms = selectedInputs.mapNotNull { it.features.bpm.takeIf { bpm -> bpm > 0 } }
            val avgBpm = if (measuredBpms.isNotEmpty()) {
                measuredBpms.average().toInt()
            } else {
                defaultBpmFor(mood)
            }

            MoodMix(
                type = mood,
                tracks = selectedInputs.map { it.item },
                averageBpm = avgBpm,
                isRecommendedNow = mood == recommended,
            )
        }.filter { it.tracks.isNotEmpty() }
    }

    private fun <T> scoreForMood(input: MoodMixInput<T>, mood: MoodMixType): Float {
        var score = 0f
        val features = input.features

        // 1. BPM alignment
        if (features.bpm > 0) {
            score += when (mood) {
                MoodMixType.WORKOUT -> bpmWindowScore(features.bpm, 122, 165, 140)
                MoodMixType.ENERGY_BOOST -> bpmWindowScore(features.bpm, 108, 142, 124)
                MoodMixType.FOCUS -> bpmWindowScore(features.bpm, 72, 112, 92)
                MoodMixType.NIGHT_CHILL -> bpmWindowScore(features.bpm, 55, 98, 76)
            } * 4.2f
        }

        // 2. Energy & dynamic range alignment
        if (features.energy >= 0f) {
            val e = features.energy.coerceIn(0f, 1f)
            val dr = if (features.dynamicRange >= 0f) features.dynamicRange.coerceIn(0f, 1f) else 0.5f
            score += when (mood) {
                MoodMixType.WORKOUT -> e * 3.0f + dr * 0.8f
                MoodMixType.ENERGY_BOOST -> (1f - abs(e - 0.72f)) * 2.8f + dr * 0.6f
                MoodMixType.FOCUS -> (1f - abs(e - 0.44f)) * 2.4f + (1f - dr) * 1.4f
                MoodMixType.NIGHT_CHILL -> (1f - e) * 3.0f + (1f - dr) * 0.9f
            }
        }

        // 3. Metadata keyword hints (essential for unplayed/un-analyzed songs)
        val haystack = "${input.title} ${input.artist} ${input.album} ${input.folderName}".lowercase()
        val keywords = when (mood) {
            MoodMixType.FOCUS -> FOCUS_KEYWORDS
            MoodMixType.WORKOUT -> WORKOUT_KEYWORDS
            MoodMixType.NIGHT_CHILL -> NIGHT_CHILL_KEYWORDS
            MoodMixType.ENERGY_BOOST -> ENERGY_BOOST_KEYWORDS
        }
        var kwHits = 0
        for (kw in keywords) {
            if (haystack.contains(kw)) {
                kwHits++
                if (kwHits >= 3) break
            }
        }
        score += kwHits * 2.4f

        // 4. Duration fit & light personal preference tie-breakers
        val durationSec = input.durationMs / 1000L
        score += when (mood) {
            MoodMixType.FOCUS -> if (durationSec >= 180L) 0.8f else 0.1f
            MoodMixType.WORKOUT -> if (durationSec in 120L..270L) 0.8f else 0.2f
            MoodMixType.NIGHT_CHILL -> if (durationSec >= 180L) 0.7f else 0.2f
            MoodMixType.ENERGY_BOOST -> if (durationSec in 135L..260L) 0.8f else 0.2f
        }
        if (input.isFavorite) score += 0.9f
        if (input.playCount > 0) {
            score += (input.playCount.coerceAtMost(12) * 0.08f)
        }
        return score
    }

    private fun bpmWindowScore(bpm: Int, minGood: Int, maxGood: Int, ideal: Int): Float {
        if (bpm in minGood..maxGood) {
            val span = ((maxGood - minGood) / 2f).coerceAtLeast(1f)
            return 1f - (abs(bpm - ideal) / span) * 0.35f
        }
        val dist = if (bpm < minGood) minGood - bpm else bpm - maxGood
        return (0.5f - dist / 60f).coerceAtLeast(-0.5f)
    }

    private fun <T> orderForDjFlow(selected: List<MoodMixInput<T>>, mood: MoodMixType): List<MoodMixInput<T>> {
        if (selected.size <= 2) return selected
        fun flowKey(item: MoodMixInput<T>): Float {
            val bpmPart = if (item.features.bpm > 0) item.features.bpm.toFloat() else defaultBpmFor(mood).toFloat()
            val energyPart = if (item.features.energy >= 0f) item.features.energy * 40f else 20f
            return bpmPart + energyPart
        }
        return when (mood) {
            MoodMixType.WORKOUT, MoodMixType.ENERGY_BOOST -> selected.sortedBy { flowKey(it) }
            MoodMixType.NIGHT_CHILL -> selected.sortedByDescending { flowKey(it) }
            MoodMixType.FOCUS -> selected.sortedBy { abs(flowKey(it) - (defaultBpmFor(mood) + 18f)) }
        }
    }

    private fun defaultBpmFor(mood: MoodMixType): Int = when (mood) {
        MoodMixType.FOCUS -> 92
        MoodMixType.WORKOUT -> 136
        MoodMixType.NIGHT_CHILL -> 78
        MoodMixType.ENERGY_BOOST -> 122
    }
}

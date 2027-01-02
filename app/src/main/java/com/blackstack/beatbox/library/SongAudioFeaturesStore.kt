package com.blackstack.beatbox.library

import android.content.Context
import androidx.core.content.edit
import com.blackstack.beatbox.audio.TrackAudioFeatures

/**
 * Persists per-song BPM (from live FFT beat detection) and waveform energy /
 * dynamic-range metrics so offline AI DJ mood mixes improve as you listen.
 */
object SongAudioFeaturesStore {
    private const val PREFS_NAME = "BeatBoxAudioFeatures"
    private const val PREFIX_BPM = "bpm_"
    private const val PREFIX_ENERGY = "energy_"
    private const val PREFIX_DR = "dr_"

    fun saveBpm(context: Context, songId: Long, bpm: Int) {
        if (songId <= 0L || bpm !in 50..220) return
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putInt("$PREFIX_BPM$songId", bpm)
            }
    }

    fun saveWaveformFeatures(context: Context, songId: Long, features: TrackAudioFeatures) {
        if (songId <= 0L || features.energy < 0f) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.contains("$PREFIX_ENERGY$songId")) return
        prefs.edit {
            putFloat("$PREFIX_ENERGY$songId", features.energy.coerceIn(0f, 1f))
            if (features.dynamicRange >= 0f) {
                putFloat("$PREFIX_DR$songId", features.dynamicRange.coerceIn(0f, 1f))
            }
        }
    }

    fun loadAll(context: Context): Map<Long, TrackAudioFeatures> {
        val all = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .all
        if (all.isEmpty()) return emptyMap()
        val bpms = mutableMapOf<Long, Int>()
        val energies = mutableMapOf<Long, Float>()
        val drs = mutableMapOf<Long, Float>()
        for ((key, value) in all) {
            when {
                key.startsWith(PREFIX_BPM) -> {
                    val id = key.removePrefix(PREFIX_BPM).toLongOrNull() ?: continue
                    val bpm = (value as? Number)?.toInt() ?: continue
                    if (bpm in 50..220) bpms[id] = bpm
                }
                key.startsWith(PREFIX_ENERGY) -> {
                    val id = key.removePrefix(PREFIX_ENERGY).toLongOrNull() ?: continue
                    energies[id] = (value as? Number)?.toFloat() ?: continue
                }
                key.startsWith(PREFIX_DR) -> {
                    val id = key.removePrefix(PREFIX_DR).toLongOrNull() ?: continue
                    drs[id] = (value as? Number)?.toFloat() ?: continue
                }
            }
        }
        val ids = HashSet<Long>(bpms.size + energies.size + drs.size)
        ids.addAll(bpms.keys)
        ids.addAll(energies.keys)
        ids.addAll(drs.keys)
        return ids.associateWith { id ->
            TrackAudioFeatures(
                bpm = bpms[id] ?: 0,
                energy = energies[id] ?: -1f,
                dynamicRange = drs[id] ?: -1f,
            )
        }
    }
}

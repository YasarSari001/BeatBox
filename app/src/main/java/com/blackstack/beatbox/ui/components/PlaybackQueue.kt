package com.blackstack.beatbox.ui.components

import com.blackstack.beatbox.AudioFile

/**
 * Kuyruktaki bir sonraki şarkıyı seçer.
 *
 * Karıştırma açıkken mevcut şarkı hariç rastgele bir parça seçilir; kapalıyken
 * listedeki sıradaki parça, sona gelindiyse listenin ilk parçası döner.
 */
fun nextSongInQueue(
    queue: List<AudioFile>,
    currentId: Long?,
    shuffle: Boolean
): AudioFile? {
    if (queue.isEmpty()) return null
    if (shuffle) {
        val available = queue.filter { it.id != currentId }
        return if (available.isNotEmpty()) available.random() else queue.random()
    }
    val index = queue.indexOfFirst { it.id == currentId }
    return if (index >= 0 && index < queue.lastIndex) queue[index + 1] else queue.first()
}

/**
 * Az dinlenenleri öne çıkaran karışık seçim.
 *
 * Her şarkının ağırlığı `1 / (1 + çalma sayısı)` olur; ağırlıklı rastgele
 * seçimde hiç dinlenmemiş şarkı en yüksek şansı alır.
 *
 * @param playCounts Şarkı kimliğine göre çalma sayısı; olmayan şarkı 0 sayılır.
 * @param random 0..1 arası rastgele değer (test için dışarıdan verilebilir).
 */
fun weightedShuffleNext(
    queue: List<AudioFile>,
    currentId: Long?,
    playCounts: Map<Long, Int>,
    random: () -> Float = { kotlin.random.Random.nextFloat() }
): AudioFile? {
    if (queue.isEmpty()) return null
    val available = queue.filter { it.id != currentId }.ifEmpty { queue }
    val weights = available.map { song ->
        1f / (1f + (playCounts[song.id] ?: 0).coerceAtLeast(0))
    }
    val total = weights.sum()
    if (total <= 0f) return available.random()
    var target = random().coerceIn(0f, 1f) * total
    available.forEachIndexed { index, song ->
        target -= weights[index]
        if (target <= 0f) return song
    }
    return available.last()
}

/**
 * Kuyruktaki bir önceki şarkıyı seçer.
 *
 * Karıştırma açıkken [nextSongInQueue] ile aynı rastgele seçim yapılır;
 * kapalıyken listenin başına gelindiğinde son parçaya dönülür.
 */
fun previousSongInQueue(
    queue: List<AudioFile>,
    currentId: Long?,
    shuffle: Boolean
): AudioFile? {
    if (queue.isEmpty()) return null
    if (shuffle) {
        val available = queue.filter { it.id != currentId }
        return if (available.isNotEmpty()) available.random() else queue.random()
    }
    val index = queue.indexOfFirst { it.id == currentId }
    return if (index > 0) queue[index - 1] else queue.last()
}

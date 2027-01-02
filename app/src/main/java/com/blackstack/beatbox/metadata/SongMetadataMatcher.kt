package com.blackstack.beatbox.metadata

/**
 * Android metadata eşleştiricisi; model, temizlik ve puanlama kuralları `:core`
 * modülündeki [SongMetadataCandidate] ve [SongMetadataCoreMatcher] üzerinden paylaşılır.
 */
object SongMetadataMatcher {
    fun isUnknownArtist(artist: String?): Boolean =
        SongMetadataCoreMatcher.isUnknownArtist(artist)

    fun isMissingAlbum(album: String?, folderName: String? = null): Boolean =
        SongMetadataCoreMatcher.isMissingAlbum(album, folderName)

    fun needsTitleCleanup(rawTitle: String, rawArtist: String? = null): Boolean =
        SongMetadataCoreMatcher.needsTitleCleanup(rawTitle, rawArtist)

    fun normalize(text: String): String =
        SongMetadataCoreMatcher.normalize(text)

    fun score(
        queryTitle: String,
        queryArtist: String?,
        queryDurationMs: Long,
        candidate: SongMetadataCandidate,
    ): Double = SongMetadataCoreMatcher.score(queryTitle, queryArtist, queryDurationMs, candidate)

    fun pickBest(
        queryTitle: String,
        queryArtist: String?,
        queryDurationMs: Long,
        candidates: List<SongMetadataCandidate>,
    ): SongMetadataCandidate? =
        SongMetadataCoreMatcher.pickBest(queryTitle, queryArtist, queryDurationMs, candidates)
}

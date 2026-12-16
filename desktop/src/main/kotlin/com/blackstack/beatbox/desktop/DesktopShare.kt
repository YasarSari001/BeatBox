package com.blackstack.beatbox.desktop

import java.awt.Toolkit
import java.awt.datatransfer.StringSelection

/**
 * Şarkı paylaşımı.
 *
 * Masaüstünde paylaşımın karşılığı, parça bilgisini ve dosya yolunu sistem
 * panosuna kopyalamaktır; kullanıcı bunu istediği yere yapıştırabilir.
 */
object DesktopShare {
    /** Panoya kopyalanacak paylaşım metnini üretir. */
    fun shareText(track: Track): String = buildString {
        append(track.title)
        if (track.artist.isNotBlank()) append(" — ").append(track.artist)
        if (track.album.isNotBlank()) append(" · ").append(track.album)
        append('\n').append(track.file.absolutePath)
    }

    /** Metni sistem panosuna kopyalar; başarılıysa true döner. */
    fun copyToClipboard(text: String): Boolean = runCatching {
        val selection = StringSelection(text)
        Toolkit.getDefaultToolkit().systemClipboard.setContents(selection, selection)
    }.isSuccess
}

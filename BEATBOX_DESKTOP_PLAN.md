# BeatBox Masaüstü Geliştirme Planı

## 1. Mevcut Durum (Masaüstü)
- Ses oynatıcı (Java Sound + MP3/OGG SPI)
- Video oynatıcı (JavaCV/FFmpeg)
- Fotoğraf görüntüleyici (ImageIO)
- Ekolayzer (5 preset), Visualizer (15 bant)
- Tema: DARK/LIGHT/AMOLED/PURE_BLACK + 6 vurgu rengi
- Dil: TR ve EN (core'da 12 dil var)
- NowPlayingPanel açma/kapama butonu eklendi
- `desktop/build.gradle.kts`: EXE paketleme (WiX) tanımlı

## 2. Hedef Mimari
- `:core` modülü: AppLanguage, EQPreset, Strings, FilenameMetadata, ExtraTranslations (zaten var)
- `:desktop`: Compose Multiplatform UI, Java Sound (ses), JavaCV (video)
- Ortak playback state: Main.kt'te `current`, `isPlaying`, `position`, `volume`, `eqPreset`

## 3. Feature Roadmap (3 Aşama)

### Aşama 1 — Temel Eksikler (bu ay)
- [x] Klavye kısayolları: Space, Medya Oynat/Duraklat, İleri (→), Geri (←) — 2026-11-23
- [x] Karıştır (shuffle) / Tekrar (repeat) modları — 2026-11-23
- [x] Oynatma kuyruğu (queue) görünümü — 2026-11-23
- [x] Pencere boyutu hatırlama (son boyutu kaydet, açışta uygula) — 2026-11-23
- [x] Sistem tepsi (tray): kapatınca arka plana indirme — 2026-11-23

### Aşama 2 — Ses Kalitesi ve Kütüphane (1-2 ay)
- [x] Gapless oynatma (parçalar arası sessiz yok) — 2026-11-23
- [x] Crossfade (parça geçişi) — 2026-11-23
- [x] ReplayGain / ses normalizasyonu — 2026-11-23
- [x] Etiket (tag) düzenleme: başlık, sanatçı, albüm, tür, yıl, parça no — 2026-11-23
- [x] Albüm sanatı görünümü (kütüphane kare ızgarası) — 2026-11-23

### Aşama 3 — Telefon (APK) ile Tam Uyum (2-3 ay)
- [x] Mini player (çalma sırasında küçük çubuk) — 2026-11-23
- [x] Sistem bildirimi / kilit ekranı kontrolü — 2026-12-14 (Windows toast; kilit ekranında görünür)
- [x] Şarkı sözleri (lyrics) paneli — 2026-11-23
- [x] Çıkış cihazı seçimi — 2026-12-14 (AudioDevices + mixer seçimi + ayarlarda kalıcılık)
- [x] Tema AUTO modu (sistem dinamik rengi takibi) — 2026-12-14 (DesktopDynamicColor, kayıt defteri okuma)
- [x] 12 dili + sistem dilini otomatik seçme — 2026-12-14 (kaydedilmemişse sistem locale)

## 4. Referans Projeler
- jaatayushh/ayushmuzic — Compose Multiplatform, libmpv, sistem tepsi, MSI paketleme
- wesley666/LynMusic — cross-platform (Win/Lin/Mac/Android/iOS)
- SkyD666/UPlayer — basit Compose Desktop masaüstü örnek
- k-tigre/music-player — Media3/ExoPlayer + Compose Desktop, play queue
- clementine-player — gapless, ReplayGain, smart playlist, tag editor

## 5. Cevaplar (alındı)
1. Hedef işletim sistemi: **yalnızca Windows**.
2. Öncelikli özellikler: **şarkı sözleri (APK'daki gibi), sistem tepsisi, etiket (ID3) düzenleme**.
3. Sistem tepsisi ve kapatınca arka planda kalma: **isteniyor**.
4. Etiket düzenleme: **yazılabilir** (salt okunur değil).
5. Şarkı sözleri: **APK'daki gibi** — önce yerel `.lrc`, sonra çevrimiçi servisler.

Öncelik sırası: 1) lyrics, 2) tray + arka plan, 3) etiket düzenleme,
4) kuyruk / shuffle / repeat / kısayollar, 5) gapless / crossfade / mini player.

## 6. Uygulama Günlüğü

### 2026-11-23 — Şarkı sözleri (Aşama 3'ten öne alındı) ✅
- `desktop/.../desktop/lyrics/LyricsModels.kt`: veri modelleri, `LyricsState`,
  dosya tabanlı önbellek (`~/.beatbox/lyrics_cache`, Room yerine).
- `LyricsProvider.kt`: yerel `.lrc` → disk önbelleği → LRCLIB → Lyrics.ovh sırası.
  Ağ için JDK `HttpClient` kullanılır; ek bağımlılık yok. Bağımlılıksız JSON
  dize okuyucu (regex geri izlemesi yerine elle tarama).
- `LRCParser.kt`: `[mm:ss.xx]`, `[hh:mm:ss.xxx]`, çoklu zaman damgası,
  `[offset:]`, gelişmiş `<mm:ss.xx>` kelime zamanları, künye satırı atlama.
- `LyricsPage.kt`: otomatik kayan satırlar, geçerli satır + kelime vurgusu,
  satıra tıklayınca o ana atlama, ±0,5 sn gecikme, kaynak rozeti, yenileme,
  düz metin (senkronize olmayan) görünümü.
- `Main.kt`: `Page.LYRICS` ve sol menüde "Sözler" sekmesi.
- `DesktopStrings.kt`: 8 yeni anahtar × 12 dil.
- `LRCParserTest.kt`: 9 birim testi (Gradle `:desktop:test` yeşil).
- Metrolist kaynaklı dosyalara GPL-3.0 uyarlama başlıkları eklendi.
- Canlı LRCLIB denemesi: "Daft Punk – Get Lucky" → 112 satır senkronize söz.

### 2026-11-23 — Sistem tepsisi ✅
- `DesktopTray.kt`: `ApplicationScope.BeatBoxTray` — 32×32 kodla çizilen nota
  simgesi (ek görsel dosyası yok), araç ipucu ve menü: göster, çal/duraklat,
  önceki, sonraki, çıkış.
- `TrayController`: tepsi menüsü ile pencere durumu arasında köprü; dil ve
  çalma durumu anlık yansıtılır.
- Kapat düğmesi artık varsayılan olarak pencereyi gizler (müzik devam eder).
- `SettingsPage`: "Kapatınca sistem tepsisinde kal" anahtarı; tercih
  `close_to_tray` olarak saklanır.
- 4 yeni metin anahtarı × 12 dil.
- `:desktop:compileKotlin` ve `:desktop:test` yeşil; uygulama 30 sn çalıştırılıp
  çökmediği doğrulandı.

### 2026-11-23 — Etiket (ID3) düzenleme ✅
- `net.jthink:jaudiotagger:3.0.1` bağımlılığı (LGPL-2.1, GPL-3.0 ile uyumlu).
- `TagEditor.kt`: MP3/FLAC/OGG/M4A/WAV/AIFF etiket okuma-yazma; boş alan silme.
- `TagEditorDialog.kt`: düzenleme penceresi (6 alan), kaydetme/iptal ve hata
  gösterimi; 7 yeni metin anahtarı × 12 dil.
- `Library.kt`: tarama artık gömülü etiketi dosya adına tercih eder;
  `Track.album` eklendi ve lyrics isteğinde albüm kullanılıyor.
- `Main.kt`: kütüphane satırında düzenleme düğmesi; kaydedince liste ve
  oynatılan parça anında güncellenir.
- `TagEditorTest.kt`: üretilen sessiz WAV üzerinde yaz/oku ve alan silme
  testleri yeşil (Türkçe karakterler dahil).

### 2026-11-23 — Aşama 1 tamamlandı: kuyruk, karıştırma, kısayollar ✅
- `QueuePage.kt`: kuyruk sayfası; sıralı liste, çal/kaldır/temizle, boş durum.
  Kütüphane satırındaki kuyruk düğmesiyle parça eklenir; kuyruk boşken normal
  kitaplık sırası kullanılır.
- Shuffle ve tekrar (kapalı/tümü/tek) oynatıcı panelinde düğmelerle
  yönetilir, `shuffle` / `repeat_mode` tercihlerinde saklanır.
- `pickTrack()` saf yardımcı fonksiyonu otomatik geçişte ve kullanıcı
  komutlarında aynı kuralları uygular (repeat-one, shuffle, sona gelince dönme).
- Klavye: Space (çal/duraklat), ←/→ (önceki/sonraki), medya tuşları
  (Play/Pause, Media Next/Previous). Metin alanı odaktayken düz tuşlar
  devre dışı; Ctrl ile birleşimler asla engellenmez.
- Pencere boyutu kapatma/çıkışta kaydedilir (`window_width`/`window_height`).
- 12 yeni metin anahtarı × 12 dil. `:desktop:test` yeşil; uygulama 25 sn
  çalıştırılıp çalışır durumda kaldı (çökme/istisna yok).

### 2026-11-23 — Mini player ✅
- `MiniPlayer.kt`: tam panel gizlendiğinde çıkan 68 dp'lik çubuk; parça
  bilgisi, çal/duraklat, sonraki, ilerleme çizgisi ve tam paneli açma düğmesi.
- `now_playing_visible` tercihi artık açılışta okunuyor ve her değişimde
  yazılıyor (önce içeride her zaman `true` ile başlıyordu).
- 1 metin anahtarı × 12 dil; `:desktop:compileKotlin` ve `:desktop:test` yeşil.

### 2026-11-23 — Aşama 2: ses kalitesi ve albüm ızgarası ✅
- `AudioEngine`: tek `SourceDataLine` üzerinde çalışan crossfade/gapless motoru.
  Sıradaki parça motorla önceden paylaşılır (`prepareNext`); bitişten önce
  ikinci PCM akışı açılır, eşit güç (cos/sin) yasasıyla karıştırılır ve
  `onTrackChange` ile UI'ya haber verilir. Crossfade 0 ise line kapatılmadan
  akış değiştirilir (gapless).
- `ReplayGain`: `TagEditor.replayGainDb()` TXXX/vorbis etiketlerini okur,
  dB → çarpan dönüşümü 0,25×–4× aralığında sınırlandırılır ve PCM'ye uygulanır.
- `SettingsPage`: geçiş süresi (0/2/4/6 sn, 0 = boşluksuz) ve ReplayGain
  anahtarı; tercihler `crossfade_seconds` / `replay_gain`.
- `AlbumArt.kt` + `AlbumsPage.kt`: gömülü JPEG/PNG kapaklarını önbelleğe alıp
  kare ızgarada gösterir; albüme tıklayınca kütüphane o albüme filtrelenir.
- 8 metin anahtarı × 12 dil. `:desktop:test` yeşil; 1,1 sn'lik iki üretilmiş
  WAV ile yapılan geçiş denemesinde ikinci parçaya sorunsuz geçildiği
  doğrulandı (deneme dosyası kalıcı testlere alınmadı).

### 2026-12-14 — Aşama 3 tamamlandı ✅
- Sistem bildirimi (Windows toast): `DesktopNotifications.kt`, `onTrackChange`'ta tetiklenir;
  kilit ekranında da görünür (Windows bildirim ayarına bağlı). 1 metin anahtarı yok (sabit metin).
- Çıkış cihazı seçimi: `AudioDevices.kt` (Mixer.Info listeleme, `resolve()`, `deviceId()`);
  `AudioEngine.outputDeviceId` ile seçili cihaz üzerinden çalan; `SettingsPage` dropdown;
  tercih `output_device` olarak kalıcı; değişiklikte mevcut parça yeniden açılır.
- Tema AUTO modu: `DesktopThemeMode.AUTO`; `DesktopDynamicColor.kt` kayıt defterinden
  `AppsUseLightTheme` ve `ColorizationColor` okur; sistem koyu/açık ve Windows vurgu rengini
  yansıtır; `DesktopColorScheme` + `DesktopBackgroundGradient` AUTO branch'i.
- 12 dili + sistem dilini otomatik seçme: `Main.kt`'te kaydedilmemiş dil
  `java.util.Locale.getDefault().language` ile eşleştirilir, eşleşme yoksa TR.
- `:desktop:compileKotlin` ve `:desktop:test` yeşil.

### 2026-12-14 — Albüm kapağından tema rengi ✅
- `DesktopColorExtractor.kt`: BufferedImage'den baskın renk çıkarma (kutuplama yöntemi), `themeFromDominant()` ve `themeFromBytes()` yardımcıları.
- `AlbumArt.coverColors()`: gömülü kapaktan primary + onPrimary rengi çifti çıkarır.
- `DesktopThemeMode.ALBUM_ART`: tema modu; `DesktopTheme.accentOverride` alanıyla dinamik renk geçişi.
- `DesktopColorScheme` + `DesktopBackgroundGradient`: ALBUM_ART branch'i.
- `Main.kt`: `albumArtAccent` state'i; parça değiştiğinde kapak renginden `accentOverride` güncellenir; `effectiveTheme` ile `MaterialTheme` ve `BeatBoxDesktop` beslenir.
- 1 metin anahtarı × 12 dil (`theme_album_art`).
- `:desktop:compileKotlin` ve `:desktop:test` yeşil.

### 2026-12-14 — Özel vurgu rengi (HEX) ✅
- `DesktopTheme.customAccent`: kullanıcının tanımladığı özel HEX renk; `accent` getter'ında `customAccent` > `accentOverride` > `AccentPalette[accentIndex]` sırasıyla öncelik.
- `Color.toArgbInt()` / `Int.toDesktopColor()`: prefs kalıcılığı için ARGB dönüşüm yardımcıları.
- `Main.kt`: `loadTheme`/`saveTheme` `custom_accent` olarak kalıcı; `onThemeChange` sıfırlama mantığı.
- `SettingsPage`: "Özel renk (HEX)" satırı — 6 karakterli HEX girişi, `#` opsiyonel, `#RRGGBB` formatı.
- 3 metin anahtarı × 12 dil (`accent_custom`, `accent_custom_desc`, `accent_hex`).
- `:desktop:compileKotlin` ve `:desktop:test` yeşil.

### 2026-12-14 — 8 palet stili ✅
- `AccentPalette`: Violet (0xFF8B5CF6) ve Emerald (0xFF10B981) eklendi; toplam 8 hazır vurgu rengi.

### 2026-12-14 — Arayüz iyileştirmeleri: cam görünüm ✅
- `Main.kt`: `glassEnabled` tercihi (`glass_enabled` prefs), `onGlassEnabledChanged` local function.
- `SettingsPage`: `glassEnabled` / `onGlassEnabledChange` parametreleri + "Cam görünüm" toggle satırı.
- `DesktopStrings.kt`: `glass_enabled`, `glass_enabled_desc` × 12 dil.
- `:desktop:compileKotlin` ve `:desktop:test` yeşil.

### 2026-12-16 — Dinleme geçmişi ✅
- `ListeningHistory.kt`: `TrackPlay` modeli + `ListeningHistory` JSON dosya deposu (`~/.beatbox/listening_history.json`, son 1000 kayıt), `all/recent/top/record/clear`.
- `Main.kt`: `onTrackChange` parça başlarken, `onCompleted` doğal bitişte (`completed=true`) kayıt yazar.
- `HistoryPage.kt`: son dinlenenler listesi (kapak, çalma sayısı, son dinlenme zamanı, oynat, temizle).
- `Main.kt`: `Page.HISTORY`, gezinme çubuğu öğesi ve sayfa başlığı; `DesktopStrings.kt`: `history`, `history_recent`, `history_empty`, `history_clear`, `history_play_count` × 12 dil.
- `:desktop:compileKotlin` ve `:desktop:test` yeşil.

### 2026-12-16 — Hareket bulanıklılığı ve geçiş titreşimi ✅
- `DesktopMotion.kt`: `DesktopMotionBlurLevel` (Az 2dp / Orta 4dp / Yüksek 7dp), `DesktopHapticLevel` (Hafif / Güçlü).
- `Main.kt`: tercih state'leri (`motion_blur_enabled`, `motion_blur_level`, `haptic_enabled`, `haptic_level`), `LaunchedEffect(page)` ile sayfa geçişinde `Modifier.blur` ve yatay sarsıntı (`Animatable`).
- `SettingsPage`: bulanıklık açma/kapama + düzey çipleri, titreşim açma/kapama + güç çipleri.
- `DesktopStrings.kt`: 12 yeni anahtar × 12 dil.
- `:desktop:compileKotlin` ve `:desktop:test` yeşil.

### 2026-12-16 — "En kısa süre" filtresi ✅
- `Library.kt`: `filterTracks()` (tür, albüm, en kısa süre, arama) — yalnızca süresi bilinen ses dosyalarına uygulanır.
- `Main.kt`: `minDurationSeconds` tercihi (`min_duration_seconds` prefs), görünür liste ve SettingsPage'e bağlandı.
- `SettingsPage`: kitaplık grubunda Kapalı / 30 sn / 1 dk / 2 dk / 5 dk çipleri.
- `LibraryFilterTest`: 3 test (süre süzme, kapalıyken tümü, tür+albüm+arama birleşimi).
- `DesktopStrings.kt`: `min_duration`, `min_duration_desc`, `min_duration_off`, `min_duration_value`, `sec_short` × 12 dil.
- `:desktop:compileKotlin` ve `:desktop:test` yeşil.

### 2026-12-16 — İnternetten albüm kapağı indirme ✅
- `DesktopCoverFetcher.kt`: iTunes Search API'de başlık + sanatçı arar, `artworkUrl100` → 600×600, görüntüyü doğrular, `~/.beatbox/covers/<sha1>.jpg` önbelleğine yazar; başarısız denemeler oturum boyunca yeniden denenmez.
- `AlbumArt.kt`: gömülü kapak yoksa (ayar açıksa) indirilen kapak kullanılır; `coverColors()` da indirilen kapağı kullanır; `downloadEnabled` bayrağı.
- `Main.kt` + `SettingsPage`: `download_covers` anahtarı (varsayılan açık) ve kitaplık grubunda satırı.
- `DesktopCoverFetcherTest`: URL ayrıştırma, kapak yokluğu, önbellek anahtarı normalizasyonu.
- `DesktopStrings.kt`: `download_covers`, `download_covers_desc` × 12 dil.
- `:desktop:compileKotlin` ve `:desktop:test` yeşil.

### 2026-12-16 — Oynatma hızı (0.5× … 2×) ✅
- `AudioEngine.kt`: `speed` (`setSpeed` 0.5–2.0 aralığına kısıtlar), `PcmResampler` (doğrusal ara değerleme, tampon sınırları arasında durum taşıma); EQ/kazanç sonrası yeniden örnekleme, crossfade'de iki akış da aynı hızla örneklenir; `framesPlayed` kaynak kare bazında kalır (konum/süre doğru).
- `Main.kt`: `playback_speed` tercihi, `LaunchedEffect` ile `engine.setSpeed`; SettingsPage'te 0.5× / 0.75× / 1× / 1.25× / 1.5× / 2× çipleri.
- `PcmResamplerTest`: 1×, 2×, 0.5×, tamponlar arası durum, stereo kanal sırası.
- `DesktopStrings.kt`: `playback_speed`, `playback_speed_desc` × 12 dil.
- `:desktop:compileKotlin` ve `:desktop:test` yeşil (28 test).

### 2026-12-16 — Şarkı paylaşımı ✅
- `DesktopShare.kt`: `shareText()` ("Başlık — Sanatçı · Albüm" + dosya yolu), `copyToClipboard()` (AWT pano).
- `DesktopNotifications.kt`: genel `showNotification(title, message)`; `showTrackNotification` bunu kullanır.
- `NowPlayingPanel`: paylaş düğmesi (`Icons.Rounded.Share`), kopyalayınca bildirim.
- `DesktopStrings.kt`: `share_song`, `share_copied` × 12 dil.
- `DesktopShareTest`: metin biçimi ve boş alan davranışı.
- `:desktop:compileKotlin` ve `:desktop:test` yeşil.

### 2026-12-16 — Söz kartı paylaşımı ve söz kartı videosu ✅
- `ShareCard.kt`: Java2D kart çizicisi (`renderShareCard`, 1080 genişlik ölçeği); 5 şablon (Aurora/Gece/Kağıt/Kapak/Spotify), 4 yazı tipi, 4:5 gönderi ve 9:16 hikâye, vurgu rengi, sol/orta hiza, kapak, arka plan fotoğrafı, ilerleme çubuğu, kelime kelime söz animasyonu; `cardVideoFrameSpec`/`cardVideoFrameCount` (24 fps zaman çizelgesi, senkronsuz sözlerde sabit).
- `ShareCardIO`: `~/Pictures/BeatBox` PNG kaydetme, panoya görüntü kopyalama, Gezginde gösterme, yerel dosya seçici ile fotoğraf yükleme, 30 günden eski dosyaları temizleme.
- `DesktopCardVideo.kt`: FFmpeg ile sesli MP4 (3/6/10/15 sn, 720×1280 / 1080×1920, hikâye biçimi); şarkının sesi `startMs` konumundan eklenir, açılışta en uzun söz seçiliyse oradan başlama (akıllı kırpma); H.264+AAC → MPEG-4+AAC → sessiz yedekler.
- `ShareCardDialog.kt`: önizleme + şablon/yazı tipi/biçim/vurgu/hiza/fotoğraf/söz seçimi (en fazla 4 söz) + panoya kopyala / PNG kaydet + video süre/kalite/akıllı kırpma + ilerleme ve sonuç bildirimi.
- `AlbumArt.kt`: `coverImage(track)` (gömülü ya da indirilmiş kapak).
- `LyricsPage.kt`: söz sayfası başlığında paylaş düğmesi ve dialog bağlantısı.
- `DesktopStrings.kt`: `share_card_*` / `card_*` anahtarları × 12 dil.
- `ShareCardTest` (15 test: şablon zeminleri, ilerleme çubuğu, kapak/fotoğraf, zaman çizelgesi, söz süzme, PNG kaydetme, eski dosya temizliği), `DesktopCardVideoTest` (WAV ve MP3 kaynaklı gerçek MP4 üretimi ve `FFmpegFrameGrabber` ile video+ses doğrulaması).
- `:desktop:compileKotlin` ve `:desktop:test` yeşil (47 test).

## 7. Gelecek / Backlog (kullanıcıdan gelen geniş özellik listesi)
Aşağıdaki özellikler masaüstü için değerlendirilecek; sıralama henüz yapılmadı:

**Tema ve görünüm**
- [x] Material You renk modeli, albüm kapağından ana renk çıkarımı — 2026-12-14 (DesktopColorExtractor, ALBUM_ART tema modu)
- [x] 6 hazır vurgu rengi + HEX ile özel renk — 2026-12-14 (customAccent + SettingsPage HEX girişi + kalıcılık)
- [x] 8 palet stili (2 yeni renk eklenerek 6'dan 8'e çıkarma) — 2026-12-14 (Violet, Emerald)
- [x] Arayüz iyileştirmeleri anahtarı (cam görünüm) — 2026-12-14 (glassEnabled tercihi + SettingsPage toggle + kalıcılık)
- [x] Hareket bulanıklılığı (Az/Orta/Yüksek), geçiş titreşimi (Hafif/Güçlü) — 2026-12-16 (DesktopMotion: sayfa geçişi bulanıklığı ve sarsıntı, SettingsPage seçicileri + kalıcılık)

**Kitaplık ve tarama**
- [x] En kısa süre filtresi — 2026-12-16 (Kapalı/30 sn/1/2/5 dk; `filterTracks` + SettingsPage kitaplık grubu + kalıcılık; alt klasörler taranıyor, gizli dosyalar atlanıyor)
- [x] İnternetten albüm kapağı indirme (kapak yoksa) — 2026-12-16 (iTunes arama + `~/.beatbox/covers` önbelleği, `AlbumArt` otomatik geri dönüş, ayar anahtarı)

**Oynatıcı**
- [x] Oynatma hızı (0.5× … 2×) — 2026-12-16 (`AudioEngine.speed` + `PcmResampler`, SettingsPage hız çipleri + kalıcılık)
- [x] Şarkı paylaşımı — 2026-12-16 (`DesktopShare`: parça bilgisi + yol panoya, oynatıcıda paylaş düğmesi, bildirim)
- [x] Söz kartı paylaşımı ve söz kartı videosu — 2026-12-16 (`ShareCard`: 5 şablon, 4 yazı tipi, 4:5/9:16, vurgu rengi, hiza, kapak/arka plan fotoğrafı, söz seçimi, PNG kaydet/panoya kopyala; `DesktopCardVideo`: sesli 3–15 sn MP4; söz sayfasında paylaş düğmesi)
- Ses odağı, kulaklık çıkarma davranışı, sarsınca karıştır, ekranı açık tut, performans modu

**Çalma listeleri**
- Akıllı favoriler, sanatçı listeleri (tek dokunuşlu oluşturma)
- Liste oluşturma/düzenleme/silme, şarkı ekleme, kapak kolajı

**Kişiselleştirme ve diğer**
- [x] Dinleme geçmişi — 2026-12-16 (ListeningHistory JSON deposu, otomatik kayıt, HistoryPage)
- [ ] BeatBox Wrapped (yıl içi dinleme özeti), önbellek temizleme
- ListenBrainz scrobble (token, bağlantı testi)
- Profil (ad, avatar, misafir girişi)
- Şarkı bilgilerini otomatik tamamlama (Deezer, iTunes: sanatçı, albüm, kapak)
- İlk açılış tanıtımı
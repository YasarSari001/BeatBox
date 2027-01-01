# Media3 (`ExoPlayer` + `MediaSessionService`) Geçiş Planı

Bu belge, BeatBox Android oynatıcısındaki eski `MediaPlayer` + `MediaSessionCompat`
altyapısını kademeli ve güvenli biçimde Jetpack Media3'e taşımak için hazırlanmıştır.

## Neden hemen tek seferde geçilmedi?
- Projede `media3` bağımlılığı henüz tanımlı değil ve Gradle önbelleğinde bulunmuyor.
- Mevcut `MediaPlaybackService`, `MainActivity`, `BeatBoxApp`, `FullScreenPlayer` ve
  widget arasında **~90 doğrudan bağlantı noktası** var.
- Gerçek cihaz/emülatör olmadan Bluetooth düğmeleri, ses odağı, `Visualizer` oturum
  kimliği ve `Equalizer` / `LoudnessEnhancer` / `BassBoost` etkilerini doğrulamak
  yüksek regresyon riski taşır.

## Bu sürümde yapılan ön hazırlık
- **Soğuk başlatmada widget devamı:** `MediaPlaybackService.onStartCommand`,
  `currentAudio == null` iken `ACTION_PLAY` / `ACTION_TOGGLE` / `ACTION_NEXT` /
  `ACTION_PREV` geldiğinde `LibraryCache`'ten son şarkıyı (`resume_id` ve
  `resume_position`) okuyup doğrudan çalabilir.
- **Özel EQ ve ReplayGain çekirdeği:** Hesaplama mantığı `:core` modülüne taşındı;
  Media3 geçişinde yalnızca `AudioProcessor` veya `audioSessionId` bağlantısı gerekir.

## Kademeli geçiş adımları
1. `gradle/libs.versions.toml` içine ekle:
   - `androidx.media3:media3-exoplayer`
   - `androidx.media3:media3-session`
   - `androidx.media3:media3-ui` (opsiyonel)
2. `MediaPlaybackService` yerine `MediaSessionService` + `ExoPlayer` tabanlı yeni bir
   servis oluştur; `AndroidManifest.xml`'e `androidx.media3.session.MediaSessionService`
   intent filter'ı ekle.
3. Ses efektleri (`Equalizer`, `BassBoost`, `LoudnessEnhancer`, `Visualizer`):
   `Player.Listener.onAudioSessionIdChanged` üzerinden bağla (`audioSessionId`).
4. Crossfade ve ReplayGain: `ExoPlayer` ses seviyesi ve `AudioProcessor` (veya iki
   oynatıcılı fade) ile yeniden bağla.
5. `BeatBoxWidgetProvider` ve `MainActivity`: `MediaController.Builder` ile
   `SessionToken` üzerinden bağlan; `bindService` / `MusicBinder` bağımlılığını kaldır.
6. Cihaz testi matrisi (zorunlu): kilit ekranı, kulaklık tek/çift/üç basış,
   Bluetooth araç kiti, ses odağı kaybı, uyku zamanlayıcısı (süreli + şarkı sonu),
   A–B döngüsü, özel EQ, ReplayGain ve Android 8–16 ön plan servis davranışı.

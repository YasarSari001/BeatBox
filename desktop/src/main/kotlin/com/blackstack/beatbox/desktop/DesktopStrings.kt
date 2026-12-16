package com.blackstack.beatbox.desktop

import com.blackstack.beatbox.Strings

/*
 * Masaüstüne özgü metinler.
 *
 * Ortak metin tablosu :core içindeki Strings'ten gelir; burada yalnızca
 * masaüstünde olup Android'de karşılığı olmayan anahtarlar tanımlanır.
 * Tüm anahtarlar 12 dilde (TR, EN, ES, FR, DE, IT, PT, RU, JA, ZH, AR, KO)
 * çevrilidir. Bilinmeyen anahtar, Strings'in kendi geri dönüşüne bırakılır.
 */
private val desktopStrings: Map<String, Map<String, String>> = mapOf(
    "volume" to mapOf(
        "tr" to "Ses seviyesi", "en" to "Volume",
        "es" to "Volumen", "fr" to "Volume",
        "de" to "Lautstärke", "it" to "Volume",
        "pt" to "Volume", "ru" to "Громкость",
        "ja" to "音量", "zh" to "音量",
        "ar" to "مستوى الصوت", "ko" to "볼륨"
    ),
    "start_listening" to mapOf(
        "tr" to "Dinlemeye başla", "en" to "Start listening",
        "es" to "Empezar a escuchar", "fr" to "Commencer à écouter",
        "de" to "Jetzt hören", "it" to "Inizia ad ascoltare",
        "pt" to "Começar a ouvir", "ru" to "Начать слушать",
        "ja" to "聴き始める", "zh" to "开始聆听",
        "ar" to "ابدأ الاستماع", "ko" to "듣기 시작"
    ),
    "now_playing" to mapOf(
        "tr" to "Şimdi çalıyor", "en" to "Now playing",
        "es" to "Reproduciendo ahora", "fr" to "En cours de lecture",
        "de" to "Wird gerade gespielt", "it" to "In riproduzione",
        "pt" to "Tocando agora", "ru" to "Сейчас играет",
        "ja" to "再生中", "zh" to "正在播放",
        "ar" to "جارٍ التشغيل الآن", "ko" to "현재 재생 중"
    ),
    "nothing_playing" to mapOf(
        "tr" to "Bir parça seçip çalmaya başla", "en" to "Pick a track to start",
        "es" to "Selecciona una pista para empezar", "fr" to "Sélectionnez un titre pour commencer",
        "de" to "Wählen Sie einen Titel zum Starten aus", "it" to "Scegli un brano per iniziare",
        "pt" to "Escolha uma faixa para começar", "ru" to "Выберите трек, чтобы начать",
        "ja" to "トラックを選択して再生を開始", "zh" to "选择一首曲目开始播放",
        "ar" to "اختر مقطعًا للبدء في التشغيل", "ko" to "트랙을 선택하여 재생 시작"
    ),
    "theme_mode" to mapOf(
        "tr" to "Tema modu", "en" to "Theme mode",
        "es" to "Modo de tema", "fr" to "Mode thème",
        "de" to "Themenmodus", "it" to "Modalità tema",
        "pt" to "Modo de tema", "ru" to "Режим темы",
        "ja" to "テーマモード", "zh" to "主题模式",
        "ar" to "وضع المظهر", "ko" to "테마 모드"
    ),
    "theme_dark" to mapOf(
        "tr" to "Koyu", "en" to "Dark",
        "es" to "Oscuro", "fr" to "Sombre",
        "de" to "Dunkel", "it" to "Scuro",
        "pt" to "Escuro", "ru" to "Темная",
        "ja" to "ダーク", "zh" to "深色",
        "ar" to "داكن", "ko" to "다크"
    ),
    "theme_light" to mapOf(
        "tr" to "Açık", "en" to "Light",
        "es" to "Claro", "fr" to "Clair",
        "de" to "Hell", "it" to "Chiaro",
        "pt" to "Claro", "ru" to "Светлая",
        "ja" to "ライト", "zh" to "浅色",
        "ar" to "فاتح", "ko" to "라이트"
    ),
    "theme_amoled" to mapOf(
        "tr" to "AMOLED", "en" to "AMOLED",
        "es" to "AMOLED", "fr" to "AMOLED",
        "de" to "AMOLED", "it" to "AMOLED",
        "pt" to "AMOLED", "ru" to "AMOLED",
        "ja" to "AMOLED", "zh" to "AMOLED",
        "ar" to "AMOLED", "ko" to "AMOLED"
    ),
    "theme_auto" to mapOf(
        "tr" to "Otomatik (sistem)", "en" to "Automatic (system)",
        "es" to "Automático (sistema)", "fr" to "Automatique (système)",
        "de" to "Automatisch (System)", "it" to "Automatico (sistema)",
        "pt" to "Automático (sistema)", "ru" to "Автоматически (система)",
        "ja" to "自動 (システム)", "zh" to "自动 (系统)",
        "ar" to "تلقائي (النظام)", "ko" to "자동 (시스템)"
    ),
    "theme_album_art" to mapOf(
        "tr" to "Albüm kapağından renk", "en" to "From album art",
        "es" to "Desde la portada del álbum", "fr" to "Depuis la pochette de l'album",
        "de" to "Vom Albumcover", "it" to "Dalla copertina dell'album",
        "pt" to "Da capa do álbum", "ru" to "Из обложки альбома",
        "ja" to "アルバムアートから", "zh" to "从专辑封面",
        "ar" to "من غلاف الألبوم", "ko" to "앨범 아트에서"
    ),
    "accent_custom" to mapOf(
        "tr" to "Özel renk (HEX)", "en" to "Custom color (HEX)",
        "es" to "Color personalizado (HEX)", "fr" to "Couleur personnalisée (HEX)",
        "de" to "Benutzerdefinierte Farbe (HEX)", "it" to "Colore personalizzato (HEX)",
        "pt" to "Cor personalizada (HEX)", "ru" to "Пользовательский цвет (HEX)",
        "ja" to "カスタムカラー (HEX)", "zh" to "自定义颜色 (HEX)",
        "ar" to "لون مخصص (HEX)", "ko" to "사용자 지정 색상 (HEX)"
    ),
    "accent_custom_desc" to mapOf(
        "tr" to "HEX kodu ile özel vurgu rengi tanımlayın.", "en" to "Define a custom accent color with a HEX code.",
        "es" to "Defina un color de acento personalizado con un código HEX.", "fr" to "Définissez une couleur d'accent personnalisée avec un code HEX.",
        "de" to "Definieren Sie eine benutzerdefinierte Akzentfarbe mit einem HEX-Code.", "it" to "Definisci un colore di accento personalizzato con un codice HEX.",
        "pt" to "Defina uma cor de destaque personalizada com um código HEX.", "ru" to "Определите пользовательский цвет акцента с помощью кода HEX.",
        "ja" to "HEXコードでカスタムアクセントカラーを定義します。", "zh" to "使用 HEX 代码定义自定义强调色。",
        "ar" to "حدد لون تمييز مخصص باستخدام رمز HEX.", "ko" to "HEX 코드로 사용자 지정 강조 색상을 정의하세요."
    ),
    "accent_hex" to mapOf(
        "tr" to "HEX kodu", "en" to "HEX code",
        "es" to "Código HEX", "fr" to "Code HEX",
        "de" to "HEX-Code", "it" to "Codice HEX",
        "pt" to "Código HEX", "ru" to "Код HEX",
        "ja" to "HEXコード", "zh" to "HEX代码",
        "ar" to "رمز HEX", "ko" to "HEX 코드"
    ),
    "glass_enabled" to mapOf(
        "tr" to "Cam görünüm", "en" to "Glass effect",
        "es" to "Efecto vidrio", "fr" to "Effet verre",
        "de" to "Glas-Effekt", "it" to "Effetto vetro",
        "pt" to "Efeito vidro", "ru" to "Эффект стекла",
        "ja" to "ガラス効果", "zh" to "玻璃效果",
        "ar" to "تأثير الزجاج", "ko" to "유리 효과"
    ),
    "glass_enabled_desc" to mapOf(
        "tr" to "Arayüzde cam camuru gibi şeffaf yüzeyler kullanır.", "en" to "Uses translucent glass-like surfaces in the UI.",
        "es" to "Utiliza superficies translúcidas estilo vidrio en la interfaz.", "fr" to "Utilise des surfaces translucides de type verre dans l'interface.",
        "de" to "Verwendet transluzente glasähnliche Oberflächen in der Benutzeroberfläche.", "it" to "Utilizza superfici traslucide tipo vetro nell'interfaccia.",
        "pt" to "Usa superfícies translúcidas estilo vidro na interface.", "ru" to "Использует полупрозрачные стеклянные поверхности в интерфейсе.",
        "ja" to "UIに半透明のガラスのような表面を使用します。", "zh" to "UI中使用半透明玻璃样表面。",
        "ar" to "يستخدم أسطحًا شبيهة بالزجاج شبه شفافة في واجهة المستخدم.", "ko" to "UI에 반투명 유리 같은 표면을 사용합니다."
    ),
    "accent_color" to mapOf(
        "tr" to "Vurgu rengi", "en" to "Accent color",
        "es" to "Color de acento", "fr" to "Couleur d'accentuation",
        "de" to "Akzentfarbe", "it" to "Colore di accento",
        "pt" to "Cor de destaque", "ru" to "Цвет акцента",
        "ja" to "アクセントカラー", "zh" to "强调色",
        "ar" to "لون التمييز", "ko" to "강조 색상"
    ),
    "visualizer" to mapOf(
        "tr" to "Görselleştirici", "en" to "Visualizer",
        "es" to "Visualizador", "fr" to "Visualiseur",
        "de" to "Visualizer", "it" to "Visualizzatore",
        "pt" to "Visualizador", "ru" to "Визуализатор",
        "ja" to "ビジュアライザー", "zh" to "可视化器",
        "ar" to "المُصَوِّر", "ko" to "비주얼라이저"
    ),
    "visualizer_desc" to mapOf(
        "tr" to "Çalan müziğin frekans çubuklarını göster", "en" to "Show frequency bars of the playing audio",
        "es" to "Mostrar barras de frecuencia del audio reproduciendo", "fr" to "Afficher les barres de fréquence de l'audio en cours",
        "de" to "Frequenzbalken des abgespielten Audios anzeigen", "it" to "Mostra le barre di frequenza dell'audio in riproduzione",
        "pt" to "Mostrar barras de frequência do áudio em reprodução", "ru" to "Показать полосы частоты воспроизводимого аудио",
        "ja" to "再生中のオーディオの周波数バーを表示", "zh" to "显示正在播放的音频频率条",
        "ar" to "إظهار أشرطة تردد الصوت الجاري تشغيله", "ko" to "재생 중인 오디오의 주파수 막대 표시"
    ),
    "refresh_library" to mapOf(
        "tr" to "Kitaplığı yenile", "en" to "Refresh library",
        "es" to "Actualizar biblioteca", "fr" to "Actualiser la bibliothèque",
        "de" to "Bibliothek aktualisieren", "it" to "Aggiorna libreria",
        "pt" to "Atualizar biblioteca", "ru" to "Обновить библиотеку",
        "ja" to "ライブラリを更新", "zh" to "刷新媒体库",
        "ar" to "تحديث المكتبة", "ko" to "라이브러리 새로고침"
    ),
    "refresh_library_desc" to mapOf(
        "tr" to "Seçili klasörü yeniden tara", "en" to "Rescan the selected folder",
        "es" to "Volver a escanear la carpeta seleccionada", "fr" to "Réanalyser le dossier sélectionné",
        "de" to "Ausgewählten Ordner neu scannen", "it" to "Rianalizza la cartella selezionata",
        "pt" to "Reescanear a pasta selecionada", "ru" to "Повторно отсканировать выбранную папку",
        "ja" to "選択したフォルダを再スキャン", "zh" to "重新扫描所选文件夹",
        "ar" to "إعادة مسح المجلد المحدد", "ko" to "선택한 폴더 다시 스캔"
    ),
    "no_folder" to mapOf(
        "tr" to "Klasör seçilmedi", "en" to "No folder selected",
        "es" to "No se seleccionó carpeta", "fr" to "Aucun dossier sélectionné",
        "de" to "Kein Ordner ausgewählt", "it" to "Nessuna cartella selezionata",
        "pt" to "Nenhuma pasta selecionada", "ru" to "Папка не выбрана",
        "ja" to "フォルダが選択されていません", "zh" to "未选择文件夹",
        "ar" to "لم يتم تحديد مجلد", "ko" to "폴더가 선택되지 않음"
    ),
    "total_duration" to mapOf(
        "tr" to "Toplam süre", "en" to "Total duration",
        "es" to "Duración total", "fr" to "Durée totale",
        "de" to "Gesamtdauer", "it" to "Durata totale",
        "pt" to "Duração total", "ru" to "Общая продолжительность",
        "ja" to "総再生時間", "zh" to "总时长",
        "ar" to "المدة الإجمالية", "ko" to "총 재생 시간"
    ),
    "tracks" to mapOf(
        "tr" to "parça", "en" to "tracks",
        "es" to "pistas", "fr" to "titres",
        "de" to "Titel", "it" to "brani",
        "pt" to "faixas", "ru" to "треков",
        "ja" to "トラック", "zh" to "首曲目",
        "ar" to "مسارات", "ko" to "개 트랙"
    ),
    "recent_tracks" to mapOf(
        "tr" to "Son eklenenler", "en" to "Recently added",
        "es" to "Añadidas recientemente", "fr" to "Ajoutées récemment",
        "de" to "Kürzlich hinzugefügt", "it" to "Aggiunte di recente",
        "pt" to "Adicionadas recentemente", "ru" to "Недавно добавленные",
        "ja" to "最近追加された", "zh" to "最近添加",
        "ar" to "المضافة مؤخرًا", "ko" to "최근 추가됨"
    ),
    "desktop_build" to mapOf(
        "tr" to "Windows sürümü", "en" to "Windows build",
        "es" to "Compilación de Windows", "fr" to "Version Windows",
        "de" to "Windows-Build", "it" to "Build Windows",
        "pt" to "Compilação do Windows", "ru" to "Сборка Windows",
        "ja" to "Windows版", "zh" to "Windows版本",
        "ar" to "إصدار ويندوز", "ko" to "Windows 빌드"
    ),
    "supported_formats" to mapOf(
        "tr" to "Desteklenen biçimler", "en" to "Supported formats",
        "es" to "Formatos soportados", "fr" to "Formats pris en charge",
        "de" to "Unterstützte Formate", "it" to "Formati supportati",
        "pt" to "Formatos suportados", "ru" to "Поддерживаемые форматы",
        "ja" to "サポートされている形式", "zh" to "支持的格式",
        "ar" to "التنسيقات المدعومة", "ko" to "지원되는 형식"
    ),
    "sleep_timer_off" to mapOf(
        "tr" to "Kapalı", "en" to "Off",
        "es" to "Apagado", "fr" to "Désactivé",
        "de" to "Aus", "it" to "Spento",
        "pt" to "Desligado", "ru" to "Выключен",
        "ja" to "オフ", "zh" to "关闭",
        "ar" to "مغالق", "ko" to "끔"
    ),
    "sleep_remaining" to mapOf(
        "tr" to "Kalan süre", "en" to "Remaining",
        "es" to "Restante", "fr" to "Restant",
        "de" to "Verbleibend", "it" to "Rimanente",
        "pt" to "Restante", "ru" to "Осталось",
        "ja" to "残り時間", "zh" to "剩余时间",
        "ar" to "المتبقي", "ko" to "남은 시간"
    ),
    "min_short" to mapOf(
        "tr" to "dk", "en" to "min",
        "es" to "min", "fr" to "min",
        "de" to "Min", "it" to "min",
        "pt" to "min", "ru" to "мин",
        "ja" to "分", "zh" to "分",
        "ar" to "دقيقة", "ko" to "분"
    ),
    "library_hint" to mapOf(
        "tr" to "Müzik klasörünü seç", "en" to "Choose your music folder",
        "es" to "Selecciona tu carpeta de música", "fr" to "Choisissez votre dossier de musique",
        "de" to "Wählen Sie Ihren Musikordner aus", "it" to "Scegli la tua cartella musicale",
        "pt" to "Escolha sua pasta de música", "ru" to "Выберите папку с музыкой",
        "ja" to "ミュージックフォルダを選択", "zh" to "选择你的音乐文件夹",
        "ar" to "اختر مجلد الموسيقى الخاص بك", "ko" to "음악 폴더 선택"
    ),
    "playback_section" to mapOf(
        "tr" to "Çalma", "en" to "Playback",
        "es" to "Reproducción", "fr" to "Lecture",
        "de" to "Wiedergabe", "it" to "Riproduzione",
        "pt" to "Reprodução", "ru" to "Воспроизведение",
        "ja" to "再生", "zh" to "播放",
        "ar" to "التشغيل", "ko" to "재생"
    ),
    "sort_by" to mapOf(
        "tr" to "Sırala", "en" to "Sort",
        "es" to "Ordenar", "fr" to "Trier",
        "de" to "Sortieren", "it" to "Ordina",
        "pt" to "Ordenar", "ru" to "Сортировка",
        "ja" to "並べ替え", "zh" to "排序",
        "ar" to "ترتيب", "ko" to "정렬"
    ),
    "sort_title" to mapOf(
        "tr" to "Ada göre", "en" to "By name",
        "es" to "Por nombre", "fr" to "Par nom",
        "de" to "Nach Name", "it" to "Per nome",
        "pt" to "Por nome", "ru" to "По имени",
        "ja" to "名前順", "zh" to "按名称",
        "ar" to "حسب الاسم", "ko" to "이름순"
    ),
    "all_media" to mapOf(
        "tr" to "Tümü", "en" to "All",
        "es" to "Todos", "fr" to "Tous",
        "de" to "Alle", "it" to "Tutti",
        "pt" to "Todos", "ru" to "Все",
        "ja" to "すべて", "zh" to "全部",
        "ar" to "الكل", "ko" to "전체"
    ),
    "music" to mapOf(
        "tr" to "Müzik", "en" to "Music",
        "es" to "Música", "fr" to "Musique",
        "de" to "Musik", "it" to "Musica",
        "pt" to "Música", "ru" to "Музыка",
        "ja" to "ミュージック", "zh" to "音乐",
        "ar" to "موسيقى", "ko" to "음악"
    ),
    "videos" to mapOf(
        "tr" to "Videolar", "en" to "Videos",
        "es" to "Vídeos", "fr" to "Vidéos",
        "de" to "Videos", "it" to "Video",
        "pt" to "Vídeos", "ru" to "Видео",
        "ja" to "動画", "zh" to "视频",
        "ar" to "مقاطع فيديو", "ko" to "비디오"
    ),
    "photos" to mapOf(
        "tr" to "Fotoğraflar", "en" to "Photos",
        "es" to "Fotos", "fr" to "Photos",
        "de" to "Fotos", "it" to "Foto",
        "pt" to "Fotos", "ru" to "Фото",
        "ja" to "写真", "zh" to "照片",
        "ar" to "صور", "ko" to "사진"
    ),
    "sort_recent" to mapOf(
        "tr" to "Tarihe göre", "en" to "By date",
        "es" to "Por fecha", "fr" to "Par date",
        "de" to "Nach Datum", "it" to "Per data",
        "pt" to "Por data", "ru" to "По дате",
        "ja" to "日付順", "zh" to "按日期",
        "ar" to "حسب التاريخ", "ko" to "날짜순"
    ),
    "lyrics" to mapOf(
        "tr" to "Sözler", "en" to "Lyrics",
        "es" to "Letras", "fr" to "Paroles",
        "de" to "Songtext", "it" to "Testi",
        "pt" to "Letras", "ru" to "Текст песни",
        "ja" to "歌詞", "zh" to "歌词",
        "ar" to "كلمات الأغنية", "ko" to "가사"
    ),
    "lyrics_source" to mapOf(
        "tr" to "Kaynak", "en" to "Source",
        "es" to "Fuente", "fr" to "Source",
        "de" to "Quelle", "it" to "Fonte",
        "pt" to "Fonte", "ru" to "Источник",
        "ja" to "提供元", "zh" to "来源",
        "ar" to "المصدر", "ko" to "출처"
    ),
    "lyrics_refresh" to mapOf(
        "tr" to "Sözleri yenile", "en" to "Refresh lyrics",
        "es" to "Actualizar letras", "fr" to "Actualiser les paroles",
        "de" to "Songtext aktualisieren", "it" to "Aggiorna testi",
        "pt" to "Atualizar letras", "ru" to "Обновить текст",
        "ja" to "歌詞を更新", "zh" to "刷新歌词",
        "ar" to "تحديث الكلمات", "ko" to "가사 새로고침"
    ),
    "lyrics_find_hint" to mapOf(
        "tr" to "Bir şarkı çalarken sözler burada görünür.", "en" to "Play a track to see its lyrics here.",
        "es" to "Reproduce una pista para ver su letra aquí.", "fr" to "Lancez un titre pour voir ses paroles ici.",
        "de" to "Spiele einen Titel ab, um hier den Songtext zu sehen.", "it" to "Riproduci un brano per vedere qui il testo.",
        "pt" to "Reproduza uma faixa para ver a letra aqui.", "ru" to "Включите трек, чтобы увидеть здесь текст песни.",
        "ja" to "曲を再生するとここに歌詞が表示されます。", "zh" to "播放歌曲即可在此查看歌词。",
        "ar" to "شغّل أغنية لعرض كلماتها هنا.", "ko" to "곡을 재생하면 여기에 가사가 표시됩니다."
    ),
    "lyrics_loading" to mapOf(
        "tr" to "Sözler yükleniyor…", "en" to "Loading lyrics…",
        "es" to "Cargando letras…", "fr" to "Chargement des paroles…",
        "de" to "Songtext wird geladen…", "it" to "Caricamento dei testi…",
        "pt" to "Carregando letras…", "ru" to "Загрузка текста…",
        "ja" to "歌詞を読み込み中…", "zh" to "正在加载歌词…",
        "ar" to "جارٍ تحميل الكلمات…", "ko" to "가사를 불러오는 중…"
    ),
    "lyrics_not_found" to mapOf(
        "tr" to "Bu şarkı için söz bulunamadı.", "en" to "No lyrics found for this song.",
        "es" to "No se encontraron letras para esta canción.", "fr" to "Aucune parole trouvée pour ce titre.",
        "de" to "Für diesen Titel wurde kein Songtext gefunden.", "it" to "Nessun testo trovato per questo brano.",
        "pt" to "Nenhuma letra encontrada para esta música.", "ru" to "Для этой песни текст не найден.",
        "ja" to "この曲の歌詞は見つかりませんでした。", "zh" to "未找到这首歌的歌词。",
        "ar" to "لم يتم العثور على كلمات لهذه الأغنية.", "ko" to "이 곡의 가사를 찾을 수 없습니다."
    ),
    "lyrics_network_error" to mapOf(
        "tr" to "Sözlere ulaşılamadı. İnternet bağlantınızı kontrol edin.",
        "en" to "Couldn't reach the lyrics service. Check your connection.",
        "es" to "No se pudo conectar con el servicio de letras. Comprueba tu conexión.",
        "fr" to "Impossible de joindre le service de paroles. Vérifiez votre connexion.",
        "de" to "Songtext-Dienst nicht erreichbar. Prüfe deine Verbindung.",
        "it" to "Impossibile raggiungere il servizio dei testi. Controlla la connessione.",
        "pt" to "Não foi possível acessar o serviço de letras. Verifique sua conexão.",
        "ru" to "Не удалось подключиться к сервису текстов. Проверьте соединение.",
        "ja" to "歌詞サービスに接続できませんでした。接続を確認してください。",
        "zh" to "无法连接歌词服务，请检查网络连接。",
        "ar" to "تعذّر الوصول إلى خدمة الكلمات. تحقّق من اتصالك.",
        "ko" to "가사 서비스에 연결할 수 없습니다. 연결을 확인하세요."
    ),
    "lyrics_unsynced" to mapOf(
        "tr" to "Zaman damgası yok — düz metin olarak gösteriliyor.",
        "en" to "No timestamps — showing plain text.",
        "es" to "Sin marcas de tiempo: se muestra como texto plano.",
        "fr" to "Pas d'horodatage — affichage en texte brut.",
        "de" to "Keine Zeitstempel – als reiner Text angezeigt.",
        "it" to "Nessun timestamp: mostrato come testo semplice.",
        "pt" to "Sem carimbos de tempo — exibindo texto simples.",
        "ru" to "Нет временных меток — показан обычный текст.",
        "ja" to "タイムスタンプなし — プレーンテキストで表示中。",
        "zh" to "无时间戳——以纯文本显示。",
        "ar" to "لا توجد طوابع زمنية — يُعرض كنص عادي.",
        "ko" to "타임스탬프 없음 — 일반 텍스트로 표시 중."
    ),
    "tray_show" to mapOf(
        "tr" to "BeatBox'ı göster", "en" to "Show BeatBox",
        "es" to "Mostrar BeatBox", "fr" to "Afficher BeatBox",
        "de" to "BeatBox anzeigen", "it" to "Mostra BeatBox",
        "pt" to "Mostrar BeatBox", "ru" to "Показать BeatBox",
        "ja" to "BeatBoxを表示", "zh" to "显示 BeatBox",
        "ar" to "إظهار BeatBox", "ko" to "BeatBox 표시"
    ),
    "tray_exit" to mapOf(
        "tr" to "Çıkış", "en" to "Exit",
        "es" to "Salir", "fr" to "Quitter",
        "de" to "Beenden", "it" to "Esci",
        "pt" to "Sair", "ru" to "Выход",
        "ja" to "終了", "zh" to "退出",
        "ar" to "خروج", "ko" to "종료"
    ),
    "close_to_tray" to mapOf(
        "tr" to "Kapatınca sistem tepsisinde kal",
        "en" to "Keep running in the system tray when closed",
        "es" to "Seguir en la bandeja del sistema al cerrar",
        "fr" to "Rester dans la zone de notification à la fermeture",
        "de" to "Beim Schließen im Infobereich bleiben",
        "it" to "Resta nella barra delle applicazioni alla chiusura",
        "pt" to "Continuar na bandeja do sistema ao fechar",
        "ru" to "Оставаться в трее при закрытии",
        "ja" to "閉じてもタスクトレイに残す",
        "zh" to "关闭后保留在系统托盘",
        "ar" to "البقاء في شريط النظام عند الإغلاق",
        "ko" to "닫아도 시스템 트레이에 유지"
    ),
    "close_to_tray_desc" to mapOf(
        "tr" to "Kapat düğmesi pencereyi gizler; müzik çalmaya devam eder.",
        "en" to "The close button hides the window and playback keeps going.",
        "es" to "El botón cerrar oculta la ventana y la reproducción continúa.",
        "fr" to "Le bouton Fermer masque la fenêtre et la lecture continue.",
        "de" to "Die Schaltfläche „Schließen“ blendet das Fenster aus, die Wiedergabe läuft weiter.",
        "it" to "Il pulsante Chiudi nasconde la finestra e la riproduzione continua.",
        "pt" to "O botão fechar oculta a janela e a reprodução continua.",
        "ru" to "Кнопка закрытия скрывает окно, воспроизведение продолжается.",
        "ja" to "閉じるボタンはウィンドウを隠し、再生は続きます。",
        "zh" to "关闭按钮会隐藏窗口，播放继续进行。",
        "ar" to "زر الإغلاق يخفي النافذة ويستمر التشغيل.",
        "ko" to "닫기 버튼은 창을 숨기고 재생은 계속됩니다."
    ),
    "tag_editor" to mapOf(
        "tr" to "Etiketleri düzenle", "en" to "Edit tags",
        "es" to "Editar etiquetas", "fr" to "Modifier les étiquettes",
        "de" to "Tags bearbeiten", "it" to "Modifica tag",
        "pt" to "Editar etiquetas", "ru" to "Изменить теги",
        "ja" to "タグを編集", "zh" to "编辑标签",
        "ar" to "تعديل الوسوم", "ko" to "태그 편집"
    ),
    "tag_save" to mapOf(
        "tr" to "Kaydet", "en" to "Save",
        "es" to "Guardar", "fr" to "Enregistrer",
        "de" to "Speichern", "it" to "Salva",
        "pt" to "Salvar", "ru" to "Сохранить",
        "ja" to "保存", "zh" to "保存",
        "ar" to "حفظ", "ko" to "저장"
    ),
    "tag_save_failed" to mapOf(
        "tr" to "Etiketler kaydedilemedi.", "en" to "Couldn't save the tags.",
        "es" to "No se pudieron guardar las etiquetas.", "fr" to "Impossible d'enregistrer les étiquettes.",
        "de" to "Tags konnten nicht gespeichert werden.", "it" to "Impossibile salvare i tag.",
        "pt" to "Não foi possível salvar as etiquetas.", "ru" to "Не удалось сохранить теги.",
        "ja" to "タグを保存できませんでした。", "zh" to "无法保存标签。",
        "ar" to "تعذّر حفظ الوسوم.", "ko" to "태그를 저장할 수 없습니다."
    ),
    "tag_album" to mapOf(
        "tr" to "Albüm", "en" to "Album",
        "es" to "Álbum", "fr" to "Album",
        "de" to "Album", "it" to "Album",
        "pt" to "Álbum", "ru" to "Альбом",
        "ja" to "アルバム", "zh" to "专辑",
        "ar" to "الألبوم", "ko" to "앨범"
    ),
    "tag_genre" to mapOf(
        "tr" to "Tür", "en" to "Genre",
        "es" to "Género", "fr" to "Genre",
        "de" to "Genre", "it" to "Genere",
        "pt" to "Gênero", "ru" to "Жанр",
        "ja" to "ジャンル", "zh" to "流派",
        "ar" to "النوع", "ko" to "장르"
    ),
    "tag_year" to mapOf(
        "tr" to "Yıl", "en" to "Year",
        "es" to "Año", "fr" to "Année",
        "de" to "Jahr", "it" to "Anno",
        "pt" to "Ano", "ru" to "Год",
        "ja" to "年", "zh" to "年份",
        "ar" to "السنة", "ko" to "연도"
    ),
    "tag_track_number" to mapOf(
        "tr" to "Parça no", "en" to "Track no",
        "es" to "N.º de pista", "fr" to "N° de piste",
        "de" to "Titelnummer", "it" to "N. traccia",
        "pt" to "N.º da faixa", "ru" to "Номер трека",
        "ja" to "トラック番号", "zh" to "音轨号",
        "ar" to "رقم المقطع", "ko" to "트랙 번호"
    ),
    "repeat_off" to mapOf(
        "tr" to "Tekrar kapalı", "en" to "Repeat off",
        "es" to "Repetición desactivada", "fr" to "Répétition désactivée",
        "de" to "Wiederholung aus", "it" to "Ripetizione disattivata",
        "pt" to "Repetição desativada", "ru" to "Повтор выключен",
        "ja" to "リピートオフ", "zh" to "关闭循环",
        "ar" to "التكرار متوقف", "ko" to "반복 끄기"
    ),
    "repeat_all" to mapOf(
        "tr" to "Tümünü tekrarla", "en" to "Repeat all",
        "es" to "Repetir todo", "fr" to "Répéter tout",
        "de" to "Alle wiederholen", "it" to "Ripeti tutto",
        "pt" to "Repetir tudo", "ru" to "Повторять все",
        "ja" to "すべてリピート", "zh" to "循环播放全部",
        "ar" to "تكرار الكل", "ko" to "전체 반복"
    ),
    "repeat_one" to mapOf(
        "tr" to "Şarkıyı tekrarla", "en" to "Repeat one",
        "es" to "Repetir una canción", "fr" to "Répéter le titre",
        "de" to "Titel wiederholen", "it" to "Ripeti il brano",
        "pt" to "Repetir uma faixa", "ru" to "Повторять трек",
        "ja" to "1曲リピート", "zh" to "单曲循环",
        "ar" to "تكرار أغنية واحدة", "ko" to "한 곡 반복"
    ),
    "queue" to mapOf(
        "tr" to "Kuyruk", "en" to "Queue",
        "es" to "Cola", "fr" to "File d'attente",
        "de" to "Warteschlange", "it" to "Coda",
        "pt" to "Fila", "ru" to "Очередь",
        "ja" to "キュー", "zh" to "播放队列",
        "ar" to "قائمة التشغيل", "ko" to "재생 목록"
    ),
    "queue_count" to mapOf(
        "tr" to "%d parça", "en" to "%d tracks",
        "es" to "%d pistas", "fr" to "%d titres",
        "de" to "%d Titel", "it" to "%d brani",
        "pt" to "%d faixas", "ru" to "%d треков",
        "ja" to "%d 曲", "zh" to "%d 首",
        "ar" to "%d مقطع", "ko" to "%d곡"
    ),
    "queue_clear" to mapOf(
        "tr" to "Kuyruğu temizle", "en" to "Clear queue",
        "es" to "Vaciar la cola", "fr" to "Vider la file",
        "de" to "Warteschlange leeren", "it" to "Svuota la coda",
        "pt" to "Limpar a fila", "ru" to "Очистить очередь",
        "ja" to "キューをクリア", "zh" to "清空队列",
        "ar" to "مسح قائمة التشغيل", "ko" to "재생 목록 비우기"
    ),
    "queue_empty" to mapOf(
        "tr" to "Kuyruk boş. Kütüphaneden parça ekleyin.", "en" to "The queue is empty. Add tracks from your library.",
        "es" to "La cola está vacía. Añade pistas desde la biblioteca.", "fr" to "La file est vide. Ajoutez des titres depuis la bibliothèque.",
        "de" to "Die Warteschlange ist leer. Füge Titel aus der Bibliothek hinzu.", "it" to "La coda è vuota. Aggiungi brani dalla libreria.",
        "pt" to "A fila está vazia. Adicione faixas da biblioteca.", "ru" to "Очередь пуста. Добавьте треки из библиотеки.",
        "ja" to "キューは空です。ライブラリから曲を追加してください。", "zh" to "队列为空。请从音乐库添加歌曲。",
        "ar" to "قائمة التشغيل فارغة. أضف مقاطع من المكتبة.", "ko" to "재생 목록이 비어 있습니다. 보관함에서 곡을 추가하세요."
    ),
    "queue_remove" to mapOf(
        "tr" to "Kuyruktan çıkar", "en" to "Remove from queue",
        "es" to "Quitar de la cola", "fr" to "Retirer de la file",
        "de" to "Aus Warteschlange entfernen", "it" to "Rimuovi dalla coda",
        "pt" to "Remover da fila", "ru" to "Убрать из очереди",
        "ja" to "キューから削除", "zh" to "从队列移除",
        "ar" to "إزالة من قائمة التشغيل", "ko" to "재생 목록에서 제거"
    ),
    "queue_add" to mapOf(
        "tr" to "Kuyruğa ekle", "en" to "Add to queue",
        "es" to "Añadir a la cola", "fr" to "Ajouter à la file",
        "de" to "Zur Warteschlange hinzufügen", "it" to "Aggiungi alla coda",
        "pt" to "Adicionar à fila", "ru" to "Добавить в очередь",
        "ja" to "キューに追加", "zh" to "加入队列",
        "ar" to "إضافة إلى قائمة التشغيل", "ko" to "재생 목록에 추가"
    ),
    "show_player" to mapOf(
        "tr" to "Tam oynatıcıyı göster", "en" to "Show full player",
        "es" to "Mostrar reproductor completo", "fr" to "Afficher le lecteur complet",
        "de" to "Vollständigen Player anzeigen", "it" to "Mostra il player completo",
        "pt" to "Mostrar player completo", "ru" to "Показать полный плеер",
        "ja" to "フルプレーヤーを表示", "zh" to "显示完整播放器",
        "ar" to "إظهار المشغّل الكامل", "ko" to "전체 플레이어 표시"
    ),
    "crossfade" to mapOf(
        "tr" to "Parça geçişi", "en" to "Crossfade",
        "es" to "Fundido", "fr" to "Fondu enchaîné",
        "de" to "Überblenden", "it" to "Dissolvenza",
        "pt" to "Transição", "ru" to "Плавный переход",
        "ja" to "クロスフェード", "zh" to "淡入淡出",
        "ar" to "انتقال تدريجي", "ko" to "크로스페이드"
    ),
    "crossfade_desc" to mapOf(
        "tr" to "Parçalar arasındaki örtüşme süresi; 0 = boşluksuz.",
        "en" to "Overlap between tracks; 0 = gapless.",
        "es" to "Superposición entre pistas; 0 = sin pausas.",
        "fr" to "Chevauchement entre les titres ; 0 = sans silence.",
        "de" to "Überlappung zwischen Titeln; 0 = lückenlos.",
        "it" to "Sovrapposizione tra brani; 0 = senza vuoti.",
        "pt" to "Sobreposição entre faixas; 0 = sem pausas.",
        "ru" to "Перекрытие между треками; 0 = без пауз.",
        "ja" to "曲間の重なり時間。0 はギャップレス。",
        "zh" to "歌曲重叠时长；0 为无缝播放。",
        "ar" to "مدة التداخل بين المقطعات؛ 0 = بدون فجوة.",
        "ko" to "곡 간 겹침 시간; 0 = 갭리스."
    ),
    "crossfade_value" to mapOf(
        "tr" to "%d sn", "en" to "%d s",
        "es" to "%d s", "fr" to "%d s",
        "de" to "%d s", "it" to "%d s",
        "pt" to "%d s", "ru" to "%d с",
        "ja" to "%d 秒", "zh" to "%d 秒",
        "ar" to "%d ث", "ko" to "%d초"
    ),
    "gapless" to mapOf(
        "tr" to "Boşluksuz", "en" to "Gapless",
        "es" to "Sin pausas", "fr" to "Sans silence",
        "de" to "Lückenlos", "it" to "Senza vuoti",
        "pt" to "Sem pausas", "ru" to "Без пауз",
        "ja" to "ギャップレス", "zh" to "无缝",
        "ar" to "بدون فجوة", "ko" to "갭리스"
    ),
    "replay_gain" to mapOf(
        "tr" to "ReplayGain", "en" to "ReplayGain",
        "es" to "ReplayGain", "fr" to "ReplayGain",
        "de" to "ReplayGain", "it" to "ReplayGain",
        "pt" to "ReplayGain", "ru" to "ReplayGain",
        "ja" to "ReplayGain", "zh" to "ReplayGain",
        "ar" to "ReplayGain", "ko" to "ReplayGain"
    ),
    "replay_gain_desc" to mapOf(
        "tr" to "Ses seviyesini etiketteki ReplayGain değerine göre ayarlar.",
        "en" to "Adjusts volume using the ReplayGain value stored in the tag.",
        "es" to "Ajusta el volumen según el valor ReplayGain de la etiqueta.",
        "fr" to "Ajuste le volume selon la valeur ReplayGain de l'étiquette.",
        "de" to "Passt die Lautstärke anhand des ReplayGain-Werts im Tag an.",
        "it" to "Regola il volume in base al valore ReplayGain nel tag.",
        "pt" to "Ajusta o volume conforme o valor ReplayGain na etiqueta.",
        "ru" to "Регулирует громкость по значению ReplayGain в теге.",
        "ja" to "タグの ReplayGain 値に基づいて音量を調整します。",
        "zh" to "根据标签中的 ReplayGain 值调整音量。",
        "ar" to "يضبط مستوى الصوت وفق قيمة ReplayGain في الوسم.",
        "ko" to "태그의 ReplayGain 값에 따라 볼륨을 조절합니다."
    ),
    "albums_empty" to mapOf(
        "tr" to "Henüz albüm yok. Şarkılarınıza albüm etiketi ekleyin.",
        "en" to "No albums yet. Add an album tag to your songs.",
        "es" to "Todavía no hay álbumes. Añade una etiqueta de álbum a tus canciones.",
        "fr" to "Aucun album pour l'instant. Ajoutez une étiquette d'album à vos titres.",
        "de" to "Noch keine Alben. Füge deinen Liedern ein Album-Tag hinzu.",
        "it" to "Nessun album. Aggiungi un tag album ai tuoi brani.",
        "pt" to "Ainda não há álbuns. Adicione uma etiqueta de álbum às suas músicas.",
        "ru" to "Альбомов пока нет. Добавьте тег альбома к песням.",
        "ja" to "アルバムはまだありません。曲にアルバムタグを追加してください。",
        "zh" to "暂无专辑。请为歌曲添加专辑标签。",
        "ar" to "لا توجد ألبومات بعد. أضف وسم ألبوم إلى أغانيك.",
        "ko" to "앨범이 없습니다. 곡에 앨범 태그를 추가하세요."
    ),
    "output_device" to mapOf(
        "tr" to "Ses çıkışı", "en" to "Audio output",
        "es" to "Salida de audio", "fr" to "Sortie audio",
        "de" to "Audioausgabe", "it" to "Uscita audio",
        "pt" to "Saída de áudio", "ru" to "Аудиовыход",
        "ja" to "音声出力", "zh" to "音频输出",
        "ar" to "مخرج الصوت", "ko" to "오디오 출력"
    ),
    "output_device_desc" to mapOf(
        "tr" to "Müziğin çalınacağı cihazı seçin.", "en" to "Choose the device used for playback.",
        "es" to "Elige el dispositivo usado para la reproducción.", "fr" to "Choisissez le périphérique de lecture.",
        "de" to "Wähle das Gerät für die Wiedergabe.", "it" to "Scegli il dispositivo di riproduzione.",
        "pt" to "Escolha o dispositivo usado na reprodução.", "ru" to "Выберите устройство воспроизведения.",
        "ja" to "再生に使用するデバイスを選択します。", "zh" to "选择用于播放的设备。",
        "ar" to "اختر الجهاز المستخدم للتشغيل.", "ko" to "재생에 사용할 장치를 선택하세요."
    ),
    "output_device_default" to mapOf(
        "tr" to "Sistem varsayılanı", "en" to "System default",
        "es" to "Predeterminado del sistema", "fr" to "Périphérique par défaut",
        "de" to "Systemstandard", "it" to "Predefinito di sistema",
        "pt" to "Padrão do sistema", "ru" to "По умолчанию",
        "ja" to "システムの既定", "zh" to "系统默认",
        "ar" to "افتراضي النظام", "ko" to "시스템 기본값"
    ),
    "history" to mapOf(
        "tr" to "Geçmiş", "en" to "History",
        "es" to "Historial", "fr" to "Historique",
        "de" to "Verlauf", "it" to "Cronologia",
        "pt" to "Histórico", "ru" to "История",
        "ja" to "履歴", "zh" to "历史",
        "ar" to "السجل", "ko" to "기록"
    ),
    "history_recent" to mapOf(
        "tr" to "Son dinlenenler", "en" to "Recently played",
        "es" to "Reproducidas recientemente", "fr" to "Écoutés récemment",
        "de" to "Zuletzt gehört", "it" to "Riprodotti di recente",
        "pt" to "Reproduzidas recentemente", "ru" to "Недавно прослушанные",
        "ja" to "最近再生した曲", "zh" to "最近播放",
        "ar" to "تم تشغيلها مؤخرًا", "ko" to "최근 재생"
    ),
    "history_empty" to mapOf(
        "tr" to "Henüz dinleme kaydı yok.", "en" to "No listening history yet.",
        "es" to "Aún no hay historial de escucha.", "fr" to "Aucun historique d'écoute pour l'instant.",
        "de" to "Noch kein Hörverlauf vorhanden.", "it" to "Ancora nessuna cronologia di ascolto.",
        "pt" to "Ainda não há histórico de audição.", "ru" to "История прослушивания пока пуста.",
        "ja" to "まだ再生履歴がありません。", "zh" to "还没有收听记录。",
        "ar" to "لا يوجد سجل استماع بعد.", "ko" to "아직 듣기 기록이 없습니다."
    ),
    "history_clear" to mapOf(
        "tr" to "Geçmişi temizle", "en" to "Clear history",
        "es" to "Borrar historial", "fr" to "Effacer l'historique",
        "de" to "Verlauf löschen", "it" to "Cancella cronologia",
        "pt" to "Limpar histórico", "ru" to "Очистить историю",
        "ja" to "履歴を消去", "zh" to "清除历史记录",
        "ar" to "مسح السجل", "ko" to "기록 지우기"
    ),
    "history_play_count" to mapOf(
        "tr" to "%d çalma", "en" to "%d plays",
        "es" to "%d reproducciones", "fr" to "%d lectures",
        "de" to "%d Wiedergaben", "it" to "%d riproduzioni",
        "pt" to "%d reproduções", "ru" to "%d прослушиваний",
        "ja" to "%d 回再生", "zh" to "播放 %d 次",
        "ar" to "%d تشغيل", "ko" to "%d회 재생"
    ),
    "motion_blur" to mapOf(
        "tr" to "Hareket bulanıklılığı", "en" to "Motion blur",
        "es" to "Desenfoque de movimiento", "fr" to "Flou de mouvement",
        "de" to "Bewegungsunschärfe", "it" to "Sfocatura movimento",
        "pt" to "Desfoque de movimento", "ru" to "Размытие движения",
        "ja" to "モーションブラー", "zh" to "动态模糊",
        "ar" to "تمويه الحركة", "ko" to "모션 블러"
    ),
    "motion_blur_desc" to mapOf(
        "tr" to "Sayfa geçişlerinde içeriğe kısa bir bulanıklık uygular.", "en" to "Briefly blurs content during page transitions.",
        "es" to "Aplica un breve desenfoque al contenido durante las transiciones de página.", "fr" to "Applique un bref flou au contenu pendant les transitions de page.",
        "de" to "Lässt den Inhalt bei Seitenwechseln kurz verschwommen erscheinen.", "it" to "Sfoca brevemente i contenuti durante le transizioni di pagina.",
        "pt" to "Desfoca brevemente o conteúdo durante as transições de página.", "ru" to "Кратковременно размывает содержимое при смене страниц.",
        "ja" to "ページ切り替え時にコンテンツを少しぼかします。", "zh" to "在页面切换时短暂模糊内容。",
        "ar" to "يطبق تمويهًا قصيرًا على المحتوى أثناء انتقال الصفحات.", "ko" to "페이지를 전환할 때 콘텐츠를 잠시 흐리게 표시합니다."
    ),
    "motion_blur_level" to mapOf(
        "tr" to "Bulanıklık düzeyi", "en" to "Blur level",
        "es" to "Nivel de desenfoque", "fr" to "Niveau de flou",
        "de" to "Unschärfestufe", "it" to "Livello di sfocatura",
        "pt" to "Nível de desfoque", "ru" to "Уровень размытия",
        "ja" to "ぼかしの強さ", "zh" to "模糊强度",
        "ar" to "مستوى التمويه", "ko" to "흐림 강도"
    ),
    "motion_blur_low" to mapOf(
        "tr" to "Az", "en" to "Low",
        "es" to "Baja", "fr" to "Faible",
        "de" to "Niedrig", "it" to "Bassa",
        "pt" to "Baixa", "ru" to "Низкая",
        "ja" to "弱", "zh" to "低",
        "ar" to "منخفض", "ko" to "약하게"
    ),
    "motion_blur_medium" to mapOf(
        "tr" to "Orta", "en" to "Medium",
        "es" to "Media", "fr" to "Moyenne",
        "de" to "Mittel", "it" to "Media",
        "pt" to "Média", "ru" to "Средняя",
        "ja" to "中", "zh" to "中",
        "ar" to "متوسط", "ko" to "보통"
    ),
    "motion_blur_high" to mapOf(
        "tr" to "Yüksek", "en" to "High",
        "es" to "Alta", "fr" to "Élevée",
        "de" to "Hoch", "it" to "Alta",
        "pt" to "Alta", "ru" to "Высокая",
        "ja" to "強", "zh" to "高",
        "ar" to "مرتفع", "ko" to "강하게"
    ),
    "transition_haptic" to mapOf(
        "tr" to "Geçiş titreşimi", "en" to "Transition vibration",
        "es" to "Vibración de transición", "fr" to "Vibration de transition",
        "de" to "Übergangsvibration", "it" to "Vibrazione di transizione",
        "pt" to "Vibração de transição", "ru" to "Вибрация перехода",
        "ja" to "切り替え時の振動", "zh" to "切换震动",
        "ar" to "اهتزاز الانتقال", "ko" to "전환 진동"
    ),
    "transition_haptic_desc" to mapOf(
        "tr" to "Sayfa geçişlerinde kısa bir sarsıntı ekler.", "en" to "Adds a brief shake when switching pages.",
        "es" to "Añade una breve sacudida al cambiar de página.", "fr" to "Ajoute une brève secousse lors du changement de page.",
        "de" to "Fügt beim Seitenwechsel ein kurzes Rütteln hinzu.", "it" to "Aggiunge una breve scossa quando si cambia pagina.",
        "pt" to "Adiciona um breve tremor ao trocar de página.", "ru" to "Добавляет короткое встряхивание при смене страницы.",
        "ja" to "ページ切り替え時に短い揺れを追加します。", "zh" to "切换页面时添加短暂的抖动。",
        "ar" to "يضيف اهتزازًا قصيرًا عند تبديل الصفحات.", "ko" to "페이지를 전환할 때 짧은 흔들림을 추가합니다."
    ),
    "haptic_level" to mapOf(
        "tr" to "Titreşim gücü", "en" to "Vibration strength",
        "es" to "Intensidad de vibración", "fr" to "Intensité de la vibration",
        "de" to "Vibrationsstärke", "it" to "Intensità della vibrazione",
        "pt" to "Intensidade da vibração", "ru" to "Сила вибрации",
        "ja" to "振動の強さ", "zh" to "震动强度",
        "ar" to "قوة الاهتزاز", "ko" to "진동 강도"
    ),
    "haptic_light" to mapOf(
        "tr" to "Hafif", "en" to "Light",
        "es" to "Ligera", "fr" to "Légère",
        "de" to "Leicht", "it" to "Leggera",
        "pt" to "Leve", "ru" to "Лёгкая",
        "ja" to "弱め", "zh" to "轻",
        "ar" to "خفيف", "ko" to "약하게"
    ),
    "haptic_strong" to mapOf(
        "tr" to "Güçlü", "en" to "Strong",
        "es" to "Fuerte", "fr" to "Forte",
        "de" to "Stark", "it" to "Forte",
        "pt" to "Forte", "ru" to "Сильная",
        "ja" to "強め", "zh" to "强",
        "ar" to "قوي", "ko" to "강하게"
    ),
    "min_duration" to mapOf(
        "tr" to "En kısa süre", "en" to "Minimum duration",
        "es" to "Duración mínima", "fr" to "Durée minimale",
        "de" to "Mindestdauer", "it" to "Durata minima",
        "pt" to "Duração mínima", "ru" to "Минимальная длительность",
        "ja" to "最小再生時間", "zh" to "最短时长",
        "ar" to "أدنى مدة", "ko" to "최소 길이"
    ),
    "min_duration_desc" to mapOf(
        "tr" to "Bu süreden kısa ses dosyalarını gizler.", "en" to "Hides audio files shorter than this.",
        "es" to "Oculta los archivos de audio más cortos que esto.", "fr" to "Masque les fichiers audio plus courts que cette durée.",
        "de" to "Blendet Audiodateien aus, die kürzer als diese Dauer sind.", "it" to "Nasconde i file audio più corti di questa durata.",
        "pt" to "Oculta arquivos de áudio mais curtos que isso.", "ru" to "Скрывает аудиофайлы короче этой длительности.",
        "ja" to "これより短い音声ファイルを非表示にします。", "zh" to "隐藏比这时长更短的音频文件。",
        "ar" to "يخفي الملفات الصوتية الأقصر من هذه المدة.", "ko" to "이보다 짧은 오디오 파일을 숨깁니다."
    ),
    "min_duration_off" to mapOf(
        "tr" to "Kapalı", "en" to "Off",
        "es" to "Desactivado", "fr" to "Désactivé",
        "de" to "Aus", "it" to "Disattivato",
        "pt" to "Desativado", "ru" to "Выкл.",
        "ja" to "オフ", "zh" to "关闭",
        "ar" to "إيقاف", "ko" to "꺼짐"
    ),
    "min_duration_value" to mapOf(
        "tr" to "%d dakikadan uzun parçalar", "en" to "Tracks longer than %d minutes",
        "es" to "Pistas de más de %d minutos", "fr" to "Titres de plus de %d minutes",
        "de" to "Titel länger als %d Minuten", "it" to "Brani più lunghi di %d minuti",
        "pt" to "Faixas com mais de %d minutos", "ru" to "Треки длиннее %d минут",
        "ja" to "%d 分より長い曲", "zh" to "时长超过 %d 分钟的曲目",
        "ar" to "المقاطع الأطول من %d دقيقة", "ko" to "%d분보다 긴 곡"
    ),
    "sec_short" to mapOf(
        "tr" to "sn", "en" to "sec",
        "es" to "s", "fr" to "s",
        "de" to "Sek", "it" to "s",
        "pt" to "s", "ru" to "сек",
        "ja" to "秒", "zh" to "秒",
        "ar" to "ث", "ko" to "초"
    ),
    "download_covers" to mapOf(
        "tr" to "Kapakları internetten indir", "en" to "Download covers from the internet",
        "es" to "Descargar carátulas de internet", "fr" to "Télécharger les pochettes depuis Internet",
        "de" to "Cover aus dem Internet laden", "it" to "Scarica le copertine da Internet",
        "pt" to "Baixar capas da internet", "ru" to "Скачивать обложки из интернета",
        "ja" to "インターネットからカバーをダウンロード", "zh" to "从互联网下载封面",
        "ar" to "تنزيل الأغلفة من الإنترنت", "ko" to "인터넷에서 커버 다운로드"
    ),
    "download_covers_desc" to mapOf(
        "tr" to "Gömülü kapağı olmayan parçalar için iTunes'tan kapak arar.", "en" to "Looks up missing covers from iTunes.",
        "es" to "Busca carátulas faltantes en iTunes.", "fr" to "Recherche les pochettes manquantes sur iTunes.",
        "de" to "Sucht fehlende Cover bei iTunes.", "it" to "Cerca le copertine mancanti su iTunes.",
        "pt" to "Procura capas ausentes no iTunes.", "ru" to "Ищет отсутствующие обложки в iTunes.",
        "ja" to "見つからないカバーをiTunesで検索します。", "zh" to "在 iTunes 中查找缺失的封面。",
        "ar" to "يبحث عن الأغلفة المفقودة في iTunes.", "ko" to "누락된 커버를 iTunes에서 검색합니다."
    ),
    "playback_speed" to mapOf(
        "tr" to "Oynatma hızı", "en" to "Playback speed",
        "es" to "Velocidad de reproducción", "fr" to "Vitesse de lecture",
        "de" to "Wiedergabegeschwindigkeit", "it" to "Velocità di riproduzione",
        "pt" to "Velocidade de reprodução", "ru" to "Скорость воспроизведения",
        "ja" to "再生速度", "zh" to "播放速度",
        "ar" to "سرعة التشغيل", "ko" to "재생 속도"
    ),
    "playback_speed_desc" to mapOf(
        "tr" to "Ses perdesi hızla birlikte değişir.", "en" to "Pitch changes with the speed.",
        "es" to "El tono cambia con la velocidad.", "fr" to "La hauteur change avec la vitesse.",
        "de" to "Die Tonhöhe ändert sich mit der Geschwindigkeit.", "it" to "L'intonazione cambia con la velocità.",
        "pt" to "O tom muda com a velocidade.", "ru" to "Высота тона меняется вместе со скоростью.",
        "ja" to "ピッチは速度に合わせて変わります。", "zh" to "音高会随速度变化。",
        "ar" to "تتغير النغمة مع السرعة.", "ko" to "음높이가 속도에 따라 변합니다."
    ),
    "share_song" to mapOf(
        "tr" to "Şarkıyı paylaş", "en" to "Share song",
        "es" to "Compartir canción", "fr" to "Partager le titre",
        "de" to "Titel teilen", "it" to "Condividi brano",
        "pt" to "Compartilhar faixa", "ru" to "Поделиться треком",
        "ja" to "曲を共有", "zh" to "分享歌曲",
        "ar" to "مشاركة الأغنية", "ko" to "곡 공유"
    ),
    "share_copied" to mapOf(
        "tr" to "Şarkı bilgisi panoya kopyalandı", "en" to "Track info copied to clipboard",
        "es" to "Información de la pista copiada al portapapeles", "fr" to "Informations du titre copiées dans le presse-papiers",
        "de" to "Titelinformationen in die Zwischenablage kopiert", "it" to "Informazioni del brano copiate negli appunti",
        "pt" to "Informações da faixa copiadas para a área de transferência", "ru" to "Информация о треке скопирована в буфер обмена",
        "ja" to "曲の情報をクリップボードにコピーしました", "zh" to "曲目信息已复制到剪贴板",
        "ar" to "تم نسخ معلومات المقطع إلى الحافظة", "ko" to "곡 정보가 클립보드에 복사되었습니다"
    ),
)

fun Strings.dt(key: String): String {
    val extra = desktopStrings[key]
    if (extra != null) return extra[lang.code] ?: extra["en"] ?: get(key)
    return get(key)
}

/** 1:05:20 / 4:12 biçiminde süre. */
fun formatLongTime(seconds: Double): String {
    val total = seconds.toLong().coerceAtLeast(0)
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, total % 60)
    else "%d:%02d".format(minutes, total % 60)
}

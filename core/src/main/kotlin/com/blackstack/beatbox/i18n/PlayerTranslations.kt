package com.blackstack.beatbox.i18n

/**
 * Metrolist tam ekran oynatıcı ve oynatıcı stili ayarları için 12 dilli çeviri tablosu.
 * JVM `<clinit>` bayt kodu sınırını aşmamak için [ExtraTranslations.kt] dosyasından ayrı tutulur.
 */
internal val playerStyleTranslations: Map<String, Map<String, String>> = mapOf(
    "appearance_player" to mapOf(
        "en" to "Player", "tr" to "Oynatıcı", "es" to "Reproductor", "fr" to "Lecteur",
        "de" to "Player", "it" to "Lettore", "pt" to "Reprodutor", "ru" to "Плеер",
        "ja" to "プレーヤー", "zh" to "播放器", "ar" to "المشغل", "ko" to "플레이어"
    ),
    "appearance_player_style" to mapOf(
        "en" to "Player style", "tr" to "Oynatıcı stili", "es" to "Estilo del reproductor",
        "fr" to "Style du lecteur", "de" to "Player-Stil", "it" to "Stile del lettore",
        "pt" to "Estilo do reprodutor", "ru" to "Стиль плеера",
        "ja" to "プレーヤースタイル", "zh" to "播放器样式", "ar" to "نمط المشغل", "ko" to "플레이어 스타일"
    ),
    "appearance_player_style_desc" to mapOf(
        "en" to "Full-screen layout, backdrop, slider and controls",
        "tr" to "Tam ekran düzeni, arka plan, ilerleme çubuğu ve kontroller",
        "es" to "Diseño de pantalla completa, fondo, barra y controles",
        "fr" to "Disposition plein écran, arrière-plan, barre et contrôles",
        "de" to "Vollbild-Layout, Hintergrund, Regler und Steuerung",
        "it" to "Layout a schermo intero, sfondo, barra e controlli",
        "pt" to "Layout em tela cheia, fundo, barra e controles",
        "ru" to "Полноэкранный макет, фон, ползунок и кнопки",
        "ja" to "フルスクリーン配置、背景、スライダー、操作ボタン",
        "zh" to "全屏布局、背景、进度条与控制按钮",
        "ar" to "تخطيط ملء الشاشة والخلفية وشريط التقدم والأزرار",
        "ko" to "전체 화면 레이아웃, 배경, 탐색 막대 및 컨트롤"
    ),
    "layout_section" to mapOf(
        "en" to "Layout", "tr" to "Düzen", "es" to "Diseño", "fr" to "Disposition",
        "de" to "Layout", "it" to "Layout", "pt" to "Layout", "ru" to "Макет",
        "ja" to "レイアウト", "zh" to "布局", "ar" to "التخطيط", "ko" to "레이아웃"
    ),
    "player_type" to mapOf(
        "en" to "Player type", "tr" to "Oynatıcı türü", "es" to "Tipo de reproductor",
        "fr" to "Type de lecteur", "de" to "Player-Typ", "it" to "Tipo di lettore",
        "pt" to "Tipo de reprodutor", "ru" to "Тип плеера",
        "ja" to "プレーヤータイプ", "zh" to "播放器类型", "ar" to "نوع المشغل", "ko" to "플레이어 유형"
    ),
    "player_type_modern" to mapOf(
        "en" to "Modern", "tr" to "Modern", "es" to "Moderno", "fr" to "Moderne",
        "de" to "Modern", "it" to "Moderno", "pt" to "Moderno", "ru" to "Современный",
        "ja" to "モダン", "zh" to "现代", "ar" to "حديث", "ko" to "모던"
    ),
    "player_type_vintage" to mapOf(
        "en" to "Vintage", "tr" to "Vintage", "es" to "Vintage", "fr" to "Vintage",
        "de" to "Vintage", "it" to "Vintage", "pt" to "Vintage", "ru" to "Винтаж",
        "ja" to "ヴィンテージ", "zh" to "复古", "ar" to "كلاسيكي عتيق", "ko" to "빈티지"
    ),
    "player_type_classic" to mapOf(
        "en" to "Classic", "tr" to "Klasik", "es" to "Clásico", "fr" to "Classique",
        "de" to "Klassisch", "it" to "Classico", "pt" to "Clássico", "ru" to "Классический",
        "ja" to "クラシック", "zh" to "经典", "ar" to "كلاسيكي", "ko" to "클래식"
    ),
    "player_thumbnail_style" to mapOf(
        "en" to "Artwork style", "tr" to "Kapak görünümü", "es" to "Estilo de carátula",
        "fr" to "Style de pochette", "de" to "Cover-Stil", "it" to "Stile copertina",
        "pt" to "Estilo da capa", "ru" to "Стиль обложки",
        "ja" to "アートワーク表示", "zh" to "封面样式", "ar" to "نمط الغلاف", "ko" to "앨범 아트 스타일"
    ),
    "compact_rounded" to mapOf(
        "en" to "Compact rounded", "tr" to "Yuvarlatılmış kart", "es" to "Compacto redondeado",
        "fr" to "Compact arrondi", "de" to "Kompakt abgerundet", "it" to "Compatto arrotondato",
        "pt" to "Compacto arredondado", "ru" to "Компактная карточка",
        "ja" to "コンパクト角丸", "zh" to "紧凑圆角", "ar" to "بطاقة مدمجة دائرية", "ko" to "콤팩트 둥근 카드"
    ),
    "full_screen" to mapOf(
        "en" to "Full screen bleed", "tr" to "Tam ekran kapak", "es" to "Pantalla completa",
        "fr" to "Plein écran", "de" to "Vollbild", "it" to "Schermo intero",
        "pt" to "Tela cheia", "ru" to "На весь экран",
        "ja" to "フルスクリーン", "zh" to "全屏延伸", "ar" to "ملء الشاشة", "ko" to "전체 화면 채우기"
    ),
    "show_player_collapse_button" to mapOf(
        "en" to "Show collapse button", "tr" to "Kapatma düğmesini göster",
        "es" to "Mostrar botón de contraer", "fr" to "Afficher le bouton réduire",
        "de" to "Einklapp-Taste anzeigen", "it" to "Mostra pulsante riduci",
        "pt" to "Mostrar botão recolher", "ru" to "Кнопка сворачивания",
        "ja" to "閉じるボタンを表示", "zh" to "显示收起按钮", "ar" to "إظهار زر التصغير", "ko" to "접기 버튼 표시"
    ),
    "player_actions_at_bottom" to mapOf(
        "en" to "Actions at bottom", "tr" to "Eylemleri alta taşı",
        "es" to "Acciones abajo", "fr" to "Actions en bas",
        "de" to "Aktionen unten", "it" to "Azioni in basso",
        "pt" to "Ações embaixo", "ru" to "Кнопки внизу",
        "ja" to "操作を下部に配置", "zh" to "操作栏置底",
        "ar" to "نقل الأزرار إلى الأسفل", "ko" to "하단으로 작업 버튼 이동"
    ),
    "player_actions_at_bottom_desc" to mapOf(
        "en" to "Move top bar actions into the bottom control row",
        "tr" to "Üst çubuk eylemlerini alt kontrol sırasına taşır",
        "es" to "Mueve los botones superiores a la barra inferior",
        "fr" to "Déplace les actions du haut vers la barre inférieure",
        "de" to "Verschiebt obere Tasten in die untere Steuerleiste",
        "it" to "Sposta i pulsanti superiori nella barra inferiore",
        "pt" to "Move os botões do topo para a barra inferior",
        "ru" to "Переносит верхние кнопки в нижнюю панель управления",
        "ja" to "上部バーの操作を下部コントロール行へ移動します",
        "zh" to "将顶部操作栏移至底部控制行",
        "ar" to "ينقل أزرار الشريط العلوي إلى صف التحكم السفلي",
        "ko" to "상단 바 동작 버튼을 하단 컨트롤 행으로 이동합니다"
    ),
    "immersive_player" to mapOf(
        "en" to "Immersive player", "tr" to "Sürükleyici tam ekran",
        "es" to "Modo inmersivo", "fr" to "Lecteur immersif",
        "de" to "Immersiver Modus", "it" to "Modalità immersiva",
        "pt" to "Modo imersivo", "ru" to "Погружённый режим",
        "ja" to "没入モード", "zh" to "沉浸模式", "ar" to "وضع غامر", "ko" to "몰입형 플레이어"
    ),
    "immersive_player_desc" to mapOf(
        "en" to "Hide status and navigation bars while full-screen player is open",
        "tr" to "Tam ekran oynatıcı açıkken durum ve gezinme çubuklarını gizler",
        "es" to "Oculta las barras del sistema en el reproductor",
        "fr" to "Masque les barres système dans le lecteur",
        "de" to "Blendet Systemleisten im Vollbild-Player aus",
        "it" to "Nasconde le barre di sistema nel lettore",
        "pt" to "Oculta as barras do sistema no reprodutor",
        "ru" to "Скрывает системные панели в полноэкранном плеере",
        "ja" to "フルスクリーン再生中はシステムバーを非表示にします",
        "zh" to "全屏播放时隐藏系统状态栏和导航栏",
        "ar" to "إخفاء أشرطة النظام أثناء فتح المشغل الكامل",
        "ko" to "전체 화면 플레이어 사용 중 시스템 표시줄을 숨깁니다"
    ),
    "use_rounded_rect_play_button" to mapOf(
        "en" to "Rounded rectangle play button", "tr" to "Yuvarlatılmış kare oynat düğmesi",
        "es" to "Botón reproducir rectangular", "fr" to "Bouton lecture rectangulaire arrondi",
        "de" to "Abgerundeter rechteckiger Play-Button", "it" to "Pulsante play rettangolare",
        "pt" to "Botão play retangular arredondado", "ru" to "Прямоугольная кнопка воспроизведения",
        "ja" to "角丸四角の再生ボタン", "zh" to "圆角矩形播放按钮",
        "ar" to "زر تشغيل مستطيل بحواف دائرية", "ko" to "둥근 사각형 재생 버튼"
    ),
    "monochrome_player_controls" to mapOf(
        "en" to "Monochrome controls", "tr" to "Tek renkli kontroller",
        "es" to "Controles monocromáticos", "fr" to "Contrôles monochromes",
        "de" to "Monochrome Steuerung", "it" to "Controlli monocromatici",
        "pt" to "Controles monocromáticos", "ru" to "Монохромные кнопки",
        "ja" to "モノクロ操作ボタン", "zh" to "单色控制按钮",
        "ar" to "أزرار تحكم أحادية اللون", "ko" to "모노크롬 컨트롤"
    ),
    "monochrome_player_controls_desc" to mapOf(
        "en" to "Adapt controls cleanly in black and white to background contrast",
        "tr" to "Arka plan kontrastına göre siyah-beyaz sade kontroller kullanır",
        "es" to "Adapta los botones en blanco y negro al contraste del fondo",
        "fr" to "Adapte les boutons en noir et blanc selon le contraste du fond",
        "de" to "Passt Tasten kontrastabhängig in Schwarzweiß an",
        "it" to "Adatta i controlli in bianco e nero al contrasto dello sfondo",
        "pt" to "Adapta os controles em preto e branco ao contraste do fundo",
        "ru" to "Адаптирует кнопки в чёрно-белом стиле под контраст фона",
        "ja" to "背景のコントラストに合わせてモノクロの操作ボタンを使用します",
        "zh" to "根据背景对比度使用黑白自适应控制按钮",
        "ar" to "تكوين أزرار بالأبيض والأسود تتكيف مع تباين الخلفية",
        "ko" to "배경 대비에 맞춰 흑백 모노크롬 버튼을 사용합니다"
    ),
    "background_section" to mapOf(
        "en" to "Background", "tr" to "Arka plan", "es" to "Fondo", "fr" to "Arrière-plan",
        "de" to "Hintergrund", "it" to "Sfondo", "pt" to "Fundo", "ru" to "Фон",
        "ja" to "背景", "zh" to "背景", "ar" to "الخلفية", "ko" to "배경"
    ),
    "player_background_style" to mapOf(
        "en" to "Player background style", "tr" to "Oynatıcı arka plan stili",
        "es" to "Estilo de fondo del reproductor", "fr" to "Style d'arrière-plan du lecteur",
        "de" to "Hintergrundstil", "it" to "Stile sfondo lettore",
        "pt" to "Estilo de fundo do reprodutor", "ru" to "Стиль фона плеера",
        "ja" to "プレーヤー背景スタイル", "zh" to "播放器背景样式",
        "ar" to "نمط خلفية المشغل", "ko" to "플레이어 배경 스타일"
    ),
    "blurred_artwork" to mapOf(
        "en" to "Blurred artwork", "tr" to "Bulanık kapak", "es" to "Carátula desenfocada",
        "fr" to "Pochette floue", "de" to "Unscharfes Cover", "it" to "Copertina sfocata",
        "pt" to "Capa desfocada", "ru" to "Размытая обложка",
        "ja" to "ぼかしアートワーク", "zh" to "模糊封面", "ar" to "غلاف ضبابي", "ko" to "흐린 앨범 아트"
    ),
    "background_solid" to mapOf(
        "en" to "Solid", "tr" to "Düz renk", "es" to "Sólido", "fr" to "Uni",
        "de" to "Einfarbig", "it" to "Tinta unita", "pt" to "Sólido", "ru" to "Сплошной",
        "ja" to "単色", "zh" to "纯色", "ar" to "لون ثابت", "ko" to "단색"
    ),
    "background_gradient" to mapOf(
        "en" to "Gradient", "tr" to "Gradyan", "es" to "Degradado", "fr" to "Dégradé",
        "de" to "Farbverlauf", "it" to "Sfumato", "pt" to "Gradiente", "ru" to "Градиент",
        "ja" to "グラデーション", "zh" to "渐变", "ar" to "تدرج لوني", "ko" to "그라데이션"
    ),
    "animated_gradient" to mapOf(
        "en" to "Animated gradient", "tr" to "Animasyonlu gradyan",
        "es" to "Degradado animado", "fr" to "Dégradé animé",
        "de" to "Animierter Verlauf", "it" to "Sfumato animato",
        "pt" to "Gradiente animado", "ru" to "Анимированный градиент",
        "ja" to "アニメーション背景", "zh" to "动态渐变", "ar" to "تدرج متحرك", "ko" to "애니메이션 그라데이션"
    ),
    "background_liquid" to mapOf(
        "en" to "Liquid", "tr" to "Akışkan (Liquid)", "es" to "Líquido", "fr" to "Liquide",
        "de" to "Flüssig", "it" to "Liquido", "pt" to "Líquido", "ru" to "Жидкий",
        "ja" to "リキッド", "zh" to "流体背景", "ar" to "خلفية سائلة", "ko" to "리퀴드"
    ),
    "progress_bar" to mapOf(
        "en" to "Progress bar", "tr" to "İlerleme çubuğu", "es" to "Barra de progreso",
        "fr" to "Barre de progression", "de" to "Fortschrittsbalken", "it" to "Barra di avanzamento",
        "pt" to "Barra de progresso", "ru" to "Шкала прогресса",
        "ja" to "プログレスバー", "zh" to "进度条", "ar" to "شريط التقدم", "ko" to "진행 막대"
    ),
    "slider_style" to mapOf(
        "en" to "Slider style", "tr" to "İlerleme çubuğu stili", "es" to "Estilo de barra",
        "fr" to "Style du curseur", "de" to "Regler-Stil", "it" to "Stile cursore",
        "pt" to "Estilo da barra", "ru" to "Стиль ползунка",
        "ja" to "スライダースタイル", "zh" to "进度条样式", "ar" to "نمط الشريط", "ko" to "슬라이더 스타일"
    ),
    "slider_default" to mapOf(
        "en" to "Default", "tr" to "Varsayılan", "es" to "Predeterminado", "fr" to "Par défaut",
        "de" to "Standard", "it" to "Predefinito", "pt" to "Padrão", "ru" to "Стандартный",
        "ja" to "標準", "zh" to "默认", "ar" to "افتراضي", "ko" to "기본"
    ),
    "slider_wavy" to mapOf(
        "en" to "Wavy", "tr" to "Dalgalı (Wavy)", "es" to "Ondulado", "fr" to "Ondulé",
        "de" to "Wellig", "it" to "Ondulato", "pt" to "Ondulado", "ru" to "Волнистый",
        "ja" to "ウェービー", "zh" to "波浪", "ar" to "متموج", "ko" to "웨이브"
    ),
    "slider_squiggly" to mapOf(
        "en" to "Squiggly", "tr" to "Kıvrımlı (Squiggly)", "es" to "Serpenteante", "fr" to "Sinueux",
        "de" to "Geschwungen", "it" to "Sinusoide", "pt" to "Sinuoso", "ru" to "Змейка",
        "ja" to "スキグリー", "zh" to "蜿蜒波纹", "ar" to "متعرج", "ko" to "물결선"
    ),
    "slider_slim" to mapOf(
        "en" to "Slim line", "tr" to "İnce çizgi", "es" to "Línea delgada", "fr" to "Ligne fine",
        "de" to "Dünne Linie", "it" to "Linea sottile", "pt" to "Linha fina", "ru" to "Тонкая линия",
        "ja" to "スリムライン", "zh" to "细线", "ar" to "خط نحيف", "ko" to "슬림 라인"
    ),
    "slider_waveform" to mapOf(
        "en" to "Audio waveform", "tr" to "Ses dalgası", "es" to "Forma de onda",
        "fr" to "Forme d'onde", "de" to "Wellenform", "it" to "Forma d'onda",
        "pt" to "Forma de onda", "ru" to "Звуковая волна",
        "ja" to "波形バー", "zh" to "音频波形", "ar" to "موجة صوتية", "ko" to "오디오 파형"
    ),
    "slider_track_thickness" to mapOf(
        "en" to "Track thickness", "tr" to "Çubuk kalınlığı", "es" to "Grosor de barra",
        "fr" to "Épaisseur de la barre", "de" to "Balkendicke", "it" to "Spessore barra",
        "pt" to "Espessura da barra", "ru" to "Толщина шкалы",
        "ja" to "バーの太さ", "zh" to "轨道粗细", "ar" to "سمك الشريط", "ko" to "트랙 두께"
    ),
    "song_gestures" to mapOf(
        "en" to "Gestures", "tr" to "Hareketler", "es" to "Gestos", "fr" to "Gestes",
        "de" to "Gesten", "it" to "Gesti", "pt" to "Gestos", "ru" to "Жесты",
        "ja" to "ジェスチャー", "zh" to "手势", "ar" to "الإيماءات", "ko" to "제스처"
    ),
    "enable_swipe_to_change_track" to mapOf(
        "en" to "Swipe artwork to change track", "tr" to "Kapağı kaydırarak şarkı değiştir",
        "es" to "Deslizar carátula para cambiar", "fr" to "Glisser la pochette pour changer",
        "de" to "Cover wischen für Titelwechsel", "it" to "Scorri copertina per cambiare brano",
        "pt" to "Deslizar capa para trocar faixa", "ru" to "Свайп по обложке для смены трека",
        "ja" to "ジャケットをスワイプして曲変更", "zh" to "滑动封面切换歌曲",
        "ar" to "اسحب الغلاف لتغيير الأغنية", "ko" to "앨범 아트를 밀어서 트랙 변경"
    ),
    "swipe_sensitivity" to mapOf(
        "en" to "Swipe sensitivity", "tr" to "Kaydırma hassasiyeti", "es" to "Sensibilidad de deslizamiento",
        "fr" to "Sensibilité du glissement", "de" to "Wischempfindlichkeit", "it" to "Sensibilità scorrimento",
        "pt" to "Sensibilidade do deslize", "ru" to "Чувствительность свайпа",
        "ja" to "スワイプ感度", "zh" to "滑动灵敏度", "ar" to "حساسية السحب", "ko" to "스와이프 민감도"
    ),
    "seek_duration" to mapOf(
        "en" to "Double-tap seek duration", "tr" to "Çift dokunuş sarma süresi",
        "es" to "Duración de salto doble toque", "fr" to "Durée du saut par double tap",
        "de" to "Sprungdauer bei Doppeltipp", "it" to "Durata salto doppio tocco",
        "pt" to "Duração do avanço por toque duplo", "ru" to "Шаг перемотки двойным касанием",
        "ja" to "ダブルタップのシーク間隔", "zh" to "双击快进/快退时长",
        "ar" to "مدة التخطي بالنقر المزدوج", "ko" to "두 번 탭 탐색 시간"
    ),
    "seek_seconds_addup" to mapOf(
        "en" to "Progressive seek multiplier", "tr" to "Kademeli sarma çarpanı",
        "es" to "Salto progresivo", "fr" to "Saut progressif",
        "de" to "Progressives Springen", "it" to "Salto progressivo",
        "pt" to "Avanço progressivo", "ru" to "Прогрессивная перемотка",
        "ja" to "連続タップで段階的シーク", "zh" to "连续双击递增快进",
        "ar" to "مضاعفة التخطي التدريجي", "ko" to "연속 탭 탐색 배율 증가"
    ),
    "seek_seconds_addup_desc" to mapOf(
        "en" to "Rapid consecutive double-taps multiply the seek step",
        "tr" to "Peş peşe çift dokunuşlarda atlama süresini artırır",
        "es" to "Toques seguidos aumentan el salto",
        "fr" to "Les doubles taps rapides multiplient la durée",
        "de" to "Schnelles mehrfaches Tippen vergrößert den Sprung",
        "it" to "Tocchi rapidi consecutivi aumentano il salto",
        "pt" to "Toques rápidos consecutivos ampliam o salto",
        "ru" to "Быстрые повторные нажатия увеличивают шаг перемотки",
        "ja" to "素早い連続ダブルタップでシーク幅が倍増します",
        "zh" to "快速连续双击将成倍增加跳转时长",
        "ar" to "النقر المزدوج المتتالي يضاعف مدة القفز",
        "ko" to "빠르게 연속 두 번 탭하면 탐색 시간이 배수로 늘어납니다"
    ),
    "lyrics_show_on_player" to mapOf(
        "en" to "Show active lyrics line in player", "tr" to "Oynatıcıda aktif şarkı sözünü göster",
        "es" to "Mostrar letra activa en el reproductor", "fr" to "Afficher la ligne active dans le lecteur",
        "de" to "Aktive Textzeile im Player anzeigen", "it" to "Mostra riga attiva nel lettore",
        "pt" to "Mostrar verso ativo no reprodutor", "ru" to "Текущая строка текста в плеере",
        "ja" to "プレーヤーに歌詞を表示", "zh" to "在播放器显示当前歌词",
        "ar" to "عرض سطر الكلمات النشط في المشغل", "ko" to "플레이어에 현재 가사 줄 표시"
    ),
    "lyrics_active_above_artwork" to mapOf(
        "en" to "Active lyric above artwork", "tr" to "Aktif söz kapağın üstünde",
        "es" to "Letra activa sobre la carátula", "fr" to "Parole active au-dessus de la pochette",
        "de" to "Aktiver Text über dem Cover", "it" to "Testo attivo sopra la copertina",
        "pt" to "Verso ativo acima da capa", "ru" to "Строка текста над обложкой",
        "ja" to "アートワークの上に歌詞を配置", "zh" to "当前歌词位于封面上方",
        "ar" to "الكلمات النشطة أعلى الغلاف", "ko" to "앨범 아트 위에 현재 가사 표시"
    ),
    "keep_screen_never" to mapOf(
        "en" to "Off", "tr" to "Kapalı", "es" to "Desactivado", "fr" to "Désactivé",
        "de" to "Aus", "it" to "Spento", "pt" to "Desligado", "ru" to "Выкл.",
        "ja" to "オフ", "zh" to "关闭", "ar" to "إيقاف", "ko" to "끄기"
    ),
    "keep_screen_both" to mapOf(
        "en" to "Player & Lyrics", "tr" to "Oynatıcı ve Sözler", "es" to "Reproductor y letras",
        "fr" to "Lecteur et paroles", "de" to "Player & Liedtexte", "it" to "Lettore e testi",
        "pt" to "Reprodutor e letras", "ru" to "Плеер и текст",
        "ja" to "プレーヤーと歌詞", "zh" to "播放器与歌词", "ar" to "المشغل والكلمات", "ko" to "플레이어 및 가사"
    ),
    "reset_default" to mapOf(
        "en" to "Reset", "tr" to "Sıfırla", "es" to "Restablecer", "fr" to "Réinitialiser",
        "de" to "Zurücksetzen", "it" to "Ripristina", "pt" to "Redefinir", "ru" to "Сбросить",
        "ja" to "リセット", "zh" to "重置", "ar" to "إعادة ضبط", "ko" to "초기화"
    ),
    "seconds_short" to mapOf(
        "en" to "%ds", "tr" to "%dsn", "es" to "%ds", "fr" to "%ds",
        "de" to "%ds", "it" to "%ds", "pt" to "%ds", "ru" to "%dс",
        "ja" to "%d秒", "zh" to "%d秒", "ar" to "%dث", "ko" to "%d초"
    ),
    "dp_value" to mapOf(
        "en" to "%d dp", "tr" to "%d dp", "es" to "%d dp", "fr" to "%d dp",
        "de" to "%d dp", "it" to "%d dp", "pt" to "%d dp", "ru" to "%d dp",
        "ja" to "%d dp", "zh" to "%d dp", "ar" to "%d dp", "ko" to "%d dp"
    ),
    "canvas_enabled" to mapOf(
        "en" to "Video Canvas background",
        "tr" to "Video klip arka planı (Canvas)",
        "es" to "Fondo de video (Canvas)",
        "fr" to "Arrière-plan vidéo (Canvas)",
        "de" to "Video-Canvas-Hintergrund",
        "it" to "Sfondo video (Canvas)",
        "pt" to "Fundo de vídeo (Canvas)",
        "ru" to "Видеофон (Canvas)",
        "ja" to "背景ビデオクリップ (Canvas)",
        "zh" to "动态视频背景 (Canvas)",
        "ar" to "خلفية فيديو متحركة (Canvas)",
        "ko" to "비디오 캔버스 배경"
    ),
    "canvas_enabled_desc" to mapOf(
        "en" to "Play silent looping video clips behind the full-screen player",
        "tr" to "Tam ekran oynatıcı arkasında sessiz döngülü klipler oynatır",
        "es" to "Reproduce clips en bucle sin sonido tras el reproductor",
        "fr" to "Lit des clips en boucle muets derrière le lecteur plein écran",
        "de" to "Spielt stumme Videoclips in Endlosschleife im Player ab",
        "it" to "Riproduce clip video silenziose in loop dietro il lettore",
        "pt" to "Reproduz clipes em loop silencioso atrás do reprodutor",
        "ru" to "Показывает беззвучные зацикленные клипы на фоне плеера",
        "ja" to "フルスクリーン再生の背後に無音ループ動画を再生します",
        "zh" to "在全屏播放器背后静音循环播放背景视频片段",
        "ar" to "تشغيل مقاطع فيديو صامتة ومتكررة خلف مشغل ملء الشاشة",
        "ko" to "전체 화면 플레이어 배경에서 무음 반복 비디오 클립을 재생합니다"
    ),
    "canvas_online_enabled" to mapOf(
        "en" to "Auto-fetch online clips",
        "tr" to "Çevrim içi klipleri otomatik bul",
        "es" to "Buscar clips en línea automáticamente",
        "fr" to "Rechercher les clips en ligne",
        "de" to "Clips automatisch online laden",
        "it" to "Cerca clip online automaticamente",
        "pt" to "Buscar clipes online automaticamente",
        "ru" to "Автопоиск клипов в сети",
        "ja" to "オンラインクリップを自動取得",
        "zh" to "自动获取在线动态视频",
        "ar" to "جلب المقاطع تلقائيا عبر الإنترنت",
        "ko" to "온라인 클립 자동 불러오기"
    ),
    "canvas_online_enabled_desc" to mapOf(
        "en" to "Download motion covers and Canvas loops for matching tracks",
        "tr" to "Eşleşen şarkılar için hareketli kapak ve Canvas kliplerini getirir",
        "es" to "Obtiene portadas animadas y bucles Canvas para canciones compatibles",
        "fr" to "Télécharge les pochettes animées pour les titres correspondants",
        "de" to "Lädt animierte Cover und Canvas-Loops für passende Titel",
        "it" to "Scarica copertine animate e loop Canvas per i brani trovati",
        "pt" to "Baixa capas animadas e loops Canvas para faixas compatíveis",
        "ru" to "Загружает анимированные обложки и Canvas для совпавших треков",
        "ja" to "一致する曲のモーションカバーやCanvasを取得します",
        "zh" to "为匹配歌曲加载动态封面与 Canvas 短片",
        "ar" to "تنزيل الأغلفة المتحركة ومقاطع Canvas للأغاني المطابقة",
        "ko" to "일치하는 트랙의 모션 커버와 캔버스를 자동으로 찾습니다"
    ),
    "canvas_disable_mobile_data" to mapOf(
        "en" to "Wi-Fi only for online clips",
        "tr" to "Çevrim içi klipleri yalnızca Wi-Fi ile yükle",
        "es" to "Solo Wi-Fi para clips en línea",
        "fr" to "Wi-Fi uniquement pour les clips",
        "de" to "Online-Clips nur über WLAN",
        "it" to "Solo Wi-Fi per clip online",
        "pt" to "Apenas Wi-Fi para clipes online",
        "ru" to "Загружать клипы только по Wi-Fi",
        "ja" to "オンラインクリップは Wi-Fi のみ",
        "zh" to "仅在 Wi-Fi 下加载在线视频",
        "ar" to "تشغيل المقاطع عبر شبكة Wi-Fi فقط",
        "ko" to "온라인 클립은 Wi-Fi에서만 사용"
    ),
    "canvas_disable_mobile_data_desc" to mapOf(
        "en" to "Pause online Canvas downloads while on cellular data",
        "tr" to "Mobil veri bağlantısında çevrim içi klip indirmeyi duraklatır",
        "es" to "Pausa las descargas en línea al usar datos móviles",
        "fr" to "Suspend le chargement des clips sur réseau mobile",
        "de" to "Pausiert Online-Canvas-Ladevorgänge über Mobilfunk",
        "it" to "Sospende i download video su rete dati mobile",
        "pt" to "Pausa downloads de vídeo ao usar dados móveis",
        "ru" to "Не загружать онлайн-клипы в мобильной сети",
        "ja" to "モバイル通信時はオンラインクリップを停止します",
        "zh" to "使用移动网络时暂停在线动态视频加载",
        "ar" to "إيقاف تنزيل المقاطع عبر الإنترنت عند استخدام بيانات الهاتف",
        "ko" to "모바일 데이터 사용 시 온라인 클립을 일시 중지합니다"
    ),
    "canvas_clear_cache" to mapOf(
        "en" to "Clear Canvas video cache",
        "tr" to "Canvas video önbelleğini temizle",
        "es" to "Limpiar caché de video Canvas",
        "fr" to "Vider le cache vidéo Canvas",
        "de" to "Canvas-Video-Cache leeren",
        "it" to "Svuota cache video Canvas",
        "pt" to "Limpar cache de vídeo Canvas",
        "ru" to "Очистить кэш видео Canvas",
        "ja" to "Canvas 動画キャッシュを削除",
        "zh" to "清除 Canvas 视频缓存",
        "ar" to "مسح ذاكرة التخزين المؤقت لمقاطع Canvas",
        "ko" to "캔버스 비디오 캐시 지우기"
    ),
    "canvas_clear_cache_desc" to mapOf(
        "en" to "Keep your custom picked local clips, remove cached online streams",
        "tr" to "Özel seçtiğiniz klipleri korur, önbellekteki çevrim içi akışları siler",
        "es" to "Conserva tus clips locales y elimina los flujos en caché",
        "fr" to "Conserve vos clips locaux et supprime les flux en cache",
        "de" to "Behält lokale Clips und löscht zwischengespeicherte Streams",
        "it" to "Mantiene le clip locali e rimuove gli stream in cache",
        "pt" to "Mantém seus clipes locais e remove fluxos em cache",
        "ru" to "Сохраняет выбранные вами клипы, удаляя сетевой кэш",
        "ja" to "選択したローカル動画は保持し、オンラインキャッシュのみ削除します",
        "zh" to "保留本地自选短片，仅清除在线视频缓存",
        "ar" to "يحتفظ بمقاطعك المحلية ويزيل البث المخزن مؤقتا",
        "ko" to "직접 선택한 로컬 클립은 유지하고 온라인 캐시만 지웁니다"
    ),
    "canvas_cache_cleared" to mapOf(
        "en" to "Canvas cache cleared",
        "tr" to "Canvas önbelleği temizlendi",
        "es" to "Caché de Canvas borrada",
        "fr" to "Cache Canvas vidé",
        "de" to "Canvas-Cache geleert",
        "it" to "Cache Canvas svuotata",
        "pt" to "Cache do Canvas limpo",
        "ru" to "Кэш Canvas очищен",
        "ja" to "Canvas キャッシュを削除しました",
        "zh" to "已清除 Canvas 缓存",
        "ar" to "تم مسح ذاكرة Canvas المؤقتة",
        "ko" to "캔버스 캐시를 비웠습니다"
    ),
    "canvas_pick_clip" to mapOf(
        "en" to "Set background video clip",
        "tr" to "Arka plan klibi seç",
        "es" to "Elegir clip de fondo",
        "fr" to "Choisir un clip vidéo",
        "de" to "Hintergrund-Videoclip wählen",
        "it" to "Scegli clip di sfondo",
        "pt" to "Escolher clipe de fundo",
        "ru" to "Выбрать видео для фона",
        "ja" to "背景ビデオを選択",
        "zh" to "选择背景视频短片",
        "ar" to "تعيين مقطع فيديو للخلفية",
        "ko" to "배경 비디오 클립 설정"
    ),
    "canvas_custom_active" to mapOf(
        "en" to "Custom",
        "tr" to "Özel klip",
        "es" to "Propio",
        "fr" to "Perso",
        "de" to "Eigener",
        "it" to "Personale",
        "pt" to "Próprio",
        "ru" to "Свой",
        "ja" to "カスタム",
        "zh" to "已自选",
        "ar" to "مخصص",
        "ko" to "사용자 지정"
    ),
    "canvas_remove_clip" to mapOf(
        "en" to "Remove custom clip",
        "tr" to "Özel klibi kaldır",
        "es" to "Quitar clip propio",
        "fr" to "Supprimer le clip personnalisé",
        "de" to "Eigenen Clip entfernen",
        "it" to "Rimuovi clip personalizzata",
        "pt" to "Remover clipe próprio",
        "ru" to "Удалить свой клип",
        "ja" to "カスタムクリップを削除",
        "zh" to "移除自选短片",
        "ar" to "إزالة المقطع المخصص",
        "ko" to "사용자 클립 제거"
    ),
    "canvas_show_for_song" to mapOf(
        "en" to "Show Canvas for this track",
        "tr" to "Bu şarkıda Canvas'ı göster",
        "es" to "Mostrar Canvas en esta canción",
        "fr" to "Afficher le Canvas pour ce titre",
        "de" to "Canvas für diesen Titel zeigen",
        "it" to "Mostra Canvas per questo brano",
        "pt" to "Mostrar Canvas nesta faixa",
        "ru" to "Показывать Canvas для трека",
        "ja" to "この曲で Canvas を表示",
        "zh" to "为此歌曲显示 Canvas",
        "ar" to "إظهار Canvas لهذه الأغنية",
        "ko" to "이 트랙의 캔버스 표시"
    ),
    "canvas_hide_for_song" to mapOf(
        "en" to "Hide Canvas for this track",
        "tr" to "Bu şarkıda Canvas'ı gizle",
        "es" to "Ocultar Canvas en esta canción",
        "fr" to "Masquer le Canvas pour ce titre",
        "de" to "Canvas für diesen Titel ausblenden",
        "it" to "Nascondi Canvas per questo brano",
        "pt" to "Ocultar Canvas nesta faixa",
        "ru" to "Скрыть Canvas для трека",
        "ja" to "この曲で Canvas を隠す",
        "zh" to "为此歌曲隐藏 Canvas",
        "ar" to "إخفاء Canvas لهذه الأغنية",
        "ko" to "이 트랙의 캔버스 숨기기"
    ),
    "canvas_clip_saved" to mapOf(
        "en" to "Background video clip applied",
        "tr" to "Arka plan video klibi ayarlandı",
        "es" to "Clip de fondo aplicado",
        "fr" to "Clip vidéo appliqué",
        "de" to "Hintergrund-Videoclip übernommen",
        "it" to "Clip video applicata",
        "pt" to "Clipe de vídeo aplicado",
        "ru" to "Видеоклип установлен на фон",
        "ja" to "背景ビデオを設定しました",
        "zh" to "已设置背景视频短片",
        "ar" to "تم تعيين مقطع الفيديو للخلفية",
        "ko" to "배경 비디오 클립이 적용되었습니다"
    ),
    "canvas_clip_removed" to mapOf(
        "en" to "Custom clip removed",
        "tr" to "Özel klip kaldırıldı",
        "es" to "Clip propio eliminado",
        "fr" to "Clip personnalisé supprimé",
        "de" to "Eigener Clip entfernt",
        "it" to "Clip rimossa",
        "pt" to "Clipe removido",
        "ru" to "Свой клип удален",
        "ja" to "カスタムクリップを削除しました",
        "zh" to "已移除自选短片",
        "ar" to "تمت إزالة المقطع المخصص",
        "ko" to "사용자 클립이 제거되었습니다"
    ),
    "canvas_clip_error" to mapOf(
        "en" to "Could not read video clip (max 120 MB)",
        "tr" to "Video klibi okunamadı (en fazla 120 MB)",
        "es" to "No se pudo leer el clip (máx. 120 MB)",
        "fr" to "Impossible de lire le clip (max 120 Mo)",
        "de" to "Videoclip nicht lesbar (max. 120 MB)",
        "it" to "Impossibile leggere la clip (max 120 MB)",
        "pt" to "Não foi possível ler o clipe (máx. 120 MB)",
        "ru" to "Не удалось прочитать клип (макс. 120 МБ)",
        "ja" to "動画を読み込めませんでした (最大 120 MB)",
        "zh" to "无法读取视频短片（最大 120 MB）",
        "ar" to "تعذر قراءة مقطع الفيديو (الحد الأقصى 120 ميغابايت)",
        "ko" to "비디오 클립을 읽을 수 없습니다 (최대 120MB)"
    ),
    "canvas_auto_scan" to mapOf(
        "en" to "Auto-scan library on Wi-Fi",
        "tr" to "Wi-Fi üzerinde otomatik klip bul",
        "es" to "Buscar clips automáticamente en Wi-Fi",
        "fr" to "Recherche auto des clips en Wi-Fi",
        "de" to "Bibliothek per WLAN automatisch scannen",
        "it" to "Ricerca automatica clip su Wi-Fi",
        "pt" to "Buscar clipes no Wi-Fi automaticamente",
        "ru" to "Автопоиск клипов в фоновом режиме по Wi-Fi",
        "ja" to "Wi-Fi 接続時に自動でクリップ検索",
        "zh" to "Wi-Fi 下自动检索曲库动态视频",
        "ar" to "بحث تلقائي عن المقاطع عبر Wi-Fi",
        "ko" to "Wi-Fi에서 라이브러리 클립 자동 검색"
    ),
    "canvas_auto_scan_desc" to mapOf(
        "en" to "Pre-fetch Spotify Canvas and motion covers when library loads",
        "tr" to "Kitaplık yüklendiğinde şarkılar için arka planda klip arar ve hazırlar",
        "es" to "Obtiene Canvas y portadas animadas al cargar la biblioteca",
        "fr" to "Précharge les Canvas Spotify et pochettes animées au chargement",
        "de" to "Lädt Canvas und animierte Cover beim Laden im Hintergrund vor",
        "it" to "Precarica Spotify Canvas e copertine animate all'apertura",
        "pt" to "Obtém Spotify Canvas e capas animadas ao carregar a biblioteca",
        "ru" to "Загружает Canvas и живые обложки при открытии медиатеки",
        "ja" to "ライブラリ読込時に Spotify Canvas と動画カバーを先読みします",
        "zh" to "加载曲库时在后台预获取 Spotify Canvas 与动态封面",
        "ar" to "تحميل مقاطع Canvas والأغلفة المتحركة مسبقا عند فتح المكتبة",
        "ko" to "라이브러리 로드 시 백그라운드에서 클립을 미리 찾아 둡니다"
    ),
    "canvas_scan_library" to mapOf(
        "en" to "Find clips for library now",
        "tr" to "Kitaplık için klipleri şimdi bul",
        "es" to "Buscar clips para la biblioteca ahora",
        "fr" to "Rechercher les clips de la bibliothèque",
        "de" to "Clips jetzt für Bibliothek suchen",
        "it" to "Cerca clip per la libreria ora",
        "pt" to "Procurar clipes para a biblioteca agora",
        "ru" to "Найти клипы для медиатеки сейчас",
        "ja" to "ライブラリのクリップを今すぐ検索",
        "zh" to "立即为曲库查找动态视频",
        "ar" to "البحث عن مقاطع للمكتبة الآن",
        "ko" to "지금 라이브러리의 클립 찾기"
    ),
    "canvas_scan_library_desc" to mapOf(
        "en" to "Match Spotify Canvas and Apple motion covers across your songs",
        "tr" to "Şarkılarınız için Spotify Canvas ve hareketli kapakları otomatik eşler",
        "es" to "Empareja Canvas de Spotify y portadas animadas en tus canciones",
        "fr" to "Associe Canvas Spotify et pochettes animées à vos titres",
        "de" to "Ordnet Spotify-Canvas und animierte Cover deinen Titeln zu",
        "it" to "Associa Canvas Spotify e copertine animate ai tuoi brani",
        "pt" to "Associa Spotify Canvas e capas animadas às suas músicas",
        "ru" to "Подбирает Spotify Canvas и анимированные обложки для треков",
        "ja" to "曲に合わせて Canvas やモーションカバーを自動で関連付けます",
        "zh" to "自动为歌曲匹配 Spotify Canvas 与动态封面",
        "ar" to "مطابقة مقاطع Spotify Canvas والأغلفة المتحركة لأغانيك",
        "ko" to "보유한 곡에 맞는 Spotify Canvas와 모션 커버를 자동으로 매칭합니다"
    ),
    "canvas_scan_running" to mapOf(
        "en" to "Searching clips in background... Tap to stop",
        "tr" to "Klipler arka planda taranıyor... Durdurmak için dokunun",
        "es" to "Buscando clips en segundo plano... Toca para detener",
        "fr" to "Recherche des clips en cours... Appuyez pour arrêter",
        "de" to "Suche läuft im Hintergrund... Tippen zum Beenden",
        "it" to "Ricerca clip in corso... Tocca per fermare",
        "pt" to "Procurando clipes em segundo plano... Toque para parar",
        "ru" to "Идет поиск клипов... Нажмите, чтобы остановить",
        "ja" to "バックグラウンドで検索中... タップで停止",
        "zh" to "正在后台检索视频... 点按即可停止",
        "ar" to "جار البحث عن المقاطع في الخلفية... اضغط للإيقاف",
        "ko" to "백그라운드에서 클립 검색 중... 탭하여 중지"
    ),
    "canvas_scan_stop" to mapOf(
        "en" to "Stop clip scan",
        "tr" to "Klip taramasını durdur",
        "es" to "Detener búsqueda",
        "fr" to "Arrêter l'analyse",
        "de" to "Clip-Suche stoppen",
        "it" to "Ferma scansione clip",
        "pt" to "Parar busca de clipes",
        "ru" to "Остановить поиск клипов",
        "ja" to "クリップ検索を停止",
        "zh" to "停止检索",
        "ar" to "إيقاف البحث",
        "ko" to "클립 검색 중지"
    ),
    "canvas_scan_empty" to mapOf(
        "en" to "No songs available in library",
        "tr" to "Kitaplıkta taranacak şarkı yok",
        "es" to "No hay canciones para analizar",
        "fr" to "Aucun titre à analyser",
        "de" to "Keine Titel in der Bibliothek",
        "it" to "Nessun brano da scansionare",
        "pt" to "Nenhuma música na biblioteca",
        "ru" to "В медиатеке нет треков для поиска",
        "ja" to "スキャンできる曲がありません",
        "zh" to "曲库中没有可检索的歌曲",
        "ar" to "لا توجد أغان متاحة للبحث",
        "ko" to "검색할 노래가 라이브러리에 없습니다"
    ),
    "canvas_search_online" to mapOf(
        "en" to "Search online Canvas clip",
        "tr" to "Çevrim içi klip ara",
        "es" to "Buscar clip en línea",
        "fr" to "Rechercher un clip en ligne",
        "de" to "Online-Clip suchen",
        "it" to "Cerca clip online",
        "pt" to "Buscar clipe online",
        "ru" to "Найти онлайн-клип",
        "ja" to "オンラインクリップを検索",
        "zh" to "搜索在线动态视频",
        "ar" to "البحث عن مقطع عبر الإنترنت",
        "ko" to "온라인 캔버스 클립 검색"
    ),
    "canvas_online_not_found" to mapOf(
        "en" to "No online Canvas clip found for this track",
        "tr" to "Bu şarkı için çevrim içi klip bulunamadı",
        "es" to "No se encontró un clip en línea para esta canción",
        "fr" to "Aucun clip en ligne trouvé pour ce titre",
        "de" to "Kein Online-Clip für diesen Titel gefunden",
        "it" to "Nessuna clip trovata online per questo brano",
        "pt" to "Nenhum clipe encontrado para esta faixa",
        "ru" to "Онлайн-клип для этого трека не найден",
        "ja" to "この曲のオンラインクリップは見つかりませんでした",
        "zh" to "未找到该歌曲的在线动态视频",
        "ar" to "لم يتم العثور على مقطع لهذه الأغنية",
        "ko" to "이 트랙의 온라인 클립을 찾을 수 없습니다"
    )
)

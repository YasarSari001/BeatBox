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
    )
)

package com.blackstack.beatbox.i18n

/**
 * 12-language strings for Session 1 features:
 * 1) Offline AI DJ / Mood & BPM Auto-Mixes
 * 2) DJ Crossfade Curves & Silence Trimmer
 * 3) 10-Band EQ, Preamp, Bass/Virtualizer, L/R Balance & AutoEQ Device Profiles
 * 4) Live One-Tap Lyrics Translation
 *
 * Kept separate from ExtraTranslations.kt to stay well below the JVM 64KB <clinit> limit.
 */
internal val djAndAudioTranslations: Map<String, Map<String, String>> = mapOf(
    // --- Feature 1: Offline AI DJ & Mood Mixes ---
    "ai_dj_mixes" to mapOf(
        "en" to "AI DJ Mood Mixes", "tr" to "AI DJ Ruh Hali Mixleri", "es" to "Mezclas AI DJ",
        "fr" to "Mix AI DJ", "de" to "KI-DJ-Mixe", "it" to "Mix AI DJ",
        "pt" to "Mixes AI DJ", "ru" to "AI DJ миксы", "ja" to "AI DJムードミックス",
        "zh" to "AI DJ情绪混音", "ar" to "ميكسات AI DJ", "ko" to "AI DJ 무드 믹스",
    ),
    "ai_dj_recommended" to mapOf(
        "en" to "Recommended Now", "tr" to "Şu An Önerilen", "es" to "Recomendado ahora",
        "fr" to "Recommandé maintenant", "de" to "Jetzt empfohlen", "it" to "Consigliato ora",
        "pt" to "Recomendado agora", "ru" to "Рекомендуем сейчас", "ja" to "今のおすすめ",
        "zh" to "当前推荐", "ar" to "موصى به الآن", "ko" to "지금 추천",
    ),
    "mood_focus" to mapOf(
        "en" to "Focus", "tr" to "Odaklan", "es" to "Enfoque",
        "fr" to "Concentration", "de" to "Fokus", "it" to "Focus",
        "pt" to "Foco", "ru" to "Фокус", "ja" to "集中",
        "zh" to "专注", "ar" to "تركيز", "ko" to "집중",
    ),
    "mood_focus_desc" to mapOf(
        "en" to "Steady tempo for deep work", "tr" to "Derin çalışma için dengeli tempo",
        "es" to "Ritmo estable para concentrarse", "fr" to "Tempo stable pour travailler",
        "de" to "Ruhiges Tempo zum Arbeiten", "it" to "Tempo costante per lavorare",
        "pt" to "Ritmo constante para focar", "ru" to "Ровный темп для работы",
        "ja" to "集中作業向けの安定したテンポ", "zh" to "适合深度专注的平稳节奏",
        "ar" to "إيقاع ثابت للعمل العميق", "ko" to "깊은 집중을 위한 안정적 템포",
    ),
    "mood_workout" to mapOf(
        "en" to "Workout", "tr" to "Spor & Tempo", "es" to "Entreno",
        "fr" to "Sport", "de" to "Workout", "it" to "Allenamento",
        "pt" to "Treino", "ru" to "Тренировка", "ja" to "ワークアウト",
        "zh" to "运动燃脂", "ar" to "تمرين", "ko" to "운동",
    ),
    "mood_workout_desc" to mapOf(
        "en" to "High BPM & peak energy flow", "tr" to "Yüksek BPM ve maksimum enerji",
        "es" to "Alto BPM y máxima energía", "fr" to "BPM élevé et haute énergie",
        "de" to "Hohe BPM und maximale Energie", "it" to "BPM alti e massima energia",
        "pt" to "BPM alto e energia máxima", "ru" to "Высокий BPM и максимум энергии",
        "ja" to "高BPMでピークエネルギー", "zh" to "高BPM与巅峰能量节奏",
        "ar" to "إيقاع سريع وطاقة عالية", "ko" to "높은 BPM과 최고 에너지",
    ),
    "mood_night_chill" to mapOf(
        "en" to "Night Chill", "tr" to "Gece Modu", "es" to "Noche Chill",
        "fr" to "Nuit Calme", "de" to "Nacht Chill", "it" to "Notte Chill",
        "pt" to "Noite Chill", "ru" to "Ночной чилл", "ja" to "ナイトチル",
        "zh" to "夜晚放松", "ar" to "هدوء الليل", "ko" to "밤 감성",
    ),
    "mood_night_chill_desc" to mapOf(
        "en" to "Soft grooves to wind down", "tr" to "Günü bitirmek için sakin ritimler",
        "es" to "Ritmos suaves para descansar", "fr" to "Sons doux pour se détendre",
        "de" to "Sanfte Klänge zum Abschalten", "it" to "Ritmi morbidi per rilassarsi",
        "pt" to "Batidas suaves para relaxar", "ru" to "Мягкие треки для отдыха",
        "ja" to "心を落ち着ける柔らかな音", "zh" to "舒缓旋律伴你放松入眠",
        "ar" to "أنغام هادئة للاسترخاء", "ko" to "하루를 마무리하는 잔잔한 곡",
    ),
    "mood_energy_boost" to mapOf(
        "en" to "Energy Boost", "tr" to "Enerji Patlaması", "es" to "Impulso",
        "fr" to "Boost d'énergie", "de" to "Energieschub", "it" to "Carica",
        "pt" to "Energia", "ru" to "Заряд энергии", "ja" to "エナジーブースト",
        "zh" to "活力唤醒", "ar" to "دفعة طاقة", "ko" to "에너지 부스트",
    ),
    "mood_energy_boost_desc" to mapOf(
        "en" to "Upbeat tracks to lift your mood", "tr" to "Modunu yükselten canlı parçalar",
        "es" to "Canciones alegres para animarte", "fr" to "Titres rythmés pour la bonne humeur",
        "de" to "Lebhafte Tracks für gute Laune", "it" to "Brani vivaci per darti la carica",
        "pt" to "Faixas animadas para o seu dia", "ru" to "Бодрые треки для настроения",
        "ja" to "気分を上げる明るいトラック", "zh" to "动感旋律瞬间点燃好心情",
        "ar" to "أغانٍ حيوية ترفع مزاجك", "ko" to "기분을 끌어올리는 경쾌한 트랙",
    ),
    "mood_mix_tracks_bpm" to mapOf(
        "en" to "%d tracks · ~%d BPM", "tr" to "%d parça · ~%d BPM", "es" to "%d pistas · ~%d BPM",
        "fr" to "%d titres · ~%d BPM", "de" to "%d Titel · ~%d BPM", "it" to "%d brani · ~%d BPM",
        "pt" to "%d faixas · ~%d BPM", "ru" to "%d треков · ~%d BPM", "ja" to "%d 曲 · ~%d BPM",
        "zh" to "%d 首 · ~%d BPM", "ar" to "%d مسارات · ~%d BPM", "ko" to "%d 곡 · ~%d BPM",
    ),

    // --- Feature 2: DJ Crossfade Curves & Silence Trimmer ---
    "crossfade_duration" to mapOf(
        "en" to "Crossfade & DJ Curve", "tr" to "Geçiş Süresi ve DJ Eğrisi", "es" to "Duración y curva DJ",
        "fr" to "Durée et courbe DJ", "de" to "Überblenddauer & DJ-Kurve", "it" to "Durata e curva DJ",
        "pt" to "Duração e curva DJ", "ru" to "Длительность и кривая DJ", "ja" to "クロスフェードとDJカーブ",
        "zh" to "淡入淡出时长与曲线", "ar" to "مدة التلاشي ومنحنى DJ", "ko" to "크로스페이드 시간 및 커브",
    ),
    "crossfade_seconds_value" to mapOf(
        "en" to "%d s", "tr" to "%d sn", "es" to "%d s",
        "fr" to "%d s", "de" to "%d s", "it" to "%d s",
        "pt" to "%d s", "ru" to "%d с", "ja" to "%d 秒",
        "zh" to "%d 秒", "ar" to "%d ث", "ko" to "%d 초",
    ),
    "crossfade_curve" to mapOf(
        "en" to "Transition Curve", "tr" to "Geçiş Eğrisi", "es" to "Curva de transición",
        "fr" to "Courbe de transition", "de" to "Übergangskurve", "it" to "Curva di transizione",
        "pt" to "Curva de transição", "ru" to "Кривая перехода", "ja" to "トランジションカーブ",
        "zh" to "过渡曲线", "ar" to "منحنى الانتقال", "ko" to "전환 커브",
    ),
    "crossfade_curve_power" to mapOf(
        "en" to "Constant Power", "tr" to "Sabit Güç", "es" to "Potencia constante",
        "fr" to "Puissance constante", "de" to "Konstante Leistung", "it" to "Potenza costante",
        "pt" to "Potência constante", "ru" to "Постоянная мощность", "ja" to "コンスタントパワー",
        "zh" to "恒定功率", "ar" to "طاقة ثابتة", "ko" to "정전력",
    ),
    "crossfade_curve_scurve" to mapOf(
        "en" to "S-Curve", "tr" to "S-Eğrisi", "es" to "Curva S",
        "fr" to "Courbe S", "de" to "S-Kurve", "it" to "Curva S",
        "pt" to "Curva S", "ru" to "S-кривая", "ja" to "Sカーブ",
        "zh" to "S型曲线", "ar" to "منحنى S", "ko" to "S-커브",
    ),
    "crossfade_curve_dj" to mapOf(
        "en" to "DJ Smooth", "tr" to "DJ Akıcı", "es" to "DJ Suave",
        "fr" to "DJ Fluide", "de" to "DJ Weich", "it" to "DJ Fluido",
        "pt" to "DJ Suave", "ru" to "DJ Плавный", "ja" to "DJスムーズ",
        "zh" to "DJ丝滑", "ar" to "DJ سلس", "ko" to "DJ 스무스",
    ),
    "crossfade_curve_linear" to mapOf(
        "en" to "Linear", "tr" to "Doğrusal", "es" to "Lineal",
        "fr" to "Linéaire", "de" to "Linear", "it" to "Lineare",
        "pt" to "Linear", "ru" to "Линейный", "ja" to "リニア",
        "zh" to "线性", "ar" to "خطي", "ko" to "선형",
    ),
    "silence_trimmer" to mapOf(
        "en" to "Skip Silence", "tr" to "Sessizliği Atla", "es" to "Omitir silencio",
        "fr" to "Ignorer le silence", "de" to "Stille überspringen", "it" to "Salta silenzio",
        "pt" to "Pular silêncio", "ru" to "Пропуск тишины", "ja" to "無音をスキップ",
        "zh" to "跳过静音", "ar" to "تخطي الصمت", "ko" to "무음 건너뛰기",
    ),
    "silence_trimmer_desc" to mapOf(
        "en" to "Trim dead air at track start and end", "tr" to "Parça başı ve sonundaki boşlukları atla",
        "es" to "Recorta silencios al inicio y final", "fr" to "Coupe les silences au début et à la fin",
        "de" to "Stille am Anfang und Ende überspringen", "it" to "Taglia il silenzio a inizio e fine",
        "pt" to "Corta silêncios no início e fim", "ru" to "Убирает паузы в начале и конце трека",
        "ja" to "曲頭と曲末の無音部分をカット", "zh" to "自动跳过歌曲开头和结尾的空白",
        "ar" to "قص الصمت في بداية ونهاية المسار", "ko" to "곡 시작과 끝의 무음 구간 건너뛰기",
    ),

    // --- Feature 3: 10-Band EQ, DSP FX & AutoEQ Device Profiles ---
    "eq_electronic" to mapOf(
        "en" to "Electronic", "tr" to "Elektronik", "es" to "Electrónica",
        "fr" to "Électronique", "de" to "Elektronik", "it" to "Elettronica",
        "pt" to "Eletrônica", "ru" to "Электроника", "ja" to "エレクトロニック",
        "zh" to "电子", "ar" to "إلكتروني", "ko" to "일렉트로닉",
    ),
    "eq_desc_electronic" to mapOf(
        "en" to "Punchy sub-bass & sparkling synths", "tr" to "Güçlü alt bas ve parlak synth detayları",
        "es" to "Subgraves potentes y sintetizadores claros", "fr" to "Sub-basses percutantes et synthés clairs",
        "de" to "Druckvoller Subbass & klare Synths", "it" to "Sub-bassi potenti e synth brillanti",
        "pt" to "Subgraves fortes e sintetizadores vivos", "ru" to "Мощный саб-бас и яркие синты",
        "ja" to "重厚な重低音と煌びやかなシンセ", "zh" to "澎湃低频与明亮合成器",
        "ar" to "باس عميق وتفاصيل سنث مشرقة", "ko" to "강렬한 서브베이스와 선명한 신스",
    ),
    "eq_rock" to mapOf(
        "en" to "Rock", "tr" to "Rock", "es" to "Rock",
        "fr" to "Rock", "de" to "Rock", "it" to "Rock",
        "pt" to "Rock", "ru" to "Рок", "ja" to "ロック",
        "zh" to "摇滚", "ar" to "روك", "ko" to "록",
    ),
    "eq_desc_rock" to mapOf(
        "en" to "Driven guitars & energetic percussion", "tr" to "Belirgin gitarlar ve enerjik davullar",
        "es" to "Guitarras potentes y batería enérgica", "fr" to "Guitares nerveuses et percussions vives",
        "de" to "Präsente Gitarren & druckvolle Drums", "it" to "Chitarre decise e batteria energica",
        "pt" to "Guitarras marcantes e bateria vibrante", "ru" to "Напористые гитары и яркие ударные",
        "ja" to "力強いギターと迫力あるドラム", "zh" to "饱满吉他与震撼鼓点",
        "ar" to "جيتارات قوية وإيقاعات حيوية", "ko" to "강렬한 기타와 에너지 넘치는 드럼",
    ),
    "eq_acoustic" to mapOf(
        "en" to "Acoustic", "tr" to "Akustik", "es" to "Acústico",
        "fr" to "Acoustique", "de" to "Akustik", "it" to "Acustico",
        "pt" to "Acústico", "ru" to "Акустика", "ja" to "アコースティック",
        "zh" to "原声", "ar" to "أكوستيك", "ko" to "어쿠스틱",
    ),
    "eq_desc_acoustic" to mapOf(
        "en" to "Warm mids & natural instrument tone", "tr" to "Sıcak orta frekanslar ve doğal enstrümanlar",
        "es" to "Medios cálidos y tono natural", "fr" to "Médiums chaleureux et son naturel",
        "de" to "Warme Mitten & natürlicher Klang", "it" to "Medi caldi e timbro naturale",
        "pt" to "Médios quentes e timbre natural", "ru" to "Теплая середина и живое звучание",
        "ja" to "温かみのある中音域と自然な響き", "zh" to "温暖中频与自然乐器音色",
        "ar" to "طبقات وسطى دافئة ونغمة طبيعية", "ko" to "따뜻한 중음과 자연스러운 악기 톤",
    ),
    "eq_car" to mapOf(
        "en" to "Car Audio", "tr" to "Araç Sesi", "es" to "Audio de coche",
        "fr" to "Voiture", "de" to "Auto-Audio", "it" to "Auto",
        "pt" to "Som automotivo", "ru" to "Автомобиль", "ja" to "カーオーディオ",
        "zh" to "车载", "ar" to "صوت السيارة", "ko" to "차량용",
    ),
    "eq_desc_car" to mapOf(
        "en" to "Compensates for road noise & cabin acoustics", "tr" to "Yol gürültüsü ve araç kabini için dengeli",
        "es" to "Compensa el ruido del camino y cabina", "fr" to "Compense le bruit de route et l'habitacle",
        "de" to "Gleicht Fahrgeräusche im Auto aus", "it" to "Compensa il rumore stradale e l'abitacolo",
        "pt" to "Compensa o ruído da estrada e cabine", "ru" to "Компенсирует дорожный шум в салоне",
        "ja" to "走行音と車内音響をバランス補正", "zh" to "优化行车噪音与车厢声学",
        "ar" to "يعوض ضوضاء الطريق وصوت المقصورة", "ko" to "도로 소음과 차량 실내 음향 보정",
    ),
    "eq_headphones" to mapOf(
        "en" to "Headphones", "tr" to "Kulaklık", "es" to "Auriculares",
        "fr" to "Casque", "de" to "Kopfhörer", "it" to "Cuffie",
        "pt" to "Fones de ouvido", "ru" to "Наушники", "ja" to "ヘッドホン",
        "zh" to "耳机", "ar" to "سماعات الرأس", "ko" to "헤드폰",
    ),
    "eq_desc_headphones" to mapOf(
        "en" to "Clean imaging & balanced AutoEQ curve", "tr" to "Temiz sahne ve dengeli kulaklık eğrisi",
        "es" to "Escena limpia y curva equilibrada", "fr" to "Scène claire et courbe équilibrée",
        "de" to "Klare Bühne & ausgewogene Kurve", "it" to "Scena pulita e curva bilanciata",
        "pt" to "Palco limpo e curva equilibrada", "ru" to "Чистая сцена и ровная АЧХ",
        "ja" to "クリアな定位と均衡の取れた音色", "zh" to "纯净声场与均衡耳机曲线",
        "ar" to "مسرح صوتي نقي ومنحنى متوازن", "ko" to "선명한 공간감과 균형 잡힌 커브",
    ),
    "eq_ten_band" to mapOf(
        "en" to "10-Band Equalizer", "tr" to "10 Bant Ekolayzer", "es" to "Ecualizador de 10 bandas",
        "fr" to "Égaliseur 10 bandes", "de" to "10-Band-Equalizer", "it" to "Equalizzatore 10 bande",
        "pt" to "Equalizador de 10 bandas", "ru" to "10-полосный эквалайзер", "ja" to "10バンドイコライザー",
        "zh" to "10段均衡器", "ar" to "معادل 10 نطاقات", "ko" to "10밴드 이퀄라이저",
    ),
    "eq_preamp" to mapOf(
        "en" to "Preamp Gain", "tr" to "Preamp Kazancı", "es" to "Ganancia previa",
        "fr" to "Préampli", "de" to "Vorverstärker", "it" to "Preamplificatore",
        "pt" to "Pré-amplificador", "ru" to "Предусилитель", "ja" to "プリアンプ",
        "zh" to "前置增益", "ar" to "المضخم المسبق", "ko" to "프리앰프",
    ),
    "eq_bass_strength" to mapOf(
        "en" to "Bass Boost", "tr" to "Bas Gücü", "es" to "Refuerzo de graves",
        "fr" to "Amplification basses", "de" to "Bassverstärkung", "it" to "Potenza bassi",
        "pt" to "Reforço de graves", "ru" to "Усиление баса", "ja" to "バスブースト",
        "zh" to "低音增强", "ar" to "تعزيز الباس", "ko" to "베이스 부스트",
    ),
    "eq_virtualizer" to mapOf(
        "en" to "3D Virtualizer", "tr" to "3D Sanallaştırıcı", "es" to "Virtualizador 3D",
        "fr" to "Virtualiseur 3D", "de" to "3D-Virtualizer", "it" to "Virtualizzatore 3D",
        "pt" to "Virtualizador 3D", "ru" to "3D-виртуализатор", "ja" to "3Dバーチャライザー",
        "zh" to "3D环绕", "ar" to "صوت محيطي ثلاثي", "ko" to "3D 버추얼라이저",
    ),
    "eq_balance" to mapOf(
        "en" to "L/R Balance", "tr" to "Sol/Sağ Denge", "es" to "Balance I/D",
        "fr" to "Balance G/D", "de" to "L/R-Balance", "it" to "Bilanciamento S/D",
        "pt" to "Balanço E/D", "ru" to "Баланс Л/П", "ja" to "左右バランス",
        "zh" to "左右声道平衡", "ar" to "توازن يمين/يسار", "ko" to "좌우 밸런스",
    ),
    "eq_balance_left" to mapOf(
        "en" to "L", "tr" to "Sol", "es" to "I",
        "fr" to "G", "de" to "L", "it" to "S",
        "pt" to "E", "ru" to "Л", "ja" to "左",
        "zh" to "左", "ar" to "يسار", "ko" to "좌",
    ),
    "eq_balance_center" to mapOf(
        "en" to "C", "tr" to "Orta", "es" to "C",
        "fr" to "C", "de" to "M", "it" to "C",
        "pt" to "C", "ru" to "Ц", "ja" to "中",
        "zh" to "中", "ar" to "وسط", "ko" to "중",
    ),
    "eq_balance_right" to mapOf(
        "en" to "R", "tr" to "Sağ", "es" to "D",
        "fr" to "D", "de" to "R", "it" to "D",
        "pt" to "D", "ru" to "П", "ja" to "右",
        "zh" to "右", "ar" to "يمين", "ko" to "우",
    ),
    "eq_device_profile" to mapOf(
        "en" to "Active Output (AutoEQ)", "tr" to "Aktif Çıkış (AutoEQ)", "es" to "Salida activa (AutoEQ)",
        "fr" to "Sortie active (AutoEQ)", "de" to "Aktiver Ausgang (AutoEQ)", "it" to "Uscita attiva (AutoEQ)",
        "pt" to "Saída ativa (AutoEQ)", "ru" to "Активный выход (AutoEQ)", "ja" to "出力デバイス (AutoEQ)",
        "zh" to "当前输出 (AutoEQ)", "ar" to "الإخراج النشط (AutoEQ)", "ko" to "현재 출력 (AutoEQ)",
    ),
    "eq_auto_device_switch" to mapOf(
        "en" to "Auto-switch per device", "tr" to "Cihaza göre otomatik değiştir", "es" to "Cambio automático por dispositivo",
        "fr" to "Changement auto par appareil", "de" to "Auto-Wechsel je Gerät", "it" to "Cambio auto per dispositivo",
        "pt" to "Troca auto por dispositivo", "ru" to "Автовыбор для устройства", "ja" to "デバイスごとに自動切替",
        "zh" to "按设备自动切换", "ar" to "تبديل تلقائي حسب الجهاز", "ko" to "기기별 자동 전환",
    ),
    "eq_save_for_device" to mapOf(
        "en" to "Save for this device", "tr" to "Bu cihaz için kaydet", "es" to "Guardar para este dispositivo",
        "fr" to "Enregistrer pour cet appareil", "de" to "Für dieses Gerät speichern", "it" to "Salva per questo dispositivo",
        "pt" to "Salvar para este dispositivo", "ru" to "Сохранить для устройства", "ja" to "このデバイスに保存",
        "zh" to "保存到此设备", "ar" to "حفظ لهذا الجهاز", "ko" to "이 기기에 저장",
    ),
    "eq_device_saved" to mapOf(
        "en" to "Profile saved for %s", "tr" to "Profil %s için kaydedildi", "es" to "Perfil guardado para %s",
        "fr" to "Profil enregistré pour %s", "de" to "Profil für %s gespeichert", "it" to "Profilo salvato per %s",
        "pt" to "Perfil salvo para %s", "ru" to "Профиль сохранен для %s", "ja" to "%s にプロフィールを保存",
        "zh" to "已为 %s 保存配置", "ar" to "تم حفظ الملف لـ %s", "ko" to "%s 프로필 저장됨",
    ),
    "eq_device_speaker" to mapOf(
        "en" to "Phone Speaker", "tr" to "Telefon Hoparlörü", "es" to "Altavoz del teléfono",
        "fr" to "Haut-parleur", "de" to "Lautsprecher", "it" to "Altoparlante",
        "pt" to "Alto-falante", "ru" to "Динамик телефона", "ja" to "本体スピーカー",
        "zh" to "手机扬声器", "ar" to "مكبر الهاتف", "ko" to "휴대폰 스피커",
    ),
    "eq_device_wired" to mapOf(
        "en" to "Wired Headphones", "tr" to "Kablolu Kulaklık", "es" to "Auriculares con cable",
        "fr" to "Casque filaire", "de" to "Kabelkopfhörer", "it" to "Cuffie cablate",
        "pt" to "Fone com fio", "ru" to "Проводные наушники", "ja" to "有線ヘッドホン",
        "zh" to "有线耳机", "ar" to "سماعات سلكية", "ko" to "유선 이어폰",
    ),
    "eq_device_bluetooth" to mapOf(
        "en" to "Bluetooth Audio", "tr" to "Bluetooth Ses", "es" to "Audio Bluetooth",
        "fr" to "Audio Bluetooth", "de" to "Bluetooth-Audio", "it" to "Audio Bluetooth",
        "pt" to "Áudio Bluetooth", "ru" to "Bluetooth-аудио", "ja" to "Bluetoothオーディオ",
        "zh" to "蓝牙音频", "ar" to "صوت بلوتوث", "ko" to "블루투스 오디오",
    ),
    "eq_device_usb" to mapOf(
        "en" to "USB Audio", "tr" to "USB Ses", "es" to "Audio USB",
        "fr" to "Audio USB", "de" to "USB-Audio", "it" to "Audio USB",
        "pt" to "Áudio USB", "ru" to "USB-аудио", "ja" to "USBオーディオ",
        "zh" to "USB音频", "ar" to "صوت USB", "ko" to "USB 오디오",
    ),
    "eq_reset_flat" to mapOf(
        "en" to "Flat", "tr" to "Düz", "es" to "Plano",
        "fr" to "Plat", "de" to "Linear", "it" to "Piatto",
        "pt" to "Plano", "ru" to "Ровно", "ja" to "フラット",
        "zh" to "平直", "ar" to "مسطح", "ko" to "플랫",
    ),

    // --- Feature 4: Live One-Tap Lyrics Translation ---
    "lyrics_translate" to mapOf(
        "en" to "Translate Lyrics", "tr" to "Sözleri Çevir", "es" to "Traducir letra",
        "fr" to "Traduire les paroles", "de" to "Text übersetzen", "it" to "Traduci testo",
        "pt" to "Traduzir letra", "ru" to "Перевести текст", "ja" to "歌詞を翻訳",
        "zh" to "翻译歌词", "ar" to "ترجمة الكلمات", "ko" to "가사 번역",
    ),
    "lyrics_translating" to mapOf(
        "en" to "Translating...", "tr" to "Çevriliyor...", "es" to "Traduciendo...",
        "fr" to "Traduction...", "de" to "Übersetze...", "it" to "Traduzione...",
        "pt" to "Traduzindo...", "ru" to "Перевод...", "ja" to "翻訳中...",
        "zh" to "正在翻译...", "ar" to "جارٍ الترجمة...", "ko" to "번역 중...",
    ),
    "lyrics_translated_saved" to mapOf(
        "en" to "Translated & saved offline", "tr" to "Çevrildi ve çevrimdışı kaydedildi",
        "es" to "Traducido y guardado sin conexión", "fr" to "Traduit et enregistré hors ligne",
        "de" to "Übersetzt & offline gespeichert", "it" to "Tradotto e salvato offline",
        "pt" to "Traduzido e salvo offline", "ru" to "Переведено и сохранено офлайн",
        "ja" to "翻訳してオフライン保存しました", "zh" to "已翻译并离线缓存",
        "ar" to "تمت الترجمة والحفظ دون إنترنت", "ko" to "번역되어 오프라인 저장됨",
    ),
    "lyrics_translate_failed" to mapOf(
        "en" to "Could not translate lyrics", "tr" to "Sözler çevrilemedi", "es" to "No se pudo traducir la letra",
        "fr" to "Impossible de traduire", "de" to "Übersetzung fehlgeschlagen", "it" to "Impossibile tradurre",
        "pt" to "Não foi possível traduzir", "ru" to "Не удалось перевести текст", "ja" to "歌詞を翻訳できませんでした",
        "zh" to "歌词翻译失败", "ar" to "تعذرت ترجمة الكلمات", "ko" to "가사를 번역할 수 없습니다",
    ),
    "lyrics_translate_toggle" to mapOf(
        "en" to "Toggle Translation", "tr" to "Çeviriyi Aç/Kapat", "es" to "Mostrar/Ocultar traducción",
        "fr" to "Afficher/Masquer traduction", "de" to "Übersetzung umschalten", "it" to "Mostra/Nascondi traduzione",
        "pt" to "Alternar tradução", "ru" to "Показать/скрыть перевод", "ja" to "翻訳の表示切替",
        "zh" to "切换译文显示", "ar" to "تبديل الترجمة", "ko" to "번역 표시 전환",
    ),
)

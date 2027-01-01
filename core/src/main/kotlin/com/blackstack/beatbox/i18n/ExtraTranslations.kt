package com.blackstack.beatbox.i18n
/**
 * Arayüzde sonradan ihtiyaç duyulan ek çeviriler.
 *
 * Ana çeviri tablosu [Models.kt] içinde; bu dosya onu şişirmemek için
 * ayrı tutulur ve `Strings` sınıfında ana tabloyla birleştirilir.
 */
internal val extraTranslations: Map<String, Map<String, String>> = mapOf(
    "playback_failed" to mapOf(
        "en" to "Can't play this song", "tr" to "Bu şarkı oynatılamıyor",
        "es" to "No se puede reproducir", "fr" to "Lecture impossible",
        "de" to "Titel lässt sich nicht abspielen", "it" to "Impossibile riprodurre",
        "pt" to "Não é possível reproduzir", "ru" to "Не удаётся воспроизвести",
        "ja" to "再生できません", "zh" to "无法播放", "ar" to "تعذر التشغيل", "ko" to "재생할 수 없습니다"
    ),
    "register" to mapOf(
        "en" to "Sign Up", "tr" to "Kayıt Ol", "es" to "Registrarse", "fr" to "S'inscrire",
        "de" to "Registrieren", "it" to "Registrati", "pt" to "Cadastrar",
        "ru" to "Зарегистрироваться", "ja" to "新規登録", "zh" to "注册",
        "ar" to "إنشاء حساب", "ko" to "회원가입"
    ),
    "continue_guest" to mapOf(
        "en" to "Continue as guest", "tr" to "Misafir Olarak Devam Et",
        "es" to "Continuar como invitado", "fr" to "Continuer en tant qu'invité",
        "de" to "Als Gast fortfahren", "it" to "Continua come ospite",
        "pt" to "Continuar como convidado", "ru" to "Продолжить как гость",
        "ja" to "ゲストとして続行", "zh" to "以访客身份继续",
        "ar" to "المتابعة كضيف", "ko" to "게스트로 계속"
    ),
    "email" to mapOf(
        "en" to "Email", "tr" to "E-posta", "es" to "Correo electrónico", "fr" to "E-mail",
        "de" to "E-Mail", "it" to "Email", "pt" to "E-mail", "ru" to "Эл. почта",
        "ja" to "メールアドレス", "zh" to "电子邮箱", "ar" to "البريد الإلكتروني", "ko" to "이메일"
    ),
    "password" to mapOf(
        "en" to "Password", "tr" to "Şifre", "es" to "Contraseña", "fr" to "Mot de passe",
        "de" to "Passwort", "it" to "Password", "pt" to "Senha", "ru" to "Пароль",
        "ja" to "パスワード", "zh" to "密码", "ar" to "كلمة المرور", "ko" to "비밀번호"
    ),
    "forgot_password" to mapOf(
        "en" to "Forgot password", "tr" to "Şifremi unuttum", "es" to "Olvidé mi contraseña",
        "fr" to "Mot de passe oublié", "de" to "Passwort vergessen", "it" to "Password dimenticata",
        "pt" to "Esqueci a senha", "ru" to "Забыли пароль?", "ja" to "パスワードを忘れた",
        "zh" to "忘记密码", "ar" to "نسيت كلمة المرور", "ko" to "비밀번호 찾기"
    ),
    "full_name" to mapOf(
        "en" to "Full name", "tr" to "Ad Soyad", "es" to "Nombre completo", "fr" to "Nom complet",
        "de" to "Vollständiger Name", "it" to "Nome completo", "pt" to "Nome completo",
        "ru" to "Имя и фамилия", "ja" to "氏名", "zh" to "姓名", "ar" to "الاسم الكامل", "ko" to "이름"
    ),
    "password_min" to mapOf(
        "en" to "Password (min. 6 characters)", "tr" to "Şifre (en az 6 karakter)",
        "es" to "Contraseña (mín. 6 caracteres)", "fr" to "Mot de passe (6 caractères min.)",
        "de" to "Passwort (mind. 6 Zeichen)", "it" to "Password (min. 6 caratteri)",
        "pt" to "Senha (mín. 6 caracteres)", "ru" to "Пароль (не менее 6 символов)",
        "ja" to "パスワード（6文字以上）", "zh" to "密码（至少6个字符）",
        "ar" to "كلمة المرور (6 أحرف على الأقل)", "ko" to "비밀번호 (최소 6자)"
    ),
    "register_hint" to mapOf(
        "en" to "A verification link will be sent to your email after registration.",
        "tr" to "Kayıt sonrası e-posta adresinize doğrulama bağlantısı gönderilir.",
        "es" to "Se enviará un enlace de verificación a tu correo tras registrarte.",
        "fr" to "Un lien de vérification sera envoyé à votre e-mail après l'inscription.",
        "de" to "Nach der Registrierung wird ein Bestätigungslink an Ihre E-Mail gesendet.",
        "it" to "Dopo la registrazione riceverai un link di verifica via email.",
        "pt" to "Um link de verificação será enviado ao seu e-mail após o cadastro.",
        "ru" to "После регистрации на вашу почту придёт ссылка для подтверждения.",
        "ja" to "登録後に確認リンクがメールで送信されます。",
        "zh" to "注册后将向您的邮箱发送验证链接。",
        "ar" to "سيتم إرسال رابط تحقق إلى بريدك الإلكتروني بعد التسجيل.",
        "ko" to "가입 후 이메일로 인증 링크가 전송됩니다."
    ),
    "or" to mapOf(
        "en" to "or", "tr" to "veya", "es" to "o", "fr" to "ou", "de" to "oder",
        "it" to "o", "pt" to "ou", "ru" to "или", "ja" to "または", "zh" to "或",
        "ar" to "أو", "ko" to "또는"
    ),
    "continue_google" to mapOf(
        "en" to "Continue with Google", "tr" to "Google ile devam et",
        "es" to "Continuar con Google", "fr" to "Continuer avec Google",
        "de" to "Mit Google fortfahren", "it" to "Continua con Google",
        "pt" to "Continuar com o Google", "ru" to "Продолжить с Google",
        "ja" to "Google で続行", "zh" to "使用 Google 继续",
        "ar" to "المتابعة باستخدام Google", "ko" to "Google로 계속"
    ),
    "guest_available" to mapOf(
        "en" to "Guest login is available.", "tr" to "Misafir girişi kullanılabilir.",
        "es" to "El inicio de sesión como invitado está disponible.",
        "fr" to "La connexion invité est disponible.",
        "de" to "Gastanmeldung ist verfügbar.",
        "it" to "L'accesso come ospite è disponibile.",
        "pt" to "O login como convidado está disponível.",
        "ru" to "Доступен гостевой вход.",
        "ja" to "ゲストログインを利用できます。", "zh" to "可使用访客登录。",
        "ar" to "تسجيل الدخول كضيف متاح.", "ko" to "게스트 로그인을 사용할 수 있습니다."
    ),
    "save" to mapOf(
        "en" to "Save", "tr" to "Kaydet", "es" to "Guardar", "fr" to "Enregistrer",
        "de" to "Speichern", "it" to "Salva", "pt" to "Salvar", "ru" to "Сохранить",
        "ja" to "保存", "zh" to "保存", "ar" to "حفظ", "ko" to "저장"
    ),
    "listener" to mapOf(
        "en" to "Listener", "tr" to "Dinleyici", "es" to "Oyente", "fr" to "Auditeur",
        "de" to "Hörer", "it" to "Ascoltatore", "pt" to "Ouvinte", "ru" to "Слушатель",
        "ja" to "リスナー", "zh" to "听众", "ar" to "مستمع", "ko" to "청취자"
    ),
    "logout" to mapOf(
        "en" to "Log out", "tr" to "Çıkış Yap", "es" to "Cerrar sesión", "fr" to "Se déconnecter",
        "de" to "Abmelden", "it" to "Esci", "pt" to "Sair", "ru" to "Выйти",
        "ja" to "ログアウト", "zh" to "退出登录", "ar" to "تسجيل الخروج", "ko" to "로그아웃"
    ),
    "edit_profile" to mapOf(
        "en" to "Edit profile", "tr" to "Profil Düzenle", "es" to "Editar perfil",
        "fr" to "Modifier le profil", "de" to "Profil bearbeiten", "it" to "Modifica profilo",
        "pt" to "Editar perfil", "ru" to "Редактировать профиль",
        "ja" to "プロフィールを編集", "zh" to "编辑个人资料",
        "ar" to "تعديل الملف الشخصي", "ko" to "프로필 편집"
    ),
    "session" to mapOf(
        "en" to "Session", "tr" to "Oturum", "es" to "Sesión", "fr" to "Session",
        "de" to "Sitzung", "it" to "Sessione", "pt" to "Sessão", "ru" to "Сеанс",
        "ja" to "セッション", "zh" to "会话", "ar" to "الجلسة", "ko" to "세션"
    ),
    "choose_avatar" to mapOf(
        "en" to "Choose avatar", "tr" to "Avatar Seçin", "es" to "Elegir avatar",
        "fr" to "Choisir un avatar", "de" to "Avatar wählen", "it" to "Scegli avatar",
        "pt" to "Escolher avatar", "ru" to "Выбрать аватар",
        "ja" to "アバターを選択", "zh" to "选择头像", "ar" to "اختر صورة رمزية", "ko" to "아바타 선택"
    ),
    "display_name" to mapOf(
        "en" to "Display name", "tr" to "Görünen Ad", "es" to "Nombre visible",
        "fr" to "Nom affiché", "de" to "Anzeigename", "it" to "Nome visualizzato",
        "pt" to "Nome de exibição", "ru" to "Отображаемое имя",
        "ja" to "表示名", "zh" to "显示名称", "ar" to "الاسم المعروض", "ko" to "표시 이름"
    ),
    "about_bio" to mapOf(
        "en" to "About / Bio", "tr" to "Hakkımda / Bio", "es" to "Acerca de / Bio",
        "fr" to "À propos / Bio", "de" to "Über mich / Bio", "it" to "Informazioni / Bio",
        "pt" to "Sobre / Bio", "ru" to "О себе / Био", "ja" to "自己紹介 / バイオ",
        "zh" to "关于 / 简介", "ar" to "نبذة / سيرة", "ko" to "소개 / 약력"
    ),
    "phone" to mapOf(
        "en" to "Phone", "tr" to "Telefon", "es" to "Teléfono", "fr" to "Téléphone",
        "de" to "Telefon", "it" to "Telefono", "pt" to "Telefone", "ru" to "Телефон",
        "ja" to "電話番号", "zh" to "电话", "ar" to "الهاتف", "ko" to "전화번호"
    ),
    "unlimited_music" to mapOf(
        "en" to "Unlimited music & lossless audio active",
        "tr" to "Sınırsız müzik ve kayıpsız ses aktif",
        "es" to "Música ilimitada y audio sin pérdidas activo",
        "fr" to "Musique illimitée et audio sans perte actif",
        "de" to "Unbegrenzte Musik und verlustfreies Audio aktiv",
        "it" to "Musica illimitata e audio senza perdite attivo",
        "pt" to "Música ilimitada e áudio sem perdas ativo",
        "ru" to "Безлимитная музыка и звук без потерь активны",
        "ja" to "無制限の音楽とロスレス音声が有効",
        "zh" to "无限音乐和无损音频已启用",
        "ar" to "موسيقى غير محدودة وصوت بلا فقدان مفعّل",
        "ko" to "무제한 음악 및 무손실 오디오 활성화"
    ),
    "welcome_back" to mapOf(
        "en" to "Welcome back", "tr" to "Tekrar hoş geldin", "es" to "Bienvenido de nuevo",
        "fr" to "Bon retour", "de" to "Willkommen zurück", "it" to "Bentornato",
        "pt" to "Bem-vindo de volta", "ru" to "С возвращением", "ja" to "おかえりなさい",
        "zh" to "欢迎回来", "ar" to "مرحبًا بعودتك", "ko" to "다시 오신 것을 환영합니다"
    ),
    "profile_updated" to mapOf(
        "en" to "Profile updated", "tr" to "Profil güncellendi", "es" to "Perfil actualizado",
        "fr" to "Profil mis à jour", "de" to "Profil aktualisiert", "it" to "Profilo aggiornato",
        "pt" to "Perfil atualizado", "ru" to "Профиль обновлён",
        "ja" to "プロフィールを更新しました", "zh" to "个人资料已更新",
        "ar" to "تم تحديث الملف الشخصي", "ko" to "프로필이 업데이트되었습니다"
    ),
    "logged_out" to mapOf(
        "en" to "Signed out", "tr" to "Oturum kapatıldı", "es" to "Sesión cerrada",
        "fr" to "Déconnecté", "de" to "Abgemeldet", "it" to "Disconnesso",
        "pt" to "Sessão encerrada", "ru" to "Выход выполнен", "ja" to "ログアウトしました",
        "zh" to "已退出登录", "ar" to "تم تسجيل الخروج", "ko" to "로그아웃되었습니다"
    ),
    "voice_search_unsupported" to mapOf(
        "en" to "Voice search is not supported", "tr" to "Sesli arama desteklenmiyor",
        "es" to "La búsqueda por voz no es compatible",
        "fr" to "La recherche vocale n'est pas prise en charge",
        "de" to "Sprachsuche wird nicht unterstützt",
        "it" to "La ricerca vocale non è supportata",
        "pt" to "A pesquisa por voz não é suportada",
        "ru" to "Голосовой поиск не поддерживается",
        "ja" to "音声検索はサポートされていません", "zh" to "不支持语音搜索",
        "ar" to "البحث الصوتي غير مدعوم", "ko" to "음성 검색이 지원되지 않습니다"
    ),
    "permission_required" to mapOf(
        "en" to "Permission required", "tr" to "İzin Gerekli", "es" to "Permiso necesario",
        "fr" to "Autorisation requise", "de" to "Berechtigung erforderlich",
        "it" to "Autorizzazione necessaria", "pt" to "Permissão necessária",
        "ru" to "Требуется разрешение", "ja" to "権限が必要です", "zh" to "需要权限",
        "ar" to "الإذن مطلوب", "ko" to "권한 필요"
    ),
    "grant_permission" to mapOf(
        "en" to "Grant permission", "tr" to "İzin Ver", "es" to "Conceder permiso",
        "fr" to "Autoriser", "de" to "Erlauben", "it" to "Consenti",
        "pt" to "Conceder permissão", "ru" to "Разрешить", "ja" to "許可する",
        "zh" to "授予权限", "ar" to "منح الإذن", "ko" to "권한 허용"
    ),
    "user_profile" to mapOf(
        "en" to "User profile", "tr" to "Kullanıcı profili", "es" to "Perfil de usuario",
        "fr" to "Profil utilisateur", "de" to "Benutzerprofil", "it" to "Profilo utente",
        "pt" to "Perfil do usuário", "ru" to "Профиль пользователя",
        "ja" to "ユーザープロフィール", "zh" to "用户资料",
        "ar" to "ملف المستخدم", "ko" to "사용자 프로필"
    ),
    "voice_search" to mapOf(
        "en" to "Voice search", "tr" to "Sesli arama", "es" to "Búsqueda por voz",
        "fr" to "Recherche vocale", "de" to "Sprachsuche", "it" to "Ricerca vocale",
        "pt" to "Pesquisa por voz", "ru" to "Голосовой поиск", "ja" to "音声検索",
        "zh" to "语音搜索", "ar" to "البحث الصوتي", "ko" to "음성 검색"
    ),
    "sleep_timer_active" to mapOf(
        "en" to "Sleep timer active", "tr" to "Uyku zamanlayıcısı aktif",
        "es" to "Temporizador activo", "fr" to "Minuteur actif",
        "de" to "Schlaf-Timer aktiv", "it" to "Timer sonno attivo",
        "pt" to "Timer de sono ativo", "ru" to "Таймер сна активен",
        "ja" to "スリープタイマー作動中", "zh" to "睡眠定时器已启用",
        "ar" to "مؤقت النوم مفعّل", "ko" to "수면 타이머 활성화"
    ),
    "play_order" to mapOf(
        "en" to "Playback order", "tr" to "Oynatma Sırası", "es" to "Orden de reproducción",
        "fr" to "Ordre de lecture", "de" to "Wiedergabereihenfolge",
        "it" to "Ordine di riproduzione", "pt" to "Ordem de reprodução",
        "ru" to "Порядок воспроизведения", "ja" to "再生順", "zh" to "播放顺序",
        "ar" to "ترتيب التشغيل", "ko" to "재생 순서"
    ),
    "volume" to mapOf(
        "en" to "Volume", "tr" to "Ses", "es" to "Volumen", "fr" to "Volume",
        "de" to "Lautstärke", "it" to "Volume", "pt" to "Volume", "ru" to "Громкость",
        "ja" to "音量", "zh" to "音量", "ar" to "مستوى الصوت", "ko" to "볼륨"
    ),
    "share_summary" to mapOf(
        "en" to "Share summary", "tr" to "Özeti Paylaş", "es" to "Compartir resumen",
        "fr" to "Partager le résumé", "de" to "Zusammenfassung teilen",
        "it" to "Condividi riepilogo", "pt" to "Compartilhar resumo",
        "ru" to "Поделиться итогами", "ja" to "まとめを共有", "zh" to "分享总结",
        "ar" to "مشاركة الملخص", "ko" to "요약 공유"
    ),
    "clear_history" to mapOf(
        "en" to "Clear history", "tr" to "Geçmişi Temizle", "es" to "Borrar historial",
        "fr" to "Effacer l'historique", "de" to "Verlauf löschen", "it" to "Cancella cronologia",
        "pt" to "Limpar histórico", "ru" to "Очистить историю", "ja" to "履歴を消去",
        "zh" to "清除历史记录", "ar" to "مسح السجل", "ko" to "기록 지우기"
    ),
    "no_history" to mapOf(
        "en" to "No listening history yet", "tr" to "Henüz dinleme geçmişi yok",
        "es" to "Aún no hay historial", "fr" to "Aucun historique pour l'instant",
        "de" to "Noch kein Hörverlauf", "it" to "Nessuna cronologia",
        "pt" to "Ainda não há histórico", "ru" to "История прослушиваний пуста",
        "ja" to "再生履歴はまだありません", "zh" to "暂无收听记录",
        "ar" to "لا يوجد سجل استماع بعد", "ko" to "아직 재생 기록이 없습니다"
    ),
    "splash_tagline" to mapOf(
        "en" to "FEEL • LISTEN • LIVE", "tr" to "HİSSET • DİNLE • YAŞA",
        "es" to "SIENTE • ESCUCHA • VIVE", "fr" to "RESSENS • ÉCOUTE • VIS",
        "de" to "FÜHLEN • HÖREN • LEBEN", "it" to "SENTI • ASCOLTA • VIVI",
        "pt" to "SINTA • OUÇA • VIVA", "ru" to "ЧУВСТВУЙ • СЛУШАЙ • ЖИВИ",
        "ja" to "感じる • 聴く • 生きる", "zh" to "感受 • 聆听 • 生活",
        "ar" to "اشعر • استمع • عش", "ko" to "느껴라 • 들어라 • 살아라"
    ),
    "sleep_5_min" to mapOf(
        "en" to "5 min", "tr" to "5 dk", "es" to "5 min", "fr" to "5 min",
        "de" to "5 Min.", "it" to "5 min", "pt" to "5 min", "ru" to "5 мин",
        "ja" to "5分", "zh" to "5 分钟", "ar" to "5 دقائق", "ko" to "5분"
    ),
    "sleep_120_min" to mapOf(
        "en" to "120 min", "tr" to "120 dk", "es" to "120 min", "fr" to "120 min",
        "de" to "120 Min.", "it" to "120 min", "pt" to "120 min", "ru" to "120 мин",
        "ja" to "120分", "zh" to "120 分钟", "ar" to "120 دقيقة", "ko" to "120분"
    ),
    "hq_audio" to mapOf(
        "en" to "HQ AUDIO", "tr" to "HQ SES", "es" to "AUDIO HQ", "fr" to "AUDIO HQ",
        "de" to "HQ-AUDIO", "it" to "AUDIO HQ", "pt" to "ÁUDIO HQ", "ru" to "HQ-АУДИО",
        "ja" to "HQオーディオ", "zh" to "高品质音频", "ar" to "صوت عالي الجودة", "ko" to "고음질 오디오"
    ),
    "collapse" to mapOf(
        "en" to "Collapse", "tr" to "Daralt", "es" to "Contraer", "fr" to "Réduire",
        "de" to "Einklappen", "it" to "Riduci", "pt" to "Recolher", "ru" to "Свернуть",
        "ja" to "折りたたむ", "zh" to "收起", "ar" to "طي", "ko" to "접기"
    ),
    "favorite" to mapOf(
        "en" to "Favorite", "tr" to "Favori", "es" to "Favorito", "fr" to "Favori",
        "de" to "Favorit", "it" to "Preferito", "pt" to "Favorito", "ru" to "Избранное",
        "ja" to "お気に入り", "zh" to "收藏", "ar" to "المفضلة", "ko" to "즐겨찾기"
    ),
    "queue" to mapOf(
        "en" to "Queue", "tr" to "Sıra", "es" to "Cola", "fr" to "File d'attente",
        "de" to "Warteschlange", "it" to "Coda", "pt" to "Fila", "ru" to "Очередь",
        "ja" to "キュー", "zh" to "队列", "ar" to "قائمة الانتظار", "ko" to "대기열"
    ),
    "info" to mapOf(
        "en" to "Info", "tr" to "Bilgi", "es" to "Información", "fr" to "Infos",
        "de" to "Info", "it" to "Info", "pt" to "Informações", "ru" to "Информация",
        "ja" to "情報", "zh" to "信息", "ar" to "معلومات", "ko" to "정보"
    ),
    "share" to mapOf(
        "en" to "Share", "tr" to "Paylaş", "es" to "Compartir", "fr" to "Partager",
        "de" to "Teilen", "it" to "Condividi", "pt" to "Compartilhar", "ru" to "Поделиться",
        "ja" to "共有", "zh" to "分享", "ar" to "مشاركة", "ko" to "공유"
    ),
    "play_pause" to mapOf(
        "en" to "Play/Pause", "tr" to "Oynat/Duraklat", "es" to "Reproducir/Pausar",
        "fr" to "Lecture/Pause", "de" to "Wiedergabe/Pause", "it" to "Riproduci/Pausa",
        "pt" to "Reproduzir/Pausar", "ru" to "Воспроизведение/Пауза",
        "ja" to "再生/一時停止", "zh" to "播放/暂停", "ar" to "تشغيل/إيقاف مؤقت", "ko" to "재생/일시정지"
    ),
    "repeat" to mapOf(
        "en" to "Repeat", "tr" to "Tekrar", "es" to "Repetir", "fr" to "Répéter",
        "de" to "Wiederholen", "it" to "Ripeti", "pt" to "Repetir", "ru" to "Повтор",
        "ja" to "リピート", "zh" to "重复", "ar" to "تكرار", "ko" to "반복"
    ),
    "share_message" to mapOf(
        "en" to "Listening on BeatBox:", "tr" to "BeatBox'ta dinliyorum:",
        "es" to "Escuchando en BeatBox:", "fr" to "J'écoute sur BeatBox :",
        "de" to "Ich höre gerade auf BeatBox:", "it" to "In ascolto su BeatBox:",
        "pt" to "Ouvindo no BeatBox:", "ru" to "Слушаю в BeatBox:",
        "ja" to "BeatBoxで再生中:", "zh" to "正在 BeatBox 上收听：",
        "ar" to "أستمع على BeatBox:", "ko" to "BeatBox에서 듣는 중:"
    ),
    "continue" to mapOf(
        "en" to "Continue", "tr" to "Devam Et", "es" to "Continuar", "fr" to "Continuer",
        "de" to "Weiter", "it" to "Continua", "pt" to "Continuar", "ru" to "Продолжить",
        "ja" to "続ける", "zh" to "继续", "ar" to "متابعة", "ko" to "계속"
    ),
    "start_listening" to mapOf(
        "en" to "Start listening", "tr" to "Müziğe Başla", "es" to "Empezar a escuchar",
        "fr" to "Commencer à écouter", "de" to "Jetzt hören", "it" to "Inizia ad ascoltare",
        "pt" to "Começar a ouvir", "ru" to "Начать слушать", "ja" to "聴き始める",
        "zh" to "开始聆听", "ar" to "ابدأ الاستماع", "ko" to "듣기 시작"
    ),
    "folders_selected" to mapOf(
        "en" to "%d folders selected", "tr" to "%d klasör seçili",
        "es" to "%d carpetas seleccionadas", "fr" to "%d dossiers sélectionnés",
        "de" to "%d Ordner ausgewählt", "it" to "%d cartelle selezionate",
        "pt" to "%d pastas selecionadas", "ru" to "Выбрано папок: %d",
        "ja" to "%d 個のフォルダを選択", "zh" to "已选择 %d 个文件夹",
        "ar" to "تم تحديد %d مجلدات", "ko" to "%d개 폴더 선택됨"
    ),
    "select_music_folders" to mapOf(
        "en" to "Select the music folders to scan", "tr" to "Müzik klasörlerini seç",
        "es" to "Selecciona las carpetas de música", "fr" to "Sélectionnez les dossiers de musique",
        "de" to "Musikordner auswählen", "it" to "Seleziona le cartelle musicali",
        "pt" to "Selecione as pastas de música", "ru" to "Выберите папки с музыкой",
        "ja" to "音楽フォルダを選択", "zh" to "选择音乐文件夹",
        "ar" to "اختر مجلدات الموسيقى", "ko" to "음악 폴더 선택"
    ),
    "cache_subtitle" to mapOf(
        "en" to "RAM and image cache", "tr" to "RAM ve görsel önbelleği",
        "es" to "RAM y caché de imágenes", "fr" to "RAM et cache d'images",
        "de" to "RAM- und Bildcache", "it" to "RAM e cache immagini",
        "pt" to "RAM e cache de imagens", "ru" to "ОЗУ и кеш изображений",
        "ja" to "RAM と画像キャッシュ", "zh" to "内存与图片缓存",
        "ar" to "ذاكرة الوصول العشوائي وذاكرة الصور", "ko" to "RAM 및 이미지 캐시"
    ),
    "default_bio" to mapOf(
        "en" to "Music is the food of the soul ✨", "tr" to "Müzik ruhun gıdasıdır ✨",
        "es" to "La música es el alimento del alma ✨", "fr" to "La musique est la nourriture de l'âme ✨",
        "de" to "Musik ist die Nahrung der Seele ✨", "it" to "La musica è il cibo dell'anima ✨",
        "pt" to "A música é o alimento da alma ✨", "ru" to "Музыка — пища для души ✨",
        "ja" to "音楽は心の糧 ✨", "zh" to "音乐是心灵的食粮 ✨",
        "ar" to "الموسيقى غذاء الروح ✨", "ko" to "음악은 영혼의 양식 ✨"
    ),
    "login_title" to mapOf(
        "en" to "Sign in to BeatBox", "tr" to "BeatBox'a Giriş Yap", "es" to "Iniciar sesión en BeatBox",
        "fr" to "Se connecter à BeatBox", "de" to "Bei BeatBox anmelden", "it" to "Accedi a BeatBox",
        "pt" to "Entrar no BeatBox", "ru" to "Вход в BeatBox", "ja" to "BeatBoxにログイン",
        "zh" to "登录 BeatBox", "ar" to "تسجيل الدخول إلى BeatBox", "ko" to "BeatBox 로그인"
    ),
    "register_title" to mapOf(
        "en" to "Create a BeatBox account", "tr" to "BeatBox'a Kayıt Ol", "es" to "Crear cuenta en BeatBox",
        "fr" to "Créer un compte BeatBox", "de" to "BeatBox-Konto erstellen", "it" to "Crea un account BeatBox",
        "pt" to "Criar conta no BeatBox", "ru" to "Регистрация в BeatBox", "ja" to "BeatBoxアカウントを作成",
        "zh" to "创建 BeatBox 账户", "ar" to "إنشاء حساب BeatBox", "ko" to "BeatBox 계정 만들기"
    ),
    "guest_user" to mapOf(
        "en" to "Guest user", "tr" to "Misafir Kullanıcı", "es" to "Usuario invitado",
        "fr" to "Utilisateur invité", "de" to "Gastbenutzer", "it" to "Utente ospite",
        "pt" to "Usuário convidado", "ru" to "Гость", "ja" to "ゲストユーザー",
        "zh" to "访客用户", "ar" to "مستخدم ضيف", "ko" to "게스트 사용자"
    ),
    "show_password" to mapOf(
        "en" to "Show password", "tr" to "Şifreyi göster", "es" to "Mostrar contraseña",
        "fr" to "Afficher le mot de passe", "de" to "Passwort anzeigen", "it" to "Mostra password",
        "pt" to "Mostrar senha", "ru" to "Показать пароль", "ja" to "パスワードを表示",
        "zh" to "显示密码", "ar" to "إظهار كلمة المرور", "ko" to "비밀번호 표시"
    ),
    "hide_password" to mapOf(
        "en" to "Hide password", "tr" to "Şifreyi gizle", "es" to "Ocultar contraseña",
        "fr" to "Masquer le mot de passe", "de" to "Passwort verbergen", "it" to "Nascondi password",
        "pt" to "Ocultar senha", "ru" to "Скрыть пароль", "ja" to "パスワードを隠す",
        "zh" to "隐藏密码", "ar" to "إخفاء كلمة المرور", "ko" to "비밀번호 숨기기"
    ),
    "err_enter_email_password" to mapOf(
        "en" to "Please enter your email and password.", "tr" to "Lütfen e-posta ve şifrenizi girin.",
        "es" to "Introduce tu correo y contraseña.", "fr" to "Veuillez saisir votre e-mail et mot de passe.",
        "de" to "Bitte E-Mail und Passwort eingeben.", "it" to "Inserisci email e password.",
        "pt" to "Informe seu e-mail e senha.", "ru" to "Введите электронную почту и пароль.",
        "ja" to "メールアドレスとパスワードを入力してください。", "zh" to "请输入电子邮箱和密码。",
        "ar" to "يرجى إدخال البريد الإلكتروني وكلمة المرور.", "ko" to "이메일과 비밀번호를 입력하세요."
    ),
    "err_invalid_email" to mapOf(
        "en" to "Enter a valid email address.", "tr" to "Geçerli bir e-posta adresi girin.",
        "es" to "Introduce un correo electrónico válido.", "fr" to "Saisissez une adresse e-mail valide.",
        "de" to "Geben Sie eine gültige E-Mail-Adresse ein.", "it" to "Inserisci un indirizzo email valido.",
        "pt" to "Informe um endereço de e-mail válido.", "ru" to "Введите действительный адрес эл. почты.",
        "ja" to "有効なメールアドレスを入力してください。", "zh" to "请输入有效的电子邮箱地址。",
        "ar" to "أدخل عنوان بريد إلكتروني صالح.", "ko" to "유효한 이메일 주소를 입력하세요."
    ),
    "err_fill_fields" to mapOf(
        "en" to "Please enter your name, email and password.", "tr" to "Lütfen ad soyad, e-posta ve şifre girin.",
        "es" to "Introduce tu nombre, correo y contraseña.", "fr" to "Saisissez votre nom, e-mail et mot de passe.",
        "de" to "Bitte Name, E-Mail und Passwort eingeben.", "it" to "Inserisci nome, email e password.",
        "pt" to "Informe seu nome, e-mail e senha.", "ru" to "Введите имя, эл. почту и пароль.",
        "ja" to "名前、メールアドレス、パスワードを入力してください。", "zh" to "请输入姓名、电子邮箱和密码。",
        "ar" to "يرجى إدخال الاسم والبريد الإلكتروني وكلمة المرور.", "ko" to "이름, 이메일, 비밀번호를 입력하세요."
    ),
    "err_password_min" to mapOf(
        "en" to "Password must be at least 6 characters.", "tr" to "Şifre en az 6 karakter olmalı.",
        "es" to "La contraseña debe tener al menos 6 caracteres.", "fr" to "Le mot de passe doit comporter au moins 6 caractères.",
        "de" to "Das Passwort muss mindestens 6 Zeichen haben.", "it" to "La password deve avere almeno 6 caratteri.",
        "pt" to "A senha deve ter pelo menos 6 caracteres.", "ru" to "Пароль должен содержать не менее 6 символов.",
        "ja" to "パスワードは6文字以上で入力してください。", "zh" to "密码至少需要 6 个字符。",
        "ar" to "يجب أن تكون كلمة المرور 6 أحرف على الأقل.", "ko" to "비밀번호는 최소 6자여야 합니다."
    ),
    "err_enter_email_reset" to mapOf(
        "en" to "Enter a valid email address to reset your password.",
        "tr" to "Şifre sıfırlamak için geçerli bir e-posta adresi girin.",
        "es" to "Introduce un correo válido para restablecer la contraseña.",
        "fr" to "Saisissez un e-mail valide pour réinitialiser le mot de passe.",
        "de" to "Geben Sie eine gültige E-Mail-Adresse zum Zurücksetzen ein.",
        "it" to "Inserisci un'email valida per reimpostare la password.",
        "pt" to "Informe um e-mail válido para redefinir a senha.",
        "ru" to "Введите действительный адрес эл. почты для сброса пароля.",
        "ja" to "パスワードをリセットするには有効なメールアドレスを入力してください。",
        "zh" to "请输入有效的电子邮箱以重置密码。",
        "ar" to "أدخل بريدًا إلكترونيًا صالحًا لإعادة تعيين كلمة المرور.",
        "ko" to "비밀번호를 재설정하려면 유효한 이메일 주소를 입력하세요."
    ),
    "google_sign_in_failed" to mapOf(
        "en" to "Google sign-in failed.", "tr" to "Google girişi başarısız.",
        "es" to "Error al iniciar sesión con Google.", "fr" to "Échec de la connexion Google.",
        "de" to "Google-Anmeldung fehlgeschlagen.", "it" to "Accesso con Google non riuscito.",
        "pt" to "Falha no login com Google.", "ru" to "Не удалось войти через Google.",
        "ja" to "Google ログインに失敗しました。", "zh" to "Google 登录失败。",
        "ar" to "فشل تسجيل الدخول عبر Google.", "ko" to "Google 로그인에 실패했습니다."
    ),
    "firebase_not_configured" to mapOf(
        "en" to "Firebase is not configured. Add app/google-services.json and rebuild.",
        "tr" to "Firebase yapılandırılmadı. app/google-services.json dosyasını ekleyip yeniden derleyin.",
        "es" to "Firebase no está configurado. Añade app/google-services.json y recompila.",
        "fr" to "Firebase n'est pas configuré. Ajoutez app/google-services.json et recompilez.",
        "de" to "Firebase ist nicht konfiguriert. Fügen Sie app/google-services.json hinzu und bauen Sie neu.",
        "it" to "Firebase non è configurato. Aggiungi app/google-services.json e ricompila.",
        "pt" to "O Firebase não está configurado. Adicione app/google-services.json e recompile.",
        "ru" to "Firebase не настроен. Добавьте app/google-services.json и пересоберите.",
        "ja" to "Firebase が設定されていません。app/google-services.json を追加して再ビルドしてください。",
        "zh" to "Firebase 未配置。请添加 app/google-services.json 并重新构建。",
        "ar" to "لم يتم تكوين Firebase. أضف app/google-services.json وأعد البناء.",
        "ko" to "Firebase가 구성되지 않았습니다. app/google-services.json을 추가하고 다시 빌드하세요."
    ),
    "err_session_not_found" to mapOf(
        "en" to "Could not retrieve session information.", "tr" to "Oturum bilgisi alınamadı.",
        "es" to "No se pudo obtener la información de la sesión.", "fr" to "Impossible de récupérer les informations de session.",
        "de" to "Sitzungsinformationen konnten nicht abgerufen werden.", "it" to "Impossibile recuperare le informazioni della sessione.",
        "pt" to "Não foi possível obter as informações da sessão.", "ru" to "Не удалось получить данные сеанса.",
        "ja" to "セッション情報を取得できませんでした。", "zh" to "无法获取会话信息。",
        "ar" to "تعذر استرداد معلومات الجلسة.", "ko" to "세션 정보를 가져올 수 없습니다."
    ),
    "err_account_no_session" to mapOf(
        "en" to "Account created but session information could not be retrieved.",
        "tr" to "Hesap oluşturuldu ancak oturum bilgisi alınamadı.",
        "es" to "Cuenta creada, pero no se pudo obtener la sesión.",
        "fr" to "Compte créé, mais les informations de session sont indisponibles.",
        "de" to "Konto erstellt, aber Sitzungsinformationen fehlen.",
        "it" to "Account creato ma impossibile ottenere la sessione.",
        "pt" to "Conta criada, mas não foi possível obter a sessão.",
        "ru" to "Аккаунт создан, но данные сеанса не получены.",
        "ja" to "アカウントは作成されましたが、セッション情報を取得できませんでした。",
        "zh" to "账户已创建，但无法获取会话信息。",
        "ar" to "تم إنشاء الحساب لكن تعذر استرداد معلومات الجلسة.",
        "ko" to "계정은 생성되었지만 세션 정보를 가져올 수 없습니다."
    ),
    "err_google_session" to mapOf(
        "en" to "Could not open a Google session.", "tr" to "Google oturumu açılamadı.",
        "es" to "No se pudo abrir la sesión de Google.", "fr" to "Impossible d'ouvrir une session Google.",
        "de" to "Google-Sitzung konnte nicht geöffnet werden.", "it" to "Impossibile aprire una sessione Google.",
        "pt" to "Não foi possível abrir a sessão do Google.", "ru" to "Не удалось открыть сеанс Google.",
        "ja" to "Google セッションを開けませんでした。", "zh" to "无法打开 Google 会话。",
        "ar" to "تعذر فتح جلسة Google.", "ko" to "Google 세션을 열 수 없습니다."
    ),
    "reset_email_sent" to mapOf(
        "en" to "A password reset link has been sent to your email.",
        "tr" to "Şifre sıfırlama bağlantısı e-posta adresinize gönderildi.",
        "es" to "Se ha enviado un enlace de restablecimiento a tu correo.",
        "fr" to "Un lien de réinitialisation a été envoyé à votre e-mail.",
        "de" to "Ein Link zum Zurücksetzen wurde an Ihre E-Mail gesendet.",
        "it" to "Un link per reimpostare la password è stato inviato via email.",
        "pt" to "Um link de redefinição foi enviado para seu e-mail.",
        "ru" to "Ссылка для сброса пароля отправлена на вашу почту.",
        "ja" to "パスワード再設定リンクをメールに送信しました。",
        "zh" to "密码重置链接已发送至您的邮箱。",
        "ar" to "تم إرسال رابط إعادة تعيين كلمة المرور إلى بريدك الإلكتروني.",
        "ko" to "비밀번호 재설정 링크가 이메일로 전송되었습니다."
    ),
    "action_completed" to mapOf(
        "en" to "Done.", "tr" to "İşlem tamamlandı.", "es" to "Hecho.",
        "fr" to "Terminé.", "de" to "Fertig.", "it" to "Fatto.",
        "pt" to "Concluído.", "ru" to "Готово.", "ja" to "完了しました。",
        "zh" to "已完成。", "ar" to "تم.", "ko" to "완료되었습니다."
    ),
    "auth_generic_error" to mapOf(
        "en" to "Sign-in failed. Please try again.", "tr" to "Giriş yapılamadı. Lütfen tekrar deneyin.",
        "es" to "Error al iniciar sesión. Inténtalo de nuevo.", "fr" to "Échec de la connexion. Veuillez réessayer.",
        "de" to "Anmeldung fehlgeschlagen. Bitte erneut versuchen.", "it" to "Accesso non riuscito. Riprova.",
        "pt" to "Falha no login. Tente novamente.", "ru" to "Не удалось войти. Попробуйте снова.",
        "ja" to "ログインに失敗しました。もう一度お試しください。", "zh" to "登录失败，请重试。",
        "ar" to "فشل تسجيل الدخول. يرجى المحاولة مرة أخرى.", "ko" to "로그인에 실패했습니다. 다시 시도하세요."
    ),
    "auth_wrong_password" to mapOf(
        "en" to "Incorrect email or password.", "tr" to "E-posta veya şifre hatalı.",
        "es" to "Correo o contraseña incorrectos.", "fr" to "E-mail ou mot de passe incorrect.",
        "de" to "E-Mail oder Passwort ist falsch.", "it" to "Email o password errati.",
        "pt" to "E-mail ou senha incorretos.", "ru" to "Неверная почта или пароль.",
        "ja" to "メールアドレスまたはパスワードが正しくありません。", "zh" to "电子邮箱或密码错误。",
        "ar" to "البريد الإلكتروني أو كلمة المرور غير صحيحة.", "ko" to "이메일 또는 비밀번호가 올바르지 않습니다."
    ),
    "auth_user_not_found" to mapOf(
        "en" to "No account found for this email.", "tr" to "Bu e-posta ile kayıtlı bir hesap bulunamadı.",
        "es" to "No hay ninguna cuenta con este correo.", "fr" to "Aucun compte trouvé pour cet e-mail.",
        "de" to "Kein Konto für diese E-Mail gefunden.", "it" to "Nessun account trovato per questa email.",
        "pt" to "Nenhuma conta encontrada para este e-mail.", "ru" to "Аккаунт с такой почтой не найден.",
        "ja" to "このメールアドレスのアカウントが見つかりません。", "zh" to "未找到使用该邮箱的账户。",
        "ar" to "لم يتم العثور على حساب لهذا البريد.", "ko" to "이 이메일로 등록된 계정이 없습니다."
    ),
    "auth_email_in_use" to mapOf(
        "en" to "This email address is already in use.", "tr" to "Bu e-posta adresi zaten kullanılıyor.",
        "es" to "Este correo ya está en uso.", "fr" to "Cette adresse e-mail est déjà utilisée.",
        "de" to "Diese E-Mail-Adresse wird bereits verwendet.", "it" to "Questo indirizzo email è già in uso.",
        "pt" to "Este e-mail já está em uso.", "ru" to "Этот адрес эл. почты уже используется.",
        "ja" to "このメールアドレスは既に使用されています。", "zh" to "该电子邮箱已被使用。",
        "ar" to "هذا البريد الإلكتروني مستخدم بالفعل.", "ko" to "이미 사용 중인 이메일 주소입니다."
    ),
    "auth_missing_email" to mapOf(
        "en" to "Email address is required.", "tr" to "E-posta adresi gerekli.",
        "es" to "Se requiere correo electrónico.", "fr" to "L'adresse e-mail est requise.",
        "de" to "E-Mail-Adresse ist erforderlich.", "it" to "L'email è obbligatoria.",
        "pt" to "O e-mail é obrigatório.", "ru" to "Требуется адрес эл. почты.",
        "ja" to "メールアドレスが必要です。", "zh" to "需要电子邮箱地址。",
        "ar" to "البريد الإلكتروني مطلوب.", "ko" to "이메일 주소가 필요합니다."
    ),
    "auth_missing_password" to mapOf(
        "en" to "Password is required.", "tr" to "Şifre gerekli.",
        "es" to "Se requiere contraseña.", "fr" to "Le mot de passe est requis.",
        "de" to "Passwort ist erforderlich.", "it" to "La password è obbligatoria.",
        "pt" to "A senha é obrigatória.", "ru" to "Требуется пароль.",
        "ja" to "パスワードが必要です。", "zh" to "需要密码。",
        "ar" to "كلمة المرور مطلوبة.", "ko" to "비밀번호가 필요합니다."
    ),
    "auth_too_many_requests" to mapOf(
        "en" to "Too many attempts. Please try again later.", "tr" to "Çok fazla deneme yapıldı. Lütfen biraz sonra tekrar deneyin.",
        "es" to "Demasiados intentos. Inténtalo más tarde.", "fr" to "Trop de tentatives. Réessayez plus tard.",
        "de" to "Zu viele Versuche. Bitte später erneut versuchen.", "it" to "Troppi tentativi. Riprova più tardi.",
        "pt" to "Muitas tentativas. Tente novamente mais tarde.", "ru" to "Слишком много попыток. Повторите позже.",
        "ja" to "試行回数が多すぎます。しばらくしてから再試行してください。", "zh" to "尝试次数过多，请稍后再试。",
        "ar" to "محاولات كثيرة جدًا. يرجى المحاولة لاحقًا.", "ko" to "시도 횟수가 너무 많습니다. 나중에 다시 시도하세요."
    ),
    "auth_network" to mapOf(
        "en" to "Check your internet connection.", "tr" to "İnternet bağlantınızı kontrol edin.",
        "es" to "Comprueba tu conexión a Internet.", "fr" to "Vérifiez votre connexion Internet.",
        "de" to "Überprüfen Sie Ihre Internetverbindung.", "it" to "Controlla la connessione Internet.",
        "pt" to "Verifique sua conexão com a internet.", "ru" to "Проверьте подключение к интернету.",
        "ja" to "インターネット接続を確認してください。", "zh" to "请检查您的网络连接。",
        "ar" to "تحقق من اتصالك بالإنترنت.", "ko" to "인터넷 연결을 확인하세요."
    ),
    "auth_user_disabled" to mapOf(
        "en" to "This account has been disabled.", "tr" to "Bu hesap devre dışı bırakılmış.",
        "es" to "Esta cuenta ha sido deshabilitada.", "fr" to "Ce compte a été désactivé.",
        "de" to "Dieses Konto wurde deaktiviert.", "it" to "Questo account è stato disabilitato.",
        "pt" to "Esta conta foi desativada.", "ru" to "Этот аккаунт отключён.",
        "ja" to "このアカウントは無効化されています。", "zh" to "该账户已被停用。",
        "ar" to "تم تعطيل هذا الحساب.", "ko" to "이 계정은 비활성화되었습니다."
    ),
    "auth_operation_not_allowed" to mapOf(
        "en" to "Email/password sign-in is not enabled in the Firebase console.",
        "tr" to "E-posta/şifre girişi Firebase konsolunda etkin değil.",
        "es" to "El inicio con correo/contraseña no está habilitado en Firebase.",
        "fr" to "La connexion e-mail/mot de passe n'est pas activée dans Firebase.",
        "de" to "E-Mail/Passwort-Anmeldung ist in der Firebase-Konsole nicht aktiviert.",
        "it" to "L'accesso email/password non è abilitato nella console Firebase.",
        "pt" to "O login por e-mail/senha não está ativado no console do Firebase.",
        "ru" to "Вход по почте/паролю не включён в консоли Firebase.",
        "ja" to "Firebase コンソールでメール/パスワードログインが有効になっていません。",
        "zh" to "Firebase 控制台未启用邮箱/密码登录。",
        "ar" to "تسجيل الدخول بالبريد/كلمة المرور غير مفعّل في وحدة تحكم Firebase.",
        "ko" to "Firebase 콘솔에서 이메일/비밀번호 로그인이 활성화되지 않았습니다."
    ),
    "auth_account_diff_credential" to mapOf(
        "en" to "This email is registered with a different sign-in method.",
        "tr" to "Bu e-posta farklı bir giriş yöntemiyle kayıtlı.",
        "es" to "Este correo está registrado con otro método de acceso.",
        "fr" to "Cet e-mail est enregistré avec une autre méthode de connexion.",
        "de" to "Diese E-Mail ist mit einer anderen Anmeldemethode registriert.",
        "it" to "Questa email è registrata con un altro metodo di accesso.",
        "pt" to "Este e-mail está registrado com outro método de login.",
        "ru" to "Эта почта зарегистрирована другим способом входа.",
        "ja" to "このメールアドレスは別のログイン方法で登録されています。",
        "zh" to "该邮箱已使用其他登录方式注册。",
        "ar" to "هذا البريد مسجل بطريقة تسجيل دخول مختلفة.", "ko" to "이 이메일은 다른 로그인 방식으로 등록되어 있습니다."
    ),
    "auth_requires_recent_login" to mapOf(
        "en" to "Please sign in again to continue.", "tr" to "Bu işlem için yeniden giriş yapmanız gerekiyor.",
        "es" to "Inicia sesión de nuevo para continuar.", "fr" to "Veuillez vous reconnecter pour continuer.",
        "de" to "Bitte melden Sie sich erneut an.", "it" to "Accedi di nuovo per continuare.",
        "pt" to "Entre novamente para continuar.", "ru" to "Войдите снова, чтобы продолжить.",
        "ja" to "続行するには再度ログインしてください。", "zh" to "请重新登录以继续。",
        "ar" to "يرجى تسجيل الدخول مرة أخرى للمتابعة.", "ko" to "계속하려면 다시 로그인하세요."
    ),
    "auth_invalid_action_code" to mapOf(
        "en" to "The link has expired or is invalid.", "tr" to "Bağlantının süresi dolmuş veya geçersiz.",
        "es" to "El enlace ha caducado o no es válido.", "fr" to "Le lien a expiré ou est invalide.",
        "de" to "Der Link ist abgelaufen oder ungültig.", "it" to "Il link è scaduto o non valido.",
        "pt" to "O link expirou ou é inválido.", "ru" to "Ссылка истекла или недействительна.",
        "ja" to "リンクの有効期限が切れているか無効です。", "zh" to "链接已过期或无效。",
        "ar" to "انتهت صلاحية الرابط أو أنه غير صالح.", "ko" to "링크가 만료되었거나 유효하지 않습니다."
    ),
    "google_web_client_missing" to mapOf(
        "en" to "No web client ID found for Google sign-in.", "tr" to "Google girişi için web istemci kimliği bulunamadı.",
        "es" to "No se encontró el ID de cliente web para Google.", "fr" to "Aucun ID client web trouvé pour Google.",
        "de" to "Keine Web-Client-ID für Google-Anmeldung gefunden.", "it" to "Nessun ID client web trovato per Google.",
        "pt" to "Nenhum ID de cliente web encontrado para o Google.", "ru" to "Не найден веб-клиент для входа через Google.",
        "ja" to "Google ログイン用のウェブクライアント ID が見つかりません。",
        "zh" to "未找到用于 Google 登录的 Web 客户端 ID。",
        "ar" to "لم يتم العثور على معرّف عميل ويب لتسجيل الدخول عبر Google.",
        "ko" to "Google 로그인용 웹 클라이언트 ID를 찾을 수 없습니다."
    ),
    "google_credential_missing" to mapOf(
        "en" to "Could not retrieve Google credentials.", "tr" to "Google kimlik bilgisi alınamadı.",
        "es" to "No se pudieron obtener las credenciales de Google.", "fr" to "Impossible d'obtenir les identifiants Google.",
        "de" to "Google-Anmeldedaten konnten nicht abgerufen werden.", "it" to "Impossibile ottenere le credenziali Google.",
        "pt" to "Não foi possível obter as credenciais do Google.", "ru" to "Не удалось получить данные Google.",
        "ja" to "Google の認証情報を取得できませんでした。", "zh" to "无法获取 Google 凭据。",
        "ar" to "تعذر استرداد بيانات اعتماد Google.", "ko" to "Google 자격 증명을 가져올 수 없습니다."
    ),
    "google_no_account" to mapOf(
        "en" to "No Google account found on this device. Please add one.",
        "tr" to "Cihazda kullanılabilir Google hesabı bulunamadı. Lütfen Google hesabı ekleyin.",
        "es" to "No hay ninguna cuenta de Google en este dispositivo. Añade una.",
        "fr" to "Aucun compte Google sur cet appareil. Veuillez en ajouter un.",
        "de" to "Kein Google-Konto auf diesem Gerät. Bitte hinzufügen.",
        "it" to "Nessun account Google sul dispositivo. Aggiungine uno.",
        "pt" to "Nenhuma conta Google neste dispositivo. Adicione uma.",
        "ru" to "На устройстве нет аккаунта Google. Добавьте его.",
        "ja" to "この端末に Google アカウントがありません。追加してください。",
        "zh" to "此设备上没有 Google 账户，请添加一个。",
        "ar" to "لا يوجد حساب Google على هذا الجهاز. يرجى إضافة واحد.",
        "ko" to "이 기기에 Google 계정이 없습니다. 추가하세요."
    ),
    "google_token_unreadable" to mapOf(
        "en" to "Could not read the Google ID token.", "tr" to "Google kimlik belirteci okunamadı.",
        "es" to "No se pudo leer el token de Google.", "fr" to "Impossible de lire le jeton Google.",
        "de" to "Google-ID-Token konnte nicht gelesen werden.", "it" to "Impossibile leggere il token Google.",
        "pt" to "Não foi possível ler o token do Google.", "ru" to "Не удалось прочитать токен Google.",
        "ja" to "Google ID トークンを読み取れませんでした。", "zh" to "无法读取 Google ID 令牌。",
        "ar" to "تعذر قراءة رمز Google.", "ko" to "Google ID 토큰을 읽을 수 없습니다."
    ),
    "lyrics_service_unavailable" to mapOf(
        "en" to "Lyrics service is unavailable.", "tr" to "Şarkı sözü servisi kullanılamıyor.",
        "es" to "El servicio de letras no está disponible.", "fr" to "Le service de paroles est indisponible.",
        "de" to "Songtext-Dienst ist nicht verfügbar.", "it" to "Il servizio testi non è disponibile.",
        "pt" to "O serviço de letras não está disponível.", "ru" to "Сервис текстов песен недоступен.",
        "ja" to "歌詞サービスを利用できません。", "zh" to "歌词服务不可用。",
        "ar" to "خدمة الكلمات غير متاحة.", "ko" to "가사 서비스를 사용할 수 없습니다."
    ),
    "lyrics_not_found" to mapOf(
        "en" to "No lyrics found. Check the song title and artist.",
        "tr" to "Şarkı sözü bulunamadı. Lütfen şarkı adı ve sanatçı bilgilerini kontrol edin.",
        "es" to "No se encontraron letras. Comprueba el título y el artista.",
        "fr" to "Aucune parole trouvée. Vérifiez le titre et l'artiste.",
        "de" to "Kein Songtext gefunden. Prüfen Sie Titel und Künstler.",
        "it" to "Nessun testo trovato. Controlla titolo e artista.",
        "pt" to "Nenhuma letra encontrada. Verifique o título e o artista.",
        "ru" to "Текст не найден. Проверьте название и исполнителя.",
        "ja" to "歌詞が見つかりません。曲名とアーティストを確認してください。",
        "zh" to "未找到歌词，请检查歌曲名称和艺术家。",
        "ar" to "لم يتم العثور على كلمات. تحقق من اسم الأغنية والفنان.",
        "ko" to "가사를 찾을 수 없습니다. 곡명과 아티스트를 확인하세요."
    ),
    "lyrics_search_error" to mapOf(
        "en" to "Search error.", "tr" to "Arama hatası.", "es" to "Error de búsqueda.",
        "fr" to "Erreur de recherche.", "de" to "Suchfehler.", "it" to "Errore di ricerca.",
        "pt" to "Erro de pesquisa.", "ru" to "Ошибка поиска.", "ja" to "検索エラー。",
        "zh" to "搜索出错。", "ar" to "خطأ في البحث.", "ko" to "검색 오류."
    ),
    "lyrics_offline" to mapOf(
        "en" to "No internet connection. A local LRC file or cache can be used for offline lyrics.",
        "tr" to "İnternet bağlantısı yok. Çevrimdışı sözler için yerel LRC dosyası veya önbellek kullanılabilir.",
        "es" to "Sin conexión. Puedes usar un archivo LRC local o la caché.",
        "fr" to "Pas de connexion. Un fichier LRC local ou le cache peut être utilisé.",
        "de" to "Keine Internetverbindung. Eine lokale LRC-Datei oder der Cache kann genutzt werden.",
        "it" to "Nessuna connessione. Puoi usare un file LRC locale o la cache.",
        "pt" to "Sem conexão. Use um arquivo LRC local ou o cache.",
        "ru" to "Нет подключения. Можно использовать локальный LRC-файл или кеш.",
        "ja" to "インターネット接続がありません。ローカル LRC ファイルまたはキャッシュを利用できます。",
        "zh" to "无网络连接，可使用本地 LRC 文件或缓存。",
        "ar" to "لا يوجد اتصال بالإنترنت. يمكن استخدام ملف LRC محلي أو ذاكرة التخزين المؤقت.",
        "ko" to "인터넷 연결이 없습니다. 로컬 LRC 파일이나 캐시를 사용할 수 있습니다."
    ),
    "lyrics_load_error" to mapOf(
        "en" to "Error loading lyrics: %s", "tr" to "Şarkı sözü yüklenirken hata oluştu: %s",
        "es" to "Error al cargar las letras: %s", "fr" to "Erreur lors du chargement des paroles : %s",
        "de" to "Fehler beim Laden des Songtexts: %s", "it" to "Errore nel caricamento del testo: %s",
        "pt" to "Erro ao carregar a letra: %s", "ru" to "Ошибка загрузки текста: %s",
        "ja" to "歌詞の読み込みエラー: %s", "zh" to "加载歌词出错：%s",
        "ar" to "خطأ في تحميل الكلمات: %s", "ko" to "가사 로드 오류: %s"
    ),
    "unknown_error" to mapOf(
        "en" to "Unknown error", "tr" to "Bilinmeyen hata", "es" to "Error desconocido",
        "fr" to "Erreur inconnue", "de" to "Unbekannter Fehler", "it" to "Errore sconosciuto",
        "pt" to "Erro desconhecido", "ru" to "Неизвестная ошибка", "ja" to "不明なエラー",
        "zh" to "未知错误", "ar" to "خطأ غير معروف", "ko" to "알 수 없는 오류"
    ),
    "storage_access" to mapOf(
        "en" to "All files access", "tr" to "Tüm dosyalara erişim",
        "es" to "Acceso a todos los archivos", "fr" to "Accès à tous les fichiers",
        "de" to "Zugriff auf alle Dateien", "it" to "Accesso a tutti i file",
        "pt" to "Acesso a todos os arquivos", "ru" to "Доступ ко всем файлам",
        "ja" to "すべてのファイルへのアクセス", "zh" to "所有文件访问权限",
        "ar" to "الوصول إلى جميع الملفات", "ko" to "모든 파일 접근"
    ),
    "storage_access_desc" to mapOf(
        "en" to "Allow reading .lrc files and writing ID3 tags",
        "tr" to "LRC dosyalarını okumak ve ID3 etiketlerini yazmak için",
        "es" to "Permite leer archivos .lrc y escribir etiquetas ID3",
        "fr" to "Permet de lire les fichiers .lrc et d'écrire les balises ID3",
        "de" to "Erlaubt das Lesen von .lrc-Dateien und Schreiben von ID3-Tags",
        "it" to "Consente di leggere file .lrc e scrivere tag ID3",
        "pt" to "Permite ler arquivos .lrc e gravar tags ID3",
        "ru" to "Чтение файлов .lrc и запись тегов ID3",
        "ja" to ".lrc ファイルの読み取りと ID3 タグの書き込みを許可",
        "zh" to "允许读取 .lrc 文件并写入 ID3 标签",
        "ar" to "السماح بقراءة ملفات .lrc وكتابة علامات ID3",
        "ko" to ".lrc 파일 읽기 및 ID3 태그 쓰기 허용"
    ),
    "storage_access_granted" to mapOf(
        "en" to "Granted", "tr" to "İzin verildi", "es" to "Concedido",
        "fr" to "Accordé", "de" to "Erteilt", "it" to "Concesso",
        "pt" to "Concedido", "ru" to "Разрешено", "ja" to "許可済み",
        "zh" to "已授予", "ar" to "تم المنح", "ko" to "허용됨"
    ),
    "profile" to mapOf(
        "en" to "Profile", "tr" to "Profil", "es" to "Perfil",
        "fr" to "Profil", "de" to "Profil", "it" to "Profilo",
        "pt" to "Perfil", "ru" to "Профиль", "ja" to "プロフィール",
        "zh" to "个人资料", "ar" to "الملف الشخصي", "ko" to "프로필"
    ),
    "vip_premium" to mapOf(
        "en" to "BeatBox VIP Premium 🌟", "tr" to "BeatBox VIP Premium 🌟",
        "es" to "BeatBox VIP Premium 🌟", "fr" to "BeatBox VIP Premium 🌟",
        "de" to "BeatBox VIP Premium 🌟", "it" to "BeatBox VIP Premium 🌟",
        "pt" to "BeatBox VIP Premium 🌟", "ru" to "BeatBox VIP Premium 🌟",
        "ja" to "BeatBox VIP Premium 🌟", "zh" to "BeatBox VIP Premium 🌟",
        "ar" to "BeatBox VIP Premium 🌟", "ko" to "BeatBox VIP Premium 🌟"
    ),
    "speed" to mapOf(
        "en" to "Playback speed", "tr" to "Oynatma hızı", "es" to "Velocidad de reproducción",
        "fr" to "Vitesse de lecture", "de" to "Wiedergabegeschwindigkeit",
        "it" to "Velocità di riproduzione", "pt" to "Velocidade de reprodução",
        "ru" to "Скорость воспроизведения", "ja" to "再生速度", "zh" to "播放速度",
        "ar" to "سرعة التشغيل", "ko" to "재생 속도"
    ),
    "more_options" to mapOf(
        "en" to "More options", "tr" to "Diğer seçenekler", "es" to "Más opciones",
        "fr" to "Plus d'options", "de" to "Weitere Optionen", "it" to "Altre opzioni",
        "pt" to "Mais opções", "ru" to "Ещё", "ja" to "その他のオプション",
        "zh" to "更多选项", "ar" to "خيارات أكثر", "ko" to "추가 옵션"
    ),
    "appearance_title" to mapOf(
        "en" to "Appearance", "tr" to "Görünüm", "es" to "Apariencia", "fr" to "Apparence",
        "de" to "Darstellung", "it" to "Aspetto", "pt" to "Aparência", "ru" to "Оформление",
        "ja" to "外観", "zh" to "外观", "ar" to "المظهر", "ko" to "모양"
    ),
    "appearance_theme" to mapOf(
        "en" to "Theme", "tr" to "Tema", "es" to "Tema", "fr" to "Thème",
        "de" to "Design", "it" to "Tema", "pt" to "Tema", "ru" to "Тема",
        "ja" to "テーマ", "zh" to "主题", "ar" to "السمة", "ko" to "테마"
    ),
    "theme_mode" to mapOf(
        "en" to "Theme mode", "tr" to "Tema modu", "es" to "Modo de tema",
        "fr" to "Mode du thème", "de" to "Designmodus", "it" to "Modalità tema",
        "pt" to "Modo do tema", "ru" to "Режим темы", "ja" to "テーマモード",
        "zh" to "主题模式", "ar" to "وضع السمة", "ko" to "테마 모드"
    ),
    "theme_mode_auto" to mapOf(
        "en" to "Automatic", "tr" to "Otomatik", "es" to "Automático", "fr" to "Automatique",
        "de" to "Automatisch", "it" to "Automatico", "pt" to "Automático", "ru" to "Автоматически",
        "ja" to "自動", "zh" to "自动", "ar" to "تلقائي", "ko" to "자동"
    ),
    "theme_mode_light" to mapOf(
        "en" to "Light", "tr" to "Açık", "es" to "Claro", "fr" to "Clair",
        "de" to "Hell", "it" to "Chiaro", "pt" to "Claro", "ru" to "Светлая",
        "ja" to "ライト", "zh" to "浅色", "ar" to "فاتح", "ko" to "라이트"
    ),
    "theme_mode_dark" to mapOf(
        "en" to "Dark", "tr" to "Koyu", "es" to "Oscuro", "fr" to "Sombre",
        "de" to "Dunkel", "it" to "Scuro", "pt" to "Escuro", "ru" to "Тёмная",
        "ja" to "ダーク", "zh" to "深色", "ar" to "داكن", "ko" to "다크"
    ),
    "pure_black" to mapOf(
        "en" to "Pure black", "tr" to "Zifiri siyah", "es" to "Negro puro",
        "fr" to "Noir pur", "de" to "Reines Schwarz", "it" to "Nero puro",
        "pt" to "Preto puro", "ru" to "Чистый чёрный", "ja" to "ピュアブラック",
        "zh" to "纯黑", "ar" to "أسود نقي", "ko" to "퓨어 블랙"
    ),
    "material_you" to mapOf(
        "en" to "Material You", "tr" to "Material You", "es" to "Material You",
        "fr" to "Material You", "de" to "Material You", "it" to "Material You",
        "pt" to "Material You", "ru" to "Material You", "ja" to "Material You",
        "zh" to "Material You", "ar" to "Material You", "ko" to "Material You"
    ),
    "material_you_desc" to mapOf(
        "en" to "Use wallpaper colors", "tr" to "Duvar kağıdı renklerini kullan",
        "es" to "Usar colores del fondo de pantalla", "fr" to "Utiliser les couleurs du fond d'écran",
        "de" to "Hintergrundbildfarben verwenden", "it" to "Usa i colori dello sfondo",
        "pt" to "Usar cores do papel de parede", "ru" to "Использовать цвета обоев",
        "ja" to "壁紙の色を使用", "zh" to "使用壁纸颜色", "ar" to "استخدام ألوان الخلفية",
        "ko" to "배경 화면 색상 사용"
    ),
    "ui_enhancements" to mapOf(
        "en" to "UI enhancements", "tr" to "Arayüz iyileştirmeleri",
        "es" to "Mejoras de interfaz", "fr" to "Améliorations de l'interface",
        "de" to "UI-Verbesserungen", "it" to "Miglioramenti dell'interfaccia",
        "pt" to "Melhorias da interface", "ru" to "Улучшения интерфейса",
        "ja" to "UIの強化", "zh" to "界面增强", "ar" to "تحسينات الواجهة",
        "ko" to "UI 개선"
    ),
    "ui_enhancements_desc" to mapOf(
        "en" to "Smooth color transitions and motion", "tr" to "Yumuşak renk geçişleri ve hareketler",
        "es" to "Transiciones de color y movimiento suaves",
        "fr" to "Transitions de couleurs et animations fluides",
        "de" to "Sanfte Farbübergänge und Bewegung",
        "it" to "Transizioni di colore e movimento fluide",
        "pt" to "Transições de cor e movimento suaves",
        "ru" to "Плавные переходы цветов и анимация",
        "ja" to "滑らかな色の遷移と動き", "zh" to "平滑的颜色过渡和动画",
        "ar" to "انتقالات ألوان وحركة سلسة", "ko" to "부드러운 색상 전환과 움직임"
    ),
    "motion_blur" to mapOf(
        "en" to "Motion blur", "tr" to "Hareket bulanıklılığı",
        "es" to "Desenfoque de movimiento", "fr" to "Flou de mouvement",
        "de" to "Bewegungsunschärfe", "it" to "Sfocatura di movimento",
        "pt" to "Desfoque de movimento", "ru" to "Смазка движения",
        "ja" to "モーションブラー", "zh" to "运动模糊",
        "ar" to "ضبابية الحركة", "ko" to "모션 블러"
    ),
    "motion_blur_off" to mapOf(
        "en" to "Off", "tr" to "Kapalı", "es" to "Apagado", "fr" to "Désactivé",
        "de" to "Aus", "it" to "Disattivato", "pt" to "Desligado", "ru" to "Выключено",
        "ja" to "オフ", "zh" to "关闭", "ar" to "إيقاف", "ko" to "끔"
    ),
    "motion_blur_low" to mapOf(
        "en" to "Low", "tr" to "Az", "es" to "Bajo", "fr" to "Faible",
        "de" to "Niedrig", "it" to "Basso", "pt" to "Baixo", "ru" to "Слабое",
        "ja" to "弱", "zh" to "低", "ar" to "منخفض", "ko" to "약하게"
    ),
    "motion_blur_medium" to mapOf(
        "en" to "Medium", "tr" to "Orta", "es" to "Medio", "fr" to "Moyen",
        "de" to "Mittel", "it" to "Medio", "pt" to "Médio", "ru" to "Среднее",
        "ja" to "中", "zh" to "中", "ar" to "متوسط", "ko" to "보통"
    ),
    "motion_blur_high" to mapOf(
        "en" to "High", "tr" to "Yüksek", "es" to "Alto", "fr" to "Fort",
        "de" to "Hoch", "it" to "Alto", "pt" to "Alto", "ru" to "Сильное",
        "ja" to "強", "zh" to "高", "ar" to "مرتفع", "ko" to "강하게"
    ),
    "haptic_feedback" to mapOf(
        "en" to "Vibration", "tr" to "Titreşim", "es" to "Vibración", "fr" to "Vibration",
        "de" to "Vibration", "it" to "Vibrazione", "pt" to "Vibração", "ru" to "Вибрация",
        "ja" to "振動", "zh" to "振动", "ar" to "الاهتزاز", "ko" to "진동"
    ),
    "haptic_off" to mapOf(
        "en" to "Off", "tr" to "Kapalı", "es" to "Apagado", "fr" to "Désactivé",
        "de" to "Aus", "it" to "Disattivato", "pt" to "Desligado", "ru" to "Выключено",
        "ja" to "オフ", "zh" to "关闭", "ar" to "إيقاف", "ko" to "끔"
    ),
    "haptic_light" to mapOf(
        "en" to "Light", "tr" to "Hafif", "es" to "Suave", "fr" to "Léger",
        "de" to "Leicht", "it" to "Leggero", "pt" to "Leve", "ru" to "Лёгкая",
        "ja" to "弱", "zh" to "轻", "ar" to "خفيف", "ko" to "약하게"
    ),
    "haptic_strong" to mapOf(
        "en" to "Strong", "tr" to "Güçlü", "es" to "Fuerte", "fr" to "Fort",
        "de" to "Stark", "it" to "Forte", "pt" to "Forte", "ru" to "Сильная",
        "ja" to "強", "zh" to "强", "ar" to "قوي", "ko" to "강하게"
    ),
    "song_artwork_colors" to mapOf(
        "en" to "Album artwork colors", "tr" to "Albüm kapağı renkleri",
        "es" to "Colores de la portada", "fr" to "Couleurs de la pochette",
        "de" to "Coverfarben", "it" to "Colori della copertina",
        "pt" to "Cores da capa", "ru" to "Цвета обложки",
        "ja" to "アルバムアートの色", "zh" to "专辑封面颜色",
        "ar" to "ألوان غلاف الألبوم", "ko" to "앨범 아트 색상"
    ),
    "song_artwork_colors_desc" to mapOf(
        "en" to "Take colors from the playing song's cover",
        "tr" to "Çalan şarkının kapağından renk al",
        "es" to "Tomar colores de la portada de la canción",
        "fr" to "Prendre les couleurs de la pochette du morceau",
        "de" to "Farben vom Cover des laufenden Titels übernehmen",
        "it" to "Prendi i colori dalla copertina del brano",
        "pt" to "Usar cores da capa da música",
        "ru" to "Брать цвета с обложки играющей песни",
        "ja" to "再生中の曲のジャケットから色を取得",
        "zh" to "从正在播放的歌曲封面取色",
        "ar" to "أخذ الألوان من غلاف الأغنية المشغلة",
        "ko" to "재생 중인 곡의 커버에서 색상 추출"
    ),
    "palette_style" to mapOf(
        "en" to "Palette style", "tr" to "Palet stili", "es" to "Estilo de paleta",
        "fr" to "Style de palette", "de" to "Palettenstil", "it" to "Stile tavolozza",
        "pt" to "Estilo da paleta", "ru" to "Стиль палитры", "ja" to "パレットスタイル",
        "zh" to "调色板风格", "ar" to "نمط اللوحة", "ko" to "팔레트 스타일"
    ),
    "palette_tonal_spot" to mapOf(
        "en" to "Tonal spot", "tr" to "Tonlu leke", "es" to "Punto tonal",
        "fr" to "Tonalité ponctuelle", "de" to "Tonale Fläche", "it" to "Punto tonale",
        "pt" to "Ponto tonal", "ru" to "Тональное пятно", "ja" to "トーナルスポット",
        "zh" to "色调点", "ar" to "بقعة لونية", "ko" to "톤 스팟"
    ),
    "palette_vibrant" to mapOf(
        "en" to "Vibrant", "tr" to "Canlı", "es" to "Vibrante", "fr" to "Vibrant",
        "de" to "Lebendig", "it" to "Vivace", "pt" to "Vibrante", "ru" to "Яркая",
        "ja" to "ビビッド", "zh" to "鲜艳", "ar" to "نابض بالحياة", "ko" to "비비드"
    ),
    "palette_expressive" to mapOf(
        "en" to "Expressive", "tr" to "İfadeci", "es" to "Expresivo", "fr" to "Expressif",
        "de" to "Ausdrucksstark", "it" to "Espressivo", "pt" to "Expressivo",
        "ru" to "Выразительная", "ja" to "エクスプレッシブ", "zh" to "表现力",
        "ar" to "تعبيري", "ko" to "익스프레시브"
    ),
    "palette_rainbow" to mapOf(
        "en" to "Rainbow", "tr" to "Gökkuşağı", "es" to "Arcoíris", "fr" to "Arc-en-ciel",
        "de" to "Regenbogen", "it" to "Arcobaleno", "pt" to "Arco-íris", "ru" to "Радуга",
        "ja" to "レインボー", "zh" to "彩虹", "ar" to "قوس قزح", "ko" to "레인보우"
    ),
    "palette_fruit_salad" to mapOf(
        "en" to "Fruit salad", "tr" to "Meyve salatası", "es" to "Ensalada de frutas",
        "fr" to "Salade de fruits", "de" to "Fruchtsalat", "it" to "Macedonia",
        "pt" to "Salada de frutas", "ru" to "Фруктовый салат", "ja" to "フルーツサラダ",
        "zh" to "水果沙拉", "ar" to "سلطة الفواكه", "ko" to "프루트 샐러드"
    ),
    "palette_monochrome" to mapOf(
        "en" to "Monochrome", "tr" to "Tek renk", "es" to "Monocromático",
        "fr" to "Monochrome", "de" to "Monochrom", "it" to "Monocromatico",
        "pt" to "Monocromático", "ru" to "Монохромная", "ja" to "モノクローム",
        "zh" to "单色", "ar" to "أحادي اللون", "ko" to "모노크롬"
    ),
    "palette_neutral" to mapOf(
        "en" to "Neutral", "tr" to "Nötr", "es" to "Neutro", "fr" to "Neutre",
        "de" to "Neutral", "it" to "Neutro", "pt" to "Neutro", "ru" to "Нейтральная",
        "ja" to "ニュートラル", "zh" to "中性", "ar" to "محايد", "ko" to "뉴트럴"
    ),
    "palette_content" to mapOf(
        "en" to "Content", "tr" to "İçerik", "es" to "Contenido", "fr" to "Contenu",
        "de" to "Inhalt", "it" to "Contenuto", "pt" to "Conteúdo", "ru" to "Контентная",
        "ja" to "コンテンツ", "zh" to "内容", "ar" to "المحتوى", "ko" to "콘텐츠"
    ),
    "theme_color" to mapOf(
        "en" to "Theme color", "tr" to "Tema rengi", "es" to "Color del tema",
        "fr" to "Couleur du thème", "de" to "Designfarbe", "it" to "Colore del tema",
        "pt" to "Cor do tema", "ru" to "Цвет темы", "ja" to "テーマカラー",
        "zh" to "主题颜色", "ar" to "لون السمة", "ko" to "테마 색상"
    ),
    "theme_color_desc" to mapOf(
        "en" to "Base color of the app palette", "tr" to "Uygulama paletinin temel rengi",
        "es" to "Color base de la paleta de la app", "fr" to "Couleur de base de la palette",
        "de" to "Basisfarbe der App-Palette", "it" to "Colore base della tavolozza",
        "pt" to "Cor base da paleta do app", "ru" to "Базовый цвет палитры приложения",
        "ja" to "アプリのパレットの基本色", "zh" to "应用调色板的基础色",
        "ar" to "اللون الأساسي للوحة التطبيق", "ko" to "앱 팔레트의 기본 색상"
    ),
    "color_hex" to mapOf(
        "en" to "Color code (HEX)", "tr" to "Renk kodu (HEX)", "es" to "Código de color (HEX)",
        "fr" to "Code couleur (HEX)", "de" to "Farbcode (HEX)", "it" to "Codice colore (HEX)",
        "pt" to "Código de cor (HEX)", "ru" to "Код цвета (HEX)", "ja" to "カラーコード（HEX）",
        "zh" to "颜色代码（HEX）", "ar" to "رمز اللون (HEX)", "ko" to "색상 코드 (HEX)"
    ),
    "theme_preview" to mapOf(
        "en" to "Live preview", "tr" to "Canlı önizleme", "es" to "Vista previa en vivo",
        "fr" to "Aperçu en direct", "de" to "Live-Vorschau", "it" to "Anteprima live",
        "pt" to "Prévia ao vivo", "ru" to "Живой предпросмотр", "ja" to "ライブプレビュー",
        "zh" to "实时预览", "ar" to "معاينة مباشرة", "ko" to "실시간 미리보기"
    ),
    "theme_preview_title" to mapOf(
        "en" to "Your music, your colors", "tr" to "Müziğin, renklerin",
        "es" to "Tu música, tus colores", "fr" to "Ta musique, tes couleurs",
        "de" to "Deine Musik, deine Farben", "it" to "La tua musica, i tuoi colori",
        "pt" to "Sua música, suas cores", "ru" to "Твоя музыка — твои цвета",
        "ja" to "あなたの音楽、あなたの色", "zh" to "你的音乐，你的色彩",
        "ar" to "موسيقاك، ألوانك", "ko" to "당신의 음악, 당신의 색"
    ),
    "theme_preview_subtitle" to mapOf(
        "en" to "This is how the palette looks", "tr" to "Palet böyle görünüyor",
        "es" to "Así se ve la paleta", "fr" to "Voici à quoi ressemble la palette",
        "de" to "So sieht die Palette aus", "it" to "Ecco come appare la tavolozza",
        "pt" to "É assim que a paleta fica", "ru" to "Так выглядит палитра",
        "ja" to "パレットはこんな感じ", "zh" to "调色板效果预览",
        "ar" to "هكذا تبدو اللوحة", "ko" to "팔레트 미리보기"
    ),
    "playback" to mapOf(
        "en" to "Playback", "tr" to "Oynatma", "es" to "Reproducción", "fr" to "Lecture",
        "de" to "Wiedergabe", "it" to "Riproduzione", "pt" to "Reprodução",
        "ru" to "Воспроизведение", "ja" to "再生", "zh" to "播放",
        "ar" to "التشغيل", "ko" to "재생"
    ),
    "integrations" to mapOf(
        "en" to "Integrations", "tr" to "Entegrasyonlar",
        "es" to "Integraciones", "fr" to "Intégrations",
        "de" to "Integrationen", "it" to "Integrazioni",
        "pt" to "Integrações", "ru" to "Интеграции",
        "ja" to "連携", "zh" to "集成",
        "ar" to "التكاملات", "ko" to "연동"
    ),
    "integrations_desc" to mapOf(
        "en" to "Scrobbling and lyrics sources", "tr" to "Scrobble ve şarkı sözü kaynakları",
        "es" to "Scrobbling y fuentes de letras", "fr" to "Scrobbling et sources de paroles",
        "de" to "Scrobbling und Songtextquellen", "it" to "Scrobbling e fonti dei testi",
        "pt" to "Scrobbling e fontes de letras", "ru" to "Скробблинг и источники текстов",
        "ja" to "スクロブルと歌詞ソース", "zh" to "记录播放与歌词来源",
        "ar" to "مزامنة الاستماع ومصادر كلمات الأغاني", "ko" to "스크로블링 및 가사 소스"
    ),
    "listenbrainz" to mapOf(
        "en" to "ListenBrainz", "tr" to "ListenBrainz",
        "es" to "ListenBrainz", "fr" to "ListenBrainz",
        "de" to "ListenBrainz", "it" to "ListenBrainz",
        "pt" to "ListenBrainz", "ru" to "ListenBrainz",
        "ja" to "ListenBrainz", "zh" to "ListenBrainz",
        "ar" to "ListenBrainz", "ko" to "ListenBrainz"
    ),
    "listenbrainz_enabled" to mapOf(
        "en" to "Scrobble to ListenBrainz", "tr" to "ListenBrainz'e scrobble et",
        "es" to "Hacer scrobble en ListenBrainz", "fr" to "Scrobbler sur ListenBrainz",
        "de" to "An ListenBrainz scrobbeln", "it" to "Scrobbla su ListenBrainz",
        "pt" to "Fazer scrobble no ListenBrainz", "ru" to "Скробблить в ListenBrainz",
        "ja" to "ListenBrainzにスクロブル", "zh" to "向 ListenBrainz 记录播放",
        "ar" to "مزامنة الاستماع مع ListenBrainz", "ko" to "ListenBrainz에 스크로블"
    ),
    "listenbrainz_desc" to mapOf(
        "en" to "Send your listening history with a personal token", "tr" to "Dinleme geçmişini kişisel token ile gönder",
        "es" to "Envía tu historial de escucha con un token personal", "fr" to "Envoyez votre historique d'écoute avec un jeton personnel",
        "de" to "Sende deinen Hörverlauf mit einem persönlichen Token", "it" to "Invia la tua cronologia di ascolto con un token personale",
        "pt" to "Envie seu histórico de audição com um token pessoal", "ru" to "Отправляйте историю прослушиваний с помощью личного токена",
        "ja" to "個人トークンで再生履歴を送信します", "zh" to "使用个人令牌发送你的收听历史",
        "ar" to "أرسل سجل استماعك باستخدام رمز شخصي", "ko" to "개인 토큰으로 청취 기록을 전송합니다"
    ),
    "listenbrainz_token" to mapOf(
        "en" to "ListenBrainz token", "tr" to "ListenBrainz token'ı",
        "es" to "Token de ListenBrainz", "fr" to "Jeton ListenBrainz",
        "de" to "ListenBrainz-Token", "it" to "Token ListenBrainz",
        "pt" to "Token do ListenBrainz", "ru" to "Токен ListenBrainz",
        "ja" to "ListenBrainz トークン", "zh" to "ListenBrainz 令牌",
        "ar" to "رمز ListenBrainz", "ko" to "ListenBrainz 토큰"
    ),
    "listenbrainz_token_missing" to mapOf(
        "en" to "No token configured", "tr" to "Token ayarlanmadı",
        "es" to "No hay token configurado", "fr" to "Aucun jeton configuré",
        "de" to "Kein Token konfiguriert", "it" to "Nessun token configurato",
        "pt" to "Nenhum token configurado", "ru" to "Токен не задан",
        "ja" to "トークンが未設定です", "zh" to "未配置令牌",
        "ar" to "لم يتم تعيين رمز", "ko" to "설정된 토큰 없음"
    ),
    "listenbrainz_token_hint" to mapOf(
        "en" to "Create a token at listenbrainz.org/profile and paste it here.", "tr" to "listenbrainz.org/profile adresinden token oluşturup buraya yapıştırın.",
        "es" to "Crea un token en listenbrainz.org/profile y pégalo aquí.", "fr" to "Créez un jeton sur listenbrainz.org/profile et collez-le ici.",
        "de" to "Erstelle ein Token auf listenbrainz.org/profile und füge es hier ein.", "it" to "Crea un token su listenbrainz.org/profile e incollalo qui.",
        "pt" to "Crie um token em listenbrainz.org/profile e cole-o aqui.", "ru" to "Создайте токен на listenbrainz.org/profile и вставьте его сюда.",
        "ja" to "listenbrainz.org/profile でトークンを作成し、ここに貼り付けてください。", "zh" to "在 listenbrainz.org/profile 创建令牌并粘贴到此处。",
        "ar" to "أنشئ رمزًا من listenbrainz.org/profile والصقه هنا.", "ko" to "listenbrainz.org/profile에서 토큰을 만들어 여기에 붙여넣으세요."
    ),
    "now_playing" to mapOf(
        "en" to "Send now playing", "tr" to "Şimdi çalıyor gönder",
        "es" to "Enviar canción actual", "fr" to "Envoyer le titre en cours",
        "de" to "Aktuellen Titel senden", "it" to "Invia brano in riproduzione",
        "pt" to "Enviar música atual", "ru" to "Отправлять текущий трек",
        "ja" to "再生中の曲を送信", "zh" to "发送当前播放",
        "ar" to "إرسال المقطع الحالي", "ko" to "현재 재생 중인 곡 전송"
    ),
    "test_connection" to mapOf(
        "en" to "Test connection", "tr" to "Bağlantıyı test et",
        "es" to "Probar conexión", "fr" to "Tester la connexion",
        "de" to "Verbindung testen", "it" to "Verifica connessione",
        "pt" to "Testar conexão", "ru" to "Проверить подключение",
        "ja" to "接続テスト", "zh" to "测试连接",
        "ar" to "اختبار الاتصال", "ko" to "연결 테스트"
    ),
    "connected_as" to mapOf(
        "en" to "Connected as %s", "tr" to "%s olarak bağlandı",
        "es" to "Conectado como %s", "fr" to "Connecté en tant que %s",
        "de" to "Verbunden als %s", "it" to "Connesso come %s",
        "pt" to "Conectado como %s", "ru" to "Подключено как %s",
        "ja" to "%s として接続済み", "zh" to "已连接为 %s",
        "ar" to "متصل باسم %s", "ko" to "%s(으)로 연결됨"
    ),
    "connection_failed" to mapOf(
        "en" to "Connection failed: %s", "tr" to "Bağlantı başarısız: %s",
        "es" to "Error de conexión: %s", "fr" to "Échec de connexion : %s",
        "de" to "Verbindung fehlgeschlagen: %s", "it" to "Connessione non riuscita: %s",
        "pt" to "Falha na conexão: %s", "ru" to "Ошибка подключения: %s",
        "ja" to "接続に失敗しました: %s", "zh" to "连接失败：%s",
        "ar" to "فشل الاتصال: %s", "ko" to "연결 실패: %s"
    ),
    "lyrics_providers" to mapOf(
        "en" to "Lyrics providers", "tr" to "Şarkı sözü kaynakları",
        "es" to "Proveedores de letras", "fr" to "Sources de paroles",
        "de" to "Songtextanbieter", "it" to "Fonti dei testi",
        "pt" to "Provedores de letras", "ru" to "Источники текстов",
        "ja" to "歌詞プロバイダー", "zh" to "歌词来源",
        "ar" to "مصادر كلمات الأغاني", "ko" to "가사 제공자"
    ),
    "lyrics_providers_desc" to mapOf(
        "en" to "Sources are searched in order; turn off the ones you do not want.", "tr" to "Kaynaklar sırayla denenir; istemediklerinizi kapatın.",
        "es" to "Las fuentes se buscan en orden; desactiva las que no quieras.", "fr" to "Les sources sont interrogées dans l'ordre ; désactivez celles que vous ne voulez pas.",
        "de" to "Quellen werden der Reihe nach durchsucht; deaktiviere unerwünschte.", "it" to "Le fonti vengono cercate in ordine; disattiva quelle che non desideri.",
        "pt" to "As fontes são buscadas em ordem; desative as que não quiser.", "ru" to "Источники проверяются по порядку; отключите ненужные.",
        "ja" to "ソースは順番に検索されます。不要なものはオフにしてください。", "zh" to "按顺序搜索各来源，可关闭不需要的来源。",
        "ar" to "يتم البحث في المصادر بالترتيب؛ عطّل ما لا تريده.", "ko" to "소스를 순서대로 검색합니다. 원하지 않는 소스는 끄세요."
    ),
    "lyrics_settings" to mapOf(
        "en" to "Lyrics screen", "tr" to "Şarkı sözü ekranı",
        "es" to "Pantalla de letras", "fr" to "Écran des paroles",
        "de" to "Songtextansicht", "it" to "Schermata testi",
        "pt" to "Tela de letras", "ru" to "Экран текстов",
        "ja" to "歌詞画面", "zh" to "歌词界面",
        "ar" to "شاشة كلمات الأغاني", "ko" to "가사 화면"
    ),
    "lyrics_size_hint" to mapOf(
        "en" to "Text size: %s sp", "tr" to "Metin boyutu: %s sp",
        "es" to "Tamaño de texto: %s sp", "fr" to "Taille du texte : %s sp",
        "de" to "Textgröße: %s sp", "it" to "Dimensione testo: %s sp",
        "pt" to "Tamanho do texto: %s sp", "ru" to "Размер текста: %s sp",
        "ja" to "文字サイズ: %s sp", "zh" to "文字大小：%s sp",
        "ar" to "حجم النص: %s sp", "ko" to "글자 크기: %s sp"
    ),
    "lyrics_glow" to mapOf(
        "en" to "Glow on active line", "tr" to "Aktif satırda ışıma",
        "es" to "Brillo en la línea activa", "fr" to "Lueur sur la ligne active",
        "de" to "Leuchten auf aktiver Zeile", "it" to "Bagliore sulla riga attiva",
        "pt" to "Brilho na linha ativa", "ru" to "Свечение активной строки",
        "ja" to "再生中の行を発光", "zh" to "当前行发光",
        "ar" to "توهج السطر النشط", "ko" to "현재 줄 발광 효과"
    ),
    "lyrics_click_seek" to mapOf(
        "en" to "Tap a line to seek", "tr" to "Satıra dokununca o ana atla",
        "es" to "Toca una línea para ir a ella", "fr" to "Touchez une ligne pour y aller",
        "de" to "Zeile antippen zum Springen", "it" to "Tocca una riga per saltare lì",
        "pt" to "Toque em uma linha para avançar", "ru" to "Нажмите на строку для перемотки",
        "ja" to "行をタップしてシーク", "zh" to "点击歌词跳转播放",
        "ar" to "اضغط على سطر للانتقال إليه", "ko" to "줄을 눌러 해당 위치로 이동"
    ),
    "token" to mapOf(
        "en" to "Token", "tr" to "Token",
        "es" to "Token", "fr" to "Jeton",
        "de" to "Token", "it" to "Token",
        "pt" to "Token", "ru" to "Токен",
        "ja" to "トークン", "zh" to "令牌",
        "ar" to "الرمز", "ko" to "토큰"
    ),
    "set" to mapOf(
        "en" to "Set", "tr" to "Ayarla",
        "es" to "Establecer", "fr" to "Définir",
        "de" to "Festlegen", "it" to "Imposta",
        "pt" to "Definir", "ru" to "Задать",
        "ja" to "設定", "zh" to "设置",
        "ar" to "تعيين", "ko" to "설정"
    ),
    "lyrics_options" to mapOf(
        "en" to "Lyrics options", "tr" to "Şarkı sözü seçenekleri",
        "es" to "Opciones de letras", "fr" to "Options des paroles",
        "de" to "Songtextoptionen", "it" to "Opzioni testi",
        "pt" to "Opções de letras", "ru" to "Параметры текста",
        "ja" to "歌詞オプション", "zh" to "歌词选项",
        "ar" to "خيارات كلمات الأغاني", "ko" to "가사 옵션"
    ),
    "lyrics_copy" to mapOf(
        "en" to "Copy lyrics", "tr" to "Sözleri kopyala",
        "es" to "Copiar letras", "fr" to "Copier les paroles",
        "de" to "Songtext kopieren", "it" to "Copia testo",
        "pt" to "Copiar letra", "ru" to "Копировать текст",
        "ja" to "歌詞をコピー", "zh" to "复制歌词",
        "ar" to "نسخ الكلمات", "ko" to "가사 복사"
    ),
    "tag_edit" to mapOf(
        "en" to "Edit tags", "tr" to "Etiketi düzenle",
        "es" to "Editar etiquetas", "fr" to "Modifier les tags",
        "de" to "Tags bearbeiten", "it" to "Modifica tag",
        "pt" to "Editar tags", "ru" to "Изменить теги",
        "ja" to "タグを編集", "zh" to "编辑标签",
        "ar" to "تعديل الوسوم", "ko" to "태그 편집"
    ),
    "tag_title" to mapOf(
        "en" to "Song title", "tr" to "Şarkı adı",
        "es" to "Título de la canción", "fr" to "Titre de la chanson",
        "de" to "Titel", "it" to "Titolo brano",
        "pt" to "Título da música", "ru" to "Название песни",
        "ja" to "曲名", "zh" to "歌曲标题",
        "ar" to "عنوان الأغنية", "ko" to "곡 제목"
    ),
    "tag_artist" to mapOf(
        "en" to "Artist", "tr" to "Sanatçı",
        "es" to "Artista", "fr" to "Artiste",
        "de" to "Künstler", "it" to "Artista",
        "pt" to "Artista", "ru" to "Исполнитель",
        "ja" to "アーティスト", "zh" to "歌手",
        "ar" to "الفنان", "ko" to "아티스트"
    ),
    "tag_album" to mapOf(
        "en" to "Album", "tr" to "Albüm",
        "es" to "Álbum", "fr" to "Album",
        "de" to "Album", "it" to "Album",
        "pt" to "Álbum", "ru" to "Альбом",
        "ja" to "アルバム", "zh" to "专辑",
        "ar" to "الألبوم", "ko" to "앨범"
    ),
    "tag_saved" to mapOf(
        "en" to "Tags saved", "tr" to "Etiket kaydedildi",
        "es" to "Etiquetas guardadas", "fr" to "Tags enregistrés",
        "de" to "Tags gespeichert", "it" to "Tag salvati",
        "pt" to "Tags salvas", "ru" to "Теги сохранены",
        "ja" to "タグを保存しました", "zh" to "标签已保存",
        "ar" to "تم حفظ الوسوم", "ko" to "태그가 저장되었습니다"
    ),
    "tag_failed" to mapOf(
        "en" to "Could not save tags", "tr" to "Etiket kaydedilemedi",
        "es" to "No se pudieron guardar las etiquetas", "fr" to "Impossible d'enregistrer les tags",
        "de" to "Tags konnten nicht gespeichert werden", "it" to "Impossibile salvare i tag",
        "pt" to "Não foi possível salvar as tags", "ru" to "Не удалось сохранить теги",
        "ja" to "タグを保存できませんでした", "zh" to "无法保存标签",
        "ar" to "تعذر حفظ الوسوم", "ko" to "태그를 저장할 수 없습니다"
    ),
    "search_history" to mapOf(
        "en" to "Recent searches", "tr" to "Son aramalar",
        "es" to "Búsquedas recientes", "fr" to "Recherches récentes",
        "de" to "Letzte Suchen", "it" to "Ricerche recenti",
        "pt" to "Buscas recentes", "ru" to "Недавние запросы",
        "ja" to "最近の検索", "zh" to "最近搜索",
        "ar" to "عمليات البحث الأخيرة", "ko" to "최근 검색어"
    ),
    "search_history_clear" to mapOf(
        "en" to "Clear", "tr" to "Temizle",
        "es" to "Borrar", "fr" to "Effacer",
        "de" to "Löschen", "it" to "Cancella",
        "pt" to "Limpar", "ru" to "Очистить",
        "ja" to "消去", "zh" to "清除",
        "ar" to "مسح", "ko" to "지우기"
    ),
    "queue_remove" to mapOf(
        "en" to "Remove from queue", "tr" to "Sıradan çıkar",
        "es" to "Quitar de la cola", "fr" to "Retirer de la file",
        "de" to "Aus Warteschlange entfernen", "it" to "Rimuovi dalla coda",
        "pt" to "Remover da fila", "ru" to "Убрать из очереди",
        "ja" to "キューから削除", "zh" to "从队列移除",
        "ar" to "إزالة من قائمة الانتظار", "ko" to "대기열에서 제거"
    ),
    "queue_move_up" to mapOf(
        "en" to "Move up", "tr" to "Yukarı taşı",
        "es" to "Subir", "fr" to "Monter",
        "de" to "Nach oben", "it" to "Sposta su",
        "pt" to "Mover para cima", "ru" to "Вверх",
        "ja" to "上へ移動", "zh" to "上移",
        "ar" to "تحريك لأعلى", "ko" to "위로 이동"
    ),
    "queue_move_down" to mapOf(
        "en" to "Move down", "tr" to "Aşağı taşı",
        "es" to "Bajar", "fr" to "Descendre",
        "de" to "Nach unten", "it" to "Sposta giù",
        "pt" to "Mover para baixo", "ru" to "Вниз",
        "ja" to "下へ移動", "zh" to "下移",
        "ar" to "تحريك لأسفل", "ko" to "아래로 이동"
    ),
    "queue_drag_handle" to mapOf(
        "en" to "Drag to reorder", "tr" to "Sıralamak için sürükle",
        "es" to "Arrastra para reordenar", "fr" to "Glisser pour réorganiser",
        "de" to "Ziehen zum Sortieren", "it" to "Trascina per riordinare",
        "pt" to "Arraste para reordenar", "ru" to "Перетащите для сортировки",
        "ja" to "ドラッグして並び替え", "zh" to "拖动以排序",
        "ar" to "اسحب لإعادة الترتيب", "ko" to "드래그하여 순서 변경"
    ),
    "tools_title" to mapOf(
        "en" to "Tools", "tr" to "Araçlar",
        "es" to "Herramientas", "fr" to "Outils",
        "de" to "Werkzeuge", "it" to "Strumenti",
        "pt" to "Ferramentas", "ru" to "Инструменты",
        "ja" to "ツール", "zh" to "工具",
        "ar" to "الأدوات", "ko" to "도구"
    ),
    "tools_sleep_custom" to mapOf(
        "en" to "Custom time", "tr" to "Süre seç",
        "es" to "Tiempo personalizado", "fr" to "Durée personnalisée",
        "de" to "Eigene Zeit", "it" to "Tempo personalizzato",
        "pt" to "Tempo personalizado", "ru" to "Своё время",
        "ja" to "カスタム時間", "zh" to "自定义时间",
        "ar" to "وقت مخصص", "ko" to "사용자 지정 시간"
    ),
    "tools_sleep_stop" to mapOf(
        "en" to "Stop timer", "tr" to "Zamanlayıcıyı durdur",
        "es" to "Detener temporizador", "fr" to "Arrêter le minuteur",
        "de" to "Timer stoppen", "it" to "Ferma timer",
        "pt" to "Parar temporizador", "ru" to "Остановить таймер",
        "ja" to "タイマーを停止", "zh" to "停止计时器",
        "ar" to "إيقاف المؤقت", "ko" to "타이머 중지"
    ),
    "rate_title" to mapOf(
        "en" to "Rate", "tr" to "Puanla",
        "es" to "Calificar", "fr" to "Noter",
        "de" to "Bewerten", "it" to "Valuta",
        "pt" to "Avaliar", "ru" to "Оценить",
        "ja" to "評価", "zh" to "评分",
        "ar" to "تقييم", "ko" to "평가하기"
    ),
    "top_rated" to mapOf(
        "en" to "Best rated", "tr" to "En çok 5 yıldız",
        "es" to "Mejor valoradas", "fr" to "Les mieux notées",
        "de" to "Am besten bewertet", "it" to "Più votati",
        "pt" to "Mais bem avaliadas", "ru" to "Лучшие оценки",
        "ja" to "高評価", "zh" to "最高评分",
        "ar" to "الأعلى تقييمًا", "ko" to "최고 평점"
    ),
    "shuffle_least_played" to mapOf(
        "en" to "Play less-heard songs more", "tr" to "Az dinlenenleri daha çok çal",
        "es" to "Reproducir más las menos escuchadas", "fr" to "Favoriser les moins écoutées",
        "de" to "Selten gespielte bevorzugen", "it" to "Favorisci i brani meno ascoltati",
        "pt" to "Tocar mais as menos ouvidas", "ru" to "Чаще включать редкие треки",
        "ja" to "再生の少ない曲を優先", "zh" to "优先播放较少听的歌曲",
        "ar" to "تشغيل الأقل استماعًا أكثر", "ko" to "적게 들은 곡 더 자주 재생"
    ),
    "shuffle_least_played_desc" to mapOf(
        "en" to "In shuffle, songs you play less come up more.", "tr" to "Karışık çalmada az dinlediğin şarkılar öne çıkar.",
        "es" to "En aleatorio, salen más las canciones que menos escuchas.", "fr" to "En aléatoire, les titres moins écoutés passent plus souvent.",
        "de" to "Bei Zufallswiedergabe laufen seltener gehörte Titel häufiger.", "it" to "In riproduzione casuale escono più spesso i brani meno ascoltati.",
        "pt" to "No aleatório, músicas menos ouvidas aparecem com mais frequência.", "ru" to "В случайном порядке реже слушаемые песни попадаются чаще.",
        "ja" to "シャッフル時に再生回数の少ない曲が出やすくなります。", "zh" to "随机播放时，听得少的歌曲会更常出现。",
        "ar" to "في الوضع العشوائي، تظهر الأغاني الأقل استماعًا أكثر.", "ko" to "셔플 재생 시 적게 들은 곡이 더 자주 나옵니다."
    ),
    "car_mode" to mapOf(
        "en" to "Car mode", "tr" to "Araba modu",
        "es" to "Modo coche", "fr" to "Mode voiture",
        "de" to "Automodus", "it" to "Modalità auto",
        "pt" to "Modo carro", "ru" to "Режим вождения",
        "ja" to "ドライブモード", "zh" to "车载模式",
        "ar" to "وضع السيارة", "ko" to "차량 모드"
    ),
    "car_mode_exit" to mapOf(
        "en" to "Exit car mode", "tr" to "Araba modundan çık",
        "es" to "Salir del modo coche", "fr" to "Quitter le mode voiture",
        "de" to "Automodus beenden", "it" to "Esci dalla modalità auto",
        "pt" to "Sair do modo carro", "ru" to "Выйти из режима вождения",
        "ja" to "ドライブモードを終了", "zh" to "退出车载模式",
        "ar" to "الخروج من وضع السيارة", "ko" to "차량 모드 종료"
    ),
    "backup_export" to mapOf(
        "en" to "Export backup", "tr" to "Yedek al",
        "es" to "Exportar copia", "fr" to "Exporter la sauvegarde",
        "de" to "Sicherung exportieren", "it" to "Esporta backup",
        "pt" to "Exportar backup", "ru" to "Экспорт копии",
        "ja" to "バックアップを保存", "zh" to "导出备份",
        "ar" to "تصدير نسخة احتياطية", "ko" to "백업 내보내기"
    ),
    "backup_export_desc" to mapOf(
        "en" to "Playlists, favorites, ratings and settings in one file.", "tr" to "Listeler, favoriler, puanlar ve ayarlar tek dosyada.",
        "es" to "Listas, favoritos, valoraciones y ajustes en un archivo.", "fr" to "Listes, favoris, notes et réglages dans un seul fichier.",
        "de" to "Playlists, Favoriten, Bewertungen und Einstellungen in einer Datei.", "it" to "Playlist, preferiti, valutazioni e impostazioni in un file.",
        "pt" to "Playlists, favoritos, avaliações e ajustes em um arquivo.", "ru" to "Плейлисты, избранное, оценки и настройки в одном файле.",
        "ja" to "プレイリスト、お気に入り、評価、設定を1つのファイルに。", "zh" to "将歌单、收藏、评分和设置保存到单个文件。",
        "ar" to "قوائم التشغيل والمفضلة والتقييمات والإعدادات في ملف واحد.", "ko" to "재생목록, 즐겨찾기, 평점 및 설정을 한 파일에 저장합니다."
    ),
    "backup_import" to mapOf(
        "en" to "Restore backup", "tr" to "Yedeği geri yükle",
        "es" to "Restaurar copia", "fr" to "Restaurer la sauvegarde",
        "de" to "Sicherung wiederherstellen", "it" to "Ripristina backup",
        "pt" to "Restaurar backup", "ru" to "Восстановить копию",
        "ja" to "バックアップを復元", "zh" to "恢复备份",
        "ar" to "استعادة نسخة احتياطية", "ko" to "백업 복원"
    ),
    "backup_import_desc" to mapOf(
        "en" to "Load a backup file from the phone or computer.", "tr" to "Telefon veya bilgisayardaki yedek dosyasını yükle.",
        "es" to "Carga un archivo de copia desde el teléfono o el ordenador.", "fr" to "Chargez une sauvegarde depuis le téléphone ou l'ordinateur.",
        "de" to "Lade eine Sicherungsdatei vom Handy oder Computer.", "it" to "Carica un file di backup dal telefono o dal computer.",
        "pt" to "Carregue um arquivo de backup do celular ou computador.", "ru" to "Загрузите файл копии с телефона или компьютера.",
        "ja" to "スマホやパソコンからバックアップファイルを読み込みます。", "zh" to "从手机或电脑加载备份文件。",
        "ar" to "حمّل ملف نسخة احتياطية من الهاتف أو الكمبيوتر.", "ko" to "휴대폰이나 컴퓨터에서 백업 파일을 불러옵니다."
    ),
    "backup_saved" to mapOf(
        "en" to "Backup saved", "tr" to "Yedek kaydedildi",
        "es" to "Copia guardada", "fr" to "Sauvegarde enregistrée",
        "de" to "Sicherung gespeichert", "it" to "Backup salvato",
        "pt" to "Backup salvo", "ru" to "Копия сохранена",
        "ja" to "バックアップを保存しました", "zh" to "备份已保存",
        "ar" to "تم حفظ النسخة الاحتياطية", "ko" to "백업이 저장되었습니다"
    ),
    "backup_restored" to mapOf(
        "en" to "Backup restored", "tr" to "Yedek geri yüklendi",
        "es" to "Copia restaurada", "fr" to "Sauvegarde restaurée",
        "de" to "Sicherung wiederhergestellt", "it" to "Backup ripristinato",
        "pt" to "Backup restaurado", "ru" to "Копия восстановлена",
        "ja" to "バックアップを復元しました", "zh" to "备份已恢复",
        "ar" to "تمت استعادة النسخة الاحتياطية", "ko" to "백업이 복원되었습니다"
    ),
    "backup_failed" to mapOf(
        "en" to "Backup failed", "tr" to "Yedekleme başarısız",
        "es" to "Error en la copia", "fr" to "Échec de la sauvegarde",
        "de" to "Sicherung fehlgeschlagen", "it" to "Backup non riuscito",
        "pt" to "Falha no backup", "ru" to "Ошибка резервного копирования",
        "ja" to "バックアップに失敗しました", "zh" to "备份失败",
        "ar" to "فشل النسخ الاحتياطي", "ko" to "백업 실패"
    ),
    "lyrics_copy_line" to mapOf(
        "en" to "Copy line", "tr" to "Sözü kopyala",
        "es" to "Copiar línea", "fr" to "Copier la ligne",
        "de" to "Zeile kopieren", "it" to "Copia riga",
        "pt" to "Copiar verso", "ru" to "Копировать строку",
        "ja" to "この行をコピー", "zh" to "复制该行",
        "ar" to "نسخ السطر", "ko" to "줄 복사"
    ),
    "lyrics_line_copied" to mapOf(
        "en" to "Line copied", "tr" to "Söz kopyalandı",
        "es" to "Línea copiada", "fr" to "Ligne copiée",
        "de" to "Zeile kopiert", "it" to "Riga copiata",
        "pt" to "Verso copiado", "ru" to "Строка скопирована",
        "ja" to "行をコピーしました", "zh" to "已复制该行",
        "ar" to "تم نسخ السطر", "ko" to "줄이 복사되었습니다"
    ),
    "lyrics_share_text" to mapOf(
        "en" to "Share as text", "tr" to "Yazı olarak paylaş",
        "es" to "Compartir como texto", "fr" to "Partager en texte",
        "de" to "Als Text teilen", "it" to "Condividi come testo",
        "pt" to "Compartilhar como texto", "ru" to "Поделиться текстом",
        "ja" to "テキストで共有", "zh" to "以文本分享",
        "ar" to "مشاركة كنص", "ko" to "텍스트로 공유"
    ),
    "lyrics_share_card_line" to mapOf(
        "en" to "Share as lyric card", "tr" to "Söz kartı olarak paylaş",
        "es" to "Compartir como tarjeta de letra", "fr" to "Partager en carte de paroles",
        "de" to "Als Songtextkarte teilen", "it" to "Condividi come scheda testo",
        "pt" to "Compartilhar como cartão de letra", "ru" to "Поделиться карточкой текста",
        "ja" to "歌詞カードで共有", "zh" to "以歌词卡片分享",
        "ar" to "مشاركة كبطاقة كلمات", "ko" to "가사 카드로 공유"
    ),
    "lyrics_sync_title" to mapOf(
        "en" to "Lyric sync", "tr" to "Söz senkronu",
        "es" to "Sincronización de letra", "fr" to "Synchronisation des paroles",
        "de" to "Songtext-Synchronisierung", "it" to "Sincronizzazione testo",
        "pt" to "Sincronização da letra", "ru" to "Синхронизация текста",
        "ja" to "歌詞の同期", "zh" to "歌词同步",
        "ar" to "مزامنة الكلمات", "ko" to "가사 싱크"
    ),
    "lyrics_sync_hint" to mapOf(
        "en" to "Increase if lyrics appear too early, decrease if they appear too late.", "tr" to "Söz erken geliyorsa artır, geç geliyorsa azalt.",
        "es" to "Aumenta si la letra aparece antes; reduce si aparece tarde.", "fr" to "Augmentez si les paroles sont en avance, diminuez si elles sont en retard.",
        "de" to "Erhöhen, wenn der Text zu früh kommt; verringern, wenn zu spät.", "it" to "Aumenta se il testo è in anticipo, diminuisci se è in ritardo.",
        "pt" to "Aumente se a letra aparecer cedo demais; diminua se atrasar.", "ru" to "Увеличьте, если текст спешит, уменьшите, если отстаёт.",
        "ja" to "歌詞が早い場合は増やし、遅い場合は減らしてください。", "zh" to "若歌词偏早请增大，偏晚请减小。",
        "ar" to "زِد القيمة إذا ظهرت الكلمات مبكرًا، وأنقصها إذا تأخرت.", "ko" to "가사가 빠르면 늘리고, 느리면 줄이세요."
    ),
    "lyrics_sync_value" to mapOf(
        "en" to "Offset: %s s", "tr" to "Kayma: %s sn",
        "es" to "Desfase: %s s", "fr" to "Décalage : %s s",
        "de" to "Versatz: %s s", "it" to "Sfasamento: %s s",
        "pt" to "Deslocamento: %s s", "ru" to "Смещение: %s с",
        "ja" to "オフセット: %s 秒", "zh" to "偏移：%s 秒",
        "ar" to "الإزاحة: %s ث", "ko" to "오프셋: %s초"
    ),
    "lyrics_sync_reset" to mapOf(
        "en" to "Reset", "tr" to "Sıfırla",
        "es" to "Restablecer", "fr" to "Réinitialiser",
        "de" to "Zurücksetzen", "it" to "Reimposta",
        "pt" to "Redefinir", "ru" to "Сбросить",
        "ja" to "リセット", "zh" to "重置",
        "ar" to "إعادة ضبط", "ko" to "초기화"
    ),
    "lyrics_fullscreen" to mapOf(
        "en" to "Full-screen lyrics", "tr" to "Tam ekran söz",
        "es" to "Letras a pantalla completa", "fr" to "Paroles en plein écran",
        "de" to "Vollbild-Songtext", "it" to "Testi a schermo intero",
        "pt" to "Letras em tela cheia", "ru" to "Текст на весь экран",
        "ja" to "全画面歌詞", "zh" to "全屏歌词",
        "ar" to "كلمات بملء الشاشة", "ko" to "전체 화면 가사"
    ),
    "lyrics_auto_scroll" to mapOf(
        "en" to "Auto-scroll", "tr" to "Otomatik kaydır",
        "es" to "Desplazamiento automático", "fr" to "Défilement automatique",
        "de" to "Automatisches Scrollen", "it" to "Scorrimento automatico",
        "pt" to "Rolagem automática", "ru" to "Автопрокрутка",
        "ja" to "自動スクロール", "zh" to "自动滚动",
        "ar" to "التمرير التلقائي", "ko" to "자동 스크롤"
    ),
    "lyrics_fullscreen_exit" to mapOf(
        "en" to "Exit full screen", "tr" to "Tam ekrandan çık",
        "es" to "Salir de pantalla completa", "fr" to "Quitter le plein écran",
        "de" to "Vollbild verlassen", "it" to "Esci da schermo intero",
        "pt" to "Sair da tela cheia", "ru" to "Выйти из полного экрана",
        "ja" to "全画面を終了", "zh" to "退出全屏",
        "ar" to "الخروج من ملء الشاشة", "ko" to "전체 화면 종료"
    ),
    "lyrics_line_spacing" to mapOf(
        "en" to "Line spacing: %s", "tr" to "Satır aralığı: %s",
        "es" to "Interlineado: %s", "fr" to "Interligne : %s",
        "de" to "Zeilenabstand: %s", "it" to "Interlinea: %s",
        "pt" to "Espaçamento: %s", "ru" to "Интервал: %s",
        "ja" to "行間: %s", "zh" to "行距：%s",
        "ar" to "تباعد الأسطر: %s", "ko" to "줄 간격: %s"
    ),
    "lyrics_progressive_blur" to mapOf(
        "en" to "Progressive blur", "tr" to "Kademeli bulanıklaştırma",
        "es" to "Desenfoque progresivo", "fr" to "Flou progressif",
        "de" to "Fortschreitende Unschärfe", "it" to "Sfocatura progressiva",
        "pt" to "Desfoque progressivo", "ru" to "Плавное размытие",
        "ja" to "段階的ぼかし", "zh" to "渐进模糊",
        "ar" to "تمويه تدريجي", "ko" to "점진적 흐림"
    ),
    "lyrics_show_translation" to mapOf(
        "en" to "Show translation", "tr" to "Çeviriyi göster",
        "es" to "Mostrar traducción", "fr" to "Afficher la traduction",
        "de" to "Übersetzung anzeigen", "it" to "Mostra traduzione",
        "pt" to "Mostrar tradução", "ru" to "Показать перевод",
        "ja" to "翻訳を表示", "zh" to "显示翻译",
        "ar" to "عرض الترجمة", "ko" to "번역 표시"
    ),
    "lyrics_show_romanization" to mapOf(
        "en" to "Show romanization", "tr" to "Romanizasyonu göster",
        "es" to "Mostrar romanización", "fr" to "Afficher la romanisation",
        "de" to "Romanisierung anzeigen", "it" to "Mostra romanizzazione",
        "pt" to "Mostrar romanização", "ru" to "Показать романизацию",
        "ja" to "ローマ字表記を表示", "zh" to "显示罗马音",
        "ar" to "عرض النطق اللاتيني", "ko" to "로마자 표기 표시"
    ),
    "lyrics_copied" to mapOf(
        "en" to "Lyrics copied", "tr" to "Sözler kopyalandı",
        "es" to "Letras copiadas", "fr" to "Paroles copiées",
        "de" to "Songtext kopiert", "it" to "Testo copiato",
        "pt" to "Letra copiada", "ru" to "Текст скопирован",
        "ja" to "歌詞をコピーしました", "zh" to "已复制歌词",
        "ar" to "تم نسخ الكلمات", "ko" to "가사가 복사되었습니다"
    ),
    "lyrics_reload" to mapOf(
        "en" to "Reload (ignore cache)", "tr" to "Yeniden yükle (önbelleği yok say)",
        "es" to "Recargar (ignorar caché)", "fr" to "Recharger (ignorer le cache)",
        "de" to "Neu laden (Cache ignorieren)", "it" to "Ricarica (ignora cache)",
        "pt" to "Recarregar (ignorar cache)", "ru" to "Обновить (без кэша)",
        "ja" to "再読み込み（キャッシュ無視）", "zh" to "重新加载（忽略缓存）",
        "ar" to "إعادة التحميل (تجاهل الذاكرة المؤقتة)", "ko" to "다시 불러오기 (캐시 무시)"
    ),
    "update_available" to mapOf(
        "en" to "Update available", "tr" to "Güncelleme hazır",
        "es" to "Actualización disponible", "fr" to "Mise à jour disponible",
        "de" to "Update verfügbar", "it" to "Aggiornamento disponibile",
        "pt" to "Atualização disponível", "ru" to "Доступно обновление",
        "ja" to "アップデートがあります", "zh" to "有可用更新",
        "ar" to "يتوفر تحديث", "ko" to "업데이트 가능"
    ),
    "update_version" to mapOf(
        "en" to "New version", "tr" to "Yeni sürüm",
        "es" to "Nueva versión", "fr" to "Nouvelle version",
        "de" to "Neue Version", "it" to "Nuova versione",
        "pt" to "Nova versão", "ru" to "Новая версия",
        "ja" to "新しいバージョン", "zh" to "新版本",
        "ar" to "إصدار جديد", "ko" to "새 버전"
    ),
    "update_download" to mapOf(
        "en" to "Download", "tr" to "İndir",
        "es" to "Descargar", "fr" to "Télécharger",
        "de" to "Herunterladen", "it" to "Scarica",
        "pt" to "Baixar", "ru" to "Скачать",
        "ja" to "ダウンロード", "zh" to "下载",
        "ar" to "تنزيل", "ko" to "다운로드"
    ),
    "update_later" to mapOf(
        "en" to "Later", "tr" to "Sonra",
        "es" to "Más tarde", "fr" to "Plus tard",
        "de" to "Später", "it" to "Più tardi",
        "pt" to "Mais tarde", "ru" to "Позже",
        "ja" to "後で", "zh" to "稍后",
        "ar" to "لاحقًا", "ko" to "나중에"
    ),
    "update_downloading" to mapOf(
        "en" to "Downloading update…", "tr" to "Güncelleme indiriliyor…",
        "es" to "Descargando actualización…", "fr" to "Téléchargement de la mise à jour…",
        "de" to "Update wird heruntergeladen…", "it" to "Download dell'aggiornamento…",
        "pt" to "Baixando atualização…", "ru" to "Загрузка обновления…",
        "ja" to "アップデートをダウンロード中…", "zh" to "正在下载更新…",
        "ar" to "جارٍ تنزيل التحديث…", "ko" to "업데이트 다운로드 중…"
    ),
    "update_install_permission" to mapOf(
        "en" to "Allow installing apps from BeatBox, then try again.", "tr" to "BeatBox'tan uygulama yüklemeye izin verip tekrar deneyin.",
        "es" to "Permite instalar aplicaciones desde BeatBox e inténtalo de nuevo.", "fr" to "Autorisez l'installation d'applis depuis BeatBox, puis réessayez.",
        "de" to "Erlaube die Installation von Apps aus BeatBox und versuche es erneut.", "it" to "Consenti l'installazione di app da BeatBox, poi riprova.",
        "pt" to "Permita instalar apps a partir do BeatBox e tente novamente.", "ru" to "Разрешите установку приложений из BeatBox и повторите попытку.",
        "ja" to "BeatBox からのアプリインストールを許可して、もう一度お試しください。", "zh" to "请允许通过 BeatBox 安装应用后重试。",
        "ar" to "اسمح بتثبيت التطبيقات من BeatBox ثم أعد المحاولة.", "ko" to "BeatBox에서 앱 설치를 허용한 뒤 다시 시도하세요."
    ),
    "update_install_failed" to mapOf(
        "en" to "Could not install the update.", "tr" to "Güncelleme yüklenemedi.",
        "es" to "No se pudo instalar la actualización.", "fr" to "Impossible d'installer la mise à jour.",
        "de" to "Update konnte nicht installiert werden.", "it" to "Impossibile installare l'aggiornamento.",
        "pt" to "Não foi possível instalar a atualização.", "ru" to "Не удалось установить обновление.",
        "ja" to "アップデートをインストールできませんでした。", "zh" to "无法安装更新。",
        "ar" to "تعذر تثبيت التحديث.", "ko" to "업데이트를 설치할 수 없습니다."
    ),
    "update_ready" to mapOf(
        "en" to "Ready to install", "tr" to "Kuruluma hazır",
        "es" to "Listo para instalar", "fr" to "Prêt à installer",
        "de" to "Bereit zur Installation", "it" to "Pronto per l'installazione",
        "pt" to "Pronto para instalar", "ru" to "Готово к установке",
        "ja" to "インストールの準備完了", "zh" to "准备安装",
        "ar" to "جاهز للتثبيت", "ko" to "설치 준비 완료"
    ),
    "update_install" to mapOf(
        "en" to "Install and restart", "tr" to "Kur ve yeniden başlat",
        "es" to "Instalar y reiniciar", "fr" to "Installer et redémarrer",
        "de" to "Installieren und neu starten", "it" to "Installa e riavvia",
        "pt" to "Instalar e reiniciar", "ru" to "Установить и перезапустить",
        "ja" to "インストールして再起動", "zh" to "安装并重启",
        "ar" to "تثبيت وإعادة تشغيل", "ko" to "설치 및 다시 시작"
    ),
    "update_check" to mapOf(
        "en" to "Check for updates", "tr" to "Güncellemeyi kontrol et",
        "es" to "Buscar actualizaciones", "fr" to "Rechercher des mises à jour",
        "de" to "Nach Updates suchen", "it" to "Controlla aggiornamenti",
        "pt" to "Verificar atualizações", "ru" to "Проверить обновления",
        "ja" to "アップデートを確認", "zh" to "检查更新",
        "ar" to "التحقق من التحديثات", "ko" to "업데이트 확인"
    ),
    "update_check_desc" to mapOf(
        "en" to "Look for a newer version now", "tr" to "Şimdi yeni sürüm var mı bak",
        "es" to "Buscar una versión más reciente ahora", "fr" to "Vérifier s'il existe une nouvelle version",
        "de" to "Jetzt nach einer neueren Version suchen", "it" to "Cerca subito una versione più recente",
        "pt" to "Procurar uma versão mais recente agora", "ru" to "Проверить наличие новой версии сейчас",
        "ja" to "今すぐ新しいバージョンを確認します", "zh" to "立即查找新版本",
        "ar" to "ابحث عن إصدار أحدث الآن", "ko" to "지금 새 버전을 확인합니다"
    ),
    "update_up_to_date" to mapOf(
        "en" to "You are on the latest version.", "tr" to "Uygulama güncel.",
        "es" to "Tienes la última versión.", "fr" to "Vous avez la dernière version.",
        "de" to "Du verwendest die neueste Version.", "it" to "Hai già l'ultima versione.",
        "pt" to "Você já está na versão mais recente.", "ru" to "У вас установлена последняя версия.",
        "ja" to "最新バージョンです。", "zh" to "当前已是最新版本。",
        "ar" to "أنت تستخدم أحدث إصدار.", "ko" to "최신 버전을 사용 중입니다."
    ),
    "update_check_failed" to mapOf(
        "en" to "Could not reach the update server.", "tr" to "Güncelleme sunucusuna ulaşılamadı.",
        "es" to "No se pudo conectar al servidor de actualizaciones.", "fr" to "Impossible de joindre le serveur de mise à jour.",
        "de" to "Update-Server nicht erreichbar.", "it" to "Impossibile raggiungere il server degli aggiornamenti.",
        "pt" to "Não foi possível acessar o servidor de atualizações.", "ru" to "Не удалось связаться с сервером обновлений.",
        "ja" to "アップデートサーバーに接続できませんでした。", "zh" to "无法连接到更新服务器。",
        "ar" to "تعذر الوصول إلى خادم التحديثات.", "ko" to "업데이트 서버에 연결할 수 없습니다."
    ),
    "seek_position" to mapOf(
        "en" to "Playback position", "tr" to "Çalma konumu",
        "es" to "Posición de reproducción", "fr" to "Position de lecture",
        "de" to "Wiedergabeposition", "it" to "Posizione di riproduzione",
        "pt" to "Posição de reprodução", "ru" to "Позиция воспроизведения",
        "ja" to "再生位置", "zh" to "播放位置",
        "ar" to "موضع التشغيل", "ko" to "재생 위치"
    ),
    "share_card_title" to mapOf(
        "en" to "Lyric card", "tr" to "Söz kartı",
        "es" to "Tarjeta de letra", "fr" to "Carte de paroles",
        "de" to "Songtextkarte", "it" to "Scheda testo",
        "pt" to "Cartão de letra", "ru" to "Карточка текста",
        "ja" to "歌詞カード", "zh" to "歌词卡片",
        "ar" to "بطاقة كلمات", "ko" to "가사 카드"
    ),
    "share_card_template" to mapOf(
        "en" to "Template", "tr" to "Şablon",
        "es" to "Plantilla", "fr" to "Modèle",
        "de" to "Vorlage", "it" to "Modello",
        "pt" to "Modelo", "ru" to "Шаблон",
        "ja" to "テンプレート", "zh" to "模板",
        "ar" to "القالب", "ko" to "템플릿"
    ),
    "share_card_select_lines" to mapOf(
        "en" to "Pick up to %d lines for the card", "tr" to "Kart için en fazla %d söz seç",
        "es" to "Elige hasta %d líneas para la tarjeta", "fr" to "Choisissez jusqu'à %d lignes pour la carte",
        "de" to "Wähle bis zu %d Zeilen für die Karte", "it" to "Scegli fino a %d righe per la scheda",
        "pt" to "Escolha até %d linhas para o cartão", "ru" to "Выберите до %d строк для карточки",
        "ja" to "カード用に最大 %d 行を選択", "zh" to "最多为卡片选择 %d 行",
        "ar" to "اختر حتى %d أسطر للبطاقة", "ko" to "카드에 넣을 줄을 최대 %d개 선택"
    ),
    "share_format_post" to mapOf(
        "en" to "Post 4:5", "tr" to "Gönderi 4:5",
        "es" to "Publicación 4:5", "fr" to "Publication 4:5",
        "de" to "Beitrag 4:5", "it" to "Post 4:5",
        "pt" to "Post 4:5", "ru" to "Пост 4:5",
        "ja" to "投稿 4:5", "zh" to "帖子 4:5",
        "ar" to "منشور 4:5", "ko" to "게시물 4:5"
    ),
    "share_format_story" to mapOf(
        "en" to "Story 9:16", "tr" to "Story 9:16",
        "es" to "Historia 9:16", "fr" to "Story 9:16",
        "de" to "Story 9:16", "it" to "Storia 9:16",
        "pt" to "Story 9:16", "ru" to "История 9:16",
        "ja" to "ストーリー 9:16", "zh" to "快拍 9:16",
        "ar" to "قصة 9:16", "ko" to "스토리 9:16"
    ),
    "share_card_save" to mapOf(
        "en" to "Save", "tr" to "Kaydet",
        "es" to "Guardar", "fr" to "Enregistrer",
        "de" to "Speichern", "it" to "Salva",
        "pt" to "Salvar", "ru" to "Сохранить",
        "ja" to "保存", "zh" to "保存",
        "ar" to "حفظ", "ko" to "저장"
    ),
    "share_card_saved" to mapOf(
        "en" to "Card saved to the gallery.", "tr" to "Kart galeriye kaydedildi.",
        "es" to "Tarjeta guardada en la galería.", "fr" to "Carte enregistrée dans la galerie.",
        "de" to "Karte in der Galerie gespeichert.", "it" to "Scheda salvata nella galleria.",
        "pt" to "Cartão salvo na galeria.", "ru" to "Карточка сохранена в галерее.",
        "ja" to "カードをギャラリーに保存しました。", "zh" to "卡片已保存到相册。",
        "ar" to "تم حفظ البطاقة في المعرض.", "ko" to "카드가 갤러리에 저장되었습니다."
    ),
    "share_card_save_failed" to mapOf(
        "en" to "Could not save the card. Share it instead.", "tr" to "Kart kaydedilemedi. Paylaşmayı dene.",
        "es" to "No se pudo guardar la tarjeta. Compártela en su lugar.", "fr" to "Impossible d'enregistrer la carte. Partagez-la plutôt.",
        "de" to "Karte konnte nicht gespeichert werden. Teile sie stattdessen.", "it" to "Impossibile salvare la scheda. Condividila invece.",
        "pt" to "Não foi possível salvar o cartão. Tente compartilhar.", "ru" to "Не удалось сохранить карточку. Попробуйте поделиться.",
        "ja" to "カードを保存できませんでした。共有をお試しください。", "zh" to "无法保存卡片，请改为分享。",
        "ar" to "تعذر حفظ البطاقة. جرّب مشاركتها بدلاً من ذلك.", "ko" to "카드를 저장할 수 없습니다. 대신 공유해 보세요."
    ),
    "share_card_instagram" to mapOf(
        "en" to "Instagram story", "tr" to "Instagram story",
        "es" to "Historia de Instagram", "fr" to "Story Instagram",
        "de" to "Instagram-Story", "it" to "Storia di Instagram",
        "pt" to "Story do Instagram", "ru" to "История Instagram",
        "ja" to "Instagram ストーリー", "zh" to "Instagram 快拍",
        "ar" to "قصة Instagram", "ko" to "Instagram 스토리"
    ),
    "share_card_video" to mapOf(
        "en" to "Create song video", "tr" to "Söz videosu oluştur",
        "es" to "Crear video musical", "fr" to "Créer une vidéo musicale",
        "de" to "Songvideo erstellen", "it" to "Crea video musicale",
        "pt" to "Criar vídeo da música", "ru" to "Создать видео с текстом",
        "ja" to "歌詞動画を作成", "zh" to "制作歌词视频",
        "ar" to "إنشاء فيديو للأغنية", "ko" to "노래 영상 만들기"
    ),
    "share_card_video_working" to mapOf(
        "en" to "Preparing video… %s", "tr" to "Video hazırlanıyor… %s",
        "es" to "Preparando video… %s", "fr" to "Préparation de la vidéo… %s",
        "de" to "Video wird vorbereitet… %s", "it" to "Preparazione video… %s",
        "pt" to "Preparando vídeo… %s", "ru" to "Подготовка видео… %s",
        "ja" to "動画を準備中… %s", "zh" to "正在准备视频… %s",
        "ar" to "جارٍ تجهيز الفيديو… %s", "ko" to "영상 준비 중… %s"
    ),
    "share_card_video_share" to mapOf(
        "en" to "Share video", "tr" to "Videoyu paylaş",
        "es" to "Compartir video", "fr" to "Partager la vidéo",
        "de" to "Video teilen", "it" to "Condividi video",
        "pt" to "Compartilhar vídeo", "ru" to "Поделиться видео",
        "ja" to "動画を共有", "zh" to "分享视频",
        "ar" to "مشاركة الفيديو", "ko" to "영상 공유"
    ),
    "share_card_video_failed" to mapOf(
        "en" to "Could not create the video.", "tr" to "Video oluşturulamadı.",
        "es" to "No se pudo crear el video.", "fr" to "Impossible de créer la vidéo.",
        "de" to "Video konnte nicht erstellt werden.", "it" to "Impossibile creare il video.",
        "pt" to "Não foi possível criar o vídeo.", "ru" to "Не удалось создать видео.",
        "ja" to "動画を作成できませんでした。", "zh" to "无法创建视频。",
        "ar" to "تعذر إنشاء الفيديو.", "ko" to "영상을 만들 수 없습니다."
    ),
    "share_card_video_codec_failed" to mapOf(
        "en" to "The video encoder on this device did not work. Try this card as an image instead.", "tr" to "Bu cihazdaki video kodlayıcı çalışmadı. Kartı görsel olarak paylaşmayı dene.",
        "es" to "El codificador de video de este dispositivo no funcionó. Prueba a compartir esta tarjeta como imagen.", "fr" to "L'encodeur vidéo de cet appareil n'a pas fonctionné. Essayez cette carte en image.",
        "de" to "Der Video-Encoder auf diesem Gerät hat nicht funktioniert. Teile diese Karte stattdessen als Bild.", "it" to "Il codificatore video su questo dispositivo non ha funzionato. Prova a condividere la scheda come immagine.",
        "pt" to "O codificador de vídeo deste dispositivo não funcionou. Tente compartilhar este cartão como imagem.", "ru" to "Видеокодер на этом устройстве не сработал. Попробуйте отправить карточку как изображение.",
        "ja" to "この端末の動画エンコーダーが動作しませんでした。画像として共有してみてください。", "zh" to "此设备的视频编码器无法工作，请尝试将卡片作为图片分享。",
        "ar" to "لم يعمل مُرمّز الفيديو على هذا الجهاز. جرّب مشاركة البطاقة كصورة.", "ko" to "이 기기의 비디오 인코더가 작동하지 않았습니다. 대신 이미지로 공유해 보세요."
    ),
    "share_card_video_hint" to mapOf(
        "en" to "The song's sound is added to the video. Lyrics and music move together.", "tr" to "Şarkının sesi videoya eklenir. Sözler ve müzik birlikte akar.",
        "es" to "El audio de la canción se añade al video. Letras y música avanzan juntas.", "fr" to "Le son de la chanson est ajouté à la vidéo. Paroles et musique avancent ensemble.",
        "de" to "Der Ton des Songs wird dem Video hinzugefügt. Text und Musik laufen synchron.", "it" to "L'audio del brano viene aggiunto al video. Testo e musica procedono insieme.",
        "pt" to "O áudio da música é adicionado ao vídeo. Letra e música fluem juntas.", "ru" to "Звук песни добавляется в видео. Текст и музыка идут синхронно.",
        "ja" to "動画に曲の音声が追加され、歌詞と音楽が一緒に流れます。", "zh" to "视频会加入歌曲音频，歌词与音乐同步滚动。",
        "ar" to "تُضاف صوتيات الأغنية إلى الفيديو لتتزامن الكلمات مع الموسيقى.", "ko" to "영상에 노래 오디오가 추가되어 가사와 음악이 함께 흐릅니다."
    ),
    "share_card_video_length" to mapOf(
        "en" to "Video length", "tr" to "Video süresi",
        "es" to "Duración del video", "fr" to "Durée de la vidéo",
        "de" to "Videolänge", "it" to "Durata video",
        "pt" to "Duração do vídeo", "ru" to "Длительность видео",
        "ja" to "動画の長さ", "zh" to "视频时长",
        "ar" to "مدة الفيديو", "ko" to "영상 길이"
    ),
    "share_card_seconds" to mapOf(
        "en" to "%d s", "tr" to "%d sn",
        "es" to "%d s", "fr" to "%d s",
        "de" to "%d s", "it" to "%d s",
        "pt" to "%d s", "ru" to "%d с",
        "ja" to "%d 秒", "zh" to "%d 秒",
        "ar" to "%d ث", "ko" to "%d초"
    ),
    "card_font_title" to mapOf(
        "en" to "Font", "tr" to "Yazı tipi",
        "es" to "Fuente", "fr" to "Police",
        "de" to "Schriftart", "it" to "Carattere",
        "pt" to "Fonte", "ru" to "Шрифт",
        "ja" to "フォント", "zh" to "字体",
        "ar" to "الخط", "ko" to "글꼴"
    ),
    "card_font_sans" to mapOf(
        "en" to "Plain", "tr" to "Düz",
        "es" to "Normal", "fr" to "Simple",
        "de" to "Einfach", "it" to "Semplice",
        "pt" to "Simples", "ru" to "Обычный",
        "ja" to "標準", "zh" to "默认",
        "ar" to "بسيط", "ko" to "기본"
    ),
    "card_font_serif" to mapOf(
        "en" to "Serif", "tr" to "Serif",
        "es" to "Serif", "fr" to "Serif",
        "de" to "Serif", "it" to "Serif",
        "pt" to "Serif", "ru" to "Serif",
        "ja" to "セリフ", "zh" to "衬线",
        "ar" to "Serif", "ko" to "세리프"
    ),
    "card_font_mono" to mapOf(
        "en" to "Mono", "tr" to "Mono",
        "es" to "Mono", "fr" to "Mono",
        "de" to "Mono", "it" to "Mono",
        "pt" to "Mono", "ru" to "Mono",
        "ja" to "モノ", "zh" to "等宽",
        "ar" to "Mono", "ko" to "고정폭"
    ),
    "card_font_condensed" to mapOf(
        "en" to "Slim", "tr" to "İnce",
        "es" to "Fina", "fr" to "Condensée",
        "de" to "Schmal", "it" to "Compatto",
        "pt" to "Estreita", "ru" to "Узкий",
        "ja" to "細身", "zh" to "窄体",
        "ar" to "رفيع", "ko" to "슬림"
    ),
    "card_template_spotify" to mapOf(
        "en" to "Spotify", "tr" to "Spotify",
        "es" to "Spotify", "fr" to "Spotify",
        "de" to "Spotify", "it" to "Spotify",
        "pt" to "Spotify", "ru" to "Spotify",
        "ja" to "Spotify", "zh" to "Spotify",
        "ar" to "Spotify", "ko" to "Spotify"
    ),
    "card_gallery" to mapOf(
        "en" to "My cards", "tr" to "Kartlarım",
        "es" to "Mis tarjetas", "fr" to "Mes cartes",
        "de" to "Meine Karten", "it" to "Le mie schede",
        "pt" to "Meus cartões", "ru" to "Мои карточки",
        "ja" to "マイカード", "zh" to "我的卡片",
        "ar" to "بطاقاتي", "ko" to "내 카드"
    ),
    "card_gallery_empty" to mapOf(
        "en" to "No cards yet. Create one from the card page.", "tr" to "Henüz kart yok. Kart sayfasından oluştur.",
        "es" to "Aún no hay tarjetas. Crea una desde la página de tarjetas.", "fr" to "Aucune carte pour l'instant. Créez-en une depuis la page des cartes.",
        "de" to "Noch keine Karten. Erstelle eine auf der Kartenseite.", "it" to "Nessuna scheda al momento. Creane una dalla pagina delle schede.",
        "pt" to "Nenhum cartão ainda. Crie um na página de cartões.", "ru" to "Карточек пока нет. Создайте одну на странице карточек.",
        "ja" to "カードはまだありません。カード画面から作成してください。", "zh" to "暂无卡片，请在卡片页面创建。",
        "ar" to "لا توجد بطاقات بعد. أنشئ واحدة من صفحة البطاقات.", "ko" to "아직 카드가 없습니다. 카드 페이지에서 만들어 보세요."
    ),
    "card_gallery_share" to mapOf(
        "en" to "Share", "tr" to "Paylaş",
        "es" to "Compartir", "fr" to "Partager",
        "de" to "Teilen", "it" to "Condividi",
        "pt" to "Compartilhar", "ru" to "Поделиться",
        "ja" to "共有", "zh" to "分享",
        "ar" to "مشاركة", "ko" to "공유"
    ),
    "card_gallery_delete" to mapOf(
        "en" to "Delete", "tr" to "Sil",
        "es" to "Eliminar", "fr" to "Supprimer",
        "de" to "Löschen", "it" to "Elimina",
        "pt" to "Excluir", "ru" to "Удалить",
        "ja" to "削除", "zh" to "删除",
        "ar" to "حذف", "ko" to "삭제"
    ),
    "card_gallery_deleted" to mapOf(
        "en" to "Card deleted.", "tr" to "Kart silindi.",
        "es" to "Tarjeta eliminada.", "fr" to "Carte supprimée.",
        "de" to "Karte gelöscht.", "it" to "Scheda eliminata.",
        "pt" to "Cartão excluído.", "ru" to "Карточка удалена.",
        "ja" to "カードを削除しました。", "zh" to "卡片已删除。",
        "ar" to "تم حذف البطاقة.", "ko" to "카드가 삭제되었습니다."
    ),
    "card_style_title" to mapOf(
        "en" to "Style", "tr" to "Görünüm",
        "es" to "Estilo", "fr" to "Style",
        "de" to "Stil", "it" to "Stile",
        "pt" to "Estilo", "ru" to "Стиль",
        "ja" to "スタイル", "zh" to "样式",
        "ar" to "النمط", "ko" to "스타일"
    ),
    "card_style_photo" to mapOf(
        "en" to "Background photo", "tr" to "Arka plan fotoğrafı",
        "es" to "Foto de fondo", "fr" to "Photo de fond",
        "de" to "Hintergrundfoto", "it" to "Foto di sfondo",
        "pt" to "Foto de fundo", "ru" to "Фоновое фото",
        "ja" to "背景写真", "zh" to "背景图片",
        "ar" to "صورة الخلفية", "ko" to "배경 사진"
    ),
    "card_style_photo_clear" to mapOf(
        "en" to "Remove background photo", "tr" to "Arka plan fotoğrafını kaldır",
        "es" to "Quitar foto de fondo", "fr" to "Retirer la photo de fond",
        "de" to "Hintergrundfoto entfernen", "it" to "Rimuovi foto di sfondo",
        "pt" to "Remover foto de fundo", "ru" to "Убрать фоновое фото",
        "ja" to "背景写真を削除", "zh" to "移除背景图片",
        "ar" to "إزالة صورة الخلفية", "ko" to "배경 사진 제거"
    ),
    "card_align_left" to mapOf(
        "en" to "Left", "tr" to "Sol",
        "es" to "Izquierda", "fr" to "Gauche",
        "de" to "Links", "it" to "Sinistra",
        "pt" to "Esquerda", "ru" to "Слева",
        "ja" to "左揃え", "zh" to "左对齐",
        "ar" to "يسار", "ko" to "왼쪽"
    ),
    "card_align_center" to mapOf(
        "en" to "Center", "tr" to "Orta",
        "es" to "Centro", "fr" to "Centre",
        "de" to "Mitte", "it" to "Centro",
        "pt" to "Centro", "ru" to "По центру",
        "ja" to "中央揃え", "zh" to "居中",
        "ar" to "وسط", "ko" to "가운데"
    ),
    "card_quality_hd" to mapOf(
        "en" to "720p", "tr" to "720p",
        "es" to "720p", "fr" to "720p",
        "de" to "720p", "it" to "720p",
        "pt" to "720p", "ru" to "720p",
        "ja" to "720p", "zh" to "720p",
        "ar" to "720p", "ko" to "720p"
    ),
    "card_quality_full" to mapOf(
        "en" to "1080p", "tr" to "1080p",
        "es" to "1080p", "fr" to "1080p",
        "de" to "1080p", "it" to "1080p",
        "pt" to "1080p", "ru" to "1080p",
        "ja" to "1080p", "zh" to "1080p",
        "ar" to "1080p", "ko" to "1080p"
    ),
    "card_smart_crop" to mapOf(
        "en" to "Smart crop", "tr" to "Akıllı kırpma",
        "es" to "Recorte inteligente", "fr" to "Recadrage intelligent",
        "de" to "Intelligenter Zuschnitt", "it" to "Ritaglio intelligente",
        "pt" to "Recorte inteligente", "ru" to "Умная обрезка",
        "ja" to "スマート切り抜き", "zh" to "智能裁剪",
        "ar" to "قص ذكي", "ko" to "스마트 자르기"
    ),
    "card_smart_crop_on" to mapOf(
        "en" to "Smart crop on", "tr" to "Akıllı kırpma açık",
        "es" to "Recorte inteligente activado", "fr" to "Recadrage intelligent activé",
        "de" to "Intelligenter Zuschnitt an", "it" to "Ritaglio intelligente attivo",
        "pt" to "Recorte inteligente ativado", "ru" to "Умная обрезка включена",
        "ja" to "スマート切り抜きオン", "zh" to "智能裁剪已开启",
        "ar" to "القص الذكي مفعّل", "ko" to "스마트 자르기 켜짐"
    ),
    "lyrics_search_in" to mapOf(
        "en" to "Find in lyrics", "tr" to "Sözde ara",
        "es" to "Buscar en la letra", "fr" to "Chercher dans les paroles",
        "de" to "Im Songtext suchen", "it" to "Cerca nel testo",
        "pt" to "Buscar na letra", "ru" to "Поиск по тексту",
        "ja" to "歌詞内を検索", "zh" to "在歌词中查找",
        "ar" to "البحث في الكلمات", "ko" to "가사 내 검색"
    ),
    "lyrics_search_hint" to mapOf(
        "en" to "Word in the song", "tr" to "Şarkıda geçen kelime",
        "es" to "Palabra de la canción", "fr" to "Mot de la chanson",
        "de" to "Wort im Song", "it" to "Parola nella canzone",
        "pt" to "Palavra da música", "ru" to "Слово из песни",
        "ja" to "歌詞に含まれる単語", "zh" to "歌曲中的词语",
        "ar" to "كلمة في الأغنية", "ko" to "노래 속 단어"
    ),
    "lyrics_search_empty" to mapOf(
        "en" to "No matching line.", "tr" to "Eşleşen satır yok.",
        "es" to "No hay líneas coincidentes.", "fr" to "Aucune ligne correspondante.",
        "de" to "Keine passende Zeile.", "it" to "Nessuna riga corrispondente.",
        "pt" to "Nenhuma linha encontrada.", "ru" to "Совпадений нет.",
        "ja" to "一致する行がありません。", "zh" to "没有匹配的行。",
        "ar" to "لا يوجد سطر مطابق.", "ko" to "일치하는 줄이 없습니다."
    ),
    "lyrics_scroll_speed" to mapOf(
        "en" to "Auto scroll speed: %sx", "tr" to "Otomatik kaydırma hızı: %sx",
        "es" to "Velocidad de desplazamiento: %sx", "fr" to "Vitesse de défilement : %sx",
        "de" to "Scrollgeschwindigkeit: %sx", "it" to "Velocità scorrimento: %sx",
        "pt" to "Velocidade de rolagem: %sx", "ru" to "Скорость прокрутки: %sx",
        "ja" to "自動スクロール速度: %sx", "zh" to "自动滚动速度：%sx",
        "ar" to "سرعة التمرير التلقائي: %sx", "ko" to "자동 스크롤 속도: %sx"
    ),
    "share_card_no_lyrics" to mapOf(
        "en" to "No lyrics for this song. The card shows the song info.", "tr" to "Bu şarkı için söz yok. Kart şarkı bilgisiyle oluşturulur.",
        "es" to "No hay letra para esta canción. La tarjeta muestra la información.", "fr" to "Pas de paroles pour ce titre. La carte affiche les infos de la chanson.",
        "de" to "Kein Text für diesen Song. Die Karte zeigt die Titelinfos.", "it" to "Nessun testo per questo brano. La scheda mostra le info del brano.",
        "pt" to "Sem letra para esta música. O cartão mostra as informações.", "ru" to "Для этой песни нет текста. На карточке будут данные трека.",
        "ja" to "この曲の歌詞はありません。カードには曲情報が表示されます。", "zh" to "此歌曲暂无歌词，卡片将显示歌曲信息。",
        "ar" to "لا توجد كلمات لهذه الأغنية. تعرض البطاقة معلومات الأغنية.", "ko" to "이 곡의 가사가 없습니다. 카드에는 곡 정보가 표시됩니다."
    ),
    "share_card_action" to mapOf(
        "en" to "Share", "tr" to "Paylaş",
        "es" to "Compartir", "fr" to "Partager",
        "de" to "Teilen", "it" to "Condividi",
        "pt" to "Compartilhar", "ru" to "Поделиться",
        "ja" to "共有", "zh" to "分享",
        "ar" to "مشاركة", "ko" to "공유"
    ),
    "share_card_share_failed" to mapOf(
        "en" to "Could not share the card. Try again.", "tr" to "Kart paylaşılamadı. Tekrar dene.",
        "es" to "No se pudo compartir la tarjeta. Inténtalo de nuevo.", "fr" to "Impossible de partager la carte. Réessayez.",
        "de" to "Karte konnte nicht geteilt werden. Versuche es erneut.", "it" to "Impossibile condividere la scheda. Riprova.",
        "pt" to "Não foi possível compartilhar o cartão. Tente novamente.", "ru" to "Не удалось поделиться карточкой. Попробуйте ещё раз.",
        "ja" to "カードを共有できませんでした。もう一度お試しください。", "zh" to "无法分享卡片，请重试。",
        "ar" to "تعذر مشاركة البطاقة. حاول مرة أخرى.", "ko" to "카드를 공유할 수 없습니다. 다시 시도하세요."
    ),
    "card_template_aurora" to mapOf(
        "en" to "Aurora", "tr" to "Aurora",
        "es" to "Aurora", "fr" to "Aurore",
        "de" to "Aurora", "it" to "Aurora",
        "pt" to "Aurora", "ru" to "Аврора",
        "ja" to "オーロラ", "zh" to "极光",
        "ar" to "الشفق", "ko" to "오로라"
    ),
    "card_template_night" to mapOf(
        "en" to "Night", "tr" to "Gece",
        "es" to "Noche", "fr" to "Nuit",
        "de" to "Nacht", "it" to "Notte",
        "pt" to "Noite", "ru" to "Ночь",
        "ja" to "ナイト", "zh" to "夜色",
        "ar" to "ليل", "ko" to "밤"
    ),
    "card_template_paper" to mapOf(
        "en" to "Paper", "tr" to "Kağıt",
        "es" to "Papel", "fr" to "Papier",
        "de" to "Papier", "it" to "Carta",
        "pt" to "Papel", "ru" to "Бумага",
        "ja" to "ペーパー", "zh" to "纸张",
        "ar" to "ورق", "ko" to "종이"
    ),
    "card_template_vinyl" to mapOf(
        "en" to "Cover", "tr" to "Kapak",
        "es" to "Portada", "fr" to "Pochette",
        "de" to "Cover", "it" to "Copertina",
        "pt" to "Capa", "ru" to "Обложка",
        "ja" to "ジャケット", "zh" to "封面",
        "ar" to "الغلاف", "ko" to "커버"
    ),
    "update_error_title" to mapOf(
        "en" to "Update could not be installed", "tr" to "Güncelleme kurulamadı",
        "es" to "No se pudo instalar la actualización",
        "fr" to "La mise à jour n'a pas pu être installée",
        "de" to "Update konnte nicht installiert werden",
        "it" to "Impossibile installare l'aggiornamento",
        "pt" to "Não foi possível instalar a atualização",
        "ru" to "Не удалось установить обновление",
        "ja" to "アップデートをインストールできませんでした",
        "zh" to "无法安装更新",
        "ar" to "تعذر تثبيت التحديث",
        "ko" to "업데이트를 설치할 수 없습니다"
    ),
    "update_download_failed" to mapOf(
        "en" to "The update download failed. Check your connection and try again from Settings.",
        "tr" to "Güncelleme indirilemedi. Bağlantını kontrol edip Ayarlar'dan tekrar dene.",
        "es" to "La descarga de la actualización falló. Revisa tu conexión y vuelve a intentarlo desde Ajustes.",
        "fr" to "Le téléchargement de la mise à jour a échoué. Vérifie ta connexion et réessaie depuis les Réglages.",
        "de" to "Der Download des Updates ist fehlgeschlagen. Prüfe deine Verbindung und versuche es erneut in den Einstellungen.",
        "it" to "Download dell'aggiornamento non riuscito. Controlla la connessione e riprova dalle Impostazioni.",
        "pt" to "Falha ao baixar a atualização. Verifique a conexão e tente de novo nas Configurações.",
        "ru" to "Не удалось скачать обновление. Проверьте подключение и повторите попытку в настройках.",
        "ja" to "アップデートをダウンロードできませんでした。接続を確認し、設定から再試行してください。",
        "zh" to "更新下载失败。请检查网络连接，并到设置中重试。",
        "ar" to "فشل تنزيل التحديث. تحقق من اتصالك وحاول مرة أخرى من الإعدادات.",
        "ko" to "업데이트 다운로드에 실패했습니다. 연결을 확인하고 설정에서 다시 시도하세요."
    ),
    // Dinleme özeti (Wrapped) tam ekranı
    "stats_listen_time" to mapOf(
        "en" to "Listening time", "tr" to "Dinleme süren",
        "es" to "Tiempo escuchado", "fr" to "Temps d'écoute",
        "de" to "Hörzeit", "it" to "Tempo di ascolto",
        "pt" to "Tempo ouvido", "ru" to "Время прослушивания",
        "ja" to "再生時間", "zh" to "收听时长",
        "ar" to "مدة الاستماع", "ko" to "청취 시간"
    ),
    "stats_plays_word" to mapOf(
        "en" to "plays", "tr" to "çalma",
        "es" to "reproducciones", "fr" to "écoutes",
        "de" to "Wiedergaben", "it" to "riproduzioni",
        "pt" to "reproduções", "ru" to "прослушиваний",
        "ja" to "回再生", "zh" to "次播放",
        "ar" to "تشغيل", "ko" to "회 재생"
    ),
    "stats_distinct_word" to mapOf(
        "en" to "different songs", "tr" to "farklı şarkı",
        "es" to "canciones distintas", "fr" to "morceaux différents",
        "de" to "verschiedene Titel", "it" to "brani diversi",
        "pt" to "músicas diferentes", "ru" to "разных песен",
        "ja" to "曲", "zh" to "首不同歌曲",
        "ar" to "أغاني مختلفة", "ko" to "곡"
    ),
    "stats_tab_overview" to mapOf(
        "en" to "Overview", "tr" to "Genel",
        "es" to "General", "fr" to "Général",
        "de" to "Allgemein", "it" to "Generale",
        "pt" to "Geral", "ru" to "Обзор",
        "ja" to "概要", "zh" to "概览",
        "ar" to "عام", "ko" to "개요"
    ),
    "stats_tab_top" to mapOf(
        "en" to "Top", "tr" to "En çok",
        "es" to "Más escuchadas", "fr" to "Top",
        "de" to "Top", "it" to "Più ascoltate",
        "pt" to "Mais tocadas", "ru" to "Топ",
        "ja" to "トップ", "zh" to "最常听",
        "ar" to "الأكثر", "ko" to "최다"
    ),
    "stats_tab_recent" to mapOf(
        "en" to "Recent", "tr" to "Son",
        "es" to "Recientes", "fr" to "Récents",
        "de" to "Zuletzt", "it" to "Recenti",
        "pt" to "Recentes", "ru" to "Недавние",
        "ja" to "最近", "zh" to "最近",
        "ar" to "الأحدث", "ko" to "최근"
    ),
    "stats_number_one" to mapOf(
        "en" to "NUMBER 1", "tr" to "1 NUMARA",
        "es" to "NÚMERO 1", "fr" to "NUMÉRO 1",
        "de" to "NUMMER 1", "it" to "NUMERO 1",
        "pt" to "NÚMERO 1", "ru" to "НОМЕР 1",
        "ja" to "1位", "zh" to "第 1 名",
        "ar" to "الرقم 1", "ko" to "1위"
    ),
    "stats_streak_word" to mapOf(
        "en" to "day streak", "tr" to "günlük seri",
        "es" to "días seguidos", "fr" to "jours d'affilée",
        "de" to "Tage in Folge", "it" to "giorni di fila",
        "pt" to "dias seguidos", "ru" to "дней подряд",
        "ja" to "日連続", "zh" to "天连续",
        "ar" to "أيام متتالية", "ko" to "일 연속"
    ),
    "stats_last_7_days" to mapOf(
        "en" to "Last 7 days", "tr" to "Son 7 gün",
        "es" to "Últimos 7 días", "fr" to "7 derniers jours",
        "de" to "Letzte 7 Tage", "it" to "Ultimi 7 giorni",
        "pt" to "Últimos 7 dias", "ru" to "Последние 7 дней",
        "ja" to "過去7日間", "zh" to "最近 7 天",
        "ar" to "آخر 7 أيام", "ko" to "최근 7일"
    ),
    "stats_busiest_day" to mapOf(
        "en" to "Busiest day: %s", "tr" to "En yoğun gün: %s",
        "es" to "Día más activo: %s", "fr" to "Jour le plus actif : %s",
        "de" to "Aktivster Tag: %s", "it" to "Giorno più attivo: %s",
        "pt" to "Dia mais ativo: %s", "ru" to "Самый активный день: %s",
        "ja" to "最も聞いた日: %s", "zh" to "最活跃的一天：%s",
        "ar" to "أكثر يوم نشاطًا: %s", "ko" to "가장 많이 들은 날: %s"
    ),
    "stats_rediscover" to mapOf(
        "en" to "Rediscover", "tr" to "Yeniden keşfet",
        "es" to "Redescubre", "fr" to "À redécouvrir",
        "de" to "Wiederentdecken", "it" to "Riscopri",
        "pt" to "Redescubra", "ru" to "Открой заново",
        "ja" to "再発見", "zh" to "重新发现",
        "ar" to "اكتشف مجددًا", "ko" to "다시 발견"
    ),
    "stats_rediscover_desc" to mapOf(
        "en" to "Not played for over 30 days", "tr" to "30 günden uzun süredir çalınmadı",
        "es" to "Sin reproducir hace más de 30 días", "fr" to "Pas écouté depuis plus de 30 jours",
        "de" to "Seit über 30 Tagen nicht gehört", "it" to "Non ascoltate da più di 30 giorni",
        "pt" to "Sem tocar há mais de 30 dias", "ru" to "Не звучали более 30 дней",
        "ja" to "30日以上再生されていません", "zh" to "超过 30 天未播放",
        "ar" to "لم تُشغَّل منذ أكثر من 30 يومًا", "ko" to "30일 넘게 듣지 않음"
    ),
    "stats_last_12_months" to mapOf(
        "en" to "Last 12 months", "tr" to "Son 12 ay",
        "es" to "Últimos 12 meses", "fr" to "12 derniers mois",
        "de" to "Letzte 12 Monate", "it" to "Ultimi 12 mesi",
        "pt" to "Últimos 12 meses", "ru" to "Последние 12 месяцев",
        "ja" to "過去12か月", "zh" to "最近 12 个月",
        "ar" to "آخر 12 شهرًا", "ko" to "최근 12개월"
    ),
    "stats_less" to mapOf(
        "en" to "Less", "tr" to "Az",
        "es" to "Menos", "fr" to "Moins",
        "de" to "Weniger", "it" to "Meno",
        "pt" to "Menos", "ru" to "Меньше",
        "ja" to "少", "zh" to "少",
        "ar" to "أقل", "ko" to "적게"
    ),
    "stats_more" to mapOf(
        "en" to "More", "tr" to "Çok",
        "es" to "Más", "fr" to "Plus",
        "de" to "Mehr", "it" to "Più",
        "pt" to "Mais", "ru" to "Больше",
        "ja" to "多", "zh" to "多",
        "ar" to "أكثر", "ko" to "많이"
    ),
    "stats_days_unit" to mapOf(
        "en" to "days", "tr" to "gün",
        "es" to "días", "fr" to "jours",
        "de" to "Tage", "it" to "giorni",
        "pt" to "dias", "ru" to "дней",
        "ja" to "日", "zh" to "天",
        "ar" to "يومًا", "ko" to "일"
    ),
    "stats_longest_streak" to mapOf(
        "en" to "longest streak", "tr" to "en uzun seri",
        "es" to "racha más larga", "fr" to "plus longue série",
        "de" to "längste Serie", "it" to "serie più lunga",
        "pt" to "maior sequência", "ru" to "самая длинная серия",
        "ja" to "最長連続", "zh" to "最长连续",
        "ar" to "أطول سلسلة", "ko" to "최장 연속"
    ),
    "stats_active_days" to mapOf(
        "en" to "active days", "tr" to "aktif gün",
        "es" to "días activos", "fr" to "jours actifs",
        "de" to "aktive Tage", "it" to "giorni attivi",
        "pt" to "dias ativos", "ru" to "активных дней",
        "ja" to "活動日数", "zh" to "活跃天数",
        "ar" to "أيام نشطة", "ko" to "활동일"
    ),
    "stats_best_day" to mapOf(
        "en" to "best day", "tr" to "en iyi gün",
        "es" to "mejor día", "fr" to "meilleur jour",
        "de" to "bester Tag", "it" to "giorno migliore",
        "pt" to "melhor dia", "ru" to "лучший день",
        "ja" to "ベストな日", "zh" to "最佳一天",
        "ar" to "أفضل يوم", "ko" to "최고의 날"
    ),
    "stats_reset" to mapOf(
        "en" to "Reset statistics", "tr" to "İstatistikleri sıfırla",
        "es" to "Restablecer estadísticas", "fr" to "Réinitialiser les statistiques",
        "de" to "Statistiken zurücksetzen", "it" to "Reimposta statistiche",
        "pt" to "Redefinir estatísticas", "ru" to "Сбросить статистику",
        "ja" to "統計をリセット", "zh" to "重置统计",
        "ar" to "إعادة تعيين الإحصائيات", "ko" to "통계 초기화"
    ),
    "stats_reset_confirm" to mapOf(
        "en" to "Delete all listening statistics?", "tr" to "Tüm dinleme istatistikleri silinsin mi?",
        "es" to "¿Borrar todas las estadísticas de escucha?", "fr" to "Supprimer toutes les statistiques d'écoute ?",
        "de" to "Alle Hörstatistiken löschen?", "it" to "Eliminare tutte le statistiche di ascolto?",
        "pt" to "Apagar todas as estatísticas de audição?", "ru" to "Удалить всю статистику прослушивания?",
        "ja" to "すべての再生統計を削除しますか？", "zh" to "删除所有收听统计？",
        "ar" to "حذف جميع إحصائيات الاستماع؟", "ko" to "모든 청취 통계를 삭제할까요?"
    ),
    "stats_empty" to mapOf(
        "en" to "No listening data yet", "tr" to "Henüz dinleme verisi yok",
        "es" to "Aún no hay datos de escucha", "fr" to "Aucune donnée d'écoute",
        "de" to "Noch keine Hördaten", "it" to "Ancora nessun dato di ascolto",
        "pt" to "Ainda sem dados de audição", "ru" to "Данных пока нет",
        "ja" to "まだ再生データがありません", "zh" to "还没有收听数据",
        "ar" to "لا توجد بيانات استماع بعد", "ko" to "아직 청취 데이터가 없습니다"
    ),
    "stats_add_queue" to mapOf(
        "en" to "Add to queue", "tr" to "Sıraya ekle",
        "es" to "Añadir a la cola", "fr" to "Ajouter à la file",
        "de" to "Zur Warteschlange", "it" to "Aggiungi alla coda",
        "pt" to "Adicionar à fila", "ru" to "В очередь",
        "ja" to "キューに追加", "zh" to "加入播放队列",
        "ar" to "إضافة إلى القائمة", "ko" to "대기열에 추가"
    ),
    "stats_hours_short" to mapOf(
        "en" to "h", "tr" to "sa",
        "es" to "h", "fr" to "h",
        "de" to "Std", "it" to "h",
        "pt" to "h", "ru" to "ч",
        "ja" to "時間", "zh" to "时",
        "ar" to "س", "ko" to "시간"
    ),
    "stats_minutes_short" to mapOf(
        "en" to "m", "tr" to "dk",
        "es" to "min", "fr" to "min",
        "de" to "Min", "it" to "min",
        "pt" to "min", "ru" to "мин",
        "ja" to "分", "zh" to "分",
        "ar" to "د", "ko" to "분"
    ),
    // Günlük dinleme hedefi
    "daily_goal" to mapOf(
        "en" to "Daily goal", "tr" to "Günlük hedef",
        "es" to "Meta diaria", "fr" to "Objectif quotidien",
        "de" to "Tagesziel", "it" to "Obiettivo giornaliero",
        "pt" to "Meta diária", "ru" to "Цель на день",
        "ja" to "1日の目標", "zh" to "每日目标",
        "ar" to "الهدف اليومي", "ko" to "일일 목표"
    ),
    "daily_goal_desc" to mapOf(
        "en" to "How many songs to play each day", "tr" to "Her gün kaç şarkı çalacağını seç",
        "es" to "Cuántas canciones escuchar cada día", "fr" to "Combien de chansons écouter chaque jour",
        "de" to "Wie viele Titel du pro Tag hörst", "it" to "Quanti brani ascoltare ogni giorno",
        "pt" to "Quantas músicas ouvir por dia", "ru" to "Сколько песен слушать каждый день",
        "ja" to "1日に再生する曲数", "zh" to "每天播放多少首歌",
        "ar" to "عدد الأغاني التي تستمع إليها يوميًا", "ko" to "하루에 몇 곡을 들을지 선택"
    ),
    "daily_goal_off" to mapOf(
        "en" to "Off", "tr" to "Kapalı",
        "es" to "Desactivado", "fr" to "Désactivé",
        "de" to "Aus", "it" to "Disattivato",
        "pt" to "Desligado", "ru" to "Выкл.",
        "ja" to "オフ", "zh" to "关闭",
        "ar" to "إيقاف", "ko" to "끄기"
    ),
    "daily_goal_done" to mapOf(
        "en" to "Today's goal is done", "tr" to "Bugünkü hedef tamam",
        "es" to "Meta de hoy cumplida", "fr" to "Objectif du jour atteint",
        "de" to "Tagesziel erreicht", "it" to "Obiettivo di oggi raggiunto",
        "pt" to "Meta de hoje concluída", "ru" to "Цель на сегодня выполнена",
        "ja" to "今日の目標を達成", "zh" to "今日目标已完成",
        "ar" to "تم إنجاز هدف اليوم", "ko" to "오늘 목표 달성"
    ),
    "daily_goal_remaining" to mapOf(
        "en" to "%s plays left today", "tr" to "Bugün %s çalma kaldı",
        "es" to "Faltan %s reproducciones hoy", "fr" to "Encore %s écoutes aujourd'hui",
        "de" to "Heute noch %s Wiedergaben", "it" to "Mancano %s riproduzioni oggi",
        "pt" to "Faltam %s reproduções hoje", "ru" to "Осталось %s прослушиваний",
        "ja" to "今日はあと %s 回", "zh" to "今天还剩 %s 次播放",
        "ar" to "بقي %s تشغيل اليوم", "ko" to "오늘 %s회 남음"
    ),
    "theme_studio" to mapOf(
        "en" to "Theme studio", "tr" to "Tema stüdyosu",
        "es" to "Estudio de temas", "fr" to "Studio de thèmes",
        "de" to "Design-Studio", "it" to "Studio temi",
        "pt" to "Estúdio de temas", "ru" to "Студия тем",
        "ja" to "テーマスタジオ", "zh" to "主题工作室",
        "ar" to "استوديو السمات", "ko" to "테마 스튜디오"
    ),
    "theme_studio_desc" to mapOf(
        "en" to "Pick a look; the preview updates live.", "tr" to "Bir görünüm seç; önizleme anında güncellenir.",
        "es" to "Elige un estilo; la vista previa cambia al instante.", "fr" to "Choisissez un style ; l'aperçu change aussitôt.",
        "de" to "Wähle einen Look; die Vorschau aktualisiert sofort.", "it" to "Scegli uno stile; l'anteprima si aggiorna subito.",
        "pt" to "Escolha um estilo; a pré-visualização muda na hora.", "ru" to "Выберите стиль; предпросмотр меняется сразу.",
        "ja" to "見た目を選択。プレビューはすぐに更新されます。", "zh" to "选择外观，预览会立即更新。",
        "ar" to "اختر مظهرًا؛ تتحدث المعاينة فورًا.", "ko" to "스타일을 선택하면 미리보기가 바로 바뀝니다."
    ),
    "theme_preset_aurora" to mapOf(
        "en" to "Aurora", "tr" to "Aurora",
        "es" to "Aurora", "fr" to "Aurora",
        "de" to "Aurora", "it" to "Aurora",
        "pt" to "Aurora", "ru" to "Aurora",
        "ja" to "Aurora", "zh" to "Aurora",
        "ar" to "Aurora", "ko" to "Aurora"
    ),
    "theme_preset_amoled" to mapOf(
        "en" to "AMOLED", "tr" to "AMOLED",
        "es" to "AMOLED", "fr" to "AMOLED",
        "de" to "AMOLED", "it" to "AMOLED",
        "pt" to "AMOLED", "ru" to "AMOLED",
        "ja" to "AMOLED", "zh" to "AMOLED",
        "ar" to "AMOLED", "ko" to "AMOLED"
    ),
    "theme_preset_neon" to mapOf(
        "en" to "Neon Cyber", "tr" to "Neon Cyber",
        "es" to "Neon Cyber", "fr" to "Neon Cyber",
        "de" to "Neon Cyber", "it" to "Neon Cyber",
        "pt" to "Neon Cyber", "ru" to "Neon Cyber",
        "ja" to "Neon Cyber", "zh" to "Neon Cyber",
        "ar" to "Neon Cyber", "ko" to "Neon Cyber"
    ),
    "theme_preset_rose" to mapOf(
        "en" to "Rose Gold", "tr" to "Rose Gold",
        "es" to "Rose Gold", "fr" to "Rose Gold",
        "de" to "Rose Gold", "it" to "Rose Gold",
        "pt" to "Rose Gold", "ru" to "Rose Gold",
        "ja" to "Rose Gold", "zh" to "Rose Gold",
        "ar" to "Rose Gold", "ko" to "Rose Gold"
    ),
    "added_to_playlist" to mapOf(
        "en" to "Added to playlist", "tr" to "Listeye eklendi",
        "es" to "Añadido a la lista", "fr" to "Ajouté à la liste",
        "de" to "Zur Wiedergabeliste hinzugefügt", "it" to "Aggiunto alla playlist",
        "pt" to "Adicionado à playlist", "ru" to "Добавлено в плейлист",
        "ja" to "プレイリストに追加しました", "zh" to "已添加到播放列表",
        "ar" to "أضيفت إلى قائمة التشغيل", "ko" to "재생목록에 추가됨"
    ),
    "share_song_card_title" to mapOf(
        "en" to "Song card", "tr" to "Şarkı kartı",
        "es" to "Tarjeta de canción", "fr" to "Carte de chanson",
        "de" to "Songkarte", "it" to "Scheda brano",
        "pt" to "Cartão da música", "ru" to "Карточка песни",
        "ja" to "曲カード", "zh" to "歌曲卡片",
        "ar" to "بطاقة الأغنية", "ko" to "노래 카드"
    ),
    "onboard_swipe_hint" to mapOf(
        "en" to "Drag the card left or right", "tr" to "Kartı sağa ya da sola kaydır",
        "es" to "Arrastra la tarjeta a la izquierda o a la derecha",
        "fr" to "Faites glisser la carte à gauche ou à droite",
        "de" to "Ziehe die Karte nach links oder rechts",
        "it" to "Trascina la scheda a sinistra o a destra",
        "pt" to "Arraste o cartão para a esquerda ou para a direita",
        "ru" to "Сдвиньте карточку влево или вправо",
        "ja" to "カードを左右にスワイプ", "zh" to "左右滑动卡片",
        "ar" to "اسحب البطاقة لليسار أو لليمين", "ko" to "카드를 왼쪽이나 오른쪽으로 밀어 보세요"
    ),
    "onboard_karaoke_hint" to mapOf(
        "en" to "Tap to pause or resume", "tr" to "Dokun: duraklat ya da devam ettir",
        "es" to "Toca para pausar o reanudar",
        "fr" to "Touchez pour mettre en pause ou reprendre",
        "de" to "Tippe zum Pausieren oder Fortsetzen",
        "it" to "Tocca per mettere in pausa o riprendere",
        "pt" to "Toque para pausar ou continuar",
        "ru" to "Коснитесь, чтобы поставить паузу или продолжить",
        "ja" to "タップで一時停止／再開", "zh" to "点按暂停或继续",
        "ar" to "انقر للإيقاف المؤقت أو المتابعة", "ko" to "탭하여 일시정지하거나 계속하기"
    ),
    "onboard_theme_hint" to mapOf(
        "en" to "Pick a color; the player updates live",
        "tr" to "Bir renk seç; çalar anında değişir",
        "es" to "Elige un color; el reproductor cambia al instante",
        "fr" to "Choisissez une couleur ; le lecteur change aussitôt",
        "de" to "Wähle eine Farbe; der Player ändert sich sofort",
        "it" to "Scegli un colore; il lettore cambia subito",
        "pt" to "Escolha uma cor; o player muda na hora",
        "ru" to "Выберите цвет — плеер изменится сразу",
        "ja" to "色を選ぶとプレーヤーがすぐに変わります", "zh" to "选择颜色，播放器立即变化",
        "ar" to "اختر لونًا؛ يتغير المشغل فورًا", "ko" to "색을 고르면 플레이어가 바로 바뀝니다"
    ),
    "onboard_demo_lyric_1" to mapOf(
        "en" to "Lights go down, the song begins", "tr" to "Işıklar söner, şarkı başlar",
        "es" to "Se apagan las luces, empieza la canción",
        "fr" to "Les lumières baissent, la chanson commence",
        "de" to "Die Lichter gehen aus, das Lied beginnt",
        "it" to "Si spengono le luci, inizia la canzone",
        "pt" to "As luzes se apagam, a música começa",
        "ru" to "Гаснет свет, начинается песня",
        "ja" to "灯りが落ちて 歌が始まる", "zh" to "灯光暗下，歌曲响起",
        "ar" to "تنطفئ الأضواء وتبدأ الأغنية", "ko" to "불이 꺼지고 노래가 시작돼"
    ),
    "onboard_demo_lyric_2" to mapOf(
        "en" to "Every word dances with you", "tr" to "Her kelime seninle dans eder",
        "es" to "Cada palabra baila contigo",
        "fr" to "Chaque mot danse avec toi",
        "de" to "Jedes Wort tanzt mit dir",
        "it" to "Ogni parola balla con te",
        "pt" to "Cada palavra dança com você",
        "ru" to "Каждое слово танцует с тобой",
        "ja" to "ひとつひとつの言葉が君と踊る", "zh" to "每个字都随你起舞",
        "ar" to "كل كلمة ترقص معك", "ko" to "모든 단어가 너와 함께 춤을 춰"
    ),
    "guest" to mapOf(
        "en" to "Guest", "tr" to "Misafir",
        "es" to "Invitado", "fr" to "Invité",
        "de" to "Gast", "it" to "Ospite",
        "pt" to "Convidado", "ru" to "Гость",
        "ja" to "ゲスト", "zh" to "访客",
        "ar" to "ضيف", "ko" to "게스트"
    ),
    "sleep_after_song" to mapOf(
        "en" to "Stop after this song", "tr" to "Bu şarkı bitince dur",
        "es" to "Detener al terminar esta canción", "fr" to "Arrêter après cette chanson",
        "de" to "Nach diesem Titel stoppen", "it" to "Ferma dopo questo brano",
        "pt" to "Parar após esta música", "ru" to "Остановить после этой песни",
        "ja" to "この曲の終了後に停止", "zh" to "此曲播放完后停止",
        "ar" to "إيقاف بعد هذه الأغنية", "ko" to "이 곡이 끝나면 정지"
    ),
    "sleep_after_song_short" to mapOf(
        "en" to "End of song", "tr" to "Şarkı sonu",
        "es" to "Fin de pista", "fr" to "Fin du titre",
        "de" to "Titelende", "it" to "Fine brano",
        "pt" to "Fim da faixa", "ru" to "Конец трека",
        "ja" to "曲の終了後", "zh" to "曲末",
        "ar" to "نهاية الأغنية", "ko" to "곡 끝"
    ),
    "sleep_after_song_active" to mapOf(
        "en" to "Stops when this song ends", "tr" to "Bu şarkı bitince duracak",
        "es" to "Se detendrá al terminar esta canción", "fr" to "S'arrêtera à la fin de ce titre",
        "de" to "Stoppt am Ende dieses Titels", "it" to "Si fermerà alla fine di questo brano",
        "pt" to "Para quando esta música terminar", "ru" to "Остановится в конце трека",
        "ja" to "この曲が終わると停止します", "zh" to "此曲结束后停止",
        "ar" to "سيتوقف عند انتهاء هذه الأغنية", "ko" to "이 곡이 끝나면 정지합니다"
    ),
    "sleep_after_song_done" to mapOf(
        "en" to "Paused at end of song", "tr" to "Şarkı sonunda duraklatıldı",
        "es" to "En pausa al final de la canción", "fr" to "En pause à la fin du titre",
        "de" to "Am Titelende pausiert", "it" to "In pausa a fine brano",
        "pt" to "Pausado ao fim da música", "ru" to "Пауза в конце трека",
        "ja" to "曲の終了時に一時停止しました", "zh" to "已在曲末暂停",
        "ar" to "تم الإيقاف المؤقت في نهاية الأغنية", "ko" to "곡 끝에서 일시 정지됨"
    ),
    "wrapped_period_all" to mapOf(
        "en" to "All time", "tr" to "Tüm zamanlar",
        "es" to "Todo el tiempo", "fr" to "Tout",
        "de" to "Gesamt", "it" to "Sempre",
        "pt" to "Todo o período", "ru" to "Всё время",
        "ja" to "全期間", "zh" to "全部时间",
        "ar" to "كل الوقت", "ko" to "전체 기간"
    ),
    "wrapped_period_week" to mapOf(
        "en" to "This week", "tr" to "Bu hafta",
        "es" to "Esta semana", "fr" to "Cette semaine",
        "de" to "Diese Woche", "it" to "Questa settimana",
        "pt" to "Esta semana", "ru" to "Эта неделя",
        "ja" to "今週", "zh" to "本周",
        "ar" to "هذا الأسبوع", "ko" to "이번 주"
    ),
    "wrapped_share_card" to mapOf(
        "en" to "Share summary card", "tr" to "Özet kartı paylaş",
        "es" to "Compartir tarjeta de resumen", "fr" to "Partager la carte résumé",
        "de" to "Zusammenfassungskarte teilen", "it" to "Condividi scheda riepilogo",
        "pt" to "Compartilhar cartão resumo", "ru" to "Поделиться карточкой итогов",
        "ja" to "まとめカードを共有", "zh" to "分享总结卡片",
        "ar" to "مشاركة بطاقة الملخص", "ko" to "요약 카드 공유"
    ),
    "m3u_import" to mapOf(
        "en" to "Import M3U", "tr" to "M3U içe aktar",
        "es" to "Importar M3U", "fr" to "Importer M3U",
        "de" to "M3U importieren", "it" to "Importa M3U",
        "pt" to "Importar M3U", "ru" to "Импорт M3U",
        "ja" to "M3Uをインポート", "zh" to "导入 M3U",
        "ar" to "استيراد M3U", "ko" to "M3U 가져오기"
    ),
    "m3u_export" to mapOf(
        "en" to "Export M3U", "tr" to "M3U dışa aktar",
        "es" to "Exportar M3U", "fr" to "Exporter M3U",
        "de" to "M3U exportieren", "it" to "Esporta M3U",
        "pt" to "Exportar M3U", "ru" to "Экспорт M3U",
        "ja" to "M3Uをエクスポート", "zh" to "导出 M3U",
        "ar" to "تصدير M3U", "ko" to "M3U 내보내기"
    ),
    "m3u_exported" to mapOf(
        "en" to "M3U playlist exported", "tr" to "M3U çalma listesi dışa aktarıldı",
        "es" to "Lista M3U exportada", "fr" to "Liste M3U exportée",
        "de" to "M3U-Playlist exportiert", "it" to "Playlist M3U esportata",
        "pt" to "Playlist M3U exportada", "ru" to "Плейлист M3U экспортирован",
        "ja" to "M3Uプレイリストを書き出しました", "zh" to "已导出 M3U 播放列表",
        "ar" to "تم تصدير قائمة M3U", "ko" to "M3U 재생목록 내보내기 완료"
    ),
    "m3u_imported_count" to mapOf(
        "en" to "%d songs imported from M3U", "tr" to "M3U dosyasından %d şarkı aktarıldı",
        "es" to "%d canciones importadas desde M3U", "fr" to "%d titres importés depuis M3U",
        "de" to "%d Titel aus M3U importiert", "it" to "%d brani importati da M3U",
        "pt" to "%d músicas importadas do M3U", "ru" to "Импортировано треков из M3U: %d",
        "ja" to "M3Uから %d 曲を読み込みました", "zh" to "已从 M3U 导入 %d 首歌曲",
        "ar" to "تم استيراد %d أغنية من M3U", "ko" to "M3U에서 %d곡을 가져왔습니다"
    ),
    "m3u_no_matches" to mapOf(
        "en" to "No matching songs found in M3U", "tr" to "M3U dosyasında eşleşen şarkı bulunamadı",
        "es" to "No se encontraron canciones coincidentes en M3U", "fr" to "Aucun titre correspondant trouvé dans M3U",
        "de" to "Keine passenden Titel in M3U gefunden", "it" to "Nessun brano corrispondente trovato in M3U",
        "pt" to "Nenhuma música correspondente encontrada no M3U", "ru" to "Подходящих треков в M3U не найдено",
        "ja" to "M3Uに一致する曲が見つかりません", "zh" to "在 M3U 中未找到匹配的歌曲",
        "ar" to "لم يُعثر على أغاني مطابقة في M3U", "ko" to "M3U에서 일치하는 곡을 찾을 수 없습니다"
    ),
    "m3u_failed" to mapOf(
        "en" to "Could not process M3U file", "tr" to "M3U dosyası işlenemedi",
        "es" to "No se pudo procesar el archivo M3U", "fr" to "Impossible de traiter le fichier M3U",
        "de" to "M3U-Datei konnte nicht verarbeitet werden", "it" to "Impossibile elaborare il file M3U",
        "pt" to "Não foi possível processar o arquivo M3U", "ru" to "Не удалось обработать файл M3U",
        "ja" to "M3Uファイルを処理できませんでした", "zh" to "无法处理 M3U 文件",
        "ar" to "تعذرت معالجة ملف M3U", "ko" to "M3U 파일을 처리할 수 없습니다"
    ),
    "eq_custom" to mapOf(
        "en" to "Custom", "tr" to "Özel",
        "es" to "Personalizado", "fr" to "Personnalisé",
        "de" to "Benutzerdefiniert", "it" to "Personalizzato",
        "pt" to "Personalizado", "ru" to "Свой",
        "ja" to "カスタム", "zh" to "自定义",
        "ar" to "مخصص", "ko" to "사용자 지정"
    ),
    "eq_desc_custom" to mapOf(
        "en" to "Your saved equalizer profile", "tr" to "Kaydettiğin ekolayzer profili",
        "es" to "Tu perfil de ecualización guardado", "fr" to "Votre profil d'égalisation enregistré",
        "de" to "Dein gespeichertes Equalizer-Profil", "it" to "Il tuo profilo di equalizzazione salvato",
        "pt" to "Seu perfil de equalização salvo", "ru" to "Ваш сохранённый профиль эквалайзера",
        "ja" to "保存したイコライザー設定", "zh" to "你保存的均衡器配置",
        "ar" to "ملف معادل الصوت المحفوظ", "ko" to "저장한 이퀄라이저 프로필"
    ),
    "eq_band_low" to mapOf(
        "en" to "Bass", "tr" to "Bas",
        "es" to "Graves", "fr" to "Basses",
        "de" to "Bass", "it" to "Bassi",
        "pt" to "Graves", "ru" to "Басы",
        "ja" to "低音", "zh" to "低音",
        "ar" to "الجهير", "ko" to "저음"
    ),
    "eq_band_mid" to mapOf(
        "en" to "Mid", "tr" to "Orta",
        "es" to "Medios", "fr" to "Médiums",
        "de" to "Mitten", "it" to "Medi",
        "pt" to "Médios", "ru" to "Средние",
        "ja" to "中音", "zh" to "中音",
        "ar" to "الوسط", "ko" to "중음"
    ),
    "eq_band_high" to mapOf(
        "en" to "Treble", "tr" to "Tiz",
        "es" to "Agudos", "fr" to "Aigus",
        "de" to "Höhen", "it" to "Alti",
        "pt" to "Agudos", "ru" to "Высокие",
        "ja" to "高音", "zh" to "高音",
        "ar" to "الحدة", "ko" to "고음"
    ),
    "ab_loop" to mapOf(
        "en" to "A–B loop", "tr" to "A–B döngüsü",
        "es" to "Bucle A–B", "fr" to "Boucle A–B",
        "de" to "A–B-Schleife", "it" to "Ripetizione A–B",
        "pt" to "Loop A–B", "ru" to "Цикл A–B",
        "ja" to "A–B リピート", "zh" to "A–B 循环",
        "ar" to "تكرار A–B", "ko" to "A–B 구간 반복"
    ),
    "ab_loop_set_a" to mapOf(
        "en" to "Set point A", "tr" to "A noktasını belirle",
        "es" to "Fijar punto A", "fr" to "Définir le point A",
        "de" to "Punkt A setzen", "it" to "Imposta punto A",
        "pt" to "Definir ponto A", "ru" to "Задать точку A",
        "ja" to "A点を設定", "zh" to "设置起点 A",
        "ar" to "تحديد النقطة A", "ko" to "A 지점 설정"
    ),
    "ab_loop_set_b" to mapOf(
        "en" to "Set point B", "tr" to "B noktasını belirle",
        "es" to "Fijar punto B", "fr" to "Définir le point B",
        "de" to "Punkt B setzen", "it" to "Imposta punto B",
        "pt" to "Definir ponto B", "ru" to "Задать точку B",
        "ja" to "B点を設定", "zh" to "设置终点 B",
        "ar" to "تحديد النقطة B", "ko" to "B 지점 설정"
    ),
    "ab_loop_clear" to mapOf(
        "en" to "Clear loop", "tr" to "Döngüyü temizle",
        "es" to "Borrar bucle", "fr" to "Effacer la boucle",
        "de" to "Schleife löschen", "it" to "Cancella ripetizione",
        "pt" to "Limpar loop", "ru" to "Сбросить цикл",
        "ja" to "リピート解除", "zh" to "清除循环",
        "ar" to "مسح التكرار", "ko" to "구간 반복 해제"
    ),
    "duplicates" to mapOf(
        "en" to "Duplicates", "tr" to "Yinelenenler",
        "es" to "Duplicados", "fr" to "Doublons",
        "de" to "Duplikate", "it" to "Duplicati",
        "pt" to "Duplicadas", "ru" to "Дубликаты",
        "ja" to "重複", "zh" to "重复歌曲",
        "ar" to "المكررة", "ko" to "중복 곡"
    ),
    "no_duplicates" to mapOf(
        "en" to "No duplicate songs found", "tr" to "Yinelenen şarkı bulunamadı",
        "es" to "No se encontraron canciones duplicadas", "fr" to "Aucun doublon trouvé",
        "de" to "Keine doppelten Titel gefunden", "it" to "Nessun brano duplicato trovato",
        "pt" to "Nenhuma música duplicada encontrada", "ru" to "Дубликаты не найдены",
        "ja" to "重複する曲は見つかりませんでした", "zh" to "未发现重复歌曲",
        "ar" to "لم يُعثر على أغاني مكررة", "ko" to "중복된 곡이 없습니다"
    ),
    "smart_rule_new" to mapOf(
        "en" to "New smart rule", "tr" to "Yeni akıllı kural",
        "es" to "Nueva regla inteligente", "fr" to "Nouvelle règle intelligente",
        "de" to "Neue intelligente Regel", "it" to "Nuova regola intelligente",
        "pt" to "Nova regra inteligente", "ru" to "Новое умное правило",
        "ja" to "新しいスマートルール", "zh" to "新建智能规则",
        "ar" to "قاعدة ذكية جديدة", "ko" to "새 스마트 규칙"
    ),
    "smart_rule_name" to mapOf(
        "en" to "List name", "tr" to "Liste adı",
        "es" to "Nombre de la lista", "fr" to "Nom de la liste",
        "de" to "Listenname", "it" to "Nome della lista",
        "pt" to "Nome da lista", "ru" to "Название списка",
        "ja" to "リスト名", "zh" to "列表名称",
        "ar" to "اسم القائمة", "ko" to "목록 이름"
    ),
    "smart_rule_min_rating" to mapOf(
        "en" to "Minimum rating", "tr" to "En az puan",
        "es" to "Calificación mínima", "fr" to "Note minimale",
        "de" to "Mindestbewertung", "it" to "Valutazione minima",
        "pt" to "Avaliação mínima", "ru" to "Мин. оценка",
        "ja" to "最低評価", "zh" to "最低评分",
        "ar" to "الحد الأدنى للتقييم", "ko" to "최소 평점"
    ),
    "smart_rule_duration" to mapOf(
        "en" to "Duration", "tr" to "Süre",
        "es" to "Duración", "fr" to "Durée",
        "de" to "Dauer", "it" to "Durata",
        "pt" to "Duração", "ru" to "Длительность",
        "ja" to "長さ", "zh" to "时长",
        "ar" to "المدة", "ko" to "길이"
    ),
    "smart_rule_added" to mapOf(
        "en" to "Date added", "tr" to "Eklenme tarihi",
        "es" to "Fecha añadida", "fr" to "Date d'ajout",
        "de" to "Hinzugefügt am", "it" to "Data aggiunta",
        "pt" to "Data de adição", "ru" to "Дата добавления",
        "ja" to "追加日", "zh" to "添加时间",
        "ar" to "تاريخ الإضافة", "ko" to "추가된 날짜"
    ),
    "smart_rule_never_played" to mapOf(
        "en" to "Never played only", "tr" to "Yalnızca hiç çalınmayanlar",
        "es" to "Solo nunca reproducidas", "fr" to "Jamais écoutées uniquement",
        "de" to "Nur ungespielte", "it" to "Solo mai riprodotti",
        "pt" to "Apenas nunca tocadas", "ru" to "Только не прослушанные",
        "ja" to "未再生のみ", "zh" to "仅从未播放",
        "ar" to "غير المشغّلة فقط", "ko" to "재생한 적 없는 곡만"
    ),
    "smart_rule_days" to mapOf(
        "en" to "Last %d days", "tr" to "Son %d gün",
        "es" to "Últimos %d días", "fr" to "%d derniers jours",
        "de" to "Letzte %d Tage", "it" to "Ultimi %d giorni",
        "pt" to "Últimos %d dias", "ru" to "Последние %d дн.",
        "ja" to "過去 %d 日", "zh" to "最近 %d 天",
        "ar" to "آخر %d أيام", "ko" to "최근 %d일"
    ),
    "smart_rule_any" to mapOf(
        "en" to "Any", "tr" to "Tümü",
        "es" to "Todas", "fr" to "Tout",
        "de" to "Alle", "it" to "Tutte",
        "pt" to "Todas", "ru" to "Любая",
        "ja" to "すべて", "zh" to "不限",
        "ar" to "الكل", "ko" to "전체"
    ),
    "replay_gain" to mapOf(
        "en" to "ReplayGain", "tr" to "ReplayGain",
        "es" to "ReplayGain", "fr" to "ReplayGain",
        "de" to "ReplayGain", "it" to "ReplayGain",
        "pt" to "ReplayGain", "ru" to "ReplayGain",
        "ja" to "ReplayGain", "zh" to "ReplayGain",
        "ar" to "ReplayGain", "ko" to "ReplayGain"
    ),
    "replay_gain_desc" to mapOf(
        "en" to "Balances track volume using ReplayGain tags", "tr" to "ReplayGain etiketleriyle şarkı ses seviyesini dengeler",
        "es" to "Equilibra el volumen de las pistas usando etiquetas ReplayGain", "fr" to "Équilibre le volume des pistes grâce aux tags ReplayGain",
        "de" to "Gleicht die Lautstärke anhand von ReplayGain-Tags an", "it" to "Bilancia il volume dei brani usando i tag ReplayGain",
        "pt" to "Equilibra o volume das faixas usando tags ReplayGain", "ru" to "Выравнивает громкость треков по тегам ReplayGain",
        "ja" to "ReplayGain タグを使って曲の音量を揃えます", "zh" to "使用 ReplayGain 标签平衡歌曲音量",
        "ar" to "يوازن مستوى صوت المقاطع باستخدام وسوم ReplayGain", "ko" to "ReplayGain 태그로 곡 음량을 균일하게 맞춥니다"
    ),
    "connect_title" to mapOf(
        "en" to "BeatBox Connect", "tr" to "BeatBox Connect",
        "es" to "BeatBox Connect", "fr" to "BeatBox Connect",
        "de" to "BeatBox Connect", "it" to "BeatBox Connect",
        "pt" to "BeatBox Connect", "ru" to "BeatBox Connect",
        "ja" to "BeatBox Connect", "zh" to "BeatBox Connect",
        "ar" to "BeatBox Connect", "ko" to "BeatBox Connect"
    ),
    "connect_desc" to mapOf(
        "en" to "Control playback over local Wi-Fi with a PIN", "tr" to "PIN ile yerel Wi-Fi üzerinden çalmayı kontrol et",
        "es" to "Controla la reproducción por Wi-Fi local con un PIN", "fr" to "Contrôlez la lecture en Wi-Fi local avec un code PIN",
        "de" to "Wiedergabe im lokalen WLAN per PIN steuern", "it" to "Controlla la riproduzione su Wi-Fi locale con PIN",
        "pt" to "Controle a reprodução pelo Wi-Fi local com um PIN", "ru" to "Управление воспроизведением по локальному Wi-Fi с PIN-кодом",
        "ja" to "PIN でローカル Wi-Fi から再生を操作", "zh" to "使用 PIN 码通过局域网 Wi-Fi 控制播放",
        "ar" to "تحكم بالتشغيل عبر شبكة Wi-Fi المحلية برمز PIN", "ko" to "PIN으로 로컬 Wi-Fi에서 재생 제어"
    ),
    "connect_enable" to mapOf(
        "en" to "Allow remote control", "tr" to "Uzaktan kontrole izin ver",
        "es" to "Permitir control remoto", "fr" to "Autoriser le contrôle à distance",
        "de" to "Fernsteuerung erlauben", "it" to "Consenti controllo remoto",
        "pt" to "Permitir controle remoto", "ru" to "Разрешить удалённое управление",
        "ja" to "リモート操作を許可", "zh" to "允许远程控制",
        "ar" to "السماح بالتحكم عن بُعد", "ko" to "원격 제어 허용"
    ),
    "connect_pin" to mapOf(
        "en" to "PIN", "tr" to "PIN",
        "es" to "PIN", "fr" to "PIN",
        "de" to "PIN", "it" to "PIN",
        "pt" to "PIN", "ru" to "PIN",
        "ja" to "PIN", "zh" to "PIN",
        "ar" to "رمز PIN", "ko" to "PIN"
    ),
    "connect_address" to mapOf(
        "en" to "Host IP", "tr" to "Bilgisayar IP",
        "es" to "IP del equipo", "fr" to "IP de l'hôte",
        "de" to "Host-IP", "it" to "IP host",
        "pt" to "IP do computador", "ru" to "IP компьютера",
        "ja" to "ホスト IP", "zh" to "主机 IP",
        "ar" to "عنوان IP للمضيف", "ko" to "호스트 IP"
    ),
    "connect_scan" to mapOf(
        "en" to "Find PC", "tr" to "Bilgisayarı bul",
        "es" to "Buscar PC", "fr" to "Chercher le PC",
        "de" to "PC suchen", "it" to "Trova PC",
        "pt" to "Encontrar PC", "ru" to "Найти ПК",
        "ja" to "PCを検索", "zh" to "查找电脑",
        "ar" to "البحث عن الكمبيوتر", "ko" to "PC 찾기"
    ),
    "connect_scanning" to mapOf(
        "en" to "Searching local network…", "tr" to "Yerel ağ taranıyor…",
        "es" to "Buscando en la red local…", "fr" to "Recherche sur le réseau local…",
        "de" to "Lokales Netzwerk wird durchsucht…", "it" to "Ricerca sulla rete locale…",
        "pt" to "Procurando na rede local…", "ru" to "Поиск в локальной сети…",
        "ja" to "ローカルネットワークを検索中…", "zh" to "正在搜索局域网…",
        "ar" to "جارٍ البحث في الشبكة المحلية…", "ko" to "로컬 네트워크 검색 중…"
    ),
    "connect_connect" to mapOf(
        "en" to "Connect", "tr" to "Bağlan",
        "es" to "Conectar", "fr" to "Connecter",
        "de" to "Verbinden", "it" to "Connetti",
        "pt" to "Conectar", "ru" to "Подключиться",
        "ja" to "接続", "zh" to "连接",
        "ar" to "اتصال", "ko" to "연결"
    ),
    "connect_disconnect" to mapOf(
        "en" to "Disconnect", "tr" to "Bağlantıyı kes",
        "es" to "Desconectar", "fr" to "Déconnecter",
        "de" to "Trennen", "it" to "Disconnetti",
        "pt" to "Desconectar", "ru" to "Отключиться",
        "ja" to "切断", "zh" to "断开连接",
        "ar" to "قطع الاتصال", "ko" to "연결 해제"
    ),
    "connect_not_found" to mapOf(
        "en" to "No BeatBox Desktop found on Wi-Fi", "tr" to "Wi-Fi üzerinde BeatBox Masaüstü bulunamadı",
        "es" to "No se encontró BeatBox Desktop en Wi-Fi", "fr" to "Aucun BeatBox Desktop trouvé sur le Wi-Fi",
        "de" to "Kein BeatBox Desktop im WLAN gefunden", "it" to "Nessun BeatBox Desktop trovato sul Wi-Fi",
        "pt" to "Nenhum BeatBox Desktop encontrado no Wi-Fi", "ru" to "BeatBox Desktop не найден в сети Wi-Fi",
        "ja" to "Wi-Fi 上に BeatBox Desktop が見つかりませんでした", "zh" to "在 Wi-Fi 中未找到 BeatBox Desktop",
        "ar" to "لم يُعثر على BeatBox Desktop على شبكة Wi-Fi", "ko" to "Wi-Fi에서 BeatBox Desktop을 찾을 수 없습니다"
    ),
    "connect_error" to mapOf(
        "en" to "Could not connect (check IP and PIN)", "tr" to "Bağlanılamadı (IP ve PIN'i kontrol et)",
        "es" to "No se pudo conectar (revisa IP y PIN)", "fr" to "Connexion impossible (vérifiez l'IP et le PIN)",
        "de" to "Verbindung fehlgeschlagen (IP und PIN prüfen)", "it" to "Impossibile connettersi (controlla IP e PIN)",
        "pt" to "Não foi possível conectar (verifique IP e PIN)", "ru" to "Не удалось подключиться (проверьте IP и PIN)",
        "ja" to "接続できませんでした（IPとPINを確認）", "zh" to "连接失败（请检查 IP 和 PIN）",
        "ar" to "تعذر الاتصال (تحقق من IP وPIN)", "ko" to "연결할 수 없습니다 (IP와 PIN 확인)"
    ),
    "connect_invalid_host" to mapOf(
        "en" to "Only local network IP addresses are allowed", "tr" to "Yalnızca yerel ağ IP adreslerine izin verilir",
        "es" to "Solo se permiten direcciones IP de red local", "fr" to "Seules les adresses IP locales sont autorisées",
        "de" to "Nur lokale Netzwerk-IP-Adressen sind erlaubt", "it" to "Sono consentiti solo indirizzi IP locali",
        "pt" to "Apenas endereços IP de rede local são permitidos", "ru" to "Разрешены только локальные IP-адреса",
        "ja" to "ローカルネットワークの IP のみ許可されます", "zh" to "仅允许局域网 IP 地址",
        "ar" to "يُسمح فقط بعناوين IP للشبكة المحلية", "ko" to "로컬 네트워크 IP 주소만 허용됩니다"
    ),
    "connect_no_track" to mapOf(
        "en" to "Nothing playing", "tr" to "Çalan parça yok",
        "es" to "Nada en reproducción", "fr" to "Aucune lecture",
        "de" to "Nichts wird abgespielt", "it" to "Nessun brano in riproduzione",
        "pt" to "Nada tocando", "ru" to "Ничего не играет",
        "ja" to "再生中の曲はありません", "zh" to "当前无播放",
        "ar" to "لا يوجد تشغيل حالياً", "ko" to "재생 중인 곡 없음"
    ),
    "connect_sync_push" to mapOf(
        "en" to "Send backup to PC", "tr" to "Yedeği PC'ye gönder",
        "es" to "Enviar copia al PC", "fr" to "Envoyer la sauvegarde au PC",
        "de" to "Sicherung an PC senden", "it" to "Invia backup al PC",
        "pt" to "Enviar backup ao PC", "ru" to "Отправить копию на ПК",
        "ja" to "PCへバックアップ送信", "zh" to "发送备份到电脑",
        "ar" to "إرسال النسخة إلى الكمبيوتر", "ko" to "PC로 백업 보내기"
    ),
    "connect_sync_pull" to mapOf(
        "en" to "Get backup from PC", "tr" to "PC'den yedek al",
        "es" to "Obtener copia del PC", "fr" to "Récupérer la sauvegarde du PC",
        "de" to "Sicherung vom PC holen", "it" to "Ricevi backup dal PC",
        "pt" to "Receber backup do PC", "ru" to "Загрузить копию с ПК",
        "ja" to "PCからバックアップ取得", "zh" to "从电脑获取备份",
        "ar" to "استلام النسخة من الكمبيوتر", "ko" to "PC에서 백업 가져오기"
    ),
    "connect_sync_done" to mapOf(
        "en" to "Backup synced with PC", "tr" to "Yedek PC ile eşitlendi",
        "es" to "Copia sincronizada con el PC", "fr" to "Sauvegarde synchronisée avec le PC",
        "de" to "Sicherung mit PC synchronisiert", "it" to "Backup sincronizzato con il PC",
        "pt" to "Backup sincronizado com o PC", "ru" to "Копия синхронизирована с ПК",
        "ja" to "PCとバックアップを同期しました", "zh" to "已与电脑同步备份",
        "ar" to "تمت مزامنة النسخة مع الكمبيوتر", "ko" to "PC와 백업이 동기화되었습니다"
    ),
    "backup_section" to mapOf(
        "en" to "Backup & sync", "tr" to "Yedekleme ve eşitleme",
        "es" to "Copia y sincronización", "fr" to "Sauvegarde et synchronisation",
        "de" to "Sicherung und Sync", "it" to "Backup e sincronizzazione",
        "pt" to "Backup e sincronização", "ru" to "Копия и синхронизация",
        "ja" to "バックアップと同期", "zh" to "备份与同步",
        "ar" to "النسخ الاحتياطي والمزامنة", "ko" to "백업 및 동기화"
    ),
    "metadata_autofill" to mapOf(
        "en" to "Auto-fill from online", "tr" to "Bilgileri internetten doldur",
        "es" to "Autocompletar en línea", "fr" to "Remplir automatiquement en ligne",
        "de" to "Online automatisch ausfüllen", "it" to "Compila automaticamente online",
        "pt" to "Preencher automaticamente online", "ru" to "Заполнить из интернета",
        "ja" to "オンラインから自動入力", "zh" to "在线自动补全",
        "ar" to "ملء تلقائي من الإنترنت", "ko" to "온라인에서 자동 채우기"
    ),
    "metadata_autofilled" to mapOf(
        "en" to "Filled from %s — review and save", "tr" to "%s üzerinden dolduruldu — kontrol edip kaydedin",
        "es" to "Completado desde %s — revisa y guarda", "fr" to "Rempli depuis %s — vérifiez et enregistrez",
        "de" to "Von %s ausgefüllt — prüfen und speichern", "it" to "Compilato da %s — controlla e salva",
        "pt" to "Preenchido via %s — revise e salve", "ru" to "Заполнено из %s — проверьте и сохраните",
        "ja" to "%sから入力しました — 確認して保存してください", "zh" to "已从 %s 填充 — 请检查后保存",
        "ar" to "تم الملء من %s — راجع ثم احفظ", "ko" to "%s에서 채워짐 — 확인 후 저장하세요"
    ),
    "metadata_not_found" to mapOf(
        "en" to "No confident match found", "tr" to "Güvenilir bir eşleşme bulunamadı",
        "es" to "No se encontró una coincidencia fiable", "fr" to "Aucune correspondance fiable trouvée",
        "de" to "Keine zuverlässige Übereinstimmung gefunden", "it" to "Nessuna corrispondenza affidabile trovata",
        "pt" to "Nenhuma correspondência confiável encontrada", "ru" to "Надёжное совпадение не найдено",
        "ja" to "確実な一致が見つかりませんでした", "zh" to "未找到可靠匹配",
        "ar" to "لم يُعثر على تطابق موثوق", "ko" to "신뢰할 수 있는 일치를 찾지 못했습니다"
    ),
    "metadata_bulk_title" to mapOf(
        "en" to "Complete missing info", "tr" to "Eksik bilgileri tamamla",
        "es" to "Completar información faltante", "fr" to "Compléter les infos manquantes",
        "de" to "Fehlende Infos ergänzen", "it" to "Completa info mancanti",
        "pt" to "Completar informações ausentes", "ru" to "Заполнить недостающие данные",
        "ja" to "不足している情報を補完", "zh" to "补全缺失信息",
        "ar" to "إكمال المعلومات الناقصة", "ko" to "누락된 정보 채우기"
    ),
    "metadata_bulk_desc" to mapOf(
        "en" to "Scan missing artist, album, and cover art with preview", "tr" to "Eksik sanatçı, albüm ve kapakları önizlemeyle tara",
        "es" to "Escanea artista, álbum y portadas faltantes con vista previa", "fr" to "Analyser artiste, album et pochettes manquants avec aperçu",
        "de" to "Fehlende Künstler, Alben und Cover mit Vorschau suchen", "it" to "Cerca artista, album e copertine mancanti con anteprima",
        "pt" to "Buscar artista, álbum e capas ausentes com prévia", "ru" to "Поиск исполнителя, альбома и обложек с предпросмотром",
        "ja" to "不足したアーティスト・アルバム・カバーをプレビュー付きで検索", "zh" to "预览并补全缺失的歌手、专辑和封面",
        "ar" to "فحص الفنان والألبوم والغلاف الناقص مع معاينة", "ko" to "누락된 아티스트, 앨범, 커버를 미리보기로 검색"
    ),
    "metadata_bulk_scanning" to mapOf(
        "en" to "Scanning %1\$d / %2\$d…", "tr" to "Taranıyor %1\$d / %2\$d…",
        "es" to "Escaneando %1\$d / %2\$d…", "fr" to "Analyse %1\$d / %2\$d…",
        "de" to "Suche %1\$d / %2\$d…", "it" to "Scansione %1\$d / %2\$d…",
        "pt" to "Analisando %1\$d / %2\$d…", "ru" to "Сканирование %1\$d / %2\$d…",
        "ja" to "スキャン中 %1\$d / %2\$d…", "zh" to "正在扫描 %1\$d / %2\$d…",
        "ar" to "جارٍ الفحص %1\$d / %2\$d…", "ko" to "검색 중 %1\$d / %2\$d…"
    ),
    "metadata_bulk_empty" to mapOf(
        "en" to "No new matches found for missing items", "tr" to "Eksik kayıtlar için yeni eşleşme bulunamadı",
        "es" to "No se encontraron nuevas coincidencias", "fr" to "Aucune nouvelle correspondance trouvée",
        "de" to "Keine neuen Treffer für fehlende Einträge", "it" to "Nessuna nuova corrispondenza trovata",
        "pt" to "Nenhuma nova correspondência encontrada", "ru" to "Новые совпадения не найдены",
        "ja" to "不足項目に一致する候補が見つかりませんでした", "zh" to "未找到新的补全匹配",
        "ar" to "لم يُعثر على تطابقات جديدة", "ko" to "누락 항목에 대한 새 일치가 없습니다"
    ),
    "metadata_bulk_cover" to mapOf(
        "en" to "Cover art", "tr" to "Kapak",
        "es" to "Portada", "fr" to "Pochette",
        "de" to "Cover", "it" to "Copertina",
        "pt" to "Capa", "ru" to "Обложка",
        "ja" to "カバー", "zh" to "封面",
        "ar" to "الغلاف", "ko" to "커버"
    ),
    "metadata_bulk_apply" to mapOf(
        "en" to "Apply (%s)", "tr" to "Uygula (%s)",
        "es" to "Aplicar (%s)", "fr" to "Appliquer (%s)",
        "de" to "Übernehmen (%s)", "it" to "Applica (%s)",
        "pt" to "Aplicar (%s)", "ru" to "Применить (%s)",
        "ja" to "適用 (%s)", "zh" to "应用 (%s)",
        "ar" to "تطبيق (%s)", "ko" to "적용 (%s)"
    ),
    "metadata_bulk_applied" to mapOf(
        "en" to "Updated %s songs", "tr" to "%s şarkı güncellendi",
        "es" to "%s canciones actualizadas", "fr" to "%s morceaux mis à jour",
        "de" to "%s Titel aktualisiert", "it" to "%s brani aggiornati",
        "pt" to "%s músicas atualizadas", "ru" to "Обновлено треков: %s",
        "ja" to "%s曲を更新しました", "zh" to "已更新 %s 首歌曲",
        "ar" to "تم تحديث %s أغنية", "ko" to "%s곡이 업데이트되었습니다"
    ),
    "lyrics_pick_version" to mapOf(
        "en" to "Pick lyrics version", "tr" to "Başka söz sürümü seç",
        "es" to "Elegir versión de letra", "fr" to "Choisir une version des paroles",
        "de" to "Liedtext-Version wählen", "it" to "Scegli versione testo",
        "pt" to "Escolher versão da letra", "ru" to "Выбрать версию текста",
        "ja" to "歌詞のバージョンを選択", "zh" to "选择歌词版本",
        "ar" to "اختر نسخة الكلمات", "ko" to "가사 버전 선택"
    ),
    "lyrics_badge_synced" to mapOf(
        "en" to "SYNCED", "tr" to "SENKRON",
        "es" to "SINCRON.", "fr" to "SYNCHRO",
        "de" to "SYNCHRON", "it" to "SINCR.",
        "pt" to "SINCRON.", "ru" to "СИНХР.",
        "ja" to "同期", "zh" to "同步",
        "ar" to "متزامن", "ko" to "동기화"
    ),
    "lyrics_badge_plain" to mapOf(
        "en" to "PLAIN", "tr" to "DÜZ",
        "es" to "PLANA", "fr" to "SIMPLE",
        "de" to "EINFACH", "it" to "TESTO",
        "pt" to "SIMPLES", "ru" to "ТЕКСТ",
        "ja" to "通常", "zh" to "纯文本",
        "ar" to "عادي", "ko" to "일반"
    ),
    "lyrics_tap_sync" to mapOf(
        "en" to "Tap to sync", "tr" to "Vurarak eşitle",
        "es" to "Sincronizar tocando", "fr" to "Synchroniser au rythme",
        "de" to "Durch Tippen sync.", "it" to "Sincronizza toccando",
        "pt" to "Sincronizar tocando", "ru" to "Синхр. нажатиями",
        "ja" to "タップ同期", "zh" to "点击同步",
        "ar" to "مزامنة بالنقر", "ko" to "탭하여 동기화"
    ),
    "lyrics_tap_sync_mark" to mapOf(
        "en" to "Mark line", "tr" to "Satırı işaretle",
        "es" to "Marcar línea", "fr" to "Marquer la ligne",
        "de" to "Zeile markieren", "it" to "Segna riga",
        "pt" to "Marcar linha", "ru" to "Отметить строку",
        "ja" to "行をマーク", "zh" to "标记此行",
        "ar" to "تحديد السطر", "ko" to "줄 표시"
    ),
    "lyrics_tap_sync_undo" to mapOf(
        "en" to "Undo", "tr" to "Geri al",
        "es" to "Deshacer", "fr" to "Annuler",
        "de" to "Rückgängig", "it" to "Annulla",
        "pt" to "Desfazer", "ru" to "Отменить",
        "ja" to "戻す", "zh" to "撤销",
        "ar" to "تراجع", "ko" to "실행 취소"
    ),
    "lyrics_tap_sync_done" to mapOf(
        "en" to "All lines marked — save to apply", "tr" to "Tüm satırlar işaretlendi — kaydet",
        "es" to "Todas las líneas marcadas — guardar", "fr" to "Toutes les lignes marquées — enregistrer",
        "de" to "Alle Zeilen markiert — speichern", "it" to "Tutte le righe segnate — salva",
        "pt" to "Todas as linhas marcadas — salvar", "ru" to "Все строки отмечены — сохраните",
        "ja" to "全行マーク完了 — 保存して適用", "zh" to "已全部标记 — 保存以应用",
        "ar" to "تم تحديد كل السطور — احفظ للتطبيق", "ko" to "모든 줄 표시 완료 — 저장하세요"
    ),
    "lyrics_tap_sync_saved" to mapOf(
        "en" to "Synced lyrics saved", "tr" to "Senkron sözler kaydedildi",
        "es" to "Letras sincronizadas guardadas", "fr" to "Paroles synchronisées enregistrées",
        "de" to "Synchronisierte Texte gespeichert", "it" to "Testo sincronizzato salvato",
        "pt" to "Letras sincronizadas salvas", "ru" to "Синхронизированный текст сохранён",
        "ja" to "同期歌詞を保存しました", "zh" to "同步歌词已保存",
        "ar" to "تم حفظ الكلمات المتزامنة", "ko" to "동기화된 가사가 저장되었습니다"
    ),
    "lyrics_export_lrc" to mapOf(
        "en" to "Export .lrc", "tr" to ".lrc dışa aktar",
        "es" to "Exportar .lrc", "fr" to "Exporter .lrc",
        "de" to ".lrc exportieren", "it" to "Esporta .lrc",
        "pt" to "Exportar .lrc", "ru" to "Экспорт .lrc",
        "ja" to ".lrc を書き出し", "zh" to "导出 .lrc",
        "ar" to "تصدير .lrc", "ko" to ".lrc 내보내기"
    ),
    "lyrics_export_saved" to mapOf(
        "en" to ".lrc file saved", "tr" to ".lrc dosyası kaydedildi",
        "es" to "Archivo .lrc guardado", "fr" to "Fichier .lrc enregistré",
        "de" to ".lrc-Datei gespeichert", "it" to "File .lrc salvato",
        "pt" to "Arquivo .lrc salvo", "ru" to "Файл .lrc сохранён",
        "ja" to ".lrc ファイルを保存しました", "zh" to ".lrc 文件已保存",
        "ar" to "تم حفظ ملف .lrc", "ko" to ".lrc 파일이 저장되었습니다"
    ),
    "lyrics_export_failed" to mapOf(
        "en" to "Could not export .lrc", "tr" to ".lrc dışa aktarılamadı",
        "es" to "No se pudo exportar .lrc", "fr" to "Impossible d'exporter .lrc",
        "de" to ".lrc konnte nicht exportiert werden", "it" to "Impossibile esportare .lrc",
        "pt" to "Não foi possível exportar .lrc", "ru" to "Не удалось экспортировать .lrc",
        "ja" to ".lrc を書き出せませんでした", "zh" to "无法导出 .lrc",
        "ar" to "تعذر تصدير .lrc", "ko" to ".lrc를 내보내지 못했습니다"
    ),
    "lyrics_intro_hint" to mapOf(
        "en" to "Intro +%ss", "tr" to "Giriş +%ss",
        "es" to "Intro +%ss", "fr" to "Intro +%ss",
        "de" to "Intro +%ss", "it" to "Intro +%ss",
        "pt" to "Intro +%ss", "ru" to "Интро +%ss",
        "ja" to "前奏 +%ss", "zh" to "前奏 +%ss",
        "ar" to "مقدمة +%ss", "ko" to "전주 +%ss"
    ),
    "visualizer_style" to mapOf(
        "en" to "Visualizer style", "tr" to "Görselleştirici stili",
        "es" to "Estilo de visualizador", "fr" to "Style de visualiseur",
        "de" to "Visualizer-Stil", "it" to "Stile visualizzatore",
        "pt" to "Estilo do visualizador", "ru" to "Стиль визуализатора",
        "ja" to "ビジュアライザースタイル", "zh" to "可视化样式",
        "ar" to "نمط المرئيات", "ko" to "비주얼라이저 스타일"
    ),
    "viz_style_bars" to mapOf(
        "en" to "Spectrum bars", "tr" to "Spektrum çubukları",
        "es" to "Barras de espectro", "fr" to "Barres de spectre",
        "de" to "Spektrumbalken", "it" to "Barre spettro",
        "pt" to "Barras de espectro", "ru" to "Спектр",
        "ja" to "スペクトラムバー", "zh" to "频谱柱",
        "ar" to "أشرطة الطيف", "ko" to "스펙트럼 바"
    ),
    "viz_style_wave" to mapOf(
        "en" to "Aurora wave", "tr" to "Aurora dalgası",
        "es" to "Onda aurora", "fr" to "Onde aurore",
        "de" to "Aurora-Welle", "it" to "Onda aurora",
        "pt" to "Onda aurora", "ru" to "Волна аврора",
        "ja" to "オーロラウェーブ", "zh" to "极光波浪",
        "ar" to "موجة أورورا", "ko" to "오로라 웨이브"
    ),
    "viz_style_radial" to mapOf(
        "en" to "Radial halo", "tr" to "Dairesel hale",
        "es" to "Halo radial", "fr" to "Halo radial",
        "de" to "Radiales Halo", "it" to "Alone radiale",
        "pt" to "Halo radial", "ru" to "Круговое сияние",
        "ja" to "ラジアルハロー", "zh" to "环形光晕",
        "ar" to "هالة دائرية", "ko" to "방사형 헤일로"
    ),
    "viz_style_line" to mapOf(
        "en" to "Minimal line", "tr" to "Minimal çizgi",
        "es" to "Línea minimalista", "fr" to "Ligne minimale",
        "de" to "Minimale Linie", "it" to "Linea minimale",
        "pt" to "Linha minimalista", "ru" to "Минимальная линия",
        "ja" to "ミニマルライン", "zh" to "极简线条",
        "ar" to "خط بسيط", "ko" to "미니멀 라인"
    ),
    "vinyl_mode" to mapOf(
        "en" to "Vinyl deck mode", "tr" to "Plak görünümü",
        "es" to "Modo vinilo", "fr" to "Mode vinyle",
        "de" to "Schallplatten-Modus", "it" to "Modalità vinile",
        "pt" to "Modo vinil", "ru" to "Режим винила",
        "ja" to "レコードモード", "zh" to "黑胶唱片模式",
        "ar" to "وضع الفينيل", "ko" to "바이닐 턴테이블 모드"
    ),
    "ambient_edge_aura" to mapOf(
        "en" to "Ambient edge aura", "tr" to "Kenar aurora ışığı",
        "es" to "Aura ambiental en bordes", "fr" to "Aura ambiante sur les bords",
        "de" to "Rand-Aurora-Leuchten", "it" to "Aura ambientale ai bordi",
        "pt" to "Aura ambiente nas bordas", "ru" to "Подсветка краёв",
        "ja" to "エッジオーロラ", "zh" to "边缘极光氛围灯",
        "ar" to "هالة الحواف المحيطية", "ko" to "가장자리 오로라 조명"
    ),
    "ambient_edge_aura_desc" to mapOf(
        "en" to "Subtle beat-reactive glow along player edges", "tr" to "Oynatıcı kenarlarında ritme duyarlı yumuşak ışık",
        "es" to "Brillo sutil al ritmo en los bordes del reproductor", "fr" to "Lueur subtile au rythme sur les bords du lecteur",
        "de" to "Dezentes taktsynchrones Leuchten an den Rändern", "it" to "Bagliore soffuso a ritmo lungo i bordi del player",
        "pt" to "Brilho suave no ritmo nas bordas do player", "ru" to "Мягкое свечение по краям плеера в такт музыке",
        "ja" to "プレーヤー端がビートに合わせて柔らかく光ります", "zh" to "播放器边缘随节拍柔和发光",
        "ar" to "توهج خفيف متفاعل مع الإيقاع على حواف المشغل", "ko" to "플레이어 가장자리가 비트에 맞춰 부드럽게 빛납니다"
    )
)

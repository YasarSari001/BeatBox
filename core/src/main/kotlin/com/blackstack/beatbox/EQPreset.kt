package com.blackstack.beatbox

enum class EQPreset(val label: String, val labelTR: String, val desc: String, val descTR: String) {
    NONE("Normal", "Normal", "Original balanced audio profile", "Orijinal dengeli ses profili"),
    BASS_BOOST("Bass Boost", "Bas Güçlendirme", "Deep low-end punch & enhanced rhythm", "Derin bas vuruşları ve güçlü ritim"),
    VOCAL("Vocal Boost", "Vokal", "Crystal clear vocals & speech clarity", "Net ve ön planda vokaller"),
    TREBLE("Treble Boost", "Tiz", "Bright highs & crisp instrument details", "Parlak tizler ve enstrüman detayları"),
    LOUDNESS("Loudness", "Yüksek Ses", "Maximized volume & rich fullness", "Maksimum ses seviyesi ve dolgunluk"),
    ELECTRONIC("Electronic", "Elektronik", "Punchy sub-bass & sparkling synths", "Güçlü alt bas ve parlak synth detayları"),
    ROCK("Rock", "Rock", "Driven guitars & energetic percussion", "Belirgin gitarlar ve enerjik davullar"),
    ACOUSTIC("Acoustic", "Akustik", "Warm mids & natural instrument tone", "Sıcak orta frekanslar ve doğal enstrümanlar"),
    CAR("Car Audio", "Araç Sesi", "Compensates for road noise & cabin acoustics", "Yol gürültüsü ve araç kabini için dengeli"),
    HEADPHONES("Headphones", "Kulaklık", "Clean imaging & balanced AutoEQ curve", "Temiz sahne ve dengeli kulaklık eğrisi"),
    CUSTOM("Custom", "Özel", "Your saved equalizer profile", "Kaydettiğin ekolayzer profili");
}

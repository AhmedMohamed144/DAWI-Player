package com.dawi.player.library

import java.text.Normalizer
import java.util.Locale

enum class SmartCategory {
    MUSIC,
    QURAN,
    PODCAST,
}

/**
 * An offline classifier for library metadata. It deliberately has no Android or data-layer
 * dependencies so its decisions can be tested on the JVM.
 */
object SmartClassifier {
    private const val PODCAST_DURATION_MS = 15 * 60 * 1_000L

    fun classify(
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
        categoryOverride: String? = null,
    ): SmartCategory {
        categoryOverride.toCategoryOrNull()?.let { return it }

        val metadata = normalize("$title $artist $album")
        if (metadata.containsAnyPhrase(quranKeywords) ||
            metadata.containsAnyPhrase(reciterNames) ||
            surahNames.any { metadata.containsPhrase(it) }
        ) {
            return SmartCategory.QURAN
        }

        if (metadata.containsAnyPhrase(podcastKeywords) || durationMs >= PODCAST_DURATION_MS) {
            return SmartCategory.PODCAST
        }
        return SmartCategory.MUSIC
    }

    private fun String?.toCategoryOrNull(): SmartCategory? =
        when (this?.trim()?.lowercase(Locale.ROOT)) {
            "music" -> SmartCategory.MUSIC
            "quran" -> SmartCategory.QURAN
            "podcast" -> SmartCategory.PODCAST
            else -> null
        }

    private fun normalize(value: String): String {
        val withoutArabicMarks = value
            .replace('\u0640', ' ')
            .replace(Regex("[\\u064B-\\u065F\\u0670\\u06D6-\\u06ED]"), "")
            .replace(Regex("[إأٱآ]"), "ا")
            .replace('ى', 'ي')
            .replace('ؤ', 'و')
            .replace('ئ', 'ي')
            .replace('ة', 'ه')
        val decomposed = Normalizer.normalize(withoutArabicMarks, Normalizer.Form.NFD)
        val withoutLatinMarks = buildString(decomposed.length) {
            decomposed.forEach { character ->
                if (Character.getType(character) != Character.NON_SPACING_MARK.toInt() &&
                    Character.getType(character) != Character.COMBINING_SPACING_MARK.toInt()
                ) {
                    append(character)
                }
            }
        }
        return buildString(withoutLatinMarks.length) {
            var previousWasSpace = true
            withoutLatinMarks.lowercase(Locale.ROOT).forEach { character ->
                if (Character.isLetterOrDigit(character)) {
                    append(character)
                    previousWasSpace = false
                } else if (!previousWasSpace) {
                    append(' ')
                    previousWasSpace = true
                }
            }
        }.trim()
    }

    private fun String.containsPhrase(phrase: String): Boolean =
        " $this ".contains(" $phrase ")

    private fun String.containsAnyPhrase(phrases: Set<String>): Boolean =
        phrases.any { phrase -> containsPhrase(phrase) }

    private val quranKeywords = normalizePhrases(
        """
            quran|qur an|koran|al quran|holy quran|quran recitation|quran audio|tilawah|tilawat|
            murattal|murottal|tajweed|recitation of the quran|azan|adhan|athaan|aadhan|
            قرآن|القرآن|القران|تلاوة|ترتيل|تجويد|أذان|اذان|آذان|الأذان|الاذان
        """,
    )

    private val podcastKeywords = normalizePhrases(
        """
            podcast|podcasts|episode|episodes|talk show|interview|radio show|audiobook|
            podcast episode|بودكاست|حلقة بودكاست|حوار
        """,
    )

    private val reciterNames = normalizePhrases(
        """
            mishary rashid alafasy|mishary alafasy|mishari al afasy|مشاري العفاسي|مشاري راشد العفاسي|
            abdul rahman al sudais|abdurrahman as sudais|abdulrahman al sudais|عبدالرحمن السديس|عبد الرحمن السديس|
            mahir al muaiqly|maher al muaiqly|maher al muayqili|ماهر المعيقلي|
            abdul basit|abdel basit|abdulbasit|عبد الباسط|عبدالباسط|
            saad al ghamdi|saad alghamdi|سعد الغامدي|
            mahmoud khalil al husary|mahmoud al husary|محمود خليل الحصري|محمود الحصري|
            yasser al dosari|yasser al dossari|ياسر الدوسري|
            hani ar rifai|hani al rifai|هاني الرفاعي|
            nasser al qatami|ناصر القطامي|
            islam sobhi|اسلام صبحي|إسلام صبحي|
            omar hisham|عمر هشام|
            ahmed al ajmi|أحمد العجمي|احمد العجمي|
            salah bukhatir|صلاح بوخاطر|
            minshawi|muhammad siddiq al minshawi|محمد صديق المنشاوي|المنشاوي
        """,
    )

    /**
     * Canonical Arabic surah names and common Latin transliterations/aliases. Normalization
     * handles diacritics, Arabic alef/ya variants, and punctuation before matching.
     */
    private val surahNames: Set<String> = listOf(
        "Al-Fatihah|Al-Fatiha|Al Fatihah|The Opening" to "الفاتحة",
        "Al-Baqarah|Al-Baqara|Baqarah|The Cow" to "البقرة",
        "Aal-Imran|Al-Imran|Ali Imran|The Family of Imran" to "آل عمران",
        "An-Nisa|Al-Nisa|The Women" to "النساء",
        "Al-Maidah|Al-Ma'idah|The Table" to "المائدة",
        "Al-Anam|Al-An'am|The Cattle" to "الأنعام",
        "Al-Araf|Al-A'raf|The Heights" to "الأعراف",
        "Al-Anfal|The Spoils of War" to "الأنفال",
        "At-Tawbah|At-Taubah|The Repentance" to "التوبة",
        "Yunus|Jonah" to "يونس",
        "Hud" to "هود",
        "Yusuf|Joseph" to "يوسف",
        "Ar-Rad|Ar-Ra'd|The Thunder" to "الرعد",
        "Ibrahim|Abraham" to "إبراهيم",
        "Al-Hijr|The Rocky Tract" to "الحجر",
        "An-Nahl|The Bee" to "النحل",
        "Al-Isra|Bani Israil|The Night Journey" to "الإسراء",
        "Al-Kahf|The Cave" to "الكهف",
        "Maryam|Mary" to "مريم",
        "Ta-Ha|Taha" to "طه",
        "Al-Anbiya|The Prophets" to "الأنبياء",
        "Al-Hajj|The Pilgrimage" to "الحج",
        "Al-Muminun|Al-Mu'minun|The Believers" to "المؤمنون",
        "An-Nur|The Light" to "النور",
        "Al-Furqan|The Criterion" to "الفرقان",
        "Ash-Shuara|Ash-Shu'ara|The Poets" to "الشعراء",
        "An-Naml|The Ant" to "النمل",
        "Al-Qasas|The Stories" to "القصص",
        "Al-Ankabut|The Spider" to "العنكبوت",
        "Ar-Rum|The Romans" to "الروم",
        "Luqman" to "لقمان",
        "As-Sajdah|The Prostration" to "السجدة",
        "Al-Ahzab|The Confederates" to "الأحزاب",
        "Saba|Sheba" to "سبأ",
        "Fatir|The Originator" to "فاطر",
        "Ya-Sin|Yasin" to "يس",
        "As-Saffat|Those Who Set the Ranks" to "الصافات",
        "Sad" to "ص",
        "Az-Zumar|The Groups" to "الزمر",
        "Ghafir|Al-Mumin|Al-Mu'min|The Forgiver" to "غافر",
        "Fussilat|Ha Mim Sajdah|Explained in Detail" to "فصلت",
        "Ash-Shura|The Consultation" to "الشورى",
        "Az-Zukhruf|The Ornaments of Gold" to "الزخرف",
        "Ad-Dukhan|The Smoke" to "الدخان",
        "Al-Jathiyah|The Crouching" to "الجاثية",
        "Al-Ahqaf|The Wind-Curved Sandhills" to "الأحقاف",
        "Muhammad" to "محمد",
        "Al-Fath|The Victory" to "الفتح",
        "Al-Hujurat|The Rooms" to "الحجرات",
        "Qaf" to "ق",
        "Adh-Dhariyat|The Winnowing Winds" to "الذاريات",
        "At-Tur|The Mount" to "الطور",
        "An-Najm|The Star" to "النجم",
        "Al-Qamar|The Moon" to "القمر",
        "Ar-Rahman|The Most Merciful" to "الرحمن",
        "Al-Waqiah|Al-Waqi'ah|The Inevitable" to "الواقعة",
        "Al-Hadid|The Iron" to "الحديد",
        "Al-Mujadilah|The Pleading Woman" to "المجادلة",
        "Al-Hashr|The Exile" to "الحشر",
        "Al-Mumtahanah|The Tested Woman" to "الممتحنة",
        "As-Saff|The Ranks" to "الصف",
        "Al-Jumuah|Al-Jumu'ah|Friday" to "الجمعة",
        "Al-Munafiqun|The Hypocrites" to "المنافقون",
        "At-Taghabun|The Mutual Disillusion" to "التغابن",
        "At-Talaq|The Divorce" to "الطلاق",
        "At-Tahrim|The Prohibition" to "التحريم",
        "Al-Mulk|The Sovereignty" to "الملك",
        "Al-Qalam|The Pen" to "القلم",
        "Al-Haqqah|The Reality" to "الحاقة",
        "Al-Maarij|Al-Ma'arij|The Ascending Stairways" to "المعارج",
        "Nuh|Noah" to "نوح",
        "Al-Jinn|The Jinn" to "الجن",
        "Al-Muzzammil|The Enshrouded One" to "المزمل",
        "Al-Muddaththir|The Cloaked One" to "المدثر",
        "Al-Qiyamah|The Resurrection" to "القيامة",
        "Al-Insan|Ad-Dahr|The Human" to "الإنسان",
        "Al-Mursalat|Those Sent Forth" to "المرسلات",
        "An-Naba|The Tidings" to "النبأ",
        "An-Naziat|An-Nazi'at|Those Who Drag Forth" to "النازعات",
        "Abasa|He Frowned" to "عبس",
        "At-Takwir|The Overthrowing" to "التكوير",
        "Al-Infitar|The Cleaving" to "الانفطار",
        "Al-Mutaffifin|The Defrauders" to "المطففين",
        "Al-Inshiqaq|The Splitting Open" to "الانشقاق",
        "Al-Buruj|The Mansions of the Stars" to "البروج",
        "At-Tariq|The Nightcomer" to "الطارق",
        "Al-Ala|Al-A'la|The Most High" to "الأعلى",
        "Al-Ghashiyah|The Overwhelming" to "الغاشية",
        "Al-Fajr|The Dawn" to "الفجر",
        "Al-Balad|The City" to "البلد",
        "Ash-Shams|The Sun" to "الشمس",
        "Al-Layl|The Night" to "الليل",
        "Ad-Duha|The Morning Hours" to "الضحى",
        "Ash-Sharh|Al-Inshirah|The Relief" to "الشرح",
        "At-Tin|The Fig" to "التين",
        "Al-Alaq|Al-Alaq|The Clinging Clot" to "العلق",
        "Al-Qadr|The Power" to "القدر",
        "Al-Bayyinah|The Clear Proof" to "البينة",
        "Az-Zalzalah|The Earthquake" to "الزلزلة",
        "Al-Adiyat|The Chargers" to "العاديات",
        "Al-Qariah|Al-Qari'ah|The Calamity" to "القارعة",
        "At-Takathur|The Rivalry in Worldly Increase" to "التكاثر",
        "Al-Asr|The Declining Day" to "العصر",
        "Al-Humazah|The Slanderer" to "الهمزة",
        "Al-Fil|The Elephant" to "الفيل",
        "Quraysh|Quraish" to "قريش",
        "Al-Maun|Al-Ma'un|The Small Kindnesses" to "الماعون",
        "Al-Kawthar|The Abundance" to "الكوثر",
        "Al-Kafirun|The Disbelievers" to "الكافرون",
        "An-Nasr|The Divine Support" to "النصر",
        "Al-Masad|Al-Lahab|The Palm Fiber" to "المسد",
        "Al-Ikhlas|The Sincerity" to "الإخلاص",
        "Al-Falaq|The Daybreak" to "الفلق",
        "An-Nas|The Mankind" to "الناس",
    ).flatMap { (latinNames, arabicName) ->
        (latinNames.split('|') + arabicName).map(::normalize)
    }.toSet()

    private fun normalizePhrases(source: String): Set<String> =
        source.split('|', '\n').map(::normalize).filter(String::isNotEmpty).toSet()
}

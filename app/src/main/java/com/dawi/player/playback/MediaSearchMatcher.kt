package com.dawi.player.playback

data class SearchTrack(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val isQuran: Boolean,
)

data class SearchPlaylist(
    val id: Long,
    val name: String,
    val trackIds: List<Long>,
)

sealed interface MediaSearchResult {
    data class Play(val trackIds: List<Long>, val startIndex: Int, val shuffle: Boolean) : MediaSearchResult
    data class OpenPlaylist(val playlistId: Long) : MediaSearchResult
    data object OpenPlaylistsTab : MediaSearchResult
    data object None : MediaSearchResult
}

object MediaSearchMatcher {
    private val diacritics = Regex("""[\u064B-\u0652\u0670\u0640]""")
    private val separators = Regex("""[^\p{L}\p{N}]+""")
    private val arabicDigits = mapOf(
        '٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4',
        '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9',
    )

    private val surahAliases = mapOf(
        "الفاتحة" to listOf("fatiha", "فاتحة"),
        "البقرة" to listOf("baqara", "بقرة"),
        "ال عمران" to listOf("imran", "عمران"),
        "النساء" to listOf("nisa", "نساء"),
        "المائدة" to listOf("maida", "مائدة"),
        "الانعام" to listOf("anam", "انعام"),
        "الاعراف" to listOf("araf", "اعراف"),
        "الانفال" to listOf("anfal", "انفال"),
        "التوبة" to listOf("tawba", "توبة"),
        "يونس" to listOf("yunus", "يونس"),
        "هود" to listOf("hud", "هود"),
        "يوسف" to listOf("yusuf", "يوسف"),
        "الرعد" to listOf("raad", "رعد"),
        "ابراهيم" to listOf("ibrahim", "ابراهيم"),
        "الحجر" to listOf("hijr", "حجر"),
        "النحل" to listOf("nahl", "نحل"),
        "الاسراء" to listOf("isra", "اسراء"),
        "الكهف" to listOf("kahf", "كهف"),
        "مريم" to listOf("maryam", "مريم"),
        "طه" to listOf("taha", "طه"),
        "الانباء" to listOf("naba", "نباء"),
        "الانبیاء" to listOf("anbiya", "انبیاء"),
        "طسم" to listOf("ta-sin", "طسم"),
        "العنكبوت" to listOf("ankabut", "عنكبوت"),
        "الروم" to listOf("rum", "روم"),
        "لقمان" to listOf("luqman", "لقمان"),
        "السجدة" to listOf("sajda", "سجدة"),
        "الاحزاب" to listOf("ahzab", "احزاب"),
        "سبا" to listOf("saba", "سبا"),
        "فاطر" to listOf("fatir", "فاطر"),
        "يس" to listOf("yaseen", "ya-sin", "يس"),
        "الصافات" to listOf("saffat", "صافات"),
        "ص" to listOf("sad", "ص"),
        "الزمر" to listOf("zumar", "زمر"),
        "غافر" to listOf("ghafir", "غافر"),
        "فصلت" to listOf("fussilat", "فصلت"),
        "الشورى" to listOf("shura", "شورى"),
        "الزخرف" to listOf("zukhruf", "زخرف"),
        "الدخان" to listOf("dukhan", "دخان"),
        "الجاثية" to listOf("jathiya", "جاثية"),
        "الاحقاف" to listOf("ahqaf", "احقاف"),
        "محمد" to listOf("muhammad", "محمد"),
        "الفتح" to listOf("fath", "فتح"),
        "الحجرات" to listOf("hujurat", "حجرات"),
        "ق" to listOf("qaf", "ق"),
        "الذاريات" to listOf("dhariyat", "ذاريات"),
        "الطور" to listOf("tur", "طور"),
        "النجم" to listOf("najm", "نجم"),
        "القمر" to listOf("qamar", "قمر"),
        "الرحمن" to listOf("rahman", "رحمن"),
        "الواقعة" to listOf("waqia", "واقعة"),
        "الحديد" to listOf("hadid", "حديد"),
        "المجادلة" to listOf("mujadila", "مجادلة"),
        "الحشر" to listOf("hashr", "حشر"),
        "الممتحنة" to listOf("mumtahina", "ممتحنة"),
        "الصف" to listOf("saff", "صف"),
        "الجمعة" to listOf("jumua", "جمعة"),
        "المنافقون" to listOf("munafiqun", "منافقون"),
        "التغابن" to listOf("taghabun", "تغابن"),
        "الطلاق" to listOf("talaq", "طلاق"),
        "التحريم" to listOf("tahrim", "تحريم"),
        "الملك" to listOf("mulk", "ملك"),
        "القلم" to listOf("qalam", "قلم"),
        "الحاقة" to listOf("haqqa", "حاقة"),
        "المعارج" to listOf("maarij", "معارج"),
        "نوح" to listOf("nuh", "نوح"),
        "الجن" to listOf("jinn", "جن"),
        "المزمل" to listOf("muzzammil", "مزمل"),
        "المدثر" to listOf("muddathir", "مدثر"),
        "القيامة" to listOf("qiyama", "قيامة"),
        "الانسان" to listOf("insan", "انسان"),
        "المرسلات" to listOf("mursalat", "مرسلات"),
        "النباء" to listOf("naba", "نباء"),
        "النازعات" to listOf("naziat", "نازعات"),
        "عبس" to listOf("abasa", "عبس"),
        "التكوير" to listOf("takwir", "تكوير"),
        "الانفطار" to listOf("infitar", "انفطار"),
        "المطففين" to listOf("mutaffifin", "مطففين"),
        "الانشقاق" to listOf("inshiqaq", "انشقاق"),
        "البروج" to listOf("buruj", "بروج"),
        "الطارق" to listOf("tariq", "طارق"),
        "الاعلى" to listOf("ala", "اعلى"),
        "الغاشية" to listOf("ghashiya", "غاشية"),
        "الفجر" to listOf("fajr", "فجر"),
        "البلد" to listOf("balad", "بلد"),
        "الشمس" to listOf("shams", "شمس"),
        "الليل" to listOf("lail", "ليل"),
        "الضحى" to listOf("duha", "ضحى"),
        "الشرح" to listOf("sharh", "شرح"),
        "التين" to listOf("tin", "تين"),
        "العلق" to listOf("alaq", "علق"),
        "القدر" to listOf("qadr", "قدر"),
        "البينة" to listOf("bayyina", "بينة"),
        "الزلزلة" to listOf("zalzala", "زلزلة"),
        "العاديات" to listOf("adiyat", "عاديات"),
        "القارعة" to listOf("qaria", "قارعة"),
        "التكاثر" to listOf("takathur", "تكاثر"),
        "العصر" to listOf("asr", "عصر"),
        "الهمزة" to listOf("humaza", "همزة"),
        "الفيل" to listOf("fil", "فيل"),
        "قريش" to listOf("quraish", "قريش"),
        "الماعون" to listOf("maun", "ماعون"),
        "الكوثر" to listOf("kawthar", "كوثر"),
        "الكافرون" to listOf("kafirun", "كافرون"),
        "النصر" to listOf("nasr", "نصر"),
        "المسد" to listOf("masad", "مسد"),
        "الاخلاص" to listOf("ikhlas", "اخلاص"),
        "الفلق" to listOf("falaq", "فلق"),
        "الناس" to listOf("nas", "ناس"),
    )

    fun normalize(value: String): String {
        val mapped = value.map { arabicDigits[it] ?: it }.joinToString("")
        return mapped.lowercase()
            .replace(diacritics, "")
            .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
            .replace('ى', 'ي').replace('ة', 'ه')
            .replace(separators, " ")
            .trim()
            .replace(Regex("""\s+"""), " ")
    }

    fun match(
        query: String,
        tracks: List<SearchTrack>,
        playlists: List<SearchPlaylist> = emptyList(),
        favoriteIds: List<Long> = emptyList(),
    ): MediaSearchResult {
        val n = normalize(query)
        if (n.isEmpty() || tracks.isEmpty()) return MediaSearchResult.None
        val shuffle = listOf("shuffle", "عشوائي", "خلط", "عشوائى").any { n.contains(it) }
        val allIds = tracks.map(SearchTrack::id)

        if (isPlayAll(n)) return MediaSearchResult.Play(allIds, 0, shuffle)
        if (listOf("favorites", "favourites", "المفضله", "المفضلات", "مفضله").any { n.contains(it) }) {
            val ids = favoriteIds.filter { it in allIds }.ifEmpty { allIds }
            return MediaSearchResult.Play(ids, 0, shuffle)
        }
        if (listOf("playlists", "قوائم التشغيل", "قائمة التشغيل", "قوائم").any { n == it || n.contains(it) } &&
            playlists.none { normalize(it.name) == n }
        ) {
            return MediaSearchResult.OpenPlaylistsTab
        }

        val quranTracks = tracks.filter(SearchTrack::isQuran).ifEmpty { tracks }
        if (isQuranQuery(n)) {
            val surahKey = surahRemainder(n)
            val match = findSurah(surahKey, quranTracks)
            val ids = quranTracks.map(SearchTrack::id)
            return if (match != null) {
                MediaSearchResult.Play(ids, ids.indexOf(match.id).coerceAtLeast(0), false)
            } else {
                MediaSearchResult.Play(ids, 0, shuffle)
            }
        }

        playlists.firstOrNull { normalize(it.name) == n || (n.length >= 3 && normalize(it.name).contains(n)) }
            ?.let { playlist ->
                return if (playlist.trackIds.isNotEmpty()) {
                    MediaSearchResult.Play(playlist.trackIds.filter { it in allIds }.ifEmpty { playlist.trackIds }, 0, shuffle)
                } else {
                    MediaSearchResult.OpenPlaylist(playlist.id)
                }
            }

        val artistMatches = tracks.filter { track ->
            val artist = normalize(track.artist)
            artist.isNotEmpty() && n.length >= 2 && (artist == n || artist.contains(n))
        }
        if (artistMatches.isNotEmpty() && tracks.none { normalize(it.title) == n }) {
            return MediaSearchResult.Play(artistMatches.map(SearchTrack::id), 0, shuffle)
        }

        val titleMatch = tracks.firstOrNull { normalize(it.title) == n }
            ?: tracks.firstOrNull { n.length >= 2 && normalize(it.title).contains(n) }
            ?: tracks.firstOrNull { normalize(it.title).let { t -> n.length >= 3 && t.contains(n) } }
        if (titleMatch != null) {
            return MediaSearchResult.Play(allIds, allIds.indexOf(titleMatch.id).coerceAtLeast(0), false)
        }
        return MediaSearchResult.None
    }

    private fun isPlayAll(n: String): Boolean = listOf(
        "play all", "all songs", "all tracks", "all music", "play everything",
        "shuffle all", "shuffle songs", "shuffle tracks", "shuffle music",
        "كل الاغاني", "كل الأغاني", "شغل كل", "تشغيل الكل", "كل المقاطع", "كل الموسيقى", "الكل",
    ).any { n.contains(it) } || n == "all" || n in setOf("shuffle", "عشوائي", "خلط", "عشوائى")

    private fun isQuranQuery(n: String): Boolean =
        listOf("quran", "qur'an", "قران", "قرآن", "surah", "سورة", "سوره", "القران", "القرآن").any { n.contains(it) }

    private fun surahRemainder(n: String): String {
        var key = n
        listOf("سورة", "سوره", "surah", "سوره ").forEach { key = key.replace(it, " ") }
        return key.trim()
    }

    private fun findSurah(key: String, quranTracks: List<SearchTrack>): SearchTrack? {
        if (key.isEmpty()) return null
        val number = key.toIntOrNull()
        if (number != null) {
            return quranTracks.firstOrNull { Regex("""\b$number\b""").containsMatchIn(it.title) }
                ?: quranTracks.firstOrNull { it.title.contains(number.toString()) }
        }
        val aliases = surahAliases[key] ?: listOf(key)
        return quranTracks.firstOrNull { track ->
            val title = normalize(track.title)
            aliases.any { alias -> title.contains(normalize(alias)) }
        }
    }
}
package com.pulseplay.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import kotlin.math.abs

val LocalArabic = staticCompositionLocalOf { false }

private val arabicCopy = mapOf(
    "Songs" to "الأغاني",
    "Albums" to "الألبومات",
    "Artists" to "الفنانون",
    "Folders" to "المجلدات",
    "Playlists" to "قوائم التشغيل",
    "Videos" to "الفيديوهات",
    "Search your library" to "ابحث في مكتبتك",
    "YOUR SOUND. YOUR SPACE." to "موسيقاك. مساحتك.",
    "Search" to "بحث",
    "Close search" to "إغلاق البحث",
    "Settings" to "الإعدادات",
    "Your sound, right here" to "صوتك، هنا",
    "PulsePlay only reads media stored on this device." to "يعرض PulsePlay الوسائط المخزنة على هذا الجهاز فقط.",
    "Browse local media" to "تصفّح الوسائط المحلية",
    "Your library is taking shape" to "مكتبتك بانتظار موسيقاك",
    "No local matches" to "لا توجد نتائج محلية",
    "Add audio or video to this device and it will appear here." to "أضف صوتاً أو فيديو إلى الجهاز ليظهر هنا.",
    "Try another title, artist, or album." to "جرّب عنواناً أو فناناً أو ألبوماً آخر.",
    "Add to playlist" to "أضف إلى قائمة تشغيل",
    "Add tracks" to "أضف المقطوعات",
    "Clear" to "مسح",
    "Play" to "تشغيل",
    "selected" to "محدد",
    "Create a playlist" to "أنشئ قائمة تشغيل",
    "YOUR COLLECTION" to "مجموعتك",
    "Playlists you make stay on this device." to "تبقى قوائم التشغيل التي تنشئها على هذا الجهاز.",
    "New playlist" to "قائمة تشغيل جديدة",
    "Playlist name" to "اسم القائمة",
    "Cancel" to "إلغاء",
    "Create" to "إنشاء",
    "A playlist with room to grow." to "قائمة جاهزة لإضافة المزيد.",
    "Add local songs" to "أضف أغاني محلية",
    "tracks · drag to reorder" to "مقطوعات · اسحب لإعادة الترتيب",
    "Add songs" to "أضف الأغاني",
    "Your playlists live on this device." to "قوائم التشغيل محفوظة على هذا الجهاز.",
    "Create a playlist to keep selected tracks together." to "أنشئ قائمة تشغيل للاحتفاظ بالمقطوعات المحددة معاً.",
    "Saved offline · tap to open" to "محفوظة دون اتصال · اضغط للفتح",
    "Back to playlists" to "العودة إلى قوائم التشغيل",
    "Delete playlist" to "حذف قائمة التشغيل",
    "Delete this playlist?" to "حذف قائمة التشغيل؟",
    "This removes the playlist from this device. Audio files stay where they are." to "تُحذف القائمة من هذا الجهاز. تبقى الملفات الصوتية في مكانها.",
    "Delete" to "حذف",
    "Untitled media" to "وسائط بلا عنوان",
    "On this device" to "على هذا الجهاز",
    "No synced lyrics yet" to "لا توجد كلمات متزامنة بعد",
    "Load an .lrc file stored on this device." to "حمّل ملف ‎.lrc من هذا الجهاز.",
    "Choose LRC file" to "اختر ملف كلمات",
    "NOW PLAYING" to "قيد التشغيل",
    "SYNCED LYRICS" to "كلمات متزامنة",
    "Player" to "المشغّل",
    "Lyrics" to "الكلمات",
    "Show player" to "عرض المشغّل",
    "Choose a local track" to "اختر مقطوعة محلية",
    "PulsePlay · Offline" to "PulsePlay · دون اتصال",
    "Nothing playing yet" to "لا يوجد شيء قيد التشغيل",
    "Sound studio" to "استوديو الصوت",
    "Shape the sound on this device" to "اضبط الصوت على هذا الجهاز",
    "AMOLED black" to "أسود AMOLED",
    "Pure black background with a mint accent" to "خلفية سوداء نقية مع لمسة نعناعية",
    "English" to "الإنجليزية",
    "العربية" to "العربية",
    "Brightness" to "السطوع",
    "Volume" to "مستوى الصوت",
    "Back to library" to "العودة إلى المكتبة",
    "Previous track" to "المقطوعة السابقة",
    "Next track" to "المقطوعة التالية",
    "Pause" to "إيقاف مؤقت",
    "Like" to "أعجبني",
    "Unlike" to "إلغاء الإعجاب",
    "Change visualizer style" to "تغيير نمط العرض",
    "Back" to "رجوع",
    "Picture in Picture" to "صورة داخل صورة",
    "Seek back" to "رجوع",
    "Seek forward" to "تقديم",
    "Glow ring" to "حلقة متوهجة",
    "Radial" to "شعاعي",
    "Spectrum" to "طيف",
    "Wave" to "موجة",
    "No music found" to "لم يتم العثور على موسيقى",
    "Bass boost" to "تعزيز الجهير",
    "Room reverb" to "صدى الغرفة",
    "Virtualizer" to "الصوت المحيطي",
    "Volume boost" to "تعزيز مستوى الصوت",
    "Normal" to "عادي",
    "Classical" to "كلاسيكي",
    "Dance" to "رقص",
    "Flat" to "مسطح",
    "Folk" to "شعبي",
    "Heavy Metal" to "هيفي ميتال",
    "Hip-hop" to "هيب هوب",
    "Jazz" to "جاز",
    "Pop" to "بوب",
    "Rock" to "روك",
    "Cover Glow (Dynamic)" to "توهج الغلاف (ديناميكي)",
    "AMOLED Mint" to "أموليد نعناعي",
    "Cyber Neon" to "نيون سايبري",
    "Crimson Pulse" to "نبض قرمزي",
    "Purple Synth" to "بنفسجي سينث",
    "Ocean Abyss" to "هاوية المحيط",
    "Sunset Ember" to "جمرة غروب",
    "Emerald Studio" to "استوديو زمردي",
    "Rose Velvet" to "مخمل وردي",
    "Arctic Frost" to "صقيع قطبي",
    "Warm Sand" to "رمل دافئ",
    "Theme gallery" to "معرض السمات",
    "Blurred artwork backdrop" to "خلفية غلاف ضبابية",
    "Shuffle" to "تشغيل عشوائي",
    "Repeat" to "التكرار",
    "Repeat off" to "التكرار معطل",
    "Repeat all" to "تكرار الكل",
    "Repeat one" to "تكرار مقطوعة",
    "Speed" to "السرعة",
    "Sleep timer" to "مؤقت النوم",
    "Queue" to "قائمة الانتظار",
    "End of track" to "نهاية المقطوعة",
    "Reset" to "إعادة الضبط",
    "Custom" to "مخصص",
    "Screen lock" to "قفل الشاشة",
    "Aspect ratio" to "نسبة العرض",
    "Fit" to "ملائمة",
    "Fill" to "ملء",
    "Stretch" to "امتداد",
    "Rotate" to "تدوير",
    "Player | Lyrics" to "المشغّل | الكلمات",
    "Unknown artist" to "فنان غير معروف",
    "Unknown album" to "ألبوم غير معروف",
    "Unknown folder" to "مجلد غير معروف",
    "Studio" to "استوديو",
    "Sleep" to "نوم",
    "Play next" to "تشغيل التالي",
    "Remove" to "إزالة",
    "Track info" to "معلومات المقطوعة",
    "More" to "المزيد",
    "Reorder" to "إعادة الترتيب",
    "Minimum audio duration" to "الحد الأدنى لمدة الصوت",
    "Off" to "إيقاف",
    "Exclude WhatsApp & system clutter" to "إخفاء واتساب وفوضى النظام",
    "Hide voice notes, ringtones, alarms, and notification sounds." to "يخفي الرسائل الصوتية ونغمات الرنين والمنبهات والإشعارات.",
    "Exclude Telegram audio" to "إخفاء صوت تيليجرام",
    "Hide Telegram voice messages and audio files." to "يخفي رسائل تيليجرام الصوتية وملفاتها.",
    "Hide WhatsApp Videos" to "إخفاء فيديوهات واتساب",
    "Folder manager" to "إدارة المجلدات",
    "Rescan Library" to "إعادة فحص المكتبة",
    "Library filters" to "فلاتر المكتبة",
    "Set Lyrics Folder" to "تعيين مجلد الكلمات",
    "Lyrics folder ready" to "مجلد الكلمات جاهز",
    "Synced LRC" to "LRC متزامن",
    "Embedded" to "مضمّنة",
    "Manual" to "يدوي",
    "No lyrics folder" to "لا يوجد مجلد كلمات",
    "Artist" to "الفنان",
    "Album" to "الألبوم",
    "Folder" to "المجلد",
    "Duration" to "المدة",
    "Back to artists" to "العودة إلى الفنانين",
    "Back to folders" to "العودة إلى المجلدات",
    "tracks" to "مقطوعات",
    "Close" to "إغلاق",
    "Delete playlist" to "حذف قائمة التشغيل",
    "Delete this playlist?" to "حذف قائمة التشغيل؟",
    "This removes the playlist from this device. Audio files stay where they are." to "تُحذف القائمة من هذا الجهاز. تبقى الملفات الصوتية في مكانها.",
    "Play all" to "تشغيل الكل",
    "Sort" to "ترتيب",
    "Title" to "العنوان",
    "Date added" to "تاريخ الإضافة",
    "Overridden by WhatsApp filter" to "متجاوز بواسطة فلتر واتساب",
    "WhatsApp filter override" to "تجاوز فلتر واتساب",
    "This folder is hidden by the global WhatsApp and system-clutter filter." to "هذا المجلد مخفي بواسطة الفلتر العام لواتساب وملفات النظام.",
    "Disable global filter" to "تعطيل الفلتر العام",
    "Appearance & Themes" to "المظهر والسمات",
    "Library & Filters" to "المكتبة والفلاتر",
    "Stats & Memories" to "الإحصاءات والذكريات",
    "Backup & Privacy" to "النسخ الاحتياطي والخصوصية",
    "Language & About" to "اللغة وحول التطبيق",
    "Playback" to "التشغيل",
    "Video" to "الفيديو",
    "Search settings" to "ابحث في الإعدادات",
    "Cover Glow" to "توهج الغلاف",
    "Use artwork colors dynamically" to "استخدم ألوان الغلاف ديناميكياً",
    "Choose a theme to preview" to "اختر سمة لمعاينتها",
    "Lyrics folder" to "مجلد الكلمات",
    "Load LRC for current track" to "تحميل ملف LRC للمقطوعة الحالية",
    "Lyrics are ready for the current track" to "الكلمات جاهزة للمقطوعة الحالية",
    "No track is playing" to "لا توجد مقطوعة قيد التشغيل",
    "Playback settings are ready for a future update." to "إعدادات التشغيل جاهزة لتحديث مستقبلي.",
    "Video settings are ready for a future update." to "إعدادات الفيديو جاهزة لتحديث مستقبلي.",
    "Stats and listening memories are coming soon." to "إحصاءات محلية وملخصات الاستماع.",
    "PiP, gestures & orientation" to "صورة داخل صورة والإيماءات واتجاه الشاشة",
    "On-device stats & story recaps" to "إحصاءات محلية وملخصات الاستماع",
    "Local backup and privacy controls are coming soon." to "النسخ الاحتياطي المحلي وعناصر الخصوصية قريباً.",
    "PulsePlay runs offline and reads media on this device." to "يعمل PulsePlay دون اتصال ويقرأ الوسائط على هذا الجهاز.",
    "About PulsePlay" to "حول PulsePlay",
    "Theme" to "السمة",
    "Visible tracks" to "المقطوعات الظاهرة",
    "Tracks stay on this device" to "تبقى المقطوعات على هذا الجهاز",
    "Back to settings" to "العودة إلى الإعدادات",
    "Lyrics folder status" to "حالة مجلد الكلمات",
    "Folder selected" to "تم اختيار المجلد",
    "Choose a folder for local lyrics files." to "اختر مجلداً لملفات الكلمات المحلية.",
    "No matching settings" to "لا توجد إعدادات مطابقة",
    "Open settings section" to "فتح قسم الإعدادات",
    "Theme settings" to "إعدادات السمات",
    "Library filters and folders" to "فلاتر المكتبة والمجلدات",
    "Language" to "اللغة",
    "Privacy" to "الخصوصية",
    "Audio player" to "مشغل الصوت",
    "Media library" to "مكتبة الوسائط",
    "Artwork" to "الغلاف",
    "Music" to "الموسيقى",
    "track" to "مقطوعة",
    "minute" to "دقيقة",
    "minutes" to "دقائق",
    "Favorites" to "المفضلة",
    "Recently Played" to "شُغلت مؤخراً",
    "Recently Added" to "أضيفت مؤخراً",
    "Most Played" to "الأكثر تشغيلاً",
    "Forgotten Gems" to "كنوز منسية",
    "Listening heatmap" to "خريطة الاستماع",
    "Listening memories" to "ذكريات الاستماع",
    "Open your listening story or preview the cards now." to "افتح قصة استماعك أو عاين البطاقات الآن.",
    "Open Memories" to "افتح الذكريات",
    "Keep listening to fill your heatmap." to "واصل الاستماع لملء خريطة نشاطك.",
    "Keep listening to see your top tracks." to "واصل الاستماع لعرض مقطوعاتك المفضلة.",
    "Keep listening to see your listening insights." to "واصل الاستماع لعرض إحصاءاتك.",
    "Top Songs" to "أفضل الأغاني",
    "Top Artists" to "أفضل الفنانون",
    "Top Albums" to "أفضل الألبومات",
    "Most skipped" to "الأكثر تخطياً",
    "Memories" to "الذكريات",
    "Monthly" to "شهري",
    "Annual" to "سنوي",
    "Memories locked" to "الذكريات مقفلة",
    "Keep listening to unlock this recap." to "استمع أكثر لفتح هذا الملخص.",
    "Demo Preview" to "معاينة تجريبية",
    "Total Minutes" to "إجمالي الدقائق",
    "Top Song" to "الأغنية الأولى",
    "Top Artist" to "الفنان الأول",
    "Top Album" to "الألبوم الأول",
    "Personality" to "الشخصية",
    "Late-Night Track" to "مقطوعة متأخرة",
    "Share / Save" to "مشاركة / حفظ",
    "Share" to "مشاركة",
    "Save" to "حفظ",
    "Auto-fetch synced lyrics" to "جلب الكلمات المتزامنة تلقائياً",
    "Sends title, artist, album and duration to LRCLIB only with consent." to "يرسل العنوان والفنان والألبوم والمدة إلى LRCLIB بموافقتك فقط.",
    "Strict Offline Mode" to "الوضع غير المتصل الصارم",
    "Guarantees zero network requests." to "يضمن عدم إجراء أي طلبات شبكية.",
    "Lyrics via LRCLIB (community database)" to "كلمات عبر LRCLIB (قاعدة بيانات مجتمعية)",
    "Fetch missing lyrics for library" to "جلب الكلمات الناقصة للمكتبة",
    "Fetching missing lyrics" to "جارٍ جلب الكلمات الناقصة",
    "Tap to cancel" to "اضغط للإلغاء",
    "Disabled by Strict Offline Mode" to "معطّل بسبب وضع عدم الاتصال الصارم",
    "Enable Auto-fetch synced lyrics to continue." to "فعّل جلب الكلمات المتزامنة للمتابعة.",
    "Fetch missing synced lyrics one track at a time." to "اجلب الكلمات المتزامنة الناقصة مقطوعةً تلو الأخرى.",
    "Paste lyrics" to "الصق الكلمات",
    "Pick .lrc" to "اختر ‎.lrc",
    "Edit search query" to "تعديل استعلام البحث",
    "Fetching" to "جارٍ الجلب",
    "Instrumental" to "موسيقى آلية",
    "timing may differ" to "قد يختلف التوقيت",
    "Open listening dashboard and story recap." to "افتح لوحة الاستماع وملخص الذكريات.",
)

@Composable
fun tx(value: String): String =
    if (LocalArabic.current) arabicCopy[value] ?: value else value

fun ltrIsolate(value: String): String = "\u2066$value\u2069"

fun arabicSongCount(count: Int): String {
    val n = abs(count)
    return when {
        n == 1 -> "1 أغنية"
        n == 2 -> "2 أغنيتان"
        n in 3..10 -> "$n مقطوعات"
        else -> "$n أغنية"
    }
}

fun englishSongCount(count: Int): String =
    if (count == 1) "1 song" else "$count songs"

fun playlistSummaryLabel(count: Int, durationMs: Long, arabic: Boolean): String {
    val tracks = abs(count)
    val minutes = ((durationMs.coerceAtLeast(0L) + 30_000L) / 60_000L).toInt()
    if (!arabic) {
        val trackLabel = if (tracks == 1) "track" else "tracks"
        val minuteLabel = if (minutes == 1) "min" else "min"
        return "$tracks $trackLabel · ${ltrIsolate("$minutes $minuteLabel")}"
    }
    val trackLabel = when {
        tracks == 0 -> "مقطوعات"
        tracks == 1 -> "مقطوعة"
        tracks == 2 -> "مقطوعتان"
        tracks in 3..10 -> "مقطوعات"
        else -> "مقطوعة"
    }
    val minuteLabel = when {
        minutes == 0 -> "دقائق"
        minutes == 1 -> "دقيقة"
        minutes == 2 -> "دقيقتان"
        minutes in 3..10 -> "دقائق"
        else -> "دقيقة"
    }
    return "${ltrIsolate("$tracks")} $trackLabel · ${ltrIsolate("$minutes")} $minuteLabel"
}

@Composable
fun songCountLabel(count: Int): String =
    if (LocalArabic.current) arabicSongCount(count) else englishSongCount(count)

@Composable
fun trackCountLabel(count: Int): String {
    val n = abs(count)
    if (!LocalArabic.current) return "$count ${if (count == 1) "track" else "tracks"}"
    val noun = when {
        n == 1 -> "مقطوعة"
        n == 2 -> "مقطوعتان"
        n in 3..10 -> "مقطوعات"
        else -> "مقطوعة"
    }
    return "${ltrIsolate("$count")} $noun"
}

@Composable
fun collectionCountLabel(kind: String, count: Int): String {
    if (!LocalArabic.current) {
        val noun = when (kind) {
            "Albums" -> if (count == 1) "album" else "albums"
            "Artists" -> if (count == 1) "artist" else "artists"
            "Folders" -> if (count == 1) "folder" else "folders"
            "Videos" -> if (count == 1) "video" else "videos"
            "Playlists" -> if (count == 1) "playlist" else "playlists"
            else -> if (count == 1) "song" else "songs"
        }
        return "$count $noun"
    }
    val n = abs(count)
    return when (kind) {
        "Albums" -> when {
            n == 1 -> "1 ألبوم"
            n == 2 -> "2 ألبومان"
            n in 3..10 -> "$n ألبومات"
            else -> "$n ألبوم"
        }
        "Artists" -> when {
            n == 1 -> "1 فنان"
            n == 2 -> "2 فنانان"
            n in 3..10 -> "$n فنانين"
            else -> "$n فنان"
        }
        "Folders" -> when {
            n == 1 -> "1 مجلد"
            n == 2 -> "2 مجلدان"
            n in 3..10 -> "$n مجلدات"
            else -> "$n مجلد"
        }
        "Videos" -> when {
            n == 1 -> "1 فيديو"
            n == 2 -> "2 فيديوهان"
            n in 3..10 -> "$n فيديوهات"
            else -> "$n فيديو"
        }
        "Playlists" -> when {
            n == 1 -> "1 قائمة"
            n == 2 -> "2 قائمتان"
            n in 3..10 -> "$n قوائم"
            else -> "$n قائمة"
        }
        else -> arabicSongCount(count)
    }
}

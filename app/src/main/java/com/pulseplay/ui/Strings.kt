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
    "DAWI only reads media stored on this device." to "يعرض DAWI الوسائط المخزنة على هذا الجهاز فقط.",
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
    "SYNCED" to "متزامن",
    "LYRICS" to "كلمات",
    "Edit lyrics" to "تحرير الكلمات",
    "Edit" to "تحرير",
    "Tap to sync" to "اضغط للمزامنة",
    "Tap-to-Sync Studio" to "استوديو المزامنة باللمس",
    "Stamp current line" to "زامن السطر الحالي",
    "All lines synced" to "تمت مزامنة جميع الأسطر",
    "Undo" to "تراجع",
    "Save LRC" to "حفظ LRC",
    "Share quote" to "مشاركة الاقتباس",
    "Reset lyrics" to "إعادة ضبط الكلمات",
    "Delete the local lyric edit and reload available lyrics?" to "حذف تعديل الكلمات المحلي وإعادة تحميل الكلمات المتاحة؟",
    "Save" to "حفظ",
    "All" to "الكل",
    "Music" to "موسيقى",
    "Quran" to "القرآن",
    "Podcasts" to "بودكاست",
    "Seek back 15 seconds" to "رجوع 15 ثانية",
    "Seek forward 30 seconds" to "تقديم 30 ثانية",
    "A-B Loop" to "تكرار A-B",
    "A-B ON" to "تكرار A-B مفعل",
    "A" to "أ",
    "B" to "ب",
    "DAWI Beam" to "DAWI Beam",
    "DAWI Beam QR code" to "رمز DAWI Beam",
    "Scan this code on the receiving device." to "امسح هذا الرمز على الجهاز المستقبِل.",
    "Fallback code" to "رمز التحقق",
    "Receive Playlist (QR)" to "استقبال قائمة تشغيل (QR)",
    "Scan DAWI Beam QR" to "امسح رمز DAWI Beam",
    "Scan a sender QR or enter its address and six-digit code." to "امسح رمز المرسل أو أدخل عنوانه والرمز المكوّن من ستة أرقام.",
    "Beam address" to "عنوان Beam",
    "IP address or IP:Port" to "عنوان IP أو IP:Port",
    "Enter address manually" to "أدخل العنوان يدوياً",
    "Enter a valid Beam IP:Port or address." to "أدخل عنوان Beam أو IP:Port صالحاً.",
    "Receiving…" to "جارٍ الاستقبال…",
    "Receive" to "استقبال",
    "Scan QR" to "مسح QR",
    "Actions" to "إجراءات",
    "QR Code" to "رمز QR",
    "6-digit code" to "رمز من 6 أرقام",
    "Join with 6-digit code" to "الانضمام برمز من 6 أرقام",
    "Connect both devices to the same Wi-Fi or hotspot." to "وصّل الجهازين بنفس شبكة Wi-Fi أو نقطة الاتصال.",
    "Share playlist by QR" to "مشاركة القائمة عبر QR",
    "Camera permission is needed to scan a DAWI Beam QR." to "يلزم إذن الكاميرا لمسح رمز DAWI Beam.",
    "Add tracks before sharing this playlist." to "أضف مقطوعات قبل مشاركة هذه القائمة.",
    "Could not start DAWI Beam." to "تعذّر بدء DAWI Beam.",
    "Could not receive this playlist." to "تعذّر استقبال قائمة التشغيل.",
    "Not connected to the same Wi-Fi or hotspot. Connect both devices to the same local network and try again." to "الجهازان ليسا على نفس شبكة Wi-Fi أو نقطة الاتصال. وصّلهما بنفس الشبكة المحلية وأعد المحاولة.",
    "The 6-digit code was rejected. Check the code and try again." to "تم رفض الرمز المكوّن من 6 أرقام. تحقّق من الرمز وأعد المحاولة.",
    "Looking for nearby devices…" to "جارٍ البحث عن أجهزة قريبة…",
    "No nearby senders found yet." to "لم يُعثر على مرسِلين قريبين بعد.",
    "Open Share playlist by QR on the other device." to "افتح مشاركة القائمة عبر QR على الجهاز الآخر.",
    "Device name" to "اسم الجهاز",
    "Enter the 6-digit code shown on the sender." to "أدخل الرمز المكوّن من 6 أرقام الظاهر على الجهاز المرسل.",
    "Continue" to "متابعة",
    "Back" to "رجوع",
    "Checking…" to "جارٍ التحقّق…",
    "Already on device" to "موجود على الجهاز",
    "To transfer" to "سيتم نقله",
    "On device" to "موجود",
    "Will transfer" to "للنقل",
    "Transfer" to "نقل",
    "Import" to "استيراد",
    "Transferring…" to "جارٍ النقل…",
    "Track" to "المقطوعة",
    "Cancelling…" to "جارٍ الإلغاء…",
    "Transfer cancelled." to "تم إلغاء النقل.",
    "Transfer cancelled. Completed tracks were kept." to "تم إلغاء النقل. تم الاحتفاظ بالمقطوعات المكتملة.",
    "No tracks need to be downloaded." to "لا توجد مقطوعات بحاجة للتحميل.",
    "Matched" to "مطابق",
    "Missing" to "للتحميل",
    "Organize Quran audio?" to "تنظيم المقاطع القرآنية؟",
    "Choose local tracks to add to قرآنيات." to "اختر المقاطع المحلية لإضافتها إلى قرآنيات.",
    "Create قرآنيات" to "إنشاء قرآنيات",
    "Not now" to "ليس الآن",
    "Show player" to "عرض المشغّل",
    "Choose a local track" to "اختر مقطوعة محلية",
    "DAWI · Offline" to "DAWI · دون اتصال",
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
    "High volume may damage hearing; use carefully." to "قد يضر الصوت المرتفع بالسمع؛ استخدمه بحذر.",
    "Quran / Clarity" to "القرآن / وضوح",
    "Podcast" to "بودكاست",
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
    "Share" to "مشاركة",
    "Hide" to "إخفاء",
    "Hidden files" to "الملفات المخفية",
    "No hidden files." to "لا توجد ملفات مخفية.",
    "Restore" to "استعادة",
    "Delete selected audio?" to "حذف الملفات الصوتية المحددة؟",
    "DAWI will ask Android to move these files to Recently deleted." to "سيطلب DAWI من Android نقل هذه الملفات إلى المحذوفة مؤخراً.",
    "Recently deleted" to "المحذوفة مؤخراً",
    "DAWI could not move the selected files to Recently deleted." to "تعذّر على DAWI نقل الملفات المحددة إلى المحذوفة مؤخراً.",
    "No app can share these audio tracks." to "لا يوجد تطبيق لمشاركة هذه المقطوعات الصوتية.",
    "Share audio" to "مشاركة الصوت",
    "Remove" to "إزالة",
    "Track info" to "معلومات المقطوعة",
    "More" to "المزيد",
    "Edit tags & cover" to "تعديل الوسوم والغلاف",
    "Title" to "العنوان",
    "Artist" to "الفنان",
    "Album" to "الألبوم",
    "Choose cover" to "اختر غلافاً",
    "Cover selected" to "تم اختيار الغلاف",
    "Use for album" to "استخدمه للألبوم",
    "Restore original" to "استعادة الأصل",
    "Apply" to "تطبيق",
    "Pitch" to "طبقة الصوت",
    "Link Pitch to Speed" to "اربط الطبقة بالسرعة",
    "Make as ringtone" to "تعيين كنغمة",
    "Choose where Android should use this audio." to "اختر استخدام هذا الصوت في Android.",
    "Ringtone" to "نغمة رنين",
    "Notification" to "إشعار",
    "Alarm" to "منبّه",
    "Choose when playback should stop." to "اختر وقت إيقاف التشغيل.",
    "Turn off" to "إيقاف",
    "Power saving mode" to "وضع توفير الطاقة",
    "Go to Artist" to "الانتقال إلى الفنان",
    "Go to Album" to "الانتقال إلى الألبوم",
    "Recently deleted" to "المحذوفة مؤخراً",
    "Open Android's media trash and restore guidance." to "افتح سلة وسائط Android وإرشادات الاستعادة.",
    "Notifications" to "الإشعارات",
    "Gentle inactivity reminders" to "تذكيرات لطيفة عند عدم النشاط",
    "A quiet reminder to return to your music, addressed by your saved name." to "تذكير هادئ للعودة إلى موسيقاك باستخدام الاسم المحفوظ.",
    "Every 3 days" to "كل ثلاثة أيام",
    "Weekly" to "أسبوعياً",
    "Selected" to "محدد",
    "Tap to set" to "اضغط للتحديد",
    "Deleted audio is managed by Android. Check the Trash or Recently deleted folder in your Files or Gallery app; DAWI does not retain deleted copies." to "يدير Android الملفات الصوتية المحذوفة. تحقق من سلة المهملات أو مجلد المحذوفة مؤخراً في تطبيق الملفات أو المعرض؛ لا يحتفظ DAWI بنسخ محذوفة.",
    "Open media browser" to "فتح متصفح الوسائط",
    "No media browser is available." to "لا يتوفر متصفح للوسائط.",
    "Android could not open the media browser." to "تعذّر على Android فتح متصفح الوسائط.",
    "DAWI could not set the selected ringtone." to "تعذّر على DAWI تعيين نغمة الصوت المحددة.",
    "Open system settings to allow DAWI to change audio settings." to "افتح إعدادات النظام للسماح لـ DAWI بتغيير إعدادات الصوت.",
    "Your music is here when you need it" to "موسيقاك بانتظارك متى أردت",
    "Speed & Pitch" to "السرعة وطبقة الصوت",
    "Could not save track tags or cover" to "تعذّر حفظ وسوم المقطوعة أو غلافها",
    "Could not restore the original tags" to "تعذّرت استعادة الوسوم الأصلية",
    "Could not reclassify this track" to "تعذّر تغيير تصنيف هذه المقطوعة",
    "Could not update reminders" to "تعذّر تحديث التذكيرات",
    "Allow notifications in Android settings to receive inactivity reminders." to "اسمح بالإشعارات من إعدادات Android لتلقي تذكيرات عدم النشاط.",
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
    "Profile" to "الملف الشخصي",
    "Theme mode" to "وضع السمة",
    "Follow System" to "اتباع النظام",
    "Follow System uses your device's light or dark appearance." to "يتبع وضع السمة الفاتح أو الداكن في جهازك.",
    "Display name" to "الاسم المعروض",
    "Gender" to "النوع",
    "Male" to "ذكر",
    "Female" to "أنثى",
    "Profile avatar" to "الصورة الشخصية",
    "Choose avatar" to "اختر صورة شخصية",
    "Change avatar" to "تغيير الصورة الشخصية",
    "Personal details stay on this device" to "تبقى بياناتك الشخصية على هذا الجهاز",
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
    "DAWI runs offline and reads media on this device." to "يعمل DAWI دون اتصال ويقرأ الوسائط على هذا الجهاز.",
    "About DAWI" to "حول DAWI",
    "Detect Song" to "اكتشاف أغنية",
    "Detect Song unavailable" to "ميزة اكتشاف الأغاني غير متاحة",
    "Google music search is not supported on this device." to "بحث Google عن الموسيقى غير مدعوم على هذا الجهاز.",
    "OK" to "حسناً",
    "Obsidian Gold" to "ذهب السبج",
    "Monochrome Silver" to "فضة أحادية اللون",
    "Forest Mint Sand" to "نعناع الغابة والرمل",
    "Plum Orchid" to "أوركيد برقوقي",
    "Espresso Copper" to "نحاس الإسبريسو",
    "Midnight Ice" to "جليد منتصف الليل",
    "Acid Obsidian" to "سبج حمضي",
    "Charcoal Coral" to "مرجاني فحمي",
    "Cyber Aqua" to "مائي سايبري",
    "Cyber Gold" to "ذهب سايبري",
    "DAWI Midnight" to "داوي منتصف الليل",
    "Synth Magenta" to "أرجواني سينث",
    "Electric Lime" to "ليموني كهربائي",
    "Royal Electric" to "أزرق ملكي كهربائي",
    "Vibrant Crimson" to "قرمزي نابض",
    "Blaze Orange" to "برتقالي متوهج",
    "Royal Purple" to "بنفسجي ملكي",
    "Deep Teal Amber" to "كهرماني وأزرق مخضر",
    "Pure Editorial Light" to "تحريري فاتح",
    "Warm Cream Rust" to "كريمي دافئ وصدئ",
    "Snow Cobalt" to "كوبالت ثلجي",
    "Linen Burgundy" to "كتان وعنابي",
    "Alabaster Forest" to "مرمر وغابة",
    "Blush Plum" to "برقوقي وردي",
    "Wine Rose" to "وردي نبيذي",
    "Navy Amber" to "كحلي وكهرماني",
    "Moss Cream" to "طحلب وكريمي",
    "Steel Coral" to "فولاذ ومرجاني",
    "Slate Sky" to "سماء أردوازية",
    "Pure AMOLED" to "أموليد خالص",
    "Dark" to "داكن",
    "Neon" to "نيون",
    "Bold" to "جريء",
    "Light" to "فاتح",
    "Classic" to "كلاسيكي",
    "App Icon" to "أيقونة التطبيق",
    "Sync icon with theme" to "مزامنة الأيقونة مع السمة",
    "Custom backdrop" to "خلفية مخصصة",
    "Custom Backdrop" to "خلفية مخصصة",
    "Themes" to "السمات",
    "Choose backdrop photo" to "اختر صورة للخلفية",
    "Change backdrop photo" to "تغيير صورة الخلفية",
    "Use a personal image behind the app" to "استخدم صورة شخصية خلف التطبيق",
    "Clear backdrop" to "مسح الخلفية",
    "Backdrop Blur" to "تمويه الخلفية",
    "Backdrop Dim" to "تعتيم الخلفية",
    "Change app icon?" to "تغيير أيقونة التطبيق؟",
    "The launcher icon may take a few seconds to refresh. Some launchers may briefly close the app." to "قد يستغرق تحديث أيقونة المشغّل بضع ثوانٍ، وقد تغلق بعض المشغّلات التطبيق مؤقتاً.",
    "Change" to "تغيير",
    "Welcome to DAWI" to "مرحباً بك في DAWI",
    "Make your listening space yours." to "اجعل مساحة الاستماع خاصة بك.",
    "What should we call you?" to "بماذا نناديك؟",
    "Your first name (optional)" to "اسمك الأول (اختياري)",
    "Pick a favorite theme" to "اختر سمتك المفضلة",
    "Continue" to "متابعة",
    "Skip" to "تخطي",
    "Engineering Student · Python Developer | AI & Intelligent Systems" to "طالب هندسة · مطور Python | الذكاء الاصطناعي والأنظمة الذكية",
    "Built for privacy, Arabic RTL parity, and zero ads." to "صُمم للخصوصية ودعم العربية دون إعلانات.",
    "Version" to "الإصدار",
    "What's new" to "ما الجديد",
    "Privacy at a glance" to "الخصوصية باختصار",
    "DAWI uses no accounts, ads, analytics, or third-party tracking." to "لا يستخدم DAWI حسابات أو إعلانات أو تحليلات أو تتبعاً من جهات خارجية.",
    "Your library, playback history, and custom backdrop stay on this device." to "تبقى مكتبتك وسجل التشغيل والخلفية المخصصة على هذا الجهاز.",
    "Lyrics lookup is optional and sends track metadata only after consent." to "البحث عن الكلمات اختياري ولا يرسل بيانات المقطوعة إلا بعد موافقتك.",
    "Strict Offline Mode disables network requests." to "يعطّل الوضع غير المتصل الصارم طلبات الشبكة.",
    "Could not save this backdrop." to "تعذر حفظ صورة الخلفية.",
    "DAWI could not access the selected image." to "تعذر على DAWI الوصول إلى الصورة المحددة.",
    "Could not clear the custom backdrop." to "تعذر مسح الخلفية المخصصة.",
    "Could not change the app icon. Please try again." to "تعذر تغيير أيقونة التطبيق. حاول مرة أخرى.",
    "DAWI · local playback, themes, and listening memories." to "DAWI · تشغيل محلي وسمات وذكريات استماع.",
    "LRCLIB attribution" to "مصدر LRCLIB",
    "No browser is available to open this link." to "لا يوجد متصفح لفتح هذا الرابط.",
    "Optional Support" to "دعم اختياري",
    "Buy Me a Coffee" to "اشترِ لي قهوة",
    "Support DAWI if you find it useful. Completely optional." to "ساند DAWI إذا وجدته مفيداً. الدعم اختياري تماماً.",
    "Support / Donate" to "الدعم / التبرع",
    "Test / mock mode — not a verified payment" to "وضع اختبار / محاكاة — ليس دفعاً مؤكداً",
    "Returning from the coffee page advances a local chess rank only." to "العودة من صفحة القهوة ترفع رتبتك المحلية في الشطرنج فقط.",
    "Chess rank" to "رتبة الشطرنج",
    "View rank" to "عرض الرتبة",
    "Pawn" to "بيدق",
    "Knight" to "حصان",
    "Bishop" to "فيل",
    "Rook" to "قلعة",
    "Queen" to "وزير",
    "King" to "ملك",
    "Rank advanced!" to "ارتفعت رتبتك!",
    "Your chess rank" to "رتبتك في الشطرنج",
    "Thank you for supporting DAWI and its developers." to "شكراً لدعم DAWI ومطوريه.",
    "Drag the chess piece to rotate it." to "اسحب قطعة الشطرنج لتدويرها.",
    "Continue" to "متابعة",
    "Collapse message" to "طي الرسالة",
    "Expand message" to "توسيع الرسالة",
    "Dismiss message" to "إخفاء الرسالة",
    "Open player" to "افتح المشغل",
    "Play your music" to "شغّل موسيقاك",
    "Allow media access" to "السماح بالوصول إلى الوسائط",
    "Pick up where you left off" to "تابع من حيث توقفت",
    "Your music, one tap away" to "موسيقاك بلمسة واحدة",
    "Could not find that playlist." to "تعذر العثور على قائمة التشغيل.",
    "Could not find that track." to "تعذر العثور على المقطوعة.",
    "Could not find that Surah." to "تعذر العثور على هذه السورة.",
    "Could not save this profile photo." to "تعذر حفظ الصورة الشخصية.",
    "Copy Link" to "نسخ الرابط",
    "Support link copied" to "تم نسخ رابط الدعم",
    "Could not copy support link" to "تعذر نسخ رابط الدعم",
    "Lyrics attribution" to "مصدر الكلمات",
    "Lyrics provided by LRCLIB" to "الكلمات مقدمة من LRCLIB",
    "Ready to listen?" to "جاهز تسمع إيه؟",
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
    tx(value, LocalArabic.current)

fun tx(value: String, arabic: Boolean): String =
    if (arabic) arabicCopy[value] ?: value else value

fun greetingSubtitle(firstName: String, arabic: Boolean): String {
    val calendar = java.util.Calendar.getInstance()
    val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
    val dayOfYear = calendar.get(java.util.Calendar.DAY_OF_YEAR)
    val greetings = when {
        hour in 4..11 && arabic -> listOf("صباح الخير", "صباح النور")
        hour in 12..16 && arabic -> listOf("مساء الخير", "نهارك سعيد")
        hour in 17..23 && arabic -> listOf("مساء الخير", "مساء النور")
        arabic -> listOf("ليلة هادئة", "سهرة طيبة")
        hour in 4..11 -> listOf("Good morning", "A fresh morning")
        hour in 12..16 -> listOf("Good afternoon", "A bright afternoon")
        hour in 17..23 -> listOf("Good evening", "A lovely evening")
        else -> listOf("Up late", "Quiet night")
    }
    val greeting = greetings[(dayOfYear + hour) % greetings.size]
    val prompts = if (arabic) {
        listOf("جاهز تسمع إيه؟", "نسمع إيه النهارده؟", "يلا نختار حاجة حلوة.")
    } else {
        listOf("Ready to listen?", "What are we listening to?", "Let's press play.")
    }
    val prompt = prompts[dayOfYear % prompts.size]
    val name = firstName.trim().takeIf(String::isNotEmpty)
    val addressedGreeting = when {
        arabic && name != null -> "$greeting يا $name"
        !arabic && name != null -> "$greeting, $name"
        else -> greeting
    }
    return "$addressedGreeting · $prompt"
}

fun listeningSummaryLabel(listenedMs: Long, playCount: Int, arabic: Boolean): String {
    val minutes = (listenedMs.coerceAtLeast(0L) / 60_000L).toInt()
    val plays = playCount.coerceAtLeast(0)
    if (!arabic) return "$minutes min · $plays plays"
    val minuteLabel = when (minutes) {
        0 -> "دقائق"
        1 -> "دقيقة"
        2 -> "دقيقتان"
        in 3..10 -> "دقائق"
        else -> "دقيقة"
    }
    val playLabel = when (plays) {
        0 -> "مرات تشغيل"
        1 -> "مرة تشغيل"
        2 -> "مرتا تشغيل"
        in 3..10 -> "مرات تشغيل"
        else -> "مرة تشغيل"
    }
    return "${ltrIsolate("$minutes")} $minuteLabel · ${ltrIsolate("$plays")} $playLabel"
}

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

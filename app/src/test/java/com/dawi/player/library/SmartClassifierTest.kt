package com.dawi.player.library

import org.junit.Assert.assertEquals
import org.junit.Test

class SmartClassifierTest {
    @Test
    fun validOverridesTakePrecedenceAndInvalidOverridesAreIgnored() {
        assertEquals(
            SmartCategory.MUSIC,
            SmartClassifier.classify("Quran recitation", "", "", 3_600_000, "music"),
        )
        assertEquals(
            SmartCategory.QURAN,
            SmartClassifier.classify("Regular song", "", "", 1_000, " Quran "),
        )
        assertEquals(
            SmartCategory.PODCAST,
            SmartClassifier.classify("Regular song", "", "", 1_000, "PODCAST"),
        )
        assertEquals(
            SmartCategory.PODCAST,
            SmartClassifier.classify("Interview", "", "", 1_000, "audiobook"),
        )
    }

    @Test
    fun recognizesEnglishAndArabicSurahNamesWithCommonNormalization() {
        assertEquals(
            SmartCategory.QURAN,
            SmartClassifier.classify("Surah Al-Baqarah", "Unknown", "", 4_000, null),
        )
        assertEquals(
            SmartCategory.QURAN,
            SmartClassifier.classify("سُورَةُ الْفَاتِحَة", "", "", 4_000),
        )
        assertEquals(
            SmartCategory.QURAN,
            SmartClassifier.classify("ٱلْفَاتِحَة", "", "", 4_000),
        )
    }

    @Test
    fun recognizesRecitersAndQuranKeywordsInEnglishAndArabic() {
        assertEquals(
            SmartCategory.QURAN,
            SmartClassifier.classify("Beautiful recitation", "Mishary Rashid Alafasy", "", 5_000),
        )
        assertEquals(
            SmartCategory.QURAN,
            SmartClassifier.classify("تلاوة القرآن الكريم", "", "", 5_000),
        )
        assertEquals(
            SmartCategory.QURAN,
            SmartClassifier.classify("أذان الفجر", "", "", 5_000),
        )
    }

    @Test
    fun longNonQuranAudioIsPodcastButOrdinaryShortTrackIsMusic() {
        assertEquals(
            SmartCategory.PODCAST,
            SmartClassifier.classify("A long recording", "Unknown", "", 15 * 60 * 1_000L),
        )
        assertEquals(
            SmartCategory.MUSIC,
            SmartClassifier.classify("A song", "Unknown", "", 4 * 60 * 1_000L),
        )
        assertEquals(
            SmartCategory.PODCAST,
            SmartClassifier.classify("Episode 12", "Unknown", "", 60_000),
        )
    }

    @Test
    fun quranClassificationPrecedesPodcastDurationAndKeywords() {
        assertEquals(
            SmartCategory.QURAN,
            SmartClassifier.classify("Surah Al-Mulk podcast episode", "", "", 90 * 60 * 1_000L),
        )
        assertEquals(
            SmartCategory.QURAN,
            SmartClassifier.classify("Holy Quran", "", "", 90 * 60 * 1_000L),
        )
    }
}

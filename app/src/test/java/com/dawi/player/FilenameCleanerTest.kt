package com.dawi.player

import com.dawi.player.playback.FilenameCleaner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FilenameCleanerTest {
    @Test fun karimExample() {
        val result = FilenameCleaner.clean("@karimosama_ - Msh Batghyar |Official")
        assertEquals("Msh Batghyar", result.title)
        assertEquals("karimosama_", result.artist)
    }
    @Test fun afrotoExample() {
        val result = FilenameCleaner.clean("AFROTO - FAR2 KHEBRA | (عفروتو)")
        assertEquals("FAR2 KHEBRA", result.title)
        assertEquals("AFROTO", result.artist)
        assertEquals("عفروتو", result.alternateTitle)
    }
    @Test fun arabicNormalization() {
        assertEquals("أمنه".replace(Regex("[أإآ]"), "ا").replace("ة", "ه"), FilenameCleaner.normalizeArabic("أَمَنَة"))
    }
    @Test fun slowedTolerance() {
        val result = FilenameCleaner.clean("Slowed - Song")
        assertTrue(result.durationTolerant)
    }
    @Test fun scoreAcceptsStrongMatch() {
        assertTrue(FilenameCleaner.score("Msh Batghyar", "AFROTO", "Msh Batghyar", "AFROTO", 180, 180, false, true) >= 0.72)
    }
}

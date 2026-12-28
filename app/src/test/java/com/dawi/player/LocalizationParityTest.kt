package com.dawi.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

class LocalizationParityTest {
    private val locales = listOf(
        "values", "values-ar", "values-es", "values-fr", "values-de",
        "values-pt-rBR", "values-tr", "values-ru", "values-zh-rCN",
        "values-ja", "values-ko", "values-hi",
    )
    private val nonLatinLocales = listOf("values-ar", "values-ru", "values-zh-rCN", "values-ja", "values-ko", "values-hi")
    private val latinLocales = listOf("values-es", "values-fr", "values-de", "values-pt-rBR", "values-tr")
    private val placeholderRegex = Regex("%(?:\\d+\\$)?[sd]")

    @Test
    fun englishResourceHasAtLeast120Keys() {
        val english = readStrings(File(root, "app/src/main/res/values/strings.xml"))
        assertTrue("Expected >= 120 EN keys, found ${english.size}", english.size >= 120)
    }

    @Test
    fun everyLocaleHasExactKeyParityWithEnglish() {
        val english = readStrings(File(root, "app/src/main/res/values/strings.xml"))
        locales.drop(1).forEach { dir ->
            val localized = readStrings(File(root, "app/src/main/res/$dir/strings.xml"))
            assertEquals("Missing keys in $dir", english.keys - localized.keys, emptySet<String>())
            assertEquals("Extra keys in $dir", localized.keys - english.keys, emptySet<String>())
        }
    }

    @Test
    fun formatPlaceholdersMatchEnglishInEveryLocale() {
        val english = readStrings(File(root, "app/src/main/res/values/strings.xml"))
        locales.drop(1).forEach { dir ->
            val localized = readStrings(File(root, "app/src/main/res/$dir/strings.xml"))
            english.forEach { (key, value) ->
                val expected = placeholderRegex.findAll(value).map { it.value }.sorted().toList()
                val actual = placeholderRegex.findAll(localized.getValue(key)).map { it.value }.sorted().toList()
                assertEquals("Placeholder mismatch for $key in $dir", expected, actual)
            }
        }
    }

    @Test
    fun nonLatinLocalesContainGenuineTranslations() {
        val english = readStrings(File(root, "app/src/main/res/values/strings.xml"))
        val translatable = english.filter { (_, value) ->
            Regex("[A-Za-z]{3,}").containsMatchIn(value) && value.trim() != "DAWI"
        }
        assertTrue("Expected a meaningful translatable corpus", translatable.size >= 60)
        nonLatinLocales.forEach { dir ->
            val localized = readStrings(File(root, "app/src/main/res/$dir/strings.xml"))
            val genuine = translatable.count { (key, _) ->
                localized.getValue(key).any { it.code > 127 }
            }
            val ratio = genuine.toDouble() / translatable.size
            assertTrue("$dir only translates ${(ratio * 100).toInt()}% of core strings; expected >= 70%", ratio >= 0.70)
        }
    }

    @Test
    fun latinLocalesAreNotEnglishCopies() {
        val english = readStrings(File(root, "app/src/main/res/values/strings.xml"))
        val translatable = english.filter { (_, value) ->
            Regex("[A-Za-z]{3,}").containsMatchIn(value) && value.trim() != "DAWI"
        }
        latinLocales.forEach { dir ->
            val localized = readStrings(File(root, "app/src/main/res/$dir/strings.xml"))
            val different = translatable.count { (key, value) -> localized.getValue(key) != value }
            val ratio = different.toDouble() / translatable.size
            assertTrue("$dir copies ${(100 - ratio * 100).toInt()}% of EN strings; expected >= 60% translated", ratio >= 0.60)
        }
    }

    private fun readStrings(file: File): Map<String, String> {
        assertTrue("Missing resource file: ${file.path}", file.isFile)
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = document.getElementsByTagName("string")
        val result = linkedMapOf<String, String>()
        for (i in 0 until nodes.length) {
            val element = nodes.item(i) as Element
            result[element.getAttribute("name")] = element.textContent
        }
        return result
    }

    private val root: File by lazy {
        var dir = File(System.getProperty("user.dir"))
        repeat(4) {
            if (File(dir, "app/src/main").isDirectory) return@lazy dir
            dir = dir.parentFile ?: return@repeat
        }
        File(System.getProperty("user.dir"))
    }
}

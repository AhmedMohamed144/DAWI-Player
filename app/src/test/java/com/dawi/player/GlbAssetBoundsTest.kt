package com.dawi.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class GlbAssetBoundsTest {
    @Test
    fun normalizedAccessorBoundsAreDecodedFloats() {
        val models = File(root, "app/src/main/assets/models")
        val files = models.listFiles { f -> f.extension == "glb" }.orEmpty()
        assertEquals("Expected 12 chess GLB assets.", 12, files.size)
        files.forEach { file ->
            val bytes = file.readBytes()
            val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
            assertEquals("GLB magic for ${file.name}", 0x46546C67, buffer.getInt(0))
            assertEquals("GLB total length for ${file.name}", bytes.size, buffer.getInt(8))
            val jsonLength = buffer.getInt(12)
            assertEquals("JSON chunk type for ${file.name}", 0x4E4F534A, buffer.getInt(16))
            val json = String(bytes, 20, jsonLength, Charsets.UTF_8)
            val normalizedShort = Regex("\\{[^{}]*\"componentType\"\\s*:\\s*5122[^{}]*\"normalized\"\\s*:\\s*true[^{}]*\\}|\\{[^{}]*\"normalized\"\\s*:\\s*true[^{}]*\"componentType\"\\s*:\\s*5122[^{}]*\\}")
            var checked = 0
            normalizedShort.findAll(json).forEach { match ->
                val block = match.value
                val bounds = Regex("\"(min|max)\"\\s*:\\s*\\[([^\\]]*)\\]").findAll(block)
                bounds.forEach { bound ->
                    checked++
                    bound.groupValues[2].split(",").forEach { raw ->
                        val value = raw.trim().toDouble()
                        assertTrue(
                            "${file.name} accessor ${bound.groupValues[1]} value $value is a raw int16, not a decoded normalized float.",
                            value >= -1.0001 && value <= 1.0001,
                        )
                    }
                }
            }
            assertTrue("No normalized POSITION accessor with bounds found in ${file.name}", checked >= 2)
        }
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
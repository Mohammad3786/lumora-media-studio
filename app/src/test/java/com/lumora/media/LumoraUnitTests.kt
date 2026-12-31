package com.lumora.media

import com.lumora.media.data.model.EqualizerPresets
import com.lumora.media.data.model.FileCategory
import com.lumora.media.files.FileUtils
import com.lumora.media.files.TextCodeHighlighter
import com.lumora.media.media.SubtitleUtils
import com.lumora.media.util.FormatUtils
import com.lumora.media.util.VaultCrypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LumoraUnitTests {

    @Test
    fun formatDuration_formatsMinutesAndHours() {
        assertEquals("0:00", FormatUtils.formatDuration(0L))
        assertEquals("1:05", FormatUtils.formatDuration(65_000L))
        assertEquals("1:02:03", FormatUtils.formatDuration(3_723_000L))
    }

    @Test
    fun formatFileSize_humanReadable() {
        assertEquals("0 B", FormatUtils.formatFileSize(0L))
        assertEquals("512 B", FormatUtils.formatFileSize(512L))
        assertEquals("1.0 KB", FormatUtils.formatFileSize(1024L))
        assertEquals("2.0 MB", FormatUtils.formatFileSize(2L * 1024L * 1024L))
    }

    @Test
    fun formatSpeed_andResolution() {
        assertEquals("1.0x", FormatUtils.formatSpeed(1f))
        assertEquals("1.5x", FormatUtils.formatSpeed(1.5f))
        assertEquals("0.25x", FormatUtils.formatSpeed(0.25f))
        assertEquals("4K", FormatUtils.formatResolution(3840, 2160))
        assertEquals("1080p", FormatUtils.formatResolution(1920, 1080))
        assertEquals("720p", FormatUtils.formatResolution(1280, 720))
    }

    @Test
    fun fileUtils_categorizesExtensionsProperly() {
        assertEquals(FileCategory.PDF, FileUtils.categorize("pdf"))
        assertEquals(FileCategory.TEXT, FileUtils.categorize("md"))
        assertEquals(FileCategory.TEXT, FileUtils.categorize("json"))
        assertEquals(FileCategory.TEXT, FileUtils.categorize("kt"))
        assertEquals(FileCategory.DOCS, FileUtils.categorize("docx"))
        assertEquals(FileCategory.IMAGE, FileUtils.categorize("webp"))
        assertEquals(FileCategory.ARCHIVE, FileUtils.categorize("zip"))
        assertEquals(FileCategory.MEDIA, FileUtils.categorize("mkv"))
        assertEquals(FileCategory.MEDIA, FileUtils.categorize("flac"))
        assertEquals(FileCategory.OTHER, FileUtils.categorize("bin"))
        assertTrue(FileUtils.isEditableText("json"))
        assertTrue(FileUtils.isVideo("mkv"))
        assertTrue(FileUtils.isAudio("flac"))
    }

    @Test
    fun textCodeHighlighter_formatsJsonAndParsesCsv() {
        val raw = """{"app":"Lumora","version":1}"""
        val formatted = TextCodeHighlighter.formatJson(raw).getOrThrow()
        assertTrue(formatted.contains("\n"))
        assertTrue(formatted.contains("\"app\": \"Lumora\""))

        val csv = "Name,Role,Note\n\"Alice, B\",Lead,\"Uses \"\"quotes\"\"\"\nBob,Dev,OK"
        val rows = TextCodeHighlighter.parseCsv(csv)
        assertEquals(3, rows.size)
        assertEquals("Alice, B", rows[1][0])
        assertEquals("Uses \"quotes\"", rows[1][2])
    }

    @Test
    fun textCodeHighlighter_countsAndReplaceAll() {
        val text = "Hello Lumora\nhello world\nLUMORA!"
        assertEquals(3, TextCodeHighlighter.lineCount(text))
        assertEquals(5, TextCodeHighlighter.wordCount(text))
        val (replaced, count) = TextCodeHighlighter.replaceAll(text, "lumora", "Studio", ignoreCase = true)
        assertEquals(2, count)
        assertTrue(replaced.contains("Hello Studio"))
    }

    @Test
    fun subtitleUtils_detectsMimeTypes() {
        assertEquals("text/vtt", SubtitleUtils.guessSubtitleMimeType("movie.vtt"))
        assertEquals("text/x-ssa", SubtitleUtils.guessSubtitleMimeType("anime.ass"))
        assertEquals("application/x-subrip", SubtitleUtils.guessSubtitleMimeType("clip.srt"))
    }

    @Test
    fun vaultCrypto_hashPinDeterministicAndDistinct() {
        val h1 = VaultCrypto.hashPin("1234")
        val h2 = VaultCrypto.hashPin("1234")
        val h3 = VaultCrypto.hashPin("4321")
        assertEquals(h1, h2)
        assertNotEquals(h1, h3)
        assertEquals(64, h1.length)
    }

    @Test
    fun equalizerPresets_allTenBands() {
        assertTrue(EqualizerPresets.ALL.size >= 6)
        EqualizerPresets.ALL.forEach { preset ->
            assertEquals("Preset ${preset.name} must have 10 bands", 10, preset.bandLevelsDb.size)
        }
    }
}

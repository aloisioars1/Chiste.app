package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.model.Flashcard
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.zip.ZipInputStream

object AnkiImportHelper {

    fun parseTextToFlashcards(text: String): List<Flashcard> {
        val result = mutableListOf<Flashcard>()
        val lines = text.lines()

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isBlank() || line.startsWith("#") || line.startsWith("//")) continue

            // Determine delimiter: tab, semicolon, or comma
            val parts = when {
                line.contains("\t") -> line.split("\t")
                line.contains(";") -> line.split(";")
                line.contains(" - ") -> line.split(" - ")
                line.contains("|") -> line.split("|")
                line.contains(",") && line.split(",").size in 2..7 -> line.split(",")
                else -> listOf(line)
            }.map { cleanHtml(it.trim()) }

            if (parts.size >= 2) {
                val col1 = parts[0].trim()
                val col2 = parts[1].trim()

                if (col1.isBlank() || col2.isBlank()) continue

                // Check if col1 is Greek (contains Greek characters)
                val isCol1Greek = containsGreekCharacters(col1)
                val greek = if (isCol1Greek) col1 else col2
                val portuguese = if (isCol1Greek) col2 else col1

                val level = if (parts.size > 2 && parts[2].matches(Regex("^[A-Ca-c][1-2]$"))) {
                    parts[2].uppercase()
                } else {
                    detectLevel(greek, portuguese)
                }

                val type = if (parts.size > 3 && parts[3].isNotBlank()) parts[3] else detectType(greek)
                val emoji = if (parts.size > 4 && parts[4].isNotBlank() && parts[4].length <= 4) parts[4] else detectEmoji(greek, type)
                val fraseEl = if (parts.size > 5) parts[5] else ""
                val frasePt = if (parts.size > 6) parts[6] else ""

                val card = Flashcard(
                    el = greek,
                    pt = portuguese,
                    level = level,
                    type = type,
                    emoji = emoji,
                    fraseEl = fraseEl,
                    frasePt = frasePt
                )
                result.add(card)
            }
        }
        return result
    }

    fun parseUri(context: Context, uri: Uri): List<Flashcard> {
        val contentResolver = context.contentResolver
        val mimeType = contentResolver.getType(uri) ?: ""
        val fileName = getFileName(context, uri)

        return try {
            val inputStream = contentResolver.openInputStream(uri) ?: return emptyList()

            if (fileName.endsWith(".apkg", ignoreCase = true) || fileName.endsWith(".zip", ignoreCase = true) || mimeType.contains("zip")) {
                parseApkgStream(inputStream)
            } else {
                parseTextStream(inputStream)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }

    private fun parseTextStream(inputStream: InputStream): List<Flashcard> {
        val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))
        val sb = StringBuilder()
        var line: String?
        while (reader.readLine().also { line = it } != null) {
            sb.appendLine(line)
        }
        reader.close()
        return parseTextToFlashcards(sb.toString())
    }

    private fun parseApkgStream(inputStream: InputStream): List<Flashcard> {
        val result = mutableListOf<Flashcard>()
        val zip = ZipInputStream(inputStream)
        var entry = zip.nextEntry

        while (entry != null) {
            val name = entry.name
            if (name.endsWith(".txt", ignoreCase = true) || name.endsWith(".tsv", ignoreCase = true) || name.endsWith(".csv", ignoreCase = true)) {
                val reader = BufferedReader(InputStreamReader(zip, Charsets.UTF_8))
                val sb = StringBuilder()
                var l: String?
                while (reader.readLine().also { l = it } != null) {
                    sb.appendLine(l)
                }
                result.addAll(parseTextToFlashcards(sb.toString()))
            } else if (name.startsWith("collection.anki2") || name.endsWith(".anki2") || name.endsWith(".anki21")) {
                // In Anki sqlite, note fields are stored separated by \u001f (Unit separator)
                // We extract text content safely from the byte stream
                try {
                    val bytes = zip.readBytes()
                    val rawStr = String(bytes, Charsets.UTF_8)
                    val separator = "\u001f"
                    val lines = rawStr.split(Regex("[\r\n]+"))
                    for (l in lines) {
                        if (l.contains(separator)) {
                            val flds = l.split(separator).map { cleanHtml(it).trim() }.filter { it.isNotBlank() }
                            if (flds.size >= 2) {
                                val col1 = flds[0]
                                val col2 = flds[1]
                                val isCol1Greek = containsGreekCharacters(col1)
                                val greek = if (isCol1Greek) col1 else col2
                                val pt = if (isCol1Greek) col2 else col1
                                if (greek.length in 1..80 && pt.length in 1..100) {
                                    result.add(
                                        Flashcard(
                                            el = greek,
                                            pt = pt,
                                            level = detectLevel(greek, pt),
                                            type = detectType(greek),
                                            emoji = detectEmoji(greek, "Anki")
                                        )
                                    )
                                }
                            }
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            zip.closeEntry()
            entry = zip.nextEntry
        }
        zip.close()
        return result.distinctBy { it.el }
    }

    private fun cleanHtml(html: String): String {
        return html
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("<[^>]*>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .trim()
    }

    fun containsGreekCharacters(text: String): Boolean {
        // Greek unicode block: \u0370-\u03FF or \u1F00-\u1FFF
        return text.any { it in '\u0370'..'\u03FF' || it in '\u1F00'..'\u1FFF' }
    }

    private fun detectLevel(greek: String, pt: String): String {
        val wordCount = greek.split(" ").size
        return when {
            wordCount == 1 && greek.length <= 6 -> "A1"
            wordCount <= 2 -> "A2"
            wordCount <= 4 -> "B1"
            wordCount <= 6 -> "B2"
            else -> "C1"
        }
    }

    private fun detectType(greek: String): String {
        val lower = greek.lowercase()
        return when {
            lower.startsWith("ο ") || lower.startsWith("η ") || lower.startsWith("το ") -> "Substantivo"
            lower.endsWith("ω") || lower.endsWith("ώ") || lower.endsWith("μαι") -> "Verbo"
            lower.endsWith("ος") || lower.endsWith("η") || lower.endsWith("ο") || lower.endsWith("υς") -> "Adjetivo"
            lower.contains(";") || greek.split(" ").size >= 3 -> "Expressão"
            else -> "Vocabulário"
        }
    }

    private fun detectEmoji(greek: String, type: String): String {
        val lower = greek.lowercase()
        return when {
            lower.contains("νερό") || lower.contains("φαγητό") || lower.contains("ψωμί") -> "🥖"
            lower.contains("καφές") || lower.contains("τσάι") -> "☕"
            lower.contains("σπίτι") || lower.contains("πόλη") -> "🏠"
            lower.contains("γάτα") || lower.contains("σκύλος") -> "🐾"
            lower.contains("αγάπη") || lower.contains("καρδιά") -> "❤️"
            lower.contains("ήλιος") || lower.contains("θάλασσα") -> "🌊"
            lower.contains("βιβλίο") || lower.contains("γράφω") -> "📖"
            lower.contains("χρόνος") || lower.contains("ώρα") -> "⏳"
            type == "Verbo" -> "⚡"
            type == "Expressão" -> "💬"
            else -> "🇬🇷"
        }
    }

    private fun getFileName(context: Context, uri: Uri): String {
        var name = "file.txt"
        val cursor = context.contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val idx = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    name = it.getString(idx) ?: "file.txt"
                }
            }
        }
        return name
    }
}

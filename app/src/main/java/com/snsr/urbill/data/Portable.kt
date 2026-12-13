package com.snsr.urbill.data

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Portable file codecs for owner-driven exchange: real CSV, real XLSX and the JSON wrappers.
 *
 * Everything here is pure Kotlin so it can be tested without a device. Text that a spreadsheet
 * would run as a formula is prefixed with an apostrophe; numeric cells are written as numbers and
 * ids, barcodes and phone numbers are always written as text, so leading zeros survive a round
 * trip. XLSX is a minimal but valid OOXML workbook: Excel, LibreOffice and Google Sheets open it.
 */

/** One spreadsheet cell. [numeric] cells are never formula-guarded and are written unquoted. */
data class Cell(val text: String, val numeric: Boolean = false) {

    companion object {
        fun text(value: String): Cell = Cell(value, numeric = false)
        fun number(value: Long): Cell = Cell(value.toString(), numeric = true)
        fun number(value: String): Cell = Cell(value, numeric = true)
    }
}

object Csv {

    private fun dangerous(text: String): Boolean =
        text.isNotEmpty() && (text[0] == '=' || text[0] == '+' || text[0] == '-' ||
            text[0] == '@' || text[0] == '\t' || text[0] == '\r')

    /** RFC 4180 writer with a spreadsheet formula guard on text cells. */
    fun encode(rows: List<List<Cell>>): String {
        val out = StringBuilder()
        for (row in rows) {
            row.forEachIndexed { index, cell ->
                if (index > 0) out.append(',')
                val value = when {
                    cell.numeric && cell.text.matches(Regex("-?\\d+(\\.\\d+)?")) -> cell.text
                    dangerous(cell.text) -> "'" + cell.text
                    else -> cell.text
                }
                val quote = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
                if (quote) out.append('"').append(value.replace("\"", "\"\"")).append('"')
                else out.append(value)
            }
            out.append("\r\n")
        }
        return out.toString()
    }

    /** Real CSV reader: quoted commas, doubled quotes, CRLF or LF, and empty trailing cells. */
    fun parse(raw: String): List<List<String>> {
        val text = raw.removePrefix("\uFEFF")
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var index = 0
        while (index < text.length) {
            val ch = text[index]
            if (quoted) {
                if (ch == '"') {
                    if (index + 1 < text.length && text[index + 1] == '"') {
                        field.append('"')
                        index++
                    } else {
                        quoted = false
                    }
                } else {
                    field.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> quoted = true
                    ',' -> {
                        row.add(field.toString())
                        field.setLength(0)
                    }
                    '\n' -> {
                        row.add(field.toString())
                        field.setLength(0)
                        if (row.any { it.isNotEmpty() }) rows.add(row)
                        row = mutableListOf()
                    }
                    '\r' -> {
                        // The following \n ends the row; a lone \r also ends it.
                        if (index + 1 >= text.length || text[index + 1] != '\n') {
                            row.add(field.toString())
                            field.setLength(0)
                            if (row.any { it.isNotEmpty() }) rows.add(row)
                            row = mutableListOf()
                        }
                    }
                    else -> field.append(ch)
                }
            }
            index++
        }
        if (quoted) throw IllegalArgumentException("CSV has an unclosed quote")
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString())
            if (row.any { it.isNotEmpty() }) rows.add(row)
        }
        return rows
    }

    /** Reverses the formula guard for cells the owner typed themselves. */
    fun unguard(text: String): String =
        if (text.startsWith("'") && text.length > 1 && dangerous(text.substring(1))) text.substring(1) else text
}

object Xlsx {

    private const val MAX_UNCOMPRESSED = 80 * 1024 * 1024
    private const val MAX_ENTRIES = 4000

    private fun escape(text: String): String = buildString {
        for (ch in text) when (ch) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            else -> if (ch == '\u0000') append(' ') else append(ch)
        }
    }

    private fun unescape(text: String): String {
        val named = text
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&amp;", "&")
        return Regex("&#(x?[0-9A-Fa-f]+);").replace(named) { match ->
            val body = match.groupValues[1]
            val code = if (body.startsWith("x") || body.startsWith("X")) body.substring(1).toIntOrNull(16)
            else body.toIntOrNull()
            if (code != null && code in 1..0x10FFFF) String(Character.toChars(code)) else ""
        }
    }

    private fun columnName(index: Int): String {
        var value = index + 1
        val out = StringBuilder()
        while (value > 0) {
            val rem = (value - 1) % 26
            out.append(('A' + rem))
            value = (value - 1) / 26
        }
        return out.reverse().toString()
    }

    private fun columnIndex(ref: String): Int {
        var value = 0
        for (ch in ref) {
            if (ch in 'A'..'Z') value = value * 26 + (ch - 'A' + 1)
            else if (ch in 'a'..'z') value = value * 26 + (ch - 'a' + 1)
            else break
        }
        return value - 1
    }

    /** Writes one worksheet. Cells over Excel's 32,767 character limit are truncated. */
    fun encode(sheetName: String, rows: List<List<Cell>>): ByteArray {
        val sheet = StringBuilder()
        sheet.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>")
        sheet.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\"><sheetData>")
        rows.forEachIndexed { rowIndex, row ->
            sheet.append("<row r=\"").append(rowIndex + 1).append("\">")
            row.forEachIndexed { columnIndex, cell ->
                val ref = columnName(columnIndex) + (rowIndex + 1)
                val small = cell.text.take(32000)
                if (cell.numeric && small.matches(Regex("-?\\d+(\\.\\d+)?"))) {
                    sheet.append("<c r=\"").append(ref).append("\"><v>").append(small).append("</v></c>")
                } else {
                    val guarded = if (small.isNotEmpty() && small[0] in "=+-@\t\r") "'" + small else small
                    sheet.append("<c r=\"").append(ref).append("\" t=\"inlineStr\"><is><t xml:space=\"preserve\">")
                        .append(escape(guarded)).append("</t></is></c>")
                }
            }
            sheet.append("</row>")
        }
        sheet.append("</sheetData></worksheet>")

        val workbook = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" " +
            "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">" +
            "<sheets><sheet name=\"" + escape(sheetName.take(31).ifBlank { "Sheet1" }) +
            "\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>"
        val workbookRels = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
            "<Relationship Id=\"rId1\" " +
            "Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" " +
            "Target=\"worksheets/sheet1.xml\"/></Relationships>"
        val rootRels = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">" +
            "<Relationship Id=\"rId1\" " +
            "Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" " +
            "Target=\"xl/workbook.xml\"/></Relationships>"
        val contentTypes = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>" +
            "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">" +
            "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>" +
            "<Default Extension=\"xml\" ContentType=\"application/xml\"/>" +
            "<Override PartName=\"/xl/workbook.xml\" " +
            "ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>" +
            "<Override PartName=\"/xl/worksheets/sheet1.xml\" " +
            "ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>" +
            "</Types>"

        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            fun put(name: String, body: ByteArray) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(body)
                zip.closeEntry()
            }
            put("[Content_Types].xml", contentTypes.toByteArray(Charsets.UTF_8))
            put("_rels/.rels", rootRels.toByteArray(Charsets.UTF_8))
            put("xl/workbook.xml", workbook.toByteArray(Charsets.UTF_8))
            put("xl/_rels/workbook.xml.rels", workbookRels.toByteArray(Charsets.UTF_8))
            put("xl/worksheets/sheet1.xml", sheet.toString().toByteArray(Charsets.UTF_8))
        }
        return output.toByteArray()
    }

    /** Reads the first worksheet of a real .xlsx file. Shared strings and inline strings work. */
    fun parse(bytes: ByteArray): List<List<String>> {
        var total = 0
        var entries = 0
        var sheet: String? = null
        var sharedXml: String? = null
        ZipInputStream(bytes.inputStream()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (++entries > MAX_ENTRIES) throw IllegalArgumentException("Too many files in workbook")
                val name = entry.name
                if (name.startsWith("/") || name.contains("..") || name.contains('\\'))
                    throw IllegalArgumentException("Unsafe workbook path")
                if (entry.isDirectory) continue
                val buffer = ByteArrayOutputStream()
                val chunk = ByteArray(16 * 1024)
                var read: Int
                while (true) {
                    read = zip.read(chunk)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_UNCOMPRESSED) throw IllegalArgumentException("Workbook is too large")
                    buffer.write(chunk, 0, read)
                }
                when (name) {
                    "xl/worksheets/sheet1.xml" -> sheet = buffer.toString("UTF-8")
                    "xl/sharedStrings.xml" -> sharedXml = buffer.toString("UTF-8")
                }
                zip.closeEntry()
            }
        }
        val shared = sharedXml?.let { xml ->
            Regex("<si\\b[^>]*>(.*?)</si>", RegexOption.DOT_MATCHES_ALL).findAll(xml).map { match ->
                Regex("<t\\b[^>]*>(.*?)</t>", RegexOption.DOT_MATCHES_ALL).findAll(match.groupValues[1])
                    .joinToString("") { unescape(it.groupValues[1]) }
            }.toList()
        }.orEmpty()
        val body = sheet ?: throw IllegalArgumentException("This file has no first worksheet")
        val rows = mutableListOf<List<String>>()
        val rowRegex = Regex("<row\\b[^>]*>(.*?)</row>", RegexOption.DOT_MATCHES_ALL)
        val cellRegex = Regex("<c\\b([^>]*?)(?:/>|>(.*?)</c>)", RegexOption.DOT_MATCHES_ALL)
        val attrRegex = Regex("([A-Za-z]+)=\"([^\"]*)\"")
        for (rowMatch in rowRegex.findAll(body)) {
            val values = mutableListOf<String>()
            for (cellMatch in cellRegex.findAll(rowMatch.groupValues[1])) {
                val attrs = attrRegex.findAll(cellMatch.groupValues[1]).associate { it.groupValues[1] to it.groupValues[2] }
                val ref = attrs["r"].orEmpty()
                val target = if (ref.isNotEmpty()) columnIndex(ref) else values.size
                if (target < 0 || target > 2000) throw IllegalArgumentException("Workbook has an invalid cell reference")
                while (values.size < target) values.add("")
                val type = attrs["t"]
                val inner = cellMatch.groupValues[2]
                val value = when (type) {
                    "s" -> Regex("<v\\b[^>]*>(.*?)</v>", RegexOption.DOT_MATCHES_ALL)
                        .find(inner)?.groupValues?.get(1)?.trim()?.toIntOrNull()?.let { shared.getOrNull(it) }.orEmpty()
                    "inlineStr" -> Regex("<t\\b[^>]*>(.*?)</t>", RegexOption.DOT_MATCHES_ALL)
                        .findAll(inner).joinToString("") { unescape(it.groupValues[1]) }
                    else -> Regex("<v\\b[^>]*>(.*?)</v>", RegexOption.DOT_MATCHES_ALL)
                        .find(inner)?.groupValues?.get(1)?.let { unescape(it) }.orEmpty()
                }
                values.add(value)
            }
            while (values.isNotEmpty() && values.last().isEmpty()) values.removeAt(values.size - 1)
            if (values.any { it.isNotEmpty() }) rows.add(values.toList())
            if (rows.size > 100_000) throw IllegalArgumentException("Too many rows")
        }
        return rows
    }
}

package com.snsr.urbill.data

import java.io.File

/*
 * A real clickable link inside a generated PDF.
 *
 * Android's PdfDocument draws pages but has no public API for annotations: a canvas click handler
 * dies with the canvas, and a URL drawn as text is not a link. A PDF viewer follows a link only
 * when the page carries a Link annotation object, so this file appends one to the finished PDF as
 * a standard incremental update: the original bytes stay untouched, a new version of the page
 * object adds `/Annots [n 0 R]`, a new annotation object points at the URI, and a new cross
 * reference section chains to the old one with `/Prev`. Every viewer and printer accepts that
 * structure, the page content stream is unchanged (so the text stays selectable), and the work is
 * pure byte manipulation with no library, no network and no second canvas.
 *
 * Coordinates matter. PdfDocument draws with y growing downwards from the top of the page, while a
 * PDF rectangle uses y growing upwards from the bottom, so the caller's rectangle is flipped using
 * the page's own MediaBox. A wrong flip would put the link somewhere else on the sheet.
 */
object PdfLink {

    /** What happened. [reason] is a short technical note, never shown to the owner. */
    data class Result(val linked: Boolean, val reason: String? = null) {
        companion object {
            fun no(reason: String) = Result(false, reason)
        }
    }

    /**
     * Adds a URI link over a rectangle of one page.
     *
     * [pageIndex] is zero based. [left]/[top]/[right]/[bottom] are in PdfDocument canvas units
     * (points from the top-left corner of the page). The link is written in place: the file keeps
     * its name and the original pages.
     */
    fun addUriLink(
        file: File,
        pageIndex: Int,
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        uri: String
    ): Result {
        if (!file.isFile || file.length() <= 0L) return Result.no("missing file")
        if (uri.isBlank() || !uri.startsWith("https://")) return Result.no("unsafe uri")
        val bytes = try {
            file.readBytes()
        } catch (_: Exception) {
            return Result.no("unreadable file")
        }
        // Latin-1 maps one byte to one char, so a char offset is a byte offset. The PDF structure
        // words are ASCII, so offsets stay exact without decoding the content stream.
        val text = String(bytes, Charsets.ISO_8859_1)

        val xrefAt = text.lastIndexOf("startxref")
        if (xrefAt < 0) return Result.no("no startxref")
        val oldXref = numberAfter(text, xrefAt + "startxref".length) ?: return Result.no("bad startxref")
        if (oldXref <= 0 || oldXref >= bytes.size) return Result.no("startxref out of range")
        val xrefStart = skipSpace(text, oldXref)
        if (!text.startsWith("xref", xrefStart)) return Result.no("not a classic cross reference table")

        val trailerAt = text.indexOf("trailer", xrefStart)
        if (trailerAt < 0) return Result.no("no trailer")
        val trailerEnd = text.indexOf("startxref", trailerAt).let { if (it < 0) text.length else it }
        val trailer = text.substring(trailerAt, trailerEnd)
        val root = Regex("/Root\\s+(\\d+)\\s+0\\s+R").find(trailer)?.groupValues?.get(1)
            ?: return Result.no("no document root")
        val declaredSize = Regex("/Size\\s+(\\d+)").find(trailer)?.groupValues?.get(1)?.toIntOrNull()
            ?: return Result.no("no document size")

        val page = findPage(text, pageIndex) ?: return Result.no("page object not found in the clear")
        val media = mediaBox(text, page) ?: return Result.no("no media box")
        val pageHeight = media[3] - media[1]
        if (pageHeight <= 0f) return Result.no("empty media box")

        val annotNo = maxOf(declaredSize, page.no + 1)
        val newSize = annotNo + 1
        val newRoot = root.toInt()

        // The page body is re-emitted with one extra entry. If it already owns an annotation array,
        // the reference joins that array; a page with no annotation key gets one before its final >>.
        val body = page.body
        val withAnnots = when {
            body.contains("/Annots") && body.contains("/Annots [") -> body.replaceFirst(
                Regex("/Annots\\s*\\["),
                "/Annots [ $annotNo 0 R "
            )
            body.contains("/Annots") -> return Result.no("page annotations are indirect")
            else -> {
                val end = body.lastIndexOf(">>")
                if (end < 0) return Result.no("page dictionary not closed")
                body.substring(0, end) + " /Annots [ $annotNo 0 R ] " + body.substring(end)
            }
        }

        val x0 = media[0]
        val y1 = media[3]
        val rectLeft = (x0 + minOf(left, right))
        val rectRight = (x0 + maxOf(left, right))
        val rectBottom = y1 - maxOf(top, bottom)
        val rectTop = y1 - minOf(top, bottom)
        if (rectRight - rectLeft <= 0f || rectTop - rectBottom <= 0f) return Result.no("empty rectangle")

        val out = StringBuilder(text.length + 1024)
        out.append(text)
        if (!text.endsWith("\n")) out.append('\n')

        val pageOffset = out.length
        out.append("${page.no} 0 obj\n")
        out.append(withAnnots.trimEnd())
        out.append("\nendobj\n")

        val annotOffset = out.length
        out.append("$annotNo 0 obj\n")
        out.append("<< /Type /Annot /Subtype /Link /Rect [")
        out.append(pdf(rectLeft)).append(' ')
        out.append(pdf(rectBottom)).append(' ')
        out.append(pdf(rectRight)).append(' ')
        out.append(pdf(rectTop))
        out.append("] /Border [0 0 0] /F 4 /A << /S /URI /URI (")
        out.append(escape(uri))
        out.append(") >> >>\nendobj\n")

        val xrefOffset = out.length
        out.append("xref\n")
        // One subsection per object; both are valid and avoid a giant sparse table.
        out.append(page.no).append(" 1\n")
        out.append("%010d %05d n \n".format(pageOffset, 0))
        out.append(annotNo).append(" 1\n")
        out.append("%010d %05d n \n".format(annotOffset, 0))
        out.append("trailer\n")
        out.append("<< /Size ").append(newSize)
        out.append(" /Root ").append(newRoot).append(" 0 R")
        out.append(" /Prev ").append(oldXref)
        out.append(" >>\n")
        out.append("startxref\n").append(xrefOffset).append("\n%%EOF\n")

        val temp = File(file.parentFile, file.name + ".link.tmp")
        return try {
            temp.outputStream().use { stream ->
                stream.write(out.toString().toByteArray(Charsets.ISO_8859_1))
                stream.flush()
                stream.fd.sync()
            }
            if (file.exists() && !file.delete()) return Result.no("could not replace file")
            if (!temp.renameTo(file)) {
                Result.no("could not finish the file")
            } else {
                Result(true)
            }
        } catch (_: Exception) {
            Result.no("write failed")
        } finally {
            if (temp.exists()) temp.delete()
        }
    }

    /** A page object found in the clear: its object number, dictionary body and byte range. */
    private data class PageObject(val no: Int, val body: String)

    /**
     * Finds the [index]th `/Type /Page` object by scanning plain objects in file order.
     *
     * Page objects from PdfDocument are not compressed, so they are visible as `n 0 obj … endobj`.
     * A PDF whose pages live inside an object stream is reported as unsupported instead of being
     * edited blindly.
     */
    private fun findPage(text: String, index: Int): PageObject? {
        val header = Regex("(\\d{1,10})\\s+0\\s+obj\\b")
        val pages = ArrayList<PageObject>()
        var from = 0
        while (true) {
            val match = header.find(text, from) ?: break
            val number = match.groupValues[1].toIntOrNull() ?: break
            val bodyStart = match.range.last + 1
            val end = text.indexOf("endobj", bodyStart)
            if (end < 0) break
            val body = text.substring(bodyStart, end)
            // `/Type /Page` but not `/Type /Pages`.
            val isPage = Regex("/Type\\s*/Page(?![a-zA-Z])").containsMatchIn(body)
            if (isPage && !Regex("/Type\\s*/Pages").containsMatchIn(body)) {
                pages.add(PageObject(number, body))
            }
            from = end + "endobj".length
            if (pages.size > index && index >= 0) return pages[index]
        }
        if (pages.isEmpty()) return null
        return pages.getOrNull(index.coerceAtLeast(0)) ?: pages.lastOrNull()
    }

    /** `/MediaBox [x0 y0 x1 y1]`, from the page or from its parent Pages object. */
    private fun mediaBox(text: String, page: PageObject): FloatArray? {
        box(page.body)?.let { return it }
        val parent = Regex("/Parent\\s+(\\d+)\\s+0\\s+R").find(page.body)?.groupValues?.get(1) ?: return null
        val at = Regex("\\b$parent\\s+0\\s+obj\\b").find(text) ?: return null
        val end = text.indexOf("endobj", at.range.last)
        if (end < 0) return null
        return box(text.substring(at.range.last, end))
    }

    private fun box(body: String): FloatArray? {
        val match = Regex("/MediaBox\\s*\\[\\s*([-+0-9.]+)\\s+([-+0-9.]+)\\s+([-+0-9.]+)\\s+([-+0-9.]+)\\s*]")
            .find(body) ?: return null
        val values = match.groupValues.drop(1).mapNotNull { it.toFloatOrNull() }
        if (values.size != 4) return null
        return floatArrayOf(values[0], values[1], values[2], values[3])
    }

    private fun skipSpace(text: String, from: Int): Int {
        var i = from
        while (i < text.length && text[i].isWhitespace()) i++
        return i
    }

    private fun numberAfter(text: String, from: Int): Int? {
        val start = skipSpace(text, from)
        var end = start
        while (end < text.length && text[end].isDigit()) end++
        if (end == start) return null
        return text.substring(start, end).toIntOrNull()
    }

    /** PDF real number, at most two decimals, always with a decimal point or none. */
    private fun pdf(value: Float): String {
        val rounded = Math.round(value * 100f) / 100f
        return if (rounded == rounded.toLong().toFloat()) rounded.toLong().toString()
        else String.format(java.util.Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
    }

    /** Escapes the few characters that end or nest a PDF literal string. */
    private fun escape(value: String): String = value
        .replace("\\", "\\\\")
        .replace("(", "\\(")
        .replace(")", "\\)")
}

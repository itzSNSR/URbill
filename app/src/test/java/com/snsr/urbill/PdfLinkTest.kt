package com.snsr.urbill

import com.snsr.urbill.data.PdfLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The PDF link annotation writer.
 *
 * Android's PdfDocument has no API for annotations, so the receipt writes a standard incremental
 * update after the page is finished. These tests build a small classic PDF, run the same writer, and
 * then read the result back: the link object must exist, the page must point at it, the rectangle
 * must be flipped from canvas coordinates to PDF coordinates, and every new cross-reference offset
 * must really land on the object it names. A wrong offset makes a PDF unopenable, so this check is
 * the point of the test.
 */
class PdfLinkTest {

    private val uri = "https://urbill.ai.studio/"

    /**
     * A minimal but structurally valid classic PDF with one page.
     *
     * When [pageMediaBox] is null the page inherits `/MediaBox` from its parent Pages object, which
     * is what many writers do, so both paths are exercised.
     */
    private fun buildPdf(pageMediaBox: String? = null): String {
        val sb = StringBuilder("%PDF-1.4\n")
        val offsets = ArrayList<Int>()
        fun objectBody(number: Int, body: String) {
            offsets.add(sb.length)
            sb.append("$number 0 obj\n$body\nendobj\n")
        }
        objectBody(1, "<< /Type /Catalog /Pages 2 0 R >>")
        objectBody(2, "<< /Type /Pages /Kids [3 0 R] /Count 1 /MediaBox [0 0 595 842] >>")
        val page = StringBuilder("<< /Type /Page /Parent 2 0 R /Contents 4 0 R")
        if (pageMediaBox != null) page.append(" /MediaBox $pageMediaBox")
        page.append(" >>")
        objectBody(3, page.toString())
        objectBody(4, "<< /Length 0 >>\nstream\n\nendstream")
        val xrefAt = sb.length
        sb.append("xref\n0 5\n0000000000 65535 f \n")
        offsets.forEach { sb.append("%010d 00000 n \n".format(it)) }
        sb.append("trailer\n<< /Size 5 /Root 1 0 R >>\n")
        sb.append("startxref\n$xrefAt\n%%EOF\n")
        return sb.toString()
    }

    private fun write(content: String): File =
        File.createTempFile("urbill-pdflink-test", ".pdf").apply { writeText(content, Charsets.ISO_8859_1) }

    private fun readText(file: File) = file.readText(Charsets.ISO_8859_1)

    @Test
    fun aLinkAnnotationIsAddedToThePage() {
        val original = buildPdf()
        val file = write(original)
        try {
            val result = PdfLink.addUriLink(file, 0, 100f, 700f, 300f, 720f, uri)
            assertTrue("The annotation must be written: ${result.reason}", result.linked)
            val text = readText(file)
            assertTrue("The original document is kept", text.startsWith(original))
            assertTrue("/Subtype /Link", text.contains("/Subtype /Link"))
            assertTrue("/URI (https://urbill.ai.studio/)", text.contains("/URI ($uri)"))
            assertTrue("The page points at the annotation", text.contains("/Annots [ 5 0 R ]"))
            assertTrue("The page still owns its content stream", text.contains("/Contents 4 0 R"))
        } finally {
            file.delete()
        }
    }

    @Test
    fun theRectangleIsFlippedToPdfCoordinates() {
        val file = write(buildPdf())
        try {
            PdfLink.addUriLink(file, 0, 100f, 700f, 300f, 720f, uri)
            val text = readText(file)
            // MediaBox height 842: canvas y 700..720 becomes PDF y 122..142.
            assertTrue("Rectangle must be flipped, was: " + text.substringAfter("Rect [", "").substringBefore("]"),
                text.contains("/Rect [100 122 300 142]"))
        } finally {
            file.delete()
        }
    }

    @Test
    fun aPageLevelMediaBoxWinsOverTheParent() {
        val file = write(buildPdf(pageMediaBox = "[0 0 400 800]"))
        try {
            PdfLink.addUriLink(file, 0, 10f, 700f, 90f, 720f, uri)
            val text = readText(file)
            assertTrue("Page height 800 must be used", text.contains("/Rect [10 80 90 100]"))
        } finally {
            file.delete()
        }
    }

    @Test
    fun everyNewCrossReferenceOffsetPointsAtItsObject() {
        val file = write(buildPdf())
        try {
            PdfLink.addUriLink(file, 0, 100f, 700f, 300f, 720f, uri)
            val text = readText(file)
            val start = text.lastIndexOf("startxref")
            assertTrue("A startxref must be present", start > 0)
            val xrefAt = text.substring(start).lines()[1].trim().toInt()
            assertTrue("startxref must point at the xref table", text.substring(xrefAt).startsWith("xref"))
            val lines = text.substring(xrefAt).lines()
            var i = 1
            var entries = 0
            while (i < lines.size && lines[i] != "trailer") {
                val objects = lines[i].trim().split(' ')
                val first = objects[0].toInt()
                i++
                val entry = lines[i]
                val offset = entry.substring(0, 10).toInt()
                val expected = "$first 0 obj"
                assertEquals("Object $first is at a wrong offset", expected, text.substring(offset, offset + expected.length))
                entries++
                i++
            }
            assertEquals("The page and the annotation are both listed", 2, entries)
            assertTrue("The trailer chains to the old table", text.contains("/Prev "))
            assertTrue(text.trimEnd().endsWith("%%EOF"))
        } finally {
            file.delete()
        }
    }

    @Test
    fun anUnsafeAddressIsRefused() {
        val file = write(buildPdf())
        try {
            val before = readText(file)
            val result = PdfLink.addUriLink(file, 0, 10f, 10f, 20f, 20f, "http://example.com/")
            assertFalse(result.linked)
            assertEquals("A refused link must not touch the file", before, readText(file))
        } finally {
            file.delete()
        }
    }

    @Test
    fun aMissingFileIsReportedNotThrown() {
        val file = File(System.getProperty("java.io.tmpdir"), "urbill-missing-${System.nanoTime()}.pdf")
        assertFalse(PdfLink.addUriLink(file, 0, 0f, 0f, 10f, 10f, uri).linked)
    }
}

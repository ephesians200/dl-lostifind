package com.dl.lostifind.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Builds the "Print Report" the admin dashboard offers — a comprehensive
 * summary of all reports (counts, trends over time, category/scope
 * breakdowns) exportable as PDF, DOCX, or HTML. All three share the same
 * aggregated data and the same chart bitmaps (see [ChartRenderer]) so they're
 * consistent with each other.
 */
object ReportGenerator {

    private const val REPORT_DIR = "reports"

    private fun reportsDir(context: Context): File =
        File(context.cacheDir, REPORT_DIR).apply { mkdirs() }

    private fun timestampName(ext: String): String {
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        return "LostiFind_Report_$ts.$ext"
    }

    // ── Shared data aggregation ─────────────────────────────────────────────

    private data class ReportData(
        val generatedAt: String,
        val total: Int, val lostActive: Int, val foundActive: Int,
        val resolved: Int, val flagged: Int,
        val byCategory: List<Pair<String, Int>>,
        val byScope: List<Pair<String, Int>>,
        val typeBarBitmap: Bitmap, val trendBarBitmap: Bitmap, val scopePieBitmap: Bitmap
    )

    private fun buildReportData(posts: List<Post>): ReportData {
        val total = posts.size
        val lostActive = posts.count { it.type == "lost" && it.status == "active" }
        val foundActive = posts.count { it.type == "found" && it.status == "active" }
        val resolved = posts.count { it.status == "resolved" }
        val flagged = 0

        val byCategory = posts.groupingBy { it.category }.eachCount()
            .toList().sortedByDescending { it.second }
        val byScope = posts.groupingBy { it.scope }.eachCount()
            .toList().sortedByDescending { it.second }

        // Weekly trend — the 8 weeks up to and including the current week.
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
        }
        val weekStarts = (0..7).map { i ->
            (cal.clone() as Calendar).apply { add(Calendar.WEEK_OF_YEAR, -(7 - i)) }
        }
        val fmt = SimpleDateFormat("MMM d", Locale.getDefault())
        val weekLabels = weekStarts.map { fmt.format(it.time) }
        val weekCounts = weekStarts.mapIndexed { i, start ->
            val end = if (i < weekStarts.size - 1) weekStarts[i + 1].timeInMillis
                      else start.timeInMillis + 7L * 24 * 60 * 60 * 1000
            posts.count { it.date >= start.timeInMillis && it.date < end }
        }

        val typeBar = ChartRenderer.renderBarChart(
            700, 380, "Reports by Status",
            listOf("Lost", "Found", "Resolved"),
            listOf(lostActive, foundActive, resolved),
            Color.parseColor("#1D9E75")
        )
        val trendBar = ChartRenderer.renderBarChart(
            820, 380, "Reports per Week (last 8 weeks)",
            weekLabels, weekCounts,
            Color.parseColor("#185FA5")
        )
        val scopePie = ChartRenderer.renderPieChart(
            720, 340, "Reports by Scope",
            byScope.map { it.first.replaceFirstChar { c -> c.uppercase() } },
            byScope.map { it.second },
            listOf(
                Color.parseColor("#185FA5"), Color.parseColor("#1D9E75"), Color.parseColor("#BA7517"),
                Color.parseColor("#3C3489"), Color.parseColor("#D85A30")
            )
        )

        return ReportData(
            generatedAt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date()),
            total = total, lostActive = lostActive, foundActive = foundActive,
            resolved = resolved, flagged = flagged,
            byCategory = byCategory, byScope = byScope,
            typeBarBitmap = typeBar, trendBarBitmap = trendBar, scopePieBitmap = scopePie
        )
    }

    // ── PDF ──────────────────────────────────────────────────────────────────

    fun generatePdf(context: Context, posts: List<Post>): File {
        val data = buildReportData(posts)
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842 // A4 at 72dpi
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 40f

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F6E56"); textSize = 22f; isFakeBoldText = true }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#6B7280"); textSize = 11f }
        val headingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111827"); textSize = 14f; isFakeBoldText = true }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#374151"); textSize = 11f }

        fun newPage() {
            doc.finishPage(page)
            pageNum += 1
            page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
            canvas = page.canvas
            y = 40f
        }

        canvas.drawText("LostiFind — Administrator Report", 40f, y, titlePaint); y += 20f
        canvas.drawText("Generated ${data.generatedAt}", 40f, y, subPaint); y += 30f

        canvas.drawText("Summary", 40f, y, headingPaint); y += 20f
        listOf(
            "Total reports: ${data.total}",
            "Active Lost: ${data.lostActive}      Active Found: ${data.foundActive}",
            "Resolved: ${data.resolved}      Flagged: ${data.flagged}"
        ).forEach { canvas.drawText(it, 40f, y, bodyPaint); y += 16f }
        y += 10f

        fun drawBitmapScaled(bmp: Bitmap) {
            val maxW = pageWidth - 80f
            val scale = maxW / bmp.width
            val destH = bmp.height * scale
            if (y + destH > pageHeight - 40f) newPage()
            val destRect = RectF(40f, y, 40f + maxW, y + destH)
            canvas.drawBitmap(bmp, null, destRect, null)
            y += destH + 20f
        }

        drawBitmapScaled(data.typeBarBitmap)
        drawBitmapScaled(data.trendBarBitmap)
        drawBitmapScaled(data.scopePieBitmap)

        fun drawTable(heading: String, rows: List<Pair<String, Int>>) {
            if (y + 24f > pageHeight - 40f) newPage()
            canvas.drawText(heading, 40f, y, headingPaint); y += 20f
            rows.forEach { (label, count) ->
                if (y > pageHeight - 40f) newPage()
                canvas.drawText(label, 40f, y, bodyPaint)
                canvas.drawText("$count", 480f, y, bodyPaint)
                y += 16f
            }
            y += 10f
        }

        drawTable("Reports by Scope", data.byScope.map { it.first.replaceFirstChar { c -> c.uppercase() } to it.second })
        drawTable("Reports by Category", data.byCategory)

        doc.finishPage(page)
        val file = File(reportsDir(context), timestampName("pdf"))
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        return file
    }

    // ── HTML ─────────────────────────────────────────────────────────────────

    private fun bitmapToBase64(bmp: Bitmap): String {
        val stream = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, stream)
        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }

    fun generateHtml(context: Context, posts: List<Post>): File {
        val data = buildReportData(posts)
        val catRows = data.byCategory.joinToString("") { (c, n) -> "<tr><td>$c</td><td>$n</td></tr>" }
        val scopeRows = data.byScope.joinToString("") { (s, n) ->
            "<tr><td>${s.replaceFirstChar { it.uppercase() }}</td><td>$n</td></tr>"
        }

        val html = """
            <!DOCTYPE html>
            <html><head><meta charset="utf-8">
            <title>LostiFind Administrator Report</title>
            <style>
              body{font-family:Arial,Helvetica,sans-serif;color:#111827;margin:32px;background:#F5FAF7;}
              h1{color:#0F6E56;margin-bottom:4px;} h2{color:#111827;border-bottom:2px solid #E1F5EE;padding-bottom:6px;margin-top:32px;}
              .meta{color:#6B7280;font-size:13px;margin-bottom:24px;}
              .stats{display:flex;gap:16px;margin:20px 0;flex-wrap:wrap;}
              .stat{background:#fff;border-radius:12px;padding:16px 20px;box-shadow:0 1px 3px rgba(0,0,0,.08);min-width:120px;}
              .stat .val{font-size:26px;font-weight:800;} .stat .lbl{font-size:12px;color:#6B7280;}
              table{border-collapse:collapse;width:100%;margin:12px 0 28px;background:#fff;}
              th,td{border:1px solid #E5E7EB;padding:8px 12px;text-align:left;font-size:13px;}
              th{background:#F0FAF6;color:#0F6E56;}
              img{max-width:100%;border-radius:8px;margin:12px 0 8px;box-shadow:0 1px 3px rgba(0,0,0,.08);}
            </style></head>
            <body>
              <h1>LostiFind — Administrator Report</h1>
              <div class="meta">Generated ${data.generatedAt}</div>
              <div class="stats">
                <div class="stat"><div class="val">${data.total}</div><div class="lbl">Total Reports</div></div>
                <div class="stat"><div class="val" style="color:#D85A30">${data.lostActive}</div><div class="lbl">Active Lost</div></div>
                <div class="stat"><div class="val" style="color:#1D9E75">${data.foundActive}</div><div class="lbl">Active Found</div></div>
                <div class="stat"><div class="val" style="color:#BA7517">${data.resolved}</div><div class="lbl">Resolved</div></div>
                <div class="stat"><div class="val">${data.flagged}</div><div class="lbl">Flagged</div></div>
              </div>
              <h2>Reports by Status</h2>
              <img src="data:image/png;base64,${bitmapToBase64(data.typeBarBitmap)}" alt="Reports by status" />
              <h2>Reports per Week</h2>
              <img src="data:image/png;base64,${bitmapToBase64(data.trendBarBitmap)}" alt="Reports per week" />
              <h2>Reports by Scope</h2>
              <img src="data:image/png;base64,${bitmapToBase64(data.scopePieBitmap)}" alt="Reports by scope" />
              <table><tr><th>Scope</th><th>Count</th></tr>$scopeRows</table>
              <h2>Reports by Category</h2>
              <table><tr><th>Category</th><th>Count</th></tr>$catRows</table>
            </body></html>
        """.trimIndent()

        val file = File(reportsDir(context), timestampName("html"))
        file.writeText(html)
        return file
    }

    // ── DOCX ─────────────────────────────────────────────────────────────────

    fun generateDocx(context: Context, posts: List<Post>): File {
        val data = buildReportData(posts)
        val file = File(reportsDir(context), timestampName("docx"))
        val images = listOf(data.typeBarBitmap, data.trendBarBitmap, data.scopePieBitmap)

        ZipOutputStream(FileOutputStream(file)).use { zip ->
            fun entry(name: String, bytes: ByteArray) {
                zip.putNextEntry(ZipEntry(name)); zip.write(bytes); zip.closeEntry()
            }
            fun entryStr(name: String, s: String) = entry(name, s.toByteArray(Charsets.UTF_8))

            entryStr("[Content_Types].xml", contentTypesXml())
            entryStr("_rels/.rels", rootRelsXml())
            entryStr("word/_rels/document.xml.rels", documentRelsXml(images.size))

            images.forEachIndexed { i, bmp ->
                val stream = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.PNG, 100, stream)
                entry("word/media/image${i + 1}.png", stream.toByteArray())
            }

            entryStr("word/document.xml", documentXml(data, images))
        }
        return file
    }

    private fun contentTypesXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
<Default Extension="png" ContentType="image/png"/>
<Default Extension="xml" ContentType="application/xml"/>
<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
</Types>"""

    private fun rootRelsXml() = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
</Relationships>"""

    private fun documentRelsXml(imageCount: Int): String {
        val rels = (1..imageCount).joinToString("") { i ->
            """<Relationship Id="rIdImg$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/image$i.png"/>"""
        }
        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">$rels</Relationships>"""
    }

    private fun escapeXml(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")

    private fun paragraph(text: String, bold: Boolean = false, size: Int = 22, color: String? = null): String {
        val rPr = buildString {
            append("<w:rPr>")
            if (bold) append("<w:b/>")
            append("<w:sz w:val=\"$size\"/>")
            if (color != null) append("<w:color w:val=\"$color\"/>")
            append("</w:rPr>")
        }
        return """<w:p><w:r>$rPr<w:t xml:space="preserve">${escapeXml(text)}</w:t></w:r></w:p>"""
    }

    private fun imageParagraph(rId: String, index: Int, widthPx: Int, heightPx: Int): String {
        val maxWidthEmu = 5943600 // ~6.5in usable page width
        val emuPerPx = 9525
        var cx = widthPx.toLong() * emuPerPx
        var cy = heightPx.toLong() * emuPerPx
        if (cx > maxWidthEmu) {
            val scale = maxWidthEmu.toDouble() / cx
            cx = maxWidthEmu.toLong()
            cy = (cy * scale).toLong()
        }
        return """<w:p><w:r><w:drawing>
<wp:inline xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" distT="0" distB="0" distL="0" distR="0">
<wp:extent cx="$cx" cy="$cy"/>
<wp:docPr id="$index" name="Chart$index"/>
<a:graphic xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">
<a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">
<pic:pic xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture">
<pic:nvPicPr><pic:cNvPr id="$index" name="Chart$index"/><pic:cNvPicPr/></pic:nvPicPr>
<pic:blipFill><a:blip r:embed="$rId" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"/>
<a:stretch><a:fillRect/></a:stretch></pic:blipFill>
<pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$cx" cy="$cy"/></a:xfrm>
<a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr>
</pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>"""
    }

    private fun tableXml(headers: List<String>, rows: List<Pair<String, Int>>): String {
        val headerCells = headers.joinToString("") { h ->
            """<w:tc><w:tcPr><w:shd w:val="clear" w:fill="E1F5EE"/></w:tcPr><w:p><w:r><w:rPr><w:b/></w:rPr><w:t>${escapeXml(h)}</w:t></w:r></w:p></w:tc>"""
        }
        val bodyRows = rows.joinToString("") { (a, b) ->
            """<w:tr><w:tc><w:p><w:r><w:t>${escapeXml(a)}</w:t></w:r></w:p></w:tc><w:tc><w:p><w:r><w:t>$b</w:t></w:r></w:p></w:tc></w:tr>"""
        }
        val borders = """<w:tblBorders>
<w:top w:val="single" w:sz="4" w:color="D1D5DB"/><w:left w:val="single" w:sz="4" w:color="D1D5DB"/>
<w:bottom w:val="single" w:sz="4" w:color="D1D5DB"/><w:right w:val="single" w:sz="4" w:color="D1D5DB"/>
<w:insideH w:val="single" w:sz="4" w:color="D1D5DB"/><w:insideV w:val="single" w:sz="4" w:color="D1D5DB"/>
</w:tblBorders>"""
        return """<w:tbl><w:tblPr><w:tblW w:w="0" w:type="auto"/>$borders</w:tblPr>
<w:tr>$headerCells</w:tr>$bodyRows
</w:tbl><w:p/>"""
    }

    private fun documentXml(data: ReportData, images: List<Bitmap>): String {
        val body = StringBuilder()
        body.append(paragraph("LostiFind — Administrator Report", bold = true, size = 40, color = "0F6E56"))
        body.append(paragraph("Generated ${data.generatedAt}", size = 18, color = "6B7280"))
        body.append(paragraph(""))
        body.append(paragraph("Summary", bold = true, size = 26))
        body.append(paragraph("Total reports: ${data.total}"))
        body.append(paragraph("Active Lost: ${data.lostActive}      Active Found: ${data.foundActive}"))
        body.append(paragraph("Resolved: ${data.resolved}      Flagged: ${data.flagged}"))
        body.append(paragraph(""))

        body.append(paragraph("Reports by Status", bold = true, size = 26))
        body.append(imageParagraph("rIdImg1", 1, images[0].width, images[0].height))

        body.append(paragraph("Reports per Week", bold = true, size = 26))
        body.append(imageParagraph("rIdImg2", 2, images[1].width, images[1].height))

        body.append(paragraph("Reports by Scope", bold = true, size = 26))
        body.append(imageParagraph("rIdImg3", 3, images[2].width, images[2].height))
        body.append(tableXml(listOf("Scope", "Count"), data.byScope.map { it.first.replaceFirstChar { c -> c.uppercase() } to it.second }))

        body.append(paragraph("Reports by Category", bold = true, size = 26))
        body.append(tableXml(listOf("Category", "Count"), data.byCategory))

        return """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"
xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing"
xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main"
xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture"
xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
<w:body>$body
<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1080" w:right="1080" w:bottom="1080" w:left="1080"/></w:sectPr>
</w:body></w:document>"""
    }
}

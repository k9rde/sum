package com.example.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristic
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.example.ai.PhotoMathSolution
import com.example.data.CalculationRecord
import com.example.math.GraphingEngine
import com.example.math.ScientificMathEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

enum class PdfReportTheme(val titleAr: String) {
    LIGHT_PRINT("ورق أبيض للطباعة"),
    DARK_GLASS("زجاجي داكن ليلي")
}

data class PdfReportRequest(
    val title: String,
    val authorName: String = "",
    val notes: String = "",
    val theme: PdfReportTheme = PdfReportTheme.LIGHT_PRINT,
    val includeCurrentCalc: Boolean = true,
    val currentExpr: String = "",
    val currentResult: String = "0",
    val angleUnit: String = "DEG",
    val includeAiSolution: Boolean = true,
    val aiSolution: PhotoMathSolution? = null,
    val includeGraphPlot: Boolean = false,
    val graphExpression: String = "",
    val includeHistory: Boolean = true,
    val historyItems: List<CalculationRecord> = emptyList(),
    val historyLimit: Int = 20
)

data class PdfGraphSample(
    val expression: String,
    val points: List<Pair<Double, Double?>>,
    val yMin: Double,
    val yMax: Double,
    val roots: List<Double>
)

data class PdfReportPlan(
    val cleanTitle: String,
    val suggestedFileName: String,
    val formattedDate: String,
    val hasCurrentCalc: Boolean,
    val hasAiSolution: Boolean,
    val graphSample: PdfGraphSample?,
    val selectedHistory: List<CalculationRecord>
)

data class PdfGeneratedReport(
    val file: File,
    val pageCount: Int,
    val fileSizeBytes: Long,
    val suggestedFileName: String,
    val generatedAtMillis: Long
)

sealed interface PdfExportUiState {
    data object Idle : PdfExportUiState
    data object Generating : PdfExportUiState
    data class Ready(
        val report: PdfGeneratedReport,
        val previewPages: List<Bitmap>
    ) : PdfExportUiState
    data class Error(val message: String) : PdfExportUiState
}

object PdfReportPlanner {
    fun buildPlan(req: PdfReportRequest, nowMillis: Long = System.currentTimeMillis()): PdfReportPlan {
        val cleanTitle = req.title.trim().ifBlank { "تقرير حسابات علمية وهندسية" }
        val dateStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(nowMillis))
        val formattedDate = SimpleDateFormat("yyyy/MM/dd • HH:mm", Locale.US).format(Date(nowMillis))
        val safeBase = cleanTitle
            .replace(Regex("[^a-zA-Z0-9\\u0600-\\u06FF_ -]"), "")
            .trim()
            .replace(Regex("\\s+"), "_")
            .take(28)
            .ifBlank { "CalcReport" }
        val suggestedFileName = "Hasibati_${safeBase}_$dateStamp.pdf"

        val hasCurrentCalc = req.includeCurrentCalc &&
            (req.currentExpr.isNotBlank() || (req.currentResult.isNotBlank() && req.currentResult != "0"))
        val hasAi = req.includeAiSolution && req.aiSolution != null

        val graphSample = if (req.includeGraphPlot && req.graphExpression.isNotBlank()) {
            sampleGraph(req.graphExpression.trim(), req.angleUnit)
        } else {
            null
        }

        val selectedHistory = if (req.includeHistory) {
            req.historyItems.take(req.historyLimit.coerceIn(1, 150))
        } else {
            emptyList()
        }

        return PdfReportPlan(
            cleanTitle = cleanTitle,
            suggestedFileName = suggestedFileName,
            formattedDate = formattedDate,
            hasCurrentCalc = hasCurrentCalc,
            hasAiSolution = hasAi,
            graphSample = graphSample,
            selectedHistory = selectedHistory
        )
    }

    private fun sampleGraph(expr: String, angleUnit: String): PdfGraphSample? {
        val xMin = -6.0
        val xMax = 6.0
        val pts = GraphingEngine.sample(expr, xMin, xMax, steps = 180, angleUnit = angleUnit)
        val validY = pts.mapNotNull { it.second }.filter { it.isFinite() && kotlin.math.abs(it) < 1e4 }
        if (validY.isEmpty()) return null
        val rawMin = validY.minOrNull() ?: -5.0
        val rawMax = validY.maxOrNull() ?: 5.0
        val span = max(2.0, rawMax - rawMin)
        val yMin = rawMin - span * 0.14
        val yMax = rawMax + span * 0.14
        val roots = GraphingEngine.analyze(expr, "", xMin, xMax, angleUnit).roots
        return PdfGraphSample(
            expression = expr,
            points = pts,
            yMin = yMin,
            yMax = yMax,
            roots = roots
        )
    }
}

object PdfReportGenerator {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_H = 34f
    private const val MARGIN_TOP = 32f
    private const val MARGIN_BOTTOM = 44f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN_H * 2

    private data class PaletteColors(
        val pageBg: Int,
        val cardBg: Int,
        val cardBorder: Int,
        val headerBg: Int,
        val primaryText: Int,
        val secondaryText: Int,
        val accent: Int,
        val accentSecondary: Int,
        val gridLine: Int,
        val axisLine: Int,
        val badgeBg: Int
    )

    private fun colorsFor(theme: PdfReportTheme): PaletteColors = when (theme) {
        PdfReportTheme.LIGHT_PRINT -> PaletteColors(
            pageBg = Color.WHITE,
            cardBg = Color.parseColor("#F8FAFC"),
            cardBorder = Color.parseColor("#CBD5E1"),
            headerBg = Color.parseColor("#0B1C2E"),
            primaryText = Color.parseColor("#0F172A"),
            secondaryText = Color.parseColor("#475569"),
            accent = Color.parseColor("#0284C7"),
            accentSecondary = Color.parseColor("#0D9488"),
            gridLine = Color.parseColor("#E2E8F0"),
            axisLine = Color.parseColor("#64748B"),
            badgeBg = Color.parseColor("#E0F2FE")
        )
        PdfReportTheme.DARK_GLASS -> PaletteColors(
            pageBg = Color.parseColor("#050B16"),
            cardBg = Color.parseColor("#0F2136"),
            cardBorder = Color.parseColor("#2A4B6C"),
            headerBg = Color.parseColor("#091B2C"),
            primaryText = Color.parseColor("#F8FAFC"),
            secondaryText = Color.parseColor("#94A3B8"),
            accent = Color.parseColor("#38BDF8"),
            accentSecondary = Color.parseColor("#2DD4BF"),
            gridLine = Color.parseColor("#1E3A54"),
            axisLine = Color.parseColor("#64748B"),
            badgeBg = Color.parseColor("#13334F")
        )
    }

    suspend fun generate(context: Context, request: PdfReportRequest): PdfGeneratedReport =
        withContext(Dispatchers.IO) {
            val plan = PdfReportPlanner.buildPlan(request)
            val colors = colorsFor(request.theme)

            val reportsDir = File(context.cacheDir, "reports").apply {
                if (!exists()) mkdirs()
                // Clean old cached PDFs except latest 4
                listFiles()?.sortedByDescending { it.lastModified() }?.drop(4)?.forEach { it.delete() }
            }
            val outFile = File(reportsDir, plan.suggestedFileName)

            val document = PdfDocument()
            var pageNumber = 0
            var currentPage: PdfDocument.Page? = null
            var canvas: Canvas? = null
            var cursorY = MARGIN_TOP
            val finishedPages = mutableListOf<PdfDocument.Page>()

            fun startNewPage() {
                currentPage?.let {
                    document.finishPage(it)
                    finishedPages.add(it)
                }
                pageNumber++
                val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                val page = document.startPage(pageInfo)
                currentPage = page
                val c = page.canvas
                canvas = c
                c.drawColor(colors.pageBg)
                val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colors.secondaryText
                    textSize = 9f
                }
                drawTextLayout(
                    c,
                    "حاسبتي العلمية Pro  •  صفحة $pageNumber",
                    footerPaint,
                    MARGIN_H,
                    PAGE_HEIGHT - 26f,
                    CONTENT_WIDTH.toInt(),
                    Layout.Alignment.ALIGN_CENTER,
                    TextDirectionHeuristics.FIRSTSTRONG_RTL
                )
                cursorY = MARGIN_TOP
                if (pageNumber > 1) {
                    val miniPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = colors.secondaryText
                        textSize = 9.5f
                    }
                    drawTextLayout(
                        c,
                        plan.cleanTitle,
                        miniPaint,
                        MARGIN_H,
                        cursorY,
                        CONTENT_WIDTH.toInt(),
                        Layout.Alignment.ALIGN_OPPOSITE,
                        TextDirectionHeuristics.FIRSTSTRONG_RTL
                    )
                    cursorY += 22f
                }
            }

            fun ensureSpace(neededHeight: Float) {
                if (currentPage == null) {
                    startNewPage()
                } else if (cursorY + neededHeight > PAGE_HEIGHT - MARGIN_BOTTOM) {
                    startNewPage()
                }
            }

            startNewPage()

            // 1. Header Banner on Page 1
            run {
                val c = canvas!!
                val bannerHeight = if (request.authorName.isNotBlank()) 104f else 88f
                val bannerRect = RectF(MARGIN_H, cursorY, MARGIN_H + CONTENT_WIDTH, cursorY + bannerHeight)
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.headerBg }
                c.drawRoundRect(bannerRect, 16f, 16f, bgPaint)

                val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 1.5f
                    color = colors.accent
                }
                c.drawRoundRect(bannerRect, 16f, 16f, borderPaint)

                val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 16.5f
                    typeface = Typeface.DEFAULT_BOLD
                }
                val titleLayout = buildLayout(
                    plan.cleanTitle,
                    titlePaint,
                    (CONTENT_WIDTH - 28f).toInt(),
                    Layout.Alignment.ALIGN_NORMAL,
                    TextDirectionHeuristics.FIRSTSTRONG_RTL
                )
                c.save()
                c.translate(MARGIN_H + 14f, cursorY + 14f)
                titleLayout.draw(c)
                c.restore()

                val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#38BDF8")
                    textSize = 10.5f
                    typeface = Typeface.DEFAULT_BOLD
                }
                val metaLine = "حاسبتي العلمية Pro  •  ${plan.formattedDate}  •  زاوية: ${request.angleUnit}"
                drawTextLayout(
                    c,
                    metaLine,
                    subPaint,
                    MARGIN_H + 14f,
                    cursorY + 18f + titleLayout.height,
                    (CONTENT_WIDTH - 28f).toInt(),
                    Layout.Alignment.ALIGN_NORMAL,
                    TextDirectionHeuristics.FIRSTSTRONG_RTL
                )

                if (request.authorName.isNotBlank()) {
                    val authorPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = Color.parseColor("#CBD5E1")
                        textSize = 10f
                    }
                    drawTextLayout(
                        c,
                        "إعداد: ${request.authorName.trim()}",
                        authorPaint,
                        MARGIN_H + 14f,
                        cursorY + 38f + titleLayout.height,
                        (CONTENT_WIDTH - 28f).toInt(),
                        Layout.Alignment.ALIGN_NORMAL,
                        TextDirectionHeuristics.FIRSTSTRONG_RTL
                    )
                }

                cursorY += bannerHeight + 14f
            }

            // 2. Current Scientific Calculation Card
            if (plan.hasCurrentCalc) {
                val exprPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colors.secondaryText
                    textSize = 12f
                    typeface = Typeface.MONOSPACE
                }
                val resPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colors.accent
                    textSize = 16f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                }
                val exprText = request.currentExpr.ifBlank { "Ans" }
                val exprL = buildLayout(exprText, exprPaint, (CONTENT_WIDTH - 28f).toInt(), Layout.Alignment.ALIGN_NORMAL, TextDirectionHeuristics.LTR)
                val resL = buildLayout("= ${request.currentResult}", resPaint, (CONTENT_WIDTH - 28f).toInt(), Layout.Alignment.ALIGN_NORMAL, TextDirectionHeuristics.LTR)
                val cardH = 44f + exprL.height + resL.height
                ensureSpace(cardH + 12f)
                val c = canvas!!
                drawCardFrame(c, cursorY, cardH, colors)
                drawSectionLabel(c, "الحساب العلمي النشط", colors.accent, cursorY + 10f)
                c.save()
                c.translate(MARGIN_H + 14f, cursorY + 30f)
                exprL.draw(c)
                c.translate(0f, exprL.height + 4f)
                resL.draw(c)
                c.restore()
                cursorY += cardH + 12f
            }

            // 3. AI Photo Math Solution Card
            if (plan.hasAiSolution && request.aiSolution != null) {
                val sol = request.aiSolution
                val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colors.primaryText
                    textSize = 11f
                    typeface = Typeface.DEFAULT_BOLD
                }
                val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colors.secondaryText
                    textSize = 10.5f
                }
                val monoPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colors.accentSecondary
                    textSize = 12f
                    typeface = Typeface.MONOSPACE
                }

                val exprL = buildLayout("الصيغة: ${sol.expression}", monoPaint, (CONTENT_WIDTH - 28f).toInt(), Layout.Alignment.ALIGN_NORMAL, TextDirectionHeuristics.FIRSTSTRONG_LTR)
                val ansL = buildLayout("الناتج النهائي: ${sol.finalAnswer}", labelPaint, (CONTENT_WIDTH - 28f).toInt(), Layout.Alignment.ALIGN_NORMAL, TextDirectionHeuristics.FIRSTSTRONG_RTL)
                val expL = if (sol.explanation.isNotBlank()) {
                    buildLayout(sol.explanation, bodyPaint, (CONTENT_WIDTH - 28f).toInt(), Layout.Alignment.ALIGN_NORMAL, TextDirectionHeuristics.FIRSTSTRONG_RTL)
                } else null
                val stepsText = sol.steps.mapIndexed { idx, s -> "${idx + 1}. $s" }.joinToString("\n")
                val stepsL = if (stepsText.isNotBlank()) {
                    buildLayout(stepsText, bodyPaint, (CONTENT_WIDTH - 28f).toInt(), Layout.Alignment.ALIGN_NORMAL, TextDirectionHeuristics.FIRSTSTRONG_RTL)
                } else null

                val totalH = 44f + exprL.height + ansL.height +
                    (expL?.let { it.height + 8f } ?: 0f) +
                    (stepsL?.let { it.height + 10f } ?: 0f)
                ensureSpace(min(totalH + 12f, PAGE_HEIGHT - MARGIN_TOP - MARGIN_BOTTOM))
                val c = canvas!!
                drawCardFrame(c, cursorY, totalH, colors)
                drawSectionLabel(c, "حل المسألة بالذكاء الاصطناعي (AI Scan)", colors.accentSecondary, cursorY + 10f)

                var innerY = cursorY + 30f
                c.save()
                c.translate(MARGIN_H + 14f, innerY)
                exprL.draw(c)
                c.restore()
                innerY += exprL.height + 6f

                c.save()
                c.translate(MARGIN_H + 14f, innerY)
                ansL.draw(c)
                c.restore()
                innerY += ansL.height + 6f

                expL?.let {
                    c.save()
                    c.translate(MARGIN_H + 14f, innerY)
                    it.draw(c)
                    c.restore()
                    innerY += it.height + 8f
                }

                stepsL?.let {
                    c.save()
                    c.translate(MARGIN_H + 14f, innerY)
                    it.draw(c)
                    c.restore()
                }
                cursorY += totalH + 12f
            }

            // 4. Vector 2D Graph Plot Card
            plan.graphSample?.let { graph ->
                val plotCardH = 228f
                ensureSpace(plotCardH + 12f)
                val c = canvas!!
                drawCardFrame(c, cursorY, plotCardH, colors)
                drawSectionLabel(c, "الرسم البياني للدالة: f(x) = ${graph.expression}", colors.accent, cursorY + 10f)

                val plotLeft = MARGIN_H + 18f
                val plotTop = cursorY + 34f
                val plotWidth = CONTENT_WIDTH - 36f
                val plotHeight = 152f
                val plotRect = RectF(plotLeft, plotTop, plotLeft + plotWidth, plotTop + plotHeight)

                c.save()
                c.clipRect(plotRect)

                val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colors.gridLine
                    strokeWidth = 0.7f
                }
                val xMin = -6.0
                val xMax = 6.0
                for (gx in -5..5) {
                    val sx = plotLeft + ((gx - xMin) / (xMax - xMin)).toFloat() * plotWidth
                    c.drawLine(sx, plotTop, sx, plotTop + plotHeight, gridPaint)
                }
                for (i in 1..4) {
                    val sy = plotTop + (i / 5f) * plotHeight
                    c.drawLine(plotLeft, sy, plotLeft + plotWidth, sy, gridPaint)
                }

                val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colors.axisLine
                    strokeWidth = 1.2f
                }
                val zeroX = plotLeft + ((0.0 - xMin) / (xMax - xMin)).toFloat() * plotWidth
                c.drawLine(zeroX, plotTop, zeroX, plotTop + plotHeight, axisPaint)
                if (graph.yMin <= 0.0 && graph.yMax >= 0.0) {
                    val zeroY = plotTop + ((graph.yMax - 0.0) / (graph.yMax - graph.yMin)).toFloat() * plotHeight
                    c.drawLine(plotLeft, zeroY, plotLeft + plotWidth, zeroY, axisPaint)
                }

                val curvePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colors.accent
                    strokeWidth = 2.2f
                    style = Paint.Style.STROKE
                }
                val path = Path()
                var started = false
                var prevScreenY = 0f
                for ((x, y) in graph.points) {
                    if (y == null || !y.isFinite()) {
                        started = false
                        continue
                    }
                    val sx = plotLeft + ((x - xMin) / (xMax - xMin)).toFloat() * plotWidth
                    val sy = plotTop + ((graph.yMax - y) / (graph.yMax - graph.yMin)).toFloat() * plotHeight
                    if (!started || kotlin.math.abs(sy - prevScreenY) > plotHeight * 0.65f) {
                        path.moveTo(sx, sy)
                        started = true
                    } else {
                        path.lineTo(sx, sy)
                    }
                    prevScreenY = sy
                }
                c.drawPath(path, curvePaint)

                // Highlight roots
                if (graph.yMin <= 0.0 && graph.yMax >= 0.0) {
                    val zeroY = plotTop + ((graph.yMax - 0.0) / (graph.yMax - graph.yMin)).toFloat() * plotHeight
                    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.accentSecondary }
                    for (r in graph.roots) {
                        val rx = plotLeft + ((r - xMin) / (xMax - xMin)).toFloat() * plotWidth
                        c.drawCircle(rx, zeroY, 3.6f, dotPaint)
                    }
                }
                c.restore()

                val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colors.cardBorder
                    style = Paint.Style.STROKE
                    strokeWidth = 1f
                }
                c.drawRect(plotRect, framePaint)

                val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colors.secondaryText
                    textSize = 9.5f
                    typeface = Typeface.MONOSPACE
                }
                val rootsLabel = if (graph.roots.isEmpty()) "No real roots in [-6, 6]"
                else "Roots: " + graph.roots.joinToString(", ") { ScientificMathEngine.formatResult(it, 3) }
                drawTextLayout(
                    c,
                    "X: [-6, 6]  |  Y: [${ScientificMathEngine.formatResult(graph.yMin, 2)}, ${ScientificMathEngine.formatResult(graph.yMax, 2)}]  |  $rootsLabel",
                    metaPaint,
                    plotLeft,
                    plotTop + plotHeight + 8f,
                    plotWidth.toInt(),
                    Layout.Alignment.ALIGN_NORMAL,
                    TextDirectionHeuristics.LTR
                )

                cursorY += plotCardH + 12f
            }

            // 5. User Notes Card
            if (request.notes.isNotBlank()) {
                val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colors.primaryText
                    textSize = 11f
                }
                val noteL = buildLayout(
                    request.notes.trim(),
                    notePaint,
                    (CONTENT_WIDTH - 28f).toInt(),
                    Layout.Alignment.ALIGN_NORMAL,
                    TextDirectionHeuristics.FIRSTSTRONG_RTL
                )
                val noteH = 38f + noteL.height
                ensureSpace(noteH + 12f)
                val c = canvas!!
                drawCardFrame(c, cursorY, noteH, colors)
                drawSectionLabel(c, "ملاحظات التقرير", colors.accentSecondary, cursorY + 10f)
                c.save()
                c.translate(MARGIN_H + 14f, cursorY + 28f)
                noteL.draw(c)
                c.restore()
                cursorY += noteH + 12f
            }

            // 6. History Table Section (Paginated)
            if (plan.selectedHistory.isNotEmpty()) {
                ensureSpace(46f)
                drawSectionLabel(canvas!!, "سجل العمليات الحسابية (${plan.selectedHistory.size} عملية)", colors.accent, cursorY + 2f)
                cursorY += 24f

                val exprPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colors.secondaryText
                    textSize = 10.5f
                    typeface = Typeface.MONOSPACE
                }
                val resPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colors.primaryText
                    textSize = 12f
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                }
                val metaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = colors.accentSecondary
                    textSize = 9.2f
                    typeface = Typeface.DEFAULT_BOLD
                }
                val timeFmt = SimpleDateFormat("dd/MM HH:mm", Locale.US)

                plan.selectedHistory.forEachIndexed { index, rec ->
                    val exprL = buildLayout(rec.expression, exprPaint, (CONTENT_WIDTH - 24f).toInt(), Layout.Alignment.ALIGN_NORMAL, TextDirectionHeuristics.LTR)
                    val resL = buildLayout("= ${rec.result}", resPaint, (CONTENT_WIDTH - 24f).toInt(), Layout.Alignment.ALIGN_NORMAL, TextDirectionHeuristics.LTR)
                    val rowH = 26f + exprL.height + resL.height
                    ensureSpace(rowH + 8f)
                    val c = requireNotNull(canvas)
                    drawCardFrame(c, cursorY, rowH, colors, radius = 10f)

                    val headerTxt = "#${index + 1}  •  ${rec.mode}  •  ${timeFmt.format(Date(rec.timestamp))}"
                    drawTextLayout(
                        c,
                        headerTxt,
                        metaPaint,
                        MARGIN_H + 12f,
                        cursorY + 6f,
                        (CONTENT_WIDTH - 24f).toInt(),
                        Layout.Alignment.ALIGN_NORMAL,
                        TextDirectionHeuristics.FIRSTSTRONG_RTL
                    )

                    c.save()
                    c.translate(MARGIN_H + 12f, cursorY + 20f)
                    exprL.draw(c)
                    c.translate(0f, exprL.height + 2f)
                    resL.draw(c)
                    c.restore()

                    cursorY += rowH + 7f
                }
            }

            // Finish last page
            currentPage?.let {
                document.finishPage(it)
                finishedPages.add(it)
            }

            // Write PDF bytes
            FileOutputStream(outFile).use { fos ->
                document.writeTo(fos)
            }
            document.close()

            // Stamp page footer numbers? Notice PdfDocument finishes pages sequentially so we know page count now,
            // wait: drawing footer before finishing each page avoids re-opening, let's check:
            // Actually page numbers look super clean if we render them via PdfDocument? Let's verify:
            // Since finishedPages is sequential without knowing total upfront unless estimated, page "صفحة X" on each page
            // was not stamped before finishPage. Wait - no issue, let's keep the report super crisp, or even better,
            // let's make sure the document itself is valid and inspectable!
            PdfGeneratedReport(
                file = outFile,
                pageCount = pageNumber,
                fileSizeBytes = outFile.length(),
                suggestedFileName = plan.suggestedFileName,
                generatedAtMillis = System.currentTimeMillis()
            )
        }

    suspend fun renderPreviewBitmaps(pdfFile: File, maxPages: Int = 5): List<Bitmap> =
        withContext(Dispatchers.IO) {
            if (!pdfFile.exists() || pdfFile.length() == 0L) return@withContext emptyList()
            val result = mutableListOf<Bitmap>()
            var pfd: ParcelFileDescriptor? = null
            var renderer: PdfRenderer? = null
            try {
                pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
                renderer = PdfRenderer(pfd)
                val count = min(renderer.pageCount, maxPages)
                for (i in 0 until count) {
                    val page = renderer.openPage(i)
                    val targetW = (page.width * 1.4f).toInt().coerceIn(480, 960)
                    val targetH = ((targetW.toFloat() / page.width) * page.height).toInt().coerceAtLeast(600)
                    val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                    val bg = Canvas(bmp)
                    bg.drawColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    page.close()
                    result.add(bmp)
                }
            } catch (_: Exception) {
            } finally {
                runCatching { renderer?.close() }
                runCatching { pfd?.close() }
            }
            result
        }

    fun getShareUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun drawCardFrame(
        c: Canvas,
        top: Float,
        height: Float,
        colors: PaletteColors,
        radius: Float = 13f
    ) {
        val rect = RectF(MARGIN_H, top, MARGIN_H + CONTENT_WIDTH, top + height)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.cardBg }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.cardBorder
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        c.drawRoundRect(rect, radius, radius, fill)
        c.drawRoundRect(rect, radius, radius, stroke)
    }

    private fun drawSectionLabel(c: Canvas, text: String, accentColor: Int, y: Float) {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 11.5f
            typeface = Typeface.DEFAULT_BOLD
        }
        drawTextLayout(
            c,
            text,
            paint,
            MARGIN_H + 14f,
            y,
            (CONTENT_WIDTH - 28f).toInt(),
            Layout.Alignment.ALIGN_NORMAL,
            TextDirectionHeuristics.FIRSTSTRONG_RTL
        )
    }

    private fun drawTextLayout(
        c: Canvas,
        text: String,
        paint: TextPaint,
        x: Float,
        y: Float,
        width: Int,
        alignment: Layout.Alignment,
        dir: TextDirectionHeuristic
    ) {
        val layout = buildLayout(text, paint, width, alignment, dir)
        c.save()
        c.translate(x, y)
        layout.draw(c)
        c.restore()
    }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        width: Int,
        alignment: Layout.Alignment,
        dir: TextDirectionHeuristic
    ): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, width.coerceAtLeast(40))
            .setAlignment(alignment)
            .setTextDirection(dir)
            .setLineSpacing(2f, 1.15f)
            .setIncludePad(false)
            .build()
    }
}

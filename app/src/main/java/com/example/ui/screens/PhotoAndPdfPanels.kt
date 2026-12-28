package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.PhotoMathUiState
import com.example.export.PdfExportUiState
import com.example.export.PdfReportGenerator
import com.example.export.PdfReportRequest
import com.example.export.PdfReportTheme
import com.example.ui.CalculatorViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.GlowingGradientButton
import com.example.ui.components.LiquidGlassSwitch
import com.example.ui.components.SkeletonShimmerCard
import com.example.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Composable
fun PhotoSolvePanel(
    viewModel: CalculatorViewModel,
    glassOpacity: Float
) {
    val palette = LocalGlassPalette.current
    val context = LocalContext.current
    val scanState by viewModel.photoMathState.collectAsState()
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var editableExpr by remember { mutableStateOf("") }

    LaunchedEffect(scanState) {
        if (scanState is PhotoMathUiState.Success) {
            editableExpr = (scanState as PhotoMathUiState.Success).solution.expression
        }
    }

    val scope = rememberCoroutineScope()

    // Zero-permission Photo Picker (Google Play Policy compliant) with downsampling for fast low-RAM OCR
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    decodeSampledBitmap(context, uri, maxDimPx = 1600)
                }
                if (decoded != null) {
                    previewBitmap = decoded
                    viewModel.solveMathFromPhoto(decoded)
                } else {
                    viewModel.showToast("تعذر فتح الصورة المختارة. جرّب صورة أخرى.")
                }
            }
        }
    }

    // System Camera Capture Preview (no CAMERA permission required in manifest)
    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bmp ->
        if (bmp != null) {
            previewBitmap = bmp
            viewModel.solveMathFromPhoto(bmp)
        }
    }

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        Text(
            text = "مسح وحل المعادلات بالصور (أوفلاين 100%)",
            color = palette.primaryAccent,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "يعمل محلياً على جهازك بالكامل عبر التعرف الضوئي بدون إنترنت أو أي API",
            color = TextSecondary,
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlowingGradientButton(
                text = "اختر صورة",
                icon = Icons.Filled.PhotoLibrary,
                modifier = Modifier
                    .weight(1f)
                    .testTag("photo_pick_button"),
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            )
            GlowingGradientButton(
                text = "كاميرا",
                icon = Icons.Filled.PhotoCamera,
                modifier = Modifier
                    .weight(1f)
                    .testTag("photo_camera_button"),
                onClick = { cameraPreviewLauncher.launch(null) }
            )
        }

        previewBitmap?.let { bmp ->
            Spacer(modifier = Modifier.height(10.dp))
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "صورة المسألة المحددة",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 160.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.35f))
                    .border(1.dp, palette.primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = { viewModel.solveMathFromPhoto(bmp) },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null, tint = palette.secondaryAccent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("إعادة قراءة الصورة", color = palette.secondaryAccent, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text("الصيغة المقروءة / التعديل اليدوي:", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                GlassInputField(
                    value = editableExpr,
                    onValueChange = { editableExpr = it },
                    label = "مثال: x^2 - 5x + 6 = 0 أو 25*4",
                    modifier = Modifier
                        .weight(1f)
                        .testTag("photo_editable_expr")
                )
            }
            GlowingGradientButton(
                text = "حل",
                icon = Icons.Filled.AutoAwesome,
                enabled = editableExpr.isNotBlank(),
                modifier = Modifier.testTag("photo_solve_edit_button"),
                onClick = {
                    val lines = (scanState as? PhotoMathUiState.Success)?.solution?.detectedLines ?: emptyList()
                    viewModel.solveManualScannedExpression(editableExpr, lines)
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        when (val st = scanState) {
            PhotoMathUiState.Idle -> {
                Text(
                    text = "بانتظار اختيار صورة أو إدخال معادلة مباشرة للحساب الفوري أوفلاين.",
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            PhotoMathUiState.Loading -> {
                SkeletonShimmerCard(
                    statusLabel = "جاري قراءة المعادلة محلياً وحلها...",
                    lines = 3
                )
            }
            is PhotoMathUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(KeyDangerBg)
                        .border(1.dp, KeyDangerText.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text(st.message, color = KeyDangerText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
            }
            is PhotoMathUiState.Success -> {
                val sol = st.solution
                if (sol.detectedLines.size > 1) {
                    Text("معادلات أخرى مكتشفة في الصورة:", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        sol.detectedLines.forEach { line ->
                            val sel = line == sol.expression
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) palette.primaryAccent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, if (sel) palette.primaryAccent else Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier.clickable {
                                    editableExpr = line
                                    viewModel.solveManualScannedExpression(line, sol.detectedLines)
                                }
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = line,
                                        color = if (sel) palette.primaryAccent else TextPrimary,
                                        fontFamily = MonoFontFamily,
                                        fontSize = 11.5.sp,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.primaryAccent.copy(alpha = 0.10f))
                        .border(1.dp, palette.primaryAccent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("الصيغة المقروءة:", color = palette.secondaryAccent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(sol.expression, color = TextPrimary, fontFamily = MonoFontFamily, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("النتيجة النهائية:", color = palette.primaryAccent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(sol.finalAnswer, color = Color.White, fontFamily = MonoFontFamily, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    if (sol.explanation.isNotBlank()) {
                        Text(sol.explanation, color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                    }
                    if (sol.steps.isNotEmpty()) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                        Text("خطوات الحل التفصيلية:", color = palette.secondaryAccent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        sol.steps.forEachIndexed { idx, step ->
                            Text("${idx + 1}. $step", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    GlowingGradientButton(
                        text = "نقل الصيغة إلى الحاسبة العلمية",
                        icon = Icons.Filled.Calculate,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { viewModel.insertConstant(sol.expression) }
                    )
                }
            }
        }
    }
}

@Composable
fun PdfExportPanel(
    viewModel: CalculatorViewModel,
    glassOpacity: Float
) {
    val palette = LocalGlassPalette.current
    val context = LocalContext.current

    val expression by viewModel.expression.collectAsState()
    val result by viewModel.result.collectAsState()
    val angleUnit by viewModel.angleUnit.collectAsState()
    val history by viewModel.history.collectAsState()
    val graphInitExpr by viewModel.graphInitExpr.collectAsState()
    val photoMathState by viewModel.photoMathState.collectAsState()
    val pdfState by viewModel.pdfExportState.collectAsState()

    val aiSolution = (photoMathState as? PhotoMathUiState.Success)?.solution

    var reportTitle by remember { mutableStateOf("تقرير حسابات علمية وهندسية") }
    var authorName by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var selectedTheme by remember { mutableStateOf(PdfReportTheme.LIGHT_PRINT) }
    var includeCurrent by remember { mutableStateOf(true) }
    var includeAi by remember(aiSolution) { mutableStateOf(aiSolution != null) }
    var includeGraph by remember { mutableStateOf(true) }
    var graphExpr by remember(graphInitExpr) { mutableStateOf(graphInitExpr.ifBlank { "x^2 - 4" }) }
    var includeHistory by remember { mutableStateOf(true) }
    var historyLimit by remember { mutableIntStateOf(20) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val ready = pdfState as? PdfExportUiState.Ready
        if (uri != null && ready != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    ready.report.file.inputStream().use { input ->
                        input.copyTo(out)
                    }
                }
                statusMessage = "تم حفظ ملف PDF في جهازك بنجاح"
            }.onFailure { err ->
                statusMessage = "تعذر الحفظ: ${err.localizedMessage ?: "خطأ غير متوقع"}"
            }
        }
    }

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "تصدير التقارير والرسوم (PDF Pro)",
                    color = palette.primaryAccent,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "إنشاء ملف PDF احترافي شامل للمعادلات والرسوم وخطوات الحل",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Icon(
                imageVector = Icons.Filled.PictureAsPdf,
                contentDescription = null,
                tint = palette.secondaryAccent,
                modifier = Modifier.size(28.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        GlassInputField(
            value = reportTitle,
            onValueChange = { reportTitle = it },
            label = "عنوان التقرير",
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pdf_title_input")
        )
        Spacer(modifier = Modifier.height(8.dp))
        GlassInputField(
            value = authorName,
            onValueChange = { authorName = it },
            label = "اسم الطالب أو المهندس (اختياري)",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        GlassInputField(
            value = notesText,
            onValueChange = { notesText = it },
            label = "ملاحظات أو استنتاجات إضافية (اختياري)",
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))
        Text("نمط صفحات PDF:", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PdfReportTheme.entries.forEach { theme ->
                val sel = theme == selectedTheme
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (sel) palette.primaryAccent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(1.2.dp, if (sel) palette.primaryAccent else Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 46.dp)
                        .clickable { selectedTheme = theme }
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                        Text(
                            text = theme.titleAr,
                            color = if (sel) palette.primaryAccent else TextPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PdfOptionToggleRow(
                title = "الحساب العلمي الحالي",
                subtitle = if (expression.isNotBlank()) "$expression = $result" else "النتيجة الحالية: $result",
                checked = includeCurrent,
                onCheckedChange = { includeCurrent = it }
            )
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            PdfOptionToggleRow(
                title = "حل المسألة الممسوحة بالصور (Scan)",
                subtitle = aiSolution?.expression ?: "لا يوجد مسح ضوئي حالي",
                checked = includeAi && aiSolution != null,
                enabled = aiSolution != null,
                onCheckedChange = { includeAi = it }
            )
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            PdfOptionToggleRow(
                title = "تضمين رسم بياني 2D للدالة",
                subtitle = "يرسم المحاور والجذور ومنحنى الدالة بدقة متجهة",
                checked = includeGraph,
                onCheckedChange = { includeGraph = it }
            )
            if (includeGraph) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    GlassInputField(
                        value = graphExpr,
                        onValueChange = { graphExpr = it },
                        label = "f(x) للرسم داخل PDF",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
            PdfOptionToggleRow(
                title = "سجل العمليات الحسابية (${history.size})",
                subtitle = "تضمين أحدث العمليات في جدول منظم",
                checked = includeHistory,
                enabled = history.isNotEmpty(),
                onCheckedChange = { includeHistory = it }
            )
            if (includeHistory && history.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(10 to "آخر 10", 20 to "آخر 20", 50 to "آخر 50", 150 to "الكل (${history.size})").forEach { (lim, lbl) ->
                        val sel = historyLimit == lim
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) palette.secondaryAccent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.05f),
                            border = BorderStroke(1.dp, if (sel) palette.secondaryAccent else Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.clickable { historyLimit = lim }
                        ) {
                            Text(
                                text = lbl,
                                color = if (sel) palette.secondaryAccent else TextPrimary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        GlowingGradientButton(
            text = "إنشاء ومعاينة التقرير PDF",
            icon = Icons.Filled.PictureAsPdf,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pdf_generate_button"),
            onClick = {
                statusMessage = null
                viewModel.generatePdfReport(
                    PdfReportRequest(
                        title = reportTitle,
                        authorName = authorName,
                        notes = notesText,
                        theme = selectedTheme,
                        includeCurrentCalc = includeCurrent,
                        currentExpr = expression,
                        currentResult = result,
                        angleUnit = angleUnit,
                        includeAiSolution = includeAi,
                        aiSolution = aiSolution,
                        includeGraphPlot = includeGraph,
                        graphExpression = graphExpr,
                        includeHistory = includeHistory,
                        historyItems = history,
                        historyLimit = historyLimit
                    )
                )
            }
        )

        statusMessage?.let { msg ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = msg,
                color = palette.secondaryAccent,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        when (val st = pdfState) {
            PdfExportUiState.Idle -> {
                Text(
                    text = "اضغط على زر الإنشاء لمعاينة صفحات التقرير وحفظها أو مشاركتها.",
                    color = TextMuted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            PdfExportUiState.Generating -> {
                SkeletonShimmerCard(
                    statusLabel = "جاري تنسيق صفحات PDF والرسوم البيانية...",
                    lines = 3
                )
            }
            is PdfExportUiState.Error -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(KeyDangerBg)
                        .border(1.dp, KeyDangerText.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text(st.message, color = KeyDangerText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
            }
            is PdfExportUiState.Ready -> {
                val rep = st.report
                val sizeKb = (rep.fileSizeBytes / 1024.0).coerceAtLeast(1.0)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.primaryAccent.copy(alpha = 0.10f))
                        .border(1.dp, palette.primaryAccent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "التقرير جاهز (${rep.pageCount} صفحة)",
                            color = palette.secondaryAccent,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.primaryAccent.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = String.format(java.util.Locale.US, "%.1f KB", sizeKb),
                                color = palette.primaryAccent,
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (st.previewPages.isNotEmpty()) {
                        Text("معاينة مباشرة للصفحات:", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            st.previewPages.forEachIndexed { idx, bmp ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "معاينة صفحة ${idx + 1}",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .width(190.dp)
                                            .aspectRatio(595f / 842f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(1.dp, palette.primaryAccent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                    )
                                    Text(
                                        text = "صفحة ${idx + 1}",
                                        color = TextSecondary,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlowingGradientButton(
                            text = "حفظ PDF",
                            icon = Icons.Filled.SaveAlt,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pdf_save_button"),
                            onClick = { savePdfLauncher.launch(rep.suggestedFileName) }
                        )
                        GlowingGradientButton(
                            text = "مشاركة",
                            icon = Icons.Filled.Share,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pdf_share_button"),
                            onClick = {
                                runCatching {
                                    val uri = PdfReportGenerator.getShareUri(context, rep.file)
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/pdf"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        putExtra(Intent.EXTRA_SUBJECT, reportTitle)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "مشاركة التقرير PDF"))
                                }.onFailure {
                                    statusMessage = "تعذر فتح قائمة المشاركة"
                                }
                            }
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            runCatching {
                                printPdfFile(context, rep.file, reportTitle.ifBlank { "Hasibati Report" })
                            }.onFailure {
                                statusMessage = "تعذر بدء خدمة الطباعة على هذا الجهاز"
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("pdf_print_button")
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, tint = palette.secondaryAccent, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("طباعة التقرير أو حفظ عبر الطابعة", color = palette.secondaryAccent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfOptionToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (enabled) TextPrimary else TextMuted,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = TextSecondary,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        LiquidGlassSwitch(
            checked = checked,
            onCheckedChange = { if (enabled) onCheckedChange(it) }
        )
    }
}

private fun printPdfFile(context: Context, file: File, jobName: String) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val adapter = object : PrintDocumentAdapter() {
        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder(file.name)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>?,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onWriteCancelled()
                return
            }
            try {
                file.inputStream().use { input ->
                    FileOutputStream(destination.fileDescriptor).use { output ->
                        input.copyTo(output)
                    }
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.localizedMessage)
            }
        }
    }
    printManager.print(jobName, adapter, null)
}

/**
 * Decodes a user-selected photo downsampled to at most [maxDimPx] on its longest edge,
 * preventing OOM crashes and speeding up offline OCR on high-megapixel phone cameras.
 */
private fun decodeSampledBitmap(
    context: Context,
    uri: Uri,
    maxDimPx: Int = 1600
): Bitmap? = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val src = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val w = info.size.width
            val h = info.size.height
            val longest = maxOf(w, h)
            if (longest > maxDimPx && longest > 0) {
                val scale = maxDimPx.toFloat() / longest.toFloat()
                decoder.setTargetSize(
                    (w * scale).toInt().coerceAtLeast(1),
                    (h * scale).toInt().coerceAtLeast(1)
                )
            }
        }
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        var sample = 1
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        while (longest / sample > maxDimPx) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        }
    }
}.onFailure { err ->
    Log.w("PhotoSolvePanel", "Failed to decode photo URI", err)
}.getOrNull()

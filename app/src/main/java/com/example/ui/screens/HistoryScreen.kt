package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.CircleShape
import com.example.data.CalculationRecord
import com.example.ui.CalculatorViewModel
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassKeySurface
import com.example.ui.components.GlowingGradientButton
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class HistoryModeFilter(val labelAr: String) {
    ALL("الكل"),
    SCIENTIFIC("علمي"),
    SCAN("مسح بالصور"),
    GRAPH("رسم"),
    OTHER("أخرى")
}

private fun matchesModeFilter(mode: String, filter: HistoryModeFilter): Boolean = when (filter) {
    HistoryModeFilter.ALL -> true
    HistoryModeFilter.SCIENTIFIC -> mode.contains("Casio", ignoreCase = true) || mode.contains("علمي") || mode.contains("HP", ignoreCase = true)
    HistoryModeFilter.SCAN -> mode.contains("مسح") || mode.contains("صور") || mode.contains("SCAN", ignoreCase = true)
    HistoryModeFilter.GRAPH -> mode.contains("رسم") || mode.contains("GRAPH", ignoreCase = true) || mode.contains("3D", ignoreCase = true)
    HistoryModeFilter.OTHER -> !matchesModeFilter(mode, HistoryModeFilter.SCIENTIFIC) &&
        !matchesModeFilter(mode, HistoryModeFilter.SCAN) &&
        !matchesModeFilter(mode, HistoryModeFilter.GRAPH)
}

@Composable
fun HistoryScreen(
    viewModel: CalculatorViewModel
) {
    val history by viewModel.history.collectAsState()
    val glassOpacity by viewModel.glassOpacity.collectAsState()
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(HistoryModeFilter.ALL) }
    var visibleCount by remember { mutableIntStateOf(30) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var pasteText by remember { mutableStateOf("") }

    LaunchedEffect(searchQuery) {
        if (searchQuery.isEmpty()) {
            debouncedQuery = ""
        } else {
            delay(140L)
            debouncedQuery = searchQuery.trim()
        }
        visibleCount = 30
    }

    LaunchedEffect(selectedFilter) {
        visibleCount = 30
    }

    val importFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (content != null) {
                val count = viewModel.importHistory(content)
                val msg = if (count > 0) "تم استيراد $count عملية بنجاح" else "تنسيق الملف غير صالح"
                statusBanner = msg
                viewModel.showToast(msg)
            } else {
                val msg = "تعذر قراءة الملف المحدد"
                statusBanner = msg
                viewModel.showToast(msg)
            }
        }
    }

    val filtered by remember(history, debouncedQuery, selectedFilter) {
        derivedStateOf {
            history.filter { item ->
                val matchesFilter = matchesModeFilter(item.mode, selectedFilter)
                if (!matchesFilter) return@filter false
                if (debouncedQuery.isBlank()) true
                else item.expression.contains(debouncedQuery, ignoreCase = true) ||
                    item.result.contains(debouncedQuery, ignoreCase = true) ||
                    item.mode.contains(debouncedQuery, ignoreCase = true)
            }
        }
    }

    val pagedItems by remember(filtered, visibleCount) {
        derivedStateOf { filtered.take(visibleCount) }
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = Color(0xFF0B1C2E),
            titleContentColor = CyanAccent,
            textContentColor = TextPrimary,
            title = { Text("استيراد السجل (JSON / CSV)", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "اختر ملف JSON أو CSV من جهازك أو الصق المحتوى أدناه:",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedButton(
                        onClick = {
                            showImportDialog = false
                            importFileLauncher.launch(arrayOf("application/json", "text/csv", "text/*"))
                        },
                        border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = CyanAccent)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("اختيار ملف من الجهاز", color = CyanAccent)
                    }
                    OutlinedTextField(
                        value = pasteText,
                        onValueChange = { pasteText = it },
                        label = { Text("أو الصق نص JSON / CSV هنا") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                GlowingGradientButton(
                    text = "استيراد",
                    onClick = {
                        val count = viewModel.importHistory(pasteText)
                        statusBanner = if (count > 0) "تم استيراد $count عملية بنجاح" else "لم يتم العثور على بيانات صالحة"
                        pasteText = ""
                        showImportDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("إلغاء", color = TextSecondary)
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(top = 10.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0D243A))
                            .border(1.5.dp, CyanAccent, CircleShape)
                            .clickable { viewModel.selectTab("settings") }
                            .testTag("history_back_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "العودة للإعدادات",
                            tint = Color.White,
                            modifier = Modifier.size(25.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "سجل العمليات",
                            color = TextPrimary,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.semantics { heading() }
                        )
                    Text(
                        text = "اضغط على أي عملية لإعادتها للحاسبة",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            if (history.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = KeyDangerBg,
                    border = BorderStroke(1.dp, KeyDangerText.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .clickable {
                            viewModel.clearHistory()
                            statusBanner = "تم مسح السجل بالكامل"
                        }
                        .testTag("clear_history_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.DeleteSweep, contentDescription = "مسح الكل", tint = KeyDangerText, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مسح الكل", color = KeyDangerText, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Search Box
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("ابحث في التعبيرات أو النتائج...", color = TextSecondary) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = "بحث", tint = Color.White, modifier = Modifier.size(22.dp)) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "مسح البحث", tint = TextSecondary)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CyanAccent,
                unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                focusedContainerColor = Color.White.copy(alpha = 0.06f),
                unfocusedContainerColor = Color.White.copy(alpha = 0.04f),
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = CyanAccent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("history_search_input")
        )

        // Mode Filter Chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HistoryModeFilter.entries.forEach { filter ->
                val selected = filter == selectedFilter
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) CyanAccent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
                    border = BorderStroke(
                        1.dp,
                        if (selected) CyanAccent else Color.White.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedFilter = filter }
                        .testTag("history_filter_${filter.name.lowercase()}")
                ) {
                    Text(
                        text = filter.labelAr,
                        color = if (selected) CyanAccent else TextPrimary,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Export / Import Action Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HistoryActionPill(
                label = "تصدير JSON",
                icon = Icons.Filled.Code,
                glassOpacity = glassOpacity,
                modifier = Modifier.weight(1f).testTag("export_json_button")
            ) {
                val json = viewModel.exportJson()
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    putExtra(Intent.EXTRA_TEXT, json)
                    type = "application/json"
                }
                runCatching {
                    context.startActivity(Intent.createChooser(sendIntent, "تصدير السجل (JSON)"))
                }.onFailure {
                    statusBanner = "لا يوجد تطبيق متاح لمشاركة الملف"
                }
            }
            HistoryActionPill(
                label = "تصدير CSV",
                icon = Icons.Filled.Description,
                glassOpacity = glassOpacity,
                modifier = Modifier.weight(1f).testTag("export_csv_button")
            ) {
                val csv = viewModel.exportCsv()
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    putExtra(Intent.EXTRA_TEXT, csv)
                    type = "text/csv"
                }
                runCatching {
                    context.startActivity(Intent.createChooser(sendIntent, "تصدير السجل (CSV)"))
                }.onFailure {
                    statusBanner = "لا يوجد تطبيق متاح لمشاركة الملف"
                }
            }
            HistoryActionPill(
                label = "تصدير PDF",
                icon = Icons.Filled.PictureAsPdf,
                glassOpacity = glassOpacity,
                accent = CyanAccent,
                modifier = Modifier.weight(1f).testTag("export_pdf_button")
            ) {
                viewModel.openPdfExportFromHistory()
            }
            HistoryActionPill(
                label = "استيراد",
                icon = Icons.Filled.UploadFile,
                glassOpacity = glassOpacity,
                accent = TealAccent,
                modifier = Modifier.weight(0.9f).testTag("import_history_button")
            ) {
                showImportDialog = true
            }
        }

        statusBanner?.let { msg ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(TealAccent.copy(alpha = 0.14f))
                    .border(1.dp, TealAccent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    msg,
                    color = TealAccent,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { statusBanner = null },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "إغلاق",
                        tint = TealAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(0.9f),
                    opacity = glassOpacity
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = CyanAccent,
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (debouncedQuery.isEmpty() && selectedFilter == HistoryModeFilter.ALL) {
                                "لا توجد عمليات محفوظة بعد"
                            } else {
                                "لا توجد نتائج مطابقة"
                            },
                            color = TextPrimary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (debouncedQuery.isEmpty() && selectedFilter == HistoryModeFilter.ALL) {
                                "ستظهر جميع حساباتك العلمية هنا تلقائياً"
                            } else {
                                "جرّب كلمة بحث أخرى أو غيّر عامل التصفية"
                            },
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        if (debouncedQuery.isNotEmpty() || selectedFilter != HistoryModeFilter.ALL) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    searchQuery = ""
                                    debouncedQuery = ""
                                    selectedFilter = HistoryModeFilter.ALL
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.55f)),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("عرض الكل", color = CyanAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(pagedItems, key = { it.id }) { item ->
                    HistoryRecordCard(
                        item = item,
                        glassOpacity = glassOpacity,
                        onReuse = { viewModel.reuseFromHistory(item) },
                        onDelete = { viewModel.deleteRecord(item.id) }
                    )
                }
                if (filtered.size > pagedItems.size) {
                    item(key = "load_more_footer") {
                        OutlinedButton(
                            onClick = { visibleCount += 30 },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("history_load_more_button")
                        ) {
                            Text(
                                text = "عرض المزيد (${filtered.size - pagedItems.size} عملية إضافية)",
                                color = CyanAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun HistoryActionPill(
    label: String,
    icon: ImageVector,
    glassOpacity: Float,
    accent: Color = CyanAccent,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassKeySurface(
        onClick = onClick,
        opacity = glassOpacity,
        tint = accent,
        borderColor = accent.copy(alpha = 0.35f),
        cornerRadius = 14.dp,
        modifier = modifier.heightIn(min = 44.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(5.dp))
            Text(label, color = TextPrimary, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
private fun HistoryRecordCard(
    item: CalculationRecord,
    glassOpacity: Float,
    onReuse: () -> Unit,
    onDelete: () -> Unit
) {
    val timeText = remember(item.timestamp) {
        SimpleDateFormat("HH:mm • dd/MM", Locale.US).format(Date(item.timestamp))
    }
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onReuse),
        opacity = glassOpacity,
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CyanAccent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = item.mode,
                        color = CyanAccent,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = timeText,
                    color = TextMuted,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "حذف",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                text = item.expression,
                color = TextSecondary,
                fontFamily = MonoFontFamily,
                fontSize = 15.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "= ${item.result}",
                color = TextPrimary,
                fontFamily = MonoFontFamily,
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.End
            )
        }
    }
}

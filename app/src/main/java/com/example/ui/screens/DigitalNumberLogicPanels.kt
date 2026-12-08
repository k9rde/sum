package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.math.*
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassKeySurface
import com.example.ui.components.GlowingGradientButton
import com.example.ui.theme.*

@Composable
fun DigitalLogicPanel(
    glassOpacity: Float,
    onResult: (String, String, String) -> Unit
) {
    val palette = LocalGlassPalette.current
    var tab by remember { mutableStateOf("radix") } // radix, logic, kmap

    // Tab 1: Comprehensive Digital Radix & Encoding Converter
    var sourceBase by remember { mutableIntStateOf(2) }
    var rawInput by remember { mutableStateOf("10110101") }
    var bitWidth by remember { mutableIntStateOf(16) }
    var signedMode by remember { mutableStateOf(false) }
    var asciiText by remember { mutableStateOf("SUM") }
    var floatInput by remember { mutableStateOf("3.5") }

    val conv = remember(rawInput, sourceBase, bitWidth, signedMode) {
        DigitalRadixEngine.convertAll(rawInput, sourceBase, bitWidth, signedMode)
    }

    // Tab 2: Boolean Truth Table
    var boolExpr by remember { mutableStateOf("(A & B) | !C") }
    var logicVars by remember { mutableIntStateOf(3) }
    val truthRows = remember(boolExpr, logicVars) {
        KarnaughEngine.evaluateTruthTable(boolExpr, logicVars)
    }

    // Tab 3: K-Map Simplifier (2, 3, 4 variables)
    var kVars by remember { mutableIntStateOf(4) }
    val cellStates = remember(kVars) {
        mutableStateMapOf<Int, Int>().apply {
            put(0, 1); put(1, 1); put(4, 1); put(5, 1); put(10, 2)
        }
    }

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        SegmentPillRow(
            items = listOf(
                "radix" to "تحويل الأنظمة الشامل",
                "logic" to "بوابات المنطق",
                "kmap" to "خرائط كارنوف K-Map"
            ),
            selectedKey = tab,
            onSelect = { tab = it }
        )
        Spacer(modifier = Modifier.height(12.dp))

        when (tab) {
            "radix" -> {
                Text(
                    text = "محول BIN ↔ HEX ↔ OCT ↔ DEC + BCD + Gray + الكسور الثنائية + ASCII",
                    color = palette.primaryAccent,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Source Base Selector
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2 to "BIN (2)", 16 to "HEX (16)", 8 to "OCT (8)", 10 to "DEC (10)").forEach { (b, lbl) ->
                            val sel = sourceBase == b
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (sel) palette.primaryAccent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.05f),
                                border = BorderStroke(1.dp, if (sel) palette.primaryAccent else Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        sourceBase = b
                                        rawInput = when (b) {
                                            2 -> "10110101"
                                            16 -> "B5"
                                            8 -> "265"
                                            else -> "181"
                                        }
                                    }
                            ) {
                                Text(
                                    text = lbl,
                                    color = if (sel) palette.primaryAccent else TextPrimary,
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    GlassInputField(
                        value = rawInput,
                        onValueChange = { rawInput = it },
                        label = "أدخل الرقم (يدعم الكسور مثل 101.11 أو FF.C)",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("digital_radix_input")
                    )

                    Spacer(modifier = Modifier.height(6.dp))
                    // Quick Test Presets
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple("10110101", 2, "BIN B5"),
                            Triple("101.11", 2, "كسر ثنائي 101.11"),
                            Triple("FF.C", 16, "كسر HEX FF.C"),
                            Triple("111100001010", 2, "12-bit F0A")
                        ).forEach { (sample, base, label) ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier.clickable {
                                    sourceBase = base
                                    rawInput = sample
                                }
                            ) {
                                Text(
                                    text = label,
                                    color = KeyTealText,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    // Bit-width & Signed Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(8, 16, 32, 64).forEach { w ->
                            val sel = bitWidth == w
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) palette.secondaryAccent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.05f),
                                border = BorderStroke(1.dp, if (sel) palette.secondaryAccent else Color.White.copy(alpha = 0.12f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { bitWidth = w }
                            ) {
                                Text(
                                    text = "${w}bit",
                                    color = if (sel) palette.secondaryAccent else TextSecondary,
                                    fontFamily = MonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 6.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (signedMode) Color(0xFFFBBF24).copy(alpha = 0.2f) else Color.White.copy(alpha = 0.05f),
                            border = BorderStroke(1.dp, if (signedMode) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.12f)),
                            modifier = Modifier.clickable { signedMode = !signedMode }
                        ) {
                            Text(
                                text = if (signedMode) "Signed" else "Unsigned",
                                color = if (signedMode) Color(0xFFFBBF24) else TextSecondary,
                                fontFamily = MonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (!conv.valid && conv.errorMsg != null) {
                    Text(conv.errorMsg, color = KeyDangerText, style = MaterialTheme.typography.bodySmall)
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .border(1.dp, palette.primaryAccent.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RadixOutputRow("HEX (16)", conv.hex, palette.primaryAccent)
                        RadixOutputRow("DEC (10)", if (signedMode) conv.decimalSigned else conv.decimalUnsigned, palette.secondaryAccent)
                        RadixOutputRow("OCT (8)", conv.octal, Color(0xFFFBBF24))
                        RadixOutputRow("BIN (2)", conv.binaryGrouped, TextPrimary)
                        HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                        RadixOutputRow("BCD", conv.bcd, Color(0xFFA855F7))
                        RadixOutputRow("Gray Code", conv.grayCode, KeyTealText)
                        RadixOutputRow("1's Comp", conv.onesComplement, TextSecondary)
                        RadixOutputRow("2's Comp", conv.twosComplement, TextSecondary)
                    }

                    // Visual 4-bit Binary -> Hex Nibble Grouping
                    if (conv.binToHexNibbles.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "تفكيك تجميع 4-Bit (ثنائي ← سداسي عشر):",
                            color = palette.primaryAccent,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                conv.binToHexNibbles.forEach { grp ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.primaryAccent.copy(alpha = 0.12f))
                                            .border(1.dp, palette.primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(grp.bits, color = TextPrimary, fontFamily = MonoFontFamily, fontSize = 12.sp)
                                        Text("↓", color = palette.secondaryAccent, fontSize = 10.sp)
                                        Text(grp.digit, color = palette.primaryAccent, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    }
                                }
                            }
                        }
                    }

                    // Visual 3-bit Binary -> Octal Grouping
                    if (conv.binToOctGroups.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "تفكيك تجميع 3-Bit (ثنائي ← ثماني):",
                            color = Color(0xFFFBBF24),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                conv.binToOctGroups.forEach { grp ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFFFBBF24).copy(alpha = 0.10f))
                                            .border(1.dp, Color(0xFFFBBF24).copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(grp.bits, color = TextPrimary, fontFamily = MonoFontFamily, fontSize = 11.5.sp)
                                        Text(grp.digit, color = Color(0xFFFBBF24), fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    GlowingGradientButton(
                        text = "حفظ التحويل في السجل",
                        icon = Icons.Filled.Save,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            onResult("$rawInput (Base $sourceBase)", "HEX=${conv.hex} | DEC=${conv.decimalUnsigned}", "التحويل الرقمي")
                        }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                Spacer(modifier = Modifier.height(10.dp))

                // ASCII & IEEE-754 Float32 Encoder
                Text("تحويل النصوص ASCII ↔ HEX/BIN", color = palette.secondaryAccent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    GlassInputField(
                        value = asciiText,
                        onValueChange = { asciiText = it },
                        label = "نص ASCII (مثال: SUM)",
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                val (aHex, aBin, aDec) = remember(asciiText) { DigitalRadixEngine.asciiToHexBinDec(asciiText) }
                if (asciiText.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        RadixOutputRow("HEX", aHex, palette.primaryAccent)
                        RadixOutputRow("DEC", aDec, palette.secondaryAccent)
                        RadixOutputRow("BIN", aBin, TextPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text("معاينة IEEE-754 Float32", color = palette.primaryAccent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    GlassInputField(
                        value = floatInput,
                        onValueChange = { floatInput = it },
                        label = "عدد عشري Float32 (مثال: -12.375)",
                        keyboardType = KeyboardType.Decimal,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                val fVal = floatInput.toFloatOrNull()
                if (fVal != null) {
                    val ieee = remember(fVal) { DigitalRadixEngine.floatToIeee754(fVal) }
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        RadixOutputRow("Word Hex", ieee.hexWord, palette.primaryAccent)
                        RadixOutputRow("S | Exp | Mantissa", "${ieee.sign} | ${ieee.exponent} | ${ieee.mantissa}", palette.secondaryAccent)
                    }
                }
            }

            "logic" -> {
                Text("مولد جدول الصواب وبوابات المنطق", color = palette.primaryAccent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(2 to "متغيران A,B", 3 to "3 متغيرات A..C", 4 to "4 متغيرات A..D").forEach { (nv, lbl) ->
                        val sel = logicVars == nv
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (sel) palette.primaryAccent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f),
                            border = BorderStroke(1.dp, if (sel) palette.primaryAccent else Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { logicVars = nv }
                        ) {
                            Text(
                                text = lbl,
                                color = if (sel) palette.primaryAccent else TextPrimary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    GlassInputField(
                        value = boolExpr,
                        onValueChange = { boolExpr = it },
                        label = "تعبير منطقي (&, |, ^, !, NAND, NOR, XNOR)",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("A & B", "A | B", "A ^ B", "A NAND B", "A NOR B", "A XNOR B", "(A & B) | !C", "(A ^ B) & (C | !D)").forEach { gate ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.06f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                modifier = Modifier.clickable { boolExpr = gate }
                            ) {
                                Text(gate, color = KeyTealText, fontFamily = MonoFontFamily, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (truthRows == null) {
                    Text("صيغة منطقية غير صالحة (استخدم A,B,C,D و & | ^ !)", color = KeyDangerText, style = MaterialTheme.typography.bodySmall)
                } else {
                    val minterms = truthRows.mapIndexedNotNull { idx, r -> if (r.output == 1) idx else null }
                    Text(
                        text = "Σm(${minterms.joinToString(", ")})",
                        color = palette.secondaryAccent,
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.04f))
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val headers = listOf("A", "B", "C", "D").take(logicVars) + listOf("Y")
                            Row(Modifier.fillMaxWidth()) {
                                headers.forEach { h ->
                                    Text(h, color = palette.primaryAccent, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                                }
                            }
                            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                            truthRows.forEach { r ->
                                Row(Modifier.fillMaxWidth()) {
                                    r.inputs.forEach { bit ->
                                        Text(bit.toString(), color = TextSecondary, fontFamily = MonoFontFamily, textAlign = TextAlign.Center, modifier = Modifier.weight(1f), fontSize = 12.sp)
                                    }
                                    Text(
                                        text = r.output.toString(),
                                        color = if (r.output == 1) palette.secondaryAccent else TextMuted,
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        fontSize = 12.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                Text("تبسيط خريطة كارنوف (اضغط لتبديل الخلية: 0 → 1 → X)", color = palette.primaryAccent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(2, 3, 4).forEach { nv ->
                        val sel = kVars == nv
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (sel) palette.primaryAccent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.05f),
                            border = BorderStroke(1.dp, if (sel) palette.primaryAccent else Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { kVars = nv }
                        ) {
                            Text("$nv متغيرات", color = if (sel) palette.primaryAccent else TextPrimary, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 8.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                val rowBits = if (kVars == 4) 2 else 1
                val colBits = if (kVars == 2) 1 else 2
                val rowGray = KarnaughEngine.grayOrder(rowBits)
                val colGray = KarnaughEngine.grayOrder(colBits)
                val rowLabelName = if (kVars == 4) "AB" else "A"
                val colLabelName = when (kVars) {
                    2 -> "B"
                    3 -> "BC"
                    else -> "CD"
                }

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.04f))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text("$rowLabelName\\$colLabelName", color = palette.secondaryAccent, fontFamily = MonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
                            colGray.forEach { cg ->
                                Text(KarnaughEngine.grayBitsLabel(cg, colBits), color = palette.primaryAccent, fontFamily = MonoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                            }
                        }
                        rowGray.forEach { rg ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(KarnaughEngine.grayBitsLabel(rg, rowBits), color = palette.primaryAccent, fontFamily = MonoFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, modifier = Modifier.weight(0.9f))
                                colGray.forEach { cg ->
                                    val mintermIdx = (rg shl colBits) or cg
                                    val st = cellStates[mintermIdx] ?: 0
                                    val stChar = when (st) { 1 -> "1"; 2 -> "X"; else -> "0" }
                                    val stColor = when (st) { 1 -> palette.primaryAccent; 2 -> Color(0xFFFBBF24); else -> TextMuted }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(42.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (st == 1) palette.primaryAccent.copy(alpha = 0.22f) else if (st == 2) Color(0xFFFBBF24).copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f))
                                            .border(1.dp, stColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                            .clickable {
                                                cellStates[mintermIdx] = (st + 1) % 3
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(stChar, color = stColor, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            Text("m$mintermIdx", color = TextMuted, fontFamily = MonoFontFamily, fontSize = 8.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val ones = cellStates.filterValues { it == 1 }.keys
                val dcs = cellStates.filterValues { it == 2 }.keys
                val kRes = KarnaughEngine.minimizeSop(kVars, ones, dcs)

                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.primaryAccent.copy(alpha = 0.10f))
                        .border(1.dp, palette.primaryAccent.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text("التعبير المبسط (SOP):", color = palette.secondaryAccent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = "F = ${kRes.sopExpression}",
                            color = TextPrimary,
                            fontFamily = MonoFontFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                GlowingGradientButton(
                    text = "حفظ تبسيط كارنوف",
                    icon = Icons.Filled.Check,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        onResult("K-Map Σm(${kRes.minterms.joinToString(",")})", "F = ${kRes.sopExpression}", "خرائط كارنوف")
                    }
                )
            }
        }
    }
}

@Composable
private fun RadixOutputRow(label: String, value: String, color: Color) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = color, fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = value,
                color = TextPrimary,
                fontFamily = MonoFontFamily,
                fontSize = 12.5.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun NumberTheoryPanel(
    glassOpacity: Float,
    onResult: (String, String, String) -> Unit
) {
    val palette = LocalGlassPalette.current
    var subTab by remember { mutableStateOf("factor") } // factor, gcd, mod, base

    var nInput by remember { mutableStateOf("360") }
    var listInput by remember { mutableStateOf("24, 36, 60") }
    var aBezout by remember { mutableStateOf("252") }
    var bBezout by remember { mutableStateOf("105") }

    var modBase by remember { mutableStateOf("7") }
    var modExp by remember { mutableStateOf("13") }
    var modN by remember { mutableStateOf("11") }

    var arbVal by remember { mutableStateOf("101101") }
    var arbFrom by remember { mutableStateOf("2") }
    var arbTo by remember { mutableStateOf("36") }

    var outputLines by remember { mutableStateOf<List<String>>(emptyList()) }

    GlassCard(modifier = Modifier.fillMaxWidth(), opacity = glassOpacity) {
        SegmentPillRow(
            items = listOf(
                "factor" to "الأولية والعوامل",
                "gcd" to "GCD/LCM",
                "mod" to "حساب المعيار mod",
                "base" to "أساس 2..36"
            ),
            selectedKey = subTab,
            onSelect = { subTab = it; outputLines = emptyList() }
        )
        Spacer(modifier = Modifier.height(12.dp))

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            when (subTab) {
                "factor" -> {
                    GlassInputField(nInput, { nInput = it }, "العدد الصحيح N", Modifier.fillMaxWidth(), KeyboardType.Number)
                    Spacer(modifier = Modifier.height(10.dp))
                    GlowingGradientButton(
                        text = "تحليل العدد (عوامل أولية و φ)",
                        icon = Icons.Filled.Pin,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val n = nInput.trim().toLongOrNull() ?: 0L
                            val s = NumberTheoryEngine.analyzeNumber(n)
                            outputLines = listOf(
                                "العدد: ${s.n} — ${if (s.isPrime) "عدد أولي ✓" else "عدد مركب"}",
                                "التحليل لعوامل أولية: ${s.factorization}",
                                "عدد القواسم: ${s.divisorsCount}",
                                "دالة أويلر φ(n): ${s.eulerTotient}"
                            )
                            onResult("Factor(${s.n})", s.factorization, "نظرية الأعداد")
                        }
                    )
                }
                "gcd" -> {
                    GlassInputField(listInput, { listInput = it }, "أعداد مفصولة بفاصلة (مثال: 24, 36, 60)", Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassInputField(aBezout, { aBezout = it }, "a (Bezout)", Modifier.weight(1f), KeyboardType.Number)
                        GlassInputField(bBezout, { bBezout = it }, "b (Bezout)", Modifier.weight(1f), KeyboardType.Number)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    GlowingGradientButton(
                        text = "احسب GCD و LCM وبيزوت",
                        icon = Icons.Filled.Calculate,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val nums = listInput.split(",", " ").mapNotNull { it.trim().toLongOrNull() }
                            val g = if (nums.isNotEmpty()) NumberTheoryEngine.gcdList(nums) else 0L
                            val l = if (nums.isNotEmpty()) NumberTheoryEngine.lcmList(nums) else 0L
                            val a = aBezout.trim().toLongOrNull() ?: 0L
                            val b = bBezout.trim().toLongOrNull() ?: 0L
                            val (bg, bx, by) = NumberTheoryEngine.extendedGcd(a, b)
                            outputLines = listOf(
                                "GCD = $g  |  LCM = $l",
                                "متطابقة بيزوت: $a×($bx) + $b×($by) = $bg"
                            )
                            onResult("GCD/LCM($listInput)", "GCD=$g, LCM=$l", "نظرية الأعداد")
                        }
                    )
                }
                "mod" -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassInputField(modBase, { modBase = it }, "الأساس a", Modifier.weight(1f), KeyboardType.Number)
                        GlassInputField(modExp, { modExp = it }, "الأس b", Modifier.weight(1f), KeyboardType.Number)
                        GlassInputField(modN, { modN = it }, "mod n", Modifier.weight(1f), KeyboardType.Number)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    GlowingGradientButton(
                        text = "احسب a^b mod n والمعكوس",
                        icon = Icons.Filled.Functions,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val a = modBase.trim().toLongOrNull() ?: 0L
                            val b = modExp.trim().toLongOrNull() ?: 1L
                            val n = modN.trim().toLongOrNull() ?: 1L
                            val mp = NumberTheoryEngine.modPow(a, b, n)
                            val inv = NumberTheoryEngine.modInverse(a, n)
                            outputLines = listOf(
                                "$a^$b mod $n = ${mp ?: "غير معرف"}",
                                "المعكوس الضربي ($a⁻¹ mod $n) = ${inv?.toString() ?: "لا يوجد (GCD ≠ 1)"}"
                            )
                            onResult("$a^$b mod $n", "${mp ?: "Error"}", "حساب المعيار")
                        }
                    )
                }
                else -> {
                    GlassInputField(arbVal, { arbVal = it }, "الرقم بالنظام المصدر", Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GlassInputField(arbFrom, { arbFrom = it }, "من أساس (2..36)", Modifier.weight(1f), KeyboardType.Number)
                        GlassInputField(arbTo, { arbTo = it }, "إلى أساس (2..36)", Modifier.weight(1f), KeyboardType.Number)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    GlowingGradientButton(
                        text = "تحويل الأساس العشوائي",
                        icon = Icons.Filled.SwapHoriz,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val f = arbFrom.toIntOrNull() ?: 10
                            val t = arbTo.toIntOrNull() ?: 16
                            val res = NumberTheoryEngine.convertArbitraryBase(arbVal, f, t)
                            outputLines = if (res != null) {
                                onResult("$arbVal (B$f -> B$t)", res, "نظرية الأعداد")
                                listOf("النتيجة (Base $t): $res")
                            } else {
                                listOf("تأكد من صحة الأرقام والأساس بين 2 و 36")
                            }
                        }
                    )
                }
            }
        }

        if (outputLines.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.primaryAccent.copy(alpha = 0.08f))
                    .border(1.dp, palette.primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                outputLines.forEach { line ->
                    Text(line, color = TextPrimary, fontFamily = MonoFontFamily, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

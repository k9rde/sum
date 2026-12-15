package com.example

import com.example.math.*
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun scientificEngine_basicAndPrecedence() {
        assertEquals("7", ScientificMathEngine.evaluate("1+2*3"))
        assertEquals("-9", ScientificMathEngine.evaluate("-3^2"))
        assertEquals("9", ScientificMathEngine.evaluate("(-3)^2"))
        assertEquals("0.125", ScientificMathEngine.evaluate("2^-3"))
        assertEquals("6", ScientificMathEngine.evaluate("2(3)"))
        assertEquals("12", ScientificMathEngine.evaluate("3!2"))
        assertEquals("-2", ScientificMathEngine.evaluate("nthroot(3,-8)"))
        assertEquals("3", ScientificMathEngine.evaluate("logbase(2,8)"))
    }

    @Test
    fun scientificEngine_trigAsymptotesAndSmallNumbers() {
        assertEquals("0.5", ScientificMathEngine.evaluate("sin(30)", "DEG"))
        assertEquals("0", ScientificMathEngine.evaluate("cos(90)", "DEG"))
        assertEquals("خطأ رياضي", ScientificMathEngine.evaluate("tan(90)", "DEG"))
        assertEquals("1E-10", ScientificMathEngine.evaluate("10^-10", "DEG", 6))
        assertEquals("1E20", ScientificMathEngine.evaluate("10^20", "DEG", 6))
    }

    @Test
    fun scientificEngine_dmsRolloverAndVars() {
        assertEquals("2° 00' 00.00\"", ScientificMathEngine.toDmsString(1.999999))
        val vars = mapOf("E" to 5.0, "F" to 3.0)
        assertEquals("8", ScientificMathEngine.evaluate("E+F", "DEG", 6, 0.0, vars))
        assertEquals("1E-8", ScientificMathEngine.evaluate("Ans", "DEG", 6, 1e-8, vars))
    }

    @Test
    fun calculusEngine_handlesZeroAndSmallPerturbations() {
        val derivAtZero = CalculusEngine.numericalDerivative("x^2", 0.0, 1e-5, "RAD")
        assertEquals(0.0, derivAtZero, 1e-6)
        val derivAtThree = CalculusEngine.numericalDerivative("x^2 + 2x", 3.0, 1e-5, "RAD")
        assertEquals(8.0, derivAtThree, 1e-5)
        val integral = CalculusEngine.definiteIntegral("x^2", 0.0, 3.0, 1000, "RAD")
        assertEquals(9.0, integral, 1e-4)
        val sum = CalculusEngine.summation("x", 1, 10, "RAD")
        assertEquals(55.0, sum, 1e-9)
    }

    @Test
    fun baseNEngine_unsignedBitwiseNot() {
        val notZero = BaseNEngine.bitwiseNot(0L)
        val hexNotZero = BaseNEngine.format(notZero, 16)
        assertEquals("FFFFFFFFFFFFFFFF", hexNotZero)
        assertEquals(-1L, BaseNEngine.parse(hexNotZero, 16))
        val binNotZero = BaseNEngine.format(notZero, 2)
        assertEquals(-1L, BaseNEngine.parse(binNotZero, 2))
        val octNotZero = BaseNEngine.format(notZero, 8)
        assertEquals(-1L, BaseNEngine.parse(octNotZero, 8))
    }

    @Test
    fun matrixAndEquations_accuracy() {
        val m = arrayOf(doubleArrayOf(4.0, 7.0), doubleArrayOf(2.0, 6.0))
        assertEquals(10.0, MatrixEngine.determinant(m), 1e-9)
        val inv = MatrixEngine.inverse(m)
        assertEquals(0.6, inv[0][0], 1e-9)
        assertEquals(-0.7, inv[0][1], 1e-9)

        val quad = EquationSolver.solveQuadraticDetailed(1.0, -5.0, 6.0)
        assertEquals(listOf("x₁ = 3", "x₂ = 2"), quad.solutions)
        assertTrue(quad.steps.size >= 4)

        val sys4 = arrayOf(
            doubleArrayOf(1.0, 1.0, 1.0, 1.0, 10.0),
            doubleArrayOf(2.0, -1.0, 1.0, 0.0, 3.0),
            doubleArrayOf(0.0, 3.0, -1.0, 1.0, 7.0),
            doubleArrayOf(1.0, 0.0, 1.0, -2.0, -4.0)
        )
        val sol4 = EquationSolver.solve4x4Detailed(sys4)
        assertEquals(listOf("x₁ = 1", "x₂ = 2", "x₃ = 3", "x₄ = 4"), sol4.solutions)

        val ineq = EquationSolver.solveQuadraticInequality(1.0, -5.0, 6.0, "<", 6)
        assertEquals(listOf("x ∈ (2, 3)"), ineq.solutions)
    }

    @Test
    fun highPrecisionEngine_exactLargeIntegersAndRoots() {
        val twoPow100 = HighPrecisionEngine.evaluate("2^100", 50)
        assertEquals("1267650600228229401496703205376", twoPow100)
        val fact50 = HighPrecisionEngine.evaluate("50!", 80)
        assertNotNull(fact50)
        assertTrue(fact50!!.startsWith("30414093201713378043612608166064768844377641568960512000000000000"))
        val sqrt2 = HighPrecisionEngine.evaluate("sqrt(2)", 30)
        assertNotNull(sqrt2)
        assertTrue(sqrt2!!.startsWith("1.4142135623730950488016887242"))
    }

    @Test
    fun symbolicCas_derivativeExpandFactor() {
        val d1 = SymbolicCasEngine.symbolicDerivative("x^3 + 2*x", "x")
        assertTrue(d1.output.contains("3*x^2") && d1.output.contains("2"))
        val exp = SymbolicCasEngine.expandAndSimplify("(x+2)^2")
        assertTrue(exp.output.contains("x^2") && exp.output.contains("4*x") && exp.output.contains("4"))
        val fac = SymbolicCasEngine.factorExpression("x^2 - 5*x + 6")
        assertTrue(fac.output.contains("(x - 3)") && fac.output.contains("(x - 2)"))
    }

    @Test
    fun proEngines_graphStatsFinanceScience() {
        val analysis = GraphingEngine.analyze("x^2 - 4", "", -5.0, 5.0, "RAD")
        assertEquals(2, analysis.roots.size)
        assertEquals(-2.0, analysis.roots[0], 0.05)
        assertEquals(2.0, analysis.roots[1], 0.05)

        val stats = StatisticsEngine.analyzeOneVar(listOf(2.0, 4.0, 4.0, 4.0, 5.0, 5.0, 7.0, 9.0))
        assertNotNull(stats)
        assertEquals(5.0, stats!!.mean, 1e-9)
        assertEquals(2.0, stats.popStdDev, 1e-9)

        val reg = StatisticsEngine.linearRegression(listOf(1.0, 2.0, 3.0), listOf(3.0, 5.0, 7.0))
        assertNotNull(reg)
        assertEquals(2.0, reg!!.slope, 1e-9)
        assertEquals(1.0, reg.intercept, 1e-9)
        assertEquals(1.0, reg.r, 1e-9)

        val loan = FinancialEngine.calculateLoan(12000.0, 0.0, 12)
        assertEquals(1000.0, loan!!.monthlyPayment, 1e-9)
        val irr = FinancialEngine.calculateIrr(listOf(-100.0, 110.0))
        assertEquals(10.0, irr!!, 1e-6)

        assertEquals(42, ScienceCatalog.constants.size)
        assertEquals(12, ScienceCatalog.unitCategories.size)
        val tempCat = ScienceCatalog.unitCategories.first { it.isTemperature }
        assertEquals(212.0, ScienceCatalog.convert(100.0, tempCat, 0, 1), 1e-6)
    }

    @Test
    fun digitalRadixAndLogic_conversionsAndKMap() {
        val b2h = DigitalRadixEngine.convertAll("10110101", 2, bitWidth = 8, signed = false)
        assertTrue(b2h.valid)
        assertEquals("B5", b2h.hex)
        assertEquals("265", b2h.octal)
        assertEquals("181", b2h.decimalUnsigned)
        assertEquals(2, b2h.binToHexNibbles.size)
        assertEquals("B", b2h.binToHexNibbles[0].digit)
        assertEquals("5", b2h.binToHexNibbles[1].digit)

        val frac = DigitalRadixEngine.convertAll("101.11", 2)
        assertTrue(frac.valid)
        assertTrue(frac.isFractional)
        assertEquals("5.75", frac.decimalUnsigned)
        assertEquals("5.C", frac.hex)
        assertEquals("5.6", frac.octal)

        assertEquals("0001 1000 0001", DigitalRadixEngine.decimalToBcd(181))
        assertEquals(181L, DigitalRadixEngine.bcdToDecimal("0001 1000 0001"))

        val gray = DigitalRadixEngine.binaryToGray(13UL)
        assertEquals(13UL, DigitalRadixEngine.grayToBinary(gray))

        val (hexAscii, _, _) = DigitalRadixEngine.asciiToHexBinDec("AB")
        assertEquals("41 42", hexAscii)
        assertEquals("AB", DigitalRadixEngine.hexToAscii("41 42"))

        val tt = KarnaughEngine.evaluateTruthTable("A & B", 2)
        assertNotNull(tt)
        assertEquals(listOf(0, 0, 0, 1), tt!!.map { it.output })

        val km = KarnaughEngine.minimizeSop(4, setOf(0, 1, 4, 5))
        assertEquals("A'C'", km.sopExpression)
    }

    @Test
    fun numberTheory_andStem3DOdeFormulas() {
        assertTrue(NumberTheoryEngine.isPrime(97L))
        assertFalse(NumberTheoryEngine.isPrime(91L))
        assertEquals("2^3 × 3^2 × 5", NumberTheoryEngine.formatFactorization(360L))
        assertEquals(12L, NumberTheoryEngine.gcdList(listOf(24L, 36L, 60L)))
        assertEquals(360L, NumberTheoryEngine.lcmList(listOf(24L, 36L, 60L)))
        assertEquals(4L, NumberTheoryEngine.modInverse(3L, 11L))
        assertEquals(8L, NumberTheoryEngine.eulerTotient(20L))
        assertEquals("19", NumberTheoryEngine.convertArbitraryBase("101101", 2, 36))

        val vec = Vector3DEngine.analyze(Vec3(1.0, 0.0, 0.0), Vec3(0.0, 1.0, 0.0))
        assertEquals(0.0, vec.dot, 1e-9)
        assertEquals(1.0, vec.cross.z, 1e-9)
        assertEquals(90.0, vec.angleDeg, 1e-6)

        val ode1 = OdeSolverEngine.solveFirstOrder("y", 0.0, 1.0, 1.0, 100, "RAD")
        assertNotNull(ode1)
        assertEquals(kotlin.math.E, ode1!!.last().y, 1e-6)

        val ode2 = OdeSolverEngine.solveSecondOrder("-y", 0.0, 1.0, 0.0, 1.0, 100, "RAD")
        assertNotNull(ode2)
        assertEquals(kotlin.math.cos(1.0), ode2!!.last().y, 1e-5)

        val surf = Graph3DEngine.sampleSurface("x^2 + y^2", -2.0, 2.0, -2.0, 2.0, 10, "RAD")
        assertNotNull(surf)
        assertEquals(8.0, surf!!.zMax, 1e-6)

        assertTrue(FormulaLibrary.formulas.size >= 50)
        val ohm = FormulaLibrary.formulas.first { it.id == "ohm" }
        val current = ohm.solveFor("I", mapOf("V" to 12.0, "R" to 4.0))
        assertEquals(3.0, current!!, 1e-6)
    }

    @Test
    fun pdfReportPlanner_buildsCompletePlanWithGraphAndHistory() {
        val sampleHistory = listOf(
            com.example.data.CalculationRecord(expression = "sin(30)", result = "0.5", mode = "Casio DEG"),
            com.example.data.CalculationRecord(expression = "2^10", result = "1024", mode = "Casio DEG")
        )
        val plan = com.example.export.PdfReportPlanner.buildPlan(
            com.example.export.PdfReportRequest(
                title = "تقرير التفاضل والرسوم!",
                authorName = "أحمد",
                includeCurrentCalc = true,
                currentExpr = "3*4+2",
                currentResult = "14",
                angleUnit = "RAD",
                includeAiSolution = true,
                aiSolution = com.example.ai.PhotoMathSolution(
                    expression = "x^2 - 4 = 0",
                    finalAnswer = "x = ±2",
                    explanation = "تحليل فرق بين مربعين",
                    steps = listOf("(x-2)(x+2)=0", "x=2 or x=-2")
                ),
                includeGraphPlot = true,
                graphExpression = "x^2 - 4",
                includeHistory = true,
                historyItems = sampleHistory,
                historyLimit = 10
            ),
            nowMillis = 1735689600000L
        )
        assertTrue(plan.suggestedFileName.startsWith("Hasibati_"))
        assertTrue(plan.suggestedFileName.endsWith(".pdf"))
        assertFalse(plan.suggestedFileName.contains("!"))
        assertTrue(plan.hasCurrentCalc)
        assertTrue(plan.hasAiSolution)
        assertNotNull(plan.graphSample)
        assertEquals(2, plan.graphSample!!.roots.size)
        assertEquals(2, plan.selectedHistory.size)
    }

    @Test
    fun localPhotoMathSolver_normalizationAndSolving() {
        val norm = com.example.ai.PhotoMathSolver.normalizeOcrMath("٢٥ × ٤ − ١٠ = ?")
        assertEquals("25 * 4 - 10", norm)

        val arith = com.example.ai.PhotoMathSolver.solveLocalMath("٢٥ × ٤ + √(144)")
        assertEquals("112", arith.finalAnswer)

        val linear = com.example.ai.PhotoMathSolver.solveLocalMath("2x + 6 = 14")
        assertEquals("x = 4", linear.finalAnswer)

        val quad = com.example.ai.PhotoMathSolver.solveLocalMath("x² − 5x + 6 = 0")
        assertTrue(quad.finalAnswer.contains("3") && quad.finalAnswer.contains("2"))

        val deriv = com.example.ai.PhotoMathSolver.solveLocalMath("d/dx(x^3 + 2*x)")
        assertTrue(deriv.finalAnswer.contains("3*x^2") && deriv.finalAnswer.contains("2"))

        val candidates = com.example.ai.PhotoMathSolver.extractCandidateEquations("Page 5\nHello\nx^2 - 4 = 0\n2 + 3 =")
        assertEquals("x^2 - 4 = 0", candidates.first())
    }

    @Test
    fun soundSynthesizer_generatesValidWaveForAllEightSounds() {
        val types = com.example.audio.KeySoundType.entries
        assertEquals(8, types.size)
        assertEquals(com.example.audio.KeySoundType.IPHONE_TOCK, com.example.audio.KeySoundType.fromId("unknown_id"))
        types.forEach { type ->
            val samples = com.example.audio.SoundSynthesizer.synthesizeSamples(type)
            assertTrue("Expected non-empty samples for ${type.id}", samples.isNotEmpty())
            assertTrue("Expected audible energy for ${type.id}", samples.any { kotlin.math.abs(it.toInt()) > 500 })
            val wav = com.example.audio.SoundSynthesizer.buildWavBytes(samples)
            assertEquals(44 + samples.size * 2, wav.size)
            assertEquals('R'.code.toByte(), wav[0])
            assertEquals('I'.code.toByte(), wav[1])
            assertEquals('F'.code.toByte(), wav[2])
            assertEquals('F'.code.toByte(), wav[3])
            assertEquals('W'.code.toByte(), wav[8])
            assertEquals('A'.code.toByte(), wav[9])
            assertEquals('V'.code.toByte(), wav[10])
            assertEquals('E'.code.toByte(), wav[11])
        }
    }

    @Test
    fun semanticVersionComparison_worksForMultiSegmentVersions() {
        assertTrue(com.example.ui.components.compareSemanticVersions("v1.1.1", "v1.1.0") > 0)
        assertTrue(com.example.ui.components.compareSemanticVersions("1.10.0", "1.9.9") > 0)
        assertTrue(com.example.ui.components.compareSemanticVersions("v2.0.0", "v1.99.99") > 0)
        assertEquals(0, com.example.ui.components.compareSemanticVersions("v1.1.0", "1.1.0"))
        assertTrue(com.example.ui.components.compareSemanticVersions("1.0.9", "1.1.0") < 0)
    }
}

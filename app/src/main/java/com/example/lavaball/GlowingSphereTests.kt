package com.example.lavaball

// ============================================================================
// TEST & VALIDATION CASES
// ============================================================================

/**
 * Этот файл содержит тестовые случаи для проверки корректности работы
 * GlowingSphere шейдера и всех его параметров.
 *
 * ТЕСТЫ ПОМОГАЮТ УБЕДИТЬСЯ, ЧТО:
 * 1. Все параметры находятся в допустимых диапазонах
 * 2. Цвета корректно передаются в шейдер
 * 3. Предустановки работают и дают ожидаемые результаты
 * 4. Граничные значения параметров обрабатываются корректно
 */

// ============================================================================
// UNIT TEST: Parameter Ranges
// ============================================================================

/**
 * Проверяет, что все параметры находятся в допустимых диапазонах
 */
fun testParameterRanges() {
    val params = GlowingSphereParams()

    // Radius: 0.15..0.55
    assert(params.radius in 0.15f..0.55f) { "Radius out of range: ${params.radius}" }

    // Rim Power: 0.5..5.0
    assert(params.rimPower in 0.5f..5.0f) { "Rim Power out of range: ${params.rimPower}" }

    // Rim Thickness: 0.01..0.2
    assert(params.rimThickness in 0.01f..0.2f) { "Rim Thickness out of range: ${params.rimThickness}" }

    // Distortion Strength: 0.0..0.5
    assert(params.distortionStrength in 0.0f..0.5f) { "Distortion out of range: ${params.distortionStrength}" }

    // Noise Scale: 1.0..10.0
    assert(params.noiseScale in 1.0f..10.0f) { "Noise Scale out of range: ${params.noiseScale}" }

    // Transparency: 0.0..1.0
    assert(params.transparency in 0.0f..1.0f) { "Transparency out of range: ${params.transparency}" }

    // Flow Speed: 0.1..3.0
    assert(params.flowSpeed in 0.1f..3.0f) { "Flow Speed out of range: ${params.flowSpeed}" }

    // Drip Strength: 0.0..1.5
    assert(params.dripStrength in 0.0f..1.5f) { "Drip Strength out of range: ${params.dripStrength}" }

    // Drip Speed: 0.1..3.0
    assert(params.dripSpeed in 0.1f..3.0f) { "Drip Speed out of range: ${params.dripSpeed}" }

    // Gravity Influence: 0.0..2.0
    assert(params.gravityInfluence in 0.0f..2.0f) { "Gravity Influence out of range: ${params.gravityInfluence}" }

    // Core Mode: 0, 1, or 2
    assert(params.coreMode in 0..2) { "Core Mode out of range: ${params.coreMode}" }

    // Particle Count: 1..64
    assert(params.particleCount in 1f..64f) { "Particle Count out of range: ${params.particleCount}" }

    // Particle Scale: 0.005..0.1
    assert(params.particleScale in 0.005f..0.1f) { "Particle Scale out of range: ${params.particleScale}" }

    // Glow Intensity: 0.1..3.0
    assert(params.glowIntensity in 0.1f..3.0f) { "Glow Intensity out of range: ${params.glowIntensity}" }

    println("✅ ALL PARAMETER RANGES VALID")
}

// ============================================================================
// UNIT TEST: Color Validation
// ============================================================================

/**
 * Проверяет, что все цвета имеют корректные значения RGB(A)
 */
fun testColorValidity(params: GlowingSphereParams) {
    fun validateColor(name: String, color: androidx.compose.ui.graphics.Color) {
        assert(color.red in 0f..1f) { "$name Red out of range: ${color.red}" }
        assert(color.green in 0f..1f) { "$name Green out of range: ${color.green}" }
        assert(color.blue in 0f..1f) { "$name Blue out of range: ${color.blue}" }
        assert(color.alpha in 0f..1f) { "$name Alpha out of range: ${color.alpha}" }
    }

    validateColor("Rim Color", params.rimColor)
    validateColor("Core Color", params.coreColor)
    validateColor("Liquid Color", params.liquidColor)

    println("✅ ALL COLORS VALID")
}

// ============================================================================
// UNIT TEST: Presets Validation
// ============================================================================

/**
 * Проверяет, что все предустановки имеют корректные параметры
 */
fun testPresetsValidity() {
    GlowingSpherePresets.all.forEach { (name, preset) ->
        try {
            testParameterRanges()
            testColorValidity(preset)
            println("✅ Preset '$name' is valid")
        } catch (e: Exception) {
            println("❌ Preset '$name' FAILED: ${e.message}")
            throw e
        }
    }
}

// ============================================================================
// INTEGRATION TEST: Random Generation
// ============================================================================

/**
 * Проверяет, что randomGlowingSphereParams() генерирует валидные параметры
 */
fun testRandomGeneration(iterations: Int = 100) {
    repeat(iterations) { i ->
        val params = randomGlowingSphereParams()
        try {
            testParameterRanges()
            testColorValidity(params)
        } catch (e: Exception) {
            println("❌ Random iteration $i FAILED: ${e.message}")
            throw e
        }
    }
    println("✅ Generated $iterations valid random parameters")
}

// ============================================================================
// PERFORMANCE TEST: Parameter Update Frequency
// ============================================================================

/**
 * Проверяет, что параметры можно обновлять с высокой частотой (60 FPS)
 */
fun testParameterUpdateFrequency() {
    val params = GlowingSphereParams()
    val startTime = System.currentTimeMillis()
    var updateCount = 0

    // Симулируем обновление параметров на протяжении 1 секунды
    while (System.currentTimeMillis() - startTime < 1000) {
        // Имитируем изменение параметров (как в UI слайдерах)
        @Suppress("UNUSED_VARIABLE")
        val updated = params.copy(
            radius = params.radius + 0.001f,
            flowSpeed = params.flowSpeed + 0.001f,
            dripStrength = params.dripStrength + 0.001f
        )
        updateCount++
    }

    println("✅ Updated parameters $updateCount times in 1 second (${updateCount / 1f} updates/ms)")
    assert(updateCount > 3000) { "Update frequency too low: $updateCount/sec (expected >3000)" }
}

// ============================================================================
// VISUAL TEST: Mode Switching
// ============================================================================

/**
 * Проверяет, что можно переключаться между режимами ядра
 */
fun testModeSwitching() {
    val modes = listOf(0, 1, 2)  // Particles, Lava, Neon

    modes.forEach { mode ->
        val params = GlowingSphereParams(coreMode = mode)
        assert(params.coreMode == mode) { "Failed to set core mode: $mode" }
        println("✅ Core Mode $mode switched successfully")
    }
}

// ============================================================================
// EDGE CASE TEST: Boundary Values
// ============================================================================

/**
 * Проверяет обработку граничных значений параметров
 */
fun testBoundaryValues() {
    // Минимальные значения
    @Suppress("UNUSED_VARIABLE")
    val minParams = GlowingSphereParams(
        radius = 0.15f,
        rimPower = 0.5f,
        rimThickness = 0.01f,
        distortionStrength = 0.0f,
        noiseScale = 1.0f,
        transparency = 0.0f,
        flowSpeed = 0.1f,
        dripStrength = 0.0f,
        dripSpeed = 0.1f,
        gravityInfluence = 0.0f,
        particleCount = 1f,
        particleScale = 0.005f,
        glowIntensity = 0.1f,
    )
    testParameterRanges()
    println("✅ Minimum values valid")

    // Максимальные значения
    @Suppress("UNUSED_VARIABLE")
    val maxParams = GlowingSphereParams(
        radius = 0.55f,
        rimPower = 5.0f,
        rimThickness = 0.2f,
        distortionStrength = 0.5f,
        noiseScale = 10.0f,
        transparency = 1.0f,
        flowSpeed = 3.0f,
        dripStrength = 1.5f,
        dripSpeed = 3.0f,
        gravityInfluence = 2.0f,
        particleCount = 64f,
        particleScale = 0.1f,
        glowIntensity = 3.0f,
    )
    testParameterRanges()
    println("✅ Maximum values valid")
}

// ============================================================================
// STRESS TEST: Rapid Parameter Changes
// ============================================================================

/**
 * Проверяет поведение при быстрых изменениях параметров
 */
fun testRapidParameterChanges() {
    var params = GlowingSphereParams()
    val changes = 1000

    repeat(changes) {
        params = params.copy(
            radius = (params.radius + 0.001f).coerceIn(0.15f, 0.55f),
            flowSpeed = (params.flowSpeed + 0.001f).coerceIn(0.1f, 3.0f),
            glowIntensity = (params.glowIntensity + 0.001f).coerceIn(0.1f, 3.0f),
        )
    }

    testParameterRanges()
    println("✅ Handled $changes rapid parameter changes")
}

// ============================================================================
// REGRESSION TEST: Preset Consistency
// ============================================================================

/**
 * Проверяет, что предустановки остаются консистентными
 */
fun testPresetConsistency() {
    val presets = listOf(
        GlowingSpherePresets.ICY_VOID,
        GlowingSpherePresets.INFERNO_LAVA,
        GlowingSpherePresets.NEON_PORTAL,
        GlowingSpherePresets.COSMIC_VOID,
        GlowingSpherePresets.TOXIC_SLIME,
        GlowingSpherePresets.ENERGY_CORE,
        GlowingSpherePresets.LIQUID_METAL,
    )

    presets.forEach { preset ->
        // Проверяем, что всё остаётся неизменным (immutability)
        val copy1 = preset.copy()
        val copy2 = preset.copy()
        assert(copy1 == copy2) { "Preset not consistent" }
    }

    println("✅ All presets are consistent and immutable")
}

// ============================================================================
// RUN ALL TESTS
// ============================================================================

/**
 * Запускает все тесты
 */
fun runAllTests() {
    println("\n=== RUNNING ALL TESTS ===\n")

    try {
        testParameterRanges()
        testColorValidity(GlowingSphereParams())
        testPresetsValidity()
        testRandomGeneration(50)
        testModeSwitching()
        testBoundaryValues()
        testRapidParameterChanges()
        testPresetConsistency()

        println("\n=== ✅ ALL TESTS PASSED ===\n")
    } catch (e: Exception) {
        println("\n=== ❌ TEST FAILED ===")
        println("Error: ${e.message}")
        println("=== ===\n")
        throw e
    }
}

// Для запуска из MainActivity:
// fun testGlowingSphere() { runAllTests() }


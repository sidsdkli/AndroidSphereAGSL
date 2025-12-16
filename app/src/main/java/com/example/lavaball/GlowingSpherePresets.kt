package com.example.lavaball

import androidx.compose.ui.graphics.Color

// ============================================================================
// PRESET CONFIGURATIONS FOR GLOWING SPHERE
// ============================================================================

object GlowingSpherePresets {

    val ICY_VOID = GlowingSphereParams(
        rimColor = Color(0.6f, 0.95f, 1.0f, 1.0f),
        coreColor = Color(0.1f, 0.4f, 0.8f, 0.5f),
        liquidColor = Color(0.3f, 0.8f, 1.0f, 0.7f),
        radius = 0.38f,
        rimPower = 2.8f,
        rimThickness = 0.09f,
        distortionStrength = 0.12f,
        noiseScale = 2.5f,
        transparency = 0.4f,
        flowSpeed = 0.7f,
        dripStrength = 0.5f,
        dripSpeed = 0.9f,
        gravityInfluence = 0.8f,
        coreMode = 0,  // Particles
        particleCount = 40f,
        particleScale = 0.025f,
        glowIntensity = 1.2f,
    )

    val INFERNO_LAVA = GlowingSphereParams(
        rimColor = Color(1.0f, 0.2f, 0.0f, 1.0f),
        coreColor = Color(1.0f, 0.5f, 0.0f, 0.7f),
        liquidColor = Color(1.0f, 0.8f, 0.1f, 0.85f),
        radius = 0.35f,
        rimPower = 3.5f,
        rimThickness = 0.11f,
        distortionStrength = 0.18f,
        noiseScale = 4.5f,
        transparency = 0.6f,
        flowSpeed = 1.3f,
        dripStrength = 1.0f,
        dripSpeed = 1.4f,
        gravityInfluence = 1.1f,
        coreMode = 1,  // Lava
        particleCount = 20f,
        particleScale = 0.015f,
        glowIntensity = 1.8f,
    )

    val NEON_PORTAL = GlowingSphereParams(
        rimColor = Color(0.8f, 0.0f, 1.0f, 1.0f),
        coreColor = Color(0.2f, 0.0f, 0.6f, 0.4f),
        liquidColor = Color(1.0f, 0.0f, 0.8f, 0.8f),
        radius = 0.4f,
        rimPower = 2.0f,
        rimThickness = 0.07f,
        distortionStrength = 0.08f,
        noiseScale = 1.8f,
        transparency = 0.3f,
        flowSpeed = 0.5f,
        dripStrength = 0.7f,
        dripSpeed = 0.6f,
        gravityInfluence = 0.6f,
        coreMode = 2,  // Neon
        particleCount = 35f,
        particleScale = 0.02f,
        glowIntensity = 2.2f,
    )

    val COSMIC_VOID = GlowingSphereParams(
        rimColor = Color(0.4f, 0.9f, 1.0f, 1.0f),
        coreColor = Color(0.05f, 0.1f, 0.3f, 0.3f),
        liquidColor = Color(0.2f, 0.6f, 0.9f, 0.6f),
        radius = 0.32f,
        rimPower = 3.2f,
        rimThickness = 0.06f,
        distortionStrength = 0.05f,
        noiseScale = 3.0f,
        transparency = 0.2f,
        flowSpeed = 0.8f,
        dripStrength = 0.3f,
        dripSpeed = 1.2f,
        gravityInfluence = 0.9f,
        coreMode = 0,  // Particles
        particleCount = 50f,
        particleScale = 0.008f,
        glowIntensity = 1.0f,
    )

    val TOXIC_SLIME = GlowingSphereParams(
        rimColor = Color(0.5f, 1.0f, 0.0f, 1.0f),
        coreColor = Color(0.3f, 0.8f, 0.2f, 0.6f),
        liquidColor = Color(0.7f, 1.0f, 0.3f, 0.8f),
        radius = 0.36f,
        rimPower = 2.2f,
        rimThickness = 0.1f,
        distortionStrength = 0.22f,
        noiseScale = 5.5f,
        transparency = 0.65f,
        flowSpeed = 1.5f,
        dripStrength = 1.2f,
        dripSpeed = 1.8f,
        gravityInfluence = 1.3f,
        coreMode = 1,  // Lava
        particleCount = 25f,
        particleScale = 0.03f,
        glowIntensity = 1.5f,
    )

    val ENERGY_CORE = GlowingSphereParams(
        rimColor = Color(1.0f, 0.9f, 0.2f, 1.0f),
        coreColor = Color(1.0f, 0.3f, 0.0f, 0.7f),
        liquidColor = Color(1.0f, 0.6f, 0.0f, 0.9f),
        radius = 0.33f,
        rimPower = 4.0f,
        rimThickness = 0.05f,
        distortionStrength = 0.1f,
        noiseScale = 2.0f,
        transparency = 0.8f,
        flowSpeed = 2.0f,
        dripStrength = 0.4f,
        dripSpeed = 0.7f,
        gravityInfluence = 0.5f,
        coreMode = 2,  // Neon
        particleCount = 32f,
        particleScale = 0.018f,
        glowIntensity = 2.5f,
    )

    val LIQUID_METAL = GlowingSphereParams(
        rimColor = Color(0.9f, 0.9f, 1.0f, 1.0f),
        coreColor = Color(0.6f, 0.6f, 0.7f, 0.5f),
        liquidColor = Color(0.8f, 0.8f, 0.9f, 0.85f),
        radius = 0.37f,
        rimPower = 2.5f,
        rimThickness = 0.08f,
        distortionStrength = 0.14f,
        noiseScale = 3.5f,
        transparency = 0.55f,
        flowSpeed = 1.1f,
        dripStrength = 0.9f,
        dripSpeed = 1.3f,
        gravityInfluence = 1.0f,
        coreMode = 1,  // Lava
        particleCount = 30f,
        particleScale = 0.022f,
        glowIntensity = 1.3f,
    )

    val GALACTIC_STORM = GlowingSphereParams(
        rimColor = Color(0.7f, 0.2f, 1.0f, 1.0f),
        coreColor = Color(0.3f, 0.1f, 0.5f, 0.6f),
        liquidColor = Color(0.9f, 0.4f, 1.0f, 0.8f),
        radius = 0.39f,
        rimPower = 3.0f,
        rimThickness = 0.1f,
        distortionStrength = 0.15f,
        noiseScale = 4.0f,
        transparency = 0.5f,
        flowSpeed = 1.0f,
        dripStrength = 0.8f,
        dripSpeed = 1.2f,
        gravityInfluence = 0.7f,
        coreMode = 0,  // Particles
        particleCount = 45f,
        particleScale = 0.02f,
        glowIntensity = 1.7f,
    )

    val SOLAR_FLARE = GlowingSphereParams(
        rimColor = Color(1.0f, 0.6f, 0.0f, 1.0f),
        coreColor = Color(1.0f, 0.3f, 0.0f, 0.7f),
        liquidColor = Color(1.0f, 0.8f, 0.4f, 0.9f),
        radius = 0.34f,
        rimPower = 3.8f,
        rimThickness = 0.09f,
        distortionStrength = 0.2f,
        noiseScale = 3.8f,
        transparency = 0.6f,
        flowSpeed = 1.5f,
        dripStrength = 1.1f,
        dripSpeed = 1.6f,
        gravityInfluence = 1.2f,
        coreMode = 1,  // Lava
        particleCount = 28f,
        particleScale = 0.018f,
        glowIntensity = 2.0f,
    )

    val QUANTUM_REALM = GlowingSphereParams(
        rimColor = Color(0.4f, 1.0f, 0.9f, 1.0f),
        coreColor = Color(0.2f, 0.8f, 0.7f, 0.5f),
        liquidColor = Color(0.6f, 1.0f, 0.8f, 0.7f),
        radius = 0.35f,
        rimPower = 2.6f,
        rimThickness = 0.07f,
        distortionStrength = 0.1f,
        noiseScale = 2.2f,
        transparency = 0.4f,
        flowSpeed = 0.9f,
        dripStrength = 0.6f,
        dripSpeed = 1.0f,
        gravityInfluence = 0.8f,
        coreMode = 2,  // Neon
        particleCount = 40f,
        particleScale = 0.02f,
        glowIntensity = 1.9f,
    )

    // Добавлен пресет для режима Liquid Glass
    val LiquidGlassPreset = GlowingSphereParams(
        rimColor = Color(0.8f, 0.9f, 1.0f, 1.0f), // Светло-голубой обод
        coreColor = Color(0.5f, 0.7f, 1.0f, 0.5f), // Полупрозрачный синий центр
        liquidColor = Color(0.8f, 0.9f, 1.0f, 0.8f), // Светло-голубая жидкость
        radius = 0.4f,
        rimPower = 3.0f,
        rimThickness = 0.1f,
        distortionStrength = 0.2f,
        noiseScale = 4.0f,
        transparency = 0.6f,
        flowSpeed = 1.2f,
        dripStrength = 0.7f,
        dripSpeed = 1.0f,
        gravityInfluence = 1.0f,
        coreMode = 3, // Liquid Glass Mode
        particleCount = 0f, // Частицы не используются в этом режиме
        particleScale = 0f,
        glowIntensity = 1.5f
    )

    val all = listOf(
        "Icy Void" to ICY_VOID,
        "Inferno Lava" to INFERNO_LAVA,
        "Neon Portal" to NEON_PORTAL,
        "Cosmic Void" to COSMIC_VOID,
        "Toxic Slime" to TOXIC_SLIME,
        "Energy Core" to ENERGY_CORE,
        "Liquid Metal" to LIQUID_METAL,
        "Galactic Storm" to GALACTIC_STORM,
        "Solar Flare" to SOLAR_FLARE,
        "Quantum Realm" to QUANTUM_REALM,
        "Liquid Glass" to LiquidGlassPreset // Новый пресет
    )
}

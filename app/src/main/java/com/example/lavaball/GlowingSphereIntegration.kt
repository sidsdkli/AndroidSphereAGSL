// package com.example.lavaball
//
// // ============================================================================
// // INTEGRATION EXAMPLES - How to use GlowingSphere in your app
// // ============================================================================
//
// /**
//  * Примеры интеграции компонента GlowingSphere в различные сценарии приложений.
//  * Используйте эти примеры как основу для ваших собственных реализаций.
//  */
//
// import androidx.compose.foundation.background
// import androidx.compose.foundation.layout.Box
// import androidx.compose.foundation.layout.Column
// import androidx.compose.foundation.layout.fillMaxSize
// import androidx.compose.foundation.layout.padding
// import androidx.compose.material3.Button
// import androidx.compose.material3.Text
// import androidx.compose.runtime.Composable
// import androidx.compose.runtime.getValue
// import androidx.compose.runtime.mutableStateOf
// import androidx.compose.runtime.remember
// import androidx.compose.runtime.setValue
// import androidx.compose.ui.Alignment
// import androidx.compose.ui.Modifier
// import androidx.compose.ui.graphics.Color
// import androidx.compose.ui.unit.dp
//
// // ============================================================================
// // EXAMPLE 1: GAME UI - Energy Bar/Shield Indicator
// // ============================================================================
//
// /**
//  * Использование GlowingSphere как индикатора энергии/здоровья персонажа в игре
//  *
//  * Особенности:
//  * - Сфера отражает текущий уровень энергии через glowIntensity и transparency
//  * - Цвет меняется в зависимости от статуса (здоровье/урон/щит)
//  * - Анимация интенсивности при активации способности
//  */
//
// @Composable
// fun GameEnergyShieldUI(
//     energyPercent: Float = 0.75f,  // 0..100%
//     isShielded: Boolean = false,
//     isAttacking: Boolean = false
// ) {
//     var params by remember { mutableStateOf(GlowingSphereParams()) }
//
//     // Обновляем параметры на основе состояния игры
//     params = when {
//         isAttacking -> params.copy(
//             rimColor = Color(1.0f, 0.0f, 0.0f, 1.0f),           // Red - Attacking
//             glowIntensity = 2.5f,
//             flowSpeed = 2.0f,
//             coreMode = 2  // Neon для интенсивности
//         )
//         isShielded -> params.copy(
//             rimColor = Color(0.0f, 1.0f, 0.5f, 1.0f),           // Green - Shield active
//             glowIntensity = 1.8f,
//             transparency = 0.8f,
//             coreMode = 0  // Particles для щита
//         )
//         else -> params.copy(
//             rimColor = Color(0.2f, 0.8f, 1.0f, 1.0f),           // Blue - Normal
//             glowIntensity = 0.5f + energyPercent * 1.5f,
//             transparency = 0.3f + energyPercent * 0.5f,
//             coreMode = 1  // Lava для нормального состояния
//         )
//     }
//
//     Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
//         GlowingSphereScreen()  // Основная сфера
//
//         // Оверлей с информацией
//         Column(
//             modifier = Modifier
//                 .align(Alignment.BottomCenter)
//                 .padding(16.dp)
//         ) {
//             Text(
//                 "Energy: ${"%.0f".format(energyPercent * 100)}%",
//                 color = Color.White
//             )
//             Text(
//                 when {
//                     isAttacking -> "STATUS: ATTACKING"
//                     isShielded -> "STATUS: SHIELDED"
//                     else -> "STATUS: NORMAL"
//                 },
//                 color = Color.Yellow
//             )
//         }
//     }
// }
//
// // ============================================================================
// // EXAMPLE 2: VFX SHOWCASE - Portfolio/Demo Screen
// // ============================================================================
//
// /**
//  * Демонстрационный экран всех возможностей GlowingSphere
//  * Переключение между предустановками с описанием
//  */
//
// @Composable
// fun GlowingSphereVFXShowcase() {
//     var currentPresetIndex by remember { mutableStateOf(0) }
//     val presets = GlowingSpherePresets.all
//     val (presetName, presetParams) = presets[currentPresetIndex]
//
//     var displayParams by remember { mutableStateOf(presetParams) }
//
//     Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
//         // Сфера с текущим пресетом
//         var params by remember { mutableStateOf(displayParams) }
//         var iTime by remember { mutableStateOf(0f) }
//         var iResolution by remember { mutableStateOf(androidx.compose.ui.unit.IntSize(1, 1)) }
//
//         // [Используйте GlowingSphereScreen здесь]
//
//         // UI для навигации
//         Column(
//             modifier = Modifier
//                 .fillMaxSize()
//                 .padding(16.dp)
//         ) {
//             Text(
//                 "VFX Preset: $presetName",
//                 color = Color.Cyan,
//                 modifier = Modifier.align(Alignment.CenterHorizontally)
//             )
//
//             // Кнопки для переключения пресетов
//             Column(modifier = Modifier.align(Alignment.CenterHorizontally)) {
//                 Button(onClick = {
//                     currentPresetIndex = (currentPresetIndex - 1 + presets.size) % presets.size
//                     displayParams = presets[currentPresetIndex].second
//                 }) {
//                     Text("← Previous")
//                 }
//
//                 Button(onClick = {
//                     currentPresetIndex = (currentPresetIndex + 1) % presets.size
//                     displayParams = presets[currentPresetIndex].second
//                 }) {
//                     Text("Next →")
//                 }
//             }
//         }
//     }
// }
//
// // ============================================================================
// // EXAMPLE 3: LOADING SCREEN - Progress Indicator
// // ============================================================================
//
// /**
//  * Использование GlowingSphere как анимированного индикатора загрузки
//  *
//  * Особенности:
//  * - Сфера пульсирует при загрузке
//  * - Цвет и интенсивность отражают прогресс
//  * - Перезарядка завершена при 100%
//  */
//
// @Composable
// fun GlowingSphereLoadingScreen(
//     progress: Float = 0f,  // 0..1
//     label: String = "Loading..."
// ) {
//     var params by remember {
//         mutableStateOf(GlowingSpherePresets.ENERGY_CORE.copy(
//             glowIntensity = 1.0f + progress * 1.5f,
//             flowSpeed = 0.5f + progress * 2.0f,
//             rimThickness = 0.05f + progress * 0.1f
//         ))
//     }
//
//     // Обновляем интенсивность и скорость в зависимости от прогресса
//     params = params.copy(
//         glowIntensity = 1.0f + progress * 1.5f,
//         flowSpeed = 0.5f + progress * 2.0f,
//         transparency = 0.3f + progress * 0.5f
//     )
//
//     Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
//         GlowingSphereScreen()
//
//         Column(
//             modifier = Modifier
//                 .align(Alignment.BottomCenter)
//                 .padding(32.dp)
//         ) {
//             Text(label, color = Color.White)
//             Text(
//                 "${"%.0f".format(progress * 100)}%",
//                 color = Color.Cyan
//             )
//         }
//     }
// }
//
// // ============================================================================
// // EXAMPLE 4: SETTINGS/PROFILE - User Customization
// // ============================================================================
//
// /**
//  * Интеграция GlowingSphere в экран профиля/настроек
//  * Пользователь может создать и сохранить свой кастомный шейдер
//  */
//
// @Composable
// fun UserProfileWithCustomSphere(
//     userName: String = "Player",
//     userLevel: Int = 42
// ) {
//     var params by remember { mutableStateOf(randomGlowingSphereParams()) }
//
//     Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
//         // Маленькая сфера с кастомным пресетом пользователя
//         Box(
//             modifier = Modifier
//                 .fillMaxSize(0.5f)
//                 .align(Alignment.TopCenter)
//         ) {
//             GlowingSphereScreen()
//         }
//
//         // Профильная информация
//         Column(
//             modifier = Modifier
//                 .align(Alignment.BottomCenter)
//                 .padding(32.dp)
//         ) {
//             Text(userName, color = Color.White)
//             Text("Level $userLevel", color = Color.Yellow)
//             Text(
//                 "Sphere Theme: Custom",
//                 color = Color.Cyan
//             )
//         }
//     }
// }
//
// // ============================================================================
// // EXAMPLE 5: MEDITATION/RELAX APP - Animated Background
// // ============================================================================
//
// /**
//  * GlowingSphere как успокаивающий фон для приложения медитации
//  * Плавная, неинвазивная анимация
//  */
//
// @Composable
// fun RelaxationScreen(
//     sessionTime: Float = 0f  // Время сеанса в секундах
// ) {
//     var params by remember {
//         mutableStateOf(
//             GlowingSphereParams(
//                 rimColor = Color(0.4f, 0.9f, 1.0f, 0.8f),       // Soft cyan
//                 coreColor = Color(0.1f, 0.3f, 0.6f, 0.3f),      // Deep blue
//                 liquidColor = Color(0.3f, 0.8f, 0.9f, 0.6f),    // Light cyan
//                 flowSpeed = 0.3f,           // Очень медленно
//                 dripSpeed = 0.4f,
//                 glowIntensity = 0.8f,       // Мягкое свечение
//                 transparency = 0.2f,
//                 radius = 0.35f,
//                 coreMode = 0  // Particles - спокойные звёзды
//             )
//         )
//     }
//
//     Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
//         GlowingSphereScreen()
//
//         Column(
//             modifier = Modifier
//                 .fillMaxSize()
//                 .padding(24.dp),
//             verticalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly
//         ) {
//             Text(
//                 "Meditation Session",
//                 color = Color.White,
//                 fontSize = androidx.compose.material3.LocalTextStyle.current.fontSize
//             )
//
//             Text(
//                 "Time: ${"%.1f".format(sessionTime / 60f)} min",
//                 color = Color.Cyan
//             )
//         }
//     }
// }
//
// // ============================================================================
// // EXAMPLE 6: PARTICLE EFFECT - Combat VFX
// // ============================================================================
//
// /**
//  * GlowingSphere как эффект взрыва/удара в боевой игре
//  */
//
// @Composable
// fun CombatExplosionEffect(
//     explosionPhase: Float = 0f  // 0..1, 0=start, 1=finished
// ) {
//     var params by remember {
//         mutableStateOf(GlowingSpherePresets.INFERNO_LAVA)
//     }
//
//     // Интенсифицируется в начале взрыва, затем затухает
//     val intensity = if (explosionPhase < 0.5f) {
//         // Фаза расширения (0..0.5)
//         1.0f + explosionPhase * 4f
//     } else {
//         // Фаза затухания (0.5..1.0)
//         3.0f - (explosionPhase - 0.5f) * 4f
//     }
//
//     params = params.copy(
//         glowIntensity = intensity,
//         radius = 0.25f + explosionPhase * 0.2f,
//         flowSpeed = 2.0f + explosionPhase * 1.0f,
//         dripStrength = 0.5f + explosionPhase * 0.5f
//     )
//
//     Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
//         GlowingSphereScreen()
//     }
// }
//
// // ============================================================================
// // EXAMPLE 7: SYNC WITH AUDIO - Music Visualization
// // ============================================================================
//
// /**
//  * GlowingSphere реагирует на аудио (басс, частоты и т.д.)
//  */
//
// @Composable
// fun AudioReactiveGlowingSphere(
//     bassBeat: Float = 0f,              // 0..1
//     midFrequency: Float = 0.5f,        // 0..1
//     highFrequency: Float = 0.3f        // 0..1
// ) {
//     var params by remember { mutableStateOf(GlowingSphereParams()) }
//
//     // Баск влияет на размер и свечение
//     // Mid-частоты влияют на скорость анимации
//     // High-частоты влияют на интенсивность капель
//
//     params = params.copy(
//         radius = 0.30f + bassBeat * 0.15f,
//         glowIntensity = 1.0f + bassBeat * 2.0f,
//         flowSpeed = 0.5f + midFrequency * 2.0f,
//         dripStrength = 0.3f + highFrequency * 0.7f,
//         rimThickness = 0.05f + bassBeat * 0.1f
//     )
//
//     Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
//         GlowingSphereScreen()
//     }
// }
//
// // ============================================================================
// // EXAMPLE 8: TRANSITION EFFECT - Screen Transition
// // ============================================================================
//
// /**
//  * GlowingSphere как переходной эффект между экранами
//  */
//
// @Composable
// fun ScreenTransitionEffect(
//     transitionProgress: Float = 0f  // 0..1
// ) {
//     var params by remember {
//         mutableStateOf(GlowingSpherePresets.NEON_PORTAL)
//     }
//
//     // На 0% - маленькая сфера, на 100% - большая, затухает
//     params = params.copy(
//         radius = 0.05f + transitionProgress * 0.6f,
//         glowIntensity = 0.5f + transitionProgress * 2.0f,
//         transparency = 0.0f + transitionProgress * 1.0f
//     )
//
//     Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
//         GlowingSphereScreen()
//     }
// }
//
// // ============================================================================
// // USAGE IN YOUR APP
// // ============================================================================
//
// /**
//  * ШАГИ ДЛЯ ИНТЕГРАЦИИ:
//  *
//  * 1. Скопируйте файлы GlowingSphere.kt, GlowingSpherePresets.kt
//  *
//  * 2. Используйте один из примеров выше:
//  *    - GameEnergyShieldUI() для игр
//  *    - GlowingSphereVFXShowcase() для портфолио
//  *    - GlowingSphereLoadingScreen() для загрузки
//  *    - RelaxationScreen() для приложений медитации
//  *    - CombatExplosionEffect() для боевых эффектов
//  *    - AudioReactiveGlowingSphere() для музыкальной визуализации
//  *    - ScreenTransitionEffect() для переходов
//  *
//  * 3. Настройте параметры под ваши потребности
//  *
//  * 4. Синхронизируйте с вашей логикой приложения
//  */
//
//

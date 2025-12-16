// ============================================================================
// QUICK START GUIDE - Glowing Dripping Sphere AGSL Shader
// ============================================================================

/*
 * INSTALLATION & SETUP
 * ====================
 * 
 * 1. Убедитесь, что вы используете Android 13+ (API 33+)
 *    в build.gradle.kts:
 * 
 *    android {
 *        compileSdk 34
 *        targetSdk 34
 *        ...
 *    }
 * 
 * 2. Скопируйте эти файлы в app/src/main/java/com/example/lavaball/:
 *    - GlowingSphere.kt      (главный компонент + шейдер)
 *    - GlowingSpherePresets.kt (готовые конфигурации)
 * 
 * 3. Обновите MainActivity.kt:
 *    В onCreate(), используйте GlowingSphereScreen() вместо старого экрана
 * 
 * 4. Запустите приложение на устройстве или эмуляторе Android 13+
 * 
 * ====================
 */

// ============================================================================
// EXAMPLE 1: Использование с предустановками
// ============================================================================

/*
// Просто запустите одну из готовых конфигураций:

@Composable
fun MyCustomScreen() {
    var params by remember { mutableStateOf(GlowingSpherePresets.INFERNO_LAVA) }
    
    GlowingSphereScreen()  // Это уже использует randomParams() по умолчанию
}

// Доступные предустановки:
// - GlowingSpherePresets.ICY_VOID
// - GlowingSpherePresets.INFERNO_LAVA
// - GlowingSpherePresets.NEON_PORTAL
// - GlowingSpherePresets.COSMIC_VOID
// - GlowingSpherePresets.TOXIC_SLIME
// - GlowingSpherePresets.ENERGY_CORE
// - GlowingSpherePresets.LIQUID_METAL
*/

// ============================================================================
// EXAMPLE 2: Создание пользовательской конфигурации
// ============================================================================

/*
val customSphere = GlowingSphereParams(
    rimColor = Color(1.0f, 0.5f, 0.0f, 1.0f),        // Оранжевый обод
    coreColor = Color(0.5f, 0.2f, 0.0f, 0.7f),       // Коричневое ядро
    liquidColor = Color(1.0f, 0.7f, 0.2f, 0.9f),     // Золотая жидкость
    radius = 0.36f,
    rimPower = 3.0f,
    rimThickness = 0.09f,
    distortionStrength = 0.16f,
    noiseScale = 4.0f,
    transparency = 0.65f,
    flowSpeed = 1.2f,
    dripStrength = 0.95f,
    dripSpeed = 1.3f,
    gravityInfluence = 1.0f,
    coreMode = 1,  // Lava mode
    particleCount = 28f,
    particleScale = 0.02f,
    glowIntensity = 1.6f,
)

// Используйте в экране:
@Composable
fun MyGoldenSphere() {
    var params by remember { mutableStateOf(customSphere) }
    GlowingSphereScreen()  // Параметры передаются через remember
}
*/

// ============================================================================
// EXAMPLE 3: Изменение параметров в реальном времени
// ============================================================================

/*
// В ControlPanel уже есть слайдеры для всех параметров:
// - RGB слайдеры для трёх цветов
// - Слайдеры для сферы (radius, rim power, distortion, etc.)
// - Слайдеры для анимации и физики (flow speed, drip strength, gravity)
// - Выбор режима ядра (Particles/Lava/Neon)
// - Управление частицами и свечением

// Все изменения применяются в реальном времени благодаря:
// - LaunchedEffect для обновления времени (iTime)
// - setFloatUniform() для отправки параметров в шейдер каждый кадр
// - Composable recomposition при изменении состояния
*/

// ============================================================================
// EXAMPLE 4: Полный цикл жизни шейдера
// ============================================================================

/*
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun GlowingSphereScreen() {
    // 1. ИНИЦИАЛИЗАЦИЯ СОСТОЯНИЯ
    var params by remember { mutableStateOf(randomGlowingSphereParams()) }
    var iTime by remember { mutableStateOf(0f) }
    var iResolution by remember { mutableStateOf(IntSize(1, 1)) }
    
    // 2. СОЗДАНИЕ ШЕЙДЕРА
    val shader = remember { RuntimeShader(GLOWING_SPHERE_SHADER) }
    
    // 3. ЗАПУСК АНИМАЦИИ (обновление iTime каждый кадр)
    LaunchedEffect(Unit) {
        val startTime = withFrameNanos { it }
        while (true) {
            withFrameNanos {
                iTime = (it - startTime).toFloat() / 1_000_000_000
            }
        }
    }
    
    // 4. ОТПРАВКА ПАРАМЕТРОВ В ШЕЙДЕР
    shader.setFloatUniform("iResolution", iResolution.width.toFloat(), iResolution.height.toFloat())
    shader.setFloatUniform("iTime", iTime)
    shader.setFloatUniform("rimColor", params.rimColor.red, params.rimColor.green, ...)
    // ... остальные параметры ...
    
    // 5. РЕНДЕРИНГ ЧЕРЕЗ CANVAS
    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(ShaderBrush(shader))
        }
        
        // 6. UI ДЛЯ УПРАВЛЕНИЯ ПАРАМЕТРАМИ
        ControlPanel(params, onParamsChange = { params = it }, ...)
    }
}
*/

// ============================================================================
// SHADER TECHNIQUES EXPLAINED
// ============================================================================

/*
 * АГСЛ ТЕХНИКИ, ИСПОЛЬЗОВАННЫЕ В ШЕЙДЕРЕ
 * =======================================
 * 
 * 1. PERLIN NOISE (hash + noise functions)
 *    - hash(): простая псевдослучайная функция
 *    - noise(): интерполированный шум Перлина
 *    - fbm(): Fractal Brownian Motion (5 октав) для детализации
 * 
 * 2. FRESNEL EFFECT (rim glow)
 *    fresnel = pow(1.0 - abs(sphereDist / rimThickness), rimPower)
 *    rimGlow = exp(-abs(sphereDist) * 5.0 / rimThickness)
 *    
 *    Создаёт реалистичное свечение на краях сферы.
 * 
 * 3. DRIP SIMULATION (honey-like physics)
 *    - Капли движутся по направлению гравитации
 *    - Используется параметр "phase" для создания эффекта падения
 *    - smoothstep() для плавного переходов (tapering effect)
 * 
 * 4. SPHERE BOUNDARY (signed distance function)
 *    sphereDist = dist - radius
 *    sphereMask = 1.0 - smoothstep(radius - 0.05, radius, dist)
 *    
 *    Точный контур сферы с мягкими краями.
 * 
 * 5. CORE MODES (3 различных эффекта внутри сферы)
 *    Mode 0: particleCore() - случайные частицы, вращающиеся вокруг центра
 *    Mode 1: lavaCore()     - турбулентный шум и завихрения
 *    Mode 2: neonCore()     - пульсирующие кольца энергии
 * 
 * 6. TEMPORAL ANIMATION
 *    Все эффекты связаны с iTime:
 *    - Частицы вращаются: angle += t * 0.2
 *    - Лава бурлит: turbulence(uv, t * flowSpeed)
 *    - Неон пульсирует: sin(t * flowSpeed * 2.0)
 *    - Капли падают: phase = fract(t * speed)
 * 
 * 7. COLOR COMPOSITION (blending)
 *    color = coreFinal * sphereMask
 *    color += liquidFinal * dripStrength
 *    color += rimFinal * fresnel
 *    
 *    Слои комбинируются для финального результата.
 */

// ============================================================================
// PERFORMANCE TIPS
// ============================================================================

/*
 * ОПТИМИЗАЦИЯ ПРОИЗВОДИТЕЛЬНОСТИ
 * ================================
 * 
 * 1. ИСПОЛЬЗУЙТЕ МЕДИУМ-PRECISION (half)
 *    Для цветов и координат в области рендера используйте half вместо float
 *    если точность <0.1% приемлема. Это даёт 2x ускорение на мобильных.
 * 
 * 2. МИНИМИЗИРУЙТЕ УСЛОВНЫЕ ОПЕРАТОРЫ
 *    if (coreMode == 0) { ... } else if (coreMode == 1) { ... }
 *    Условные ветвления дорого на GPU. Используйте mix(), smoothstep(), step().
 * 
 * 3. ОГРАНИЧЬТЕ ЦИКЛЫ
 *    const int MAX_PARTICLES = 64;  // Жёсткое ограничение
 *    for (int i = 0; i < MAX_PARTICLES; i++) {
 *        if (i >= particleCount) break;  // Ранний выход
 *    }
 * 
 * 4. ПЕРЕИСПОЛЬЗУЙТЕ ВЫЧИСЛЕНИЯ
 *    float3 uv_scaled = uv * noiseScale;  // Вычислите один раз
 *    float n1 = noise(uv_scaled);
 *    float n2 = fbm(uv_scaled);
 * 
 * 5. ИЗБЕГАЙТЕ ДОРОГИХ ФУНКЦИЙ В ПЕТЛЯХ
 *    - sin(), cos(), atan() — дорогие, но необходимые для анимации
 *    - sqrt() — дорогой, используйте когда возможно
 *    - pow() — средне-дорогой, используйте с низкими экспонентами
 * 
 * 6. ПРОФИЛИРУЙТЕ НА РЕАЛЬНЫХ УСТРОЙСТВАХ
 *    Android GPU Inspector (AGI) или Perfetto для анализа производительности
 */

// ============================================================================
// TROUBLESHOOTING
// ============================================================================

/*
 * ПРОБЛЕМА: Шейдер не компилируется
 * РЕШЕНИЕ:
 * 1. Проверьте синтаксис AGSL (похож на GLSL, но не идентичен)
 * 2. Убедитесь, что все uniforms объявлены перед main()
 * 3. Проверьте совместимость типов (float vs half, int vs float)
 * 4. Логируйте ошибки в Logcat: "AGSL compilation failed"
 * 
 * ПРОБЛЕМА: Параметры не обновляются
 * РЕШЕНИЕ:
 * 1. Убедитесь, что setFloatUniform() вызывается каждый кадр
 * 2. Проверьте имена uniforms (чувствительны к регистру)
 * 3. Используйте правильные функции:
 *    - setFloatUniform() для float и float2/3/4
 *    - setIntUniform() для int
 *    - setInputShader() для shader samplers
 * 
 * ПРОБЛЕМА: Производительность низкая
 * РЕШЕНИЕ:
 * 1. Уменьшите noiseScale (влияет на fbm iterations)
 * 2. Уменьшите particleCount
 * 3. Снизьте rimThickness (меньше вычислений на краях)
 * 4. Используйте более простой coreMode (например, Neon вместо Lava)
 * 
 * ПРОБЛЕМА: Изображение выглядит странно/размыто
 * РЕШЕНИЕ:
 * 1. Проверьте значения цветов (0.0..1.0, не 0..255)
 * 2. Убедитесь, что iResolution передаёт правильные размеры
 * 3. Проверьте, что alpha в colors находится в диапазоне 0.0..1.0
 */

// ============================================================================
// CUSTOMIZATION IDEAS
// ============================================================================

/*
 * ИДЕИ ДЛЯ РАСШИРЕНИЯ
 * ===================
 * 
 * 1. ДОБАВИТЬ БОЛЬШЕ РЕЖИМОВ ЯДРА
 *    - Plasma waves (волны плазмы)
 *    - Crystal growth (рост кристаллов)
 *    - Void singularity (чёрная дыра)
 * 
 * 2. ФИЗИКА КАПЕЛЬ
 *    - Столкновение капель друг с другом
 *    - Деформация при скорости
 *    - Отскок от края сферы
 * 
 * 3. ИНТЕРАКТИВНОСТЬ
 *    - Сенсорный контроль для изменения направления гравитации
 *    - Встряхивание девайса → изменение distortionStrength
 *    - Нажатие → срок капель
 * 
 * 4. МУЛЬТИПЛЕКСИРОВАНИЕ
 *    - Несколько сфер с разными конфигурациями
 *    - Сфера внутри сферы (nested spheres)
 *    - Связанные сферы (синхронная анимация)
 * 
 * 5. ИНТЕГРАЦИЯ С ИГРОЙ
 *    - Использовать как игровой объект UI
 *    - Менять параметры в зависимости от игрового события
 *    - Энергия / здоровье персонажа = glowIntensity / transparency
 */

// ============================================================================


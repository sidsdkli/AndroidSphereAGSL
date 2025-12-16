# 🌟 Glowing Dripping Sphere - ПОЛНЫЙ ПАКЕТ

## 📦 Содержимое пакета

### Основные файлы:
1. **GlowingSphere.kt** (570 строк)
   - AGSL-шейдер `GLOWING_SPHERE_SHADER`
   - Data class `GlowingSphereParams` для управления состоянием
   - Функция `GlowingSphereScreen()` — главный Composable экран
   - Функция `ControlPanel()` — интерфейс управления со слайдерами
   - Вспомогательные функции для UI

2. **GlowingSpherePresets.kt** (117 строк)
   - 7 готовых конфигураций (presets):
     - Icy Void (ледяная пустота)
     - Inferno Lava (адская лава)
     - Neon Portal (неоновый портал)
     - Cosmic Void (космическая пустота)
     - Toxic Slime (токсичный слизь)
     - Energy Core (ядро энергии)
     - Liquid Metal (жидкий металл)

3. **GlowingSphereTests.kt** (298 строк)
   - Юнит-тесты для проверки параметров
   - Интеграционные тесты для предустановок
   - Стресс-тесты для производительности
   - Регрессионные тесты для консистентности

4. **MainActivity.kt** (обновлен)
   - Использует `GlowingSphereScreen()` вместо старого экрана

### Документация:
1. **GLOWING_SPHERE_README.md**
   - Полный обзор возможностей
   - Описание всех параметров (18+)
   - Примеры использования
   - Технические детали AGSL

2. **GLOWING_SPHERE_GUIDE.md**
   - Quick Start руководство
   - Примеры кода
   - Объяснение AGSL техник
   - Советы по оптимизации
   - Troubleshooting

---

## 🎨 Ключевые особенности

### ✨ Визуальные эффекты:
- ✅ Электрический ободок с Fresnel эффектом (Rim Glow)
- ✅ Три режима ядра (Particle/Lava/Neon)
- ✅ Реалистичная стекающая жидкость (медо-подобная физика)
- ✅ Деформация формы сферы (distortion wobble)
- ✅ Turulent noise для лавы
- ✅ Звёздное поле для режима Particles
- ✅ Пульсирующие кольца для режима Neon

### 🎮 Управление:
- ✅ 18+ интерактивных слайдеров
- ✅ RGB-слайдеры для трёх отдельных цветов
- ✅ Выбор режима ядра (3 кнопки)
- ✅ Кнопка "RANDOMIZE" для генерации случайных комбинаций
- ✅ 7 готовых предустановок

### ⚡ Производительность:
- ✅ Оптимизировано для Android 13+
- ✅ Использует AGSL с минимумом условных операторов
- ✅ Fractal Brownian Motion (fBm) для шума
- ✅ Эффективные функции (sin, cos, atan) для анимации
- ✅ Ограниченные циклы (MAX_PARTICLES = 64)

### 🧪 Тестирование:
- ✅ Юнит-тесты для всех параметров
- ✅ Тесты на граничные значения
- ✅ Стресс-тесты для быстрых изменений
- ✅ Проверка консистентности предустановок

---

## 📊 Структура параметров

```
GlowingSphereParams
├── Colors (3)
│   ├── rimColor: Color (0.6..1.0 rgb, для ободка)
│   ├── coreColor: Color (для ядра)
│   └── liquidColor: Color (для капель)
│
├── Sphere (6)
│   ├── radius: Float (0.15..0.55)
│   ├── rimPower: Float (0.5..5.0)
│   ├── rimThickness: Float (0.01..0.2)
│   ├── distortionStrength: Float (0.0..0.5)
│   ├── noiseScale: Float (1.0..10.0)
│   └── transparency: Float (0.0..1.0)
│
├── Animation & Physics (4)
│   ├── flowSpeed: Float (0.1..3.0)
│   ├── dripStrength: Float (0.0..1.5)
│   ├── dripSpeed: Float (0.1..3.0)
│   └── gravityInfluence: Float (0.0..2.0)
│
└── Core & Particles (4)
    ├── coreMode: Int (0=Particles, 1=Lava, 2=Neon)
    ├── particleCount: Float (1..64)
    ├── particleScale: Float (0.005..0.1)
    └── glowIntensity: Float (0.1..3.0)
```

---

## 🚀 Быстрый старт

### 1. Копирование файлов
```
app/src/main/java/com/example/lavaball/
├── GlowingSphere.kt          (ГЛАВНЫЙ ФАЙЛ)
├── GlowingSpherePresets.kt   (опционально)
├── GlowingSphereTests.kt     (опционально)
└── MainActivity.kt            (обновить)
```

### 2. Обновление MainActivity
```kotlin
class MainActivity : ComponentActivity() {
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LavaBallTheme {
                Surface {
                    GlowingSphereScreen()  // ← ЭТА СТРОКА
                }
            }
        }
    }
}
```

### 3. Требования
- Android SDK 33+ (Android 13+)
- Jetpack Compose (MaterialTheme 3.x)
- RuntimeShader поддержка (AGSL)

### 4. Запуск
- Подключите устройство Android 13+ или эмулятор
- Запустите приложение
- Используйте слайдеры для управления эффектом
- Нажмите "RANDOMIZE" для генерации новых комбинаций

---

## 🎬 Примеры предустановок

### 🧊 Icy Void (Ледяная пустота)
```
Rim Color:      Light Blue (0.6, 0.95, 1.0)
Core Color:     Dark Blue (0.1, 0.4, 0.8)
Liquid Color:   Cyan (0.3, 0.8, 1.0)
Core Mode:      Particles (звёздное поле)
Drip Strength:  0.5 (слабое капание)
```

### 🔥 Inferno Lava (Адская лава)
```
Rim Color:      Bright Red (1.0, 0.2, 0.0)
Core Color:     Orange (1.0, 0.5, 0.0)
Liquid Color:   Yellow (1.0, 0.8, 0.1)
Core Mode:      Lava (турбулентный шум)
Flow Speed:     1.3 (быстрая анимация)
Drip Strength:  1.0 (интенсивное капание)
```

### 💜 Neon Portal (Неоновый портал)
```
Rim Color:      Purple (0.8, 0.0, 1.0)
Core Color:     Dark Purple (0.2, 0.0, 0.6)
Liquid Color:   Magenta (1.0, 0.0, 0.8)
Core Mode:      Neon (пульсирующие кольца)
Glow Intensity: 2.2 (яркое свечение)
```

---

## 🔧 Использование в коде

### Создание кастомной конфигурации
```kotlin
val myConfig = GlowingSphereParams(
    rimColor = Color(1.0f, 0.3f, 0.7f, 1.0f),
    coreColor = Color(0.3f, 0.1f, 0.5f, 0.6f),
    liquidColor = Color(1.0f, 0.5f, 0.8f, 0.8f),
    radius = 0.36f,
    rimPower = 2.8f,
    flowSpeed = 1.1f,
    coreMode = 1,  // Lava
    particleCount = 30f,
    glowIntensity = 1.5f,
)
```

### Переключение между режимами ядра
```kotlin
// Режим 0: Particles (звёздное поле)
params = params.copy(coreMode = 0)

// Режим 1: Lava (турбулентный шум)
params = params.copy(coreMode = 1)

// Режим 2: Neon (пульсирующие кольца)
params = params.copy(coreMode = 2)
```

---

## 📈 Статистика

| Метрика | Значение |
|---------|----------|
| Строк AGSL | ~200 |
| Строк Kotlin UI | ~370 |
| Параметров | 18 |
| Режимов ядра | 3 |
| Готовых предустановок | 7 |
| Максимум частиц | 64 |
| Минимум API | 33 |
| Размер файла | ~40 KB |

---

## 🎓 Технологии

- **AGSL** (Android Graphics Shading Language)
- **RuntimeShader** (Android 13+)
- **Jetpack Compose** (UI/State Management)
- **Kotlin** (Language)
- **Canvas** & **ShaderBrush** (Rendering)

---

## 🐛 Troubleshooting

### Шейдер не компилируется?
→ Проверьте синтаксис AGSL, убедитесь что использование float/half корректно

### Параметры не обновляются?
→ Проверьте что setFloatUniform() вызывается каждый кадр

### Низкая производительность?
→ Уменьшите noiseScale, particleCount, или используйте более простой режим ядра

### Странный внешний вид?
→ Убедитесь что цвета находятся в диапазоне 0.0..1.0, не 0..255

---

## 📝 Лицензия

Код создан для демонстрационных целей. Используйте свободно в своих проектах.

---

## 👨‍💻 Автор

Создано как комплексное решение для научения AGSL шейдерам и Jetpack Compose.

---

## 🔗 Связанные файлы

- GLOWING_SPHERE_README.md — Полная документация
- GLOWING_SPHERE_GUIDE.md — Quick Start & примеры
- GlowingSphere.kt — Главный компонент
- GlowingSpherePresets.kt — Готовые конфигурации
- GlowingSphereTests.kt — Тесты и валидация

---

**Версия: 1.0.0**
**Дата: Декабрь 2025**
**Платформа: Android 13+ (API 33+)**


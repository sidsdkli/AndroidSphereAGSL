package com.example.lavaball

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt
import kotlin.random.Random

// ==========================================
// 1. AGSL SHADER CODE
// ==========================================
// Этот шейдер содержит функции шума и основную логику отрисовки сферы.
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
const val LAVA_SPHERE_SHADER = """
    uniform float2 resolution;
    uniform float time;

    // --- Parameters from UI ---
    uniform float mode; 
    uniform vec4 rimColor;
    uniform vec4 coreColor;
    uniform float rimPower;
    uniform float rimThickness;
    uniform float noiseScale;
    uniform float flowSpeed;
    uniform float coreDensity;
    uniform float distortionStrength;

    // --- Noise Functions ---
    vec2 hash22(vec2 p) {
        p = vec2(dot(p, vec2(127.1, 311.7)), dot(p, vec2(269.5, 183.3)));
        return -1.0 + 2.0 * fract(sin(p) * 43758.5453123);
    }

    float noise(vec2 p) {
        const float K1 = 0.366025404; 
        const float K2 = 0.211324865; 
        vec2 i = floor(p + (p.x + p.y) * K1);
        vec2 a = p - i + (i.x + i.y) * K2;
        vec2 o = (a.x > a.y) ? vec2(1.0, 0.0) : vec2(0.0, 1.0);
        vec2 b = a - o + K2;
        vec2 c = a - 1.0 + 2.0 * K2;
        vec3 h = max(0.5 - vec3(dot(a, a), dot(b, b), dot(c, c)), 0.0);
        vec3 n = h * h * h * h * vec3(dot(a, hash22(i)), dot(b, hash22(i + o)), dot(c, hash22(i + 1.0)));
        return dot(n, vec3(70.0));
    }

    float fbm(vec2 uv) {
        float f = 0.0;
        mat2 m = mat2(1.6, 1.2, -1.2, 1.6);
        f  = 0.5000 * noise(uv); uv = m * uv;
        f += 0.2500 * noise(uv); uv = m * uv;
        f += 0.1250 * noise(uv); uv = m * uv;
        f += 0.0625 * noise(uv); uv = m * uv;
        return f;
    }

    vec2 rotate(vec2 uv, float angle) {
        mat2 rotation = mat2(cos(angle), -sin(angle), sin(angle), cos(angle));
        return uv * rotation;
    }

    vec4 main(float2 fragCoord) {
        // !!! ВАЖНОЕ ИСПРАВЛЕНИЕ: Защита от деления на ноль !!!
        if (resolution.y <= 0.0) {
            return vec4(0.0); // Возвращаем прозрачность, если размер не готов
        }

        vec2 uv = (fragCoord - 0.5 * resolution) / resolution.y;
        
        float baseDist = length(uv);
        float distortion = noise(uv * 3.0 + time * 0.5) * distortionStrength * 0.1;
        float dist = baseDist + distortion;

        float radius = 0.45; // Уменьшил радиус, чтобы шар точно влез в экраны разных форматов

        if (dist > radius + 0.05) { 
            return vec4(0.0);
        }

        vec3 coreFinalColor = vec3(0.0);
        float coreAlpha = 0.0;
        
        int currentMode = int(mode);

        if (currentMode == 0) {
            vec2 particleUV = rotate(uv, time * flowSpeed * 0.2);
            float stars = pow(noise(particleUV * noiseScale * 3.0) * 0.5 + 0.5, 15.0 - coreDensity * 10.0);
            coreFinalColor = coreColor.rgb * stars * 10.0; 
            coreAlpha = stars * smoothstep(0.0, 0.5, baseDist);
        } else if (currentMode == 1) {
            vec2 lavaUV = uv + vec2(time * flowSpeed * 0.1);
            float noiseVal = fbm(lavaUV * noiseScale);
            float lavaIntensity = smoothstep(0.2, 0.8, noiseVal);
            coreFinalColor = coreColor.rgb * lavaIntensity * coreDensity * 2.0;
            coreAlpha = lavaIntensity * coreDensity;
        } else {
             float pulse = sin(time * flowSpeed * 2.0) * 0.1 + 0.9;
             float neonGlow = smoothstep(radius, 0.0, dist) * pulse;
             coreFinalColor = coreColor.rgb * neonGlow * coreDensity;
             coreAlpha = neonGlow * coreDensity;
        }

        float rimFactor = 1.0 - smoothstep(radius - rimThickness, radius, dist);
        float rimIntensity = pow(1.0 - rimFactor, rimPower);
        float rimNoise = noise(rotate(uv, -time) * 10.0 + time * 2.0) * 0.2 + 0.8;
        vec3 rimFinalColor = rimColor.rgb * rimIntensity * rimNoise * 5.0; 

        vec3 finalRGB = mix(coreFinalColor, rimFinalColor, rimIntensity);
        float finalAlpha = max(rimIntensity, coreAlpha);

        // Гарантируем, что альфа не выходит за пределы 0..1
        finalAlpha = clamp(finalAlpha, 0.0, 1.0);

        return vec4(finalRGB * finalAlpha, finalAlpha);
    }
"""

// ==========================================
// 2. STATE & VIEWMODEL
// ==========================================

// Класс данных, хранящий все параметры шара
data class SphereParams(
	val mode: Int = 0, // 0: Particles, 1: Lava, 2: Neon
	val rimColor: Color = Color(0xFFFA00FF), // Розовый неон по умолчанию
	val coreColor: Color = Color(0xFF0033FF), // Синие частицы по умолчанию
	val rimPower: Float = 3.0f,
	val rimThickness: Float = 0.2f,
	val noiseScale: Float = 5.0f,
	val flowSpeed: Float = 1.0f,
	val coreDensity: Float = 0.7f,
	val distortion: Float = 0.0f
)

// Функция для генерации случайных параметров при запуске
fun generateRandomParams(): SphereParams {
	val randomMode = Random.nextInt(3)
	// Генерируем случайные яркие цвета
	val randRimColor = Color(Random.nextFloat(), Random.nextFloat(), Random.nextFloat(), 1f)
	val randCoreColor = Color(Random.nextFloat(), Random.nextFloat(), Random.nextFloat(), 1f)

	return SphereParams(
		mode = randomMode,
		rimColor = randRimColor,
		coreColor = randCoreColor,
		// Задаем разумные диапазоны для случайных значений
		rimPower = Random.nextDouble(1.5, 6.0).toFloat(),
		rimThickness = Random.nextDouble(0.1, 0.4).toFloat(),
		noiseScale = Random.nextDouble(2.0, 10.0).toFloat(),
		flowSpeed = Random.nextDouble(0.2, 2.5).toFloat(),
		coreDensity = Random.nextDouble(0.3, 1.5).toFloat(),
		distortion = Random.nextDouble(0.0, 0.8).toFloat()
	)
}

class LavaSphereViewModel : ViewModel() {
	// Инициализируем со случайными параметрами
	private val _paramsState = MutableStateFlow(generateRandomParams())
	val paramsState: StateFlow<SphereParams> = _paramsState.asStateFlow()

	fun updateParams(newParams: SphereParams) {
		_paramsState.value = newParams
	}

	fun randomize() {
		_paramsState.value = generateRandomParams()
	}
}


// ==========================================
// 3. COMPOSE UI
// ==========================================

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun LavaSphereScreen() {
	val viewModel  by remember { mutableStateOf(LavaSphereViewModel()) }
	val params by viewModel.paramsState.collectAsState()
	var canvasSize by remember { mutableStateOf(IntSize.Zero) }

	// Создаем RuntimeShader один раз
	val shader = remember { RuntimeShader(LAVA_SPHERE_SHADER) }
	val shaderBrush = remember(shader) { ShaderBrush(shader) }

	// Анимация времени для шейдера (зацикленная)
	val infiniteTransition = rememberInfiniteTransition(label = "time")
	val timeAnim by infiniteTransition.animateFloat(
		initialValue = 0f,
		targetValue = 100f, // Просто большое число, чтобы время шло
		animationSpec = infiniteRepeatable(
			animation = tween(60000, easing = LinearEasing), // 60 секунд цикл, очень медленно
			repeatMode = RepeatMode.Restart
		), label = "timeAnim"
	)

	// Обновляем юниформы шейдера при изменении параметров или времени
	LaunchedEffect(params, timeAnim, canvasSize) {
		if (canvasSize.width > 0 && canvasSize.height > 0) {
			shader.setFloatUniform("resolution", canvasSize.width.toFloat(), canvasSize.height.toFloat())
			shader.setFloatUniform("time", timeAnim)
			shader.setFloatUniform("mode", params.mode.toFloat())
			// Передаем цвета как RGBA флоаты
			shader.setFloatUniform("rimColor", params.rimColor.red, params.rimColor.green, params.rimColor.blue, params.rimColor.alpha)
			shader.setFloatUniform("coreColor", params.coreColor.red, params.coreColor.green, params.coreColor.blue, params.coreColor.alpha)
			shader.setFloatUniform("rimPower", params.rimPower)
			shader.setFloatUniform("rimThickness", params.rimThickness)
			shader.setFloatUniform("noiseScale", params.noiseScale)
			shader.setFloatUniform("flowSpeed", params.flowSpeed)
			shader.setFloatUniform("coreDensity", params.coreDensity)
			shader.setFloatUniform("distortionStrength", params.distortion)
		}
	}

	Column(
		modifier = Modifier
			.fillMaxSize()
			.background(Color.DarkGray)
	) {
		// Область с шаром
		Box(
			modifier = Modifier
				.weight(1f)
				.fillMaxWidth(),
			contentAlignment = Alignment.Center
		) {
			Canvas(
				modifier = Modifier
					.fillMaxSize()
					.padding(16.dp)
					.onSizeChanged { canvasSize = it }
			) {
				// Рисуем прямоугольник, заполненный нашим шейдером
				drawRect(brush = shaderBrush)
			}
		}

		// Панель управления
		ControlsPanel(params = params, onParamsChanged = { viewModel.updateParams(it) }, onRandomize = { viewModel.randomize() })
	}
}

@Composable
fun ControlsPanel(
	params: SphereParams,
	onParamsChanged: (SphereParams) -> Unit,
	onRandomize: () -> Unit
) {
	Column(
		modifier = Modifier
			.fillMaxWidth()
			.height(350.dp) // Фиксированная высота панели
			.background(MaterialTheme.colorScheme.surfaceVariant)
			.padding(16.dp)
			.verticalScroll(rememberScrollState())
	) {
		Text("Sphere Controls", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

		Button(onClick = onRandomize, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
			Text("Randomize Again")
		}

		// --- Mode Selection ---
		Text("Core Mode: ${if(params.mode == 0) "Particles" else if (params.mode == 1) "Lava" else "Neon"}", fontSize = 14.sp)
		Slider(
			value = params.mode.toFloat(),
			onValueChange = { onParamsChanged(params.copy(mode = it.roundToInt())) },
			valueRange = 0f..2f,
			steps = 1
		)

		// --- Shape & Rim---
		LabeledSlider(label = "Rim Sharpness (Power)", value = params.rimPower, range = 1f..8f, onValueChange = { onParamsChanged(params.copy(rimPower = it)) })
		LabeledSlider(label = "Rim Thickness", value = params.rimThickness, range = 0.05f..0.5f, onValueChange = { onParamsChanged(params.copy(rimThickness = it)) })
		LabeledSlider(label = "Distortion", value = params.distortion, range = 0.0f..2.0f, onValueChange = { onParamsChanged(params.copy(distortion = it)) })

		Divider(modifier = Modifier.padding(vertical = 8.dp))

		// --- Core Effects ---
		LabeledSlider(label = "Noise Scale (Density)", value = params.noiseScale, range = 1f..20f, onValueChange = { onParamsChanged(params.copy(noiseScale = it)) })
		LabeledSlider(label = "Flow Speed", value = params.flowSpeed, range = 0.0f..5.0f, onValueChange = { onParamsChanged(params.copy(flowSpeed = it)) })
		LabeledSlider(label = "Core Intensity/Alpha", value = params.coreDensity, range = 0.0f..2.0f, onValueChange = { onParamsChanged(params.copy(coreDensity = it)) })

		Divider(modifier = Modifier.padding(vertical = 8.dp))
		Text("Colors (Simplified RGB)", fontWeight = FontWeight.Bold)
		// Simple Color sliders for Rim (just R and B for demo)
		Text("Rim Color (Red/Blue mix)", fontSize = 12.sp)
		Row {
			Slider(value = params.rimColor.red, onValueChange = { onParamsChanged(params.copy(rimColor = params.rimColor.copy(red = it))) }, modifier = Modifier.weight(1f))
			Slider(value = params.rimColor.blue, onValueChange = { onParamsChanged(params.copy(rimColor = params.rimColor.copy(blue = it))) }, modifier = Modifier.weight(1f))
		}
		// Simple Color sliders for Core
		Text("Core Color (Red/Blue mix)", fontSize = 12.sp)
		Row {
			Slider(value = params.coreColor.red, onValueChange = { onParamsChanged(params.copy(coreColor = params.coreColor.copy(red = it))) }, modifier = Modifier.weight(1f))
			Slider(value = params.coreColor.blue, onValueChange = { onParamsChanged(params.copy(coreColor = params.coreColor.copy(blue = it))) }, modifier = Modifier.weight(1f))
		}
		Spacer(modifier = Modifier.height(24.dp))
	}
}

@Composable
fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onValueChange: (Float) -> Unit) {
	Column {
		Text("$label: ${"%.2f".format(value)}", fontSize = 12.sp)
		Slider(value = value, onValueChange = onValueChange, valueRange = range)
	}
}
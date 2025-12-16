package com.example.lavaball

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

const val LAVA_SHADER_SRC2 = """
// ===== LavaBall AGSL (Gravity & Honey Flow) =====

// === Uniforms ===
uniform float2 iResolution; // Render area resolution
uniform float iTime;        // Animation time

// Colors
uniform float4 ballColor;
uniform float4 lavaColor;
uniform float4 lavaHighlightColor;
uniform float4 particleColor; // Цвет частиц

// Geometry
uniform float radius;
uniform float surfaceDistortion;
uniform float edgeSoftness;

// Animation
uniform float noiseScale;
uniform float noiseSpeed;
uniform float rotationSpeed;
uniform float pulseStrength;
uniform float glowIntensity;
uniform float energyLevel;
uniform float viscosity; // Вязкость лавы (0.1..2.0)

// Gravity
uniform float2 gravityDir; // Направление гравитации (нормализованный вектор)

// Particles
uniform int particleCount;
uniform float particleSize;
uniform float particleSpeed;
uniform int orbitType;

// Explosion
uniform float explosion;
uniform float explosionPower;

// Center
uniform int centerType;

// Shape
uniform int shapeType;
// 0 = sphere, 1 = metamorph, 2 = text
uniform float shapeMorph; // 0..1

// Text
uniform shader textSdf;

const int MAX_PARTICLES = 64;

// === Noise & Flow ===
float hash(float n) { return fract(sin(n) * 43758.5453123); }

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float a = hash(i.x + i.y * 57.0);
    float b = hash(i.x + 1.0 + i.y * 57.0);
    float c = hash(i.x + (i.y + 1.0) * 57.0);
    float d = hash(i.x + 1.0 + (i.y + 1.0) * 57.0);
    float2 u = f * f * (3.0 - 2.0 * f);
    return mix(a, b, u.x) + (c - a) * u.y * (1.0 - u.x) + (d - b) * u.x * u.y;
}

float fbm(float2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 5; i++) {
        v += a * noise(p);
        p *= 2.0;
        a *= 0.5;
    }
    return v;
}

// === Honey-like Flow Distortion ===
float2 honeyFlow(float2 uv, float2 gravity, float viscosity, float t) {
    // Раньше тут был линейный рост смещения по времени (t * 0.1), что приводило к уходу шара.
    // Заменяем на колебательное смещение (sin), чтобы не было накопительного дрейфа.
    float flow = sin(t * 0.6) * 0.08 * viscosity; // ограниченный, осциллирующий сдвиг
    float2 offset = gravity * flow;

    // Добавим fbm для плавных локальных потоков (без линейного сдвига)
    float n = fbm(uv * 2.0 + gravity * t * 0.12);
    offset += gravity * n * 0.12 * viscosity;

    // Небольшая каскадная деформация (не смещающая центр чрезмерно)
    float2 swirl = float2( cos(t * 0.3), sin(t * 0.31) ) * 0.02 * viscosity;
    return uv + offset + swirl;
}

// === Particles ===
float2 orbitPos(float angle, float r) {
    if (orbitType == 1) {
        return float2(cos(angle) * r * 1.4, sin(angle) * r * 0.8);
    }
    if (orbitType == 2) {
        float sr = r + angle * 0.03;
        return float2(cos(angle) * sr, sin(angle) * sr);
    }
    return float2(cos(angle) * r, sin(angle) * r);
}

float particles(float2 uv, float t) {
    float acc = 0.0;
    for (int i = 0; i < MAX_PARTICLES; i++) {
        if (i >= particleCount) break;
        float fi = float(i);
        float a = fi * 6.2831853 / float(particleCount) + t * particleSpeed * (0.6 + hash(fi));
        float r = radius * (1.3 + hash(fi)) + explosion * explosionPower * hash(fi + 12.0);
        float2 pos = orbitPos(a, r);
        // Убираем линейный накопительный дрейф по времени — делаем колебательное смещение по гравитации
        pos += gravityDir * sin(t * 0.7 + fi) * 0.08 * viscosity;
        float d = length(uv - pos);
        // Частица заметна внутри небольшого радиуса: инвертируем smoothstep с правильными границами
        acc += (1.0 - smoothstep(particleSize, particleSize * 1.6, d));
    }
    return acc;
}

// === Main ===
half4 main(float2 fragCoord) {
    float2 uv = (fragCoord - iResolution * 0.5) / iResolution.y;
    float dist = length(uv);

    // --- Flow distortion ---
    float2 flowUv = honeyFlow(uv, gravityDir, viscosity, iTime);
    float distFlow = length(flowUv);

    // Metamorph distortion
    if (shapeType == 1) {
        distFlow += fbm(flowUv * 4.0 + iTime) * 0.12 * shapeMorph;
    }

    float pulse = sin(iTime * 2.0) * pulseStrength;
    float r = radius + pulse;

    float angle = atan(flowUv.y, flowUv.x) + iTime * rotationSpeed;
    float2 ruv = float2(cos(angle), sin(angle)) * distFlow;

    float n = fbm(ruv * noiseScale + iTime * noiseSpeed);
    distFlow += n * surfaceDistortion;
    distFlow += explosion * explosionPower * noise(flowUv * 6.0);

    if (shapeType == 2) {
        float2 textUv;
        textUv.x = (flowUv.x + 0.4) / 0.8;
        textUv.y = (flowUv.y + 0.2) / 0.4;
        float textValue = 0.0;
        if (textUv.x > 0.0 && textUv.x < 1.0 && textUv.y > 0.0 && textUv.y < 1.0) {
            textValue = textSdf.eval(textUv * float2(512.0, 256.0)).a;
        }
        float t = smoothstep(0.4, 0.6, textValue);
        distFlow = mix(distFlow, 0.3, t * shapeMorph);
    }

    // Маска: 1 внутри шара, 0 снаружи — корректный порядок границ
    float mask = 1.0 - smoothstep(r - edgeSoftness, r + edgeSoftness, distFlow);

    float lavaMix = smoothstep(0.3, 0.8, n);
    float4 lava = mix(lavaColor, lavaHighlightColor, lavaMix);
    float4 color = mix(lava, ballColor, 0.4);

    // Центровые усиления — используем 1.0 - smoothstep(0..max) для затухания из центра наружу
    if (centerType == 0) {
        color += lavaHighlightColor * fbm(flowUv * 6.0) * (1.0 - smoothstep(0.0, 0.3, distFlow));
    } else if (centerType == 1) {
        color += lavaColor * fbm(flowUv * 10.0) * (1.0 - smoothstep(0.0, 0.35, distFlow));
    } else {
        color += lavaHighlightColor * (1.0 - smoothstep(0.0, 0.25, distFlow)) * 2.0;
    }

    // --- Particles ---
    float p = particles(flowUv, iTime);
    color = mix(color, particleColor, clamp(p, 0.0, 1.0));

    // Кольцевое свечение по краю шара — правильный порядок границ
    float ring = 1.0 - smoothstep(r - edgeSoftness * 0.5, r + edgeSoftness * 1.4, distFlow);
    color += lavaHighlightColor * ring * glowIntensity;

    color *= mask * energyLevel;
    color *= 1.0 + explosion * 1.5;

    // Ограничиваем результат 0..1
    color = clamp(color, 0.0, 1.0);

    return half4(color);
}

"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun LavaBall(
	params: LavaBallParams,
	modifier: Modifier = Modifier
) {
	val shader = remember {
		RuntimeShader(
			LAVA_SHADER_SRC2
		)
	}

	val textShader = remember(params.text, params.shapeType) {
		if (params.shapeType != ShapeType.TEXT || params.text.isBlank()) {
			return@remember null
		}

		val paint = Paint().apply {
			color = android.graphics.Color.WHITE
			textAlign = Paint.Align.CENTER
			textSize = 96f // Large size for better quality
			isAntiAlias = true
			typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
		}

		val textBitmap = Bitmap.createBitmap(512, 256, Bitmap.Config.ALPHA_8)
		val canvas = android.graphics.Canvas(textBitmap)

		val textBounds = android.graphics.Rect()
		paint.getTextBounds(params.text, 0, params.text.length, textBounds)
		val y = (textBitmap.height + textBounds.height()) / 2f

		canvas.drawText(params.text, textBitmap.width / 2f, y, paint)

		android.graphics.BitmapShader(textBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
	}

	val time by rememberInfiniteTransition().animateFloat(
		0f, 1000f,
		infiniteRepeatable(tween(60000, easing = LinearEasing))
	)

	Canvas(modifier) {
		shader.setFloatUniform("iResolution", size.width, size.height)
		shader.setFloatUniform("iTime", time)

		textShader?.let { shader.setInputShader("textSdf", it) }

		shader.setFloatUniform("radius", params.radius)
		shader.setFloatUniform("surfaceDistortion", params.surfaceDistortion)
		shader.setFloatUniform("edgeSoftness", params.edgeSoftness)
		shader.setFloatUniform("noiseScale", params.noiseScale)
		shader.setFloatUniform("noiseSpeed", params.noiseSpeed)
		shader.setFloatUniform("rotationSpeed", params.rotationSpeed)
		shader.setFloatUniform("pulseStrength", params.pulseStrength)
		shader.setFloatUniform("glowIntensity", params.glowIntensity)
		shader.setFloatUniform("energyLevel", params.energyLevel)
		shader.setFloatUniform("viscosity", params.viscosity)

		shader.setIntUniform("particleCount", params.particleCount.coerceIn(1, 64))
		shader.setFloatUniform("particleSize", params.particleSize)
		shader.setFloatUniform("particleSpeed", params.particleSpeed)
		shader.setIntUniform("orbitType", params.orbitType.id)

		shader.setFloatUniform("explosion", params.explosion)
		shader.setFloatUniform("explosionPower", params.explosionPower)

		shader.setIntUniform("centerType", params.centerType)

		shader.setFloatUniform("ballColor", params.ballColor.toFloatArray())
		shader.setFloatUniform("lavaColor", params.lavaColor.toFloatArray())
		shader.setFloatUniform(
			"lavaHighlightColor",
			params.lavaHighlightColor.toFloatArray()
		)

		shader.setIntUniform("shapeType", params.shapeType.id)
		shader.setFloatUniform("shapeMorph", params.shapeMorph)

		shader.setFloatUniform("gravityDir", params.gravityDir.x, params.gravityDir.y)
		shader.setFloatUniform("particleColor", params.particleColor.toFloatArray())

		drawRect(ShaderBrush(shader))
	}
}

fun Color.toFloatArray() =
	floatArrayOf(red, green, blue, alpha)

@Composable
fun ParamSlider(
	name: String,
	value: Float,
	range: ClosedFloatingPointRange<Float>,
	onChange: (Float) -> Unit
) {
	Column {
		Text("$name: ${"%.2f".format(value)}")
		Slider(value, onChange, valueRange = range)
	}
}

@Composable
fun LavaBallEditor(
	params: LavaBallParams,
	onParamsChange: (LavaBallParams) -> Unit,
	onExplode: () -> Unit
) {

	Column(
		Modifier.verticalScroll(rememberScrollState()).padding(16.dp)
	) {
		ParamSlider("Noise", params.noiseScale, 1f..8f) {
			onParamsChange(params.copy(noiseScale = it))
		}

		ParamSlider("Glow", params.glowIntensity, 0f..3f) {
			onParamsChange(params.copy(glowIntensity = it))
		}

		ParamSlider("Radius", params.radius, 0.2f..0.6f) {
			onParamsChange(params.copy(radius = it))
		}

		ParamSlider("Viscosity", params.viscosity, 0.1f..2.0f) {
			onParamsChange(params.copy(viscosity = it))
		}

		ParamSlider("Particles", params.particleCount.toFloat(), 1f..64f) {
			onParamsChange(params.copy(particleCount = it.toInt()))
		}

		ParamSlider("Particle Size", params.particleSize, 0.01f..0.1f) {
			onParamsChange(params.copy(particleSize = it))
		}

		ParamSlider("Particle Speed", params.particleSpeed, 0.1f..3f) {
			onParamsChange(params.copy(particleSpeed = it))
		}

		Text("Gravity Direction (X/Y)")
		Row {
			ParamSlider("X", params.gravityDir.x, -1f..1f) {
				onParamsChange(params.copy(gravityDir = params.gravityDir.copy(x = it)))
			}
			ParamSlider("Y", params.gravityDir.y, -1f..1f) {
				onParamsChange(params.copy(gravityDir = params.gravityDir.copy(y = it)))
			}
		}

		Text("Particle Color")
		Row {
			ParamSlider("R", params.particleColor.red, 0f..1f) {
				onParamsChange(params.copy(particleColor = params.particleColor.copy(red = it)))
			}
			ParamSlider("G", params.particleColor.green, 0f..1f) {
				onParamsChange(params.copy(particleColor = params.particleColor.copy(green = it)))
			}
			ParamSlider("B", params.particleColor.blue, 0f..1f) {
				onParamsChange(params.copy(particleColor = params.particleColor.copy(blue = it)))
			}
		}

		Text("Shape Type")
		Row {
			ShapeType.entries.forEach {
				Button(
					onClick = {
						onParamsChange(
							params.copy(
								shapeType = it,
								shapeMorph = if (it == ShapeType.SPHERE) 0f else 1f
							)
						)
					},
					modifier = Modifier.padding(4.dp)
				) {
					Text(it.name)
				}
			}
		}
		Spacer(Modifier.height(12.dp))

		if (params.shapeType == ShapeType.TEXT) {
			TextField(
				value = params.text,
				onValueChange = { onParamsChange(params.copy(text = it)) },
				label = { Text("SDF Text") },
				modifier = Modifier.fillMaxWidth()
			)
			Spacer(Modifier.height(12.dp))
		}


		Text("Orbit Type")
		Row {
			OrbitType.values().forEach {
				Button(onClick = {
					onParamsChange(params.copy(orbitType = it))
				}) { Text(it.name) }
			}
		}

		Spacer(Modifier.height(12.dp))

		Button(
			onClick = onExplode,
			colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
		) {
			Text("\uD83D\uDCA5 EXPLODE")
		}

		Button(onClick = {
			val (ball, lava, highlight) = randomLavaColors()
			onParamsChange(
				params.copy(
					ballColor = ball,
					lavaColor = lava,
					lavaHighlightColor = highlight
				)
			)
		}) {
			Text("\uD83C\uDFA8 Random Colors")
		}

	}
}
suspend fun triggerExplosion(explosion: Animatable<Float, AnimationVector1D>) {
	explosion.snapTo(0f)
	explosion.animateTo(
		targetValue = 1f,
		animationSpec = tween(400, easing = FastOutLinearInEasing)
	)
	explosion.animateTo(
		targetValue = 0f,
		animationSpec = tween(800, easing = LinearOutSlowInEasing)
	)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun LavaBallScreen() {
	var params by remember { mutableStateOf(LavaBallParams()) }
	val explosion = remember { Animatable(0f) }
	val scope = rememberCoroutineScope()
	val shapeMorph = remember { Animatable(0f) }

	LaunchedEffect(params.shapeType) {
		shapeMorph.animateTo(
			if (params.shapeType == ShapeType.SPHERE) 0f else 1f,
			animationSpec = tween(800, easing = LinearOutSlowInEasing)
		)
	}

	Box {
		LavaBall(
			params = params.copy(
				explosion = explosion.value,
				shapeMorph = shapeMorph.value
			),
			modifier = Modifier.fillMaxSize()
		)

		LavaBallEditor(
			params = params,
			onParamsChange = { params = it },
			onExplode = {
				scope.launch {
					triggerExplosion(explosion)
				}
			}
		)
	}
}

enum class ShapeType(val id: Int) {
	SPHERE(0),
	METAMORPH(1),
	TEXT(2)
}

fun randomLavaColors(): Triple<Color, Color, Color> {
	val r = kotlin.random.Random(System.nanoTime())

	val lava = Color(
		red = r.nextFloat().coerceIn(0.6f, 1f),
		green = r.nextFloat().coerceIn(0.2f, 0.6f),
		blue = r.nextFloat().coerceIn(0f, 0.2f),
		alpha = 1f
	)

	val highlight = Color.White.copy(alpha = 1f)
	val ball = Color.Black.copy(alpha = 1f)

	return Triple(ball, lava, highlight)
}

data class LavaBallParams(
	val radius: Float = 0.35f,

	val surfaceDistortion: Float = 0.08f,
	val edgeSoftness: Float = 0.05f,

	val noiseScale: Float = 3.5f,
	val noiseSpeed: Float = 0.6f,
	val rotationSpeed: Float = 0.4f,
	val pulseStrength: Float = 0.02f,
	val glowIntensity: Float = 1.2f,
	val energyLevel: Float = 1f,

	val particleCount: Int = 32,
	val particleSize: Float = 0.03f,
	val particleSpeed: Float = 1.2f,

	val orbitType: OrbitType = OrbitType.CIRCLE,

	val explosion: Float = 0f,
	val explosionPower: Float = 1.5f,

	val centerType: Int = 1,

	val shapeType: ShapeType = ShapeType.SPHERE,
	val shapeMorph: Float = 0f,
	val text: String = "SDF",

	val ballColor: Color = Color(0xFF220000),
	val lavaColor: Color = Color(0xFFFF5A1F),
	val lavaHighlightColor: Color = Color(0xFFFFD27D),

	val gravityDir: androidx.compose.ui.geometry.Offset = androidx.compose.ui.geometry.Offset(0f, -1f), // вниз по Y
	val viscosity: Float = 1.0f, // вязкость
	val particleColor: Color = Color(0xFF00FFFF) // цвет частиц
)

enum class OrbitType(val id: Int) {
	CIRCLE(0), ELLIPSE(1), SPIRAL(2)
}

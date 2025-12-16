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
// ===== LavaBall AGSL =====

uniform float2 iResolution;
uniform float iTime;

// colors
uniform float4 ballColor;
uniform float4 lavaColor;
uniform float4 lavaHighlightColor;

// geometry
uniform float radius;
uniform float surfaceDistortion;
uniform float edgeSoftness;

// animation
uniform float noiseScale;
uniform float noiseSpeed;
uniform float rotationSpeed;
uniform float pulseStrength;
uniform float glowIntensity;
uniform float energyLevel;

// particles
uniform int particleCount;
uniform float particleSize;
uniform float particleSpeed;
uniform int orbitType;

// explosion
uniform float explosion;
uniform float explosionPower;

// center
uniform int centerType;

// shape
uniform int shapeType;
// 0 = sphere, 1 = metamorph, 2 = text

uniform float shapeMorph; // 0..1

// text
uniform shader textSdf;

const int MAX_PARTICLES = 64;

// ---------- noise ----------
float hash(float n) {
    return fract(sin(n) * 43758.5453123);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);

    float a = hash(i.x + i.y * 57.0);
    float b = hash(i.x + 1.0 + i.y * 57.0);
    float c = hash(i.x + (i.y + 1.0) * 57.0);
    float d = hash(i.x + 1.0 + (i.y + 1.0) * 57.0);

    float2 u = f * f * (3.0 - 2.0 * f);

    return mix(a, b, u.x) +
           (c - a) * u.y * (1.0 - u.x) +
           (d - b) * u.x * u.y;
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

// ---------- orbit ----------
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
        float a = fi * 6.2831853 / float(particleCount)
                + t * particleSpeed * (0.6 + hash(fi));

        float r = radius * (1.3 + hash(fi))
                + explosion * explosionPower * hash(fi + 12.0);

        float2 pos = orbitPos(a, r);
        float d = length(uv - pos);
        acc += smoothstep(particleSize, 0.0, d);
    }
    return acc;
}

// ---------- main ----------
half4 main(float2 fragCoord) {
    float2 uv = (fragCoord - iResolution * 0.5) / iResolution.y;
    float dist = length(uv);

	// metamorph distortion
	if (shapeType == 1) {
	    dist += fbm(uv * 4.0 + iTime) * 0.12 * shapeMorph;
	}

    float pulse = sin(iTime * 2.0) * pulseStrength;
    float r = radius + pulse;

    float angle = atan(uv.y, uv.x) + iTime * rotationSpeed;
    float2 ruv = float2(cos(angle), sin(angle)) * dist;

    float n = fbm(ruv * noiseScale + iTime * noiseSpeed);
    dist += n * surfaceDistortion;
    dist += explosion * explosionPower * noise(uv * 6.0);

    if (shapeType == 2) {
        float2 textUv;
        textUv.x = (uv.x + 0.4) / 0.8;
        textUv.y = (uv.y + 0.2) / 0.4;

        float textValue = 0.0;
        if (textUv.x > 0.0 && textUv.x < 1.0 && textUv.y > 0.0 && textUv.y < 1.0) {
            textValue = textSdf.eval(textUv * float2(512.0, 256.0)).a;
        }

        float t = smoothstep(0.4, 0.6, textValue);
	    dist = mix(dist, 0.3, t * shapeMorph);
    }

    float mask = smoothstep(r, r - edgeSoftness, dist);

    float lavaMix = smoothstep(0.3, 0.8, n);
    float4 lava = mix(lavaColor, lavaHighlightColor, lavaMix);
    float4 color = mix(lava, ballColor, 0.4);

    if (centerType == 0) {
        color += lavaHighlightColor * fbm(uv * 6.0) * smoothstep(0.3, 0.0, dist);
    } else if (centerType == 1) {
        color += lavaColor * fbm(uv * 10.0) * smoothstep(0.35, 0.0, dist);
    } else {
        color += lavaHighlightColor * smoothstep(0.25, 0.0, dist) * 2.0;
    }

    color += lavaHighlightColor * particles(uv, iTime);
    color += lavaHighlightColor * smoothstep(r * 1.4, r, dist) * glowIntensity;

    color *= mask * energyLevel;
    color *= 1.0 + explosion * 1.5;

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
			Text("💥 EXPLODE")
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
			Text("🎨 Random Colors")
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
	val lavaHighlightColor: Color = Color(0xFFFFD27D)
)

enum class OrbitType(val id: Int) {
	CIRCLE(0), ELLIPSE(1), SPIRAL(2)
}

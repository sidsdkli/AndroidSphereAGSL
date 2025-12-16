package com.example.lavaball

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush

const val LAVA_SHADER_SRC2 = """
    // AGSL Lava Ball Shader
// Compatible with RuntimeShader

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

// center
uniform int centerType; // 0 - particles, 1 - lava, 2 - neon

// ------------------------------------------

float hash(float n) {
    return fract(sin(n) * 43758.5453);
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
    float value = 0.0;
    float amp = 0.5;
    for (int i = 0; i < 5; i++) {
        value += amp * noise(p);
        p *= 2.0;
        amp *= 0.5;
    }
    return value;
}

// ------------------------------------------

const int MAX_PARTICLES = 64;

float particleRing(float2 uv, float t) {
    float acc = 0.0;

    for (int i = 0; i < MAX_PARTICLES; i++) {
        if (i >= particleCount) break;

        float fi = float(i);
        float angle =
            fi * 6.2831853 / float(particleCount)
            + t * particleSpeed * (0.5 + hash(fi));

        float r = radius * (1.2 + hash(fi));
        float2 pos = float2(cos(angle), sin(angle)) * r;

        float d = length(uv - pos);
        acc += smoothstep(particleSize, 0.0, d);
    }
    return acc;
}

// ------------------------------------------

half4 main(float2 fragCoord) {
    float2 uv = (fragCoord - iResolution * 0.5) / iResolution.y;
    float dist = length(uv);

    float pulse = sin(iTime * 2.0) * pulseStrength;
    float r = radius + pulse;

    // rotation
    float angle = atan(uv.y, uv.x);
    float rot = angle + iTime * rotationSpeed;
    float2 ruv = float2(cos(rot), sin(rot)) * dist;

    // lava noise
    float n = fbm(ruv * noiseScale + iTime * noiseSpeed);
    float distortion = n * surfaceDistortion;

    float mask = smoothstep(r, r - edgeSoftness, dist + distortion);

    // lava color
    float lavaMix = smoothstep(0.3, 0.8, n);
    float4 lava = mix(lavaColor, lavaHighlightColor, lavaMix);

    float4 color = mix(lava, ballColor, 0.4);

    // center types
    if (centerType == 0) {
        float c = fbm(uv * 6.0 + iTime * 2.0);
        color += lavaHighlightColor * smoothstep(0.3, 0.0, dist) * c;
    } else if (centerType == 1) {
        float core = fbm(uv * 10.0 - iTime * 3.0);
        color += lavaColor * smoothstep(0.35, 0.0, dist) * core;
    } else if (centerType == 2) {
        float neon = smoothstep(0.25, 0.0, dist);
        color += lavaHighlightColor * neon * 2.0;
    }

    // particles
    float particles = particleRing(uv, iTime);
    color += lavaHighlightColor * particles;

    // glow
    float glow = smoothstep(r * 1.3, r, dist);
    color += lavaHighlightColor * glow * glowIntensity;

    color *= mask * energyLevel;

    return half4(color);
}

"""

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

	val particleCount: Int = 24,
	val particleSize: Float = 0.03f,
	val particleSpeed: Float = 1.2f,

	val centerType: Int = 1,

	val ballColor: Color = Color(0xFF220000),
	val lavaColor: Color = Color(0xFFFF5A1F),
	val lavaHighlightColor: Color = Color(0xFFFFD27D)
)

fun randomLavaBall(): LavaBallParams {
	val r = kotlin.random.Random(System.nanoTime())
	return LavaBallParams(
		noiseScale = r.nextFloat() * 5f + 2f,
		noiseSpeed = r.nextFloat() * 1.5f,
		rotationSpeed = r.nextFloat(),
		pulseStrength = r.nextFloat() * 0.04f,
		glowIntensity = r.nextFloat() * 2f,
		particleCount = r.nextInt(12, 48),
		centerType = r.nextInt(0, 3)
	)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun LavaBall2(
	modifier: Modifier = Modifier,
	params: LavaBallParams = randomLavaBall()
) {
	val shader = remember {
		RuntimeShader(
			LAVA_SHADER_SRC2
		)
	}

	val time by rememberInfiniteTransition().animateFloat(
		initialValue = 0f,
		targetValue = 1000f,
		animationSpec = infiniteRepeatable(
			animation = tween(60000, easing = LinearEasing)
		)
	)

	Canvas(modifier) {
		shader.setFloatUniform("iResolution", size.width, size.height)
		shader.setFloatUniform("iTime", time)

		shader.setFloatUniform("radius", params.radius)
		shader.setFloatUniform("surfaceDistortion", params.surfaceDistortion)
		shader.setFloatUniform("edgeSoftness", params.edgeSoftness)
		shader.setFloatUniform("noiseScale", params.noiseScale)
		shader.setFloatUniform("noiseSpeed", params.noiseSpeed)
		shader.setFloatUniform("rotationSpeed", params.rotationSpeed)
		shader.setFloatUniform("pulseStrength", params.pulseStrength)
		shader.setFloatUniform("glowIntensity", params.glowIntensity)
		shader.setFloatUniform("energyLevel", params.energyLevel)

		shader.setIntUniform("particleCount", params.particleCount)
		shader.setFloatUniform("particleSize", params.particleSize)
		shader.setFloatUniform("particleSpeed", params.particleSpeed)

		shader.setIntUniform("centerType", params.centerType)

		shader.setFloatUniform("ballColor", params.ballColor.toArgbFloatArray())
		shader.setFloatUniform("lavaColor", params.lavaColor.toArgbFloatArray())
		shader.setFloatUniform(
			"lavaHighlightColor",
			params.lavaHighlightColor.toArgbFloatArray()
		)

		drawRect(brush = ShaderBrush(shader))
	}
}

fun Color.toArgbFloatArray() =
	floatArrayOf(red, green, blue, alpha)


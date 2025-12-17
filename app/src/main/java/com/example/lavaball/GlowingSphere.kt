@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.lavaball

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlin.random.Random

// ============================================================================
// AGSL SHADER: Glowing Dripping Sphere with Honey-like Physics
// ============================================================================

const val GLOWING_SPHERE_SHADER = """
// Sci-Fi Glowing Sphere with Dripping Honey-like Liquid & Multi-Mode Core
// ============================================================================

// === Uniforms ===
uniform float2 iResolution;
uniform float iTime;

// Color & Appearance
uniform float4 rimColor;           // Glowing edge (pink/purple)
uniform float4 coreColor;          // Internal plasma/lava color
uniform float4 liquidColor;        // Dripping liquid color

// Sphere Parameters
uniform float radius;              // Sphere radius
uniform float rimPower;            // Fresnel edge sharpness (0.5..5.0)
uniform float rimThickness;        // Edge glow thickness
uniform float distortionStrength;  // Wobble/displacement amount
uniform float noiseScale;          // Texture density (1..10)
uniform float transparency;        // Core alpha (0..1)

// Animation & Physics
uniform float flowSpeed;           // Internal animation speed
uniform float dripStrength;        // Liquid drip intensity
uniform float dripSpeed;           // Liquid flow speed
uniform float gravityInfluence;    // Downward pull strength

// Core Mode & Particles
uniform int coreMode;              // 0=Particle, 1=Lava, 2=Neon
uniform float particleCount;       // Visible particles
uniform float particleScale;       // Particle size
uniform float glowIntensity;       // Overall glow amount

const float PI = 3.14159265359;
const float TAU = 6.28318530718;

// ============================================================================
// NOISE FUNCTIONS
// ============================================================================

float hash(float n) {
    return fract(sin(n) * 43758.5453123);
}

float hash2(float2 p) {
    return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453123);
}

float noise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    
    float a = hash2(i + float2(0.0, 0.0));
    float b = hash2(i + float2(1.0, 0.0));
    float c = hash2(i + float2(0.0, 1.0));
    float d = hash2(i + float2(1.0, 1.0));
    
    return mix(
        mix(a, b, u.x),
        mix(c, d, u.x),
        u.y
    );
}

float fbm(float2 p) {
    float value = 0.0;
    float amplitude = 0.5;
    float frequency = 1.0;
    
    for (int i = 0; i < 5; i++) {
        value += amplitude * noise(p * frequency);
        amplitude *= 0.5;
        frequency *= 2.0;
    }
    
    return value;
}

// Smooth turbulence for lava effect
float turbulence(float2 p, float t) {
    return fbm(p + float2(sin(t * 0.5), cos(t * 0.3)));
}

// ============================================================================
// LIQUID DRIP SIMULATION
// ============================================================================

float liquidDrip(float2 uv, float2 gravity, float t) {
    // Create dripping streaks following gravity direction
    float drips = 0.0;
    
    for (int i = 0; i < 8; i++) {
        float fi = float(i);
        float offset = hash(fi) * TAU;
        
        // Angle of drip
        float angle = atan(gravity.y, gravity.x) + offset;
        float2 dripDir = float2(cos(angle), sin(angle));
        
        // Position of drip particle
        float speed = 0.3 + hash(fi + 1.0) * 0.4;
        float phase = fract((t * speed + hash(fi) * 3.14) / 10.0);
        float2 dripPos = dripDir * (0.4 + phase * 0.5);
        
        // Width of drip (honey-like tapering)
        float width = mix(0.08, 0.02, phase);
        float dist = length(uv - dripPos);
        
        drips += smoothstep(width, 0.0, dist) * (1.0 - phase * 0.3);
    }
    
    return drips;
}

// ============================================================================
// PARTICLE CORE (Starfield/Void effect)
// ============================================================================

float particleCore(float2 uv, float t) {
    float particles = 0.0;
    
    for (int i = 0; i < 64; i++) {
        float fi = float(i);
        float seed = fi;
        
        // Random particle position in sphere
        float angle = hash(seed * 2.0 + 1.0) * TAU;
        float radius2 = sqrt(hash(seed * 3.0 + 2.0)) * 0.3;
        
        // Rotation animation
        angle += t * 0.2;
        float2 pos = float2(cos(angle), sin(angle)) * radius2;
        
        // Particle properties
        float brightness = hash(seed * 5.0) * 0.8 + 0.2;
        float size = (hash(seed * 7.0) + 0.5) * particleScale;
        
        float dist = length(uv - pos);
        particles += smoothstep(size, 0.0, dist) * brightness;
    }
    
    return particles;
}

// ============================================================================
// LAVA CORE (Turbulent fluid noise)
// ============================================================================

float lavaCore(float2 uv, float t) {
    float lava = 0.0;
    
    // Multi-layer turbulent noise
    float turb1 = turbulence(uv * noiseScale, t * flowSpeed);
    float turb2 = turbulence(uv * noiseScale * 0.5, t * flowSpeed * 0.7);
    float turb3 = fbm(uv * noiseScale * 2.0 + t * flowSpeed);
    
    lava = mix(turb1, turb2, 0.4) * 0.6 + turb3 * 0.4;
    
    // Add swirling effect
    float2 center = float2(0.0, 0.0);
    float angle = atan(uv.y - center.y, uv.x - center.x);
    lava *= 0.8 + 0.2 * sin(angle * 3.0 + t * flowSpeed);
    
    return lava;
}

// ============================================================================
// NEON CORE (Pulsating solid)
// ============================================================================

float neonCore(float2 uv, float t) {
    float dist = length(uv);
    
    // Pulsating rings
    float pulse = 0.5 + 0.5 * sin(t * flowSpeed * 2.0);
    float rings = sin(dist * 20.0 - t * flowSpeed) * 0.3;
    
    // Core glow
    float core = smoothstep(0.3, 0.0, dist);
    core *= pulse * (0.5 + rings);
    
    return core;
}

// ============================================================================
// MAIN SHADER
// ============================================================================

half4 main(float2 fragCoord) {
    // Normalize coordinates
    float2 uv = (fragCoord - iResolution * 0.5) / iResolution.y;
    float dist = length(uv);
    
    // ---- SPHERE BOUNDARY ----
    float sphereDist = dist - radius;
    
    // Distortion with time
    float distortion = fbm(uv * 3.0 + iTime * 0.3) * distortionStrength;
    sphereDist += distortion;
    
    // Fresnel edge effect (rim glow)
    float fresnel = pow(1.0 - abs(sphereDist / (rimThickness + 0.01)), rimPower);
    fresnel = smoothstep(1.0, 0.0, fresnel);
    
    // Edge glow
    float rimGlow = exp(-abs(sphereDist) * 5.0 / rimThickness);
    
    // ---- CORE RENDERING ----
    float core = 0.0;
    
    if (coreMode == 0) {
        // Particle Core
        core = particleCore(uv, iTime);
    } else if (coreMode == 1) {
        // Lava Core
        core = lavaCore(uv, iTime);
    } else {
        // Neon Core
        core = neonCore(uv, iTime);
    }
    
    // ---- DRIPPING LIQUID ----
    // Gravity direction (downward by default)
    float2 gravity = float2(sin(iTime * 0.1), -1.0);
    float drips = liquidDrip(uv, gravity, iTime * dripSpeed);
    
    // ---- COMPOSITION ----
    float4 rimFinal = float4(rimColor.rgb, rimGlow * rimColor.a * glowIntensity);
    float4 coreFinal = float4(coreColor.rgb, core * transparency);
    float4 liquidFinal = float4(liquidColor.rgb, drips * liquidColor.a);
    
    // Mask for inside sphere
    float sphereMask = 1.0 - smoothstep(radius - 0.05, radius, dist);
    
    // Combine: core + liquid drips + rim glow
    float4 color = coreFinal * sphereMask;
    color += liquidFinal * dripStrength * sphereMask;
    color += rimFinal * fresnel;
    
    // Add atmospheric glow
    color.rgb += rimColor.rgb * rimGlow * 0.3 * glowIntensity;
    
    // Clamp and return
    return half4(clamp(color, float4(0.0), float4(1.0)));
}
"""

// ============================================================================
// STATE HOLDER
// ============================================================================

data class GlowingSphereParams(
    // Colors
    val rimColor: Color = Color(1.0f, 0.2f, 0.8f, 1.0f),      // Electric pink
    val coreColor: Color = Color(0.2f, 0.8f, 1.0f, 0.6f),     // Cyan plasma
    val liquidColor: Color = Color(1.0f, 0.5f, 0.2f, 0.8f),   // Orange liquid

    // Sphere Parameters
    val radius: Float = 0.35f,
    val rimPower: Float = 2.5f,
    val rimThickness: Float = 0.08f,
    val distortionStrength: Float = 0.15f,
    val noiseScale: Float = 3.5f,
    val transparency: Float = 0.5f,

    // Animation & Physics
    val flowSpeed: Float = 1.0f,
    val dripStrength: Float = 0.8f,
    val dripSpeed: Float = 1.0f,
    val gravityInfluence: Float = 1.0f,

    // Core Mode & Particles
    val coreMode: Int = 0,  // 0=Particle, 1=Lava, 2=Neon
    val particleCount: Float = 32f,
    val particleScale: Float = 0.02f,
    val glowIntensity: Float = 1.5f,
)

fun randomGlowingSphereParams(): GlowingSphereParams {
    val rand = Random
    return GlowingSphereParams(
        rimColor = Color(
            rand.nextFloat().coerceIn(0.7f, 1.0f),
            rand.nextFloat().coerceIn(0.0f, 0.5f),
            rand.nextFloat().coerceIn(0.5f, 1.0f),
            1.0f
        ),
        coreColor = Color(
            rand.nextFloat().coerceIn(0.0f, 0.5f),
            rand.nextFloat().coerceIn(0.5f, 1.0f),
            rand.nextFloat().coerceIn(0.7f, 1.0f),
            rand.nextFloat().coerceIn(0.3f, 0.7f)
        ),
        liquidColor = Color(
            rand.nextFloat().coerceIn(0.6f, 1.0f),
            rand.nextFloat().coerceIn(0.2f, 0.7f),
            rand.nextFloat().coerceIn(0.0f, 0.3f),
            rand.nextFloat().coerceIn(0.5f, 1.0f)
        ),
        radius = rand.nextFloat().coerceIn(0.25f, 0.45f),
        rimPower = rand.nextFloat().coerceIn(1.5f, 4.0f),
        rimThickness = rand.nextFloat().coerceIn(0.05f, 0.15f),
        distortionStrength = rand.nextFloat().coerceIn(0.05f, 0.25f),
        noiseScale = rand.nextFloat().coerceIn(2.0f, 6.0f),
        transparency = rand.nextFloat().coerceIn(0.3f, 0.8f),
        flowSpeed = rand.nextFloat().coerceIn(0.5f, 2.0f),
        dripStrength = rand.nextFloat().coerceIn(0.3f, 1.0f),
        dripSpeed = rand.nextFloat().coerceIn(0.5f, 2.0f),
        gravityInfluence = rand.nextFloat().coerceIn(0.5f, 1.5f),
        coreMode = rand.nextInt(3),
        particleCount = rand.nextFloat().coerceIn(10f, 50f),
        particleScale = rand.nextFloat().coerceIn(0.01f, 0.05f),
        glowIntensity = rand.nextFloat().coerceIn(0.8f, 2.0f),
    )
}

// ============================================================================
// UI COMPONENTS
// ============================================================================

// ============================================================================
// UI COMPONENTS
// ============================================================================

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun GlowingSphereScreen() {
	var params by remember { mutableStateOf(randomGlowingSphereParams()) }
	var iTime by remember { mutableStateOf(0f) }
	var isSheetVisible by remember { mutableStateOf(false) }
	var currentPresetName by remember { mutableStateOf("Default") }
	val originalDistortion by remember(params.distortionStrength, isSheetVisible) {
		mutableStateOf(params.distortionStrength)
	}


	var isPulsationPressed by remember { mutableStateOf(false) }

	// Попытка создать шейдер с обработкой ошибок компиляции
	val shader = remember {
		try {
			RuntimeShader(GLOWING_SPHERE_SHADER)
		} catch (_: Exception) {
			// Если компиляция шейдера не удалась — вернём null и покажем fallback
			null
		}
	}

	val previousUniforms = remember { ShaderUniforms() }

	LaunchedEffect(Unit) {
		val startTime = withFrameNanos { it }
		while (true) {
			withFrameNanos {
				iTime = (it - startTime).toFloat() / 1_000_000_000
			}
		}
	}

	val angleAnimation = rememberInfiniteTransition(label = "RotateSpinnerTransition")
	val customDistortion by angleAnimation.animateFloat(
		initialValue = if (isPulsationPressed) 0f else originalDistortion,
		targetValue = if (isPulsationPressed) 1f else originalDistortion,
		animationSpec = InfiniteRepeatableSpec(
			animation = tween(3000, easing = FastOutLinearInEasing),
			repeatMode = RepeatMode.Reverse
		),
		label = ""
	)

	Column(modifier = Modifier.fillMaxSize()) {

		Box(
			modifier = Modifier
				.fillMaxSize()
				.background(Color.Black)
		) {
			PresetTitleBar(currentPresetName = currentPresetName)
			// Canvas with shader
			Canvas(
				modifier = Modifier
					.fillMaxSize()
			) {
				// use actual canvas size here (in pixels)
				val resX = size.width
				val resY = size.height

				if (shader == null) {
					// Fallback: если шейдер не скомпилировался, нарисуем заливку и вернёмся
					drawRect(color = Color(0xFF101010))
					return@Canvas
				}

				val currentUniforms = ShaderUniforms(
					iResolution = resX to resY,
					iTime = iTime,
					rimColor = params.rimColor,
					coreColor = params.coreColor,
					liquidColor = params.liquidColor,
					radius = params.radius,
					rimPower = params.rimPower,
					rimThickness = params.rimThickness,
					distortionStrength = customDistortion,
					noiseScale = params.noiseScale,
					transparency = params.transparency,
					flowSpeed = params.flowSpeed,
					dripStrength = params.dripStrength,
					dripSpeed = params.dripSpeed,
					gravityInfluence = params.gravityInfluence,
					coreMode = params.coreMode,
					particleCount = params.particleCount,
					particleScale = params.particleScale,
					glowIntensity = params.glowIntensity
				)

				updateShaderUniforms(shader, currentUniforms, previousUniforms)
				drawRect(ShaderBrush(shader))
			}

			Row(
				modifier = Modifier
					.align(Alignment.BottomCenter)
					.padding(16.dp),
				horizontalArrangement = Arrangement.spacedBy(16.dp)
			) {
				Button(
					onClick = { isSheetVisible = true },
					modifier = Modifier.weight(1f)
				) {
					Text("Настройки")
				}

				// Кнопка для запуска пульсации теперь использует interactionSource
				Button(
					onClick = { isPulsationPressed = !isPulsationPressed},
					modifier = Modifier.weight(1f)
				) {
					Text("Пульсация")
				}

				PresetSwitcherButton(
					onPresetChange = {
						params = it
						currentPresetName = GlowingSpherePresets.all.entries.find { entry -> entry.value == it }?.key ?: "Unknown"
					},
					currentPreset = params,
					modifier = Modifier.weight(1f)
				)
			}

			if (isSheetVisible) {
				SettingsBottomSheet(
					params = params,
					onParamsChange = { params = it },
					onRandomize = { params = randomGlowingSphereParams() },
					onClose = { isSheetVisible = false }
				)
			}
		}
	}
}

@Composable
fun PresetTitleBar(currentPresetName: String) {
    Box(
        modifier = Modifier
	        .fillMaxWidth()
	        .background(Color.Black.copy(alpha = 0.1f))
	        .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = currentPresetName,
            color = Color.White,
        )
    }
}

@Composable
fun PresetSwitcherButton(
	onPresetChange: (GlowingSphereParams) -> Unit,
	modifier: Modifier = Modifier,
	currentPreset: GlowingSphereParams
) {
    Button(
        onClick = {
			var nextNum = 0
	        for ((index, params) in GlowingSpherePresets.all.values.withIndex()) {
		        if (currentPreset == params) {
			        nextNum = index + 1
		        }
	        }
	        if (nextNum >= GlowingSpherePresets.all.size){
				nextNum = 0
	        }
			onPresetChange(
				GlowingSpherePresets.all.values.toList()[nextNum]
			)
	  },
        modifier = modifier,
        colors = ButtonDefaults.buttonColors(containerColor = Color.Magenta)
    ) {
        Text("Switch Preset", color = Color.White)
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun SettingsBottomSheet(
    params: GlowingSphereParams,
    onParamsChange: (GlowingSphereParams) -> Unit,
    onRandomize: () -> Unit,
    onClose: () -> Unit
) {
    ModalBottomSheet(
	    containerColor = Color.Transparent,
	    contentColor = Color.Transparent,
	    scrimColor = Color.Transparent,
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(modifier = Modifier
	        .fillMaxWidth()
	        .padding(16.dp)) {
            ControlPanel(
                modifier = Modifier
	                .fillMaxWidth()
	                .padding(16.dp),
                params = params,
                onParamsChange = onParamsChange,
                onRandomize = onRandomize
            )
        }
    }
}

@Composable
fun ControlPanel(
    modifier: Modifier = Modifier,
    params: GlowingSphereParams,
    onParamsChange: (GlowingSphereParams) -> Unit,
    onRandomize: () -> Unit
) {
    Column(
        modifier = modifier
	        .padding(16.dp)
	        .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("🌟 Glowing Dripping Sphere", color = Color.White)

        // --- PRESETS ---
        Text("Presets", color = Color.Cyan)
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            GlowingSpherePresets.all.forEach { (name, preset) ->
                Button(
                    onClick = { onParamsChange(preset) },
                    modifier = Modifier
	                    .fillMaxWidth()
	                    .height(32.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.DarkGray
                    )
                ) {
                    Text(name, color = Color.White, fontSize = androidx.compose.material3.LocalTextStyle.current.fontSize)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // --- COLORS ---
        Text("Colors", color = Color.Cyan)

        ColorSliderGroup("Rim Color", params.rimColor) { color ->
            onParamsChange(params.copy(rimColor = color))
        }
        ColorSliderGroup("Core Color", params.coreColor) { color ->
            onParamsChange(params.copy(coreColor = color))
        }
        ColorSliderGroup("Liquid Color", params.liquidColor) { color ->
            onParamsChange(params.copy(liquidColor = color))
        }

        Spacer(modifier = Modifier.height(12.dp))

        // --- SPHERE PARAMETERS ---
        Text("Sphere", color = Color.Cyan)

        ParamSlider("Radius", params.radius, 0.15f, 0.55f) {
            onParamsChange(params.copy(radius = it))
        }
        ParamSlider("Rim Power", params.rimPower, 0.5f, 5.0f) {
            onParamsChange(params.copy(rimPower = it))
        }
        ParamSlider("Rim Thickness", params.rimThickness, 0.01f, 0.2f) {
            onParamsChange(params.copy(rimThickness = it))
        }
        ParamSlider("Distortion", params.distortionStrength, 0.0f, 0.5f) {
            onParamsChange(params.copy(distortionStrength = it))
        }
        ParamSlider("Noise Scale", params.noiseScale, 1.0f, 10.0f) {
            onParamsChange(params.copy(noiseScale = it))
        }
        ParamSlider("Transparency", params.transparency, 0.0f, 1.0f) {
            onParamsChange(params.copy(transparency = it))
        }

        Spacer(modifier = Modifier.height(12.dp))

        // --- ANIMATION & PHYSICS ---
        Text("Animation & Physics", color = Color.Cyan)

        ParamSlider("Flow Speed", params.flowSpeed, 0.1f, 3.0f) {
            onParamsChange(params.copy(flowSpeed = it))
        }
        ParamSlider("Drip Strength", params.dripStrength, 0.0f, 1.5f) {
            onParamsChange(params.copy(dripStrength = it))
        }
        ParamSlider("Drip Speed", params.dripSpeed, 0.1f, 3.0f) {
            onParamsChange(params.copy(dripSpeed = it))
        }
        ParamSlider("Gravity", params.gravityInfluence, 0.0f, 2.0f) {
            onParamsChange(params.copy(gravityInfluence = it))
        }

        Spacer(modifier = Modifier.height(12.dp))

        // --- CORE MODE ---
        Text("Core Mode", color = Color.Cyan)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                0 to "Particles",
                1 to "Lava",
                2 to "Neon"
            ).forEach { (mode, name) ->
                Button(
                    onClick = { onParamsChange(params.copy(coreMode = mode)) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (params.coreMode == mode) Color.Cyan else Color.DarkGray
                    )
                ) {
                    Text(name, color = if (params.coreMode == mode) Color.Black else Color.White)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // --- PARTICLES & GLOW ---
        Text("Particles & Glow", color = Color.Cyan)

        ParamSlider("Particle Count", params.particleCount, 1f, 64f) {
            onParamsChange(params.copy(particleCount = it))
        }
        ParamSlider("Particle Scale", params.particleScale, 0.005f, 0.1f) {
            onParamsChange(params.copy(particleScale = it))
        }
        ParamSlider("Glow Intensity", params.glowIntensity, 0.1f, 3.0f) {
            onParamsChange(params.copy(glowIntensity = it))
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- BUTTONS ---
        Button(
            onClick = onRandomize,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color.Magenta)
        ) {
            Text("🎲 RANDOMIZE", color = Color.White)
        }
	    // Добавляем кнопку для копирования настроек
	    CopySettingsButton(params = params)
    }
}

@Composable
fun ParamSlider(
    label: String,
    value: Float,
    min: Float,
    max: Float,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = Color.White)
            Text("%.2f".format(value), color = Color.Yellow)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = min..max,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun ColorSliderGroup(label: String, color: Color, onChange: (Color) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, color = Color.White)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // R
            Slider(
                value = color.red,
                onValueChange = { onChange(color.copy(red = it)) },
                valueRange = 0f..1f,
                modifier = Modifier.weight(1f)
            )
            Text("R: ${"%.2f".format(color.red)}", color = Color.Red, modifier = Modifier.align(Alignment.CenterVertically))
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // G
            Slider(
                value = color.green,
                onValueChange = { onChange(color.copy(green = it)) },
                valueRange = 0f..1f,
                modifier = Modifier.weight(1f)
            )
            Text("G: ${"%.2f".format(color.green)}", color = Color.Green, modifier = Modifier.align(Alignment.CenterVertically))
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // B
            Slider(
                value = color.blue,
                onValueChange = { onChange(color.copy(blue = it)) },
                valueRange = 0f..1f,
                modifier = Modifier.weight(1f)
            )
            Text("B: ${"%.2f".format(color.blue)}", color = Color.Blue, modifier = Modifier.align(Alignment.CenterVertically))
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

data class ShaderUniforms(
	var iResolution: Pair<Float, Float> = 0f to 0f,
	var iTime: Float = 0f,
	var rimColor: Color = Color.Black,
	var coreColor: Color = Color.Black,
	var liquidColor: Color = Color.Black,
	var radius: Float = 0f,
	var rimPower: Float = 0f,
	var rimThickness: Float = 0f,
	var distortionStrength: Float = 0f,
	var noiseScale: Float = 0f,
	var transparency: Float = 0f,
	var flowSpeed: Float = 0f,
	var dripStrength: Float = 0f,
	var dripSpeed: Float = 0f,
	var gravityInfluence: Float = 0f,
	var coreMode: Int = 0,
	var particleCount: Float = 0f,
	var particleScale: Float = 0f,
	var glowIntensity: Float = 0f
)

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
fun updateShaderUniforms(
	shader: RuntimeShader,
	current: ShaderUniforms,
	previous: ShaderUniforms
) {
	if (current.iResolution != previous.iResolution) {
		shader.setFloatUniform("iResolution", current.iResolution.first, current.iResolution.second)
		previous.iResolution = current.iResolution
	}
	if (current.iTime != previous.iTime) {
		shader.setFloatUniform("iTime", current.iTime)
		previous.iTime = current.iTime
	}
	if (current.rimColor != previous.rimColor) {
		shader.setFloatUniform("rimColor", current.rimColor.red, current.rimColor.green, current.rimColor.blue, current.rimColor.alpha)
		previous.rimColor = current.rimColor
	}
	if (current.coreColor != previous.coreColor) {
		shader.setFloatUniform("coreColor", current.coreColor.red, current.coreColor.green, current.coreColor.blue, current.coreColor.alpha)
		previous.coreColor = current.coreColor
	}
	if (current.liquidColor != previous.liquidColor) {
		shader.setFloatUniform("liquidColor", current.liquidColor.red, current.liquidColor.green, current.liquidColor.blue, current.liquidColor.alpha)
		previous.liquidColor = current.liquidColor
	}
	if (current.radius != previous.radius) {
		shader.setFloatUniform("radius", current.radius)
		previous.radius = current.radius
	}
	if (current.rimPower != previous.rimPower) {
		shader.setFloatUniform("rimPower", current.rimPower)
		previous.rimPower = current.rimPower
	}
	if (current.rimThickness != previous.rimThickness) {
		shader.setFloatUniform("rimThickness", current.rimThickness)
		previous.rimThickness = current.rimThickness
	}
	if (current.distortionStrength != previous.distortionStrength) {
		shader.setFloatUniform("distortionStrength", current.distortionStrength)
		previous.distortionStrength = current.distortionStrength
	}
	if (current.noiseScale != previous.noiseScale) {
		shader.setFloatUniform("noiseScale", current.noiseScale)
		previous.noiseScale = current.noiseScale
	}
	if (current.transparency != previous.transparency) {
		shader.setFloatUniform("transparency", current.transparency)
		previous.transparency = current.transparency
	}
	if (current.flowSpeed != previous.flowSpeed) {
		shader.setFloatUniform("flowSpeed", current.flowSpeed)
		previous.flowSpeed = current.flowSpeed
	}
	if (current.dripStrength != previous.dripStrength) {
		shader.setFloatUniform("dripStrength", current.dripStrength)
		previous.dripStrength = current.dripStrength
	}
	if (current.dripSpeed != previous.dripSpeed) {
		shader.setFloatUniform("dripSpeed", current.dripSpeed)
		previous.dripSpeed = current.dripSpeed
	}
	if (current.gravityInfluence != previous.gravityInfluence) {
		shader.setFloatUniform("gravityInfluence", current.gravityInfluence)
		previous.gravityInfluence = current.gravityInfluence
	}
	if (current.coreMode != previous.coreMode) {
		shader.setIntUniform("coreMode", current.coreMode)
		previous.coreMode = current.coreMode
	}
	if (current.particleCount != previous.particleCount) {
		shader.setFloatUniform("particleCount", current.particleCount)
		previous.particleCount = current.particleCount
	}
	if (current.particleScale != previous.particleScale) {
		shader.setFloatUniform("particleScale", current.particleScale)
		previous.particleScale = current.particleScale
	}
	if (current.glowIntensity != previous.glowIntensity) {
		shader.setFloatUniform("glowIntensity", current.glowIntensity)
		previous.glowIntensity = current.glowIntensity
	}
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun CopySettingsButton(params: GlowingSphereParams) {
    val context = LocalContext.current
    Button(onClick = {
        val settingsString = """
            GlowingSphereParams(
                rimColor = Color(${params.rimColor.red}, ${params.rimColor.green}, ${params.rimColor.blue}, ${params.rimColor.alpha}),
                coreColor = Color(${params.coreColor.red}, ${params.coreColor.green}, ${params.coreColor.blue}, ${params.coreColor.alpha}),
                liquidColor = Color(${params.liquidColor.red}, ${params.liquidColor.green}, ${params.liquidColor.blue}, ${params.liquidColor.alpha}),
                radius = ${params.radius}f,
                rimPower = ${params.rimPower}f,
                rimThickness = ${params.rimThickness}f,
                distortionStrength = ${params.distortionStrength}f,
                noiseScale = ${params.noiseScale}f,
                transparency = ${params.transparency}f,
                flowSpeed = ${params.flowSpeed}f,
                dripStrength = ${params.dripStrength}f,
                dripSpeed = ${params.dripSpeed}f,
                gravityInfluence = ${params.gravityInfluence}f,
                coreMode = ${params.coreMode},
                particleCount = ${params.particleCount}f,
                particleScale = ${params.particleScale}f,
                glowIntensity = ${params.glowIntensity}f
            )
        """.trimIndent()

        println(settingsString) // Вывод в консоль
        //val clipboardManager = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        //val clip = android.content.ClipData.newPlainText("GlowingSphereParams", settingsString)
        //clipboardManager.setPrimaryClip(clip)
    }) {
        Text("Copy Settings")
    }
}

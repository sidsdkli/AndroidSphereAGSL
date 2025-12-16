package com.example.lavaball

import android.graphics.RuntimeShader
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.lavaball.ui.theme.LavaBallTheme

class MainActivity : ComponentActivity() {
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LavaBallTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
	                GlowingSphereScreen()
	                //LavaBallScreen()
	                //LavaSphereScreen()
                    //LavaBall()
                }
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
fun LavaBall() {
    val shader = remember { RuntimeShader(LAVA_SHADER_SRC) }
    val brush = remember { ShaderBrush(shader) }

    var iTime by remember { mutableStateOf(0f) }
    var iResolution by remember { mutableStateOf(IntSize(0, 0)) }
    val lavaColor by remember { mutableStateOf(Color(1.0f, 0.7f, 0.2f)) }
    val ballColor by remember { mutableStateOf(Color(0.8f, 0.2f, 0.1f)) }
    var noiseScale by remember { mutableStateOf(3.0f) }
    var distortion by remember { mutableStateOf(0.2f) }
    var particleCount by remember { mutableStateOf(20.0f) }
    var particleSpeed by remember { mutableStateOf(0.4f) }
    var glowIntensity by remember { mutableStateOf(0.5f) }
    var particleSize by remember { mutableStateOf(0.015f) }
    var surfaceSpeed by remember { mutableStateOf(1.0f) }

    LaunchedEffect(Unit) {
        val startTime = withFrameNanos { it }
        while (true) {
            withFrameNanos {
                iTime = (it - startTime).toFloat() / 1_000_000_000
            }
        }
    }

    shader.setFloatUniform("iTime", iTime)
    shader.setFloatUniform("iResolution", iResolution.width.toFloat(), iResolution.height.toFloat())
    shader.setFloatUniform("lavaColor", lavaColor.red, lavaColor.green, lavaColor.blue, lavaColor.alpha)
    shader.setFloatUniform("ballColor", ballColor.red, ballColor.green, ballColor.blue, ballColor.alpha)
    shader.setFloatUniform("noiseScale", noiseScale)
    shader.setFloatUniform("distortion", distortion)
    shader.setFloatUniform("particleCount", particleCount)
    shader.setFloatUniform("particleSpeed", particleSpeed)
    shader.setFloatUniform("glowIntensity", glowIntensity)
    shader.setFloatUniform("particleSize", particleSize)
    shader.setFloatUniform("surfaceSpeed", surfaceSpeed)

    Column(modifier = Modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .onSizeChanged {
                    iResolution = it
                }
        ) {
            drawRect(brush)
        }

        Column(modifier = Modifier.padding(16.dp)) {
            SliderRow("Noise Scale", noiseScale, { noiseScale = it }, 1f..10f)
            SliderRow("Distortion", distortion, { distortion = it }, 0f..1f)
            SliderRow("Particle Count", particleCount, { particleCount = it }, 0f..50f)
            SliderRow("Particle Speed", particleSpeed, { particleSpeed = it }, 0f..2f)
            SliderRow("Glow Intensity", glowIntensity, { glowIntensity = it }, 0f..2f)
            SliderRow("Particle Size", particleSize, { particleSize = it }, 0.001f..0.05f)
            SliderRow("Surface Speed", surfaceSpeed, { surfaceSpeed = it }, 0f..2f)
        }
    }
}

@Composable
fun SliderRow(label: String, value: Float, onValueChange: (Float) -> Unit, valueRange: ClosedFloatingPointRange<Float>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label)
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.weight(1f, fill = false).fillMaxWidth(0.5f)
        )
    }
}

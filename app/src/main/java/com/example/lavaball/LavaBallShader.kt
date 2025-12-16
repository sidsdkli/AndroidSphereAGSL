package com.example.lavaball

const val LAVA_SHADER_SRC = """
    uniform float iTime;
    uniform vec2 iResolution;
    uniform vec4 lavaColor;
    uniform vec4 ballColor;
    uniform float noiseScale;
    uniform float distortion;
    uniform float particleCount;
    uniform float particleSpeed;
    uniform float glowIntensity;
    uniform float particleSize;
    uniform float surfaceSpeed;


    // 2D Random function - pseudo-random value from a 2D vector
    float random(vec2 st) {
        return fract(sin(dot(st.xy, vec2(12.9898, 78.233))) * 43758.5453123);
    }

    // 2D Value Noise function
    // Returns a smoothed, pseudo-random value for a given 2D coordinate.
    float noise(vec2 st) {
        vec2 i = floor(st);
        vec2 f = fract(st);

        // Four corners of a rectangle in the grid
        float a = random(i);
        float b = random(i + vec2(1.0, 0.0));
        float c = random(i + vec2(0.0, 1.0));
        float d = random(i + vec2(1.0, 1.0));

        // Smoothly interpolate between the corners
        vec2 u = f * f * (3.0 - 2.0 * f);
        return mix(a, b, u.x) + (c - a) * u.y * (1.0 - u.x) + (d - b) * u.y * u.x;
    }

    // Fractal Brownian Motion (FBM)
    // Adds multiple layers of noise (octaves) to create a more detailed and natural-looking texture.
    float fbm(vec2 st) {
        float value = 0.0;
        float amplitude = 0.5;
        for (int i = 0; i < 6; i++) {
            value += amplitude * noise(st);
            st *= 2.0;
            amplitude *= 0.5;
        }
        return value;
    }

    // Signed Distance Function for a circle.
    // Returns the signed distance from a point `p` to a circle of radius `r`.
    float sdCircle(vec2 p, float r) {
        return length(p) - r;
    }

    // Main shader function, executed for each pixel.
    vec4 main(vec2 fragCoord) {
        // Normalize coordinates to be resolution-independent, with (0,0) at the center.
        vec2 uv = (fragCoord.xy - 0.5 * iResolution.xy) / iResolution.y;
        vec2 originalUv = uv;

        // --- Main Lava Ball ---

        // Create time-varying coordinates for the noise to animate the surface.
        vec2 noiseCoord = uv * noiseScale + vec2(iTime * 0.1, iTime * 0.05);

        // Distort the sphere shape using noise. This makes the silhouette irregular.
        float distortionFactor = fbm(noiseCoord) * distortion;
        float sphereRadius = 0.4;
        float distToSphere = sdCircle(uv, sphereRadius) - distortionFactor;

        // --- Coloring the Lava Ball ---
        vec3 col = vec3(0.0);
        if (distToSphere < 0.0) {
            // Use another layer of noise for the lava texture itself.
            vec2 lavaNoiseCoord = uv * noiseScale * 2.0 + vec2(iTime * 0.2 * surfaceSpeed);
            float lavaNoise = fbm(lavaNoiseCoord);

            // Mix the two main colors based on the noise value.
            vec3 surfaceColor = mix(ballColor.rgb, lavaColor.rgb, lavaNoise);

            // Add a glowing core effect based on the distance from the center.
            float glow = 1.0 - smoothstep(0.0, sphereRadius, length(uv));
            col = mix(surfaceColor, lavaColor.rgb, glow * glowIntensity);

            // Apply a soft fade at the distorted edges for a hazy/blurry effect.
            float edgeSoftness = 0.02;
            col *= smoothstep(0.0, -edgeSoftness, distToSphere);
        }

        // --- Orbiting Particles ---
        const int MAX_PARTICLES = 50; // Corresponds to the slider's max value
        for (int i = 0; i < MAX_PARTICLES; i++) {
            if (float(i) >= particleCount) {
                break;
            }

            float i_f = float(i);

            // Calculate particle position in a circular orbit.
            // Randomness is added to speed and distance to make particles unique.
            float particleAngle = i_f * (6.28318 / max(1.0, particleCount)) + iTime * particleSpeed * (random(vec2(i_f, i_f)) * 0.5 + 0.5);
            float particleDist = sphereRadius + 0.1 + random(vec2(i_f, 0.0)) * 0.1;
            vec2 particlePos = vec2(cos(particleAngle), sin(particleAngle)) * particleDist;

            // Draw the particle using its own SDF.
            float distToParticle = sdCircle(originalUv - particlePos, particleSize);

            // Add the particle's glow to the final color.
            float particleGlow = smoothstep(particleSize, 0.0, distToParticle);
            col += vec3(particleGlow) * lavaColor.rgb * 1.5;
        }

        return vec4(col, 1.0);
    }
"""

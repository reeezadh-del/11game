package com.example.game.render

import android.opengl.GLES30
import android.util.Log

class ShaderProgram(
    vertexSource: String,
    fragmentSource: String
) {
    val programId: Int

    init {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vertexSource)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fragmentSource)
        programId = GLES30.glCreateProgram()
        GLES30.glAttachShader(programId, vs)
        GLES30.glAttachShader(programId, fs)
        GLES30.glLinkProgram(programId)

        val status = IntArray(1)
        GLES30.glGetProgramiv(programId, GLES30.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES30.glGetProgramInfoLog(programId)
            Log.e("ShaderProgram", "Link error: $log")
        }
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
    }

    fun use() {
        GLES30.glUseProgram(programId)
    }

    fun uniform(name: String): Int = GLES30.glGetUniformLocation(programId, name)

    companion object {
        private fun compileShader(type: Int, src: String): Int {
            val shader = GLES30.glCreateShader(type)
            GLES30.glShaderSource(shader, src)
            GLES30.glCompileShader(shader)
            val status = IntArray(1)
            GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
            if (status[0] == 0) {
                val log = GLES30.glGetShaderInfoLog(shader)
                Log.e("ShaderProgram", "Compile error ($type): $log")
            }
            return shader
        }
    }
}

object ShaderLibrary {

    const val WORLD_VS = """#version 300 es
        precision highp float;
        layout(location = 0) in vec3 aPos;
        layout(location = 1) in vec3 aNormal;
        layout(location = 2) in vec3 aColor;
        layout(location = 3) in float aMatType;

        uniform mat4 uMvp;
        uniform mat4 uModel;
        uniform float uTime;

        out vec3 vWorldPos;
        out vec3 vNormal;
        out vec3 vColor;
        out float vMatType;

        void main() {
            vec3 pos = aPos;
            // Realistic palm frond wind sway (matType 7.0)
            if (aMatType > 6.5 && aMatType < 7.5 && pos.y > 4.0) {
                float gust = sin(uTime * 1.45 + pos.x * 0.14 + pos.z * 0.18) * 0.26
                           + sin(uTime * 3.1 + pos.z * 0.4) * 0.08;
                float heightScale = clamp((pos.y - 4.0) * 0.09, 0.0, 1.0);
                pos.x += gust * heightScale;
                pos.z += gust * 0.55 * heightScale;
                pos.y -= abs(gust) * 0.08 * heightScale;
            }
            vec4 world = uModel * vec4(pos, 1.0);
            vWorldPos = world.xyz;
            vNormal = normalize(mat3(uModel) * aNormal);
            vColor = aColor;
            vMatType = aMatType;
            gl_Position = uMvp * vec4(pos, 1.0);
        }
    """

    const val WORLD_FS = """#version 300 es
        precision highp float;

        in vec3 vWorldPos;
        in vec3 vNormal;
        in vec3 vColor;
        in float vMatType;

        uniform vec3 uCameraPos;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uSkyTop;
        uniform vec3 uSkyHorizon;
        uniform float uTime;
        uniform float uNightFactor;
        uniform float uRainFactor;
        uniform float uUltraQuality;

        uniform vec3 uHeadlightPos;
        uniform vec3 uHeadlightDir;
        uniform float uHeadlightOn;

        uniform vec3 uSirenPos;
        uniform float uSirenPhase;
        uniform float uSirenOn;

        out vec4 fragColor;

        float hash21(vec2 p) {
            p = fract(p * vec2(123.34, 456.21));
            p += dot(p, p + 45.32);
            return fract(p.x * p.y);
        }

        float valueNoise(vec2 p) {
            vec2 i = floor(p);
            vec2 f = fract(p);
            f = f * f * (3.0 - 2.0 * f);
            float a = hash21(i);
            float b = hash21(i + vec2(1.0, 0.0));
            float c = hash21(i + vec2(0.0, 1.0));
            float d = hash21(i + vec2(1.0, 1.0));
            return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
        }

        float fbm(vec2 p) {
            float v = 0.0;
            float a = 0.5;
            for (int i = 0; i < 3; i++) {
                v += a * valueNoise(p);
                p *= 2.07;
                a *= 0.5;
            }
            return v;
        }

        vec3 acesFilm(vec3 x) {
            float a = 2.51;
            float b = 0.03;
            float c = 2.43;
            float d = 0.59;
            float e = 0.14;
            return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
        }

        void main() {
            vec3 N = normalize(vNormal);
            vec3 V = normalize(uCameraPos - vWorldPos);
            vec3 L = normalize(uSunDir);

            // Convert vertex color from sRGB-like authoring into linear space for realistic lighting
            vec3 baseColor = pow(max(vColor, vec3(0.0)), vec3(2.1));

            float roughness = 0.65;
            float metallic = 0.0;
            float clearcoat = 0.0;
            vec3 emissive = vec3(0.0);

            // Mat 0: Natural terrain (urban grass / sandy beach with shoreline wet zone!)
            if (vMatType < 0.5) {
                float grain = valueNoise(vWorldPos.xz * 1.6);
                baseColor *= mix(0.86, 1.12, grain);
                // Wet shoreline sand near x = 144..155
                if (vWorldPos.x > 122.0) {
                    float wetSand = smoothstep(141.0, 152.0, vWorldPos.x);
                    baseColor *= mix(1.0, 0.52, wetSand);
                    roughness = mix(0.85, 0.18, wetSand);
                } else {
                    roughness = 0.88;
                }
            }
            // Mat 1: Realistic Asphalt Road (aggregate micro-grain + tire wear + organic wet puddles)
            else if (vMatType > 0.5 && vMatType < 1.5) {
                float micro = hash21(floor(vWorldPos.xz * 8.0));
                float macro = fbm(vWorldPos.xz * 0.085);
                baseColor *= mix(0.82, 1.12, micro * 0.4 + macro * 0.6);

                // Subtle tire wear tracks along lanes
                float laneTrack = smoothstep(0.65, 0.98, abs(sin(vWorldPos.x * 0.55) * sin(vWorldPos.z * 0.04)));
                baseColor *= mix(1.0, 0.86, laneTrack * 0.35);

                float puddleNoise = fbm(vWorldPos.xz * 0.07 + vec2(3.1, 7.4));
                float wetness = clamp(uRainFactor * 0.92 + uUltraQuality * 0.38, 0.0, 1.0);
                float puddle = smoothstep(0.46, 0.68, puddleNoise) * wetness;
                baseColor *= mix(1.0, 0.52, puddle);
                roughness = mix(0.74, 0.07, puddle);
                clearcoat = puddle * 0.85;
            }
            // Mat 2: Sidewalk / Concrete / Timber Pier
            else if (vMatType > 1.5 && vMatType < 2.5) {
                float slab = valueNoise(vWorldPos.xz * 0.85);
                float jointX = step(0.95, fract(vWorldPos.x * 0.35));
                float jointZ = step(0.95, fract(vWorldPos.z * 0.35));
                float joints = clamp(jointX + jointZ, 0.0, 1.0);
                baseColor *= mix(0.88, 1.06, slab) * mix(1.0, 0.78, joints * 0.45);
                roughness = 0.78;
            }
            // Mat 3: Architectural Glass Curtain Wall & Concrete Towers
            else if (vMatType > 2.5 && vMatType < 3.5 && abs(N.y) < 0.45) {
                float uCoord = abs(N.x) > 0.5 ? vWorldPos.z : vWorldPos.x;
                vec2 grid = vec2(uCoord * 0.38, vWorldPos.y * 0.40);
                vec2 cell = floor(grid);
                vec2 f = fract(grid);

                // Recessed concrete/aluminum mullions between glass panes
                float inGlass = step(0.14, f.x) * step(f.x, 0.86) * step(0.20, f.y) * step(f.y, 0.84);
                float rnd = hash21(cell + floor(vWorldPos.xz * 0.03));

                if (inGlass > 0.5) {
                    // Tinted architectural glass reflects sky + sunset warmly
                    vec3 glassBase = baseColor * 0.22 + vec3(0.03, 0.06, 0.10);
                    // Interior depth shading
                    float interiorShade = 0.55 + 0.45 * (1.0 - f.y);
                    float isLit = step(0.46, rnd);
                    vec3 roomGlow = rnd > 0.88
                        ? vec3(0.45, 0.85, 1.0)
                        : (rnd > 0.76 ? vec3(1.0, 0.52, 0.75) : vec3(1.0, 0.82, 0.54));
                    float glowIntensity = mix(0.14, 1.35, uNightFactor) * interiorShade;
                    emissive = roomGlow * isLit * glowIntensity;
                    baseColor = glassBase;
                    roughness = 0.08;
                    metallic = 0.25;
                    clearcoat = 0.9;
                } else {
                    float concreteTex = valueNoise(vec2(uCoord * 1.5, vWorldPos.y * 1.5));
                    baseColor *= mix(0.78, 0.96, concreteTex);
                    roughness = 0.82;
                }
            }
            // Mat 4: Architectural Neon Sign / Trim
            else if (vMatType > 3.5 && vMatType < 4.5) {
                float pulse = 0.92 + 0.08 * sin(uTime * 2.8 + vWorldPos.x * 0.08);
                emissive = baseColor * (1.55 + uNightFactor * 0.85) * pulse;
                roughness = 0.2;
            }
            // Mat 5: Automotive Metallic Clearcoat Paint
            else if (vMatType > 4.5 && vMatType < 5.5) {
                roughness = 0.16;
                metallic = 0.55;
                clearcoat = 1.0;
            }
            // Mat 6: Tinted Automotive Windshield Glass
            else if (vMatType > 5.5 && vMatType < 6.5) {
                roughness = 0.05;
                metallic = 0.15;
                clearcoat = 1.0;
            }
            // Mat 7: Tropical Palm Foliage with Subsurface Sun Backlighting
            else if (vMatType > 6.5 && vMatType < 7.5) {
                roughness = 0.58;
                float backLight = pow(max(dot(V, -L), 0.0), 2.5) * 0.45;
                emissive = baseColor * uSunColor * backLight;
            }

            // Physically-inspired lighting (Diffuse + Specular + Fresnel Environment Reflection)
            float ndotl = max(dot(N, L), 0.0);
            float ndotv = max(dot(N, V), 0.001);
            vec3 H = normalize(L + V);
            float ndoth = max(dot(N, H), 0.0);

            // Soft hemisphere sky/ground ambient occlusion
            float hemi = N.y * 0.5 + 0.5;
            vec3 skyAmb = mix(uSkyHorizon * 0.24, uSkyTop * 0.32 + vec3(0.08, 0.08, 0.12), hemi);
            float groundAO = smoothstep(-0.2, 2.2, vWorldPos.y) * 0.25 + 0.75;
            vec3 ambient = skyAmb * groundAO;

            // Dual-lobe specular (base roughness + clearcoat)
            float specExp = mix(160.0, 14.0, roughness);
            float specBase = pow(ndoth, specExp) * mix(1.4, 0.08, roughness);
            float specCoat = pow(ndoth, 220.0) * clearcoat * 1.65;
            vec3 specular = uSunColor * (specBase + specCoat);

            // Fresnel reflection of realistic sky/horizon
            vec3 R = reflect(-V, N);
            float reflH = clamp(R.y * 0.5 + 0.5, 0.0, 1.0);
            vec3 envSky = mix(uSkyHorizon, uSkyTop, pow(reflH, 0.65));
            float fresnel = pow(1.0 - ndotv, 4.0);
            float reflAmt = mix(0.03, 0.82, max(clearcoat, 1.0 - roughness));
            vec3 envReflection = envSky * (0.14 + 0.86 * fresnel) * reflAmt;

            vec3 diffuseTerm = baseColor * (1.0 - metallic * 0.65) * (ambient + uSunColor * ndotl * 1.15);
            vec3 litColor = diffuseTerm + specular * mix(vec3(1.0), baseColor, metallic * 0.5) + envReflection + emissive;

            // Real-time Player Headlight Cone (warm halogen/LED beam)
            if (uHeadlightOn > 0.5) {
                vec3 toFrag = vWorldPos - uHeadlightPos;
                float distH = length(toFrag);
                if (distH < 56.0 && distH > 0.3) {
                    vec3 dirH = toFrag / distH;
                    float cone = smoothstep(0.64, 0.93, dot(dirH, normalize(uHeadlightDir)));
                    float atten = 1.0 - smoothstep(8.0, 56.0, distH);
                    litColor += baseColor * vec3(1.0, 0.94, 0.82) * cone * atten * (0.75 + uNightFactor * 1.1);
                }
            }

            // Real-time Police Siren Point Light
            if (uSirenOn > 0.5) {
                float distS = length(vWorldPos - uSirenPos);
                if (distS < 44.0) {
                    float attenS = 1.0 - smoothstep(3.0, 44.0, distS);
                    vec3 sirenCol = uSirenPhase > 0.0 ? vec3(1.0, 0.12, 0.22) : vec3(0.10, 0.45, 1.0);
                    litColor += sirenCol * attenS * (0.55 + uNightFactor * 0.75);
                }
            }

            // Atmospheric perspective haze
            float camDist = length(uCameraPos - vWorldPos);
            float fogStart = mix(105.0, 68.0, uRainFactor);
            float fogEnd = mix(390.0, 265.0, uRainFactor);
            float fog = clamp((camDist - fogStart) / (fogEnd - fogStart), 0.0, 0.94);

            vec3 composed = mix(litColor, uSkyHorizon * 0.92, fog);
            vec3 toneMapped = acesFilm(composed);
            vec3 gammaCorrected = pow(toneMapped, vec3(1.0 / 2.15));
            fragColor = vec4(gammaCorrected, 1.0);
        }
    """

    const val OCEAN_VS = """#version 300 es
        precision highp float;
        layout(location = 0) in vec3 aPos;
        layout(location = 1) in vec3 aNormal;
        layout(location = 2) in vec3 aColor;
        layout(location = 3) in float aMatType;

        uniform mat4 uMvp;
        uniform float uTime;

        out vec3 vWorldPos;
        out vec3 vWaveNormal;

        void main() {
            vec3 pos = aPos;
            float w1 = sin(pos.x * 0.19 + uTime * 1.7) * 0.34;
            float w2 = cos(pos.z * 0.14 - uTime * 1.35) * 0.26;
            float w3 = sin((pos.x * 0.8 + pos.z * 0.6) * 0.32 + uTime * 2.4) * 0.14;
            pos.y += w1 + w2 + w3;

            float dx = cos(pos.x * 0.19 + uTime * 1.7) * 0.19 * 0.34
                     + cos((pos.x * 0.8 + pos.z * 0.6) * 0.32 + uTime * 2.4) * 0.256 * 0.14;
            float dz = -sin(pos.z * 0.14 - uTime * 1.35) * 0.14 * 0.26
                     + cos((pos.x * 0.8 + pos.z * 0.6) * 0.32 + uTime * 2.4) * 0.192 * 0.14;
            vWaveNormal = normalize(vec3(-dx, 1.0, -dz));
            vWorldPos = pos;
            gl_Position = uMvp * vec4(pos, 1.0);
        }
    """

    const val OCEAN_FS = """#version 300 es
        precision highp float;
        in vec3 vWorldPos;
        in vec3 vWaveNormal;

        uniform vec3 uCameraPos;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uSkyTop;
        uniform vec3 uSkyHorizon;
        uniform float uTime;
        uniform float uNightFactor;

        out vec4 fragColor;

        vec3 acesFilm(vec3 x) {
            return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
        }

        void main() {
            // Add high-frequency micro-ripple detail in fragment shader for crisp realism
            float rx = cos(vWorldPos.x * 1.7 + uTime * 3.1) * 0.045;
            float rz = sin(vWorldPos.z * 1.9 - uTime * 2.7) * 0.045;
            vec3 N = normalize(vWaveNormal + vec3(rx, 0.0, rz));
            vec3 V = normalize(uCameraPos - vWorldPos);
            vec3 L = normalize(uSunDir);

            float fresnel = pow(1.0 - max(dot(N, V), 0.0), 4.0);
            vec3 deepWater = mix(vec3(0.01, 0.11, 0.19), vec3(0.01, 0.03, 0.09), uNightFactor);
            vec3 shallowWater = mix(vec3(0.02, 0.36, 0.42), vec3(0.03, 0.08, 0.18), uNightFactor);
            float shoreFactor = 1.0 - smoothstep(151.0, 198.0, vWorldPos.x);
            vec3 waterCol = mix(deepWater, shallowWater, shoreFactor);

            // Subsurface scattering through sunlit wave crests
            float sss = pow(max(dot(V, -L), 0.0), 3.5) * max(vWorldPos.y + 0.35, 0.0);
            waterCol += vec3(0.04, 0.38, 0.40) * sss * (1.0 - uNightFactor * 0.7);

            vec3 skyRefl = mix(uSkyHorizon, uSkyTop, 0.32);
            vec3 base = mix(waterCol, skyRefl, clamp(0.08 + fresnel * 0.86, 0.08, 0.92));

            // Realistic sun shimmer path
            vec3 H = normalize(L + V);
            float spec = pow(max(dot(N, H), 0.0), 180.0) * 2.6;
            base += uSunColor * spec;

            // Animated surf foam near beach
            float surf = sin(vWorldPos.z * 0.16 + uTime * 2.1) * 1.6 + cos(vWorldPos.z * 0.35 - uTime * 1.4) * 0.7;
            float foam = (1.0 - smoothstep(150.5, 155.8 + surf, vWorldPos.x)) * 0.72;
            base = mix(base, vec3(0.75, 0.82, 0.86), clamp(foam, 0.0, 1.0));

            float dist = length(uCameraPos - vWorldPos);
            float fog = clamp((dist - 105.0) / 290.0, 0.0, 0.94);
            vec3 outCol = pow(acesFilm(mix(base, uSkyHorizon * 0.92, fog)), vec3(1.0 / 2.15));
            fragColor = vec4(outCol, 1.0);
        }
    """

    const val SKY_VS = """#version 300 es
        precision highp float;
        layout(location = 0) in vec3 aPos;
        uniform mat4 uMvp;
        out vec3 vDir;
        void main() {
            vDir = normalize(aPos);
            gl_Position = uMvp * vec4(aPos, 1.0);
        }
    """

    const val SKY_FS = """#version 300 es
        precision highp float;
        in vec3 vDir;
        uniform vec3 uSkyTop;
        uniform vec3 uSkyHorizon;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform float uNightFactor;
        uniform float uTime;
        out vec4 fragColor;

        float hash21(vec2 p) {
            p = fract(p * vec2(123.34, 456.21));
            p += dot(p, p + 45.32);
            return fract(p.x * p.y);
        }

        float noise(vec2 p) {
            vec2 i = floor(p);
            vec2 f = fract(p);
            f = f * f * (3.0 - 2.0 * f);
            return mix(
                mix(hash21(i), hash21(i + vec2(1.0, 0.0)), f.x),
                mix(hash21(i + vec2(0.0, 1.0)), hash21(i + vec2(1.0, 1.0)), f.x),
                f.y
            );
        }

        float cloudFbm(vec2 p) {
            float v = 0.0;
            float a = 0.5;
            for (int i = 0; i < 4; i++) {
                v += a * noise(p);
                p *= 2.03;
                a *= 0.5;
            }
            return v;
        }

        vec3 acesFilm(vec3 x) {
            return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
        }

        void main() {
            vec3 d = normalize(vDir);
            float h = clamp(d.y, 0.0, 1.0);
            vec3 sky = mix(uSkyHorizon, uSkyTop, pow(h, 0.52));

            // Atmospheric sun scattering halo & disc
            float sunDot = max(dot(d, normalize(uSunDir)), 0.0);
            sky += uSunColor * pow(sunDot, 10.0) * 0.42;
            sky += uSunColor * smoothstep(0.9965, 0.9994, sunDot) * 2.2;

            // Volumetric-looking drifting coastal clouds
            if (h > 0.03) {
                vec2 cloudUv = (d.xz / (h + 0.16)) * 1.15 + vec2(uTime * 0.012, uTime * 0.006);
                float c = cloudFbm(cloudUv);
                float cloudMask = smoothstep(0.48, 0.78, c) * smoothstep(0.03, 0.22, h);
                vec3 cloudLit = mix(uSkyTop * 0.55 + vec3(0.18), uSunColor * 1.1 + vec3(0.25), pow(sunDot, 2.0) * 0.7 + 0.2);
                cloudLit *= mix(1.0, 0.28, uNightFactor);
                sky = mix(sky, cloudLit, cloudMask * 0.72);
            }

            // Crisp stars at night
            if (uNightFactor > 0.25 && h > 0.12) {
                vec2 starUv = floor(d.xz / (d.y + 0.15) * 95.0);
                float r = hash21(starUv);
                if (r > 0.992) {
                    float twinkle = 0.5 + 0.5 * sin(uTime * 2.8 + r * 100.0);
                    sky += vec3(0.92, 0.95, 1.0) * twinkle * uNightFactor;
                }
            }

            vec3 outCol = pow(acesFilm(sky), vec3(1.0 / 2.15));
            fragColor = vec4(outCol, 1.0);
        }
    """

    const val FX_VS = """#version 300 es
        precision highp float;
        layout(location = 0) in vec3 aPos;
        layout(location = 1) in vec3 aNormal;
        layout(location = 2) in vec3 aColor;
        layout(location = 3) in float aMatType;

        uniform mat4 uMvp;
        uniform vec4 uColorTint;

        out vec4 vColor;
        out vec3 vLocalPos;
        void main() {
            vColor = vec4(aColor * uColorTint.rgb, uColorTint.a);
            vLocalPos = aPos;
            gl_Position = uMvp * vec4(aPos, 1.0);
        }
    """

    const val FX_FS = """#version 300 es
        precision highp float;
        in vec4 vColor;
        in vec3 vLocalPos;
        uniform float uRadialFade;
        out vec4 fragColor;
        void main() {
            float alpha = vColor.a;
            if (uRadialFade > 0.5) {
                // Soft elliptical ambient-occlusion / contact shadow or underglow falloff
                float r = length(vLocalPos.xz);
                alpha *= smoothstep(1.0, 0.18, r);
            }
            fragColor = vec4(vColor.rgb, alpha);
        }
    """
}

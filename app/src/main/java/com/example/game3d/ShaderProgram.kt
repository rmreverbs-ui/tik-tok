package com.example.game3d

import android.opengl.GLES20
import android.util.Log

class ShaderProgram {
    val programId: Int

    val uMVPMatrix: Int
    val uModelMatrix: Int
    val uSunDir: Int
    val uSunColor: Int
    val uAmbientColor: Int
    val uFogColor: Int
    val uFogDensity: Int
    val uTintColor: Int
    val uEmissive: Int
    val uWetness: Int
    val uHeadlightPos: Int
    val uHeadlightDir: Int
    val uHeadlightStrength: Int
    val uCameraPos: Int

    val aPosition: Int
    val aNormal: Int
    val aColor: Int

    init {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        programId = GLES20.glCreateProgram()
        GLES20.glAttachShader(programId, vs)
        GLES20.glAttachShader(programId, fs)
        GLES20.glLinkProgram(programId)

        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(programId, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            Log.e("ShaderProgram", "Link error: ${GLES20.glGetProgramInfoLog(programId)}")
        }

        uMVPMatrix = GLES20.glGetUniformLocation(programId, "uMVPMatrix")
        uModelMatrix = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uSunDir = GLES20.glGetUniformLocation(programId, "uSunDir")
        uSunColor = GLES20.glGetUniformLocation(programId, "uSunColor")
        uAmbientColor = GLES20.glGetUniformLocation(programId, "uAmbientColor")
        uFogColor = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(programId, "uFogDensity")
        uTintColor = GLES20.glGetUniformLocation(programId, "uTintColor")
        uEmissive = GLES20.glGetUniformLocation(programId, "uEmissive")
        uWetness = GLES20.glGetUniformLocation(programId, "uWetness")
        uHeadlightPos = GLES20.glGetUniformLocation(programId, "uHeadlightPos")
        uHeadlightDir = GLES20.glGetUniformLocation(programId, "uHeadlightDir")
        uHeadlightStrength = GLES20.glGetUniformLocation(programId, "uHeadlightStrength")
        uCameraPos = GLES20.glGetUniformLocation(programId, "uCameraPos")

        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
        aColor = GLES20.glGetAttribLocation(programId, "aColor")
    }

    fun use() {
        GLES20.glUseProgram(programId)
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            Log.e("ShaderProgram", "Compile error: ${GLES20.glGetShaderInfoLog(shader)}")
        }
        return shader
    }

    private companion object {
        const val VERTEX_SHADER = """
            uniform mat4 uMVPMatrix;
            uniform mat4 uModelMatrix;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec3 vColor;
            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = normalize(mat3(uModelMatrix) * aNormal);
                vColor = aColor;
                gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
            }
        """

        const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uAmbientColor;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uTintColor;
            uniform float uEmissive;
            uniform float uWetness;
            uniform vec3 uHeadlightPos;
            uniform vec3 uHeadlightDir;
            uniform float uHeadlightStrength;
            uniform vec3 uCameraPos;

            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec3 vColor;

            void main() {
                vec3 baseColor = vColor * uTintColor;
                vec3 norm = normalize(vNormal);
                float diff = max(dot(norm, normalize(uSunDir)), 0.0);

                // Wet monsoon road darkening & puddle sheen on upward-facing surfaces
                float isUpward = smoothstep(0.6, 0.98, norm.y);
                float puddleNoise = sin(vWorldPos.x * 0.45) * cos(vWorldPos.z * 0.45);
                float wetFactor = uWetness * isUpward * (0.65 + 0.35 * puddleNoise);
                baseColor *= (1.0 - wetFactor * 0.24);

                vec3 viewVec = normalize(uCameraPos - vWorldPos);
                vec3 halfVec = normalize(normalize(uSunDir) + viewVec);
                float specPower = mix(14.0, 64.0, wetFactor);
                float spec = pow(max(dot(norm, halfVec), 0.0), specPower) * (0.06 + wetFactor * 0.65);

                // Tuk tuk headlight spotlight + wet reflection
                vec3 lightContrib = vec3(0.0);
                if (uHeadlightStrength > 0.01) {
                    vec3 toFrag = vWorldPos - uHeadlightPos;
                    float dist = length(toFrag);
                    if (dist < 42.0 && dist > 0.3) {
                        vec3 dirToFrag = toFrag / dist;
                        float spot = dot(dirToFrag, normalize(uHeadlightDir));
                        if (spot > 0.70) {
                            float cone = smoothstep(0.70, 0.94, spot);
                            float atten = 1.0 - (dist / 42.0);
                            float wetBoost = 1.0 + wetFactor * 0.65;
                            lightContrib = vec3(1.0, 0.93, 0.74) * cone * atten * atten * uHeadlightStrength * 1.55 * wetBoost;
                        }
                    }
                }

                vec3 litColor = baseColor * (uAmbientColor + uSunColor * diff + lightContrib) + uSunColor * spec;
                litColor = mix(litColor, baseColor * 1.40, clamp(uEmissive, 0.0, 1.0));

                float camDist = length(uCameraPos - vWorldPos);
                float fogFactor = clamp(1.0 - exp(-camDist * uFogDensity), 0.0, 0.92);
                vec3 finalColor = mix(litColor, uFogColor, fogFactor);
                gl_FragColor = vec4(finalColor, 1.0);
            }
        """
    }
}

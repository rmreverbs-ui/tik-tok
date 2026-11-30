package com.example.game3d

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class GpuMesh(vertices: FloatArray) {
    val vertexCount = vertices.size / 9
    private var vboId: Int

    init {
        if (vertices.isEmpty()) {
            vboId = 0
        } else {
            val buf: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer()
                .put(vertices)
            buf.position(0)

            val ids = IntArray(1)
            GLES20.glGenBuffers(1, ids, 0)
            vboId = ids[0]
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
            GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vertices.size * 4, buf, GLES20.GL_STATIC_DRAW)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        }
    }

    fun draw(shader: ShaderProgram) {
        if (vertexCount == 0 || vboId == 0) return
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        val stride = 9 * 4
        GLES20.glEnableVertexAttribArray(shader.aPosition)
        GLES20.glVertexAttribPointer(shader.aPosition, 3, GLES20.GL_FLOAT, false, stride, 0)
        GLES20.glEnableVertexAttribArray(shader.aNormal)
        GLES20.glVertexAttribPointer(shader.aNormal, 3, GLES20.GL_FLOAT, false, stride, 3 * 4)
        GLES20.glEnableVertexAttribArray(shader.aColor)
        GLES20.glVertexAttribPointer(shader.aColor, 3, GLES20.GL_FLOAT, false, stride, 6 * 4)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    fun dispose() {
        if (vboId != 0) {
            val ids = intArrayOf(vboId)
            GLES20.glDeleteBuffers(1, ids, 0)
            vboId = 0
        }
    }
}

class MeshBuilder {
    private val data = ArrayList<Float>(4096)

    val isEmpty: Boolean get() = data.isEmpty()

    fun build(): GpuMesh = GpuMesh(data.toFloatArray())

    fun addTri(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        r: Float, g: Float, b: Float
    ) {
        val ux = x2 - x1; val uy = y2 - y1; val uz = z2 - z1
        val vx = x3 - x1; val vy = y3 - y1; val vz = z3 - z1
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(0.0001f)
        nx /= len; ny /= len; nz /= len
        push(x1, y1, z1, nx, ny, nz, r, g, b)
        push(x2, y2, z2, nx, ny, nz, r, g, b)
        push(x3, y3, z3, nx, ny, nz, r, g, b)
    }

    private fun push(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, r: Float, g: Float, b: Float) {
        data.add(x); data.add(y); data.add(z)
        data.add(nx); data.add(ny); data.add(nz)
        data.add(r); data.add(g); data.add(b)
    }

    fun addQuad(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        r: Float, g: Float, b: Float
    ) {
        addTri(x1, y1, z1, x2, y2, z2, x3, y3, z3, r, g, b)
        addTri(x1, y1, z1, x3, y3, z3, x4, y4, z4, r, g, b)
    }

    fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, r: Float, g: Float, b: Float) {
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz
        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b)
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r * 0.88f, g * 0.88f, b * 0.88f)
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r * 0.92f, g * 0.92f, b * 0.92f)
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r * 0.95f, g * 0.95f, b * 0.95f)
        addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, (r * 1.06f).coerceAtMost(1f), (g * 1.06f).coerceAtMost(1f), (b * 1.06f).coerceAtMost(1f))
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r * 0.7f, g * 0.7f, b * 0.7f)
    }

    fun addCylinderY(cx: Float, cy: Float, cz: Float, radiusTop: Float, radiusBot: Float, height: Float, segs: Int, r: Float, g: Float, b: Float) {
        val y0 = cy
        val y1 = cy + height
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segs) * 2f * PI.toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            addQuad(
                cx + c0 * radiusBot, y0, cz + s0 * radiusBot,
                cx + c1 * radiusBot, y0, cz + s1 * radiusBot,
                cx + c1 * radiusTop, y1, cz + s1 * radiusTop,
                cx + c0 * radiusTop, y1, cz + s0 * radiusTop,
                r, g, b
            )
            addTri(cx, y1, cz, cx + c1 * radiusTop, y1, cz + s1 * radiusTop, cx + c0 * radiusTop, y1, cz + s0 * radiusTop, r, g, b)
        }
    }

    fun addTireX(radius: Float, width: Float, segs: Int = 14) {
        val hw = width * 0.5f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segs) * 2f * PI.toFloat()
            val y0 = cos(a0) * radius; val z0 = sin(a0) * radius
            val y1 = cos(a1) * radius; val z1 = sin(a1) * radius
            addQuad(-hw, y0, z0, hw, y0, z0, hw, y1, z1, -hw, y1, z1, 0.10f, 0.11f, 0.13f)
            val rIn = radius * 0.56f
            val ry0 = cos(a0) * rIn; val rz0 = sin(a0) * rIn
            val ry1 = cos(a1) * rIn; val rz1 = sin(a1) * rIn
            addQuad(hw, ry0, rz0, hw, y0, z0, hw, y1, z1, hw, ry1, rz1, 0.16f, 0.16f, 0.18f)
            addQuad(-hw, y0, z0, -hw, ry0, rz0, -hw, ry1, rz1, -hw, y1, z1, 0.16f, 0.16f, 0.18f)
        }
    }

    fun addWheelRimX(radius: Float, width: Float, segs: Int = 14) {
        val hw = width * 0.5f
        val rIn = radius * 0.58f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segs) * 2f * PI.toFloat()
            val ry0 = cos(a0) * rIn; val rz0 = sin(a0) * rIn
            val ry1 = cos(a1) * rIn; val rz1 = sin(a1) * rIn
            val rimShade = if (i % 2 == 0) 1.0f else 0.72f
            addTri(hw + 0.008f, 0f, 0f, hw + 0.008f, ry1, rz1, hw + 0.008f, ry0, rz0, rimShade, rimShade, rimShade)
            addTri(-hw - 0.008f, 0f, 0f, -hw - 0.008f, ry0, rz0, -hw - 0.008f, ry1, rz1, rimShade, rimShade, rimShade)
        }
    }
}

object ColomboMeshes {
    lateinit var tukTukPaintBody: GpuMesh
    lateinit var tukTukDecalStripe: GpuMesh
    lateinit var tukTukFrameAndRoof: GpuMesh
    lateinit var tukTukInterior: GpuMesh
    lateinit var tukTukSeatCushion: GpuMesh
    lateinit var tukTukHandlebar: GpuMesh
    lateinit var tukTukWiper: GpuMesh
    lateinit var tukTukHeadlight: GpuMesh
    lateinit var tukTukTailLight: GpuMesh
    lateinit var tukTukIndicator: GpuMesh
    lateinit var tukTukMeterGlow: GpuMesh
    lateinit var tukTukTire: GpuMesh
    lateinit var tukTukRim: GpuMesh

    lateinit var busBody: GpuMesh
    lateinit var carBody: GpuMesh
    lateinit var vanBody: GpuMesh
    lateinit var truckBody: GpuMesh

    lateinit var humanTorso: GpuMesh
    lateinit var humanHead: GpuMesh
    lateinit var humanLimb: GpuMesh
    lateinit var humanSarong: GpuMesh
    lateinit var humanSareeSash: GpuMesh
    lateinit var humanCap: GpuMesh
    lateinit var humanBackpack: GpuMesh

    lateinit var unitBox: GpuMesh
    lateinit var palmTree: GpuMesh
    lateinit var teaBush: GpuMesh
    lateinit var stupaMonument: GpuMesh
    lateinit var streetLampPole: GpuMesh
    lateinit var streetLampBulb: GpuMesh
    lateinit var beaconRing: GpuMesh
    lateinit var gpsArrow: GpuMesh
    lateinit var shadowDisc: GpuMesh
    lateinit var rainSplashRing: GpuMesh

    fun initAll() {
        tukTukPaintBody = buildTukTukPaintBody()
        tukTukDecalStripe = buildTukTukDecalStripe()
        tukTukFrameAndRoof = buildTukTukFrameAndRoof()
        tukTukInterior = buildTukTukInterior()
        tukTukSeatCushion = buildTukTukSeatCushion()
        tukTukHandlebar = buildTukTukHandlebar()
        tukTukWiper = MeshBuilder().apply {
            addBox(0f, 0.24f, 0f, 0.03f, 0.48f, 0.03f, 0.12f, 0.12f, 0.14f)
        }.build()
        tukTukHeadlight = MeshBuilder().apply {
            addCylinderY(0f, 0f, 0f, 0.14f, 0.14f, 0.08f, 12, 1f, 0.96f, 0.78f)
        }.build()
        tukTukTailLight = MeshBuilder().apply {
            addBox(0f, 0f, 0f, 0.15f, 0.09f, 0.06f, 0.95f, 0.15f, 0.15f)
        }.build()
        tukTukIndicator = MeshBuilder().apply {
            addBox(0f, 0f, 0f, 0.09f, 0.07f, 0.06f, 1.0f, 0.65f, 0.05f)
        }.build()
        tukTukMeterGlow = MeshBuilder().apply {
            addBox(0f, 0f, 0f, 0.14f, 0.08f, 0.06f, 0.18f, 0.95f, 0.45f)
        }.build()
        tukTukTire = MeshBuilder().apply { addTireX(0.24f, 0.14f, 14) }.build()
        tukTukRim = MeshBuilder().apply { addWheelRimX(0.24f, 0.14f, 14) }.build()

        busBody = buildBusMesh()
        carBody = buildCarMesh()
        vanBody = buildSchoolVanMesh()
        truckBody = buildTruckMesh()

        humanTorso = MeshBuilder().apply {
            addBox(0f, 0.98f, 0f, 0.42f, 0.56f, 0.24f, 1f, 1f, 1f)
        }.build()
        humanHead = MeshBuilder().apply {
            addBox(0f, 0.13f, 0f, 0.24f, 0.25f, 0.24f, 0.58f, 0.40f, 0.28f)
            addBox(0f, 0.25f, -0.01f, 0.26f, 0.08f, 0.26f, 0.10f, 0.08f, 0.08f)
        }.build()
        humanLimb = MeshBuilder().apply {
            addBox(0f, -0.28f, 0f, 0.13f, 0.56f, 0.13f, 1f, 1f, 1f)
        }.build()
        humanSarong = MeshBuilder().apply {
            addBox(0f, 0.44f, 0f, 0.40f, 0.52f, 0.26f, 1f, 1f, 1f)
        }.build()
        humanSareeSash = MeshBuilder().apply {
            addBox(0.06f, 1.00f, 0.13f, 0.28f, 0.46f, 0.04f, 1f, 1f, 1f)
        }.build()
        humanCap = MeshBuilder().apply {
            addBox(0f, 0.29f, 0.02f, 0.27f, 0.08f, 0.30f, 1f, 1f, 1f)
        }.build()
        humanBackpack = MeshBuilder().apply {
            addBox(0f, 1.00f, -0.17f, 0.30f, 0.38f, 0.14f, 0.18f, 0.26f, 0.46f)
        }.build()

        unitBox = MeshBuilder().apply {
            addBox(0f, 0.5f, 0f, 1f, 1f, 1f, 1f, 1f, 1f)
        }.build()

        palmTree = buildPalmTree()
        teaBush = MeshBuilder().apply {
            addBox(0f, 0.45f, 0f, 1.6f, 0.9f, 1.4f, 0.14f, 0.48f, 0.20f)
            addBox(0f, 0.85f, 0f, 1.4f, 0.35f, 1.2f, 0.20f, 0.62f, 0.24f)
        }.build()
        stupaMonument = MeshBuilder().apply {
            addBox(0f, 0.6f, 0f, 9f, 1.2f, 9f, 0.88f, 0.86f, 0.82f)
            addCylinderY(0f, 1.2f, 0f, 3.2f, 3.8f, 3.5f, 12, 0.96f, 0.96f, 0.96f)
            addCylinderY(0f, 4.7f, 0f, 0.45f, 2.2f, 3.2f, 12, 0.98f, 0.98f, 0.96f)
            addCylinderY(0f, 7.9f, 0f, 0.12f, 0.42f, 2.2f, 8, 0.96f, 0.78f, 0.22f)
        }.build()

        streetLampPole = MeshBuilder().apply {
            addBox(0f, 2.6f, 0f, 0.14f, 5.2f, 0.14f, 0.30f, 0.34f, 0.38f)
            addBox(0.45f, 5.15f, 0f, 0.95f, 0.10f, 0.12f, 0.30f, 0.34f, 0.38f)
        }.build()
        streetLampBulb = MeshBuilder().apply {
            addBox(0.82f, 5.05f, 0f, 0.28f, 0.12f, 0.20f, 1.0f, 0.92f, 0.65f)
        }.build()
        beaconRing = MeshBuilder().apply {
            addCylinderY(0f, 0.05f, 0f, 1.95f, 1.95f, 0.22f, 18, 1f, 1f, 1f)
        }.build()
        gpsArrow = MeshBuilder().apply {
            addBox(0f, 0f, -0.18f, 0.14f, 0.08f, 0.42f, 1f, 1f, 1f)
            addTri(-0.24f, 0.04f, 0.02f, 0.24f, 0.04f, 0.02f, 0f, 0.04f, 0.42f, 1f, 1f, 1f)
            addTri(-0.24f, -0.02f, 0.02f, 0f, -0.02f, 0.42f, 0.24f, -0.02f, 0.02f, 0.85f, 0.85f, 0.85f)
        }.build()
        shadowDisc = MeshBuilder().apply {
            addCylinderY(0f, 0.02f, 0f, 0.95f, 0.95f, 0.02f, 12, 0.05f, 0.06f, 0.08f)
        }.build()
        rainSplashRing = MeshBuilder().apply {
            addCylinderY(0f, 0.04f, 0f, 0.22f, 0.14f, 0.02f, 8, 0.78f, 0.88f, 0.98f)
        }.build()
    }

    private fun buildTukTukPaintBody(): GpuMesh = MeshBuilder().apply {
        addBox(0f, 0.42f, -0.25f, 1.26f, 0.38f, 1.52f, 1f, 1f, 1f)
        addBox(0f, 0.58f, -0.96f, 1.20f, 0.58f, 0.44f, 0.94f, 0.94f, 0.94f)
        addBox(0f, 0.64f, 0.64f, 0.74f, 0.74f, 0.42f, 1f, 1f, 1f)
        addBox(0f, 0.46f, 0.92f, 0.54f, 0.48f, 0.36f, 0.96f, 0.96f, 0.96f)
        addBox(0f, 0.35f, 1.12f, 0.36f, 0.28f, 0.22f, 0.92f, 0.92f, 0.92f)
        addBox(0f, 0.48f, 1.06f, 0.24f, 0.14f, 0.46f, 0.88f, 0.88f, 0.88f)
        addBox(-0.62f, 0.44f, -0.55f, 0.18f, 0.30f, 0.58f, 0.92f, 0.92f, 0.92f)
        addBox(0.62f, 0.44f, -0.55f, 0.18f, 0.30f, 0.58f, 0.92f, 0.92f, 0.92f)
    }.build()

    private fun buildTukTukDecalStripe(): GpuMesh = MeshBuilder().apply {
        // Side racing / lotus stripes & front nose chevron
        addBox(-0.645f, 0.46f, -0.35f, 0.03f, 0.12f, 1.15f, 1f, 1f, 1f)
        addBox(0.645f, 0.46f, -0.35f, 0.03f, 0.12f, 1.15f, 1f, 1f, 1f)
        addBox(0f, 0.72f, 0.86f, 0.42f, 0.10f, 0.03f, 1f, 1f, 1f)
        addBox(0f, 0.62f, -1.19f, 0.86f, 0.12f, 0.03f, 1f, 1f, 1f)
    }.build()

    private fun buildTukTukFrameAndRoof(): GpuMesh = MeshBuilder().apply {
        addBox(0f, 1.62f, -0.18f, 1.30f, 0.14f, 1.72f, 0.15f, 0.17f, 0.20f)
        addBox(0f, 1.70f, -0.18f, 1.18f, 0.08f, 1.56f, 0.22f, 0.24f, 0.28f)
        addBox(0f, 1.54f, -0.55f, 1.24f, 0.04f, 0.05f, 0.65f, 0.68f, 0.72f)
        addBox(0f, 1.54f, 0.12f, 1.24f, 0.04f, 0.05f, 0.65f, 0.68f, 0.72f)
        addBox(-0.56f, 1.12f, -0.96f, 0.08f, 0.98f, 0.08f, 0.18f, 0.18f, 0.20f)
        addBox(0.56f, 1.12f, -0.96f, 0.08f, 0.98f, 0.08f, 0.18f, 0.18f, 0.20f)
        addBox(-0.37f, 1.25f, 0.54f, 0.07f, 0.72f, 0.07f, 0.18f, 0.18f, 0.20f)
        addBox(0.37f, 1.25f, 0.54f, 0.07f, 0.72f, 0.07f, 0.18f, 0.18f, 0.20f)
        addBox(-0.58f, 0.78f, -0.45f, 0.04f, 0.05f, 0.85f, 0.78f, 0.80f, 0.84f)
        addBox(0.58f, 0.78f, -0.45f, 0.04f, 0.05f, 0.85f, 0.78f, 0.80f, 0.84f)
        addBox(0f, 0.26f, 1.24f, 0.52f, 0.08f, 0.08f, 0.80f, 0.82f, 0.86f)
        addBox(-0.36f, 0.22f, -1.05f, 0.10f, 0.10f, 0.52f, 0.34f, 0.36f, 0.40f)
        addBox(0f, 1.44f, 0.52f, 0.34f, 0.08f, 0.06f, 0.96f, 0.74f, 0.12f)
        addBox(-0.62f, 0.22f, -0.82f, 0.18f, 0.18f, 0.03f, 0.12f, 0.12f, 0.14f)
        addBox(0.62f, 0.22f, -0.82f, 0.18f, 0.18f, 0.03f, 0.12f, 0.12f, 0.14f)
        addBox(0f, 0.38f, -1.19f, 0.42f, 0.14f, 0.03f, 0.96f, 0.80f, 0.14f)
        addBox(0f, 0.32f, 1.23f, 0.32f, 0.11f, 0.03f, 0.96f, 0.80f, 0.14f)
        addBox(-0.44f, 1.14f, 0.54f, 0.12f, 0.09f, 0.04f, 0.22f, 0.24f, 0.28f)
        addBox(0.44f, 1.14f, 0.54f, 0.12f, 0.09f, 0.04f, 0.22f, 0.24f, 0.28f)
        addBox(0f, 1.24f, 0.58f, 0.68f, 0.56f, 0.03f, 0.58f, 0.78f, 0.92f)
    }.build()

    private fun buildTukTukInterior(): GpuMesh = MeshBuilder().apply {
        addBox(0f, 0.25f, -0.15f, 1.08f, 0.03f, 1.28f, 0.14f, 0.15f, 0.16f)
        addBox(0f, 0.92f, 0.45f, 0.66f, 0.14f, 0.20f, 0.15f, 0.16f, 0.18f)
        addBox(0f, 1.00f, 0.43f, 0.20f, 0.08f, 0.12f, 0.22f, 0.25f, 0.30f)
        addBox(0.24f, 1.01f, 0.43f, 0.14f, 0.09f, 0.10f, 0.12f, 0.13f, 0.15f)
    }.build()

    private fun buildTukTukSeatCushion(): GpuMesh = MeshBuilder().apply {
        // Driver seat & backrest + passenger bench tinted by Interior Theme
        addBox(0f, 0.60f, 0.08f, 0.48f, 0.14f, 0.42f, 1f, 1f, 1f)
        addBox(0f, 0.84f, -0.10f, 0.44f, 0.36f, 0.09f, 0.88f, 0.88f, 0.88f)
        addBox(0f, 0.64f, -0.58f, 1.08f, 0.18f, 0.46f, 1f, 1f, 1f)
        addBox(0f, 0.96f, -0.80f, 1.08f, 0.48f, 0.12f, 0.92f, 0.92f, 0.92f)
        addBox(-0.50f, 0.78f, -0.58f, 0.08f, 0.12f, 0.44f, 0.84f, 0.84f, 0.84f)
        addBox(0.50f, 0.78f, -0.58f, 0.08f, 0.12f, 0.44f, 0.84f, 0.84f, 0.84f)
    }.build()

    private fun buildTukTukHandlebar(): GpuMesh = MeshBuilder().apply {
        addBox(0f, 0f, 0f, 0.56f, 0.045f, 0.045f, 0.76f, 0.78f, 0.82f)
        addBox(-0.26f, 0f, 0f, 0.12f, 0.06f, 0.06f, 0.12f, 0.12f, 0.14f)
        addBox(0.26f, 0f, 0f, 0.12f, 0.06f, 0.06f, 0.12f, 0.12f, 0.14f)
        addBox(0f, -0.10f, 0.04f, 0.06f, 0.22f, 0.06f, 0.22f, 0.24f, 0.26f)
    }.build()

    private fun buildBusMesh(): GpuMesh = MeshBuilder().apply {
        addBox(0f, 1.25f, 0f, 2.35f, 1.9f, 7.2f, 0.85f, 0.16f, 0.16f)
        addBox(0f, 2.28f, 0f, 2.30f, 0.25f, 7.1f, 0.95f, 0.93f, 0.88f)
        addBox(0f, 1.68f, 0.15f, 2.38f, 0.65f, 6.4f, 0.24f, 0.38f, 0.48f)
        addBox(0f, 0.45f, 3.62f, 2.32f, 0.28f, 0.16f, 0.20f, 0.22f, 0.24f)
        addBox(0f, 2.44f, 0f, 1.80f, 0.16f, 5.2f, 0.62f, 0.64f, 0.68f)
    }.build()

    private fun buildCarMesh(): GpuMesh = MeshBuilder().apply {
        addBox(0f, 0.58f, 0f, 1.76f, 0.62f, 3.9f, 1f, 1f, 1f)
        addBox(0f, 1.08f, -0.25f, 1.48f, 0.52f, 2.0f, 0.22f, 0.34f, 0.44f)
        addBox(0f, 1.32f, -0.25f, 1.42f, 0.08f, 1.85f, 0.95f, 0.95f, 0.95f)
    }.build()

    private fun buildSchoolVanMesh(): GpuMesh = MeshBuilder().apply {
        addBox(0f, 0.92f, 0f, 1.82f, 1.32f, 4.3f, 0.96f, 0.74f, 0.12f)
        addBox(0f, 1.25f, 0.1f, 1.85f, 0.52f, 3.7f, 0.24f, 0.34f, 0.44f)
        addBox(0f, 1.62f, 0f, 1.72f, 0.10f, 4.1f, 0.95f, 0.95f, 0.95f)
    }.build()

    private fun buildTruckMesh(): GpuMesh = MeshBuilder().apply {
        addBox(0f, 1.05f, 1.65f, 2.15f, 1.45f, 1.9f, 0.18f, 0.46f, 0.68f)
        addBox(0f, 1.30f, 1.85f, 2.17f, 0.56f, 1.2f, 0.25f, 0.38f, 0.48f)
        addBox(0f, 1.25f, -1.1f, 2.25f, 1.75f, 3.6f, 0.78f, 0.74f, 0.65f)
    }.build()

    private fun buildPalmTree(): GpuMesh = MeshBuilder().apply {
        addCylinderY(0f, 0f, 0f, 0.22f, 0.32f, 2.5f, 7, 0.46f, 0.34f, 0.22f)
        addCylinderY(0.18f, 2.4f, 0.08f, 0.16f, 0.22f, 2.6f, 7, 0.50f, 0.37f, 0.24f)
        addCylinderY(0.32f, 4.9f, 0.12f, 0.12f, 0.16f, 2.2f, 7, 0.52f, 0.39f, 0.26f)
        for (i in 0 until 6) {
            val ang = (i / 6f) * 2f * PI.toFloat()
            val dx = cos(ang)
            val dz = sin(ang)
            val tx = 0.32f; val ty = 7.0f; val tz = 0.12f
            addTri(
                tx, ty, tz,
                tx + dx * 2.4f - dz * 0.45f, ty - 0.55f, tz + dz * 2.4f + dx * 0.45f,
                tx + dx * 2.4f + dz * 0.45f, ty - 0.55f, tz + dz * 2.4f - dx * 0.45f,
                0.18f, 0.54f, 0.22f
            )
        }
    }.build()
}

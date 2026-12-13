package com.example.game.render

import android.opengl.GLES30
import com.example.game.engine.BuildingStyle
import com.example.game.engine.CityWorld
import com.example.game.model.VehicleBodyStyle
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class MeshBuffer(
    vertices: FloatArray,
    val vertexCount: Int
) {
    val vboId: Int

    init {
        val ids = IntArray(1)
        GLES30.glGenBuffers(1, ids, 0)
        vboId = ids[0]
        val fb: FloatBuffer = ByteBuffer
            .allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
        fb.put(vertices)
        fb.position(0)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, fb, GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
    }

    fun draw(mode: Int = GLES30.GL_TRIANGLES) {
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        val stride = 10 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 3, GLES30.GL_FLOAT, false, stride, 6 * 4)
        GLES30.glEnableVertexAttribArray(3)
        GLES30.glVertexAttribPointer(3, 1, GLES30.GL_FLOAT, false, stride, 9 * 4)

        GLES30.glDrawArrays(mode, 0, vertexCount)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
    }

    fun release() {
        GLES30.glDeleteBuffers(1, intArrayOf(vboId), 0)
    }
}

private class VertexWriter(initialFloats: Int = 8192) {
    private var data = FloatArray(initialFloats)
    private var size = 0

    private fun ensure(extra: Int) {
        if (size + extra > data.size) {
            data = data.copyOf(maxOf(data.size * 2, size + extra))
        }
    }

    fun v(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
        mat: Float
    ) {
        ensure(10)
        data[size++] = x; data[size++] = y; data[size++] = z
        data[size++] = nx; data[size++] = ny; data[size++] = nz
        data[size++] = r; data[size++] = g; data[size++] = b
        data[size++] = mat
    }

    fun tri(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
        mat: Float
    ) {
        v(x1, y1, z1, nx, ny, nz, r, g, b, mat)
        v(x2, y2, z2, nx, ny, nz, r, g, b, mat)
        v(x3, y3, z3, nx, ny, nz, r, g, b, mat)
    }

    fun quadXZ(
        x0: Float, x1: Float, z0: Float, z1: Float, y: Float,
        r: Float, g: Float, b: Float, mat: Float
    ) {
        tri(x0, y, z0, x0, y, z1, x1, y, z1, 0f, 1f, 0f, r, g, b, mat)
        tri(x0, y, z0, x1, y, z1, x1, y, z0, 0f, 1f, 0f, r, g, b, mat)
    }

    fun box(
        cx: Float, cy: Float, cz: Float,
        hw: Float, hh: Float, hd: Float,
        r: Float, g: Float, b: Float,
        mat: Float,
        includeBottom: Boolean = false
    ) {
        val x0 = cx - hw; val x1 = cx + hw
        val y0 = cy - hh; val y1 = cy + hh
        val z0 = cz - hd; val z1 = cz + hd

        tri(x0, y1, z0, x0, y1, z1, x1, y1, z1, 0f, 1f, 0f, r, g, b, mat)
        tri(x0, y1, z0, x1, y1, z1, x1, y1, z0, 0f, 1f, 0f, r, g, b, mat)
        tri(x0, y0, z1, x1, y0, z1, x1, y1, z1, 0f, 0f, 1f, r, g, b, mat)
        tri(x0, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f, r, g, b, mat)
        tri(x1, y0, z0, x0, y0, z0, x0, y1, z0, 0f, 0f, -1f, r, g, b, mat)
        tri(x1, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, -1f, r, g, b, mat)
        tri(x1, y0, z1, x1, y0, z0, x1, y1, z0, 1f, 0f, 0f, r, g, b, mat)
        tri(x1, y0, z1, x1, y1, z0, x1, y1, z1, 1f, 0f, 0f, r, g, b, mat)
        tri(x0, y0, z0, x0, y0, z1, x0, y1, z1, -1f, 0f, 0f, r, g, b, mat)
        tri(x0, y0, z0, x0, y1, z1, x0, y1, z0, -1f, 0f, 0f, r, g, b, mat)

        if (includeBottom) {
            tri(x0, y0, z1, x0, y0, z0, x1, y0, z0, 0f, -1f, 0f, r, g, b, mat)
            tri(x0, y0, z1, x1, y0, z0, x1, y0, z1, 0f, -1f, 0f, r, g, b, mat)
        }
    }

    fun taperedPrism(
        cx: Float, y0: Float, y1: Float, cz: Float,
        hwBottom: Float, hdBottom: Float,
        hwTop: Float, hdTop: Float,
        r: Float, g: Float, b: Float,
        mat: Float
    ) {
        val bx0 = cx - hwBottom; val bx1 = cx + hwBottom
        val bz0 = cz - hdBottom; val bz1 = cz + hdBottom
        val tx0 = cx - hwTop; val tx1 = cx + hwTop
        val tz0 = cz - hdTop; val tz1 = cz + hdTop

        tri(tx0, y1, tz0, tx0, y1, tz1, tx1, y1, tz1, 0f, 1f, 0f, r, g, b, mat)
        tri(tx0, y1, tz0, tx1, y1, tz1, tx1, y1, tz0, 0f, 1f, 0f, r, g, b, mat)
        tri(bx0, y0, bz1, bx1, y0, bz1, tx1, y1, tz1, 0f, 0.45f, 0.89f, r, g, b, mat)
        tri(bx0, y0, bz1, tx1, y1, tz1, tx0, y1, tz1, 0f, 0.45f, 0.89f, r, g, b, mat)
        tri(bx1, y0, bz0, bx0, y0, bz0, tx0, y1, tz0, 0f, 0.45f, -0.89f, r, g, b, mat)
        tri(bx1, y0, bz0, tx0, y1, tz0, tx1, y1, tz0, 0f, 0.45f, -0.89f, r, g, b, mat)
        tri(bx1, y0, bz1, bx1, y0, bz0, tx1, y1, tz0, 0.89f, 0.45f, 0f, r, g, b, mat)
        tri(bx1, y0, bz1, tx1, y1, tz0, tx1, y1, tz1, 0.89f, 0.45f, 0f, r, g, b, mat)
        tri(bx0, y0, bz0, bx0, y0, bz1, tx0, y1, tz1, -0.89f, 0.45f, 0f, r, g, b, mat)
        tri(bx0, y0, bz0, tx0, y1, tz1, tx0, y1, tz0, -0.89f, 0.45f, 0f, r, g, b, mat)
    }

    /**
     * Cylindrical wheel aligned along X axis (axle) for smooth rolling tires and alloy rims.
     */
    fun cylinderX(
        cx: Float, cy: Float, cz: Float,
        halfWidth: Float, radius: Float, sides: Int,
        r: Float, g: Float, b: Float, mat: Float
    ) {
        val xL = cx - halfWidth
        val xR = cx + halfWidth
        for (i in 0 until sides) {
            val a0 = (i.toFloat() / sides) * (Math.PI.toFloat() * 2f)
            val a1 = ((i + 1).toFloat() / sides) * (Math.PI.toFloat() * 2f)
            val y0 = cy + cos(a0) * radius; val z0 = cz + sin(a0) * radius
            val y1 = cy + cos(a1) * radius; val z1 = cz + sin(a1) * radius
            val ny = cos((a0 + a1) * 0.5f)
            val nz = sin((a0 + a1) * 0.5f)

            // Tread quad
            tri(xL, y0, z0, xR, y0, z0, xR, y1, z1, 0f, ny, nz, r, g, b, mat)
            tri(xL, y0, z0, xR, y1, z1, xL, y1, z1, 0f, ny, nz, r, g, b, mat)
            // Caps
            tri(xR, cy, cz, xR, y1, z1, xR, y0, z0, 1f, 0f, 0f, r, g, b, mat)
            tri(xL, cy, cz, xL, y0, z0, xL, y1, z1, -1f, 0f, 0f, r, g, b, mat)
        }
    }

    fun toMesh(): MeshBuffer = MeshBuffer(data.copyOf(size), size / 10)
}

object MeshBuilder {

    fun buildCityGround(): MeshBuffer {
        val w = VertexWriter(98304)
        // Natural lush grass / terrain underneath city (-270..124)
        w.quadXZ(-270f, 124f, -270f, 270f, -0.06f, 0.16f, 0.28f, 0.16f, 0f)

        // Raised concrete sidewalks & curbs inside city blocks
        for (xi in 0 until CityWorld.xRoads.size - 1) {
            val x0 = CityWorld.xRoads[xi] + CityWorld.ROAD_HALF_WIDTH
            val x1 = CityWorld.xRoads[xi + 1] - CityWorld.ROAD_HALF_WIDTH
            for (zi in 0 until CityWorld.zRoads.size - 1) {
                val z0 = CityWorld.zRoads[zi] + CityWorld.ROAD_HALF_WIDTH
                val z1 = CityWorld.zRoads[zi + 1] - CityWorld.ROAD_HALF_WIDTH
                val cx = (x0 + x1) * 0.5f
                val cz = (z0 + z1) * 0.5f
                val hw = (x1 - x0) * 0.5f
                val hd = (z1 - z0) * 0.5f

                if (CityWorld.xRoads[xi] == -65f && CityWorld.zRoads[zi] == -65f) {
                    // Neon Central Plaza with tiered stone podium & central fountain basin
                    w.box(cx, 0.08f, cz, hw, 0.10f, hd, 0.36f, 0.34f, 0.38f, 2f)
                    w.box(cx, 0.25f, cz, 9.5f, 0.18f, 9.5f, 0.42f, 0.42f, 0.46f, 2f)
                    w.box(cx, 0.45f, cz, 7.5f, 0.06f, 7.5f, 0.14f, 0.65f, 0.78f, 5f)
                } else {
                    w.box(cx, 0.08f, cz, hw, 0.10f, hd, 0.38f, 0.37f, 0.39f, 2f)
                }
            }
        }

        // Realistic warm coastal beach sand
        w.quadXZ(120f, 155f, -270f, 270f, -0.04f, 0.84f, 0.74f, 0.56f, 0f)
        // Coastal stone seawall & promenade boardwalk
        w.box(122.5f, 0.14f, 0f, 3.2f, 0.16f, 250f, 0.52f, 0.48f, 0.44f, 2f)
        // Wooden Pier into Ocean
        w.box(164f, 0.24f, 0f, 42f, 0.26f, 6.8f, 0.44f, 0.30f, 0.20f, 2f)
        // Pier wooden support pilings
        for (px in 135..200 step 16) {
            w.box(px.toFloat(), -0.8f, -6.0f, 0.35f, 1.0f, 0.35f, 0.28f, 0.20f, 0.14f, 2f)
            w.box(px.toFloat(), -0.8f, 6.0f, 0.35f, 1.0f, 0.35f, 0.28f, 0.20f, 0.14f, 2f)
        }
        // Pier warm string-light rails
        w.box(164f, 0.72f, -6.5f, 41f, 0.08f, 0.14f, 0.96f, 0.80f, 0.50f, 4f)
        w.box(164f, 0.72f, 6.5f, 41f, 0.08f, 0.14f, 0.96f, 0.80f, 0.50f, 4f)

        // Asphalt roads (North-South)
        for (rx in CityWorld.xRoads) {
            w.quadXZ(rx - CityWorld.ROAD_HALF_WIDTH, rx + CityWorld.ROAD_HALF_WIDTH, -260f, 260f, 0.0f, 0.15f, 0.15f, 0.17f, 1f)
            // Double yellow centerlines
            for (z in -250 until 250 step 14) {
                if (CityWorld.zRoads.any { abs(it - z) < 12f }) continue
                w.quadXZ(rx - 0.32f, rx - 0.10f, z.toFloat(), z + 8f, 0.014f, 0.92f, 0.74f, 0.16f, 2f)
                w.quadXZ(rx + 0.10f, rx + 0.32f, z.toFloat(), z + 8f, 0.014f, 0.92f, 0.74f, 0.16f, 2f)
            }
        }
        // Asphalt roads (East-West)
        for (rz in CityWorld.zRoads) {
            w.quadXZ(-260f, 120f, rz - CityWorld.ROAD_HALF_WIDTH, rz + CityWorld.ROAD_HALF_WIDTH, 0.004f, 0.15f, 0.15f, 0.17f, 1f)
            for (x in -250 until 105 step 14) {
                if (CityWorld.xRoads.any { abs(it - x) < 12f }) continue
                w.quadXZ(x.toFloat(), x + 8f, rz - 0.32f, rz - 0.10f, 0.016f, 0.92f, 0.74f, 0.16f, 2f)
                w.quadXZ(x.toFloat(), x + 8f, rz + 0.10f, rz + 0.32f, 0.016f, 0.92f, 0.74f, 0.16f, 2f)
            }
        }

        // White Zebra Crosswalks at intersections
        for (rx in CityWorld.xRoads) {
            for (rz in CityWorld.zRoads) {
                for (stripe in -7..7 step 3) {
                    w.quadXZ(rx + stripe - 0.45f, rx + stripe + 0.45f, rz - 12.0f, rz - 9.2f, 0.019f, 0.88f, 0.88f, 0.88f, 2f)
                    w.quadXZ(rx + stripe - 0.45f, rx + stripe + 0.45f, rz + 9.2f, rz + 12.0f, 0.019f, 0.88f, 0.88f, 0.88f, 2f)
                }
            }
        }

        return w.toMesh()
    }

    fun buildCityBuildingsAndProps(): MeshBuffer {
        val w = VertexWriter(163840)

        for (b in CityWorld.buildings) {
            val r = b.bodyColor[0]
            val g = b.bodyColor[1]
            val bl = b.bodyColor[2]
            val nr = b.neonColor[0]
            val ng = b.neonColor[1]
            val nb = b.neonColor[2]

            // Ground-floor podium lobby
            w.box(b.x, 2.2f, b.z, b.halfW + 0.15f, 2.2f, b.halfD + 0.15f, r * 0.78f, g * 0.78f, bl * 0.80f, 2f)
            // Main tower
            w.box(b.x, b.height * 0.5f, b.z, b.halfW, b.height * 0.5f, b.halfD, r, g, bl, 3f)

            when (b.style) {
                BuildingStyle.SKYSCRAPER -> {
                    val crownH = b.height * 0.20f
                    w.box(b.x, b.height + crownH * 0.5f, b.z, b.halfW * 0.68f, crownH * 0.5f, b.halfD * 0.68f, r * 0.88f, g * 0.88f, bl * 0.92f, 3f)
                    // Rooftop HVAC mechanical units
                    w.box(b.x - b.halfW * 0.3f, b.height + crownH + 0.6f, b.z, 1.4f, 0.6f, 1.2f, 0.42f, 0.44f, 0.48f, 2f)
                    // Architectural rooftop accent strip & beacon spire
                    w.box(b.x, b.height + 0.25f, b.z, b.halfW + 0.12f, 0.22f, b.halfD + 0.12f, nr, ng, nb, 4f)
                    w.box(b.x, b.height + crownH + 3.2f, b.z, 0.28f, 3.2f, 0.28f, 0.65f, 0.68f, 0.72f, 5f)
                    w.box(b.x, b.height + crownH + 6.5f, b.z, 0.34f, 0.34f, 0.34f, 1.0f, 0.22f, 0.22f, 4f)
                }
                BuildingStyle.ART_DECO -> {
                    // Art-deco stepped parapet & marquee canopy
                    w.box(b.x, b.height + 1.2f, b.z, b.halfW * 0.75f, 1.2f, b.halfD * 0.75f, r * 0.95f, g * 0.92f, bl * 0.92f, 2f)
                    w.box(b.x, b.height + 0.32f, b.z, b.halfW + 0.2f, 0.25f, b.halfD + 0.2f, nr, ng, nb, 4f)
                    w.box(b.x, 4.3f, b.z, b.halfW + 0.45f, 0.22f, b.halfD + 0.45f, nr, ng, nb, 4f)
                }
                BuildingStyle.PENTHOUSE -> {
                    w.box(b.x, b.height + 1.6f, b.z, b.halfW * 0.55f, 1.6f, b.halfD * 0.55f, r * 0.9f, g * 0.9f, bl * 0.9f, 3f)
                    w.box(b.x, b.height + 0.22f, b.z, b.halfW + 0.1f, 0.18f, b.halfD + 0.1f, nr, ng, nb, 4f)
                }
            }
        }

        // Realistic curved Palm Trees (8 layered arched fronds!)
        for (p in CityWorld.palmTrees) {
            val segments = 5
            val segH = p.height / segments
            for (s in 0 until segments) {
                val bendX = s * s * 0.13f
                val rad = 0.40f - s * 0.055f
                val shade = 0.92f + (s % 2) * 0.12f
                w.box(
                    p.x + bendX,
                    s * segH + segH * 0.5f,
                    p.z,
                    rad,
                    segH * 0.54f,
                    rad,
                    0.38f * shade, 0.27f * shade, 0.18f * shade,
                    2f
                )
            }
            val topX = p.x + 16 * 0.13f
            val topY = p.height
            val frondCount = 8
            for (f in 0 until frondCount) {
                val ang = Math.toRadians((p.rotationDeg + f * (360f / frondCount)).toDouble())
                val dx = cos(ang).toFloat()
                val dz = sin(ang).toFloat()
                val midX = topX + dx * 2.6f
                val midZ = p.z + dz * 2.6f
                val tipX = topX + dx * 5.2f
                val tipZ = p.z + dz * 5.2f
                w.tri(
                    topX, topY + 0.35f, p.z,
                    midX - dz * 0.85f, topY - 0.35f, midZ + dx * 0.85f,
                    tipX, topY - 1.65f, tipZ,
                    0f, 1f, 0f,
                    0.14f, 0.46f, 0.18f,
                    7f
                )
                w.tri(
                    topX, topY + 0.35f, p.z,
                    tipX, topY - 1.65f, tipZ,
                    midX + dz * 0.85f, topY - 0.35f, midZ - dx * 0.85f,
                    0f, 1f, 0f,
                    0.18f, 0.54f, 0.22f,
                    7f
                )
            }
        }

        // Streetlamps with realistic metallic poles & warm LED housings
        for (l in CityWorld.streetLamps) {
            w.box(l.x, 3.8f, l.z, 0.13f, 3.8f, 0.13f, 0.24f, 0.26f, 0.30f, 5f)
            val armOffset = if (l.facingLeft) -0.95f else 0.95f
            w.box(l.x + armOffset, 7.45f, l.z, 0.95f, 0.10f, 0.10f, 0.24f, 0.26f, 0.30f, 5f)
            w.box(l.x + armOffset * 1.75f, 7.28f, l.z, 0.36f, 0.10f, 0.24f, 1.0f, 0.88f, 0.66f, 4f)
        }

        // Traffic Signal Poles at key downtown intersections
        val signalCorners = listOf(-65f, 0f, 65f, 110f)
        for (sx in signalCorners) {
            for (sz in listOf(-65f, 0f, 65f)) {
                val px = sx + 10.6f
                val pz = sz + 10.6f
                w.box(px, 3.1f, pz, 0.15f, 3.1f, 0.15f, 0.18f, 0.20f, 0.22f, 5f)
                w.box(px - 2.2f, 6.0f, pz, 2.2f, 0.12f, 0.12f, 0.18f, 0.20f, 0.22f, 5f)
                w.box(px - 3.6f, 5.65f, pz, 0.22f, 0.45f, 0.20f, 0.10f, 0.10f, 0.12f, 2f)
                w.box(px - 3.6f, 5.45f, pz - 0.21f, 0.11f, 0.11f, 0.04f, 0.15f, 0.95f, 0.35f, 4f)
            }
        }

        return w.toMesh()
    }

    fun buildOceanMesh(): MeshBuffer {
        val w = VertexWriter(32768)
        val xSteps = 32
        val zSteps = 48
        val xMin = 150f
        val xMax = 430f
        val zMin = -320f
        val zMax = 320f
        val dx = (xMax - xMin) / xSteps
        val dz = (zMax - zMin) / zSteps

        for (ix in 0 until xSteps) {
            val x0 = xMin + ix * dx
            val x1 = x0 + dx
            for (iz in 0 until zSteps) {
                val z0 = zMin + iz * dz
                val z1 = z0 + dz
                w.quadXZ(x0, x1, z0, z1, -0.35f, 0.04f, 0.42f, 0.56f, 0f)
            }
        }
        return w.toMesh()
    }

    fun buildSkyDome(): MeshBuffer {
        val w = VertexWriter(8192)
        val rings = 12
        val sectors = 24
        val radius = 520f
        for (r in 0 until rings) {
            val phi0 = (-0.15f + (r.toFloat() / rings) * (Math.PI.toFloat() * 0.65f))
            val phi1 = (-0.15f + ((r + 1).toFloat() / rings) * (Math.PI.toFloat() * 0.65f))
            for (s in 0 until sectors) {
                val th0 = (s.toFloat() / sectors) * (Math.PI.toFloat() * 2f)
                val th1 = ((s + 1).toFloat() / sectors) * (Math.PI.toFloat() * 2f)

                val p00x = radius * cos(phi0) * cos(th0); val p00y = radius * sin(phi0); val p00z = radius * cos(phi0) * sin(th0)
                val p10x = radius * cos(phi1) * cos(th0); val p10y = radius * sin(phi1); val p10z = radius * cos(phi1) * sin(th0)
                val p11x = radius * cos(phi1) * cos(th1); val p11y = radius * sin(phi1); val p11z = radius * cos(phi1) * sin(th1)
                val p01x = radius * cos(phi0) * cos(th1); val p01y = radius * sin(phi0); val p01z = radius * cos(phi0) * sin(th1)

                w.tri(p00x, p00y, p00z, p10x, p10y, p10z, p11x, p11y, p11z, 0f, 1f, 0f, 1f, 1f, 1f, 0f)
                w.tri(p00x, p00y, p00z, p11x, p11y, p11z, p01x, p01y, p01z, 0f, 1f, 0f, 1f, 1f, 1f, 0f)
            }
        }
        return w.toMesh()
    }

    /**
     * Sculpted realistic 3D automotive bodies with hood slope, side mirrors, exhaust diffusers, and metallic trim.
     */
    fun buildVehicleChassis(
        style: VehicleBodyStyle,
        primary: FloatArray,
        accent: FloatArray
    ): MeshBuffer {
        val w = VertexWriter(3072)
        val pr = primary[0]; val pg = primary[1]; val pb = primary[2]
        val ar = accent[0]; val ag = accent[1]; val ab = accent[2]

        when (style) {
            VehicleBodyStyle.SUPERCAR -> {
                // Lower aerodynamic body
                w.taperedPrism(0f, 0.34f, 0.72f, 0.0f, 1.12f, 2.40f, 1.08f, 2.28f, pr, pg, pb, 5f)
                // Sloped front hood & rear deck
                w.taperedPrism(0f, 0.72f, 0.94f, -0.08f, 1.06f, 2.15f, 0.96f, 1.65f, pr, pg, pb, 5f)
                // Tinted glass canopy
                w.taperedPrism(0f, 0.94f, 1.38f, -0.18f, 0.88f, 1.15f, 0.66f, 0.65f, 0.06f, 0.08f, 0.12f, 6f)
                // Side mirrors
                w.box(-1.14f, 0.96f, 0.65f, 0.12f, 0.06f, 0.10f, pr, pg, pb, 5f)
                w.box(1.14f, 0.96f, 0.65f, 0.12f, 0.06f, 0.10f, pr, pg, pb, 5f)
                // Carbon front splitter & rear diffuser
                w.box(0f, 0.30f, 2.36f, 1.08f, 0.05f, 0.18f, 0.10f, 0.10f, 0.12f, 2f)
                w.box(0f, 0.36f, -2.35f, 0.95f, 0.12f, 0.12f, 0.10f, 0.10f, 0.12f, 2f)
                // Active rear wing spoiler
                w.box(0f, 1.18f, -2.12f, 1.06f, 0.05f, 0.24f, ar, ag, ab, 5f)
                w.box(-0.55f, 1.02f, -2.10f, 0.05f, 0.16f, 0.14f, 0.12f, 0.12f, 0.15f, 5f)
                w.box(0.55f, 1.02f, -2.10f, 0.05f, 0.16f, 0.14f, 0.12f, 0.12f, 0.15f, 5f)
            }
            VehicleBodyStyle.COUPE -> {
                w.taperedPrism(0f, 0.36f, 0.94f, 0.0f, 1.04f, 2.30f, 0.98f, 2.16f, pr, pg, pb, 5f)
                w.taperedPrism(0f, 0.94f, 1.46f, -0.18f, 0.86f, 1.12f, 0.70f, 0.74f, 0.07f, 0.09f, 0.14f, 6f)
                w.box(-1.06f, 0.98f, 0.60f, 0.11f, 0.06f, 0.09f, pr, pg, pb, 5f)
                w.box(1.06f, 0.98f, 0.60f, 0.11f, 0.06f, 0.09f, pr, pg, pb, 5f)
                w.box(0f, 1.02f, -2.06f, 0.94f, 0.05f, 0.18f, ar, ag, ab, 5f)
            }
            VehicleBodyStyle.SUV -> {
                w.box(0f, 0.78f, 0.0f, 1.12f, 0.42f, 2.35f, pr, pg, pb, 5f)
                w.taperedPrism(0f, 1.20f, 1.86f, -0.25f, 1.02f, 1.45f, 0.92f, 1.25f, 0.08f, 0.10f, 0.15f, 6f)
                w.box(-1.14f, 1.22f, 0.70f, 0.12f, 0.08f, 0.10f, 0.14f, 0.14f, 0.16f, 5f)
                w.box(1.14f, 1.22f, 0.70f, 0.12f, 0.08f, 0.10f, 0.14f, 0.14f, 0.16f, 5f)
                w.box(0f, 1.90f, -0.25f, 0.85f, 0.06f, 1.10f, ar, ag, ab, 5f)
            }
            VehicleBodyStyle.INTERCEPTOR -> {
                w.taperedPrism(0f, 0.36f, 0.96f, 0.0f, 1.06f, 2.32f, 0.98f, 2.20f, pr, pg, pb, 5f)
                w.box(0f, 0.72f, 0.05f, 1.07f, 0.24f, 0.85f, ar, ag, ab, 5f)
                w.taperedPrism(0f, 0.96f, 1.48f, -0.10f, 0.86f, 1.05f, 0.72f, 0.72f, 0.06f, 0.08f, 0.13f, 6f)
                w.box(-0.32f, 1.56f, -0.05f, 0.28f, 0.09f, 0.14f, 1.0f, 0.12f, 0.22f, 4f)
                w.box(0.32f, 1.56f, -0.05f, 0.28f, 0.09f, 0.14f, 0.12f, 0.55f, 1.0f, 4f)
            }
        }

        // Front grille & twin metallic exhaust pipes
        w.box(0f, 0.48f, 2.32f, 0.56f, 0.12f, 0.06f, 0.08f, 0.08f, 0.10f, 2f)
        w.box(-0.48f, 0.36f, -2.36f, 0.10f, 0.06f, 0.10f, 0.75f, 0.78f, 0.82f, 5f)
        w.box(0.48f, 0.36f, -2.36f, 0.10f, 0.06f, 0.10f, 0.75f, 0.78f, 0.82f, 5f)

        // Emissive LED Headlights (+Z front)
        w.box(-0.68f, 0.64f, 2.30f, 0.22f, 0.08f, 0.08f, 1.0f, 0.96f, 0.86f, 4f)
        w.box(0.68f, 0.64f, 2.30f, 0.22f, 0.08f, 0.08f, 1.0f, 0.96f, 0.86f, 4f)
        // Emissive Taillights (-Z rear)
        w.box(-0.66f, 0.74f, -2.28f, 0.26f, 0.07f, 0.08f, 1.0f, 0.12f, 0.18f, 4f)
        w.box(0.66f, 0.74f, -2.28f, 0.26f, 0.07f, 0.08f, 1.0f, 0.12f, 0.18f, 4f)

        return w.toMesh()
    }

    /**
     * Smooth 12-sided cylindrical wheel with rubber tire and silver alloy rim!
     */
    fun buildWheelMesh(): MeshBuffer {
        val w = VertexWriter(1536)
        w.cylinderX(0f, 0f, 0f, 0.18f, 0.38f, 12, 0.08f, 0.08f, 0.10f, 2f)
        w.cylinderX(0f, 0f, 0f, 0.20f, 0.23f, 12, 0.78f, 0.80f, 0.85f, 5f)
        return w.toMesh()
    }

    fun buildUnitCube(r: Float, g: Float, b: Float, mat: Float): MeshBuffer {
        val w = VertexWriter(400)
        w.box(0f, 0f, 0f, 0.5f, 0.5f, 0.5f, r, g, b, mat, includeBottom = true)
        return w.toMesh()
    }

    fun buildBeaconCylinder(): MeshBuffer {
        val w = VertexWriter(1024)
        val sides = 24
        val r = 1.0f
        val h = 1.0f
        for (i in 0 until sides) {
            val a0 = (i.toFloat() / sides) * (Math.PI.toFloat() * 2f)
            val a1 = ((i + 1).toFloat() / sides) * (Math.PI.toFloat() * 2f)
            val x0 = r * cos(a0); val z0 = r * sin(a0)
            val x1 = r * cos(a1); val z1 = r * sin(a1)
            w.tri(x0, 0f, z0, x1, 0f, z1, x1, h, z1, 0f, 1f, 0f, 1f, 1f, 1f, 4f)
            w.tri(x0, 0f, z0, x1, h, z1, x0, h, z0, 0f, 1f, 0f, 1f, 1f, 1f, 4f)
        }
        return w.toMesh()
    }

    fun buildGroundQuad(): MeshBuffer {
        val w = VertexWriter(100)
        w.quadXZ(-1f, 1f, -1f, 1f, 0f, 1f, 1f, 1f, 4f)
        return w.toMesh()
    }

    fun buildYachtMesh(): MeshBuffer {
        val w = VertexWriter(600)
        w.taperedPrism(0f, 0.0f, 1.4f, 0f, 2.6f, 7.5f, 2.2f, 6.2f, 0.94f, 0.95f, 0.97f, 5f)
        w.taperedPrism(0f, 1.4f, 2.7f, -0.8f, 1.8f, 3.8f, 1.4f, 2.8f, 0.10f, 0.13f, 0.20f, 6f)
        w.box(0f, 2.75f, -0.8f, 1.45f, 0.12f, 2.8f, 0.95f, 0.88f, 0.72f, 2f)
        return w.toMesh()
    }
}

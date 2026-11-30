package com.example.game3d

import kotlin.math.abs

data class ColliderBox(
    val minX: Float,
    val maxX: Float,
    val minZ: Float,
    val maxZ: Float
)

data class BuildingPart(
    val cx: Float,
    val cy: Float,
    val cz: Float,
    val sx: Float,
    val sy: Float,
    val sz: Float,
    val r: Float,
    val g: Float,
    val b: Float,
    val glowsAtNight: Boolean = false
)

data class WorldBlockChunk(
    val centerX: Float,
    val centerZ: Float,
    val parts: List<BuildingPart>,
    val palmPositions: List<Pair<Float, Float>>,
    val lampPositions: List<Triple<Float, Float, Float>>
)

data class TrafficIntersection(
    val x: Float,
    val z: Float,
    val phaseOffsetSec: Float
)

data class SpeedBump(
    val x: Float,
    val z: Float,
    val alongZ: Boolean
)

object ColomboWorldMap {
    val roadCoords = floatArrayOf(-105f, -63f, -21f, 21f, 63f, 105f)
    const val ROAD_HALF_WIDTH = 5.5f

    val colliders = ArrayList<ColliderBox>()
    val chunks = ArrayList<WorldBlockChunk>()
    val intersections = ArrayList<TrafficIntersection>()
    val busStops = ArrayList<Pair<Float, Float>>()
    val speedBumps = ArrayList<SpeedBump>()

    lateinit var terrainAndRoadsMesh: GpuMesh
    lateinit var nightWindowMesh: GpuMesh

    fun buildWorldData() {
        colliders.clear()
        chunks.clear()
        intersections.clear()
        busStops.clear()
        speedBumps.clear()

        for (ix in roadCoords.indices) {
            for (iz in roadCoords.indices) {
                intersections.add(
                    TrafficIntersection(
                        x = roadCoords[ix],
                        z = roadCoords[iz],
                        phaseOffsetSec = ((ix + iz) % 2) * 14f
                    )
                )
            }
        }

        for (bx in 0 until roadCoords.size - 1) {
            for (bz in 0 until roadCoords.size - 1) {
                val x0 = roadCoords[bx] + 9.5f
                val x1 = roadCoords[bx + 1] - 9.5f
                val z0 = roadCoords[bz] + 9.5f
                val z1 = roadCoords[bz + 1] - 9.5f
                val cx = (x0 + x1) * 0.5f
                val cz = (z0 + z1) * 0.5f
                chunks.add(buildCityBlock(bx, bz, cx, cz))
            }
        }

        busStops.add(-63f + 7.2f to -40f)
        busStops.add(21f + 7.2f to -42f)
        busStops.add(-105f + 7.2f to 10f)
        busStops.add(21f - 7.2f to 36f)
        busStops.add(63f + 7.2f to 42f)
        busStops.add(-21f - 7.2f to 80f)

        // Speed bumps near Hospital, School & Pettah Market
        speedBumps.add(SpeedBump(21f, 10f, true))
        speedBumps.add(SpeedBump(63f, 52f, true))
        speedBumps.add(SpeedBump(21f, -52f, true))
        speedBumps.add(SpeedBump(-63f, -50f, true))
    }

    fun initGpuMeshes() {
        val builder = MeshBuilder()

        // Main Colombo city ground plane
        builder.addBox(12f, -0.15f, 0f, 260f, 0.30f, 290f, 0.28f, 0.34f, 0.25f)

        // Galle Face Green coastal lawn, promenade wall, beach, surf foam & Indian Ocean
        builder.addBox(-118f, -0.06f, 0f, 14f, 0.16f, 280f, 0.22f, 0.56f, 0.26f)
        builder.addBox(-125f, 0.35f, 0f, 0.6f, 0.6f, 260f, 0.84f, 0.80f, 0.72f) // seawall
        builder.addBox(-133f, -0.12f, 0f, 16f, 0.12f, 290f, 0.84f, 0.74f, 0.52f)
        builder.addBox(-141f, -0.14f, 0f, 3.5f, 0.08f, 295f, 0.90f, 0.95f, 0.98f) // surf foam
        builder.addBox(-202f, -0.25f, 0f, 120f, 0.20f, 340f, 0.06f, 0.34f, 0.56f)

        // Sidewalks with raised concrete curbs & Asphalt Roads
        for (coord in roadCoords) {
            builder.addBox(coord, 0.03f, 0f, 16.2f, 0.07f, 250f, 0.44f, 0.45f, 0.48f)
            builder.addBox(coord, 0.035f, 0f, ROAD_HALF_WIDTH * 2f, 0.075f, 250f, 0.14f, 0.15f, 0.17f)

            builder.addBox(0f, 0.032f, coord, 250f, 0.07f, 16.2f, 0.44f, 0.45f, 0.48f)
            builder.addBox(0f, 0.037f, coord, 250f, 0.075f, ROAD_HALF_WIDTH * 2f, 0.14f, 0.15f, 0.17f)
        }

        // Dashed yellow center lines
        for (coord in roadCoords) {
            var p = -118f
            while (p <= 118f) {
                val nearIntersection = roadCoords.any { abs(p - it) < 8.8f }
                if (!nearIntersection) {
                    builder.addBox(coord, 0.076f, p, 0.22f, 0.014f, 3.2f, 0.94f, 0.86f, 0.35f)
                    builder.addBox(p, 0.076f, coord, 3.2f, 0.014f, 0.22f, 0.94f, 0.86f, 0.35f)
                }
                p += 7f
            }
        }

        for (ix in roadCoords) {
            for (iz in roadCoords) {
                builder.addBox(ix, 0.042f, iz, ROAD_HALF_WIDTH * 2f, 0.078f, ROAD_HALF_WIDTH * 2f, 0.13f, 0.14f, 0.16f)
                for (s in -2..2) {
                    val off = s * 1.6f
                    builder.addBox(ix + off, 0.082f, iz - 6.8f, 0.7f, 0.012f, 2.2f, 0.92f, 0.92f, 0.92f)
                    builder.addBox(ix + off, 0.082f, iz + 6.8f, 0.7f, 0.012f, 2.2f, 0.92f, 0.92f, 0.92f)
                    builder.addBox(ix - 6.8f, 0.082f, iz + off, 2.2f, 0.012f, 0.7f, 0.92f, 0.92f, 0.92f)
                    builder.addBox(ix + 6.8f, 0.082f, iz + off, 2.2f, 0.012f, 0.7f, 0.92f, 0.92f, 0.92f)
                }
            }
        }

        // Yellow-and-black speed bumps
        for (bump in speedBumps) {
            builder.addBox(bump.x, 0.10f, bump.z, 10.2f, 0.12f, 0.9f, 0.95f, 0.76f, 0.12f)
        }

        // Bus stop shelters with bench
        for ((bx, bz) in busStops) {
            builder.addBox(bx, 1.3f, bz, 1.2f, 2.6f, 4.4f, 0.15f, 0.42f, 0.68f)
            builder.addBox(bx, 2.65f, bz, 1.9f, 0.18f, 4.8f, 0.94f, 0.68f, 0.14f)
            builder.addBox(bx - 0.3f, 0.48f, bz, 0.5f, 0.12f, 3.2f, 0.78f, 0.56f, 0.28f)
        }

        terrainAndRoadsMesh = builder.build()

        val winBuilder = MeshBuilder()
        for (chunk in chunks) {
            for (part in chunk.parts) {
                if (part.glowsAtNight) {
                    winBuilder.addBox(part.cx, part.cy, part.cz, part.sx, part.sy, part.sz, part.r, part.g, part.b)
                }
            }
        }
        nightWindowMesh = winBuilder.build()
    }

    private fun buildCityBlock(bx: Int, bz: Int, cx: Float, cz: Float): WorldBlockChunk {
        val parts = ArrayList<BuildingPart>()
        val palms = ArrayList<Pair<Float, Float>>()
        val lamps = ArrayList<Triple<Float, Float, Float>>()

        lamps.add(Triple(cx - 11.5f, cz - 11.5f, 45f))
        lamps.add(Triple(cx + 11.5f, cz + 11.5f, 225f))

        when {
            // Fort Railway Station (colonial arches + 4-sided clock tower + canopy)
            bx == 1 && bz == 0 -> {
                addSolidBuilding(parts, cx, cz, 21f, 8.8f, 14f, 0.72f, 0.24f, 0.19f, withWindows = true)
                // Arched colonnade pillars
                for (px in -8..8 step 4) {
                    parts.add(BuildingPart(cx + px, 2.1f, cz + 8.1f, 0.7f, 4.2f, 0.7f, 0.88f, 0.84f, 0.78f))
                }
                parts.add(BuildingPart(cx, 4.3f, cz + 7.8f, 18f, 0.5f, 2.8f, 0.88f, 0.82f, 0.72f))
                // Clock tower + spire + glowing clock faces
                parts.add(BuildingPart(cx, 13.0f, cz - 3.5f, 4.4f, 10f, 4.4f, 0.78f, 0.28f, 0.22f))
                parts.add(BuildingPart(cx, 16.5f, cz - 3.5f, 4.6f, 2.5f, 4.6f, 0.94f, 0.88f, 0.70f, glowsAtNight = true))
                parts.add(BuildingPart(cx, 19.2f, cz - 3.5f, 2.2f, 3.0f, 2.2f, 0.62f, 0.20f, 0.16f))
                palms.add(cx - 11f to cz + 9.5f)
                palms.add(cx + 11f to cz + 9.5f)
            }
            // Pettah Floating Market (colorful bazaar + crates + glowing signs)
            bx == 2 && bz == 0 -> {
                val awningColors = listOf(
                    Triple(0.88f, 0.22f, 0.18f),
                    Triple(0.95f, 0.68f, 0.12f),
                    Triple(0.14f, 0.56f, 0.78f),
                    Triple(0.20f, 0.64f, 0.38f)
                )
                for (i in 0..3) {
                    val ox = cx - 7.5f + (i % 2) * 15f
                    val oz = cz - 6.5f + (i / 2) * 13f
                    val col = awningColors[i]
                    addSolidBuilding(parts, ox, oz, 9f, 5.2f, 8f, 0.86f, 0.78f, 0.64f, withWindows = true)
                    parts.add(BuildingPart(ox, 3.2f, oz + 4.5f, 9.4f, 0.35f, 2.4f, col.first, col.second, col.third))
                    parts.add(BuildingPart(ox - 2.5f, 0.55f, oz + 4.8f, 1.4f, 1.1f, 1.2f, 0.76f, 0.54f, 0.28f)) // spice crates
                    parts.add(BuildingPart(ox + 2.5f, 4.4f, oz + 4.1f, 3.6f, 0.8f, 0.2f, 0.98f, 0.84f, 0.22f, glowsAtNight = true))
                }
            }
            // Ceypetco Petrol Station (open forecourt + 4 fuel pumps + canopy)
            bx == 3 && bz == 1 -> {
                parts.add(BuildingPart(cx, 4.8f, cz, 19f, 0.75f, 13f, 0.86f, 0.18f, 0.18f))
                parts.add(BuildingPart(cx, 5.3f, cz, 19.2f, 0.35f, 13.2f, 0.96f, 0.78f, 0.14f))
                parts.add(BuildingPart(cx, 4.35f, cz, 17f, 0.15f, 11f, 0.98f, 0.96f, 0.86f, glowsAtNight = true))
                addSolidBuilding(parts, cx - 7f, cz - 7.5f, 6.5f, 4.6f, 5f, 0.92f, 0.92f, 0.94f, withWindows = true)
                addSolidBuilding(parts, cx - 3.5f, cz - 1.5f, 1.2f, 2.1f, 1.2f, 0.85f, 0.20f, 0.20f, withWindows = false)
                addSolidBuilding(parts, cx + 3.5f, cz - 1.5f, 1.2f, 2.1f, 1.2f, 0.15f, 0.45f, 0.75f, withWindows = false)
                palms.add(cx + 10.5f to cz + 10f)
            }
            // Colombo National Hospital (medical tower + ambulance bay + Red Cross)
            bx == 2 && bz == 2 -> {
                addSolidBuilding(parts, cx, cz, 19f, 14f, 15f, 0.94f, 0.95f, 0.96f, withWindows = true)
                parts.add(BuildingPart(cx, 3.2f, cz + 8.8f, 8.5f, 0.4f, 3.0f, 0.82f, 0.88f, 0.94f))
                parts.add(BuildingPart(cx, 10.8f, cz + 7.65f, 3.4f, 0.95f, 0.25f, 0.88f, 0.12f, 0.14f, glowsAtNight = true))
                parts.add(BuildingPart(cx, 10.8f, cz + 7.65f, 0.95f, 3.4f, 0.25f, 0.88f, 0.12f, 0.14f, glowsAtNight = true))
                palms.add(cx - 11f to cz + 10f)
                palms.add(cx + 11f to cz + 10f)
            }
            // Colombo Central College / School
            bx == 3 && bz == 3 -> {
                addSolidBuilding(parts, cx, cz - 2f, 20f, 7.8f, 11f, 0.92f, 0.86f, 0.72f, withWindows = true)
                parts.add(BuildingPart(cx, 8.2f, cz - 2f, 20.8f, 1.0f, 11.8f, 0.72f, 0.28f, 0.16f))
                parts.add(BuildingPart(cx, 2.0f, cz + 8f, 14f, 0.08f, 7f, 0.24f, 0.62f, 0.28f)) // cricket lawn
                palms.add(cx - 10f to cz + 8f)
                palms.add(cx + 10f to cz + 8f)
            }
            // Bambalapitiya Kottu Kade & Restaurants
            bx == 1 && bz == 3 -> {
                addSolidBuilding(parts, cx - 5f, cz, 9.5f, 5.8f, 11f, 0.94f, 0.64f, 0.26f, withWindows = true)
                addSolidBuilding(parts, cx + 6f, cz, 8.5f, 7.5f, 10f, 0.24f, 0.62f, 0.54f, withWindows = true)
                parts.add(BuildingPart(cx - 5f, 4.4f, cz + 5.7f, 6.8f, 1.1f, 0.22f, 0.98f, 0.82f, 0.18f, glowsAtNight = true))
                palms.add(cx + 11f to cz + 10f)
            }
            // Outer Residential Village
            bx == 4 || bz == 4 -> {
                val houseOffsets = listOf(-6.5f to -6.5f, 6.5f to 6.5f)
                for ((ox, oz) in houseOffsets) {
                    val hx = cx + ox
                    val hz = cz + oz
                    addSolidBuilding(parts, hx, hz, 8.5f, 4.2f, 7.5f, 0.92f, 0.87f, 0.78f, withWindows = true)
                    parts.add(BuildingPart(hx, 4.6f, hz, 9.2f, 0.9f, 8.2f, 0.74f, 0.28f, 0.18f))
                }
                palms.add(cx - 8f to cz + 8f)
                palms.add(cx + 8f to cz - 8f)
            }
            // Commercial High-Rises with rooftop water tanks & balconies
            else -> {
                val seed = bx * 7 + bz * 13
                val h1 = 10f + (seed % 4) * 4.5f
                val h2 = 7.5f + ((seed + 2) % 3) * 3.8f
                val c1 = if (seed % 2 == 0) Triple(0.80f, 0.82f, 0.86f) else Triple(0.88f, 0.79f, 0.65f)
                val c2 = if (seed % 3 == 0) Triple(0.24f, 0.48f, 0.62f) else Triple(0.76f, 0.56f, 0.44f)
                addSolidBuilding(parts, cx - 5.5f, cz - 3f, 10f, h1, 11f, c1.first, c1.second, c1.third, withWindows = true)
                parts.add(BuildingPart(cx - 5.5f, h1 + 0.9f, cz - 3f, 2.2f, 1.8f, 2.2f, 0.22f, 0.24f, 0.28f)) // rooftop water tank
                addSolidBuilding(parts, cx + 6.5f, cz + 4f, 9f, h2, 10f, c2.first, c2.second, c2.third, withWindows = true)
                palms.add(cx + 10.5f to cz - 9.5f)
                if (bx == 0) palms.add(cx - 11f to cz + 9f)
            }
        }

        return WorldBlockChunk(cx, cz, parts, palms, lamps)
    }

    private fun addSolidBuilding(
        parts: MutableList<BuildingPart>,
        cx: Float,
        cz: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        r: Float,
        g: Float,
        b: Float,
        withWindows: Boolean
    ) {
        parts.add(BuildingPart(cx, sy * 0.5f, cz, sx, sy, sz, r, g, b))
        colliders.add(ColliderBox(cx - sx * 0.5f, cx + sx * 0.5f, cz - sz * 0.5f, cz + sz * 0.5f))
        parts.add(BuildingPart(cx, 1.25f, cz + sz * 0.5f + 0.05f, 1.6f, 2.5f, 0.12f, 0.22f, 0.16f, 0.12f))

        if (withWindows) {
            val floors = (sy / 3.4f).toInt().coerceIn(1, 5)
            for (f in 0 until floors) {
                val wy = 2.6f + f * 3.1f
                if (wy + 0.8f < sy) {
                    val cols = if (sx > 12f) 3 else 2
                    for (c in 0 until cols) {
                        val wx = cx - sx * 0.28f + c * (sx * 0.56f / (cols - 1).coerceAtLeast(1))
                        parts.add(BuildingPart(wx, wy, cz + sz * 0.5f + 0.05f, 1.4f, 1.2f, 0.10f, 0.96f, 0.84f, 0.45f, glowsAtNight = true))
                        parts.add(BuildingPart(wx, wy, cz - sz * 0.5f - 0.05f, 1.4f, 1.2f, 0.10f, 0.96f, 0.84f, 0.45f, glowsAtNight = true))
                    }
                }
            }
        }
    }
}

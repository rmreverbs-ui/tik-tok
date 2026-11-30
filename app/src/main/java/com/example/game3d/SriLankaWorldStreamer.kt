package com.example.game3d

import com.example.data.BiomeType
import com.example.data.IslandTown
import com.example.data.RoadCategory
import com.example.data.SriLankaGeography
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot

data class StreamedChunkData(
    val key: Long,
    val gx: Int,
    val gz: Int,
    val centerX: Float,
    val centerZ: Float,
    val terrainMesh: GpuMesh?,
    val propPalms: List<Triple<Float, Float, Float>>,
    val propTeaBushes: List<Triple<Float, Float, Float>>,
    val propStupas: List<Triple<Float, Float, Float>>
)

/**
 * 4GB RAM optimized dynamic island chunk streamer.
 * Loads only nearby 96m x 96m world tiles outside Colombo's core grid and disposes GPU VBOs on eviction.
 */
class SriLankaWorldStreamer {

    companion object {
        const val CHUNK_SIZE = 96f
        const val TILE_SUBDIV = 4 // 4x4 terrain quads per chunk -> lightweight & smooth hills
    }

    private val loadedChunks = LinkedHashMap<Long, StreamedChunkData>()

    fun activeChunkCount(): Int = loadedChunks.size

    fun computeNeededKeys(focusX: Float, focusZ: Float, highQuality: Boolean): Set<Long> {
        val radiusChunks = if (highQuality) 2 else 1 // 5x5 max (25 chunks) or 3x3 (9 chunks) for 4GB RAM
        val cgx = floor(focusX / CHUNK_SIZE).toInt()
        val cgz = floor(focusZ / CHUNK_SIZE).toInt()
        val needed = HashSet<Long>()
        for (dx in -radiusChunks..radiusChunks) {
            for (dz in -radiusChunks..radiusChunks) {
                val gx = cgx + dx
                val gz = cgz + dz
                val cx = (gx + 0.5f) * CHUNK_SIZE
                val cz = (gz + 0.5f) * CHUNK_SIZE
                // Skip chunk (0,0) and immediate Colombo core covered by high-detail ColomboWorldMap
                if (cx in -135f..135f && cz in -135f..135f) continue
                needed.add(packKey(gx, gz))
            }
        }
        return needed
    }

    fun updateActiveChunks(focusX: Float, focusZ: Float, highQuality: Boolean, buildGpuMeshes: Boolean = true): Collection<StreamedChunkData> {
        val needed = computeNeededKeys(focusX, focusZ, highQuality)

        // Evict distant chunks and dispose GPU buffers immediately
        val iter = loadedChunks.entries.iterator()
        while (iter.hasNext()) {
            val entry = iter.next()
            if (entry.key !in needed) {
                entry.value.terrainMesh?.dispose()
                iter.remove()
            }
        }

        // Load newly entered chunks
        for (k in needed) {
            if (!loadedChunks.containsKey(k)) {
                val (gx, gz) = unpackKey(k)
                loadedChunks[k] = buildChunk(k, gx, gz, buildGpuMeshes)
            }
        }

        return loadedChunks.values
    }

    fun clearAll() {
        loadedChunks.values.forEach { it.terrainMesh?.dispose() }
        loadedChunks.clear()
    }

    private fun packKey(gx: Int, gz: Int): Long = (gx.toLong() shl 32) or (gz.toLong() and 0xFFFFFFFFL)

    private fun unpackKey(key: Long): Pair<Int, Int> {
        val gx = (key shr 32).toInt()
        val gz = key.toInt()
        return gx to gz
    }

    private fun buildChunk(key: Long, gx: Int, gz: Int, buildGpuMeshes: Boolean): StreamedChunkData {
        val xStart = gx * CHUNK_SIZE
        val zStart = gz * CHUNK_SIZE
        val cx = xStart + CHUNK_SIZE * 0.5f
        val cz = zStart + CHUNK_SIZE * 0.5f

        val nearestTown = SriLankaGeography.findNearestTown(cx, cz)
        val palms = ArrayList<Triple<Float, Float, Float>>()
        val teaBushes = ArrayList<Triple<Float, Float, Float>>()
        val stupas = ArrayList<Triple<Float, Float, Float>>()

        val builder = if (buildGpuMeshes) MeshBuilder() else null

        if (builder != null) {
            val step = CHUNK_SIZE / TILE_SUBDIV
            for (ix in 0 until TILE_SUBDIV) {
                for (iz in 0 until TILE_SUBDIV) {
                    val x0 = xStart + ix * step
                    val z0 = zStart + iz * step
                    val x1 = x0 + step
                    val z1 = z0 + step
                    val mx = (x0 + x1) * 0.5f
                    val mz = (z0 + z1) * 0.5f

                    val inside = SriLankaGeography.isInsideIslandApprox(mx, mz)
                    val (r, g, b) = if (!inside) {
                        Triple(0.06f, 0.34f, 0.56f) // Indian Ocean / Bay of Bengal
                    } else {
                        when (nearestTown.biome) {
                            BiomeType.COASTAL -> if (hypot(mx - nearestTown.x, mz - nearestTown.z) < 42f) {
                                Triple(0.84f, 0.74f, 0.52f)
                            } else {
                                Triple(0.24f, 0.48f, 0.24f)
                            }
                            BiomeType.TEA_HIGHLANDS -> Triple(0.16f, 0.46f, 0.20f)
                            BiomeType.VILLAGE_PADDY -> if ((ix + iz) % 2 == 0) {
                                Triple(0.28f, 0.58f, 0.22f)
                            } else {
                                Triple(0.22f, 0.44f, 0.20f)
                            }
                            BiomeType.DRY_FOREST -> Triple(0.36f, 0.44f, 0.22f)
                            BiomeType.HERITAGE -> Triple(0.34f, 0.46f, 0.26f)
                            BiomeType.CITY -> Triple(0.28f, 0.35f, 0.26f)
                        }
                    }

                    val y00 = if (inside) SriLankaGeography.sampleGroundHeight(x0, z0) else -0.25f
                    val y10 = if (inside) SriLankaGeography.sampleGroundHeight(x1, z0) else -0.25f
                    val y11 = if (inside) SriLankaGeography.sampleGroundHeight(x1, z1) else -0.25f
                    val y01 = if (inside) SriLankaGeography.sampleGroundHeight(x0, z1) else -0.25f
                    builder.addQuad(x0, y00, z0, x0, y01, z1, x1, y11, z1, x1, y10, z0, r, g, b)
                }
            }

            // Connecting island highways/roads passing near or inside this chunk
            for (seg in SriLankaGeography.roads) {
                val a = SriLankaGeography.findTown(seg.fromId)
                val b = SriLankaGeography.findTown(seg.toId)
                val minX = minOf(a.x, b.x) - 18f
                val maxX = maxOf(a.x, b.x) + 18f
                val minZ = minOf(a.z, b.z) - 18f
                val maxZ = maxOf(a.z, b.z) + 18f
                if (xStart + CHUNK_SIZE < minX || xStart > maxX || zStart + CHUNK_SIZE < minZ || zStart > maxZ) continue

                addRoadSegmentIntoChunk(builder, a, b, seg.category, xStart, zStart, CHUNK_SIZE)
            }

            // Town buildings, petrol sheds, bridges, waterfalls inside this chunk
            for (town in SriLankaGeography.towns) {
                if (town.id == "colombo") continue
                if (town.x in xStart..(xStart + CHUNK_SIZE) && town.z in zStart..(zStart + CHUNK_SIZE)) {
                    addTownScenery(builder, town, stupas)
                }
            }
        }

        // Biome vegetation props outside roadways
        val insideCenter = SriLankaGeography.isInsideIslandApprox(cx, cz)
        if (insideCenter) {
            val seed = abs(gx * 31 + gz * 17)
            for (i in 0..3) {
                val px = xStart + 14f + ((seed + i * 23) % 68)
                val pz = zStart + 14f + ((seed + i * 41) % 68)
                if (SriLankaGeography.distanceToNearestRoad(px, pz) < 12f) continue
                val py = SriLankaGeography.sampleGroundHeight(px, pz)
                if (nearestTown.biome == BiomeType.TEA_HIGHLANDS) {
                    teaBushes.add(Triple(px, py, pz))
                } else {
                    palms.add(Triple(px, py, pz))
                }
            }
        }

        val mesh = if (builder != null && !builder.isEmpty) builder.build() else null
        return StreamedChunkData(key, gx, gz, cx, cz, mesh, palms, teaBushes, stupas)
    }

    private fun addRoadSegmentIntoChunk(
        builder: MeshBuilder,
        a: IslandTown,
        b: IslandTown,
        category: RoadCategory,
        xStart: Float,
        zStart: Float,
        size: Float
    ) {
        val totalDist = hypot(b.x - a.x, b.z - a.z).coerceAtLeast(1f)
        val slices = (totalDist / 24f).toInt().coerceIn(4, 26)
        val dx = (b.x - a.x) / totalDist
        val dz = (b.z - a.z) / totalDist
        val perpX = -dz * (category.widthMeters * 0.5f)
        val perpZ = dx * (category.widthMeters * 0.5f)
        val (rr, rg, rb) = when (category) {
            RoadCategory.DIRT_ROAD -> Triple(0.56f, 0.42f, 0.28f)
            RoadCategory.HIGHWAY -> Triple(0.16f, 0.18f, 0.22f)
            else -> Triple(0.14f, 0.15f, 0.17f)
        }

        for (i in 0 until slices) {
            val t0 = i.toFloat() / slices
            val t1 = (i + 1).toFloat() / slices
            val mx = a.x + (b.x - a.x) * ((t0 + t1) * 0.5f)
            val mz = a.z + (b.z - a.z) * ((t0 + t1) * 0.5f)
            if (mx !in (xStart - 16f)..(xStart + size + 16f) || mz !in (zStart - 16f)..(zStart + size + 16f)) {
                continue
            }
            val ax0 = a.x + (b.x - a.x) * t0
            val az0 = a.z + (b.z - a.z) * t0
            val ax1 = a.x + (b.x - a.x) * t1
            val az1 = a.z + (b.z - a.z) * t1
            val y0 = SriLankaGeography.sampleGroundHeight(ax0, az0) + 0.08f
            val y1 = SriLankaGeography.sampleGroundHeight(ax1, az1) + 0.08f
            builder.addQuad(
                ax0 - perpX, y0, az0 - perpZ,
                ax1 - perpX, y1, az1 - perpZ,
                ax1 + perpX, y1, az1 + perpZ,
                ax0 + perpX, y0, az0 + perpZ,
                rr, rg, rb
            )
            // Center stripe on paved highways & main roads
            if (category != RoadCategory.DIRT_ROAD && i % 2 == 0) {
                val sx = -dz * 0.18f
                val sz = dx * 0.18f
                builder.addQuad(
                    ax0 - sx, y0 + 0.02f, az0 - sz,
                    ax1 - sx, y1 + 0.02f, az1 - sz,
                    ax1 + sx, y1 + 0.02f, az1 + sz,
                    ax0 + sx, y0 + 0.02f, az0 + sz,
                    0.95f, 0.85f, 0.30f
                )
            }
        }
    }

    private fun addTownScenery(
        builder: MeshBuilder,
        town: IslandTown,
        stupas: MutableList<Triple<Float, Float, Float>>
    ) {
        val ty = town.elevationY
        // Town paved junction square
        builder.addBox(town.x, ty + 0.04f, town.z, 26f, 0.08f, 26f, 0.28f, 0.30f, 0.33f)

        // Sri Lankan shops & tiled-roof buildings around the square
        val offsets = listOf(-14f to -14f, 14f to -14f, -14f to 14f)
        for ((idx, off) in offsets.withIndex()) {
            val bx = town.x + off.first
            val bz = town.z + off.second
            val by = SriLankaGeography.sampleGroundHeight(bx, bz)
            val bh = if (town.biome == BiomeType.CITY) 9.5f else 5.0f
            val wallR = if (idx == 0) 0.92f else 0.86f
            val wallG = if (idx == 1) 0.82f else 0.78f
            val wallB = if (idx == 2) 0.64f else 0.70f
            builder.addBox(bx, by + bh * 0.5f, bz, 8.5f, bh, 7.5f, wallR, wallG, wallB)
            builder.addBox(bx, by + bh + 0.45f, bz, 9.2f, 0.9f, 8.2f, 0.72f, 0.28f, 0.18f)
        }

        // Ceypetco Petrol Shed canopy at (+8, -8)
        if (town.hasPetrolStation) {
            val px = town.x + 8f
            val pz = town.z - 8f
            val py = SriLankaGeography.sampleGroundHeight(px, pz)
            builder.addBox(px, py + 3.8f, pz, 8f, 0.5f, 6f, 0.86f, 0.18f, 0.18f)
            builder.addBox(px - 2f, py + 1.1f, pz, 1.0f, 2.2f, 1.0f, 0.95f, 0.75f, 0.15f)
            builder.addBox(px + 2f, py + 1.1f, pz, 1.0f, 2.2f, 1.0f, 0.16f, 0.45f, 0.78f)
        }

        // Heritage White Stupa / Temple
        if (town.biome == BiomeType.HERITAGE || town.id == "kalutara") {
            val sx = town.x + 18f
            val sz = town.z + 18f
            val sy = SriLankaGeography.sampleGroundHeight(sx, sz)
            stupas.add(Triple(sx, sy, sz))
        }

        // Cascading mountain waterfall visual
        if (town.hasWaterfall) {
            val wx = town.x - 24f
            val wz = town.z + 18f
            val wy = SriLankaGeography.sampleGroundHeight(wx, wz)
            builder.addBox(wx, wy + 7f, wz - 2.5f, 10f, 14f, 5f, 0.36f, 0.38f, 0.40f)
            builder.addBox(wx, wy + 7f, wz + 0.3f, 3.6f, 14f, 0.8f, 0.72f, 0.90f, 0.98f)
        }

        // Railway crossing barrier gates
        if (town.hasRailwayCrossing) {
            val rx = town.x
            val rz = town.z + 13f
            val ry = SriLankaGeography.sampleGroundHeight(rx, rz)
            builder.addBox(rx - 6f, ry + 1.1f, rz, 0.35f, 2.2f, 0.35f, 0.94f, 0.76f, 0.14f)
            builder.addBox(rx, ry + 0.06f, rz, 14f, 0.08f, 1.4f, 0.36f, 0.28f, 0.22f)
        }
    }
}

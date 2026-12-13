package com.example.game.engine

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

enum class BuildingStyle {
    SKYSCRAPER,
    ART_DECO,
    PENTHOUSE
}

data class CityBuilding(
    val x: Float,
    val z: Float,
    val halfW: Float,
    val halfD: Float,
    val height: Float,
    val bodyColor: FloatArray,
    val neonColor: FloatArray,
    val style: BuildingStyle
)

data class PalmTree(
    val x: Float,
    val z: Float,
    val height: Float,
    val rotationDeg: Float
)

data class StreetLamp(
    val x: Float,
    val z: Float,
    val facingLeft: Boolean
)

data class YachtProp(
    val x: Float,
    val z: Float,
    val headingDeg: Float,
    val bobOffset: Float
)

data class Landmark(
    val id: String,
    val nameEn: String,
    val nameFa: String,
    val x: Float,
    val z: Float
)

object CityWorld {
    const val WORLD_MIN = -260f
    const val WORLD_MAX = 260f
    const val OCEAN_START_X = 152f
    const val BEACH_START_X = 123f

    // Major North-South avenues (X coordinates)
    val xRoads = listOf(-195f, -130f, -65f, 0f, 65f, 110f)
    // Major East-West streets (Z coordinates)
    val zRoads = listOf(-195f, -130f, -65f, 0f, 65f, 130f, 195f)
    const val ROAD_HALF_WIDTH = 9.5f

    val buildings: List<CityBuilding>
    val palmTrees: List<PalmTree>
    val streetLamps: List<StreetLamp>
    val yachts: List<YachtProp>
    val landmarks: List<Landmark>

    init {
        val rng = Random(6062026)
        val builtBuildings = mutableListOf<CityBuilding>()
        val builtPalms = mutableListOf<PalmTree>()
        val builtLamps = mutableListOf<StreetLamp>()

        val artDecoColors = listOf(
            floatArrayOf(0.95f, 0.56f, 0.72f),
            floatArrayOf(0.55f, 0.86f, 0.94f),
            floatArrayOf(0.96f, 0.80f, 0.52f),
            floatArrayOf(0.76f, 0.62f, 0.96f),
            floatArrayOf(0.92f, 0.90f, 0.88f)
        )
        val downtownColors = listOf(
            floatArrayOf(0.18f, 0.22f, 0.34f),
            floatArrayOf(0.24f, 0.26f, 0.38f),
            floatArrayOf(0.16f, 0.28f, 0.36f),
            floatArrayOf(0.28f, 0.22f, 0.36f),
            floatArrayOf(0.22f, 0.25f, 0.30f)
        )
        val neonPalette = listOf(
            floatArrayOf(1.0f, 0.16f, 0.58f), // Vice Magenta
            floatArrayOf(0.0f, 0.94f, 1.0f),  // Electric Cyan
            floatArrayOf(1.0f, 0.72f, 0.08f), // Sunset Gold
            floatArrayOf(0.68f, 0.25f, 1.0f)  // Neon Violet
        )

        // Generate city blocks between X and Z roads
        for (xi in 0 until xRoads.size - 1) {
            val x0 = xRoads[xi] + ROAD_HALF_WIDTH + 5.5f
            val x1 = xRoads[xi + 1] - ROAD_HALF_WIDTH - 5.5f
            val isOceanDriveBlock = (xi == xRoads.size - 2) // between 65 and 110

            for (zi in 0 until zRoads.size - 1) {
                val z0 = zRoads[zi] + ROAD_HALF_WIDTH + 5.5f
                val z1 = zRoads[zi + 1] - ROAD_HALF_WIDTH - 5.5f

                // Keep central Neon Plaza open at (x between -65..0, z between -65..0)
                if (xRoads[xi] == -65f && zRoads[zi] == -65f) {
                    // Add palm ring around central Neon Plaza
                    builtPalms.add(PalmTree(-46f, -46f, 11f, 15f))
                    builtPalms.add(PalmTree(-19f, -46f, 11.5f, 80f))
                    builtPalms.add(PalmTree(-46f, -19f, 10.5f, 140f))
                    builtPalms.add(PalmTree(-19f, -19f, 12f, 220f))
                    continue
                }

                // Subdivide block into 2x2 building parcels for rich skyline density
                val midX = (x0 + x1) * 0.5f
                val midZ = (z0 + z1) * 0.5f
                val subBoxes = listOf(
                    floatArrayOf(x0, midX - 2f, z0, midZ - 2f),
                    floatArrayOf(midX + 2f, x1, z0, midZ - 2f),
                    floatArrayOf(x0, midX - 2f, midZ + 2f, z1),
                    floatArrayOf(midX + 2f, x1, midZ + 2f, z1)
                )

                for (box in subBoxes) {
                    val bx = (box[0] + box[1]) * 0.5f
                    val bz = (box[2] + box[3]) * 0.5f
                    val maxHalfW = (box[1] - box[0]) * 0.5f
                    val maxHalfD = (box[3] - box[2]) * 0.5f
                    if (maxHalfW < 4f || maxHalfD < 4f) continue

                    val hw = maxHalfW * (0.78f + rng.nextFloat() * 0.18f)
                    val hd = maxHalfD * (0.78f + rng.nextFloat() * 0.18f)

                    val style: BuildingStyle
                    val height: Float
                    val bodyCol: FloatArray
                    if (isOceanDriveBlock) {
                        style = BuildingStyle.ART_DECO
                        height = 14f + rng.nextFloat() * 18f
                        bodyCol = artDecoColors[rng.nextInt(artDecoColors.size)]
                    } else if (xi >= 1 && xi <= 3 && zi >= 1 && zi <= 4) {
                        style = if (rng.nextFloat() > 0.35f) BuildingStyle.SKYSCRAPER else BuildingStyle.PENTHOUSE
                        height = 28f + rng.nextFloat() * 44f
                        bodyCol = downtownColors[rng.nextInt(downtownColors.size)]
                    } else {
                        style = BuildingStyle.PENTHOUSE
                        height = 16f + rng.nextFloat() * 22f
                        bodyCol = downtownColors[rng.nextInt(downtownColors.size)]
                    }

                    val neonCol = neonPalette[rng.nextInt(neonPalette.size)]
                    builtBuildings.add(
                        CityBuilding(
                            x = bx,
                            z = bz,
                            halfW = hw,
                            halfD = hd,
                            height = height,
                            bodyColor = bodyCol,
                            neonColor = neonCol,
                            style = style
                        )
                    )
                }
            }
        }

        // Palm trees along Ocean Drive beachfront promenade & main avenues
        for (z in -215..215 step 24) {
            if (abs(z) < 11) continue // keep pier entrance clear
            builtPalms.add(PalmTree(122f, z.toFloat(), 10.5f + rng.nextFloat() * 3.5f, rng.nextFloat() * 360f))
            if (z % 48 == 0) {
                builtPalms.add(PalmTree(134f, z.toFloat() + 6f, 9.5f + rng.nextFloat() * 3f, rng.nextFloat() * 360f))
            }
            builtPalms.add(PalmTree(98f, z.toFloat() + 10f, 10f + rng.nextFloat() * 2.5f, rng.nextFloat() * 360f))
        }
        // Downtown boulevard palms
        for (z in -180..180 step 36) {
            if (zRoads.any { abs(it - z) < 14f }) continue
            builtPalms.add(PalmTree(11.5f, z.toFloat(), 10.5f, rng.nextFloat() * 360f))
            builtPalms.add(PalmTree(-11.5f, z.toFloat(), 10.5f, rng.nextFloat() * 360f))
        }

        // Streetlamps along Ocean Drive & Central Avenue
        for (z in -210..210 step 30) {
            if (zRoads.any { abs(it - z) < 12f }) continue
            builtLamps.add(StreetLamp(120.5f, z.toFloat(), facingLeft = true))
            builtLamps.add(StreetLamp(11.2f, z.toFloat(), facingLeft = true))
            builtLamps.add(StreetLamp(-11.2f, z.toFloat(), facingLeft = false))
        }

        buildings = builtBuildings
        palmTrees = builtPalms
        streetLamps = builtLamps
        yachts = listOf(
            YachtProp(195f, -85f, 15f, 0f),
            YachtProp(228f, 35f, -20f, 1.8f),
            YachtProp(205f, 130f, 8f, 3.1f)
        )
        landmarks = listOf(
            Landmark("pier", "Vice Beach Pier", "اسکله وایس بیچ", 180f, 0f),
            Landmark("plaza", "Neon Central Plaza", "میدان مرکزی نئون", -32f, -32f),
            Landmark("ocean_north", "North Ocean Drive", "شمال اوشن درایو", 110f, -155f),
            Landmark("marina", "Vice Marina Safe Zone", "مارینای امن وایس", 110f, 160f),
            Landmark("downtown", "Downtown Hyper-Tower", "برج مرکز شهر", 0f, -65f),
            Landmark("palm_west", "Palm West Boulevard", "بلوار غربی نخل", -130f, 65f)
        )
    }

    /**
     * Resolves circle vs building AABB collisions and world bounds cleanly so the vehicle/player slides along walls.
     * Returns true if a collision occurred and sets outX/outZ + hitStrength.
     */
    fun resolveCollision(
        x: Float,
        z: Float,
        radius: Float,
        outPos: FloatArray
    ): Boolean {
        var cx = max(WORLD_MIN + 12f, min(204f, x))
        var cz = max(WORLD_MIN + 12f, min(WORLD_MAX - 12f, z))
        var hit = (cx != x || cz != z)

        // Prevent driving straight into deep ocean except along the Pier (z in -7..7, x up to 204)
        val onPier = (abs(cz) < 6.5f && cx >= 122f)
        if (!onPier && cx > OCEAN_START_X - 2f) {
            cx = OCEAN_START_X - 2f
            hit = true
        }

        for (i in buildings.indices) {
            val b = buildings[i]
            val minX = b.x - b.halfW - radius
            val maxX = b.x + b.halfW + radius
            val minZ = b.z - b.halfD - radius
            val maxZ = b.z + b.halfD + radius

            if (cx > minX && cx < maxX && cz > minZ && cz < maxZ) {
                val dxLeft = abs(cx - minX)
                val dxRight = abs(maxX - cx)
                val dzTop = abs(cz - minZ)
                val dzBottom = abs(maxZ - cz)
                val minPen = min(min(dxLeft, dxRight), min(dzTop, dzBottom))
                when (minPen) {
                    dxLeft -> cx = minX
                    dxRight -> cx = maxX
                    dzTop -> cz = minZ
                    else -> cz = maxZ
                }
                hit = true
            }
        }

        outPos[0] = cx
        outPos[1] = cz
        return hit
    }

    fun getDistrictName(x: Float, z: Float): Pair<String, String> {
        return when {
            x > 123f -> "Vice Beach & Pier" to "ساحل و اسکله وایس"
            x > 85f -> "Ocean Drive" to "بلوار اوشن درایو"
            x in -65f..0f && z in -65f..0f -> "Neon Plaza" to "میدان نئون"
            z > 120f -> "Vice Marina" to "بندرگاه مارینا"
            x < -100f -> "West Palm District" to "منطقه نخل غربی"
            else -> "Downtown Vice" to "مرکز شهر وایس"
        }
    }
}

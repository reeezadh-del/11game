package com.example.game.engine

import com.example.game.model.ControlInput
import com.example.game.model.GameCatalog
import com.example.game.model.GameHudState
import com.example.game.model.MinimapBlip
import com.example.game.model.MinimapEntityType
import com.example.game.model.MissionSpec
import com.example.game.model.MissionType
import com.example.game.model.VehicleBodyStyle
import com.example.game.model.VehicleSpec
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class ActiveVehicle(
    var spec: VehicleSpec,
    var x: Float,
    var z: Float,
    var headingRad: Float,
    var speed: Float = 0f,
    var steerAngle: Float = 0f,
    var wheelSpin: Float = 0f,
    var bodyRoll: Float = 0f,
    var bodyPitch: Float = 0f,
    var health: Float = 1f,
    var isPlayerOwned: Boolean = false
)

class TrafficCar(
    val bodyStyle: VehicleBodyStyle,
    val primaryColor: FloatArray,
    val accentColor: FloatArray,
    var x: Float,
    var z: Float,
    var headingRad: Float,
    var speed: Float,
    var targetSpeed: Float,
    val isPolice: Boolean = false,
    var turnCooldown: Float = 0f
)

class Particle3D {
    var active = false
    var x = 0f; var y = 0f; var z = 0f
    var vx = 0f; var vy = 0f; var vz = 0f
    var r = 1f; var g = 1f; var b = 1f
    var life = 0f; var maxLife = 1f
    var size = 0.5f
}

class RainDrop {
    var x = 0f; var y = 0f; var z = 0f
    var speed = 38f
}

class Pedestrian(
    var x: Float,
    var z: Float,
    var headingRad: Float,
    var speed: Float,
    var stridePhase: Float,
    val shirtTint: Int
)

class GameSimulation {
    val input = ControlInput()

    // Player state
    var isOnFoot = false
    var footX = 110f
    var footZ = 40f
    var footHeadingRad = 0f
    var footStridePhase = 0f
    var footSpeed = 0f

    var playerVehicle: ActiveVehicle = ActiveVehicle(
        spec = GameCatalog.vehicles[0],
        x = 110f,
        z = 42f,
        headingRad = PI.toFloat(), // Facing North (-Z) along Ocean Drive
        isPlayerOwned = true
    )

    val parkedVehicles = mutableListOf<ActiveVehicle>()
    val trafficCars = mutableListOf<TrafficCar>()
    val policeCars = mutableListOf<TrafficCar>()
    val pedestrians = mutableListOf<Pedestrian>()

    // Fixed particle pool (zero GC!)
    val particles = Array(200) { Particle3D() }
    private var nextParticleIdx = 0

    // Rain streak pool
    val rainDrops = Array(140) {
        RainDrop().apply {
            x = (Random.nextFloat() - 0.5f) * 80f
            y = Random.nextFloat() * 32f
            z = (Random.nextFloat() - 0.5f) * 80f
            speed = 34f + Random.nextFloat() * 14f
        }
    }

    // Progression & Economy (session state)
    var cash = 2500
    val unlockedVehicleIds = mutableSetOf("inferno_v12", "vice_banshee")
    var selectedVehicleId = "inferno_v12"

    var nitroLevel = 1.0f
    var isNitroActive = false
    var isDrifting = false
    var wantedStars = 0
    var wantedCooldown = 0f

    // Missions
    var activeMission: MissionSpec? = null
    var missionTimer = 0f
    var missionProgress = 0
    var missionTarget = 0
    var missionWaypoints = mutableListOf<Pair<Float, Float>>()
    var currentBeaconX = 0f
    var currentBeaconZ = 0f
    var hasBeacon = false

    // Drift scoring
    var driftScore = 0
    var currentDriftChain = 0
    private var driftPointsAccumulator = 0f

    // Banner feedback
    var bannerEn: String? = null
    var bannerFa: String? = null
    private var bannerTimer = 0f

    // Visual juice
    var cameraShake = 0f
    var worldTimeSec = 0f
    var sirenPhase = 1f

    private val collisionScratch = FloatArray(2)
    private val rng = Random(2026)

    init {
        spawnInitialParkedCars()
        spawnTraffic()
        spawnPedestrians()
        showBanner(
            "Welcome to Vice Horizon — Cruise Ocean Drive or pick a Mission!",
            "به وایس هورایزن خوش آمدید — در بلوار ساحلی برانید یا ماموریت بگیرید!",
            4.5f
        )
    }

    private fun spawnInitialParkedCars() {
        parkedVehicles.clear()
        val spots = listOf(
            Triple(GameCatalog.vehicles[1], 116f, -15f),
            Triple(GameCatalog.vehicles[2], -25f, -32f),
            Triple(GameCatalog.vehicles[3], 5f, -125f),
            Triple(GameCatalog.vehicles[1], 116f, 145f),
            Triple(GameCatalog.vehicles[0], -125f, 55f)
        )
        for ((spec, sx, sz) in spots) {
            parkedVehicles.add(
                ActiveVehicle(
                    spec = spec,
                    x = sx,
                    z = sz,
                    headingRad = rng.nextFloat() * PI.toFloat() * 2f
                )
            )
        }
    }

    private fun spawnTraffic() {
        trafficCars.clear()
        val palette = listOf(
            floatArrayOf(0.92f, 0.92f, 0.95f),
            floatArrayOf(0.95f, 0.72f, 0.14f),
            floatArrayOf(0.18f, 0.68f, 0.94f),
            floatArrayOf(0.88f, 0.24f, 0.42f),
            floatArrayOf(0.28f, 0.82f, 0.56f),
            floatArrayOf(0.55f, 0.42f, 0.88f)
        )
        for (i in 0 until 14) {
            val onXRoad = i % 2 == 0
            val rx = CityWorld.xRoads[rng.nextInt(CityWorld.xRoads.size)]
            val rz = CityWorld.zRoads[rng.nextInt(CityWorld.zRoads.size)]
            val dir = if (rng.nextBoolean()) 1f else -1f
            val laneOffset = 3.2f * dir
            val x = if (onXRoad) rx + laneOffset else -180f + rng.nextFloat() * 270f
            val z = if (onXRoad) -190f + rng.nextFloat() * 380f else rz + laneOffset
            val heading = if (onXRoad) (if (dir > 0) 0f else PI.toFloat()) else (if (dir > 0) PI.toFloat() / 2f else -PI.toFloat() / 2f)
            val style = if (i % 3 == 0) VehicleBodyStyle.SUV else if (i % 2 == 0) VehicleBodyStyle.COUPE else VehicleBodyStyle.SUPERCAR
            trafficCars.add(
                TrafficCar(
                    bodyStyle = style,
                    primaryColor = palette[i % palette.size],
                    accentColor = floatArrayOf(0.15f, 0.15f, 0.2f),
                    x = x,
                    z = z,
                    headingRad = heading,
                    speed = 13f + rng.nextFloat() * 6f,
                    targetSpeed = 14f + rng.nextFloat() * 6f
                )
            )
        }
    }

    private fun spawnPedestrians() {
        pedestrians.clear()
        val sidewalkX = listOf(122.2f, 99.0f, 11.5f, -11.5f)
        for (i in 0 until 12) {
            val sx = sidewalkX[i % sidewalkX.size] + (rng.nextFloat() - 0.5f) * 1.2f
            val sz = -180f + i * 32f
            val dir = if (i % 2 == 0) 0f else PI.toFloat()
            pedestrians.add(
                Pedestrian(
                    x = sx,
                    z = sz,
                    headingRad = dir,
                    speed = 2.4f + rng.nextFloat() * 1.1f,
                    stridePhase = rng.nextFloat() * 6.28f,
                    shirtTint = i % 3
                )
            )
        }
    }

    private fun stepPedestrians(dt: Float) {
        for (p in pedestrians) {
            p.z += cos(p.headingRad) * p.speed * dt
            p.stridePhase += dt * 7.5f
            if (p.z > 210f) p.headingRad = PI.toFloat()
            if (p.z < -210f) p.headingRad = 0f
        }
    }

    fun showBanner(en: String, fa: String, duration: Float = 3.2f) {
        bannerEn = en
        bannerFa = fa
        bannerTimer = duration
    }

    fun selectOrDriveVehicle(spec: VehicleSpec): Boolean {
        if (!unlockedVehicleIds.contains(spec.id)) {
            if (cash >= spec.unlockCost) {
                cash -= spec.unlockCost
                unlockedVehicleIds.add(spec.id)
            } else {
                showBanner("Need $${spec.unlockCost} to unlock ${spec.nameEn}", "برای خرید ${spec.nameFa} به $${spec.unlockCost} نیاز دارید")
                return false
            }
        }
        selectedVehicleId = spec.id
        val curX = if (isOnFoot) footX else playerVehicle.x
        val curZ = if (isOnFoot) footZ else playerVehicle.z
        val curH = if (isOnFoot) footHeadingRad else playerVehicle.headingRad
        playerVehicle = ActiveVehicle(
            spec = spec,
            x = curX,
            z = curZ,
            headingRad = curH,
            health = 1f,
            isPlayerOwned = true
        )
        isOnFoot = false
        showBanner("${spec.nameEn} delivered!", "${spec.nameFa} آماده رانندگی است!")
        return true
    }

    fun repairPlayerVehicle() {
        if (cash >= 200 && playerVehicle.health < 0.99f) {
            cash -= 200
            playerVehicle.health = 1f
            showBanner("Supercar Repaired!", "خودرو تعمیر شد!")
        }
    }

    fun startMission(mission: MissionSpec) {
        activeMission = mission
        missionTimer = mission.timeLimitSec
        missionProgress = 0
        driftPointsAccumulator = 0f
        currentDriftChain = 0
        missionWaypoints.clear()

        when (mission.type) {
            MissionType.CHECKPOINT_RUN -> {
                missionWaypoints.addAll(
                    listOf(
                        110f to -30f,
                        110f to -130f,
                        0f to -130f,
                        -65f to -65f,
                        0f to 0f,
                        110f to 0f
                    )
                )
                missionTarget = missionWaypoints.size
                setCurrentBeacon(missionWaypoints[0].first, missionWaypoints[0].second)
                showBanner("Mission Started: Neon Express Run!", "ماموریت شروع شد: پیک سریع نئونی!")
            }
            MissionType.DRIFT_KING -> {
                missionTarget = 2500
                hasBeacon = false
                showBanner("Drift King: Score 2,500 drift points!", "سلطان دریفت: ۲۵۰۰ امتیاز دریفت بگیرید!")
            }
            MissionType.HEAT_ESCAPE -> {
                missionTarget = 1
                wantedStars = 3
                wantedCooldown = 20f
                setCurrentBeacon(110f, 160f) // Marina Safe Zone
                showBanner("3-Star Pursuit! Reach Vice Marina Safe Zone!", "تعقیب سه‌ستاره! خود را به منطقه امن مارینا برسانید!")
            }
            MissionType.TURBO_TOUR -> {
                missionWaypoints.addAll(
                    listOf(
                        175f to 0f,    // Beach Pier
                        -32f to -32f,  // Neon Plaza
                        0f to -65f,    // Downtown
                        110f to -155f, // North Ocean Drive
                        110f to 160f   // Marina
                    )
                )
                missionTarget = missionWaypoints.size
                setCurrentBeacon(missionWaypoints[0].first, missionWaypoints[0].second)
                showBanner("Turbo Tour: Hit all 5 Leonida landmarks!", "تور توربو: از ۵ نقطه نمادین شهر عبور کنید!")
            }
        }
    }

    fun abortMission() {
        activeMission = null
        hasBeacon = false
        missionProgress = 0
        missionTarget = 0
        showBanner("Mission Aborted", "ماموریت لغو شد", 2f)
    }

    private fun setCurrentBeacon(x: Float, z: Float) {
        currentBeaconX = x
        currentBeaconZ = z
        hasBeacon = true
    }

    fun step(rawDt: Float, weatherRain: Boolean) {
        val dt = min(rawDt, 0.05f).coerceAtLeast(0.001f)
        worldTimeSec += dt
        sirenPhase = sin(worldTimeSec * 14f)
        if (cameraShake > 0f) cameraShake = max(0f, cameraShake - dt * 2.5f)
        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) {
                bannerEn = null
                bannerFa = null
            }
        }

        // Handle Enter/Exit vehicle toggle
        if (input.toggleEnterExitRequested) {
            input.toggleEnterExitRequested = false
            handleEnterExitVehicle()
        }

        if (isOnFoot) {
            stepOnFoot(dt)
        } else {
            stepDriving(dt)
        }

        stepTraffic(dt)
        stepPolice(dt)
        stepPedestrians(dt)
        stepMissions(dt)
        stepParticles(dt)
        if (weatherRain) {
            stepRain(dt)
        }
    }

    private fun handleEnterExitVehicle() {
        if (!isOnFoot) {
            // Exit vehicle onto left side of car
            val sideAngle = playerVehicle.headingRad - (PI.toFloat() / 2f)
            val exitX = playerVehicle.x + sin(sideAngle) * 2.3f
            val exitZ = playerVehicle.z + cos(sideAngle) * 2.3f
            CityWorld.resolveCollision(exitX, exitZ, 0.6f, collisionScratch)
            footX = collisionScratch[0]
            footZ = collisionScratch[1]
            footHeadingRad = playerVehicle.headingRad
            isOnFoot = true
            isNitroActive = false
            isDrifting = false
            // Keep player's car parked right where they left it
            if (!parkedVehicles.contains(playerVehicle)) {
                parkedVehicles.add(playerVehicle)
            }
        } else {
            // Find closest parked vehicle within 4.8 units
            var best: ActiveVehicle? = null
            var bestDist = 4.8f
            for (v in parkedVehicles) {
                val d = hypot(v.x - footX, v.z - footZ)
                if (d < bestDist) {
                    bestDist = d
                    best = v
                }
            }
            if (best != null) {
                playerVehicle = best
                isOnFoot = false
                showBanner("Driving ${best.spec.nameEn}", "سوار ${best.spec.nameFa} شدید", 2f)
            }
        }
    }

    private fun stepOnFoot(dt: Float) {
        val sx = input.steerX
        val sy = if (abs(input.walkY) > 0.05f) input.walkY else (input.throttle - input.brakeDrift)
        val mag = hypot(sx, sy)
        if (mag > 0.1f) {
            val nx = sx / max(1f, mag)
            val ny = sy / max(1f, mag)
            val sprint = if (input.nitroPressed) 1.55f else 1.0f
            footSpeed = 10.5f * sprint * min(1f, mag)
            // Move relative to current heading or direct stick
            val targetAngle = atan2(nx, ny)
            footHeadingRad = lerpAngle(footHeadingRad, targetAngle, dt * 10f)
            val nextX = footX + sin(footHeadingRad) * footSpeed * dt
            val nextZ = footZ + cos(footHeadingRad) * footSpeed * dt
            CityWorld.resolveCollision(nextX, nextZ, 0.55f, collisionScratch)
            footX = collisionScratch[0]
            footZ = collisionScratch[1]
            footStridePhase += dt * (9f * sprint)
        } else {
            footSpeed = 0f
        }
    }

    private fun stepDriving(dt: Float) {
        val car = playerVehicle
        val spec = car.spec
        val accelInput = input.throttle
        val brakeInput = input.brakeDrift
        val steerInput = input.steerX

        // Nitro boost logic
        val wantsNitro = input.nitroPressed && nitroLevel > 0.04f && (accelInput > 0.05f || car.speed > 8f)
        isNitroActive = wantsNitro
        if (wantsNitro) {
            nitroLevel = max(0f, nitroLevel - dt * 0.28f)
        } else {
            nitroLevel = min(1f, nitroLevel + dt * 0.11f)
        }

        val maxSpd = spec.maxSpeed * (if (wantsNitro) 1.38f else 1.0f) * (0.65f + 0.35f * car.health)
        val accelForce = spec.acceleration * (if (wantsNitro) 1.75f else 1.0f)

        // Longitudinal acceleration / braking / reverse
        if (accelInput > 0.05f) {
            car.speed += accelForce * accelInput * dt
        }
        if (brakeInput > 0.05f) {
            if (car.speed > 4f) {
                car.speed -= accelForce * 1.45f * brakeInput * dt
            } else {
                car.speed -= accelForce * 0.65f * brakeInput * dt
            }
        }
        // Natural rolling drag
        car.speed *= (1f - 0.55f * dt)
        car.speed = car.speed.coerceIn(-18f, maxSpd)

        // Steering & Drifting
        val speedFactor = min(1f, abs(car.speed) / 14f)
        val reverseFlip = if (car.speed >= -0.5f) 1f else -1f
        val driftingNow = brakeInput > 0.25f && abs(car.speed) > 16f && abs(steerInput) > 0.18f
        isDrifting = driftingNow

        val turnRate = spec.handling * (if (driftingNow) 1.38f else 1.0f)
        // Left stick X < 0 turns left (increases heading in +X/+Z right-handed coords where forward = (sin h, cos h))
        car.headingRad -= steerInput * turnRate * speedFactor * reverseFlip * dt
        car.steerAngle = lerp(car.steerAngle, -steerInput * 0.42f, dt * 12f)
        car.wheelSpin += car.speed * dt * 2.2f

        // Suspension tilt & pitch
        val targetRoll = steerInput * speedFactor * (if (driftingNow) 0.11f else 0.06f)
        val targetPitch = (accelInput - brakeInput) * 0.045f
        car.bodyRoll = lerp(car.bodyRoll, targetRoll, dt * 9f)
        car.bodyPitch = lerp(car.bodyPitch, targetPitch, dt * 9f)

        val fwdX = sin(car.headingRad)
        val fwdZ = cos(car.headingRad)
        val nextX = car.x + fwdX * car.speed * dt
        val nextZ = car.z + fwdZ * car.speed * dt

        val hitWall = CityWorld.resolveCollision(nextX, nextZ, 1.55f, collisionScratch)
        car.x = collisionScratch[0]
        car.z = collisionScratch[1]
        if (hitWall && abs(car.speed) > 10f) {
            spawnSparks(car.x + fwdX * 1.6f, 0.7f, car.z + fwdZ * 1.6f, 6)
            car.health = max(0.25f, car.health - abs(car.speed) * 0.0022f)
            car.speed *= 0.45f
            cameraShake = max(cameraShake, 0.35f)
        }

        // Drift smoke + drift score
        if (driftingNow) {
            val rx = car.x - fwdX * 1.9f
            val rz = car.z - fwdZ * 1.9f
            if (rng.nextFloat() < 0.75f) {
                spawnParticle(
                    rx + (rng.nextFloat() - 0.5f) * 1.2f,
                    0.25f,
                    rz + (rng.nextFloat() - 0.5f) * 1.2f,
                    (rng.nextFloat() - 0.5f) * 2.5f,
                    1.2f + rng.nextFloat() * 1.2f,
                    (rng.nextFloat() - 0.5f) * 2.5f,
                    0.85f, 0.85f, 0.90f,
                    0.55f, 0.7f
                )
            }
            val pts = abs(car.speed) * abs(steerInput) * dt * 18f
            driftPointsAccumulator += pts
            currentDriftChain = driftPointsAccumulator.toInt()
        } else if (currentDriftChain > 0) {
            driftScore += currentDriftChain
            if (currentDriftChain >= 150) {
                cash += (currentDriftChain / 10).coerceAtLeast(15)
            }
            driftPointsAccumulator = 0f
            currentDriftChain = 0
        }

        // Nitro exhaust flame particles
        if (wantsNitro && rng.nextFloat() < 0.9f) {
            val ex = car.x - fwdX * 2.35f
            val ez = car.z - fwdZ * 2.35f
            val isCyan = rng.nextBoolean()
            spawnParticle(
                ex + (rng.nextFloat() - 0.5f) * 0.55f,
                0.48f,
                ez + (rng.nextFloat() - 0.5f) * 0.55f,
                -fwdX * 8f + (rng.nextFloat() - 0.5f) * 2f,
                0.4f,
                -fwdZ * 8f + (rng.nextFloat() - 0.5f) * 2f,
                if (isCyan) 0.0f else 1.0f,
                if (isCyan) 0.94f else 0.18f,
                if (isCyan) 1.0f else 0.65f,
                0.28f, 0.48f
            )
        }
    }

    private fun stepTraffic(dt: Float) {
        val px = if (isOnFoot) footX else playerVehicle.x
        val pz = if (isOnFoot) footZ else playerVehicle.z

        for (t in trafficCars) {
            if (t.turnCooldown > 0f) t.turnCooldown -= dt

            val fx = sin(t.headingRad)
            val fz = cos(t.headingRad)
            t.x += fx * t.speed * dt
            t.z += fz * t.speed * dt

            // Wrap around city bounds smoothly
            if (t.x > 116f) t.x = -195f
            if (t.x < -210f) t.x = 110f
            if (t.z > 220f) t.z = -220f
            if (t.z < -220f) t.z = 220f

            // Occasional intersection turn
            if (t.turnCooldown <= 0f) {
                val nearXRoad = CityWorld.xRoads.any { abs(t.x - it) < 2.5f }
                val nearZRoad = CityWorld.zRoads.any { abs(t.z - it) < 2.5f }
                if (nearXRoad && nearZRoad && rng.nextFloat() < 0.25f) {
                    t.headingRad += (if (rng.nextBoolean()) 1f else -1f) * (PI.toFloat() / 2f)
                    t.turnCooldown = 4.0f
                }
            }

            // Collision with player vehicle
            if (!isOnFoot) {
                val dx = playerVehicle.x - t.x
                val dz = playerVehicle.z - t.z
                val dist = hypot(dx, dz)
                if (dist < 3.4f && dist > 0.01f) {
                    val nx = dx / dist
                    val nz = dz / dist
                    val push = (3.4f - dist) * 0.55f
                    playerVehicle.x += nx * push
                    playerVehicle.z += nz * push
                    t.x -= nx * push
                    t.z -= nz * push

                    if (abs(playerVehicle.speed) > 15f) {
                        spawnSparks((playerVehicle.x + t.x) * 0.5f, 0.8f, (playerVehicle.z + t.z) * 0.5f, 8)
                        playerVehicle.speed *= 0.65f
                        cameraShake = max(cameraShake, 0.45f)
                        raiseWantedLevel(1)
                    }
                }
            }

            // Keep traffic outside buildings
            if (CityWorld.resolveCollision(t.x, t.z, 1.5f, collisionScratch)) {
                t.x = collisionScratch[0]
                t.z = collisionScratch[1]
                t.headingRad += PI.toFloat() * 0.5f
            }
        }

        // Dynamic wanted cooldown if player speeds cleanly
        if (wantedStars > 0) {
            val minPoliceDist = policeCars.minOfOrNull { hypot(it.x - px, it.z - pz) } ?: 999f
            if (minPoliceDist > 75f) {
                wantedCooldown -= dt
                if (wantedCooldown <= 0f) {
                    wantedStars = max(0, wantedStars - 1)
                    if (wantedStars == 0) {
                        cash += 400
                        showBanner("Heat Evaded! +$400", "از تعقیب فرار کردید! +$400")
                    } else {
                        wantedCooldown = 12f
                    }
                }
            } else {
                wantedCooldown = 14f
            }
        }
    }

    private fun raiseWantedLevel(add: Int) {
        val prev = wantedStars
        wantedStars = min(5, max(wantedStars, 1) + (if (wantedStars > 0 && rng.nextFloat() < 0.35f) add else 0))
        wantedCooldown = 15f
        if (prev == 0 && wantedStars > 0) {
            showBanner("WANTED! Police Interceptors dispatched!", "تحت تعقیب! خودروهای پلیس اعزام شدند!", 3.0f)
        }
    }

    private fun stepPolice(dt: Float) {
        val targetCars = if (wantedStars > 0) min(4, wantedStars + 1) else 1
        val px = if (isOnFoot) footX else playerVehicle.x
        val pz = if (isOnFoot) footZ else playerVehicle.z

        while (policeCars.size < targetCars) {
            val angle = rng.nextFloat() * PI.toFloat() * 2f
            val dist = 68f + rng.nextFloat() * 25f
            val sx = (px + sin(angle) * dist).coerceIn(-200f, 114f)
            val sz = (pz + cos(angle) * dist).coerceIn(-210f, 210f)
            policeCars.add(
                TrafficCar(
                    bodyStyle = VehicleBodyStyle.INTERCEPTOR,
                    primaryColor = floatArrayOf(0.10f, 0.12f, 0.20f),
                    accentColor = floatArrayOf(0.96f, 0.96f, 1.0f),
                    x = sx,
                    z = sz,
                    headingRad = 0f,
                    speed = 24f,
                    targetSpeed = 34f,
                    isPolice = true
                )
            )
        }
        while (policeCars.size > targetCars) {
            policeCars.removeAt(policeCars.lastIndex)
        }

        for (p in policeCars) {
            if (wantedStars > 0) {
                val dx = px - p.x
                val dz = pz - p.z
                val desiredAngle = atan2(dx, dz)
                p.headingRad = lerpAngle(p.headingRad, desiredAngle, dt * 2.6f)
                val chaseSpeed = 28f + wantedStars * 5.2f
                p.speed = lerp(p.speed, chaseSpeed, dt * 3f)
            } else {
                // Peaceful patrol along avenues
                p.speed = 15f
            }

            val nextX = p.x + sin(p.headingRad) * p.speed * dt
            val nextZ = p.z + cos(p.headingRad) * p.speed * dt
            if (CityWorld.resolveCollision(nextX, nextZ, 1.55f, collisionScratch)) {
                p.x = collisionScratch[0]
                p.z = collisionScratch[1]
                p.headingRad += 0.9f
            } else {
                p.x = nextX
                p.z = nextZ
            }

            // Police bump check
            if (!isOnFoot && wantedStars > 0) {
                val dx = playerVehicle.x - p.x
                val dz = playerVehicle.z - p.z
                val dist = hypot(dx, dz)
                if (dist < 3.4f && dist > 0.01f) {
                    val nx = dx / dist
                    val nz = dz / dist
                    playerVehicle.x += nx * 1.1f
                    playerVehicle.z += nz * 1.1f
                    p.x -= nx * 1.1f
                    p.z -= nz * 1.1f
                    spawnSparks((playerVehicle.x + p.x) * 0.5f, 0.8f, (playerVehicle.z + p.z) * 0.5f, 7)
                    cameraShake = max(cameraShake, 0.4f)
                }
            }
        }
    }

    private fun stepMissions(dt: Float) {
        val m = activeMission ?: return
        missionTimer -= dt
        if (missionTimer <= 0f) {
            showBanner("Time's up! Mission Failed.", "زمان تمام شد! ماموریت ناموفق بود.", 3.5f)
            activeMission = null
            hasBeacon = false
            return
        }

        val px = if (isOnFoot) footX else playerVehicle.x
        val pz = if (isOnFoot) footZ else playerVehicle.z

        when (m.type) {
            MissionType.CHECKPOINT_RUN, MissionType.TURBO_TOUR -> {
                if (hasBeacon && hypot(px - currentBeaconX, pz - currentBeaconZ) < 8.5f) {
                    missionProgress++
                    cash += 250
                    missionTimer += 4f
                    spawnSparks(currentBeaconX, 1.2f, currentBeaconZ, 14)
                    if (missionProgress >= missionTarget) {
                        completeMission(m)
                    } else {
                        val nextPt = missionWaypoints[missionProgress]
                        setCurrentBeacon(nextPt.first, nextPt.second)
                        showBanner("Checkpoint $missionProgress/$missionTarget! +4s", "ایستگاه $missionProgress از $missionTarget! +۴ ثانیه", 1.8f)
                    }
                }
            }
            MissionType.DRIFT_KING -> {
                val totalMissionDrift = missionProgress + currentDriftChain
                if (currentDriftChain == 0 && driftScore > 0) {
                    // driftScore already accumulated, track delta by adding directly while drifting
                }
                if (isDrifting) {
                    missionProgress = min(missionTarget, missionProgress + (abs(playerVehicle.speed) * dt * 16f).toInt())
                }
                if (missionProgress >= missionTarget) {
                    completeMission(m)
                } else if (totalMissionDrift >= missionTarget && !isDrifting) {
                    completeMission(m)
                }
            }
            MissionType.HEAT_ESCAPE -> {
                if (hasBeacon && hypot(px - currentBeaconX, pz - currentBeaconZ) < 10f) {
                    wantedStars = 0
                    completeMission(m)
                } else if (wantedStars == 0) {
                    completeMission(m)
                }
            }
        }
    }

    private fun completeMission(m: MissionSpec) {
        cash += m.rewardCash
        activeMission = null
        hasBeacon = false
        showBanner(
            "MISSION PASSED! +$${m.rewardCash}",
            "ماموریت با موفقیت انجام شد! +$${m.rewardCash}",
            4.5f
        )
    }

    private fun spawnSparks(x: Float, y: Float, z: Float, count: Int) {
        repeat(count) {
            spawnParticle(
                x, y, z,
                (rng.nextFloat() - 0.5f) * 14f,
                2.5f + rng.nextFloat() * 7f,
                (rng.nextFloat() - 0.5f) * 14f,
                1.0f, 0.78f, 0.15f,
                0.35f, 0.28f
            )
        }
    }

    private fun spawnParticle(
        x: Float, y: Float, z: Float,
        vx: Float, vy: Float, vz: Float,
        r: Float, g: Float, b: Float,
        life: Float, size: Float
    ) {
        val p = particles[nextParticleIdx]
        nextParticleIdx = (nextParticleIdx + 1) % particles.size
        p.active = true
        p.x = x; p.y = y; p.z = z
        p.vx = vx; p.vy = vy; p.vz = vz
        p.r = r; p.g = g; p.b = b
        p.life = life; p.maxLife = life
        p.size = size
    }

    private fun stepParticles(dt: Float) {
        for (p in particles) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) {
                p.active = false
                continue
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.z += p.vz * dt
        }
    }

    private fun stepRain(dt: Float) {
        val px = if (isOnFoot) footX else playerVehicle.x
        val pz = if (isOnFoot) footZ else playerVehicle.z
        for (d in rainDrops) {
            d.y -= d.speed * dt
            if (d.y < 0f) {
                d.x = px + (rng.nextFloat() - 0.5f) * 76f
                d.z = pz + (rng.nextFloat() - 0.5f) * 76f
                d.y = 26f + rng.nextFloat() * 10f
            }
        }
    }

    fun buildHudSnapshot(fps: Int): GameHudState {
        val px = if (isOnFoot) footX else playerVehicle.x
        val pz = if (isOnFoot) footZ else playerVehicle.z
        val heading = if (isOnFoot) footHeadingRad else playerVehicle.headingRad

        var nearbyCar: ActiveVehicle? = null
        if (isOnFoot) {
            var bestD = 5.2f
            for (v in parkedVehicles) {
                val d = hypot(v.x - footX, v.z - footZ)
                if (d < bestD) {
                    bestD = d
                    nearbyCar = v
                }
            }
        }

        val blips = ArrayList<MinimapBlip>(trafficCars.size + policeCars.size + parkedVehicles.size + 1)
        for (t in trafficCars) blips.add(MinimapBlip(t.x, t.z, MinimapEntityType.TRAFFIC))
        for (p in policeCars) blips.add(MinimapBlip(p.x, p.z, MinimapEntityType.POLICE))
        for (pk in parkedVehicles) {
            if (isOnFoot || pk !== playerVehicle) {
                blips.add(MinimapBlip(pk.x, pk.z, MinimapEntityType.PARKED_CAR))
            }
        }
        if (hasBeacon) {
            blips.add(MinimapBlip(currentBeaconX, currentBeaconZ, MinimapEntityType.MISSION_BEACON))
        }

        val (distEn, distFa) = CityWorld.getDistrictName(px, pz)
        val kmh = if (isOnFoot) (footSpeed * 3.2f).toInt() else abs(playerVehicle.speed * 3.8f).toInt()

        return GameHudState(
            speedKmh = kmh,
            nitroLevel = nitroLevel,
            isNitroActive = isNitroActive,
            isDrifting = isDrifting,
            healthPercent = playerVehicle.health,
            cash = cash,
            wantedStars = wantedStars,
            wantedCooldown = wantedCooldown,
            isOnFoot = isOnFoot,
            currentVehicleNameEn = playerVehicle.spec.nameEn,
            currentVehicleNameFa = playerVehicle.spec.nameFa,
            nearbyVehicleNameEn = nearbyCar?.spec?.nameEn,
            nearbyVehicleNameFa = nearbyCar?.spec?.nameFa,
            activeMission = activeMission,
            missionTimerSec = missionTimer,
            missionProgress = missionProgress,
            missionTarget = missionTarget,
            driftScore = driftScore,
            currentDriftChain = currentDriftChain,
            playerX = px,
            playerZ = pz,
            playerHeadingRad = heading,
            minimapBlips = blips,
            districtNameEn = distEn,
            districtNameFa = distFa,
            bannerMessageEn = bannerEn,
            bannerMessageFa = bannerFa,
            fps = fps
        )
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * min(1f, t)

    private fun lerpAngle(a: Float, b: Float, t: Float): Float {
        var diff = (b - a) % (PI.toFloat() * 2f)
        if (diff > PI) diff -= PI.toFloat() * 2f
        if (diff < -PI) diff += PI.toFloat() * 2f
        return a + diff * min(1f, t)
    }
}

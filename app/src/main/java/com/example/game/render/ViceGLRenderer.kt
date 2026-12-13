package com.example.game.render

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.engine.CityWorld
import com.example.game.engine.GameSimulation
import com.example.game.model.CameraMode
import com.example.game.model.GameCatalog
import com.example.game.model.GameHudState
import com.example.game.model.GraphicsQuality
import com.example.game.model.TimeOfDayMode
import com.example.game.model.VehicleBodyStyle
import com.example.game.model.WeatherMode
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class ViceGLRenderer(
    private val simulation: GameSimulation,
    private val onHudUpdate: (GameHudState) -> Unit
) : GLSurfaceView.Renderer {

    @Volatile var graphicsQuality: GraphicsQuality = GraphicsQuality.ULTRA
    @Volatile var timeOfDayMode: TimeOfDayMode = TimeOfDayMode.SUNSET
    @Volatile var weatherMode: WeatherMode = WeatherMode.CLEAR
    @Volatile var cameraMode: CameraMode = CameraMode.CHASE_3D
    @Volatile var isPaused: Boolean = false

    private lateinit var worldProg: ShaderProgram
    private lateinit var oceanProg: ShaderProgram
    private lateinit var skyProg: ShaderProgram
    private lateinit var fxProg: ShaderProgram

    private lateinit var cityGroundMesh: MeshBuffer
    private lateinit var cityBuildingsMesh: MeshBuffer
    private lateinit var oceanMesh: MeshBuffer
    private lateinit var skyMesh: MeshBuffer
    private lateinit var wheelMesh: MeshBuffer
    private lateinit var beaconMesh: MeshBuffer
    private lateinit var quadMesh: MeshBuffer
    private lateinit var particleCube: MeshBuffer
    private lateinit var yachtMesh: MeshBuffer

    // Character body parts
    private lateinit var charTorso: MeshBuffer
    private lateinit var pedTorsoCyan: MeshBuffer
    private lateinit var pedTorsoGold: MeshBuffer
    private lateinit var charHead: MeshBuffer
    private lateinit var charLimb: MeshBuffer

    private val chassisMeshes = mutableMapOf<String, MeshBuffer>()
    private val styleMeshes = mutableMapOf<VehicleBodyStyle, MeshBuffer>()

    // Reusable matrices
    private val projMat = FloatArray(16)
    private val viewMat = FloatArray(16)
    private val modelMat = FloatArray(16)
    private val vpMat = FloatArray(16)
    private val mvpMat = FloatArray(16)
    private val wheelMat = FloatArray(16)

    private var camX = 110f
    private var camY = 6.5f
    private var camZ = 56f
    private var camHeading = PI.toFloat()
    private var currentFov = 62f

    private var aspectRatio = 1.6f
    private var lastFrameNs = System.nanoTime()
    private var hudEmitAccum = 0f
    private var fpsCounter = 0
    private var fpsTimer = 0f
    private var currentFps = 60

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)

        worldProg = ShaderProgram(ShaderLibrary.WORLD_VS, ShaderLibrary.WORLD_FS)
        oceanProg = ShaderProgram(ShaderLibrary.OCEAN_VS, ShaderLibrary.OCEAN_FS)
        skyProg = ShaderProgram(ShaderLibrary.SKY_VS, ShaderLibrary.SKY_FS)
        fxProg = ShaderProgram(ShaderLibrary.FX_VS, ShaderLibrary.FX_FS)

        cityGroundMesh = MeshBuilder.buildCityGround()
        cityBuildingsMesh = MeshBuilder.buildCityBuildingsAndProps()
        oceanMesh = MeshBuilder.buildOceanMesh()
        skyMesh = MeshBuilder.buildSkyDome()
        wheelMesh = MeshBuilder.buildWheelMesh()
        beaconMesh = MeshBuilder.buildBeaconCylinder()
        quadMesh = MeshBuilder.buildGroundQuad()
        particleCube = MeshBuilder.buildUnitCube(1f, 1f, 1f, 4f)
        yachtMesh = MeshBuilder.buildYachtMesh()

        charTorso = MeshBuilder.buildUnitCube(0.86f, 0.22f, 0.42f, 5f)
        pedTorsoCyan = MeshBuilder.buildUnitCube(0.22f, 0.62f, 0.78f, 2f)
        pedTorsoGold = MeshBuilder.buildUnitCube(0.82f, 0.68f, 0.34f, 2f)
        charHead = MeshBuilder.buildUnitCube(0.84f, 0.68f, 0.56f, 2f)
        charLimb = MeshBuilder.buildUnitCube(0.15f, 0.17f, 0.23f, 2f)

        for (v in GameCatalog.vehicles) {
            chassisMeshes[v.id] = MeshBuilder.buildVehicleChassis(v.bodyStyle, v.primaryColor, v.accentColor)
        }
        styleMeshes[VehicleBodyStyle.SUPERCAR] = MeshBuilder.buildVehicleChassis(
            VehicleBodyStyle.SUPERCAR,
            floatArrayOf(0.74f, 0.16f, 0.26f),
            floatArrayOf(0.14f, 0.15f, 0.18f)
        )
        styleMeshes[VehicleBodyStyle.COUPE] = MeshBuilder.buildVehicleChassis(
            VehicleBodyStyle.COUPE,
            floatArrayOf(0.18f, 0.48f, 0.68f),
            floatArrayOf(0.14f, 0.15f, 0.18f)
        )
        styleMeshes[VehicleBodyStyle.SUV] = MeshBuilder.buildVehicleChassis(
            VehicleBodyStyle.SUV,
            floatArrayOf(0.78f, 0.64f, 0.32f),
            floatArrayOf(0.14f, 0.15f, 0.18f)
        )
        styleMeshes[VehicleBodyStyle.INTERCEPTOR] = MeshBuilder.buildVehicleChassis(
            VehicleBodyStyle.INTERCEPTOR,
            floatArrayOf(0.10f, 0.12f, 0.18f),
            floatArrayOf(0.92f, 0.93f, 0.96f)
        )

        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        aspectRatio = width.toFloat() / height.coerceAtLeast(1).toFloat()
    }

    override fun onDrawFrame(gl: GL10?) {
        val nowNs = System.nanoTime()
        val dt = ((nowNs - lastFrameNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastFrameNs = nowNs

        fpsCounter++
        fpsTimer += dt
        if (fpsTimer >= 0.5f) {
            currentFps = (fpsCounter / fpsTimer).toInt().coerceIn(1, 120)
            fpsCounter = 0
            fpsTimer = 0f
        }

        if (!isPaused) {
            simulation.step(dt, weatherMode == WeatherMode.TROPICAL_RAIN)
        }

        hudEmitAccum += dt
        if (hudEmitAccum >= 0.035f) {
            hudEmitAccum = 0f
            onHudUpdate(simulation.buildHudSnapshot(currentFps))
        }

        renderScene(dt)
    }

    private fun renderScene(dt: Float) {
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        // Realistic coastal daylight / golden-hour sunset / midnight color temperatures
        val phase = when (timeOfDayMode) {
            TimeOfDayMode.SUNSET -> 0.55f
            TimeOfDayMode.NEON_NIGHT -> 0.92f
            TimeOfDayMode.TROPICAL_DAY -> 0.12f
            TimeOfDayMode.DYNAMIC_CYCLE -> (0.5f + 0.5f * sin(simulation.worldTimeSec * 0.06f))
        }
        val nightFactor = phase
        val sunDir = when {
            phase < 0.3f -> floatArrayOf(0.45f, 0.85f, -0.35f)
            phase < 0.72f -> floatArrayOf(0.84f, 0.22f, -0.48f)
            else -> floatArrayOf(-0.35f, 0.55f, -0.75f)
        }
        val sunColor = when {
            phase < 0.3f -> floatArrayOf(1.0f, 0.95f, 0.86f)
            phase < 0.72f -> floatArrayOf(1.0f, 0.62f, 0.36f)
            else -> floatArrayOf(0.32f, 0.42f, 0.72f)
        }
        val skyTop = when {
            phase < 0.3f -> floatArrayOf(0.12f, 0.44f, 0.82f)
            phase < 0.72f -> floatArrayOf(0.16f, 0.14f, 0.34f)
            else -> floatArrayOf(0.02f, 0.025f, 0.07f)
        }
        val skyHorizon = when {
            phase < 0.3f -> floatArrayOf(0.58f, 0.78f, 0.90f)
            phase < 0.72f -> floatArrayOf(0.92f, 0.46f, 0.44f)
            else -> floatArrayOf(0.08f, 0.08f, 0.18f)
        }

        // Update 3D Camera
        val targetX = if (simulation.isOnFoot) simulation.footX else simulation.playerVehicle.x
        val targetZ = if (simulation.isOnFoot) simulation.footZ else simulation.playerVehicle.z
        val targetHeading = if (simulation.isOnFoot) simulation.footHeadingRad else simulation.playerVehicle.headingRad

        camHeading = lerpAngle(camHeading, targetHeading, dt * 6.5f)
        val speedNorm = (kotlin.math.abs(simulation.playerVehicle.speed) / 65f).coerceIn(0f, 1.3f)
        val desiredFov = when (cameraMode) {
            CameraMode.CHASE_3D -> 58f + speedNorm * 14f + (if (simulation.isNitroActive) 6f else 0f)
            CameraMode.ACTION_HIGH -> 54f + speedNorm * 8f
            CameraMode.HOOD_CAM -> 70f + speedNorm * 12f
        }
        currentFov += (desiredFov - currentFov) * min(1f, dt * 8f)
        Matrix.perspectiveM(projMat, 0, currentFov, aspectRatio, 0.5f, 650f)

        val fwdX = sin(camHeading)
        val fwdZ = cos(camHeading)
        val shakeX = if (simulation.cameraShake > 0f) (sin(simulation.worldTimeSec * 55f) * simulation.cameraShake * 0.40f) else 0f
        val shakeY = if (simulation.cameraShake > 0f) (cos(simulation.worldTimeSec * 47f) * simulation.cameraShake * 0.30f) else 0f

        when (cameraMode) {
            CameraMode.CHASE_3D -> {
                val dist = if (simulation.isOnFoot) 7.0f else (9.8f + speedNorm * 2.0f)
                val height = if (simulation.isOnFoot) 3.2f else 4.1f
                val desiredCamX = targetX - fwdX * dist
                val desiredCamZ = targetZ - fwdZ * dist
                camX += (desiredCamX - camX) * min(1f, dt * 11f)
                camZ += (desiredCamZ - camZ) * min(1f, dt * 11f)
                camY += (height - camY) * min(1f, dt * 8f)
                Matrix.setLookAtM(
                    viewMat, 0,
                    camX + shakeX, camY + shakeY, camZ,
                    targetX + fwdX * 8f, 1.25f, targetZ + fwdZ * 8f,
                    0f, 1f, 0f
                )
            }
            CameraMode.ACTION_HIGH -> {
                val dist = 16.0f
                val height = 14.0f
                camX += ((targetX - fwdX * dist) - camX) * min(1f, dt * 9f)
                camZ += ((targetZ - fwdZ * dist) - camZ) * min(1f, dt * 9f)
                camY += (height - camY) * min(1f, dt * 8f)
                Matrix.setLookAtM(
                    viewMat, 0,
                    camX + shakeX, camY + shakeY, camZ,
                    targetX + fwdX * 4f, 0.8f, targetZ + fwdZ * 4f,
                    0f, 1f, 0f
                )
            }
            CameraMode.HOOD_CAM -> {
                camX = targetX + fwdX * 0.85f
                camZ = targetZ + fwdZ * 0.85f
                camY = if (simulation.isOnFoot) 1.75f else 1.55f
                Matrix.setLookAtM(
                    viewMat, 0,
                    camX + shakeX * 0.4f, camY + shakeY * 0.4f, camZ,
                    targetX + fwdX * 26f, 1.3f, targetZ + fwdZ * 26f,
                    0f, 1f, 0f
                )
            }
        }
        Matrix.multiplyMM(vpMat, 0, projMat, 0, viewMat, 0)

        val rainFactor = if (weatherMode == WeatherMode.TROPICAL_RAIN) 1.0f else 0.0f
        val ultraFactor = when (graphicsQuality) {
            GraphicsQuality.ULTRA -> 1.0f
            GraphicsQuality.HIGH -> 0.6f
            GraphicsQuality.BALANCED -> 0.0f
        }

        // 1. Sky Dome
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        skyProg.use()
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, camX, 0f, camZ)
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES30.glUniformMatrix4fv(skyProg.uniform("uMvp"), 1, false, mvpMat, 0)
        GLES30.glUniform3fv(skyProg.uniform("uSkyTop"), 1, skyTop, 0)
        GLES30.glUniform3fv(skyProg.uniform("uSkyHorizon"), 1, skyHorizon, 0)
        GLES30.glUniform3fv(skyProg.uniform("uSunDir"), 1, sunDir, 0)
        GLES30.glUniform3fv(skyProg.uniform("uSunColor"), 1, sunColor, 0)
        GLES30.glUniform1f(skyProg.uniform("uNightFactor"), nightFactor)
        GLES30.glUniform1f(skyProg.uniform("uTime"), simulation.worldTimeSec)
        skyMesh.draw()
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)

        // 2. Animated Ocean
        oceanProg.use()
        GLES30.glUniformMatrix4fv(oceanProg.uniform("uMvp"), 1, false, vpMat, 0)
        GLES30.glUniform3f(oceanProg.uniform("uCameraPos"), camX, camY, camZ)
        GLES30.glUniform3fv(oceanProg.uniform("uSunDir"), 1, sunDir, 0)
        GLES30.glUniform3fv(oceanProg.uniform("uSunColor"), 1, sunColor, 0)
        GLES30.glUniform3fv(oceanProg.uniform("uSkyTop"), 1, skyTop, 0)
        GLES30.glUniform3fv(oceanProg.uniform("uSkyHorizon"), 1, skyHorizon, 0)
        GLES30.glUniform1f(oceanProg.uniform("uTime"), simulation.worldTimeSec)
        GLES30.glUniform1f(oceanProg.uniform("uNightFactor"), nightFactor)
        oceanMesh.draw()

        // 3. Lit City, Buildings, Palm Trees, Vehicles, Pedestrians
        worldProg.use()
        GLES30.glUniform3f(worldProg.uniform("uCameraPos"), camX, camY, camZ)
        GLES30.glUniform3fv(worldProg.uniform("uSunDir"), 1, sunDir, 0)
        GLES30.glUniform3fv(worldProg.uniform("uSunColor"), 1, sunColor, 0)
        GLES30.glUniform3fv(worldProg.uniform("uSkyTop"), 1, skyTop, 0)
        GLES30.glUniform3fv(worldProg.uniform("uSkyHorizon"), 1, skyHorizon, 0)
        GLES30.glUniform1f(worldProg.uniform("uTime"), simulation.worldTimeSec)
        GLES30.glUniform1f(worldProg.uniform("uNightFactor"), nightFactor)
        GLES30.glUniform1f(worldProg.uniform("uRainFactor"), rainFactor)
        GLES30.glUniform1f(worldProg.uniform("uUltraQuality"), ultraFactor)

        val pv = simulation.playerVehicle
        val pFwdX = sin(pv.headingRad)
        val pFwdZ = cos(pv.headingRad)
        GLES30.glUniform3f(worldProg.uniform("uHeadlightPos"), pv.x + pFwdX * 2.1f, 0.85f, pv.z + pFwdZ * 2.1f)
        GLES30.glUniform3f(worldProg.uniform("uHeadlightDir"), pFwdX, -0.14f, pFwdZ)
        GLES30.glUniform1f(worldProg.uniform("uHeadlightOn"), if (!simulation.isOnFoot && graphicsQuality != GraphicsQuality.BALANCED) 1f else 0f)

        val nearestPolice = simulation.policeCars.firstOrNull()
        if (nearestPolice != null && simulation.wantedStars > 0) {
            GLES30.glUniform3f(worldProg.uniform("uSirenPos"), nearestPolice.x, 1.8f, nearestPolice.z)
            GLES30.glUniform1f(worldProg.uniform("uSirenPhase"), simulation.sirenPhase)
            GLES30.glUniform1f(worldProg.uniform("uSirenOn"), 1f)
        } else {
            GLES30.glUniform1f(worldProg.uniform("uSirenOn"), 0f)
        }

        Matrix.setIdentityM(modelMat, 0)
        drawWorldMesh(cityGroundMesh, modelMat)
        drawWorldMesh(cityBuildingsMesh, modelMat)

        for (y in CityWorld.yachts) {
            Matrix.setIdentityM(modelMat, 0)
            val bob = sin(simulation.worldTimeSec * 1.4f + y.bobOffset) * 0.25f
            Matrix.translateM(modelMat, 0, y.x, bob, y.z)
            Matrix.rotateM(modelMat, 0, y.headingDeg, 0f, 1f, 0f)
            drawWorldMesh(yachtMesh, modelMat)
        }

        if (!(cameraMode == CameraMode.HOOD_CAM && !simulation.isOnFoot)) {
            drawActiveVehicle(pv)
        }
        for (pk in simulation.parkedVehicles) {
            if (pk !== pv || simulation.isOnFoot) {
                drawActiveVehicle(pk)
            }
        }
        for (t in simulation.trafficCars) {
            drawTrafficCar(t.bodyStyle, t.x, t.z, t.headingRad)
        }
        for (p in simulation.policeCars) {
            drawTrafficCar(VehicleBodyStyle.INTERCEPTOR, p.x, p.z, p.headingRad)
        }
        for (ped in simulation.pedestrians) {
            drawCharacter(ped.x, ped.z, ped.headingRad, ped.stridePhase, true, ped.shirtTint, yOffset = 0.18f)
        }
        if (simulation.isOnFoot && cameraMode != CameraMode.HOOD_CAM) {
            drawCharacter(
                simulation.footX,
                simulation.footZ,
                simulation.footHeadingRad,
                simulation.footStridePhase,
                simulation.footSpeed > 0.5f,
                0,
                yOffset = 0f
            )
        }

        // 4. Real-time Ground Contact Shadows + Underglow + Beacons + Particles + Rain
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glDepthMask(false)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        fxProg.use()

        // Ground Contact Shadows (Standard Alpha Blend)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glUniform1f(fxProg.uniform("uRadialFade"), 1f)
        if (!(cameraMode == CameraMode.HOOD_CAM && !simulation.isOnFoot)) {
            drawShadowQuad(pv.x, 0.03f, pv.z, pv.headingRad, 1.55f, 2.9f, 0.62f)
        }
        for (pk in simulation.parkedVehicles) {
            if (pk !== pv || simulation.isOnFoot) {
                drawShadowQuad(pk.x, 0.03f, pk.z, pk.headingRad, 1.50f, 2.8f, 0.55f)
            }
        }
        for (t in simulation.trafficCars) {
            drawShadowQuad(t.x, 0.03f, t.z, t.headingRad, 1.50f, 2.8f, 0.55f)
        }
        for (p in simulation.policeCars) {
            drawShadowQuad(p.x, 0.03f, p.z, p.headingRad, 1.50f, 2.8f, 0.58f)
        }
        for (ped in simulation.pedestrians) {
            drawShadowQuad(ped.x, 0.21f, ped.z, ped.headingRad, 0.55f, 0.55f, 0.45f)
        }
        if (simulation.isOnFoot && cameraMode != CameraMode.HOOD_CAM) {
            drawShadowQuad(simulation.footX, 0.03f, simulation.footZ, simulation.footHeadingRad, 0.58f, 0.58f, 0.48f)
        }

        // Additive FX (Subtle Underglow + Mission Beacon)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE)
        if (!simulation.isOnFoot && graphicsQuality != GraphicsQuality.BALANCED && cameraMode != CameraMode.HOOD_CAM) {
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, pv.x, 0.04f, pv.z)
            Matrix.rotateM(modelMat, 0, Math.toDegrees(pv.headingRad.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.scaleM(modelMat, 0, 1.55f, 1f, 2.85f)
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES30.glUniformMatrix4fv(fxProg.uniform("uMvp"), 1, false, mvpMat, 0)
            val ug = pv.spec.underglowColor
            GLES30.glUniform4f(fxProg.uniform("uColorTint"), ug[0], ug[1], ug[2], 0.24f + 0.08f * sin(simulation.worldTimeSec * 4f))
            quadMesh.draw()
        }

        GLES30.glUniform1f(fxProg.uniform("uRadialFade"), 0f)
        if (simulation.hasBeacon) {
            val pulse = 1.0f + 0.14f * sin(simulation.worldTimeSec * 5f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, simulation.currentBeaconX, 0.05f, simulation.currentBeaconZ)
            Matrix.scaleM(modelMat, 0, 4.2f * pulse, 28f, 4.2f * pulse)
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES30.glUniformMatrix4fv(fxProg.uniform("uMvp"), 1, false, mvpMat, 0)
            GLES30.glUniform4f(fxProg.uniform("uColorTint"), 0.0f, 0.94f, 1.0f, 0.30f)
            beaconMesh.draw()
        }

        // Particles & Rain
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        for (p in simulation.particles) {
            if (!p.active) continue
            val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
            val s = p.size * (0.6f + (1f - alpha) * 0.9f)
            Matrix.setIdentityM(modelMat, 0)
            Matrix.translateM(modelMat, 0, p.x, p.y, p.z)
            Matrix.scaleM(modelMat, 0, s, s, s)
            Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
            GLES30.glUniformMatrix4fv(fxProg.uniform("uMvp"), 1, false, mvpMat, 0)
            GLES30.glUniform4f(fxProg.uniform("uColorTint"), p.r, p.g, p.b, alpha * 0.72f)
            particleCube.draw()
        }

        if (weatherMode == WeatherMode.TROPICAL_RAIN && graphicsQuality != GraphicsQuality.BALANCED) {
            for (d in simulation.rainDrops) {
                Matrix.setIdentityM(modelMat, 0)
                Matrix.translateM(modelMat, 0, d.x, d.y, d.z)
                Matrix.scaleM(modelMat, 0, 0.04f, 1.8f, 0.04f)
                Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
                GLES30.glUniformMatrix4fv(fxProg.uniform("uMvp"), 1, false, mvpMat, 0)
                GLES30.glUniform4f(fxProg.uniform("uColorTint"), 0.65f, 0.85f, 0.96f, 0.32f)
                particleCube.draw()
            }
        }

        GLES30.glDepthMask(true)
        GLES30.glDisable(GLES30.GL_BLEND)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
    }

    private fun drawShadowQuad(x: Float, y: Float, z: Float, headingRad: Float, sx: Float, sz: Float, alpha: Float) {
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, x, y, z)
        Matrix.rotateM(modelMat, 0, Math.toDegrees(headingRad.toDouble()).toFloat(), 0f, 1f, 0f)
        Matrix.scaleM(modelMat, 0, sx, 1f, sz)
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, modelMat, 0)
        GLES30.glUniformMatrix4fv(fxProg.uniform("uMvp"), 1, false, mvpMat, 0)
        GLES30.glUniform4f(fxProg.uniform("uColorTint"), 0.0f, 0.0f, 0.0f, alpha)
        quadMesh.draw()
    }

    private fun drawWorldMesh(mesh: MeshBuffer, model: FloatArray) {
        Matrix.multiplyMM(mvpMat, 0, vpMat, 0, model, 0)
        GLES30.glUniformMatrix4fv(worldProg.uniform("uModel"), 1, false, model, 0)
        GLES30.glUniformMatrix4fv(worldProg.uniform("uMvp"), 1, false, mvpMat, 0)
        mesh.draw()
    }

    private fun drawActiveVehicle(v: com.example.game.engine.ActiveVehicle) {
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, v.x, 0f, v.z)
        Matrix.rotateM(modelMat, 0, Math.toDegrees(v.headingRad.toDouble()).toFloat(), 0f, 1f, 0f)
        val bodyMat = modelMat.copyOf()
        Matrix.rotateM(bodyMat, 0, Math.toDegrees(v.bodyRoll.toDouble()).toFloat(), 0f, 0f, 1f)
        Matrix.rotateM(bodyMat, 0, Math.toDegrees(v.bodyPitch.toDouble()).toFloat(), 1f, 0f, 0f)

        val mesh = chassisMeshes[v.spec.id] ?: styleMeshes[v.spec.bodyStyle] ?: return
        drawWorldMesh(mesh, bodyMat)

        val wheelPositions = arrayOf(
            floatArrayOf(-1.00f, 0.38f, 1.46f, 1f),
            floatArrayOf(1.00f, 0.38f, 1.46f, 1f),
            floatArrayOf(-1.00f, 0.38f, -1.46f, 0f),
            floatArrayOf(1.00f, 0.38f, -1.46f, 0f)
        )
        val spinDeg = Math.toDegrees(v.wheelSpin.toDouble()).toFloat()
        val steerDeg = Math.toDegrees(v.steerAngle.toDouble()).toFloat()
        for (wp in wheelPositions) {
            System.arraycopy(modelMat, 0, wheelMat, 0, 16)
            Matrix.translateM(wheelMat, 0, wp[0], wp[1], wp[2])
            if (wp[3] > 0.5f) {
                Matrix.rotateM(wheelMat, 0, steerDeg, 0f, 1f, 0f)
            }
            Matrix.rotateM(wheelMat, 0, spinDeg, 1f, 0f, 0f)
            drawWorldMesh(wheelMesh, wheelMat)
        }
    }

    private fun drawTrafficCar(style: VehicleBodyStyle, x: Float, z: Float, headingRad: Float) {
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, x, 0f, z)
        Matrix.rotateM(modelMat, 0, Math.toDegrees(headingRad.toDouble()).toFloat(), 0f, 1f, 0f)
        val mesh = styleMeshes[style] ?: return
        drawWorldMesh(mesh, modelMat)

        val wheelPositions = arrayOf(
            floatArrayOf(-0.98f, 0.38f, 1.45f),
            floatArrayOf(0.98f, 0.38f, 1.45f),
            floatArrayOf(-0.98f, 0.38f, -1.45f),
            floatArrayOf(0.98f, 0.38f, -1.45f)
        )
        for (wp in wheelPositions) {
            System.arraycopy(modelMat, 0, wheelMat, 0, 16)
            Matrix.translateM(wheelMat, 0, wp[0], wp[1], wp[2])
            drawWorldMesh(wheelMesh, wheelMat)
        }
    }

    private fun drawCharacter(
        x: Float,
        z: Float,
        headingRad: Float,
        stridePhase: Float,
        moving: Boolean,
        shirtTint: Int,
        yOffset: Float
    ) {
        val swing = if (moving) sin(stridePhase) * 26f else 0f
        Matrix.setIdentityM(modelMat, 0)
        Matrix.translateM(modelMat, 0, x, yOffset, z)
        Matrix.rotateM(modelMat, 0, Math.toDegrees(headingRad.toDouble()).toFloat(), 0f, 1f, 0f)

        val torsoMesh = when (shirtTint) {
            1 -> pedTorsoCyan
            2 -> pedTorsoGold
            else -> charTorso
        }

        val partMat = modelMat.copyOf()
        Matrix.translateM(partMat, 0, 0f, 1.15f, 0f)
        Matrix.scaleM(partMat, 0, 0.54f, 0.66f, 0.28f)
        drawWorldMesh(torsoMesh, partMat)

        System.arraycopy(modelMat, 0, partMat, 0, 16)
        Matrix.translateM(partMat, 0, 0f, 1.66f, 0f)
        Matrix.scaleM(partMat, 0, 0.32f, 0.32f, 0.32f)
        drawWorldMesh(charHead, partMat)

        System.arraycopy(modelMat, 0, partMat, 0, 16)
        Matrix.translateM(partMat, 0, -0.15f, 0.42f, 0f)
        Matrix.rotateM(partMat, 0, swing, 1f, 0f, 0f)
        Matrix.scaleM(partMat, 0, 0.21f, 0.78f, 0.23f)
        drawWorldMesh(charLimb, partMat)

        System.arraycopy(modelMat, 0, partMat, 0, 16)
        Matrix.translateM(partMat, 0, 0.15f, 0.42f, 0f)
        Matrix.rotateM(partMat, 0, -swing, 1f, 0f, 0f)
        Matrix.scaleM(partMat, 0, 0.21f, 0.78f, 0.23f)
        drawWorldMesh(charLimb, partMat)

        System.arraycopy(modelMat, 0, partMat, 0, 16)
        Matrix.translateM(partMat, 0, -0.36f, 1.12f, 0f)
        Matrix.rotateM(partMat, 0, -swing * 0.8f, 1f, 0f, 0f)
        Matrix.scaleM(partMat, 0, 0.16f, 0.62f, 0.17f)
        drawWorldMesh(torsoMesh, partMat)

        System.arraycopy(modelMat, 0, partMat, 0, 16)
        Matrix.translateM(partMat, 0, 0.36f, 1.12f, 0f)
        Matrix.rotateM(partMat, 0, swing * 0.8f, 1f, 0f, 0f)
        Matrix.scaleM(partMat, 0, 0.16f, 0.62f, 0.17f)
        drawWorldMesh(torsoMesh, partMat)
    }

    private fun lerpAngle(a: Float, b: Float, t: Float): Float {
        var diff = (b - a) % (PI.toFloat() * 2f)
        if (diff > PI) diff -= PI.toFloat() * 2f
        if (diff < -PI) diff += PI.toFloat() * 2f
        return a + diff * min(1f, t)
    }
}

package com.example

import com.example.game.engine.CityWorld
import com.example.game.engine.GameSimulation
import com.example.game.model.GameCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameSimulationTest {

    @Test
    fun `vehicle accelerates with gas and activates nitro`() {
        val sim = GameSimulation()
        sim.input.throttle = 1f
        sim.input.nitroPressed = true

        repeat(40) {
            sim.step(0.03f, weatherRain = false)
        }

        assertTrue("Expected player vehicle to accelerate", sim.playerVehicle.speed > 20f)
        assertTrue("Expected nitro to drain while active", sim.nitroLevel < 1.0f)
    }

    @Test
    fun `exit and re-enter vehicle works on foot`() {
        val sim = GameSimulation()
        assertFalse(sim.isOnFoot)

        sim.input.toggleEnterExitRequested = true
        sim.step(0.016f, weatherRain = false)
        assertTrue("Player should be on foot after exiting", sim.isOnFoot)

        sim.input.toggleEnterExitRequested = true
        sim.step(0.016f, weatherRain = false)
        assertFalse("Player should re-enter nearby parked car", sim.isOnFoot)
    }

    @Test
    fun `mission starts and tracks beacon`() {
        val sim = GameSimulation()
        val mission = GameCatalog.missions.first()
        sim.startMission(mission)

        assertEquals(mission.id, sim.activeMission?.id)
        assertTrue(sim.hasBeacon)
        assertTrue(CityWorld.buildings.isNotEmpty())
    }
}

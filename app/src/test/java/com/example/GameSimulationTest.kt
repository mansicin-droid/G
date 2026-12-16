package com.example

import com.example.game3d.GameSimulation
import com.example.model.GamePhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameSimulationTest {

    @Test
    fun playerMovesRightAndCollectsCoin() {
        val sim = GameSimulation()
        sim.loadLevel(1, resetScore = true)

        // Step a few frames to land on ground
        repeat(20) { sim.step(0.016f) }
        assertTrue(sim.isGrounded)

        // Hold right to move toward first coin at x = 5.0
        sim.setControls(left = false, right = true, jump = false)
        repeat(60) { sim.step(0.016f) }

        assertTrue("Player should advance right", sim.playerX > 4.5f)
        assertTrue("Coins or score should increase", sim.coinsCollected >= 1 && sim.score >= 50)
    }

    @Test
    fun playerJumpsWhenJumpPressed() {
        val sim = GameSimulation()
        sim.loadLevel(1, resetScore = true)
        repeat(20) { sim.step(0.016f) }
        val startY = sim.playerY

        sim.setControls(left = false, right = false, jump = true)
        var peakY = startY
        repeat(50) {
            sim.step(0.016f)
            if (sim.playerY > peakY) peakY = sim.playerY
        }

        assertTrue("Player should clear tall platforms (> 4.0 units)", peakY > startY + 4.0f)
    }

    @Test
    fun pauseAndResumeTogglesPhase() {
        val sim = GameSimulation()
        sim.loadLevel(1, resetScore = true)
        assertEquals(GamePhase.PLAYING, sim.phase)

        sim.pauseGame()
        assertEquals(GamePhase.PAUSED, sim.phase)

        sim.resumeGame()
        assertEquals(GamePhase.PLAYING, sim.phase)
    }

    @Test
    fun joystickAnalogAxisMovesProportionallyAndUpdatesFacing() {
        val sim = GameSimulation()
        sim.loadLevel(1, resetScore = true)
        repeat(20) { sim.step(0.016f) }

        val startX = sim.playerX
        sim.setJoystickAxis(0.8f)
        repeat(30) { sim.step(0.016f) }
        val rightX = sim.playerX
        assertTrue("Joystick right should advance playerX", rightX > startX + 1.0f)
        assertTrue("Player should face right", sim.facingRight)

        sim.setJoystickAxis(-0.6f)
        repeat(30) { sim.step(0.016f) }
        assertTrue("Joystick left should move playerX backward", sim.playerX < rightX - 0.5f)
        assertTrue("Player should face left", !sim.facingRight)
    }
}

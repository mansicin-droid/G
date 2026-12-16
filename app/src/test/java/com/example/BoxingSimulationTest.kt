package com.example

import com.example.game3d.BoxingSimulation
import com.example.model.BoxingAction
import com.example.model.BoxingPhase
import com.example.model.HeroAvatar
import com.example.model.HeroCostume
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BoxingSimulationTest {

    @Test
    fun punchDealsDamageAndIncreasesDamageRatio() {
        val sim = BoxingSimulation()
        sim.startMatch(
            localHero = HeroAvatar.YUSUF,
            localCostume = HeroCostume.ORIGINAL,
            opponentHero = HeroAvatar.SALIHA,
            opponentCostume = HeroCostume.LABUBU,
            isLan = true,
            isHostSide = true
        )
        // Move opponent within jab reach
        sim.opponent.x = sim.player.x + 1.25f
        sim.opponent.z = sim.player.z

        sim.triggerPunch()
        repeat(18) {
            sim.step(0.016f)
        }

        assertTrue("Expected opponent HP < 100, got ${sim.opponent.hp}", sim.opponent.hp < 100)
        assertTrue("Expected damageRatio > 0 for swelling/redness", sim.opponent.damageRatio > 0f)
        assertTrue("Expected live damage popup", sim.snapshotHud(false).popups.isNotEmpty())
    }

    @Test
    fun uppercutDealsHeavyCriticalDamageAndStun() {
        val sim = BoxingSimulation()
        sim.startMatch(
            localHero = HeroAvatar.YUSUF,
            localCostume = HeroCostume.IRON_ARMOR,
            opponentHero = HeroAvatar.SALIHA,
            opponentCostume = HeroCostume.SPIDER,
            isLan = true,
            isHostSide = true
        )
        sim.opponent.x = sim.player.x + 1.35f
        sim.opponent.z = sim.player.z

        sim.triggerUppercut()
        repeat(24) {
            sim.step(0.016f)
        }

        assertTrue("Expected heavy damage <= 78 HP, got ${sim.opponent.hp}", sim.opponent.hp <= 78)
        assertTrue("Expected opponent stunTimer or HURT flash", sim.opponent.stunTimer > 0f || sim.opponent.hitFlashTimer > 0f)
    }

    @Test
    fun blockReducesDamageAndDodgeAvoidsDamage() {
        val sim = BoxingSimulation()
        sim.startMatch(
            localHero = HeroAvatar.YUSUF,
            localCostume = HeroCostume.ORIGINAL,
            opponentHero = HeroAvatar.SALIHA,
            opponentCostume = HeroCostume.ORIGINAL,
            isLan = true,
            isHostSide = true
        )
        sim.opponent.x = sim.player.x + 1.25f
        sim.opponent.z = sim.player.z

        // Dodge avoids incoming remote punch
        sim.triggerDodge()
        sim.step(0.016f)
        sim.applyIncomingHitFromRemote(damage = 15, isCritical = false, isBlocked = false, knockX = -2f, knockZ = 0f)
        // Wait out dodge and test block
        repeat(25) { sim.step(0.016f) }
        sim.setBlockHeld(true)
        sim.step(0.016f)
        assertEquals(BoxingAction.BLOCK, sim.player.action)

        sim.applyIncomingHitFromRemote(damage = 20, isCritical = true, isBlocked = false, knockX = -4f, knockZ = 0f)
        assertTrue("Block should absorb most of 20 dmg, player HP=${sim.player.hp}", sim.player.hp >= 90)
    }

    @Test
    fun koTriggersWhenHpReachesZero() {
        val sim = BoxingSimulation()
        sim.startMatch(
            localHero = HeroAvatar.YUSUF,
            localCostume = HeroCostume.ORIGINAL,
            opponentHero = HeroAvatar.SALIHA,
            opponentCostume = HeroCostume.ORIGINAL,
            isLan = true,
            isHostSide = true
        )
        sim.opponent.x = sim.player.x + 1.25f
        sim.opponent.hp = 8

        sim.triggerPunch()
        repeat(18) { sim.step(0.016f) }

        assertEquals(0, sim.opponent.hp)
        assertEquals(BoxingPhase.KO_WIN, sim.phase)
    }
}

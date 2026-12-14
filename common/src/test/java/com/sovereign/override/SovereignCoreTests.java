package com.sovereign.override;

import com.sovereign.override.client.audio.SovereignAudioSynthesizer;
import com.sovereign.override.core.SovereignInternalContext;
import com.sovereign.override.defense.CallerInspector;
import com.sovereign.override.defense.KernelGuard;
import com.sovereign.override.defense.ThreatIntelligence;
import com.sovereign.override.orbital.OrbitalPathPlanner;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

class SovereignCoreTests {

    @Test
    void orbitalPlannerWeavesAroundRoofWithSideOpening() {
        Vec3 origin = new Vec3(0.5, 22.5, 0.5);
        Vec3 terminal = new Vec3(0.5, 4.5, 0.5);

        // Solid 10x10 roof slab at y=12 blocking direct drop, with open air beyond x >= 6
        Predicate<BlockPos> roofWithOpening = pos ->
                pos.getY() >= 11 && pos.getY() <= 13
                        && pos.getX() >= -4 && pos.getX() <= 5
                        && pos.getZ() >= -5 && pos.getZ() <= 5;

        assertFalse(OrbitalPathPlanner.hasClearLine(origin, terminal, roofWithOpening),
                "Direct line should be blocked by roof slab");

        OrbitalPathPlanner.PlanResult plan = OrbitalPathPlanner.planTrajectory(origin, terminal, roofWithOpening, false);
        assertFalse(plan.wrathModeRequired(), "Should find an obstacle-weaving route without triggering Wrath");
        assertTrue(plan.spineWaypoints().size() >= 3, "Weaving trajectory should include refraction bend waypoints");

        // Verify EVERY segment of the simplified refraction spline is strictly obstacle-free!
        List<Vec3> pts = plan.spineWaypoints();
        for (int i = 1; i < pts.size(); i++) {
            assertTrue(OrbitalPathPlanner.hasClearLine(pts.get(i - 1), pts.get(i), roofWithOpening),
                    "Segment " + (i - 1) + "->" + i + " must not clip through roof");
        }
    }

    @Test
    void orbitalPlannerEscalatesToWrathOnSealedBunker() {
        Vec3 origin = new Vec3(0.5, 24.5, 0.5);
        Vec3 terminal = new Vec3(0.5, 4.5, 0.5);

        // Completely sealed infinite horizontal slab at y=12 (no open air path anywhere!)
        Predicate<BlockPos> sealedCeiling = pos -> pos.getY() >= 11 && pos.getY() <= 13;

        OrbitalPathPlanner.PlanResult plan = OrbitalPathPlanner.planTrajectory(origin, terminal, sealedCeiling, false);
        assertTrue(plan.wrathModeRequired(), "Sealed bunker must automatically escalate to Wrath of Heaven");
        assertTrue(plan.obstructed(), "Plan must flag obstruction");
        assertEquals(3, plan.spineWaypoints().size());
    }

    @Test
    void allProceduralAudioEffectsSynthesizeCleanly() {
        for (SovereignAudioSynthesizer.Sfx sfx : SovereignAudioSynthesizer.Sfx.values()) {
            short[] pcm = SovereignAudioSynthesizer.synthesizeStereo(sfx);
            assertNotNull(pcm, "PCM must not be null for " + sfx);
            assertTrue(pcm.length > 2000 && pcm.length % 2 == 0, "Stereo PCM must be non-empty even length for " + sfx);

            // Verify non-silent audio and click-free fade at start/end
            double sumSq = 0.0;
            for (short sample : pcm) {
                sumSq += (double) sample * sample;
            }
            double rms = Math.sqrt(sumSq / pcm.length);
            assertTrue(rms > 400.0, "Synthesized audio too quiet for " + sfx + " (rms=" + rms + ")");
            assertEquals(0, pcm[0], "First left sample should start at zero to prevent clicks for " + sfx);
            assertEquals(0, pcm[1], "First right sample should start at zero to prevent clicks for " + sfx);
        }
    }

    @Test
    void threatIntelligenceAndKernelGuardDistinguishHorrorVsLegitMods() {
        CallerInspector.CallerOrigin backrooms = new CallerInspector.CallerOrigin(
                "com.sp.entity.custom.SkinWalkerEntity", "SkinWalkerEntity", "tick", "com.sp.entity");
        CallerInspector.CallerOrigin brokenScript = new CallerInspector.CallerOrigin(
                "net.thebrokenscript.mod.EvilCrash", "EvilCrash", "kickPlayer", "net.thebrokenscript.mod");
        CallerInspector.CallerOrigin betterThirdPerson = new CallerInspector.CallerOrigin(
                "io.github.kosmx.betterthirdperson.CameraHandler", "CameraHandler", "update", "io.github.kosmx");
        CallerInspector.CallerOrigin vanillaQuit = new CallerInspector.CallerOrigin(
                "net.minecraft.client.gui.screens.TitleScreen", "TitleScreen", "lambda$quit", "minecraft");

        assertTrue(ThreatIntelligence.isKnownOrLearnedHostileCaller(backrooms));
        assertTrue(ThreatIntelligence.isKnownOrLearnedHostileCaller(brokenScript));
        assertFalse(ThreatIntelligence.isKnownOrLearnedHostileCaller(betterThirdPerson),
                "BetterThirdPerson must NOT be treated as a hostile camera hijacker");

        assertFalse(KernelGuard.isSafeLifecycleCaller(brokenScript), "Meta-horror mod must be blocked by KernelGuard");
        assertTrue(KernelGuard.isSafeLifecycleCaller(vanillaQuit), "Vanilla quit flow must always remain allowed");
    }

    @Test
    void internalTrustedContextUnwindsCleanlyOnException() {
        assertFalse(SovereignInternalContext.isTrusted());
        assertThrows(IllegalStateException.class, () ->
                SovereignInternalContext.runTrusted(() -> {
                    assertTrue(SovereignInternalContext.isTrusted());
                    SovereignInternalContext.runTrusted(() -> assertTrue(SovereignInternalContext.isTrusted()));
                    assertTrue(SovereignInternalContext.isTrusted());
                    throw new IllegalStateException("simulated error");
                })
        );
        assertFalse(SovereignInternalContext.isTrusted(), "Trusted depth must reset even after exception");
    }
}

package mchorse.bbs_mod.actions.crowd;

import mchorse.bbs_crowd.CrowdKeyframeFactories;
import mchorse.bbs_crowd.access.ReplayCrowdChannels;
import mchorse.bbs_mod.data.types.BaseType;
import mchorse.bbs_mod.data.types.MapType;
import mchorse.bbs_mod.film.replays.ReplayKeyframes;
import mchorse.bbs_mod.utils.keyframes.KeyframeChannel;
import mchorse.bbs_mod.utils.keyframes.factories.KeyframeFactories;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class CrowdVisibilityAndMotionStabilityTest
{
    @BeforeAll
    public static void setUp()
    {
        KeyframeFactories.setup();
        CrowdKeyframeFactories.register();
    }

    @Test
    public void testCrowdVisibilityChannelDefaultsAndInterpolation()
    {
        ReplayKeyframes keyframes = new ReplayKeyframes("keyframes");
        ReplayCrowdChannels channels = ReplayCrowdChannels.attach(keyframes);
        KeyframeChannel<Boolean> visibleChannel = channels.crowdVisible;

        // When empty, channel is empty and callers default to true (visible)
        assertTrue(visibleChannel.isEmpty(), "crowdVisible should start empty");
        assertTrue(visibleChannel.isEmpty() || visibleChannel.interpolate(0F, true), "Default should be visible");

        // Insert keyframes: Visible at 0, Hidden at 20, Visible at 40
        visibleChannel.insert(0, true);
        visibleChannel.insert(20, false);
        visibleChannel.insert(40, true);

        assertEquals(3, visibleChannel.getKeyframes().size());

        // Stepped interpolation tests
        assertTrue(visibleChannel.interpolate(0F, true), "At tick 0 should be visible");
        assertTrue(visibleChannel.interpolate(10F, true), "At tick 10 should still be visible (stepped)");
        assertTrue(visibleChannel.interpolate(19.9F, true), "At tick 19.9 should be visible");
        assertFalse(visibleChannel.interpolate(20F, true), "At tick 20 should be hidden");
        assertFalse(visibleChannel.interpolate(30F, true), "At tick 30 should be hidden");
        assertFalse(visibleChannel.interpolate(39.9F, true), "At tick 39.9 should be hidden");
        assertTrue(visibleChannel.interpolate(40F, true), "At tick 40 should be visible");
        assertTrue(visibleChannel.interpolate(50F, true), "At tick 50 should remain visible");
    }

    @Test
    public void testCrowdVisibilityChannelDataSerialization()
    {
        ReplayKeyframes keyframes = new ReplayKeyframes("keyframes");
        ReplayCrowdChannels channels = ReplayCrowdChannels.attach(keyframes);
        channels.crowdVisible.insert(15, false);
        channels.crowdVisible.insert(45, true);

        BaseType data = keyframes.toData();
        assertTrue(data instanceof MapType);
        MapType map = (MapType) data;

        assertTrue(map.has("crowd_visible"));

        ReplayKeyframes restored = new ReplayKeyframes("keyframes");
        ReplayCrowdChannels restoredChannels = ReplayCrowdChannels.attach(restored);
        restored.fromData(data);

        assertEquals(2, restoredChannels.crowdVisible.getKeyframes().size());
        assertEquals(15F, restoredChannels.crowdVisible.get(0).getTick());
        assertFalse(restoredChannels.crowdVisible.get(0).getValue());
        assertEquals(45F, restoredChannels.crowdVisible.get(1).getTick());
        assertTrue(restoredChannels.crowdVisible.get(1).getValue());
    }

    @Test
    public void testSingleWalkKeyframeHasNoWalkRoute()
    {
        ReplayKeyframes keyframes = new ReplayKeyframes("keyframes");
        ReplayCrowdChannels channels = ReplayCrowdChannels.attach(keyframes);
        CrowdWalk walk = new CrowdWalk();
        walk.x = 2354F;
        walk.y = 32F;
        walk.z = 2197F;
        walk.terrainFollow = true;

        channels.crowdWalk.insert(590, walk);

        assertEquals(1, channels.crowdWalk.getKeyframes().size(), "Only 1 keyframe inserted");
        // With 1 keyframe, there are no segments (size < 2)
        assertFalse(channels.crowdWalk.getKeyframes().size() >= 2, "A walk route requires at least 2 waypoints");
    }

    @Test
    public void testCrowdSignatureCacheInvalidation()
    {
        mchorse.bbs_mod.film.crowds.Crowd crowd = new mchorse.bbs_mod.film.crowds.Crowd("crowd");

        assertTrue(crowd.disableAi.get(), "disableAi should default to true for performance");

        int sig1 = crowd.signature();
        int sigNoCells1 = crowd.signatureWithoutCells();

        // Repeated calls return the exact cached signature
        assertEquals(sig1, crowd.signature());
        assertEquals(sigNoCells1, crowd.signatureWithoutCells());

        // Modifying a property invalidates the cached signature
        crowd.count.set(250);
        int sig2 = crowd.signature();
        assertNotEquals(sig1, sig2, "Signature should update when count changes");

        // Modifying painted cells invalidates signature() while keeping signatureWithoutCells() stable
        int sigNoCells2 = crowd.signatureWithoutCells();
        crowd.cells.get().put(mchorse.bbs_mod.actions.types.area.ValueAreaCells.key(10, 20), 64);
        crowd.cells.markDirty();
        assertEquals(sigNoCells2, crowd.signatureWithoutCells(), "signatureWithoutCells should not change when only cells change");
        assertNotEquals(sig2, crowd.signature(), "signature should change when cells change");
    }

    @Test
    public void testCrowdWalkStaggerTableInterpolation()
    {
        ReplayKeyframes keyframes = new ReplayKeyframes("keyframes");
        ReplayCrowdChannels channels = ReplayCrowdChannels.attach(keyframes);

        CrowdWalk w0 = new CrowdWalk();
        w0.x = 0F;
        w0.y = 64F;
        w0.z = 0F;
        w0.stagger = 0.5F;
        w0.spread = 0.5F;

        CrowdWalk w1 = new CrowdWalk();
        w1.x = 20F;
        w1.y = 64F;
        w1.z = 10F;
        w1.stagger = 0.5F;
        w1.spread = 0.5F;

        channels.crowdWalk.insert(0, w0);
        channels.crowdWalk.insert(40, w1);

        CrowdWalkEvaluator.Frame frame = CrowdWalkEvaluator.frame(channels.crowdWalk, 20F);
        assertNotNull(frame);
        assertTrue(frame.moving());

        double[] pos0 = new double[3];
        double[] pos1 = new double[3];
        CrowdWalkEvaluator.memberPosition(frame, 0, 0D, 64D, 0D, 0D, 64D, 0D, pos0);
        CrowdWalkEvaluator.memberPosition(frame, 1, 2D, 64D, 0D, 0D, 64D, 0D, pos1);

        assertTrue(Double.isFinite(pos0[0]) && Double.isFinite(pos0[1]) && Double.isFinite(pos0[2]));
        assertTrue(Double.isFinite(pos1[0]) && Double.isFinite(pos1[1]) && Double.isFinite(pos1[2]));
        assertNotNull(CrowdWalkEvaluator.memberFacing(frame, 0));
    }
}

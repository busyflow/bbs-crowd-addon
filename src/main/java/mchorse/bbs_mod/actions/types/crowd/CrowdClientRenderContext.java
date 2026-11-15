package mchorse.bbs_mod.actions.types.crowd;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.LightType;
import net.minecraft.world.World;

/**
 * Per-frame client rendering context for crowd members.
 *
 * <p>Tracks when a crowd member is actively being rendered so {@code VertexConsumerProvider.Immediate}
 * can batch dynamic entity layers across the entire crowd without flushing {@code fallbackBuffer}
 * thousands of times per frame, and caches packed block/sky light coordinates per block position
 * without allocating temporary {@code Vec3d} or {@code BlockPos} instances.</p>
 */
public final class CrowdClientRenderContext
{
    private static final Long2IntOpenHashMap LIGHT_CACHE = new Long2IntOpenHashMap(1024);
    private static final BlockPos.Mutable TEMP_POS = new BlockPos.Mutable();

    private static int crowdRenderDepth;

    static
    {
        LIGHT_CACHE.defaultReturnValue(-1);
    }

    private CrowdClientRenderContext()
    {
    }

    public static void beginCrowdEntity()
    {
        crowdRenderDepth++;
    }

    public static void endCrowdEntity()
    {
        if (crowdRenderDepth > 0)
        {
            crowdRenderDepth--;
        }
    }

    public static boolean isRenderingCrowdMember()
    {
        return crowdRenderDepth > 0;
    }

    public static void onFrameLayerFlush()
    {
        crowdRenderDepth = 0;

        if (!LIGHT_CACHE.isEmpty())
        {
            LIGHT_CACHE.clear();
        }
    }

    public static int getOrComputeLight(Entity entity)
    {
        if (entity.isOnFire())
        {
            return LightmapTextureManager.MAX_LIGHT_COORDINATE;
        }

        int bx = entity.getBlockX();
        int by = MathHelper.floor(entity.getY() + (double) entity.getStandingEyeHeight());
        int bz = entity.getBlockZ();
        long key = BlockPos.asLong(bx, by, bz);

        int cached = LIGHT_CACHE.get(key);

        if (cached != -1)
        {
            return cached;
        }

        World world = entity.getWorld();

        if (world == null)
        {
            return LightmapTextureManager.MAX_LIGHT_COORDINATE;
        }

        TEMP_POS.set(bx, by, bz);

        int blockLight = world.getLightLevel(LightType.BLOCK, TEMP_POS);
        int skyLight = world.getLightLevel(LightType.SKY, TEMP_POS);
        int packed = LightmapTextureManager.pack(blockLight, skyLight);

        LIGHT_CACHE.put(key, packed);

        return packed;
    }
}

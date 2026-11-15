package mchorse.bbs_crowd.mixin;

import it.unimi.dsi.fastutil.objects.Object2ObjectLinkedOpenHashMap;
import mchorse.bbs_mod.actions.types.crowd.CrowdClientRenderContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Dynamically promotes crowd entity {@link RenderLayer}s into {@code layerBuffers} so multi-layer
 * mobs (such as Villagers switching between base skin and biome/profession overlays) batch across
 * all 1,000+ crowd members into a single draw call per texture instead of flushing
 * {@code fallbackBuffer} thousands of times per frame.
 */
@Mixin(VertexConsumerProvider.Immediate.class)
public abstract class ImmediateVertexConsumerCrowdMixin
{
    @Unique
    private static final int MAX_CROWD_DYNAMIC_LAYERS = 96;

    @Shadow
    @Final
    @Mutable
    protected Map<RenderLayer, BufferBuilder> layerBuffers;

    @Shadow
    public abstract void draw(RenderLayer layer);

    @Unique
    private final List<RenderLayer> bbs$crowdLayers = new ArrayList<>();

    @Unique
    private boolean bbs$mutableMapInitialized;

    @Inject(method = "getBuffer", at = @At("HEAD"))
    private void bbs$promoteCrowdRenderLayer(RenderLayer layer, CallbackInfoReturnable<VertexConsumer> info)
    {
        if (
            CrowdClientRenderContext.isRenderingCrowdMember()
            && layer != null
            && layer.areVerticesNotShared()
            && !this.layerBuffers.containsKey(layer)
            && this.bbs$crowdLayers.size() < MAX_CROWD_DYNAMIC_LAYERS
        )
        {
            if (!this.bbs$mutableMapInitialized)
            {
                this.layerBuffers = new Object2ObjectLinkedOpenHashMap<>(this.layerBuffers);
                this.bbs$mutableMapInitialized = true;
            }

            this.layerBuffers.put(layer, new BufferBuilder(4096));
            this.bbs$crowdLayers.add(layer);
        }
    }

    @Inject(method = "drawCurrentLayer", at = @At("RETURN"))
    private void bbs$flushCrowdRenderLayers(CallbackInfo info)
    {
        CrowdClientRenderContext.onFrameLayerFlush();

        if (!this.bbs$crowdLayers.isEmpty())
        {
            for (int i = 0, c = this.bbs$crowdLayers.size(); i < c; i++)
            {
                this.draw(this.bbs$crowdLayers.get(i));
            }
        }
    }
}

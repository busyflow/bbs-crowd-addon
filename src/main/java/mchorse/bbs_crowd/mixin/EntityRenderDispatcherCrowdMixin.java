package mchorse.bbs_crowd.mixin;

import mchorse.bbs_mod.actions.types.crowd.CrowdClientMembers;
import mchorse.bbs_mod.actions.types.crowd.CrowdClientRenderContext;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.world.WorldView;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherCrowdMixin
{
    @Inject(
        method = "render(Lnet/minecraft/entity/Entity;DDDFFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
        at = @At("HEAD")
    )
    private <E extends Entity> void bbs$beginCrowdRender(
        E entity, double x, double y, double z, float yaw, float tickDelta,
        MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
        CallbackInfo info
    )
    {
        if (entity != null && CrowdClientMembers.isMember(entity.getId()))
        {
            CrowdClientRenderContext.beginCrowdEntity();
        }
    }

    @Inject(
        method = "render(Lnet/minecraft/entity/Entity;DDDFFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
        at = @At("RETURN")
    )
    private <E extends Entity> void bbs$endCrowdRender(
        E entity, double x, double y, double z, float yaw, float tickDelta,
        MatrixStack matrices, VertexConsumerProvider vertexConsumers, int light,
        CallbackInfo info
    )
    {
        if (entity != null && CrowdClientMembers.isMember(entity.getId()))
        {
            CrowdClientRenderContext.endCrowdEntity();
        }
    }

    @Inject(method = "renderShadow", at = @At("HEAD"), cancellable = true)
    private static void bbs$skipCrowdEntityShadow(
        MatrixStack matrices, VertexConsumerProvider vertexConsumers, Entity entity,
        float opacity, float tickDelta, WorldView world, float radius,
        CallbackInfo info
    )
    {
        if (entity != null && CrowdClientMembers.isMember(entity.getId()))
        {
            info.cancel();
        }
    }

    @Inject(method = "getLight(Lnet/minecraft/entity/Entity;F)I", at = @At("HEAD"), cancellable = true)
    private <E extends Entity> void bbs$cacheCrowdEntityLight(E entity, float tickDelta, CallbackInfoReturnable<Integer> info)
    {
        if (entity != null && CrowdClientMembers.isMember(entity.getId()))
        {
            info.setReturnValue(CrowdClientRenderContext.getOrComputeLight(entity));
        }
    }
}

package mchorse.bbs_crowd.mixin;

import mchorse.bbs_mod.actions.types.crowd.CrowdClientMembers;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererCrowdMixin
{
    @Inject(method = "hasLabel(Lnet/minecraft/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true)
    private void bbs$fastCrowdHasLabel(LivingEntity entity, CallbackInfoReturnable<Boolean> info)
    {
        if (entity != null && !entity.hasCustomName() && CrowdClientMembers.isMember(entity.getId()))
        {
            info.setReturnValue(false);
        }
    }
}

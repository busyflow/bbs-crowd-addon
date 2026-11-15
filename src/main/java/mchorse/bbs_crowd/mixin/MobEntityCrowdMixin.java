package mchorse.bbs_crowd.mixin;

import mchorse.bbs_mod.actions.types.crowd.CrowdUtils;
import net.minecraft.entity.ai.control.JumpControl;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEntity.class)
public class MobEntityCrowdMixin {
    @Shadow
    protected JumpControl jumpControl;

    @Inject(method = "tickNewAi", at = @At("HEAD"), cancellable = true)
    private void bbs_crowd$skipCrowdBrainAndAi(CallbackInfo ci) {
        if (CrowdUtils.isCrowdMember((MobEntity) (Object) this)) {
            if (this.jumpControl != null) {
                this.jumpControl.tick();
            }
            ci.cancel();
        }
    }

    @Inject(method = "checkDespawn", at = @At("HEAD"), cancellable = true)
    private void bbs_crowd$cancelDespawn(CallbackInfo ci) {
        if (CrowdUtils.isCrowdMember((MobEntity) (Object) this)) {
            ci.cancel();
        }
    }

    @Inject(method = "isDisallowedInPeaceful", at = @At("HEAD"), cancellable = true)
    private void bbs_crowd$isDisallowedInPeaceful(CallbackInfoReturnable<Boolean> cir) {
        if (CrowdUtils.isCrowdMember((MobEntity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}


package mchorse.bbs_crowd.mixin;

import mchorse.bbs_mod.actions.types.crowd.CrowdUtils;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Takes entity-vs-entity pushing off crowd members.
 *
 * <p>Cramming is the cost that does not scale: every member queries the entities overlapping it
 * and then shoves each one, so a packed crowd is quadratic in its local density. It is also the
 * one part of vanilla movement a crowd does not need - the behaviour clip already spaces members
 * with its own separation steering, which reads a bucketed grid instead.</p>
 *
 * <p>Without this a four-figure crowd cannot hold 20 TPS on any machine, and a server that
 * cannot keep up plays the whole scene back in slow motion.</p>
 */
@Mixin(LivingEntity.class)
public class LivingEntityCrowdCostMixin
{
    @Inject(method = "tickCramming", at = @At("HEAD"), cancellable = true)
    private void bbs$skipCramming(CallbackInfo info)
    {
        if (this.bbs$checkCrowdMember())
        {
            info.cancel();
        }
    }

    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
    private void bbs$notPushable(CallbackInfoReturnable<Boolean> info)
    {
        if (this.bbs$checkCrowdMember())
        {
            info.setReturnValue(false);
        }
    }

    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void bbs$throttleStationaryTravel(Vec3d movementInput, CallbackInfo info)
    {
        if (!this.bbs$checkCrowdMember())
        {
            return;
        }

        LivingEntity self = (LivingEntity) (Object) this;

        if (self.isOnGround()
            && !self.isTouchingWater()
            && !self.isInLava()
            && movementInput.x == 0D && movementInput.y == 0D && movementInput.z == 0D)
        {
            Vec3d vel = self.getVelocity();

            if (vel.x == 0D && vel.z == 0D && vel.y <= 0D && vel.y >= -0.09D
                && self.getX() == self.prevX && self.getY() == self.prevY && self.getZ() == self.prevZ
                && ((self.age + self.getId()) & 15) != 0)
            {
                if (self.limbAnimator.getSpeed() > 1.0E-4F)
                {
                    self.limbAnimator.updateLimbs(0.0F, 0.4F);
                }

                info.cancel();
            }
        }
    }

    @org.spongepowered.asm.mixin.Unique
    private boolean bbs$checkCrowdMember()
    {
        return CrowdUtils.isCrowdMember((LivingEntity) (Object) this);
    }
}



package mchorse.bbs_crowd.mixin;

import mchorse.bbs_mod.actions.types.crowd.CrowdDrivenEntity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets the crowd behaviour clip point a torso and have it stay pointed.
 *
 * <p>Vanilla decides a living entity's body yaw for itself at the end of every tick: it swings the
 * body toward whichever way the entity is walking, and drags it after the head whenever the two
 * are more than seventy-five degrees apart. Both run after the clip has written, so a crowd told
 * to face the camera faced it for the length of one tick and then went back to facing wherever it
 * was walking - the heads turned and the bodies did not, which is exactly what it looks like when
 * the body setting does nothing at all.</p>
 *
 * <p>Only skipped for the tick the clip actually asked for, so a crowd member with body yaw turned
 * off still walks the way vanilla turns it, and the neck limit still applies to everyone else.</p>
 */
@Mixin(LivingEntity.class)
public class LivingEntityCrowdBodyMixin implements CrowdDrivenEntity
{
    @Unique
    private boolean bbs$bodyYawDriven;

    @Unique
    private int bbs$crowdLookTick = Integer.MIN_VALUE;

    @Unique
    private int bbs$crowdIndex = Integer.MIN_VALUE;

    @Unique
    private boolean bbs$crowdMember;

    @Unique
    private boolean bbs$crowdMemberChecked;

    @Unique
    private String bbs$crowdRunTag;

    @Unique
    private String bbs$crowdTag;

    @Unique
    private boolean bbs$crowdMoving;

    @Unique
    private boolean bbs$hasWalkHeading;

    @Unique
    private float bbs$crowdWalkHeading;

    @Override
    public int bbs$getCrowdIndex()
    {
        return this.bbs$crowdIndex;
    }

    @Override
    public void bbs$setCrowdIndex(int index)
    {
        this.bbs$crowdIndex = index;
    }

    @Override
    public boolean bbs$isCrowdMember()
    {
        if (this.bbs$crowdMember)
        {
            return true;
        }

        LivingEntity self = (LivingEntity) (Object) this;

        if (self.getWorld() != null && self.getWorld().isClient)
        {
            if (mchorse.bbs_mod.actions.types.crowd.CrowdClientMembers.isMember(self.getId()))
            {
                this.bbs$crowdMember = true;
                this.bbs$crowdMemberChecked = true;

                return true;
            }

            return false;
        }

        if (!this.bbs$crowdMemberChecked)
        {
            this.bbs$crowdMemberChecked = true;
            this.bbs$crowdMember = self.getCommandTags().contains("bbs_crowd");
        }

        return this.bbs$crowdMember;
    }

    @Override
    public void bbs$setCrowdMember(boolean member)
    {
        this.bbs$crowdMemberChecked = true;
        this.bbs$crowdMember = member;
    }

    @Override
    public String bbs$getCrowdRunTag()
    {
        return this.bbs$crowdRunTag;
    }

    @Override
    public void bbs$setCrowdRunTag(String runTag)
    {
        this.bbs$crowdRunTag = runTag;
    }

    @Override
    public String bbs$getCrowdTag()
    {
        return this.bbs$crowdTag;
    }

    @Override
    public void bbs$setCrowdTag(String crowdTag)
    {
        this.bbs$crowdTag = crowdTag;
    }

    @Override
    public boolean bbs$isCrowdMoving()
    {
        return this.bbs$crowdMoving;
    }

    @Override
    public void bbs$setCrowdMoving(boolean moving)
    {
        this.bbs$crowdMoving = moving;
    }

    @Override
    public boolean bbs$hasCrowdWalkHeading()
    {
        return this.bbs$hasWalkHeading;
    }

    @Override
    public float bbs$getCrowdWalkHeading()
    {
        return this.bbs$crowdWalkHeading;
    }

    @Override
    public void bbs$setCrowdWalkHeading(float heading)
    {
        this.bbs$hasWalkHeading = true;
        this.bbs$crowdWalkHeading = heading;
    }

    @Override
    public void bbs$clearCrowdWalkHeading()
    {
        this.bbs$hasWalkHeading = false;
    }

    @Override
    public int bbs$getCrowdLookTick()
    {
        return this.bbs$crowdLookTick;
    }

    @Override
    public void bbs$setCrowdLookTick(int tick)
    {
        this.bbs$crowdLookTick = tick;
    }

    @Override
    public void bbs$driveBodyYaw()
    {
        this.bbs$bodyYawDriven = true;
    }

    @Override
    public boolean bbs$takeBodyYawDrive()
    {
        boolean driven = this.bbs$bodyYawDriven;

        this.bbs$bodyYawDriven = false;

        return driven;
    }

    /**
     * Leave the body where the clip put it, and hand back the head rotation untouched - the return
     * value only tells the renderer which way to swing the limbs, and a body that never turned has
     * nothing to flip.
     */
    @Inject(method = "turnHead", at = @At("HEAD"), cancellable = true)
    private void bbs$keepCrowdBodyYaw(float bodyRotation, float headRotation, CallbackInfoReturnable<Float> info)
    {
        if (this.bbs$takeBodyYawDrive())
        {
            info.setReturnValue(headRotation);
        }
    }
}



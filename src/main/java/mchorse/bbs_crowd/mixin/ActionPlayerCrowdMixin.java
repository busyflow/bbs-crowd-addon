package mchorse.bbs_crowd.mixin;

import mchorse.bbs_crowd.network.CrowdServerNetwork;
import mchorse.bbs_mod.actions.ActionPlayer;
import mchorse.bbs_mod.actions.types.crowd.CrowdUtils;
import mchorse.bbs_mod.utils.DataPath;
import mchorse.bbs_mod.data.types.BaseType;
import mchorse.bbs_mod.film.Film;
import mchorse.bbs_mod.film.FilmExportState;
import mchorse.bbs_mod.film.crowds.Crowd;
import mchorse.bbs_mod.film.crowds.CrowdKeyframeRuntime;
import mchorse.bbs_mod.film.crowds.CrowdReconciler;
import mchorse.bbs_mod.film.crowds.Crowds;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

@Mixin(value = ActionPlayer.class, remap = false)
public class ActionPlayerCrowdMixin {
    @Shadow
    public Film film;
    @Shadow
    public int tick;
    @Shadow
    private ServerWorld world;
    @Shadow
    private ServerPlayerEntity serverPlayer;
    @Shadow
    private Map<String, LivingEntity> actors;

    @Unique
    private final CrowdReconciler bbs_crowd$crowds = new CrowdReconciler();

    @Unique
    private final Runnable bbs_crowd$reconcileCallback = this::bbs_crowd$reconcileNow;

    @Unique
    private void bbs_crowd$reconcileNow() {
        if (this.film == null || this.world == null) {
            return;
        }

        if (!mchorse.bbs_crowd.CrowdActorContext.reconcileCallbacks.contains(this.bbs_crowd$reconcileCallback)) {
            mchorse.bbs_crowd.CrowdActorContext.reconcileCallbacks.add(this.bbs_crowd$reconcileCallback);
        }
        mchorse.bbs_crowd.CrowdActorContext.currentActors = this.actors;
        mchorse.bbs_crowd.CrowdActorContext.currentRecordingPlayer = this.serverPlayer;
        this.bbs_crowd$crowds.reconcile(this.world, this.film, this.tick);
        CrowdKeyframeRuntime.apply(this.world, this.film, this.tick, this.actors);
    }

    @Unique
    private boolean bbs_crowd$inTickOrGoTo;

    @Inject(method = "tick", at = @At("HEAD"))
    private void bbs_crowd$onTick(CallbackInfoReturnable<Boolean> cir) {
        this.bbs_crowd$inTickOrGoTo = true;
        this.bbs_crowd$reconcileNow();
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void bbs_crowd$onTickEnd(CallbackInfoReturnable<Boolean> cir) {
        this.bbs_crowd$inTickOrGoTo = false;
    }

    @Inject(method = "applyAction", at = @At("HEAD"))
    private void bbs_crowd$applyCrowds(CallbackInfo ci) {
        if (!this.bbs_crowd$inTickOrGoTo) {
            this.bbs_crowd$reconcileNow();
        }
    }

    @Inject(method = "updateReplayEntities", at = @At("RETURN"))
    private void bbs_crowd$onUpdateReplayEntities(CallbackInfo ci) {
        this.bbs_crowd$reconcileNow();
    }

    @Inject(method = "resetActorsForRestart", at = @At("HEAD"))
    private void bbs_crowd$onResetActorsHead(CallbackInfo ci) {
        this.bbs_crowd$crowds.forget();
    }

    @Inject(method = "resetActorsForRestart", at = @At("RETURN"))
    private void bbs_crowd$onResetActors(CallbackInfo ci) {
        this.bbs_crowd$reconcileNow();
        if (this.serverPlayer != null && this.film != null) {
            CrowdServerNetwork.sendCrowdPreloadReady(this.serverPlayer, this.film.getId());
        }
    }

    @Inject(method = "goTo(II)V", at = @At("HEAD"))
    private void bbs_crowd$onGoToHead(int from, int tick, CallbackInfo ci) {
        this.bbs_crowd$inTickOrGoTo = true;
    }

    @Inject(method = "goTo(II)V", at = @At("RETURN"))
    private void bbs_crowd$onGoTo(int from, int tick, CallbackInfo ci) {
        this.bbs_crowd$inTickOrGoTo = false;
        this.bbs_crowd$reconcileNow();
    }

    @Inject(method = "syncData", at = @At("HEAD"))
    private void bbs_crowd$onSyncDataHead(DataPath key, BaseType data, CallbackInfo ci) {
        if (this.film != null && key != null && key.size() >= 2 && "crowds".equals(key.strings.get(0))) {
            try {
                int index = Integer.parseInt(key.strings.get(1));
                Crowds crowds = mchorse.bbs_crowd.access.FilmCrowdAccess.getCrowds(this.film);
                if (crowds != null) {
                    while (crowds.getList().size() <= index) {
                        crowds.add(new Crowd(String.valueOf(crowds.getList().size())));
                    }
                }
            } catch (Exception ignored) {
            }
        }
    }

    @Inject(method = "syncData", at = @At("RETURN"))
    private void bbs_crowd$onSyncDataReturn(DataPath key, BaseType data, CallbackInfo ci) {
        this.bbs_crowd$reconcileNow();
    }

    @Inject(method = "stop", at = @At("HEAD"))
    private void bbs_crowd$onStop(CallbackInfo ci) {
        mchorse.bbs_crowd.CrowdActorContext.reconcileCallbacks.remove(this.bbs_crowd$reconcileCallback);
        if (this.world != null && this.film != null) {
            CrowdUtils.removeAllForFilm(this.world, this.film);
            this.bbs_crowd$crowds.forget();
        }
    }
}

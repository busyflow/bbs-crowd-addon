package mchorse.bbs_crowd.mixin;

import mchorse.bbs_mod.camera.Camera;
import mchorse.bbs_mod.graphics.window.Window;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.ui.film.UIFilmPreview;
import mchorse.bbs_mod.ui.film.clips.area.AreaBrush;
import mchorse.bbs_mod.ui.framework.UIContext;
import mchorse.bbs_mod.ui.utils.Area;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = UIFilmPreview.class, remap = false)
public abstract class UIFilmPreviewCrowdMixin {
    @Shadow
    public UIFilmPanel panel;

    @Inject(method = "subMouseClicked", at = @At("HEAD"), cancellable = true)
    private void bbs_crowd$onSubMouseClicked(UIContext context, CallbackInfoReturnable<Boolean> cir) {
        if (!AreaBrush.isArmed() || this.panel == null) {
            return;
        }

        UIFilmPreview preview = (UIFilmPreview) (Object) this;
        Area viewport = preview.getViewport();

        if (viewport != null && viewport.isInside(context)) {
            Camera camera = this.panel.getCamera();
            if (camera != null && AreaBrush.click(context, viewport, camera)) {
                cir.setReturnValue(true);
            }
        }
    }

    @Inject(method = "subMouseReleased", at = @At("HEAD"))
    private void bbs_crowd$onSubMouseReleased(UIContext context, CallbackInfoReturnable<Boolean> cir) {
        AreaBrush.stopPainting();
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void bbs_crowd$onRender(UIContext context, CallbackInfo ci) {
        UIFilmPreview preview = (UIFilmPreview) (Object) this;
        if (AreaBrush.isArmed() && this.panel != null) {
            Area viewport = preview.getViewport();
            if (viewport != null && viewport.isInside(context)) {
                Camera camera = this.panel.getCamera();
                if (camera != null) {
                    AreaBrush.hover(context, viewport, camera);

                    boolean left = Window.isMouseButtonPressed(GLFW.GLFW_MOUSE_BUTTON_LEFT);
                    boolean right = Window.isMouseButtonPressed(GLFW.GLFW_MOUSE_BUTTON_RIGHT);

                    if (left || right) {
                        AreaBrush.held(context, viewport, camera, right);
                    } else {
                        AreaBrush.stopPainting();
                    }
                }
            } else {
                AreaBrush.clearHover();
                AreaBrush.stopPainting();
            }
        } else {
            AreaBrush.clearHover();
        }
    }
}

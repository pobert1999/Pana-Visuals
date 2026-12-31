package fun.enoughvisuals.mixins.minecraft.client;

import fun.enoughvisuals.systems.gps.GpsSystem;
import fun.enoughvisuals.systems.graffiti.GraffitiManager;
import fun.enoughvisuals.systems.hud.ContextMenu;
import fun.enoughvisuals.systems.hud.DragAndDrop;
import fun.enoughvisuals.systems.modules.api.ModuleManager;
import fun.enoughvisuals.systems.modules.modules.client.HUD;
import fun.enoughvisuals.systems.modules.modules.utils.FastSearch;
import fun.enoughvisuals.systems.modules.modules.utils.FastSwap;
import fun.enoughvisuals.systems.modules.modules.utils.ItemSwap;
import fun.enoughvisuals.systems.modules.modules.utils.Macros;
import fun.enoughvisuals.systems.modules.modules.utils.SendCord;
import fun.enoughvisuals.systems.modules.modules.utils.SpecBind;
import fun.enoughvisuals.systems.modules.modules.visual.FreeLook;
import fun.enoughvisuals.systems.modules.modules.visual.Zoom;
import fun.enoughvisuals.systems.modules.modules.visual.WebPanels;
import fun.enoughvisuals.utils.system.BindKeyUtil;
import fun.enoughvisuals.utils.system.HudEditorInput;
import fun.enoughvisuals.utils.system.MouseButtonState;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseMixin {
    @Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void enough$onMouseButton(long window, MouseButtonInfo buttonInfo, int action, CallbackInfo ci) {
        int button = buttonInfo.button();
        MouseButtonState.setMouseButtonDown(button, action != InputConstants.RELEASE);
        Minecraft client = Minecraft.getInstance();
        if (client == null) return;

        FreeLook.handleMouseButton(button, action);

        WebPanels webPanels = WebPanels.getInstance();
        if (client.gui.screen() == null && webPanels != null
                && webPanels.handleBrowserMouseButton(button, action)) {
            ci.cancel();
            return;
        }
        if (webPanels != null && (webPanels.isAddressEditing() || webPanels.isHovering())
                && client.gui.screen() == null) {
            ci.cancel();
            return;
        }

        // HUD editor gestures are deliberately modifier-gated so normal
        // block placement, item use and hotbar interaction remain unchanged:
        // right-click a HUD widget to edit it; Shift+right-click empty space
        // to add a widget; Shift+left-drag a widget to reposition it.
        HUD hudModule = ModuleManager.getInstance().get(HUD.class);
        if (hudModule == null || !hudModule.isEnabled() || client.gui.hud.isHidden()) {
            DragAndDrop.getInstance().stopDrag();
            ContextMenu.close();
        }
        if (client.gui.screen() == null && hudModule != null && hudModule.isEnabled()
                && !client.gui.hud.isHidden()) {
            float mouseX = HudEditorInput.mouseX();
            float mouseY = HudEditorInput.mouseY();
            DragAndDrop hud = DragAndDrop.getInstance();

            if (ContextMenu.isVisible()) {
                if (action == InputConstants.PRESS && button == InputConstants.MOUSE_BUTTON_LEFT
                        && ContextMenu.mouseClicked(mouseX, mouseY, button)) {
                    ci.cancel();
                    return;
                }
                if (action == InputConstants.PRESS && button == InputConstants.MOUSE_BUTTON_RIGHT) {
                    ContextMenu.close();
                    ci.cancel();
                    return;
                }
                if (action == InputConstants.RELEASE && ContextMenu.mouseReleased(mouseX, mouseY, button)) {
                    ci.cancel();
                    return;
                }
            }

            if (action == InputConstants.PRESS) {
                hud.updateHover(mouseX, mouseY);
                if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
                    if (hud.getHovered() != null) {
                        ContextMenu.openSettings(hud.getHovered());
                        ci.cancel();
                        return;
                    }
                    boolean shiftDown = InputConstants.isKeyDown(InputConstants.KEY_LSHIFT)
                            || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
                    if (shiftDown) {
                        ContextMenu.openAdd(mouseX, mouseY);
                        ci.cancel();
                        return;
                    }
                }
                if (button == InputConstants.MOUSE_BUTTON_LEFT) {
                    boolean shiftDown = InputConstants.isKeyDown(InputConstants.KEY_LSHIFT)
                            || InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
                    if (shiftDown && hud.startDrag(mouseX, mouseY)) {
                        ci.cancel();
                        return;
                    }
                }
            } else if (action == InputConstants.RELEASE
                    && button == InputConstants.MOUSE_BUTTON_LEFT && hud.isDragging()) {
                hud.stopDrag();
                ci.cancel();
                return;
            }
        }

        if (action == InputConstants.PRESS && button == InputConstants.MOUSE_BUTTON_RIGHT
                && GraffitiManager.getInstance().deleteLookedAtOwn()) {
            ci.cancel();
            return;
        }

        int key = BindKeyUtil.mouseButtonToCode(button);
        if (GraffitiManager.getInstance().onKey(key, action)) {
            ci.cancel();
            return;
        }
        if (action != InputConstants.PRESS || client.gui.screen() != null) return;

        if (GpsSystem.getInstance().openGuiIfBound(key, client)) {
            return;
        }
        FastSearch.onKey(key);
        Macros.onKey(key);
        FastSwap.onKey(key);
        ItemSwap.onKey(key);
        SpecBind.onKey(key);
        SendCord.onKey(key);
        ModuleManager.getInstance().onKeyPress(key);
    }

    @Inject(method = "onMove", at = @At("TAIL"))
    private void enough$onMouseMove(long window, double x, double y, CallbackInfo ci) {
        HudEditorInput.updatePointer(x, y);
        Minecraft client = Minecraft.getInstance();
        if (client == null) return;
        HUD hudModule = ModuleManager.getInstance().get(HUD.class);
        DragAndDrop hud = DragAndDrop.getInstance();
        if (client.gui.screen() != null || hudModule == null || !hudModule.isEnabled()
                || client.gui.hud.isHidden()) {
            // Never leave a drag session alive while its input/render surface is unavailable.
            hud.stopDrag();
            ContextMenu.close();
            return;
        }

        float mouseX = HudEditorInput.mouseX();
        float mouseY = HudEditorInput.mouseY();
        if (ContextMenu.isVisible()) {
            if (MouseButtonState.isMouseButtonDown(InputConstants.MOUSE_BUTTON_LEFT)) {
                ContextMenu.mouseDragged(mouseX, mouseY, InputConstants.MOUSE_BUTTON_LEFT);
            }
            return;
        }

        if (hud.isDragging()) {
            if (MouseButtonState.isMouseButtonDown(InputConstants.MOUSE_BUTTON_LEFT)) {
                hud.drag(mouseX, mouseY);
            } else {
                hud.stopDrag();
            }
        } else {
            hud.updateHover(mouseX, mouseY);
        }
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void onMouseScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (client != null && client.gui.screen() == null && ContextMenu.isVisible()
                && ContextMenu.mouseScrolled(HudEditorInput.mouseX(), HudEditorInput.mouseY(), vertical)) {
            ci.cancel();
            return;
        }

        WebPanels webPanels = WebPanels.getInstance();
        if (webPanels != null && webPanels.isAddressEditing()) {
            ci.cancel();
            return;
        }
        boolean controlDown = InputConstants.isKeyDown(InputConstants.KEY_LCONTROL)
                || InputConstants.isKeyDown(InputConstants.KEY_RCONTROL);
        if (webPanels != null && webPanels.scroll(vertical, controlDown)) {
            ci.cancel();
            return;
        }

        Zoom zoom = Zoom.getInstance();

        if (zoom != null && zoom.isZoomKeyHeld()) {
            zoom.onMouseScroll(vertical);
            ci.cancel();
        }
    }
}

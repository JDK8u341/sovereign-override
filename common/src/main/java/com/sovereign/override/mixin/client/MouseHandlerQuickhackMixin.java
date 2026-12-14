package com.sovereign.override.mixin.client;

import com.sovereign.override.client.QuickhackClientController;
import com.sovereign.override.client.SovereignClientState;
import com.sovereign.override.client.SovereignKeyActions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Routes mouse wheel and mouse clicks cleanly into the Diegetic Spatial Quickhack Stack
 * while holding LEFT ALT, and triggers high-speed Vector Slash combos on left-click while Ascended.
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerQuickhackMixin {

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void sovereign$onScrollQuickhack(long window, double xOffset, double yOffset, CallbackInfo ci) {
        if (QuickhackClientController.isActive() && QuickhackClientController.handleMouseScroll(yOffset)) {
            ci.cancel();
        }
    }

    @Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
    private void sovereign$onPressQuickhackOrSlash(long window, int button, int action, int mods, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.player == null) {
            return;
        }
        if (QuickhackClientController.isActive()) {
            if (QuickhackClientController.handleMouseClick(button, action)) {
                ci.cancel();
            }
            return;
        }
        // High-speed Vector Slash combo on Left Click when Ascended & targeting a threat (doesn't block mining blocks!)
        if (button == 0 && action == 1 && SovereignClientState.isAscended()) {
            if (SovereignKeyActions.tryTriggerVectorSlash()) {
                ci.cancel();
            }
        }
    }
}

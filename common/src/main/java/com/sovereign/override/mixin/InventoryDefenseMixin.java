package com.sovereign.override.mixin;

import com.sovereign.override.core.SovereignInternalContext;
import com.sovereign.override.core.SovereignStateManager;
import com.sovereign.override.defense.CallerInspector;
import com.sovereign.override.defense.TelemetryBus;
import com.sovereign.override.defense.TelemetryType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Inventory.class, priority = 2147483000)
public abstract class InventoryDefenseMixin {
    @Shadow
    @Final
    public Player player;

    @Inject(method = "clearContent", at = @At("HEAD"), cancellable = true)
    private void sovereign$blockInventoryWipe(CallbackInfo ci) {
        if (SovereignInternalContext.isTrusted()) {
            return;
        }
        if (SovereignStateManager.isAscended(player)) {
            if (player instanceof ServerPlayer sp) {
                CallerInspector.CallerOrigin origin = CallerInspector.identifyExternalCaller();
                TelemetryBus.reportIntercept(sp, TelemetryType.BLOCKED_INVENTORY_WIPE,
                        "Inventory.clearContent()", origin, 10.0F);
            }
            ci.cancel();
        }
    }
}

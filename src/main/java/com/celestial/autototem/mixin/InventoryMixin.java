package com.celestial.autototem.mixin;

import com.celestial.autototem.CelestialAutoTotem;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.InventoryS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Detecta la respuesta del servidor a la petición de inventario. */
@Mixin(ClientPlayNetworkHandler.class)
public abstract class InventoryMixin {
    @Inject(method = "onInventory", at = @At("TAIL"))
    private void celestial$onInventory(InventoryS2CPacket packet, CallbackInfo ci) {
        if (packet.syncId() == 0 && CelestialAutoTotem.controller() != null) {
            CelestialAutoTotem.controller().onServerInventory();
        }
    }
}

package net.weavemc.mods.fireballfightutils.mixin;

import net.minecraft.client.network.handler.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.ChatMessageS2CPacket;
import net.weavemc.mods.fireballfightutils.spawnprot.SpawnProtMod;
import net.weavemc.mods.fireballfightutils.timer.TimerMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {
    @Inject(method = "handleChatMessage", at = @At("HEAD"))
    private void fireballfightutils$onChatMessage(ChatMessageS2CPacket packet, CallbackInfo ci) {
        if (packet == null || packet.getType() == 2 || packet.getMessage() == null) {
            return;
        }
        SpawnProtMod.onChatMessage(packet.getMessage().getFormattedString());
        TimerMod.onChatMessage(packet.getMessage().getString());
    }
}

package net.weavemc.mods.fireballfightutils.mixin;

import net.minecraft.client.network.handler.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.ChatMessageS2CPacket;
import net.minecraft.network.packet.s2c.play.PlayerMoveS2CPacket;
import net.weavemc.mods.fireballfightutils.spawnprot.SpawnProtMod;
import net.weavemc.mods.fireballfightutils.timer.TimerMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {
    private static final String ENSURE_ON_SAME_THREAD =
            "Lnet/minecraft/network/PacketUtils;ensureOnSameThread(Lnet/minecraft/network/packet/Packet;Lnet/minecraft/network/handler/PacketHandler;Lnet/minecraft/util/BlockableEventLoop;)V";

    @Inject(
            method = "handleChatMessage",
            at = @At(value = "INVOKE", target = ENSURE_ON_SAME_THREAD, shift = At.Shift.AFTER)
    )
    private void fireballfightutils$onChatMessage(ChatMessageS2CPacket packet, CallbackInfo ci) {
        if (packet == null || packet.getType() == 2 || packet.getMessage() == null) {
            return;
        }
        SpawnProtMod.onChatMessage(packet.getMessage().getFormattedString());
        TimerMod.onChatMessage(packet.getMessage().getString());
    }

    @Inject(
            method = "handlePlayerMove",
            at = @At(value = "INVOKE", target = ENSURE_ON_SAME_THREAD, shift = At.Shift.AFTER)
    )
    private void fireballfightutils$onPlayerMove(PlayerMoveS2CPacket packet, CallbackInfo ci) {
        TimerMod.onPostMatchTeleport();
    }
}

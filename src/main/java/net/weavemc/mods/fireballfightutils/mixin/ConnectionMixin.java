package net.weavemc.mods.fireballfightutils.mixin;

import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.packet.Packet;
import net.weavemc.mods.fireballfightutils.blockhitsound.BlockhitSoundMod;
import net.weavemc.mods.fireballfightutils.spawnprot.SpawnProtMod;
import net.weavemc.mods.fireballfightutils.timer.TimerMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public abstract class ConnectionMixin {
    @Inject(
            method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/packet/Packet;)V",
            at = @At("HEAD")
    )
    private void fireballfightutils$onChannelRead0(ChannelHandlerContext ctx, Packet<?> packet, CallbackInfo ci) {
        if (packet == null) {
            return;
        }
        BlockhitSoundMod.onPacketReceive(packet);
        SpawnProtMod.onPacketReceive(packet);
        TimerMod.onPacketReceive(packet);
    }
}

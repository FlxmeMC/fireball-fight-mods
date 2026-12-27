package net.weavemc.mods.fireballfightutils.mixin;

import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.weavemc.mods.fireballfightutils.command.ClientCommands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalClientPlayerEntity.class)
public abstract class LocalClientPlayerEntityMixin {
    @Inject(method = "sendChat", at = @At("HEAD"), cancellable = true)
    private void fireballfightutils$onSendChat(String message, CallbackInfo ci) {
        if (ClientCommands.dispatch(message)) {
            ci.cancel();
        }
    }
}

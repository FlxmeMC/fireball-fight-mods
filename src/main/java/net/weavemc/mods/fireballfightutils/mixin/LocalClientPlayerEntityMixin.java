package net.weavemc.mods.fireballfightutils.mixin;

import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.weavemc.mods.fireballfightutils.endstone.EndstoneMod;
import net.weavemc.mods.fireballfightutils.timer.TimerMod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Arrays;
import java.util.Locale;

@Mixin(LocalClientPlayerEntity.class)
public abstract class LocalClientPlayerEntityMixin {
    @Inject(method = "sendChat", at = @At("HEAD"), cancellable = true)
    private void fireballfightutils$onSendChat(String message, CallbackInfo ci) {
        if (message == null) {
            return;
        }
        String trimmed = message.trim();
        if (!trimmed.startsWith("/")) {
            return;
        }
        String[] parts = trimmed.substring(1).split("\\s+");
        if (parts.length == 0) {
            return;
        }
        String cmd = parts[0].toLowerCase(Locale.ROOT);
        String[] args = parts.length > 1 ? Arrays.copyOfRange(parts, 1, parts.length) : new String[0];

        if ("timer".equals(cmd)) {
            ci.cancel();
            TimerMod.getCommand().execute(args);
        } else if ("endstone".equals(cmd)) {
            ci.cancel();
            EndstoneMod.getCommand().execute(args);
        }
    }
}

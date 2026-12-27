package net.weavemc.mods.fireballfightutils.spawnprot;

import net.minecraft.network.packet.s2c.play.TitlesS2CPacket;
import net.minecraft.text.Text;

public final class TitlePacketHandler {
    public void onPacketReceive(TitlesS2CPacket packet, long receivedAtMs) {
        if (packet == null || packet.getType() == null) {
            return;
        }
        Text message = packet.getText();
        if (message == null) {
            return;
        }

        String text = message.getFormattedString();
        TitlesS2CPacket.Type type = packet.getType();
        if (type == TitlesS2CPacket.Type.TITLE && text.contains("YOU DIED!")) {
            SpawnProtState.onSelfDeathCanRespawn(receivedAtMs);
        } else if (type == TitlesS2CPacket.Type.SUBTITLE) {
            handleTitleSubtitle(text, receivedAtMs);
        }
    }

    public static void handleTitleSubtitle(String subtitleText) {
        handleTitleSubtitle(subtitleText, System.currentTimeMillis());
    }

    public static void handleTitleSubtitle(String subtitleText, long receivedAtMs) {
        if (subtitleText == null) {
            return;
        }
        String stripped = SpawnProtState.stripColorCodes(subtitleText);
        if (stripped.contains("Now spectating")) {
            SpawnProtState.onSelfDeathFinal(receivedAtMs);
        } else if (stripped.contains("Respawning in")) {
            SpawnProtState.onSelfDeathCanRespawn(receivedAtMs);
        }
    }
}

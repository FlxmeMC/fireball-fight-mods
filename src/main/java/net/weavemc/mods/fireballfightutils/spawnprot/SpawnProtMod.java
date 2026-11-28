package net.weavemc.mods.fireballfightutils.spawnprot;

import net.minecraft.block.Blocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.PlayerInfo;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.living.player.PlayerEntity;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.EntityEventS2CPacket;
import net.minecraft.network.packet.s2c.play.TitlesS2CPacket;
import net.minecraft.scoreboard.team.AbstractTeam;
import net.minecraft.scoreboard.team.Team;
import net.ornithemc.osl.lifecycle.api.client.MinecraftClientEvents;
import net.weavemc.mods.fireballfightutils.FireballFightConfig;
import net.weavemc.mods.fireballfightutils.servercontext.ServerContext;

import java.util.ArrayList;
import java.util.List;

public final class SpawnProtMod {
    private static final DeathChatHandler DEATH_CHAT_HANDLER = new DeathChatHandler();
    private static final TitlePacketHandler TITLE_PACKET_HANDLER = new TitlePacketHandler();
    private static ClientWorld lastWorld;

    private SpawnProtMod() {
    }

    public static void init() {
        MinecraftClientEvents.TICK_START.register(SpawnProtMod::onTickStart);
    }

    private static void onTickStart(Minecraft mc) {
        if (mc == null) {
            return;
        }
        ClientWorld currentWorld = mc.world;
        if (currentWorld != lastWorld) {
            lastWorld = currentWorld;
            SpawnProtState.onWorldChange();
        }
        if (currentWorld == null || mc.player == null) {
            return;
        }
        if (!ServerContext.isAllowed() || !FireballFightConfig.isSpawnProtEnabled()) {
            SpawnProtState.clearAll();
            return;
        }
        SpawnProtState.tick();
    }

    public static void onChatMessage(final String formattedText) {
        if (!ServerContext.isAllowed() || !FireballFightConfig.isSpawnProtEnabled()) {
            SpawnProtState.clearAll();
            return;
        }
        if (formattedText == null) {
            return;
        }
        final String playerName = localPlayerName();
        final String teamColor = localTeamColor();
        final long receivedAtMs = System.currentTimeMillis();
        runOnClientThread(new Runnable() {
            @Override
            public void run() {
                DEATH_CHAT_HANDLER.onChatMessage(
                        formattedText,
                        playerName,
                        localDisguiseNames(),
                        teamColor,
                        receivedAtMs,
                        new DeathChatHandler.PlayerLookup() {
                            @Override
                            public String colorFor(String name) {
                                return playerTeamColor(name);
                            }

                            @Override
                            public boolean isOtherPlayerInWorld(String name) {
                                return otherPlayerInWorld(name);
                            }
                        }
                );
            }
        });
    }

    public static void onPacketReceive(Packet<?> packet) {
        if (!ServerContext.isAllowed() || !FireballFightConfig.isSpawnProtEnabled()) {
            return;
        }
        if (packet instanceof TitlesS2CPacket) {
            final TitlesS2CPacket title = (TitlesS2CPacket) packet;
            final long receivedAtMs = System.currentTimeMillis();
            runOnClientThread(new Runnable() {
                @Override
                public void run() {
                    TITLE_PACKET_HANDLER.onPacketReceive(title, receivedAtMs);
                }
            });
            return;
        }
        if (packet instanceof EntityEventS2CPacket) {
            final EntityEventS2CPacket statusPacket = (EntityEventS2CPacket) packet;
            if (statusPacket.getEvent() != 2) {
                return;
            }
            final int generation = SpawnProtState.getWorldGeneration();
            final long receivedAtMs = System.currentTimeMillis();
            runOnClientThread(new Runnable() {
                @Override
                public void run() {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc == null || mc.world == null) {
                        return;
                    }
                    Entity entity = statusPacket.getEntity(mc.world);
                    if (entity instanceof PlayerEntity) {
                        SpawnProtState.endProtectionAfterHitIfGeneration(
                                generation,
                                entity.getName(),
                                localPlayerName(),
                                receivedAtMs
                        );
                    }
                }
            });
        }
    }

    private static void runOnClientThread(Runnable action) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            return;
        }
        if (mc.isOnSameThread()) {
            action.run();
        } else {
            mc.executeTask(action);
        }
    }

    private static String localPlayerName() {
        Minecraft mc = Minecraft.getInstance();
        return mc == null || mc.player == null ? null : mc.player.getName();
    }

    private static List<String> localDisguiseNames() {
        List<String> names = new ArrayList<String>();
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null || mc.getNetworkHandler() == null) {
            return names;
        }
        PlayerInfo info = mc.getNetworkHandler().getOnlinePlayer(mc.player.getUuid());
        if (info == null) {
            return names;
        }
        if (info.getProfile() != null) {
            addDisguiseName(names, info.getProfile().getName());
        }
        if (info.getDisplayName() != null) {
            String[] parts = SpawnProtState.stripColorCodes(
                    info.getDisplayName().getString()).trim().split("\\s+");
            if (parts.length > 0) {
                addDisguiseName(names, parts[parts.length - 1]);
            }
        }
        return names;
    }

    private static void addDisguiseName(List<String> names, String name) {
        if (DeathChatHandler.isPlayerName(name)) {
            names.add(name);
        }
    }

    private static boolean otherPlayerInWorld(String playerName) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.world == null || playerName == null) {
            return true;
        }
        for (PlayerEntity player : mc.world.players) {
            if (player != mc.player && playerName.equalsIgnoreCase(player.getName())) {
                return true;
            }
        }
        return false;
    }

    private static String localTeamColor() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.player == null) {
            return null;
        }
        AbstractTeam team = mc.player.getScoreboardTeam();
        String scoreboardColor = team instanceof Team
                ? DeathChatHandler.lastColorCode(((Team) team).getPrefix())
                : null;
        if (scoreboardColor != null) {
            return scoreboardColor;
        }
        String armorColor = armorTeamColor(mc.player);
        return armorColor != null ? armorColor : woolTeamColor(mc.player);
    }

    private static String playerTeamColor(String playerName) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.world == null || playerName == null) {
            return null;
        }
        for (PlayerEntity player : mc.world.players) {
            if (!playerName.equalsIgnoreCase(player.getName())) {
                continue;
            }
            AbstractTeam team = player.getScoreboardTeam();
            if (team instanceof Team) {
                String color = DeathChatHandler.lastColorCode(((Team) team).getPrefix());
                if (color != null) {
                    return color;
                }
            }
            return armorTeamColor(player);
        }
        return null;
    }

    private static String armorTeamColor(PlayerEntity player) {
        if (player == null || player.inventory == null || player.inventory.armor == null) {
            return null;
        }
        for (ItemStack stack : player.inventory.armor) {
            if (stack == null || !(stack.getItem() instanceof ArmorItem)) {
                continue;
            }
            ArmorItem armor = (ArmorItem) stack.getItem();
            if (!armor.hasColor(stack)) {
                continue;
            }
            int color = armor.getColor(stack);
            int red = (color >> 16) & 255;
            int blue = color & 255;
            if (red >= blue + 32) {
                return "c";
            }
            if (blue >= red + 32) {
                return "9";
            }
        }
        return null;
    }

    private static String woolTeamColor(PlayerEntity player) {
        if (player == null || player.inventory == null || player.inventory.items == null) {
            return null;
        }
        Item wool = Item.byBlock(Blocks.WOOL);
        for (ItemStack stack : player.inventory.items) {
            if (stack != null && stack.getItem() == wool) {
                int metadata = stack.getMetadata();
                if (metadata == 14) {
                    return "c";
                }
                if (metadata == 11) {
                    return "9";
                }
            }
        }
        return null;
    }
}

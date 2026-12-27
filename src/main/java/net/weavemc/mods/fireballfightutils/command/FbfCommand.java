package net.weavemc.mods.fireballfightutils.command;

import net.minecraft.text.Formatting;
import net.weavemc.mods.fireballfightutils.FireballFightConfig;
import net.weavemc.mods.fireballfightutils.FireballFightUtilsOrnithe;
import net.weavemc.mods.fireballfightutils.blockhitsound.BlockhitSoundMod;
import net.weavemc.mods.fireballfightutils.blockhitsound.BlockhitSounds;
import net.weavemc.mods.fireballfightutils.blockhitsound.SoundDefinition;
import net.weavemc.mods.fireballfightutils.servercontext.ServerContext;

import java.util.Locale;
import java.util.function.Consumer;

/** /fbf: every setting of the mod, usable without OneConfig and on any server. */
final class FbfCommand {
    private static final String TICK_SECONDS_RANGE = "0.05 to 10";

    private final CommandChat chat = new CommandChat(Formatting.RED, "FBF");

    void execute(String[] args) {
        if (args.length == 0) {
            sendStatus();
            return;
        }

        String[] rest = ClientCommands.tail(args);
        String section = args[0].toLowerCase(Locale.ROOT);
        switch (section) {
            case "status":
                sendStatus();
                break;
            case "sound":
                sound(rest);
                break;
            case "spawnprot":
                spawnProt(rest);
                break;
            case "timer":
                if (!applySwitch(rest, "Match Timer", FireballFightConfig::setTimerEnabled)) {
                    chat.usage("/fbf timer <on|off>");
                }
                break;
            case "endstone":
                if (!applySwitch(rest, "End Stone Glass", FireballFightConfig::setEndstoneEnabled)) {
                    chat.usage("/fbf endstone <on|off>");
                }
                break;
            case "hud":
                hud(rest);
                break;
            default:
                if (!applySwitch(args, "Fireball Fight Utils", FireballFightConfig::setModEnabled)) {
                    sendHelp();
                }
        }
    }

    private void sound(String[] args) {
        if (applySwitch(args, "Blockhit Sound", FireballFightConfig::setBlockhitSoundEnabled)) {
            return;
        }
        if (args.length == 1 && "test".equalsIgnoreCase(args[0])) {
            BlockhitSoundMod.playTestSoundUnchecked();
            return;
        }
        if (args.length == 2 && "volume".equalsIgnoreCase(args[0])) {
            Float volume = number(args[1], 0.0F, 1.0F, "0 to 1");
            if (volume != null) {
                FireballFightConfig.setBlockhitVolume(volume);
                chat.success("Blockhit volume set to " + volume + ".");
            }
            return;
        }
        if (args.length == 2 && "pitch".equalsIgnoreCase(args[0])) {
            Float pitch = number(args[1], 0.5F, 2.0F, "0.5 to 2");
            if (pitch != null) {
                FireballFightConfig.setBlockhitPitch(pitch);
                chat.success("Blockhit pitch set to " + pitch + ".");
            }
            return;
        }
        if (args.length == 2 && "set".equalsIgnoreCase(args[0])) {
            SoundDefinition sound = BlockhitSounds.resolveUserToken(args[1]);
            if (sound == null) {
                chat.error("Unknown sound '" + args[1] + "'. Try note.pling or random.orb.");
                return;
            }
            FireballFightConfig.setBlockhitSound(sound);
            BlockhitSoundMod.playTestSoundUnchecked();
            chat.success("Blockhit sound set to " + sound.soundId() + ".");
            return;
        }
        chat.usage("/fbf sound <on|off|test|set <id>|volume <0-1>|pitch <0.5-2>>");
    }

    private void spawnProt(String[] args) {
        if (applySwitch(args, "SpawnProt Timer", FireballFightConfig::setSpawnProtEnabled)) {
            return;
        }
        if (args.length == 2 && "respawn".equalsIgnoreCase(args[0])) {
            Float seconds = number(args[1], 0.05F, 10.0F, TICK_SECONDS_RANGE);
            if (seconds != null) {
                FireballFightConfig.setRespawnTicks(Math.round(seconds * 20.0F));
                chat.success("Respawn countdown set to " + seconds + "s.");
            }
            return;
        }
        if (args.length == 2 && "protection".equalsIgnoreCase(args[0])) {
            Float seconds = number(args[1], 0.05F, 10.0F, TICK_SECONDS_RANGE);
            if (seconds != null) {
                FireballFightConfig.setSpawnProtTicks(Math.round(seconds * 20.0F));
                chat.success("Spawn protection set to " + seconds + "s.");
            }
            return;
        }
        chat.usage("/fbf spawnprot <on|off|respawn <seconds>|protection <seconds>>");
    }

    private void hud(String[] args) {
        if (FireballFightUtilsOrnithe.isOneConfigHudActive()) {
            chat.error("Move and scale the HUD in the OneClient HUD editor.");
            return;
        }

        boolean timer = args.length > 0 && "timer".equalsIgnoreCase(args[0]);
        boolean spawnProt = args.length > 0 && "spawnprot".equalsIgnoreCase(args[0]);
        if (timer && args.length == 2 && "center".equalsIgnoreCase(args[1])) {
            FireballFightConfig.setTimerCentered(true);
            chat.success("Match Timer centered.");
            return;
        }
        if ((timer || spawnProt) && args.length == 3) {
            String name = timer ? "Match Timer" : "SpawnProt Timer";
            if ("scale".equalsIgnoreCase(args[1])) {
                Float scale = number(args[2], 0.25F, 4.0F, "0.25 to 4");
                if (scale != null) {
                    if (timer) {
                        FireballFightConfig.setTimerScale(scale);
                    } else {
                        FireballFightConfig.setSpawnProtScale(scale);
                    }
                    chat.success(name + " scale set to " + scale + ".");
                }
                return;
            }

            Float x = number(args[1], 0.0F, 10_000.0F, "0 or more");
            Float y = x == null ? null : number(args[2], 0.0F, 10_000.0F, "0 or more");
            if (y != null) {
                if (timer) {
                    FireballFightConfig.setTimerCentered(false);
                    FireballFightConfig.setTimerX(x);
                    FireballFightConfig.setTimerY(y);
                } else {
                    FireballFightConfig.setSpawnProtX(x);
                    FireballFightConfig.setSpawnProtY(y);
                }
                chat.success(name + " moved to " + x + ", " + y + ".");
            }
            return;
        }
        chat.usage("/fbf hud <timer|spawnprot> <<x> <y>|scale <0.25-4>>, or /fbf hud timer center");
    }

    private void sendStatus() {
        chat.info("Fireball Fight Utils: " + onOff(FireballFightConfig.isModEnabled())
                + Formatting.GRAY + (ServerContext.isAllowed() ? " (active)" : " (idle, not on Minemen Club)"));
        chat.info("Blockhit Sound: " + onOff(FireballFightConfig.isBlockhitSoundRawEnabled())
                + Formatting.GRAY + " " + FireballFightConfig.getBlockhitSoundId()
                + ", volume " + FireballFightConfig.getBlockhitVolume()
                + ", pitch " + FireballFightConfig.getBlockhitPitch());
        chat.info("End Stone Glass: " + onOff(FireballFightConfig.isEndstoneRawEnabled())
                + Formatting.GRAY + " " + FireballFightConfig.getEndstoneMode().label());
        chat.info("SpawnProt Timer: " + onOff(FireballFightConfig.isSpawnProtRawEnabled())
                + Formatting.GRAY + " respawn " + FireballFightConfig.getRespawnTicks() / 20.0F
                + "s, protection " + FireballFightConfig.getSpawnProtTicks() / 20.0F + "s");
        chat.info("Match Timer: " + onOff(FireballFightConfig.isTimerRawEnabled()));
        chat.info("Use /fbf help to change settings.");
    }

    private void sendHelp() {
        chat.info("/fbf <on|off>, /fbf status");
        chat.info("/fbf sound <on|off|test|set|volume|pitch>");
        chat.info("/fbf spawnprot <on|off|respawn|protection>");
        chat.info("/fbf timer <on|off>, /fbf hud <timer|spawnprot>");
        chat.info("/fbf endstone <on|off>, /endstone <3|5|always>");
        chat.info("/timer <start|stop|reset>");
    }

    private boolean applySwitch(String[] args, String name, Consumer<Boolean> setter) {
        Boolean enabled = args.length == 1 ? parseSwitch(args[0]) : null;
        if (enabled == null) {
            return false;
        }
        setter.accept(enabled);
        chat.info(name + ": " + onOff(enabled));
        return true;
    }

    private Float number(String raw, float min, float max, String range) {
        Float value = parseNumber(raw, min, max);
        if (value == null) {
            chat.error("Expected a number, " + range + ".");
        }
        return value;
    }

    static Boolean parseSwitch(String raw) {
        switch (raw.toLowerCase(Locale.ROOT)) {
            case "on":
            case "enable":
                return Boolean.TRUE;
            case "off":
            case "disable":
                return Boolean.FALSE;
            default:
                return null;
        }
    }

    /** Parses a finite number inside [min, max]; anything else is null. */
    static Float parseNumber(String raw, float min, float max) {
        try {
            float value = Float.parseFloat(raw);
            return value >= min && value <= max ? Float.valueOf(value) : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static String onOff(boolean enabled) {
        return enabled ? Formatting.GREEN + "on" : Formatting.RED + "off";
    }
}

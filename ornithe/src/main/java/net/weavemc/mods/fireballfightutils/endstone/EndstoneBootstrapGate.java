package net.weavemc.mods.fireballfightutils.endstone;

/** State the Block mixins read. Kept free of Minecraft classes so it is safe to load during bootstrap. */
public final class EndstoneBootstrapGate {
    public static volatile boolean active = false;
    public static volatile Object endStoneBlock = null;

    private EndstoneBootstrapGate() {
    }
}

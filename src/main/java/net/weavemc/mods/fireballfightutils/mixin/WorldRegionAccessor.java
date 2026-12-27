package net.weavemc.mods.fireballfightutils.mixin;

import net.minecraft.world.World;
import net.minecraft.world.WorldRegion;
import net.minecraft.world.chunk.WorldChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(WorldRegion.class)
public interface WorldRegionAccessor {
    @Accessor("world")
    World getWorld();

    @Accessor("chunkX")
    int getChunkX();

    @Accessor("chunkZ")
    int getChunkZ();

    @Accessor("chunks")
    WorldChunk[][] getChunks();
}

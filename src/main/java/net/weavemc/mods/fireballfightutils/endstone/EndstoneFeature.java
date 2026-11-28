package net.weavemc.mods.fireballfightutils.endstone;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.block.state.BlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.block.BlockLayer;
import net.minecraft.client.render.model.block.BakedModel;
import net.minecraft.client.render.model.block.BakedQuad;
import net.minecraft.client.render.texture.TextureAtlas;
import net.minecraft.client.render.texture.TextureAtlasSprite;
import net.minecraft.client.resource.Resource;
import net.minecraft.client.resource.model.ModelTransformations;
import net.minecraft.resource.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.minecraft.world.WorldRegion;
import net.minecraft.world.WorldView;
import net.weavemc.mods.fireballfightutils.FireballFightConfig;
import net.weavemc.mods.fireballfightutils.mixin.WorldRegionAccessor;
import net.weavemc.mods.fireballfightutils.servercontext.ServerContext;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class EndstoneFeature {
    private static final Identifier GLASS_TEXTURE = new Identifier("minecraft", "textures/blocks/glass.png");
    private static final String GLASS_SPRITE_NAME = "minecraft:blocks/glass";

    private static volatile boolean clientReady = false;

    private static final ThreadLocal<CompileContext> COMPILE_CONTEXT = new ThreadLocal<CompileContext>() {
        @Override
        protected CompileContext initialValue() {
            return new CompileContext();
        }
    };

    private static final Map<BakedModel, BakedModel> GHOST_MODEL_CACHE =
            Collections.synchronizedMap(new WeakHashMap<BakedModel, BakedModel>());

    private static volatile Boolean ghostModeCache;
    private static volatile TextureAtlasSprite cachedGlassSprite;

    private EndstoneFeature() {
    }

    public static void markClientReady() {
        clientReady = true;
        EndstoneBootstrapGate.clientReady = true;
    }

    public static boolean isClientReady() {
        return clientReady;
    }

    public static boolean isActive() {
        return clientReady && ServerContext.isAllowed() && FireballFightConfig.isEndstoneEnabled();
    }

    public static void onWorldViewQuery(WorldView world, BlockPos pos) {
        if (!clientReady || world == null || pos == null || !isActive()) {
            return;
        }
        CompileContext ctx = COMPILE_CONTEXT.get();
        if (ctx.inBedScan) {
            return;
        }
        ctx.setQuery(world, pos.getX(), pos.getY(), pos.getZ());
    }

    public static void beginArgentumSection(WorldView world, int originX, int originY, int originZ) {
        if (!clientReady) {
            return;
        }
        CompileContext ctx = COMPILE_CONTEXT.get();
        ctx.beginSection(world, originX, originY, originZ);
    }

    public static void onArgentumOriginBlock(WorldView world, int localX, int localY, int localZ) {
        if (!clientReady || world == null || !isActive()) {
            return;
        }
        CompileContext ctx = COMPILE_CONTEXT.get();
        if (ctx.inBedScan) {
            return;
        }
        int worldX = ctx.sectionOriginX + localX;
        int worldY = ctx.sectionOriginY + localY;
        int worldZ = ctx.sectionOriginZ + localZ;
        ctx.setOriginBlock(world, worldX, worldY, worldZ);
    }

    public static void onArgentumWorldBlockQuery(WorldView world, int worldX, int worldY, int worldZ) {
        if (!clientReady || world == null || !isActive()) {
            return;
        }
        CompileContext ctx = COMPILE_CONTEXT.get();
        if (ctx.inBedScan) {
            return;
        }
        ctx.setQuery(world, worldX, worldY, worldZ);
    }

    public static void restoreArgentumOriginBlock() {
        if (!clientReady) {
            return;
        }
        CompileContext ctx = COMPILE_CONTEXT.get();
        ctx.restoreOrigin();
    }

    public static void clearCompileContext() {
        if (!clientReady) {
            return;
        }
        COMPILE_CONTEXT.get().clear();
    }

    public static boolean isCurrentCompilePosGlassEndstone(Block self) {
        if (!clientReady) {
            return false;
        }
        CompileContext ctx = COMPILE_CONTEXT.get();
        if (!ctx.hasQuery || ctx.world == null) {
            return false;
        }
        if (self != Blocks.END_STONE || !isActive()) {
            return false;
        }
        return ctx.evaluateCurrentQuery();
    }

    public static boolean shouldTreatAsGlass(WorldView world, BlockPos pos) {
        if (!clientReady || world == null || pos == null || !isActive()) {
            return false;
        }
        CompileContext ctx = COMPILE_CONTEXT.get();
        if (ctx.world == world && ctx.hasCached(pos.getX(), pos.getY(), pos.getZ())) {
            return ctx.getCached(pos.getX(), pos.getY(), pos.getZ());
        }
        boolean result = evaluateTreatAsGlassUncached(ctx, world, pos);
        if (ctx.world == world) {
            ctx.putCached(pos.getX(), pos.getY(), pos.getZ(), result);
        }
        return result;
    }

    private static boolean evaluateTreatAsGlassUncached(CompileContext ctx, WorldView world, BlockPos pos) {
        EndstoneMode mode = FireballFightConfig.getEndstoneMode();
        if (!mode.requiresBedCheck()) {
            return true;
        }
        boolean prevInScan = ctx.inBedScan;
        ctx.inBedScan = true;
        try {
            WorldView searchWorld = resolveBedSearchWorld(world);
            return BedHelper.isNearBed(searchWorld, pos, mode.radius());
        } finally {
            ctx.inBedScan = prevInScan;
        }
    }

    public static boolean shouldTreatBlockAtAsGlass(WorldView world, BlockPos pos) {
        if (!clientReady || world == null || pos == null || !isActive()) {
            return false;
        }
        CompileContext ctx = COMPILE_CONTEXT.get();
        boolean prevInScan = ctx.inBedScan;
        ctx.inBedScan = true;
        BlockState state;
        try {
            state = world.getBlockState(pos);
        } finally {
            ctx.inBedScan = prevInScan;
        }
        return state != null && state.getBlock() == Blocks.END_STONE && shouldTreatAsGlass(world, pos);
    }

    public static WorldView resolveBedSearchWorld(WorldView world) {
        if (world instanceof GlassLightingBlockAccess) {
            world = ((GlassLightingBlockAccess) world).getDelegate();
        }
        if (world instanceof WorldRegion) {
            World underlying = ((WorldRegionAccessor) world).getWorld();
            if (underlying != null) {
                return underlying;
            }
        }
        return world;
    }

    public static BlockLayer getEffectiveRenderLayer() {
        return shouldRenderAsGhost() ? BlockLayer.TRANSLUCENT : BlockLayer.CUTOUT;
    }

    public static boolean shouldRenderAsGhost() {
        Minecraft mc = Minecraft.getInstance();
        TextureAtlas atlas = mc != null ? mc.getBlocksAtlas() : null;
        TextureAtlasSprite currentSprite = atlas != null ? atlas.getSprite(GLASS_SPRITE_NAME) : null;
        Boolean cached = ghostModeCache;
        if (cached != null && currentSprite == cachedGlassSprite) {
            return cached.booleanValue();
        }

        boolean ghost = detectGhostMode(mc, currentSprite);
        cachedGlassSprite = currentSprite;
        ghostModeCache = Boolean.valueOf(ghost);
        return ghost;
    }

    public static BakedModel getReplacementModel(BakedModel originalModel) {
        if (shouldRenderAsGhost()) {
            return getGhostModel(originalModel);
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getBlockRenderDispatcher() == null || mc.getBlockRenderDispatcher().getModelShaper() == null) {
            return originalModel;
        }
        BakedModel glassModel = mc.getBlockRenderDispatcher().getModelShaper().getModel(Blocks.GLASS.defaultState());
        return glassModel != null ? glassModel : originalModel;
    }

    public static BakedModel getGhostModel(BakedModel originalModel) {
        if (originalModel == null) {
            return null;
        }
        synchronized (GHOST_MODEL_CACHE) {
            BakedModel cached = GHOST_MODEL_CACHE.get(originalModel);
            if (cached != null) {
                return cached;
            }
            BakedModel created = new GhostModel(originalModel, GlassAppearance.GHOST_ALPHA);
            GHOST_MODEL_CACHE.put(originalModel, created);
            return created;
        }
    }

    public static Boolean shouldSideBeRendered(Block self, WorldView world, BlockPos neighborPos, Direction side) {
        if (!clientReady || world == null || neighborPos == null || side == null || !isActive()) {
            return null;
        }

        if (shouldTreatBlockAtAsGlass(world, neighborPos)) {
            BlockPos selfPos = neighborPos.offset(side.getOpposite());
            if (self == Blocks.END_STONE && shouldTreatAsGlass(world, selfPos)) {
                return Boolean.FALSE;
            }
            return Boolean.TRUE;
        }

        if (self == Blocks.END_STONE) {
            BlockPos selfPos = neighborPos.offset(side.getOpposite());
            if (shouldTreatAsGlass(world, selfPos)) {
                CompileContext ctx = COMPILE_CONTEXT.get();
                boolean prevInScan = ctx.inBedScan;
                ctx.inBedScan = true;
                BlockState neighborState;
                try {
                    neighborState = world.getBlockState(neighborPos);
                } finally {
                    ctx.inBedScan = prevInScan;
                }
                if (neighborState == null) {
                    return Boolean.TRUE;
                }
                Block neighborBlock = neighborState.getBlock();
                if (neighborBlock == Blocks.GLASS) {
                    return Boolean.FALSE;
                }
                return Boolean.valueOf(!neighborBlock.isSolidRender());
            }
        }

        return null;
    }

    public static void onSettingsChanged() {
        if (!clientReady) {
            return;
        }
        invalidateAppearanceCache();
        reloadRenderers();
    }

    public static void invalidateAppearanceCache() {
        ghostModeCache = null;
        cachedGlassSprite = null;
        GHOST_MODEL_CACHE.clear();
    }

    public static void reloadRenderers() {
        if (!clientReady) {
            return;
        }
        final Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            return;
        }

        Runnable reloadTask = new Runnable() {
            @Override
            public void run() {
                invalidateAppearanceCache();
                if (mc.worldRenderer != null) {
                    mc.worldRenderer.reload();
                }
            }
        };

        if (mc.isOnSameThread()) {
            reloadTask.run();
        } else {
            mc.executeTask(reloadTask);
        }
    }

    private static boolean detectGhostMode(Minecraft mc, TextureAtlasSprite sprite) {
        if (sprite != null && sprite.getFrameCount() > 0) {
            try {
                int[][] frameTextureData = sprite.getFrame(0);
                if (frameTextureData != null && frameTextureData.length > 0 && frameTextureData[0] != null) {
                    return !GlassAppearance.hasVisiblePixels(frameTextureData[0]);
                }
            } catch (Throwable ignored) {
            }
        }

        if (mc == null || mc.getResourceManager() == null) {
            return false;
        }

        try {
            Resource resource = mc.getResourceManager().getResource(GLASS_TEXTURE);
            try (InputStream stream = resource.asStream()) {
                BufferedImage image = ImageIO.read(stream);
                return !GlassAppearance.hasVisiblePixels(image);
            }
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static final class CompileContext {
        private static final int CACHE_SIZE = 8000;

        WorldView world;
        int sectionOriginX;
        int sectionOriginY;
        int sectionOriginZ;
        boolean hasSectionOrigin;

        int originBlockX;
        int originBlockY;
        int originBlockZ;
        boolean hasOriginBlock;

        int queryX;
        int queryY;
        int queryZ;
        boolean hasQuery;

        boolean inBedScan;
        final BlockPos.Mutable scratchPos = new BlockPos.Mutable();

        private final byte[] sectionCache = new byte[CACHE_SIZE];
        private int lastSingleX = Integer.MIN_VALUE;
        private int lastSingleY = Integer.MIN_VALUE;
        private int lastSingleZ = Integer.MIN_VALUE;
        private byte lastSingleResult = 0;

        void beginSection(WorldView world, int originX, int originY, int originZ) {
            this.world = world;
            this.sectionOriginX = originX;
            this.sectionOriginY = originY;
            this.sectionOriginZ = originZ;
            this.hasSectionOrigin = true;
            this.hasOriginBlock = false;
            this.hasQuery = false;
            this.lastSingleResult = 0;
            java.util.Arrays.fill(this.sectionCache, (byte) 0);
        }

        void setOriginBlock(WorldView world, int x, int y, int z) {
            if (this.world != world) {
                this.world = world;
                this.lastSingleResult = 0;
            }
            this.originBlockX = x;
            this.originBlockY = y;
            this.originBlockZ = z;
            this.hasOriginBlock = true;
            this.queryX = x;
            this.queryY = y;
            this.queryZ = z;
            this.hasQuery = true;
        }

        void setQuery(WorldView world, int x, int y, int z) {
            if (this.world != world) {
                this.world = world;
                this.hasSectionOrigin = false;
                this.lastSingleResult = 0;
            }
            this.queryX = x;
            this.queryY = y;
            this.queryZ = z;
            this.hasQuery = true;
        }

        void restoreOrigin() {
            if (this.hasOriginBlock) {
                this.queryX = this.originBlockX;
                this.queryY = this.originBlockY;
                this.queryZ = this.originBlockZ;
                this.hasQuery = true;
            }
        }

        void clear() {
            this.world = null;
            this.hasSectionOrigin = false;
            this.hasOriginBlock = false;
            this.hasQuery = false;
            this.inBedScan = false;
            this.lastSingleResult = 0;
        }

        boolean evaluateCurrentQuery() {
            if (hasCached(queryX, queryY, queryZ)) {
                return getCached(queryX, queryY, queryZ);
            }
            boolean prevInScan = this.inBedScan;
            this.inBedScan = true;
            BlockState state;
            try {
                scratchPos.set(queryX, queryY, queryZ);
                state = world.getBlockState(scratchPos);
            } finally {
                this.inBedScan = prevInScan;
            }
            boolean isGlass = state != null
                    && state.getBlock() == Blocks.END_STONE
                    && evaluateTreatAsGlassUncached(this, world, scratchPos);
            putCached(queryX, queryY, queryZ, isGlass);
            return isGlass;
        }

        private int sectionCacheIndex(int x, int y, int z) {
            if (!hasSectionOrigin) {
                return -1;
            }
            int lx = x - sectionOriginX + 2;
            int ly = y - sectionOriginY + 2;
            int lz = z - sectionOriginZ + 2;
            if ((lx | ly | lz) < 0 || lx >= 20 || ly >= 20 || lz >= 20) {
                return -1;
            }
            return (ly * 20 + lz) * 20 + lx;
        }

        boolean hasCached(int x, int y, int z) {
            int idx = sectionCacheIndex(x, y, z);
            if (idx >= 0) {
                return sectionCache[idx] != 0;
            }
            return lastSingleResult != 0 && x == lastSingleX && y == lastSingleY && z == lastSingleZ;
        }

        boolean getCached(int x, int y, int z) {
            int idx = sectionCacheIndex(x, y, z);
            if (idx >= 0) {
                return sectionCache[idx] == 2;
            }
            return lastSingleResult == 2;
        }

        void putCached(int x, int y, int z, boolean value) {
            byte encoded = (byte) (value ? 2 : 1);
            int idx = sectionCacheIndex(x, y, z);
            if (idx >= 0) {
                sectionCache[idx] = encoded;
            }
            lastSingleX = x;
            lastSingleY = y;
            lastSingleZ = z;
            lastSingleResult = encoded;
        }
    }

    private static final class GhostModel implements BakedModel {
        private final BakedModel delegate;
        private final Map<Direction, List<BakedQuad>> faceQuads;
        private final List<BakedQuad> generalQuads;

        GhostModel(BakedModel delegate, int alpha) {
            this.delegate = delegate;
            this.faceQuads = new EnumMap<Direction, List<BakedQuad>>(Direction.class);
            for (Direction facing : Direction.values()) {
                this.faceQuads.put(facing, transformQuads(delegate.getQuads(facing), alpha));
            }
            this.generalQuads = transformQuads(delegate.getQuads(), alpha);
        }

        private static List<BakedQuad> transformQuads(List<BakedQuad> source, int alpha) {
            if (source == null || source.isEmpty()) {
                return Collections.emptyList();
            }

            List<BakedQuad> result = new ArrayList<BakedQuad>(source.size());
            for (BakedQuad quad : source) {
                if (quad == null) {
                    continue;
                }
                int[] vertices = GlassAppearance.applyVertexAlpha(quad.getVertices(), alpha);
                result.add(new BakedQuad(vertices, quad.getTintIndex(), quad.getFace()));
            }
            return Collections.unmodifiableList(result);
        }

        @Override
        public List<BakedQuad> getQuads(Direction side) {
            if (side == null) {
                return generalQuads;
            }
            List<BakedQuad> quads = faceQuads.get(side);
            return quads != null ? quads : Collections.<BakedQuad>emptyList();
        }

        @Override
        public List<BakedQuad> getQuads() {
            return generalQuads;
        }

        @Override
        public boolean useAmbientOcclusion() {
            return false;
        }

        @Override
        public boolean isGui3d() {
            return delegate.isGui3d();
        }

        @Override
        public boolean isCustomRenderer() {
            return delegate.isCustomRenderer();
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return delegate.getParticleIcon();
        }

        @Override
        public ModelTransformations getTransformations() {
            return delegate.getTransformations();
        }
    }
}

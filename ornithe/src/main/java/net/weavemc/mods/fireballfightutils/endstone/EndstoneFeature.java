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
import net.minecraft.client.resource.manager.ReloadableResourceManager;
import net.minecraft.client.resource.manager.ResourceManager;
import net.minecraft.client.resource.manager.ResourceReloadListener;
import net.minecraft.client.resource.model.ModelTransformations;
import net.minecraft.resource.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.WorldView;
import net.weavemc.mods.fireballfightutils.FireballFightConfig;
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
    private static volatile boolean resourceReloadListenerRegistered = false;
    private static volatile int settingsGeneration = 0;

    private static final ThreadLocal<CompileContext> COMPILE_CONTEXT = new ThreadLocal<CompileContext>() {
        @Override
        protected CompileContext initialValue() {
            return new CompileContext();
        }
    };

    private static final Map<BakedModel, BakedModel> GHOST_MODEL_CACHE =
            Collections.synchronizedMap(new WeakHashMap<BakedModel, BakedModel>());

    private static volatile boolean ghostMode = false;
    private static volatile BlockLayer effectiveRenderLayer = BlockLayer.CUTOUT;
    private static volatile BakedModel cachedGlassModel;
    private static volatile BakedModel lastGhostSource;
    private static volatile BakedModel lastGhostModel;

    private EndstoneFeature() {
    }

    public static void markClientReady() {
        clientReady = true;
        refreshActiveState();
    }

    public static void onClientReady(Minecraft mc) {
        ensureBootstrapCachesInitialized();
        ensureResourceReloadListenerRegistered(mc);
        refreshActiveState();
    }

    public static void ensureResourceReloadListenerRegistered(Minecraft mc) {
        if (resourceReloadListenerRegistered || mc == null || !mc.isOnSameThread()) {
            return;
        }
        ResourceManager manager = mc.getResourceManager();
        if (manager instanceof ReloadableResourceManager) {
            resourceReloadListenerRegistered = true;
            ((ReloadableResourceManager) manager).addListener(new ResourceReloadListener() {
                @Override
                public void reload(ResourceManager resourceManager) {
                    refreshAppearanceOnClientThread(Minecraft.getInstance());
                }
            });
        } else if (manager != null) {
            resourceReloadListenerRegistered = true;
            refreshAppearanceOnClientThread(mc);
        }
    }

    public static void refreshActiveState() {
        boolean shouldBeActive = clientReady && FireballFightConfig.isEndstoneEnabled() && ServerContext.isAllowed();
        if (shouldBeActive && EndstoneBootstrapGate.endStoneBlock == null) {
            ensureBootstrapCachesInitialized();
        }
        EndstoneBootstrapGate.active = shouldBeActive && EndstoneBootstrapGate.endStoneBlock != null;
    }

    private static void ensureBootstrapCachesInitialized() {
        if (EndstoneBootstrapGate.endStoneBlock == null && Blocks.END_STONE != null) {
            EndstoneBootstrapGate.endStoneBlock = Blocks.END_STONE;
        }
        BedHelper.initBedBlockId();
    }

    public static void beginVanillaSection(int originX, int originY, int originZ) {
        if (!EndstoneBootstrapGate.active) {
            clearCompileContextIfNeeded();
            return;
        }
        COMPILE_CONTEXT.get().beginVanillaSection(originX, originY, originZ);
    }

    public static void onWorldViewEndStoneQuery(WorldView world, BlockPos pos) {
        if (!EndstoneBootstrapGate.active || world == null || pos == null) {
            return;
        }
        CompileContext ctx = COMPILE_CONTEXT.get();
        if (ctx.inBedScan) {
            return;
        }
        ctx.setQuery(world, pos.getX(), pos.getY(), pos.getZ(), true);
    }

    public static void onWorldViewNonEndStoneQuery(WorldView world) {
        if (!EndstoneBootstrapGate.active) {
            return;
        }
        CompileContext ctx = COMPILE_CONTEXT.get();
        if (ctx.inBedScan) {
            return;
        }
        ctx.setNonEndStoneQuery(world);
    }

    public static void beginArgentumSection(WorldView world, int originX, int originY, int originZ) {
        if (!EndstoneBootstrapGate.active || world == null) {
            clearCompileContextIfNeeded();
            return;
        }
        COMPILE_CONTEXT.get().beginArgentumSection(world, originX, originY, originZ);
    }

    public static void onArgentumOriginBlock(WorldView world, int localX, int localY, int localZ) {
        if (!EndstoneBootstrapGate.active || world == null) {
            return;
        }
        CompileContext ctx = COMPILE_CONTEXT.get();
        if (ctx.inBedScan) {
            return;
        }
        int worldX = ctx.sectionOriginX + localX;
        int worldY = ctx.sectionOriginY + localY;
        int worldZ = ctx.sectionOriginZ + localZ;
        ctx.setOriginBlockUnknown(world, worldX, worldY, worldZ);
    }

    public static void onArgentumOriginBlock(WorldView world, int localX, int localY, int localZ, boolean isEndStone) {
        if (!EndstoneBootstrapGate.active || world == null) {
            return;
        }
        CompileContext ctx = COMPILE_CONTEXT.get();
        if (ctx.inBedScan) {
            return;
        }
        if (isEndStone) {
            int worldX = ctx.sectionOriginX + localX;
            int worldY = ctx.sectionOriginY + localY;
            int worldZ = ctx.sectionOriginZ + localZ;
            ctx.setOriginBlock(world, worldX, worldY, worldZ, true);
        } else {
            ctx.setOriginBlock(world, 0, 0, 0, false);
        }
    }

    public static void onArgentumWorldBlockQuery(WorldView world, int worldX, int worldY, int worldZ) {
        if (!EndstoneBootstrapGate.active || world == null) {
            return;
        }
        CompileContext ctx = COMPILE_CONTEXT.get();
        if (ctx.inBedScan) {
            return;
        }
        ctx.setQueryUnknown(world, worldX, worldY, worldZ);
    }

    public static void onArgentumWorldBlockQuery(WorldView world, int worldX, int worldY, int worldZ, boolean isEndStone) {
        if (!EndstoneBootstrapGate.active || world == null) {
            return;
        }
        CompileContext ctx = COMPILE_CONTEXT.get();
        if (ctx.inBedScan) {
            return;
        }
        if (isEndStone) {
            ctx.setQuery(world, worldX, worldY, worldZ, true);
        } else {
            ctx.setNonEndStoneQuery(world);
        }
    }

    public static void restoreArgentumOriginBlock() {
        if (!EndstoneBootstrapGate.active) {
            return;
        }
        CompileContext ctx = COMPILE_CONTEXT.get();
        ctx.restoreOrigin();
    }

    public static void clearCompileContextIfNeeded() {
        if (!clientReady) {
            return;
        }
        CompileContext ctx = COMPILE_CONTEXT.get();
        if (ctx.dirty) {
            ctx.clear();
        }
    }

    public static boolean isCurrentCompilePosGlassEndstone() {
        if (!EndstoneBootstrapGate.active) {
            return false;
        }
        CompileContext ctx = COMPILE_CONTEXT.get();
        if (ctx.inBedScan || !ctx.hasEndStoneQuery || ctx.world == null) {
            return false;
        }
        return ctx.evaluateCurrentQuery();
    }

    public static boolean shouldTreatAsGlass(WorldView world, BlockPos pos) {
        if (!EndstoneBootstrapGate.active || world == null || pos == null) {
            return false;
        }
        return shouldTreatAsGlassInternal(COMPILE_CONTEXT.get(), world, pos.getX(), pos.getY(), pos.getZ());
    }

    private static boolean shouldTreatAsGlassInternal(CompileContext ctx, WorldView world, int x, int y, int z) {
        EndstoneMode mode = FireballFightConfig.getEndstoneMode();
        if (!mode.requiresBedCheck()) {
            return true;
        }

        int radius = mode.radius();
        int gen = settingsGeneration;

        if (ctx.awaitingSectionWorld) {
            ctx.world = world;
            ctx.awaitingSectionWorld = false;
            ctx.dirty = true;
        }

        boolean sameWorld = ctx.world == world;
        if (sameWorld && ctx.lastSingleValid && ctx.lastSingleGen == gen
                && ctx.lastSingleX == x && ctx.lastSingleY == y && ctx.lastSingleZ == z) {
            return ctx.lastSingleResult;
        }

        boolean result;
        if (sameWorld && ctx.hasSectionOrigin && ctx.isWithinSectionQueryBounds(x, y, z)) {
            if (!ctx.bedIndex.coversQuery(x, y, z, radius)) {
                boolean prevInScan = ctx.inBedScan;
                ctx.inBedScan = true;
                try {
                    ctx.bedIndex.scanWorldView(
                            world,
                            ctx.sectionOriginX,
                            ctx.sectionOriginY,
                            ctx.sectionOriginZ,
                            radius,
                            ctx.scratchPos
                    );
                } finally {
                    ctx.inBedScan = prevInScan;
                }
            }
            result = ctx.bedIndex.isNearBed(x, y, z, radius);
        } else {
            boolean prevInScan = ctx.inBedScan;
            ctx.inBedScan = true;
            try {
                result = BedHelper.isNearBed(world, x, y, z, radius, ctx.scratchPos);
            } finally {
                ctx.inBedScan = prevInScan;
            }
        }

        if (sameWorld) {
            ctx.lastSingleX = x;
            ctx.lastSingleY = y;
            ctx.lastSingleZ = z;
            ctx.lastSingleGen = gen;
            ctx.lastSingleResult = result;
            ctx.lastSingleValid = true;
        }
        return result;
    }

    public static BlockLayer getEffectiveRenderLayer() {
        return effectiveRenderLayer;
    }

    public static BakedModel getReplacementModel(BakedModel originalModel) {
        if (ghostMode) {
            return getGhostModel(originalModel);
        }
        BakedModel glassModel = cachedGlassModel;
        if (glassModel != null) {
            return glassModel;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getBlockRenderDispatcher() == null || mc.getBlockRenderDispatcher().getModelShaper() == null) {
            return originalModel;
        }
        glassModel = mc.getBlockRenderDispatcher().getModelShaper().getModel(Blocks.GLASS.defaultState());
        if (glassModel != null) {
            cachedGlassModel = glassModel;
            return glassModel;
        }
        return originalModel;
    }

    public static BakedModel getGhostModel(BakedModel originalModel) {
        if (originalModel == null) {
            return null;
        }
        if (originalModel == lastGhostSource) {
            BakedModel fast = lastGhostModel;
            if (fast != null) {
                return fast;
            }
        }
        synchronized (GHOST_MODEL_CACHE) {
            BakedModel cached = GHOST_MODEL_CACHE.get(originalModel);
            if (cached == null) {
                cached = new GhostModel(originalModel, GlassAppearance.GHOST_ALPHA);
                GHOST_MODEL_CACHE.put(originalModel, cached);
            }
            lastGhostModel = cached;
            lastGhostSource = originalModel;
            return cached;
        }
    }

    /**
     * Returns 0 to defer to vanilla, 1 to force render (true), or -1 to force cull (false).
     * Avoids BlockPos.offset allocations, Boolean boxing, and duplicate getBlockState calls.
     */
    public static int shouldSideBeRenderedCode(Block self, WorldView world, BlockPos neighborPos, Direction side) {
        if (!EndstoneBootstrapGate.active || world == null || neighborPos == null || side == null) {
            return 0;
        }

        Object endStone = EndstoneBootstrapGate.endStoneBlock;
        CompileContext ctx = COMPILE_CONTEXT.get();

        int nx = neighborPos.getX();
        int ny = neighborPos.getY();
        int nz = neighborPos.getZ();

        // Fast reject: if we already scanned this section's beds and found none,
        // neither neighborPos nor selfPos can be treated as glass.
        EndstoneMode mode = FireballFightConfig.getEndstoneMode();
        if (mode.requiresBedCheck()
                && ctx.world == world
                && ctx.bedIndex.isScanned()
                && ctx.bedIndex.getBedCount() == 0) {
            int radius = mode.radius();
            int sx = nx - side.getOffsetX();
            int sy = ny - side.getOffsetY();
            int sz = nz - side.getOffsetZ();
            if (ctx.bedIndex.coversQuery(nx, ny, nz, radius) && ctx.bedIndex.coversQuery(sx, sy, sz, radius)) {
                return 0;
            }
        }

        boolean prevInScan = ctx.inBedScan;
        ctx.inBedScan = true;
        BlockState neighborState;
        try {
            neighborState = world.getBlockState(neighborPos);
        } finally {
            ctx.inBedScan = prevInScan;
        }

        Block neighborBlock = neighborState != null ? neighborState.getBlock() : null;
        boolean neighborIsEndStone = neighborBlock == endStone;
        boolean selfIsEndStone = self == endStone;

        if (!neighborIsEndStone && !selfIsEndStone) {
            return 0;
        }

        if (neighborIsEndStone && shouldTreatAsGlassInternal(ctx, world, nx, ny, nz)) {
            if (selfIsEndStone) {
                int sx = nx - side.getOffsetX();
                int sy = ny - side.getOffsetY();
                int sz = nz - side.getOffsetZ();
                if (shouldTreatAsGlassInternal(ctx, world, sx, sy, sz)) {
                    return -1;
                }
            }
            return 1;
        }

        if (selfIsEndStone) {
            int sx = nx - side.getOffsetX();
            int sy = ny - side.getOffsetY();
            int sz = nz - side.getOffsetZ();
            if (shouldTreatAsGlassInternal(ctx, world, sx, sy, sz)) {
                if (neighborBlock == null) {
                    return 1;
                }
                if (neighborBlock == Blocks.GLASS || neighborIsEndStone) {
                    return -1;
                }
                return neighborBlock.isSolidRender() ? -1 : 1;
            }
        }

        return 0;
    }

    public static void onSettingsChanged() {
        settingsGeneration++;
        boolean wasActive = EndstoneBootstrapGate.active;
        refreshActiveState();
        boolean nowActive = EndstoneBootstrapGate.active;
        if (!clientReady) {
            return;
        }
        if (wasActive || nowActive) {
            reloadRenderers();
        }
    }

    public static void invalidateAppearanceCache() {
        lastGhostSource = null;
        lastGhostModel = null;
        cachedGlassModel = null;
        GHOST_MODEL_CACHE.clear();
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.isOnSameThread()) {
            refreshAppearanceOnClientThread(mc);
        }
    }

    public static void refreshAppearanceOnClientThread(Minecraft mc) {
        if (mc == null || !mc.isOnSameThread()) {
            return;
        }
        TextureAtlas atlas = mc.getBlocksAtlas();
        TextureAtlasSprite sprite = atlas != null ? atlas.getSprite(GLASS_SPRITE_NAME) : null;
        boolean ghost = detectGhostMode(mc, sprite);

        lastGhostSource = null;
        lastGhostModel = null;
        GHOST_MODEL_CACHE.clear();

        ghostMode = ghost;
        effectiveRenderLayer = ghost ? BlockLayer.TRANSLUCENT : BlockLayer.CUTOUT;

        BakedModel glassModel = null;
        if (Blocks.GLASS != null
                && mc.getBlockRenderDispatcher() != null
                && mc.getBlockRenderDispatcher().getModelShaper() != null) {
            glassModel = mc.getBlockRenderDispatcher().getModelShaper().getModel(Blocks.GLASS.defaultState());
        }
        cachedGlassModel = glassModel;
    }

    public static void reloadRenderers() {
        if (!clientReady) {
            return;
        }
        settingsGeneration++;
        final Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            return;
        }

        Runnable reloadTask = new Runnable() {
            @Override
            public void run() {
                refreshAppearanceOnClientThread(mc);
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
        WorldView world;
        boolean awaitingSectionWorld;

        int sectionOriginX;
        int sectionOriginY;
        int sectionOriginZ;
        boolean hasSectionOrigin;

        int originBlockX;
        int originBlockY;
        int originBlockZ;
        boolean hasOriginBlock;
        boolean originIsEndStone;
        boolean originNeedsVerify;

        int queryX;
        int queryY;
        int queryZ;
        boolean hasEndStoneQuery;
        boolean queryNeedsVerify;

        boolean inBedScan;
        boolean dirty;

        final BlockPos.Mutable scratchPos = new BlockPos.Mutable();
        final SectionBedIndex bedIndex = new SectionBedIndex();

        int lastSingleX;
        int lastSingleY;
        int lastSingleZ;
        int lastSingleGen;
        boolean lastSingleValid;
        boolean lastSingleResult;

        void beginVanillaSection(int originX, int originY, int originZ) {
            this.world = null;
            this.awaitingSectionWorld = true;
            this.sectionOriginX = originX;
            this.sectionOriginY = originY;
            this.sectionOriginZ = originZ;
            this.hasSectionOrigin = true;
            this.hasOriginBlock = false;
            this.originIsEndStone = false;
            this.originNeedsVerify = false;
            this.hasEndStoneQuery = false;
            this.queryNeedsVerify = false;
            this.inBedScan = false;
            this.lastSingleValid = false;
            this.bedIndex.reset();
            this.dirty = true;
        }

        void beginArgentumSection(WorldView world, int originX, int originY, int originZ) {
            this.world = world;
            this.awaitingSectionWorld = false;
            this.sectionOriginX = originX;
            this.sectionOriginY = originY;
            this.sectionOriginZ = originZ;
            this.hasSectionOrigin = true;
            this.hasOriginBlock = false;
            this.originIsEndStone = false;
            this.originNeedsVerify = false;
            this.hasEndStoneQuery = false;
            this.queryNeedsVerify = false;
            this.inBedScan = false;
            this.lastSingleValid = false;
            this.bedIndex.reset();
            this.dirty = true;
        }

        void bindWorld(WorldView world) {
            if (this.awaitingSectionWorld) {
                this.world = world;
                this.awaitingSectionWorld = false;
            } else if (this.world != world) {
                this.world = world;
                this.hasSectionOrigin = false;
                this.lastSingleValid = false;
                this.bedIndex.reset();
            }
        }

        void setOriginBlock(WorldView world, int x, int y, int z, boolean isEndStone) {
            bindWorld(world);
            this.hasOriginBlock = true;
            this.originIsEndStone = isEndStone;
            this.originNeedsVerify = false;
            this.hasEndStoneQuery = isEndStone;
            this.queryNeedsVerify = false;
            if (isEndStone) {
                this.originBlockX = x;
                this.originBlockY = y;
                this.originBlockZ = z;
                this.queryX = x;
                this.queryY = y;
                this.queryZ = z;
            }
            this.dirty = true;
        }

        void setOriginBlockUnknown(WorldView world, int x, int y, int z) {
            bindWorld(world);
            this.originBlockX = x;
            this.originBlockY = y;
            this.originBlockZ = z;
            this.hasOriginBlock = true;
            this.originIsEndStone = true;
            this.originNeedsVerify = true;
            this.queryX = x;
            this.queryY = y;
            this.queryZ = z;
            this.hasEndStoneQuery = true;
            this.queryNeedsVerify = true;
            this.dirty = true;
        }

        void setQuery(WorldView world, int x, int y, int z, boolean isEndStone) {
            bindWorld(world);
            this.hasEndStoneQuery = isEndStone;
            this.queryNeedsVerify = false;
            if (isEndStone) {
                this.queryX = x;
                this.queryY = y;
                this.queryZ = z;
            }
            this.dirty = true;
        }

        void setQueryUnknown(WorldView world, int x, int y, int z) {
            bindWorld(world);
            this.queryX = x;
            this.queryY = y;
            this.queryZ = z;
            this.hasEndStoneQuery = true;
            this.queryNeedsVerify = true;
            this.dirty = true;
        }

        void setNonEndStoneQuery(WorldView world) {
            if (world != null && this.awaitingSectionWorld) {
                this.world = world;
                this.awaitingSectionWorld = false;
                this.dirty = true;
            }
            if (this.hasEndStoneQuery) {
                this.hasEndStoneQuery = false;
                this.queryNeedsVerify = false;
            }
        }

        void restoreOrigin() {
            if (this.hasOriginBlock) {
                this.hasEndStoneQuery = this.originIsEndStone;
                this.queryNeedsVerify = this.originNeedsVerify;
                if (this.originIsEndStone) {
                    this.queryX = this.originBlockX;
                    this.queryY = this.originBlockY;
                    this.queryZ = this.originBlockZ;
                }
            }
        }

        void clear() {
            this.world = null;
            this.awaitingSectionWorld = false;
            this.hasSectionOrigin = false;
            this.hasOriginBlock = false;
            this.originIsEndStone = false;
            this.originNeedsVerify = false;
            this.hasEndStoneQuery = false;
            this.queryNeedsVerify = false;
            this.inBedScan = false;
            this.lastSingleValid = false;
            this.bedIndex.reset();
            this.dirty = false;
        }

        boolean isWithinSectionQueryBounds(int x, int y, int z) {
            return x >= sectionOriginX - SectionBedIndex.QUERY_MARGIN
                    && x <= sectionOriginX + 15 + SectionBedIndex.QUERY_MARGIN
                    && y >= sectionOriginY - SectionBedIndex.QUERY_MARGIN
                    && y <= sectionOriginY + 15 + SectionBedIndex.QUERY_MARGIN
                    && z >= sectionOriginZ - SectionBedIndex.QUERY_MARGIN
                    && z <= sectionOriginZ + 15 + SectionBedIndex.QUERY_MARGIN;
        }

        boolean evaluateCurrentQuery() {
            if (queryNeedsVerify) {
                boolean prevInScan = this.inBedScan;
                this.inBedScan = true;
                BlockState state;
                try {
                    scratchPos.set(queryX, queryY, queryZ);
                    state = world.getBlockState(scratchPos);
                } finally {
                    this.inBedScan = prevInScan;
                }
                if (state == null || state.getBlock() != EndstoneBootstrapGate.endStoneBlock) {
                    this.hasEndStoneQuery = false;
                    this.queryNeedsVerify = false;
                    return false;
                }
                this.queryNeedsVerify = false;
            }
            return shouldTreatAsGlassInternal(this, world, queryX, queryY, queryZ);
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

package com.yashjit.scarlet.client.entity;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.pipeline.MainTarget;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.systems.RenderSystem;
import com.yashjit.scarlet.magic.RoadPortal;
import com.yashjit.scarlet.magic.WiccanMagic;
import com.yashjit.scarlet.mixin.client.*;
import com.yashjit.scarlet.network.RoadPortalPayload;
import com.yashjit.scarlet.platform.Services;
import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.ArrayList;
import java.util.Set;
import net.minecraft.world.entity.Entity;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.DataLayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/** A second client level, with its own chunks, light engine, visibility graph and compiled terrain. */
public final class RoadPortalView {
    private static RoadPortalPayload link;
    private static ClientLevel local, remote;
    private static LevelExtractor extractor;
    private static LevelRenderer renderer;
    private static final LevelRenderState state = new LevelRenderState();
    private static final PortalCamera camera = new PortalCamera();
    private static RenderTarget target;
    private static ProjectionMatrixBuffer projectionBuffer;
    private static FogRenderer fog;
    private static net.minecraft.client.renderer.GlobalSettingsUniform globals;
    private static boolean acknowledged, crossing, rendering, drawn;
    private static boolean warm;
    private static final Set<ChunkPos> received = new HashSet<>();
    private static long visibleSince;
    private static long localTimeAtOpen;
    private static com.yashjit.scarlet.magic.RoadThreshold threshold;

    public static void passage(RoadPortalPayload.Passage message) {
        var player = Minecraft.getInstance().player;
        if (link == null || !link.link().equals(message.link()) || player == null || player.level() != local || inside()) return;
        if (!message.available()) { resetThreshold(); return; }
        if (threshold == null) threshold = new com.yashjit.scarlet.magic.RoadThreshold(local,link.source(),remote,link.landing(),link.hatchYaw());
        com.yashjit.scarlet.magic.RoadThreshold.set(player,threshold);
        threshold.track(player,link.hatchYaw());
    }
    private static net.minecraft.world.entity.PositionMoveRotation arrival;
    private static ClientLevel promoted;
    private static LevelRenderer originalRenderer;
    private static LevelExtractor originalExtractor;

    public static void open(RoadPortalPayload packet) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || packet.destination().dimension() == mc.level.dimension()) return;
        var info = packet.destination();
        boolean sameView = local == mc.level && remote != null && remote.dimension() == info.dimension() && link != null
                && link.source().equals(packet.source()) && link.landing().equals(packet.landing())
                && link.hatchYaw() == packet.hatchYaw();
        warm &= sameView;
        if (!sameView) resetThreshold();
        link = packet;
        received.clear();
        arrival = null;
        acknowledged = crossing = drawn = false;
        local = mc.level;
        if (renderer == null) {
            originalRenderer = mc.levelRenderer;
            originalExtractor = mc.levelExtractor;
            renderer = new LevelRenderer(mc.getEntityRenderDispatcher(), mc.getBlockEntityRenderDispatcher(),
                    mc.getModelManager(), mc.getTextureManager(), mc.getAtlasManager(), mc.getShaderManager(), mc.gameRenderer,
                    mc.getWindow().getWidth(), mc.getWindow().getHeight());
            extractor = new LevelExtractor(mc, state, renderer);
            bind(renderer, extractor, state);
        }
        if (remote == null || remote.dimension() != info.dimension()) {
            var data = new ClientLevel.ClientLevelData(mc.level.getDifficulty(), mc.level.getLevelData().isHardcore(), info.isFlat());
            remote = new ClientLevel(mc.getConnection(), data, info.dimension(), info.dimensionType(),
                    mc.options.getEffectiveRenderDistance(), RoadPortal.RADIUS, extractor, info.isDebug(), info.seed(), info.seaLevel());
            extractor.setLevel(remote);
        }
        var center = ChunkPos.containing(remoteTop());
        remote.getChunkSource().updateViewCenter(center.x(), center.z());
        remote.getChunkSource().updateViewRadius(RoadPortal.RADIUS);
        localTimeAtOpen = local.getGameTime();
        remote.getLevelData().setGameTime(packet.time());
    }

    private static void bind(LevelRenderer r, LevelExtractor e, LevelRenderState s) {
        ((RoadRendererAccess)r).scarlet$state(s);
        ((RoadExtractorAccess)e).scarlet$state(s);
        // Vanilla's sky renderer captures the render target when it is constructed.
        ((RoadExtractorAccess)e).scarlet$resetSky(true);
    }

    static boolean inside() { return local.dimension() == WiccanMagic.ROAD; }
    static BlockPos localTop() { return inside() ? link.landing() : link.source(); }
    private static BlockPos remoteTop() { return inside() ? link.source() : link.landing(); }
    static float angle() { return link.hatchYaw()+90; }
    static float visibleOpening(com.yashjit.scarlet.magic.RoadHatch hatch, float partialTick) {
        float opening = hatch.openAmount(partialTick);
        if (opening == 0 || hatch.level() != Minecraft.getInstance().level || hatch.isLandingFrame()) return opening;
        if (!warm || link == null || local != hatch.level() || !hatch.blockPosition().equals(link.source())) return 0;
        return Math.min(opening,Math.clamp((local.getGameTime()-visibleSince+partialTick)/12F,0F,1F));
    }
    static Vec3 center(BlockPos pos) { return Vec3.atBottomCenterOf(pos).add(0, 0.012, 0); }

    public static void chunk(RoadPortalPayload.Chunk message) {
        if (link == null || !message.link().equals(link.link()) || local != Minecraft.getInstance().level
                || remote.dimension() != link.destination().dimension()) return;
        var packet = message.packet();
        var pos = new ChunkPos(packet.x(), packet.z());
        if (pos.getChessboardDistance(ChunkPos.containing(remoteTop())) > RoadPortal.RADIUS) return;
        var chunk = remote.getChunkSource().replaceWithPacketData(packet.x(), packet.z(), packet.chunkData());
        if (chunk == null) return;
        var engine = remote.getLightEngine();
        var data = packet.lightData();
        installLight(chunk.getPos(), LightLayer.BLOCK, data.blockYMask(), data.emptyBlockYMask(), data.blockUpdates());
        installLight(chunk.getPos(), LightLayer.SKY, data.skyYMask(), data.emptySkyYMask(), data.skyUpdates());
        engine.setLightEnabled(chunk.getPos(), true);
        for (int i = 0; i < chunk.getSections().length; i++)
            engine.updateSectionStatus(SectionPos.of(chunk.getPos(),remote.getSectionYFromSectionIndex(i)),chunk.getSection(i).hasOnlyAir());
        engine.runLightUpdates();
        extractor.setSectionRangeDirty(packet.x()-1,remote.getMinSectionY(),packet.z()-1,
                packet.x()+1,remote.getMaxSectionY(),packet.z()+1);
        received.add(pos);
    }

    private static void installLight(ChunkPos pos, LightLayer layer, BitSet filled, BitSet empty, List<byte[]> sections) {
        var engine = remote.getLightEngine();
        var data = sections.iterator();
        for (int i = 0; i < engine.getLightSectionCount(); i++) if (filled.get(i) || empty.get(i))
            engine.queueSectionData(layer, SectionPos.of(pos, i+engine.getMinLightSection()),
                    filled.get(i) ? new DataLayer(data.next().clone()) : new DataLayer());
    }

    public static boolean shows(BlockPos pos, net.minecraft.world.level.block.state.BlockState block) {
        return drawn && acknowledged && remote != null && remote.getBlockState(pos) == block;
    }

    public static void cross(RoadPortalPayload.Cross message) {
        var mc = Minecraft.getInstance();
        var connection = mc.getConnection();
        if (connection == null) return;
        crossing = link != null && message.link().equals(link.link()) && acknowledged && local == mc.level
                && remote != null && remote.dimension() == message.respawn().commonPlayerSpawnInfo().dimension();
        arrival = crossing ? message.arrival() : null;
        try {
            connection.handleRespawn(message.respawn());
        } finally {
            crossing = false;
            arrival = null;
        }
    }

    public static void placeVisitor(net.minecraft.client.player.LocalPlayer player) {
        if (arrival == null) return;
        player.snapTo(arrival.position(),arrival.yRot(),arrival.xRot());
        player.setDeltaMovement(arrival.deltaMovement());
        if (!inside() && arrival.position().y < link.source().getY()) {
            threshold = new com.yashjit.scarlet.magic.RoadThreshold(local,link.source(),remote,link.landing(),link.hatchYaw());
            threshold.returning();
            com.yashjit.scarlet.magic.RoadThreshold.set(player,threshold);
        }
        arrival = null;
    }

    public static ClientLevel promote(ResourceKey<Level> dimension) {
        if (!crossing || remote == null || dimension != remote.dimension() || local != Minecraft.getInstance().level) return null;
        var mc = Minecraft.getInstance();
        var swap = (RoadMinecraftAccess)mc;
        resetThreshold();
        var oldRenderer = mc.levelRenderer;
        var oldExtractor = mc.levelExtractor;
        // Vanilla's queued light packets read the connection's current level when they execute.
        var oldLevel = (RoadLevelAccess)local;
        while (!oldLevel.scarlet$lightUpdates().isEmpty()) local.pollLightUpdates();
        oldLevel.scarlet$predictions().onTeleport();
        local.handleBlockChangedAck(oldLevel.scarlet$predictions().currentSequence());
        // This level is about to become the live network level again. Vanilla will
        // send fresh spawn packets, possibly with new numeric IDs for the same UUID.
        var previousEntities = new ArrayList<Entity>();
        remote.entitiesForRendering().forEach(previousEntities::add);
        for (var entity : previousEntities) remote.removeEntity(entity.getId(), Entity.RemovalReason.UNLOADED_TO_CHUNK);
        bind(renderer, extractor, mc.gameRenderer.gameRenderState().levelRenderState);
        swap.scarlet$renderer(renderer);
        swap.scarlet$extractor(extractor);
        renderer = oldRenderer;
        extractor = oldExtractor;
        bind(renderer, extractor, state);
        promoted = remote;
        remote = local;
        local = promoted;
        // The reverse view can be drawn in the very first frame after respawn.
        acknowledged = crossing = false;
        warm = true;
        visibleSince = promoted.getGameTime()-12;
        return promoted;
    }

    public static boolean alreadyPrepared(ClientLevel level) {
        if (promoted == null || level != promoted) return false;
        promoted = null;
        return true;
    }

    public static void tick(Minecraft mc) {
        if (link != null && (mc.level != local || mc.player == null)) {
            resetThreshold();
            link = null;
            drawn = crossing = acknowledged = false;
        }
        if(threshold!=null && link!=null && mc.player!=null) threshold.track(mc.player,link.hatchYaw());
        if (link != null && remote.dimension() == link.destination().dimension())
            remote.getLevelData().setGameTime(link.time()+local.getGameTime()-localTimeAtOpen);
    }

    private static void resetThreshold() {
        threshold=null;
        com.yashjit.scarlet.magic.RoadThreshold.set(Minecraft.getInstance().player,null);
    }

    public static void forget(RoadPortalPayload.Close message) {
        if (link != null && link.link().equals(message.link())) {
            resetThreshold();
            link = null;
            drawn = crossing = acknowledged = false;
        }
    }

    public static void close() {
        resetThreshold();
        var mc = Minecraft.getInstance();
        if (renderer != null) {
            var auxiliary = renderer == originalRenderer ? mc.levelRenderer : renderer;
            ((RoadMinecraftAccess)mc).scarlet$renderer(originalRenderer);
            ((RoadMinecraftAccess)mc).scarlet$extractor(originalExtractor);
            bind(originalRenderer, originalExtractor, mc.gameRenderer.gameRenderState().levelRenderState);
            originalExtractor.setLevel(null);
            auxiliary.close();
        }
        if (target != null) target.destroyBuffers();
        if (fog != null) fog.close();
        if (globals != null) globals.close();
        if (projectionBuffer != null) projectionBuffer.close();
        PortalComposite.close();
        renderer = originalRenderer = null;
        extractor = originalExtractor = null;
        local = remote = promoted = null;
        arrival = null;
        link = null;
        target = null;
        fog = null;
        globals = null;
        projectionBuffer = null;
        drawn = rendering = acknowledged = crossing = warm = false;
        camera.reset();
        camera.setLevel(null);
    }

    public static RenderTarget activeTarget() { return rendering ? target : null; }

    public static void render(Matrix4f projection, CameraRenderState eye) {
        drawn = false;
        if (link == null || remote == null || local != Minecraft.getInstance().level) return;
        var offset = eye.pos.subtract(center(localTop()));
        if (offset.lengthSqr() > 48*48) return;
        var mc = Minecraft.getInstance();
        int width = mc.getWindow().getWidth(), height = mc.getWindow().getHeight();
        if (target == null) {
            target = new MainTarget(width,height);
            fog = new FogRenderer();
            globals = new net.minecraft.client.renderer.GlobalSettingsUniform();
            projectionBuffer = new ProjectionMatrixBuffer("Witches Road portal");
        } else if (width != target.width || height != target.height) {
            target.resize(width,height);
            renderer.resize(width,height);
        }
        float degrees = inside() ? -angle() : angle();
        var otherEye = center(remoteTop()).add(offset.yRot((float)Math.toRadians(degrees)));
        var delta = mc.getDeltaTracker();
        camera.setLevel(remote);
        camera.setEntity(mc.getCameraEntity());
        camera.update(delta);
        camera.place(otherEye, eye.yRot-degrees, eye.xRot, projection);
        camera.sampleEnvironment(remote,otherEye,mc.level.getGameTime());
        camera.extractRenderState(state.cameraRenderState, delta);
        var view = state.cameraRenderState;
        view.cullFrustum.set(camera.getCullFrustum());
        view.smartCull = false;
        view.fogData = fog.setupFog(camera, mc.options.getEffectiveRenderDistance(), delta, 0, remote);
        view.fogType = camera.getFluidInCamera();
        rendering = true;
        try {
            updateGlobals(mc,otherEye,remote.getGameTime());
            extractor.extract(delta, camera, delta.getGameTimeDeltaPartialTick(true));
            state.skyRenderState.shouldRenderDarkDisc = otherEye.y < remote.getLevelData().getHorizonHeight(remote)
                    && view.fogType != net.minecraft.world.level.material.FogType.WATER;
            if (inside()) {
                // A portal subscription streams terrain. The source entity may already
                // have been untracked, including when logging back in on the stairs.
                addFrame(state,remote,link.source(),link.hatchYaw(),false);
                addFrame(mc.gameRenderer.gameRenderState().levelRenderState,local,link.landing(),-90,true);
            } else addFrame(state,remote,link.landing(),-90,true);
            state.playerCompiledSectionCallback = null;
            state.blockOutlineRenderState = null;
            state.particlesRenderState.reset();
            var clipped = clippedProjection(projection,view,center(remoteTop()).y,inside() ? 1 : -1);
            RenderSystem.setProjectionMatrix(projectionBuffer.getBuffer(clipped),ProjectionType.PERSPECTIVE);
            fog.updateBuffer(view.fogData);
            renderer.render(GraphicsResourceAllocator.UNPOOLED, false, view, fog.getBuffer(FogRenderer.FogMode.WORLD),
                    view.fogData.color, true, false);
            renderer.endFrame();
            if (!acknowledged && mc.getConnection().hasClientLoaded()
                    && !(mc.gui.screen() instanceof net.minecraft.client.gui.screens.LevelLoadingScreen)
                    && link.destination().dimension() == remote.dimension()
                    && received.size() == (2*RoadPortal.RADIUS+1)*(2*RoadPortal.RADIUS+1)
                    && (warm || renderer.isSectionCompiledAndVisible(remoteTop().below(),0))) {
                acknowledged = true;
                if (!warm) visibleSince = local.getGameTime();
                warm = true;
                Services.NETWORK.sendToServer(new RoadPortalPayload.Ready(link.link()));
            }
            drawn = warm;
        } finally {
            rendering = false;
            updateGlobals(mc,eye.pos,local.getGameTime());
            mc.getEntityRenderDispatcher().prepare(mc.gameRenderer.mainCamera(),mc.crosshairPickEntity);
            mc.getBlockEntityRenderDispatcher().prepare(eye.pos);
        }
    }

    private static void addFrame(LevelRenderState scene, ClientLevel level, BlockPos top, float yaw, boolean underside) {
        var center = center(top);
        for (var entity : scene.entityRenderStates) {
            if (entity instanceof RoadHatchRenderer.State && center.distanceToSqr(entity.x,entity.y,entity.z)<0.01) return;
        }
        int light = LightCoordsUtil.pack(level.getBrightness(LightLayer.BLOCK,top),level.getBrightness(LightLayer.SKY,top));
        scene.entityRenderStates.add(RoadHatchRenderer.openFrame(center,yaw,underside,light));
    }

    private static void updateGlobals(Minecraft mc, Vec3 camera, long time) {
        var frame = mc.gameRenderer.gameRenderState();
        var options = frame.optionsRenderState;
        globals.update(frame.windowRenderState.width,frame.windowRenderState.height,options.glintStrength,time,
                frame.levelRenderState.worldPartialTicks,options.menuBackgroundBlurriness,camera,
                options.textureFiltering == net.minecraft.client.TextureFilteringMethod.RGSS);
    }

    // Replace the reversed-Z near plane with the remote hatch plane, leaving the screen-space X/Y projection intact.
    private static Matrix4f clippedProjection(Matrix4f projection, CameraRenderState eye, double planeY, int side) {
        float distance = (float)((eye.pos.y-planeY)*side);
        if (distance > -0.035f) return projection;
        var plane = new Vector4f(0,side,0,distance);
        new Matrix4f(eye.viewRotationMatrix).invert().transpose().transform(plane);
        boolean zeroToOne = RenderSystem.getDevice().getDeviceInfo().isZZeroToOne();
        var corner = new Vector4f(Math.signum(plane.x),Math.signum(plane.y),zeroToOne ? 0 : -1,1);
        new Matrix4f(projection).invert().transform(corner);
        float divisor = plane.dot(corner);
        if (divisor < 0.001f) return projection;
        plane.mul((zeroToOne ? 1 : 2)/divisor);
        return new Matrix4f(projection).setRow(2,projection.getRow(3,new Vector4f()).sub(plane));
    }

    public static void composite(RenderTarget main, Matrix4f projection, CameraRenderState eye) {
        if (drawn) PortalComposite.draw(main,target,projection,eye);
    }

    private static final class PortalCamera extends Camera {
        private Frustum portalFrustum;
        private ClientLevel sampledLevel;
        private long sampledTick;
        void sampleEnvironment(ClientLevel level, Vec3 pos, long tick) {
            if (sampledLevel == level && sampledTick == tick) return;
            if (sampledLevel != level) attributeProbe().reset();
            attributeProbe().tick(level,pos);
            sampledLevel = level;
            sampledTick = tick;
        }
        @Override public void reset() {
            super.reset();
            sampledLevel = null;
        }
        void place(Vec3 pos, float yaw, float pitch, Matrix4f projection) {
            setRotation(yaw,pitch);
            setPosition(pos);
            var mc = Minecraft.getInstance();
            var culling = new Matrix4f().perspective((float)Math.toRadians(Math.max(getFov(),mc.options.fov().get())),
                    (float)mc.getWindow().getWidth()/mc.getWindow().getHeight(), 0.05f,
                    Math.max(128,mc.options.getEffectiveRenderDistance()*64),
                    RenderSystem.getDevice().getDeviceInfo().isZZeroToOne());
            portalFrustum = new Frustum(getViewRotationMatrix(new Matrix4f()), culling);
            portalFrustum.prepare(pos.x,pos.y,pos.z);
        }
        @Override public Frustum getCullFrustum() { return portalFrustum; }
    }
}

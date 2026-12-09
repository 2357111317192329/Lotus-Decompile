package com.xiaohe66.mc.meteor.lotus.modules;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.xiaohe66.mc.meteor.lotus.event.WorldEntityRenderEvent;
import com.xiaohe66.mc.meteor.lotus.modules.redstone.Marker;
import com.xiaohe66.mc.meteor.lotus.modules.redstone.SphereConfig;
import com.xiaohe66.mc.meteor.lotus.modules.redstone.SphereEditScreen;
import com.xiaohe66.mc.meteor.lotus.util.Const;
import com.xiaohe66.mc.meteor.lotus.util.HeBlockUtils;
import com.xiaohe66.mc.meteor.lotus.util.HePosUtils;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.BlockUpdateEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WSection;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.containers.WVerticalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.gui.widgets.pressable.WCheckbox;
import meteordevelopment.meteorclient.gui.widgets.pressable.WMinus;
import meteordevelopment.meteorclient.renderer.Renderer3D;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.render.Freecam;
import meteordevelopment.meteorclient.utils.misc.Pool;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils.MobSpawn;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

public class RedstoneAssist extends Module {
    private static final Identifier LIGHT_LEVEL_TEXTURE = Identifier.fromNamespaceAndPath("lotus", "textures/misc/light_level_numbers.png");
    private static final float[] CORNER_X = new float[]{-1.0F, -1.0F, 1.0F, 1.0F};
    private static final float[] CORNER_Z = new float[]{1.0F, -1.0F, -1.0F, 1.0F};
    private static final float[] CORNER_U = new float[]{0.0F, 0.0F, 0.25F, 0.25F};
    private static final float[] CORNER_V = new float[]{0.0F, 0.25F, 0.25F, 0.0F};
    private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
    private final SettingGroup lightOverlayGroup = this.settings.createGroup("亮度显示");
    private final BoolSetting lightOverlay = (BoolSetting)this.lightOverlayGroup
        .add(new BoolSetting.Builder().name("亮度显示").description("渲染亮度数值").defaultValue(true).onChanged(this::onLightOverlayChanged).build());
    private final Setting<Integer> horizontalRange = this.lightOverlayGroup
        .add(
            new IntSetting.Builder()
                .name("水平范围")
                .description("水平扫描半径（格）")
                .defaultValue(32)
                .min(1)
                .sliderMax(64)
                .onChanged(value -> this.rescanPending = true)
                .build()
        );
    private final Setting<Integer> verticalRange = this.lightOverlayGroup
        .add(
            new IntSetting.Builder()
                .name("垂直范围")
                .description("垂直扫描半径（格）")
                .defaultValue(24)
                .min(1)
                .sliderMax(64)
                .onChanged(value -> this.rescanPending = true)
                .build()
        );
    private final Setting<Integer> rescanDistance = this.lightOverlayGroup
        .add(
            new IntSetting.Builder()
                .name("重扫距离")
                .description("移动超过该格数才重扫亮度（水平/垂直任一方向）")
                .defaultValue(4)
                .min(1)
                .sliderMax(16)
                .build()
        );
    private final Setting<Integer> fallbackRescanInterval = this.lightOverlayGroup
        .add(
            new IntSetting.Builder()
                .name("兜底重扫间隔")
                .description("即使没移动，也至少间隔这么多 tick 重扫一次（20 tick = 1 秒）")
                .defaultValue(20)
                .min(1)
                .sliderMax(200)
                .build()
        );
    private final Setting<Boolean> rescanOnBlockChange = this.lightOverlayGroup
        .add(new BoolSetting.Builder().name("方块变化重扫").description("扫描范围内方块发生变化时立即重扫（站着挖/放方块也能刷新）").defaultValue(true).build());
    private final Setting<Boolean> seeThroughBlocks = this.lightOverlayGroup
        .add(new BoolSetting.Builder().name("透视显示").description("允许透过方块看到显示").defaultValue(false).build());
    private final Setting<Integer> spawnThreshold = this.lightOverlayGroup
        .add(
            new IntSetting.Builder()
                .name("刷怪阈值")
                .description("低于此亮度可能刷怪（原版1.21为0, 旧版为7, 下界猪人为11）")
                .defaultValue(0)
                .min(0)
                .sliderMax(15)
                .onChanged(value -> this.rescanPending = true)
                .build()
        );
    private final Setting<Boolean> showBox = this.lightOverlayGroup
        .add(new BoolSetting.Builder().name("显示方框").description("危险区域显示方框").defaultValue(true).build());
    private final Setting<Boolean> showNumber = this.lightOverlayGroup
        .add(new BoolSetting.Builder().name("显示数字").description("显示亮度数值").defaultValue(true).build());
    private final Setting<Double> numberScale = this.lightOverlayGroup
        .add(
            new DoubleSetting.Builder()
                .name("数字大小")
                .description("数字显示大小")
                .defaultValue(0.1)
                .min(0.01)
                .sliderMax(0.2)
                .decimalPlaces(2)
                .build()
        );
    private final Setting<SettingColor> spawnColor = this.lightOverlayGroup
        .add(
            new ColorSetting.Builder()
                .name("刷怪颜色")
                .description("可能刷怪时的显示颜色")
                .defaultValue(new SettingColor(200, 0, 0))
                .build()
        );
    private final Setting<SettingColor> safeColor = this.lightOverlayGroup
        .add(
            new ColorSetting.Builder()
                .name("安全颜色")
                .description("亮度安全时的显示颜色")
                .defaultValue(new SettingColor(0, 200, 0))
                .build()
        );
    private final Setting<Boolean> includeSmallMobs = this.lightOverlayGroup
        .add(
            new BoolSetting.Builder().name("含矮小生物").description("对仅有1格净空的位置(蜘蛛/洞穴蜘蛛/蠹虫/末影螨)也显示为可刷怪").defaultValue(false)
                .onChanged(value -> this.rescanPending = true)
                .build()
        );
    private final List<SphereConfig> sphereConfigs = new ArrayList<>();
    private final Map<SphereConfig, LongArrayList> spawnableBlocksMap = new HashMap<>();
    private final Map<SphereConfig, Integer> scanCooldownMap = new HashMap<>();
    private final Pool<Marker> markerPool = new Pool<>(Marker::new);
    private final List<Marker> markers = new ArrayList<>();
    private final BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();
    private final BlockPos.MutableBlockPos mutableDownPos = new BlockPos.MutableBlockPos();
    private BlockPos lastScanPos;
    private Direction lastFacing;
    private int tickCounter;
    private int lastScanTick;
    private boolean rescanPending = true;

    public RedstoneAssist() {
        super(Const.CATEGORY, "V生电辅助", "显示方块亮度等级和刷怪风险区域");
    }

    public void onActivate() {
        this.rescanPending = true;
        this.lastScanPos = null;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (this.mc.level != null && this.mc.player != null) {
            this.tickCounter++;
            this.scanSpheres();
            if (this.lightOverlay.get() && this.shouldRescan()) {
                this.scanLightLevels();
                this.lastScanPos = BlockPos.containing(HePosUtils.getCameraPos());
                this.lastFacing = this.getCameraFacing();
                this.lastScanTick = this.tickCounter;
                this.rescanPending = false;
            }
        }
    }

    private boolean shouldRescan() {
        if (!this.rescanPending && this.lastScanPos != null) {
            if (this.tickCounter - this.lastScanTick >= this.fallbackRescanInterval.get()) {
                return true;
            } else {
                Vec3 cameraPos = HePosUtils.getCameraPos();
                int distance = this.rescanDistance.get();
                return !(Math.abs(cameraPos.x - this.lastScanPos.getX()) > distance)
                    && !(Math.abs(cameraPos.y - this.lastScanPos.getY()) > distance)
                    && !(Math.abs(cameraPos.z - this.lastScanPos.getZ()) > distance)
                    ? this.lastFacing != this.getCameraFacing()
                    : true;
            }
        } else {
            return true;
        }
    }

    @EventHandler
    private void onBlockUpdate(BlockUpdateEvent event) {
        if (this.lightOverlay.get() && this.rescanOnBlockChange.get() && this.lastScanPos != null) {
            BlockPos pos = event.pos;
            if (Math.abs(pos.getX() - this.lastScanPos.getX()) <= this.horizontalRange.get()
                && Math.abs(pos.getY() - this.lastScanPos.getY()) <= this.verticalRange.get()
                && Math.abs(pos.getZ() - this.lastScanPos.getZ()) <= this.horizontalRange.get()) {
                this.rescanPending = true;
            }
        }
    }

    private void scanLightLevels() {
        this.markerPool.freeAll(this.markers);
        this.markers.clear();
        Vec3 cameraPos = HePosUtils.getCameraPos();
        int cameraX = Mth.floor(cameraPos.x);
        int cameraY = Mth.floor(cameraPos.y);
        int cameraZ = Mth.floor(cameraPos.z);
        int hRange = this.horizontalRange.get();
        int vRange = this.verticalRange.get();
        int hRangeSq = hRange * hRange;
        int threshold = this.spawnThreshold.get();
        boolean includeSmall = this.includeSmallMobs.get();
        int minY = Math.max(this.mc.level.getMinY(), cameraY - vRange);
        int maxY = Math.min(this.mc.level.getMaxY(), cameraY + vRange);
        BlockPos.MutableBlockPos pos = this.mutablePos;
        LevelChunk chunk = null;
        LevelChunkSection[] sections = null;
        int sectionTopY = Integer.MIN_VALUE;
        int chunkX = Integer.MIN_VALUE;
        int chunkZ = Integer.MIN_VALUE;

        for (int x = cameraX - hRange; x <= cameraX + hRange; x++) {
            int offsetX = x - cameraX;
            int offsetXSq = offsetX * offsetX;

            for (int z = cameraZ - hRange; z <= cameraZ + hRange; z++) {
                int offsetZ = z - cameraZ;
                if (offsetXSq + offsetZ * offsetZ <= hRangeSq) {
                    int curChunkX = x >> 4;
                    int curChunkZ = z >> 4;
                    if (curChunkX != chunkX || curChunkZ != chunkZ) {
                        chunk = this.mc.level.getChunk(curChunkX, curChunkZ);
                        sections = chunk.getSections();
                        chunkX = curChunkX;
                        chunkZ = curChunkZ;
                        int highestSection = chunk.getHighestFilledSectionIndex();
                        sectionTopY = highestSection < 0 ? Integer.MIN_VALUE : this.mc.level.getMinY() + (highestSection << 4) + 15;
                    }

                    if (!chunk.isEmpty()) {
                        int columnMaxY = Math.min(maxY, sectionTopY);
                        if (columnMaxY >= minY) {
                            BlockState baseState = this.mc.level.getBlockState(pos.set(x, minY - 1, z));
                            int sectionIndex = Integer.MIN_VALUE;

                            for (int y = minY; y <= columnMaxY; y++) {
                                int curSectionIndex = this.mc.level.getSectionIndex(y);
                                if (curSectionIndex != sectionIndex) {
                                    sectionIndex = curSectionIndex;
                                    if (curSectionIndex >= 0 && curSectionIndex < sections.length && sections[curSectionIndex].hasOnlyAir()) {
                                        y = (y & -16) + 15;
                                        baseState = Blocks.AIR.defaultBlockState();
                                        continue;
                                    }
                                }

                                pos.set(x, y, z);
                                BlockState state = chunk.getBlockState(pos);
                                if (!state.isAir() && HeBlockUtils.isRail(state)) {
                                    baseState = state;
                                } else {
                                    MobSpawn mobSpawn = this.getMobSpawn(pos, state, baseState, threshold);
                                    if (mobSpawn != MobSpawn.Always && mobSpawn != MobSpawn.Potential) {
                                        if (HeBlockUtils.isReplaceable(state, pos)) {
                                            this.mutableDownPos.set(x, y - 1, z);
                                            if (baseState.isRedstoneConductor(this.mc.level, this.mutableDownPos) && (HeBlockUtils.isAboveClear(pos) || includeSmall)) {
                                                this.markers.add(this.markerPool.get().set(pos, true, this.getLightLevel(pos)));
                                            }
                                        }
                                    } else if (HeBlockUtils.isAboveClear(pos) || includeSmall) {
                                        this.markers.add(this.markerPool.get().set(pos, false, this.getLightLevel(pos)));
                                    }

                                    baseState = state;
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void scanSpheres() {
        for (SphereConfig config : this.sphereConfigs) {
            if (config.enabled.get() && config.showSpawnableBlocks.get()) {
                int cooldown = this.scanCooldownMap.getOrDefault(config, 0);
                if (cooldown > 0) {
                    this.scanCooldownMap.put(config, cooldown - 1);
                } else {
                    this.scanCooldownMap.put(config, config.scanInterval.get());
                    BlockPos centerPos = config.center.get();
                    int radius = config.radius.get();
                    double centerX = centerPos.getX() + 0.5;
                    double centerY = centerPos.getY() + 0.5;
                    double centerZ = centerPos.getZ() + 0.5;
                    double radiusSq = (double)radius * radius;
                    LongArrayList spawnablePosList = this.spawnableBlocksMap.computeIfAbsent(config, key -> new LongArrayList());
                    spawnablePosList.clear();
                    BlockPos.MutableBlockPos pos = this.mutablePos;
                    int minX = centerPos.getX() - radius;
                    int maxX = centerPos.getX() + radius;
                    int minY = Math.max(this.mc.level.getMinY(), centerPos.getY() - radius);
                    int maxY = Math.min(this.mc.level.getMaxY(), centerPos.getY() + radius);
                    int minZ = centerPos.getZ() - radius;
                    int maxZ = centerPos.getZ() + radius;
                    boolean includeSmall = config.includeSmallMobs.get();

                    for (int x = minX; x <= maxX; x++) {
                        double offsetX = x + 0.5 - centerX;
                        double offsetXSq = offsetX * offsetX;

                        for (int z = minZ; z <= maxZ; z++) {
                            double offsetZ = z + 0.5 - centerZ;
                            double offsetXZSq = offsetXSq + offsetZ * offsetZ;
                            if (!(offsetXZSq > radiusSq)) {
                                double remainSq = radiusSq - offsetXZSq;

                                for (int y = minY; y <= maxY; y++) {
                                    double offsetY = y + 0.5 - centerY;
                                    if (!(offsetY * offsetY > remainSq)) {
                                        pos.set(x, y, z);
                                        if (this.isFullOpaqueCube(this.mc.level.getBlockState(pos), pos)) {
                                            pos.set(x, y + 1, z);
                                            BlockState aboveState = this.mc.level.getBlockState(pos);
                                            if (HeBlockUtils.isReplaceable(aboveState, pos)
                                                && !HeBlockUtils.isRail(aboveState)
                                                && (HeBlockUtils.isAboveClear(pos) || includeSmall)) {
                                                spawnablePosList.add(BlockPos.asLong(x, y, z));
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Vec3 cameraPos = HePosUtils.getCameraPos();
                    spawnablePosList.sort((posA, posB) -> Double.compare(getSquaredDistance(posA, cameraPos), getSquaredDistance(posB, cameraPos)));
                }
            }
        }
    }

    private static double getSquaredDistance(long packedPos, Vec3 pos) {
        double dx = BlockPos.getX(packedPos) + 0.5 - pos.x;
        double dy = BlockPos.getY(packedPos) + 0.5 - pos.y;
        double dz = BlockPos.getZ(packedPos) + 0.5 - pos.z;
        return dx * dx + dy * dy + dz * dz;
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (!this.markers.isEmpty() || !this.sphereConfigs.isEmpty()) {
            Renderer3D renderer = this.seeThroughBlocks.get() ? event.renderer : event.depthRenderer;
            if (this.lightOverlay.get() && this.showBox.get()) {
                for (Marker marker : this.markers) {
                    if (!marker.safe) {
                        this.renderMarkerBox(renderer, marker, this.spawnColor.get(), marker.y + 0.01);
                    }
                }
            }

            for (SphereConfig config : this.sphereConfigs) {
                if (config.enabled.get()) {
                    this.renderSphereWireframe(renderer, config);
                    if (config.showSpawnableBlocks.get()) {
                        Renderer3D sphereRenderer = config.seeThrough.get() ? event.renderer : event.depthRenderer;
                        this.renderSpawnableBlocks(sphereRenderer, config);
                    }
                }
            }
        }
    }

    @EventHandler
    private void onWorldRender(WorldEntityRenderEvent event) {
        if (this.lightOverlay.get() && this.showNumber.get() && !this.markers.isEmpty()) {
            RenderType renderType = this.seeThroughBlocks.get() ? RenderTypes.textSeeThrough(LIGHT_LEVEL_TEXTURE) : RenderTypes.text(LIGHT_LEVEL_TEXTURE);
            boolean hasLightUv = renderType.format().contains(VertexFormatElement.UV2);
            Vec3 cameraPos = event.getPos();
            double scale = this.numberScale.get() * 2.0;
            double angle = Math.toRadians(180.0 - this.getCameraFacing().toYRot());
            float cos = (float)Math.cos(angle);
            float sin = (float)Math.sin(angle);
            float[] cornerX = new float[4];
            float[] cornerZ = new float[4];

            for (int i = 0; i < 4; i++) {
                cornerX[i] = (float)((CORNER_X[i] * cos - CORNER_Z[i] * sin) * scale);
                cornerZ[i] = (float)((-CORNER_X[i] * sin - CORNER_Z[i] * cos) * scale);
            }

            event.getCommandQueue()
                .submitCustomGeometry(
                    event.getMatrixStack(),
                    renderType,
                    (pose, vertexConsumer) -> {
                        for (Marker marker : this.markers) {
                            float x = (float)(marker.x + 0.5 - cameraPos.x);
                            float y = (float)(marker.y + 0.01 - cameraPos.y);
                            float z = (float)(marker.z + 0.5 - cameraPos.z);
                            int lightLevel = Mth.clamp(marker.lightLevel, 0, 15);
                            float u = (lightLevel & 3) * 0.25F;
                            float v = (lightLevel >> 2) * 0.25F;
                            Color color = marker.safe ? this.safeColor.get() : this.spawnColor.get();
                            int red = color.r;
                            int green = color.g;
                            int blue = color.b;
                            int alpha = color.a;

                            for (int i = 0; i < 4; i++) {
                                VertexConsumer consumer = vertexConsumer.addVertex(pose, x + cornerX[i], y, z + cornerZ[i])
                                    .setColor(red, green, blue, alpha)
                                    .setUv(u + CORNER_U[i], v + CORNER_V[i]);
                                if (hasLightUv) {
                                    consumer.setLight(15728880);
                                }
                            }
                        }
                    }
                );
        }
    }

    private void renderMarkerBox(Renderer3D renderer, Marker marker, Color color, double y) {
        double inset = 0.05;
        renderer.line(marker.x + inset, y, marker.z + inset, marker.x + 1.0 - inset, y, marker.z + inset, color);
        renderer.line(marker.x + 1.0 - inset, y, marker.z + inset, marker.x + 1.0 - inset, y, marker.z + 1.0 - inset, color);
        renderer.line(marker.x + 1.0 - inset, y, marker.z + 1.0 - inset, marker.x + inset, y, marker.z + 1.0 - inset, color);
        renderer.line(marker.x + inset, y, marker.z + 1.0 - inset, marker.x + inset, y, marker.z + inset, color);
    }

    private void renderSpawnableBlocks(Renderer3D renderer, SphereConfig config) {
        LongArrayList spawnablePosList = this.spawnableBlocksMap.get(config);
        if (spawnablePosList != null && !spawnablePosList.isEmpty()) {
            Color color = config.spawnableBlockColor.get();
            Color lineColor = new Color(color.r, color.g, color.b, Math.min(255, color.a + 100));
            int renderCount = Math.min(spawnablePosList.size(), config.renderLimit.get());

            for (int i = 0; i < renderCount; i++) {
                long packedPos = spawnablePosList.getLong(i);
                double x = BlockPos.getX(packedPos);
                double z = BlockPos.getZ(packedPos);
                double y = BlockPos.getY(packedPos) + 1.005;
                renderer.quad(x, y, z, x, y, z + 1.0, x + 1.0, y, z + 1.0, x + 1.0, y, z, color);
                renderer.line(x, y, z, x + 1.0, y, z, lineColor);
                renderer.line(x + 1.0, y, z, x + 1.0, y, z + 1.0, lineColor);
                renderer.line(x + 1.0, y, z + 1.0, x, y, z + 1.0, lineColor);
                renderer.line(x, y, z + 1.0, x, y, z, lineColor);
            }
        }
    }

    private void renderSphereWireframe(Renderer3D renderer, SphereConfig config) {
        BlockPos centerPos = config.center.get();
        double centerX = centerPos.getX() + 0.5;
        double centerY = centerPos.getY() + 0.5;
        double centerZ = centerPos.getZ() + 0.5;
        double radius = config.radius.get();
        int segments = config.segments.get();
        Color color = config.wireframeColor.get();
        int ringCount = Math.max(2, segments / 2);

        for (int i = 1; i < ringCount; i++) {
            double phi = Math.PI * i / ringCount;
            double ringY = centerY + radius * Math.cos(phi);
            double ringRadius = radius * Math.sin(phi);

            for (int j = 0; j < segments; j++) {
                double theta1 = Math.PI * 2 * j / segments;
                double theta2 = Math.PI * 2 * ((j + 1) % segments) / segments;
                double x1 = centerX + ringRadius * Math.cos(theta1);
                double z1 = centerZ + ringRadius * Math.sin(theta1);
                double x2 = centerX + ringRadius * Math.cos(theta2);
                double z2 = centerZ + ringRadius * Math.sin(theta2);
                renderer.line(x1, ringY, z1, x2, ringY, z2, color);
            }
        }

        for (int i = 0; i < segments; i++) {
            double theta = Math.PI * 2 * i / segments;

            for (int j = 0; j < ringCount; j++) {
                double phi1 = Math.PI * j / ringCount;
                double phi2 = Math.PI * (j + 1) / ringCount;
                double x1 = centerX + radius * Math.sin(phi1) * Math.cos(theta);
                double y1 = centerY + radius * Math.cos(phi1);
                double z1 = centerZ + radius * Math.sin(phi1) * Math.sin(theta);
                double x2 = centerX + radius * Math.sin(phi2) * Math.cos(theta);
                double y2 = centerY + radius * Math.cos(phi2);
                double z2 = centerZ + radius * Math.sin(phi2) * Math.sin(theta);
                renderer.line(x1, y1, z1, x2, y2, z2, color);
            }
        }
    }

    private int getLightLevel(BlockPos pos) {
        return this.mc.level.getBrightness(LightLayer.BLOCK, pos);
    }

    private MobSpawn getMobSpawn(BlockPos pos, BlockState state, BlockState baseState, int threshold) {
        boolean thinSnow = state.getBlock() instanceof SnowLayerBlock && state.getValue(SnowLayerBlock.LAYERS) == 1;
        if (!HeBlockUtils.isReplaceable(state, pos) && !thinSnow) {
            return MobSpawn.Never;
        } else if (!BlockUtils.isValidSpawnBlock(baseState)) {
            return MobSpawn.Never;
        } else if (this.mc.level.getBrightness(LightLayer.BLOCK, pos) > threshold) {
            return MobSpawn.Never;
        } else {
            return this.mc.level.getBrightness(LightLayer.SKY, pos) > threshold ? MobSpawn.Potential : MobSpawn.Always;
        }
    }

    private boolean isFullOpaqueCube(BlockState state, BlockPos pos) {
        return state.isRedstoneConductor(this.mc.level, pos) && state.canOcclude() && state.isCollisionShapeFullBlock(this.mc.level, pos);
    }

    private Direction getCameraFacing() {
        Freecam freecam = Modules.get().get(Freecam.class);
        return freecam != null && freecam.isActive() ? Direction.fromYRot(freecam.yaw) : this.mc.player.getDirection();
    }

    public WWidget getWidget(GuiTheme guiTheme) {
        WVerticalList wVerticalList = guiTheme.verticalList();
        this.fillSphereWidgets(guiTheme, wVerticalList);
        return wVerticalList;
    }

    private void fillSphereWidgets(GuiTheme guiTheme, WVerticalList wVerticalList) {
        WSection wSection = wVerticalList.add(guiTheme.section("球体渲染 (" + this.sphereConfigs.size() + ")")).expandX().widget();
        WTable wTable = wSection.add(guiTheme.table()).expandX().widget();

        for (SphereConfig sphereConfig : this.sphereConfigs) {
            WCheckbox wCheckbox = wTable.add(guiTheme.checkbox(sphereConfig.enabled.get())).widget();
            wCheckbox.action = () -> sphereConfig.enabled.set(wCheckbox.checked);
            String text = sphereConfig.name.get() + " 半径=" + sphereConfig.radius.get();
            wTable.add(guiTheme.label(text)).expandX().widget();
            WButton wButton = wTable.add(guiTheme.button(GuiRenderer.EDIT)).widget();
            wButton.action = () -> this.mc.setScreen(new SphereEditScreen(guiTheme, sphereConfig));
            WButton wButton2 = wTable.add(guiTheme.button("定位到玩家")).widget();
            wButton2.action = () -> {
                Vec3 cameraPos = HePosUtils.getCameraPos();
                sphereConfig.center.set(BlockPos.containing(cameraPos));
            };
            WMinus wMinus = wTable.add(guiTheme.minus()).widget();
            wMinus.action = () -> {
                this.sphereConfigs.remove(sphereConfig);
                this.spawnableBlocksMap.remove(sphereConfig);
                this.scanCooldownMap.remove(sphereConfig);
                wVerticalList.clear();
                this.fillSphereWidgets(guiTheme, wVerticalList);
            };
            wTable.row();
        }

        WTable wTable2 = wVerticalList.add(guiTheme.table()).expandX().widget();
        WButton wButton3 = wTable2.add(guiTheme.button("添加球体")).expandX().widget();
        wButton3.action = () -> {
            Vec3 cameraPos = HePosUtils.getCameraPos();
            BlockPos playerPos = BlockPos.containing(cameraPos);
            this.sphereConfigs.add(new SphereConfig("球体" + (this.sphereConfigs.size() + 1), playerPos));
            wVerticalList.clear();
            this.fillSphereWidgets(guiTheme, wVerticalList);
        };
        wTable2.row();
    }

    public CompoundTag toTag() {
        CompoundTag nbt = super.toTag();
        ListTag sphereList = new ListTag();

        for (SphereConfig sphereConfig : this.sphereConfigs) {
            sphereList.add(sphereConfig.settings.toTag());
        }

        nbt.put("spheres", sphereList);
        return nbt;
    }

    public Module fromTag(CompoundTag nbt) {
        super.fromTag(nbt);
        this.sphereConfigs.clear();
        this.spawnableBlocksMap.clear();
        this.scanCooldownMap.clear();
        if (nbt.contains("spheres")) {
            for (Tag element : nbt.getListOrEmpty("spheres")) {
                if (element.getId() == 10) {
                    SphereConfig sphereConfig = new SphereConfig("", BlockPos.ZERO);
                    sphereConfig.settings.fromTag((CompoundTag)element);
                    this.sphereConfigs.add(sphereConfig);
                }
            }
        }

        return this;
    }

    private void onLightOverlayChanged(boolean enabled) {
        if (!enabled) {
            this.markerPool.freeAll(this.markers);
            this.markers.clear();
            this.lastScanPos = null;
        } else {
            this.rescanPending = true;
        }
    }

    public void onDeactivate() {
        super.onDeactivate();
        this.onLightOverlayChanged(false);
        this.spawnableBlocksMap.clear();
        this.scanCooldownMap.clear();
    }
}

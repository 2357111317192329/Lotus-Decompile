package com.xiaohe66.mc.meteor.lotus.modules;

import com.xiaohe66.mc.meteor.lotus.modules.printer.MovementHandler;
import com.xiaohe66.mc.meteor.lotus.modules.printer.PrinterBlockState;
import com.xiaohe66.mc.meteor.lotus.modules.printer.PrinterMode;
import com.xiaohe66.mc.meteor.lotus.modules.printer.PrinterSorter;
import com.xiaohe66.mc.meteor.lotus.util.HeBlockUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.HePosUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeRotationUtils;
import com.xiaohe66.mc.meteor.lotus.util.LotusUtils;
import com.xiaohe66.mc.meteor.lotus.util.ObjectInt;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.BlockListSetting;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.ColorSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.EnumSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.render.FreeLook;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Printer extends BaseModule {
    private static final Logger LOGGER = LoggerFactory.getLogger(Printer.class);
    private static final int DEFAULT_FACE_CHECK_LIMIT = 5;

    private final SettingGroup sgPlatform = this.settings.createGroup("平台打印");
    private final SettingGroup sgAntiMob = this.settings.createGroup("防刷怪");
    private final SettingGroup sgRendering = this.settings.createGroup("渲染");
    private final Setting<Double> printingRange = sgGeneral.add(new DoubleSetting.Builder()
        .name("放置范围(格)")
        .description("放置范围(格)")
        .defaultValue(4.1)
        .min(1.0)
        .sliderMin(1.0)
        .max(6.0)
        .sliderMax(6.0)
        .build());
    private final Setting<Integer> blocksPerTick = sgGeneral.add(new IntSetting.Builder()
        .name("打印数量(每tick)")
        .description("打印数量(每tick)")
        .defaultValue(1)
        .min(1)
        .sliderMax(16)
        .build());
    private final Setting<Boolean> freeLookMovement = sgGeneral.add(new BoolSetting.Builder()
        .name("自由视角移动")
        .description("开启后自动启用 FreeLook(相机模式), 并按相机视角重映射 WASD 按键: 手动走位方向相对相机视角而非玩家实体朝向(相机可自由转动, 按 W 即朝屏幕方向走, 边走边打印)。关闭模块或本开关时自动复位按键与 FreeLook")
        .defaultValue(false)
        .onChanged(this::onFreeLookMovementChanged)
        .build());
    private final Setting<List<Block>> blacklist = sgGeneral.add(new BlockListSetting.Builder()
        .name("黑名单")
        .description("不允许放置的方块")
        .build());
    private final Setting<Integer> placeCooldown = sgGeneral.add(new IntSetting.Builder()
        .name("放置超时")
        .description("同一位置失败后冷却 tick")
        .defaultValue(10)
        .min(0)
        .sliderMax(40)
        .build());
    private final Setting<Integer> maxRayCheckPerTick = sgGeneral.add(new IntSetting.Builder()
        .name("面校验上限(每tick)")
        .description("每tick进行射线面校验的最大次数。射线校验开销大, 限制后可防止扫描大量不可达位置时掉帧; 调低可减少卡顿, 但打印响应会变慢")
        .defaultValue(16)
        .min(1)
        .sliderMax(64)
        .build());
    private final Setting<PrinterSorter> sortAlgorithm = sgGeneral.add(new EnumSetting.Builder<PrinterSorter>()
        .name("优先打印")
        .description("打印的优先级")
        .defaultValue(PrinterSorter.近处)
        .build());
    private final Setting<PrinterMode> printerMode = sgGeneral.add(new EnumSetting.Builder<PrinterMode>()
        .name("打印模式")
        .description("打印模式")
        .defaultValue(PrinterMode.投影打印)
        .build());
    private final Setting<List<Block>> platformBlocks = sgPlatform.add(new BlockListSetting.Builder()
        .name("平台方块")
        .description("搭建平台时使用的方块")
        .defaultValue(Blocks.STONE_BRICKS, Blocks.STONE_BRICK_SLAB, Blocks.SMOOTH_STONE, Blocks.SMOOTH_STONE_SLAB)
        .visible(() -> this.printerMode.get() == PrinterMode.平台打印)
        .build());
    private final Setting<Boolean> topSlab = sgPlatform.add(new BoolSetting.Builder()
        .name("是否上半砖")
        .description("在打印半砖时, 打印上半砖还是下半砖")
        .defaultValue(true)
        .visible(() -> this.printerMode.get() == PrinterMode.平台打印)
        .build());
    private final Setting<List<Block>> antiMobBlocks = sgAntiMob.add(new BlockListSetting.Builder()
        .name("防刷怪方块")
        .description("在做防刷怪时使用的方块")
        .defaultValue(
            Blocks.ACTIVATOR_RAIL,
            Blocks.COBBLESTONE_SLAB,
            Blocks.DETECTOR_RAIL,
            Blocks.POWERED_RAIL,
            Blocks.RAIL,
            Blocks.STONE_BRICK_SLAB,
            Blocks.SMOOTH_STONE_SLAB
        )
        .visible(() -> this.printerMode.get() == PrinterMode.防刷怪)
        .build());
    private final Setting<Boolean> antiSmallMobs = sgAntiMob.add(new BoolSetting.Builder()
        .name("防矮小生物")
        .description("对仅有1格净空的位置(蜘蛛/洞穴蜘蛛/蠹虫/末影螨)也放置防刷怪方块")
        .defaultValue(false)
        .visible(() -> this.printerMode.get() == PrinterMode.防刷怪)
        .build());
    private final Setting<Integer> fadeTime = sgRendering.add(new IntSetting.Builder()
        .name("渲染淡出时间(tick)")
        .description("渲染淡出时间")
        .defaultValue(5)
        .sliderRange(1, 20)
        .build());
    private final Setting<SettingColor> colour = sgRendering.add(new ColorSetting.Builder()
        .name("渲染颜色")
        .description("渲染颜色")
        .defaultValue(new SettingColor(95, 190, 255))
        .build());

    private final List<ObjectInt<BlockPos>> renderPosList = new ArrayList<>();
    private final Map<BlockPos, Integer> placeCooldownMap = new HashMap<>();
    private final List<PrinterBlockState> needPlaceBlockList = new ArrayList<>();
    private final MovementHandler movementHandler = new MovementHandler();
    private boolean externallyControlled;
    private int nextBlockIndex = 0;
    private Integer platformY;
    private WorldSchematic schematicWorld;
    private Supplier<List<BlockPos>> blockPosSupplier;

    public Printer() {
        super("A打印机", "3c专用。投影打印、平台打印、防刷怪。使用前请使用Via跨版本到1.20.6以下", 0);
    }

    public void onActivate() {
        if (this.printerMode.get() == PrinterMode.投影打印) {
            this.schematicWorld = SchematicWorldHandler.getSchematicWorld();
            if (this.schematicWorld == null) {
                this.warning("未加载投影");
                this.toggle();
            }
        }

        if (this.printerMode.get() == PrinterMode.平台打印) {
            this.platformY = this.getPlatformCenterPos();
            if (this.platformY == null) {
                this.warning("未找到脚下的平台方块, 站到平台上后自动重试");
            }
        } else {
            this.platformY = null;
        }

        if (this.isActive() && this.freeLookMovement.get() && !this.externallyControlled) {
            LotusUtils.enableFreeLook();
        }
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (!this.isReady()) {
            this.toggle();
            return;
        }

        this.updateMovement();
        this.renderPosList.forEach(ObjectInt::decrement);
        this.renderPosList.removeIf(ObjectInt::isNonPositive);
        this.placeCooldownMap.replaceAll((pos, ticks) -> ticks - 1);
        this.placeCooldownMap.entrySet().removeIf(entry -> entry.getValue() <= 0);
        if (this.checkAndDecrement()) {
            try {
                List<PrinterBlockState> blocks;
                if (this.printerMode.get() == PrinterMode.投影打印) {
                    blocks = this.getSchematicPlaceBlocks();
                } else if (this.printerMode.get() == PrinterMode.平台打印) {
                    if (this.platformBlocks.get().isEmpty()) {
                        this.warning("平台方块至少选择1个");
                        this.toggle();
                        return;
                    }

                    blocks = this.getPlatformPlaceBlocks();
                } else {
                    if (this.printerMode.get() != PrinterMode.防刷怪) {
                        return;
                    }

                    if (this.antiMobBlocks.get().isEmpty()) {
                        this.warning("防刷怪方块至少选择1个");
                        this.toggle();
                        return;
                    }

                    blocks = this.getAntiMobPlaceBlocks();
                }

                this.selectBlocksToPlace(blocks);
                this.placeBlocks();
                this.setDelay();
            } catch (Exception exception) {
                LOGGER.error("onTickPost error", exception);
                this.error("onTickPost error:" + exception.getMessage());
            }
        }
    }

    public void onDeactivate() {
        this.reset();
        this.platformY = null;
        HeRotationUtils.clearKeptRotation();
        this.blockPosSupplier = null;
        if (this.freeLookMovement.get() && !this.externallyControlled) {
            this.movementHandler.release();
            LotusUtils.disableFreeLook();
        }
    }

    public void setExternallyControlled(boolean externallyControlled) {
        this.externallyControlled = externallyControlled;
    }

    public void startPrinting() {
        if (this.printerMode.get() != PrinterMode.投影打印) {
            this.printerMode.set(PrinterMode.投影打印);
        }

        if (!this.isActive()) {
            this.toggle();
        }
    }

    public void setBlockPosSupplier(Supplier<List<BlockPos>> blockPosSupplier) {
        this.blockPosSupplier = blockPosSupplier;
    }

    public void reset() {
        this.renderPosList.clear();
        this.placeCooldownMap.clear();
        this.nextBlockIndex = 0;
    }

    private void onFreeLookMovementChanged(boolean enabled) {
        if (enabled) {
            if (this.isActive()) {
                LotusUtils.enableFreeLook();
            }
        } else {
            LotusUtils.disableFreeLook();
        }
    }

    private void updateMovement() {
        if (this.freeLookMovement.get()) {
            FreeLook freeLook = Modules.get().get(FreeLook.class);
            float yaw = freeLook.isActive() ? freeLook.cameraYaw : this.mc.player.getYRot();
            this.movementHandler.update(yaw);
        }
    }

    private void placeBlocks() {
        for (PrinterBlockState blockState : this.needPlaceBlockList) {
            BlockPos blockPos = blockState.getBlockPos();
            BlockState targetState = null;
            Block block = null;
            int itemSlot = -1;

            for (BlockState candidateState : blockState.getCandidateStates()) {
                block = candidateState.getBlock();
                Item item = block.asItem();
                itemSlot = HeInvUtils.findItemSlot(item);
                if (itemSlot != -1) {
                    targetState = candidateState;
                    break;
                }
            }

            if (targetState == null) {
                return;
            }

            BlockState stateToPlace = targetState;
            Block blockToPlace = block;
            HeInvUtils.withItemInHand(itemSlot, () -> {
                Collection<Property<?>> properties = stateToPlace.getProperties();
                boolean placed;
                if (blockToPlace instanceof SlabBlock) {
                    placed = HeBlockUtils.placeSlab(blockPos, stateToPlace);
                } else if (blockToPlace instanceof StairBlock) {
                    placed = HeBlockUtils.placeStairs(blockPos, stateToPlace);
                } else if (blockState.requiresSneaking()) {
                    placed = clickPlace(blockState, blockPos);
                } else if (HeBlockUtils.isTorch(blockToPlace)) {
                    placed = HeBlockUtils.placeTorch(blockPos, stateToPlace);
                } else if (properties.contains(BlockStateProperties.FACING)) {
                    placed = placeDirectional(stateToPlace, blockToPlace, blockPos, BlockStateProperties.FACING, blockState.getClickDirection());
                } else if (properties.contains(BlockStateProperties.FACING_HOPPER)) {
                    placed = HeBlockUtils.placeHopper(blockPos, stateToPlace);
                } else if (properties.contains(BlockStateProperties.HORIZONTAL_FACING)) {
                    placed = placeDirectional(stateToPlace, blockToPlace, blockPos, BlockStateProperties.HORIZONTAL_FACING, blockState.getClickDirection());
                } else {
                    placed = clickPlace(blockState, blockPos);
                }

                if (placed) {
                    this.renderPosList.add(ObjectInt.of(blockPos, this.fadeTime.get()));
                }

                this.placeCooldownMap.put(blockPos, this.placeCooldown.get());
            });
        }

        this.needPlaceBlockList.clear();
    }

    private static boolean clickPlace(PrinterBlockState blockState, BlockPos blockPos) {
        Direction clickDirection = blockState.getClickDirection();
        return clickDirection != null ? HeBlockUtils.clickAdjacentBlock(blockPos, clickDirection) : HeBlockUtils.clickAdjacentBlock(blockPos);
    }

    private static boolean placeDirectional(BlockState blockState, Block block, BlockPos blockPos, EnumProperty<Direction> property, Direction clickDirection) {
        Direction blockFacing = blockState.getValue(property);
        Direction faceDirection = HeBlockUtils.isObserverOrHopper(block) ? blockFacing : blockFacing.getOpposite();
        return clickDirection != null ? HeBlockUtils.placeBlock(blockPos, faceDirection, clickDirection) : HeBlockUtils.placeBlock(blockPos, faceDirection);
    }

    private void selectBlocksToPlace(List<PrinterBlockState> blocks) {
        if (this.needPlaceBlockList.isEmpty() && !blocks.isEmpty()) {
            int rayCheckLeft = this.maxRayCheckPerTick.get();
            int size = blocks.size();
            int scanned = 0;

            for (int i = 0; i < size && rayCheckLeft > 0; i++) {
                PrinterBlockState blockState = blocks.get((this.nextBlockIndex + i) % size);
                scanned++;
                BlockPos blockPos = blockState.getBlockPos();
                if (blockPos.getY() <= DataManager.getRenderLayerRange().getLayerMax()) {
                    BlockState targetState = blockState.getTargetState();
                    if (this.printerMode.get() == PrinterMode.防刷怪) {
                        boolean isPlant = targetState.getBlock() instanceof VegetationBlock;
                        if (!targetState.isAir() && !isPlant || this.antiMobBlocks.get().contains(targetState.getBlock())) {
                            continue;
                        }
                    } else if (HeBlockUtils.isSolid(targetState)) {
                        continue;
                    }

                    if ((this.placeCooldown.get() == 0 || !this.placeCooldownMap.containsKey(blockPos)) && targetState.canBeReplaced()) {
                        for (BlockState candidateState : blockState.getCandidateStates()) {
                            if (candidateState != null && !candidateState.isAir()) {
                                Block block = candidateState.getBlock();
                                if (!this.blacklist.get().contains(block)) {
                                    Item item = block.asItem();
                                    if (item instanceof BlockItem
                                        && HeInvUtils.hasItem(item)
                                        && !HePosUtils.isEntityInside(blockPos, candidateState)
                                        && !this.isOtherChestOutOfReach(blockState, candidateState)
                                        && (!candidateState.getProperties().contains(BlockStateProperties.FACING_HOPPER) || HeBlockUtils.getHopperClickPoint(blockPos, candidateState) != null)) {
                                        rayCheckLeft--;
                                        Direction clickDirection = HeBlockUtils.getPlaceSide(blockPos, this.printingRange.get(), 0.0);
                                        if (clickDirection != null) {
                                            blockState.setClickDirection(clickDirection);
                                            this.needPlaceBlockList.add(blockState);
                                        }
                                        break;
                                    }
                                }
                            }
                        }

                        if (this.needPlaceBlockList.size() >= this.blocksPerTick.get()) {
                            break;
                        }
                    }
                }
            }

            this.nextBlockIndex = (this.nextBlockIndex + scanned) % size;
        }
    }

    private boolean isOtherChestOutOfReach(PrinterBlockState blockState, BlockState targetState) {
        BlockPos otherChestPos = this.getOtherChestPos(blockState.getBlockPos(), targetState);
        if (otherChestPos != null && this.isChestSlotBlocked(otherChestPos, targetState)) {
            double squaredDistance = this.mc.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(otherChestPos));
            return blockState.getDistance() < squaredDistance;
        } else {
            return false;
        }
    }

    private BlockPos getOtherChestPos(BlockPos blockPos, BlockState targetState) {
        if (!(targetState.getBlock() instanceof ChestBlock)) {
            return null;
        }

        ChestType chestType = targetState.getValue(ChestBlock.TYPE);
        if (chestType == ChestType.SINGLE) {
            return null;
        }

        Direction facing = targetState.getValue(ChestBlock.FACING);
        Direction otherDirection = chestType == ChestType.LEFT ? facing.getClockWise() : facing.getCounterClockWise();
        return blockPos.relative(otherDirection);
    }

    private boolean isChestSlotBlocked(BlockPos otherChestPos, BlockState targetState) {
        BlockState currentState = this.mc.level.getBlockState(otherChestPos);
        return !(currentState.getBlock() instanceof ChestBlock) ? true : currentState.getValue(ChestBlock.FACING) != targetState.getValue(ChestBlock.FACING);
    }

    private List<PrinterBlockState> getAntiMobPlaceBlocks() {
        List<Block> blocks = this.antiMobBlocks.get();
        List<BlockState> candidateStates = blocks.stream()
            .<BlockState>map(Block::defaultBlockState)
            .map(state -> state.getBlock() instanceof SlabBlock ? state.setValue(SlabBlock.TYPE, SlabType.BOTTOM) : state)
            .toList();
        int range = (int)Math.ceil(this.printingRange.get());
        double maxSquaredDistance = this.printingRange.get() * this.printingRange.get();
        List<PrinterBlockState> result = new ArrayList<>();
        BlockPos playerPos = this.mc.player.blockPosition();

        for (int x = -range; x <= range; x++) {
            for (int z = -range; z <= range; z++) {
                int foundY = Integer.MAX_VALUE;

                for (int y = 1; y >= -range; y--) {
                    BlockPos blockPos = playerPos.offset(x, y, z);
                    BlockState state = this.mc.level.getBlockState(blockPos);
                    if (HeBlockUtils.isReplaceable(state, blockPos)) {
                        BlockState belowState = this.mc.level.getBlockState(blockPos.below());
                        if (HeBlockUtils.isSolid(belowState) && BlockUtils.isValidSpawnBlock(belowState) && (HeBlockUtils.isAboveClear(blockPos) || this.antiSmallMobs.get())) {
                            foundY = y;
                            break;
                        }
                    }
                }

                if (foundY != Integer.MAX_VALUE) {
                    BlockPos blockPos = playerPos.offset(x, foundY, z);
                    double squaredDistance = this.mc.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(blockPos));
                    if (!(squaredDistance > maxSquaredDistance)) {
                        PrinterBlockState blockState = new PrinterBlockState(blockPos, squaredDistance);
                        blockState.setCandidateStates(candidateStates);
                        blockState.setTargetState(this.mc.level.getBlockState(blockPos));
                        blockState.setRequiresSneaking(true);
                        result.add(blockState);
                    }
                }
            }
        }

        this.sortAlgorithm.get().sort(result);
        return result;
    }

    private List<PrinterBlockState> getPlatformPlaceBlocks() {
        List<PrinterBlockState> result = new ArrayList<>();
        if (this.platformY == null) {
            this.platformY = this.getPlatformCenterPos();
            if (this.platformY == null) {
                return result;
            }
        }

        if (this.mc.player.getY() <= this.platformY.intValue()) {
            return result;
        }

        BlockPos playerPos = this.mc.player.blockPosition();
        BlockPos centerPos = new BlockPos(playerPos.getX(), this.platformY, playerPos.getZ());
        Vec3 eyePos = this.mc.player.getEyePosition();
        double maxSquaredDistance = this.printingRange.get() * this.printingRange.get();
        List<Block> blocks = this.platformBlocks.get();
        SlabType slabType = this.topSlab.get() ? SlabType.TOP : SlabType.BOTTOM;
        List<BlockState> candidateStates = blocks.stream()
            .<BlockState>map(Block::defaultBlockState)
            .map(state -> state.getBlock() instanceof SlabBlock ? state.setValue(SlabBlock.TYPE, slabType) : state)
            .toList();
        int range = this.printingRange.get().intValue();
        int endX = centerPos.getX() + range;

        for (int x = centerPos.getX() - range; x <= endX; x++) {
            int endZ = centerPos.getZ() + range;

            for (int z = centerPos.getZ() - range; z <= endZ; z++) {
                BlockPos blockPos = new BlockPos(x, centerPos.getY(), z);
                double squaredDistance = eyePos.distanceToSqr(blockPos.getCenter());
                if (!(squaredDistance > maxSquaredDistance)) {
                    PrinterBlockState blockState = new PrinterBlockState(blockPos, squaredDistance);
                    BlockState targetState = this.mc.level.getBlockState(blockPos);
                    blockState.setCandidateStates(candidateStates);
                    blockState.setTargetState(targetState);
                    blockState.setRequiresSneaking(true);
                    result.add(blockState);
                }
            }
        }

        this.sortAlgorithm.get().sort(result);
        return result;
    }

    private Integer getPlatformCenterPos() {
        if (this.mc.player == null || this.mc.level == null) {
            return null;
        }

        Vec3 playerPos = this.mc.player.position();
        BlockPos blockPos = this.mc.player.blockPosition();
        int offsetX = playerPos.x() < blockPos.getX() + 0.5 ? -1 : 1;
        int offsetZ = playerPos.z() < blockPos.getZ() + 0.5 ? -1 : 1;
        ArrayList<BlockPos> positions = new ArrayList<>(4);
        positions.add(blockPos);
        positions.add(blockPos.offset(offsetX, 0, 0));
        positions.add(blockPos.offset(0, 0, offsetZ));
        positions.add(blockPos.offset(offsetX, 0, offsetZ));
        Integer result = null;

        for (BlockPos standPos : positions) {
            for (int y = 0; y >= -5; y--) {
                BlockPos pos = new BlockPos(standPos.getX(), blockPos.getY() + y, standPos.getZ());
                if (this.isOnPlatform(this.mc.level.getBlockState(pos), pos, playerPos.y())) {
                    if (result == null || pos.getY() > result) {
                        result = pos.getY();
                    }
                    break;
                }
            }
        }

        return result;
    }

    private boolean isOnPlatform(BlockState blockState, BlockPos blockPos, double playerY) {
        if (!blockState.isAir() && blockState.getFluidState().isEmpty()) {
            VoxelShape shape = blockState.getCollisionShape(this.mc.level, blockPos);
            return !shape.isEmpty() && blockPos.getY() + shape.max(Axis.Y) <= playerY + 1.0E-4;
        } else {
            return false;
        }
    }

    private List<PrinterBlockState> getSchematicPlaceBlocks() {
        int range = (int)Math.ceil(this.printingRange.get());
        double maxSquaredDistance = this.printingRange.get() * this.printingRange.get();
        List<PrinterBlockState> result = new ArrayList<>();
        List<BlockPos> positions;
        if (this.blockPosSupplier != null) {
            positions = this.blockPosSupplier.get();
        } else {
            int size = range * 2 + 1;
            BlockPos playerPos = this.mc.player.blockPosition();
            positions = new ArrayList<>(size * size * size);

            for (int y = -range; y < range; y++) {
                for (int x = -range; x <= range; x++) {
                    for (int z = -range; z <= range; z++) {
                        positions.add(playerPos.offset(x, y, z));
                    }
                }
            }
        }

        for (BlockPos blockPos : positions) {
            if (DataManager.getRenderLayerRange().isPositionWithinRange(blockPos)) {
                double squaredDistance = this.mc.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(blockPos));
                if (!(squaredDistance > maxSquaredDistance)) {
                    PrinterBlockState blockState = new PrinterBlockState(blockPos, squaredDistance);
                    BlockState schematicState = this.schematicWorld.getBlockState(blockPos);
                    BlockState targetState = this.mc.level.getBlockState(blockPos);
                    blockState.setCandidateStates(Collections.singletonList(schematicState));
                    blockState.setTargetState(targetState);
                    result.add(blockState);
                }
            }
        }

        if (this.blockPosSupplier == null) {
            this.sortAlgorithm.get().sort(result);
        }

        return result;
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        this.renderPosList.forEach(entry -> {
            Color color = new Color(
                this.colour.get().r,
                this.colour.get().g,
                this.colour.get().b,
                (int)((float)entry.getCount() / this.fadeTime.get().intValue() * this.colour.get().a)
            );
            event.renderer.box(entry.getValue(), color, null, ShapeMode.Sides, 0);
        });
    }
}

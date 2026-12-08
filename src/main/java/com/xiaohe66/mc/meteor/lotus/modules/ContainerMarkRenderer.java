package com.xiaohe66.mc.meteor.lotus.modules;

import com.xiaohe66.mc.meteor.lotus.bo.DoublePos;
import com.xiaohe66.mc.meteor.lotus.bo.ItemBo;
import com.xiaohe66.mc.meteor.lotus.bo.StorageWarp;
import com.xiaohe66.mc.meteor.lotus.event.WorldEntityRenderEvent;
import com.xiaohe66.mc.meteor.lotus.util.HeBlockUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import com.xiaohe66.mc.meteor.lotus.util.LotusUtils;
import com.xiaohe66.mc.meteor.lotus.util.PosUtils;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.entity.player.InteractBlockEvent;
import meteordevelopment.meteorclient.events.game.OpenScreenEvent;
import meteordevelopment.meteorclient.settings.Setting;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen.CreativeScreenHandler;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;

public class ContainerMarkRenderer {
    private final Setting<Double> markScale;
    private final Setting<Integer> markDistance;
    private final Setting<Boolean> persistCache;
    private final Map<BlockPos, StorageWarp> markMap = new HashMap<>();
    private final Map<DoublePos, StorageWarp> doubleMarkMap = new HashMap<>();
    private final Map<ItemBo, ItemRenderState> itemRenderStateMap = new HashMap<>();
    private BlockPos currentContainerPos;
    private BlockPos lastInteractPos;
    private long lastInteractTime = -1L;
    private int lastSyncId = -1;
    private int lastRevision = -1;

    public ContainerMarkRenderer(Setting<Double> markScale, Setting<Integer> markDistance, Setting<Boolean> persistCache) {
        this.markScale = markScale;
        this.markDistance = markDistance;
        this.persistCache = persistCache;
    }

    public Map<BlockPos, StorageWarp> getMarkMap() {
        return this.markMap;
    }

    public Map<DoublePos, StorageWarp> getDoubleMarkMap() {
        return this.doubleMarkMap;
    }

    public void saveCache() {
        if (this.persistCache.get() && MeteorClient.mc.world != null) {
            if (!this.markMap.isEmpty() || !this.doubleMarkMap.isEmpty()) {
                ContainerMarkStateManager.save(LotusUtils.getServerId(), LotusUtils.getWorldId(), this.markMap, this.doubleMarkMap, MeteorClient.mc.world.getRegistryManager());
            }
        }
    }

    public void loadCache() {
        if (this.persistCache.get()) {
            ContainerMarkStateManager.load(LotusUtils.getServerId(), LotusUtils.getWorldId(), this.markMap, this.doubleMarkMap, MeteorClient.mc.world.getRegistryManager());
        }
    }

    public void deleteCache() {
        ContainerMarkStateManager.delete(LotusUtils.getServerId(), LotusUtils.getWorldId());
    }

    public void onInteractBlock(InteractBlockEvent event) {
        BlockPos pos = event.result.getBlockPos();
        if (HeBlockUtils.isContainer(pos)) {
            this.lastInteractPos = pos.toImmutable();
            this.lastInteractTime = MeteorClient.mc.world == null ? -1L : MeteorClient.mc.world.getTime();
        } else {
            this.lastInteractPos = null;
        }
    }

    public void onOpenScreen(OpenScreenEvent event) {
        if (event.screen instanceof HandledScreen handledScreen) {
            if (handledScreen.getScreenHandler() instanceof PlayerScreenHandler || handledScreen.getScreenHandler() instanceof CreativeScreenHandler) {
                this.reset();
                return;
            }

            BlockPos pos = this.findContainerPos();
            if (pos != null) {
                this.currentContainerPos = pos.toImmutable();
                this.lastSyncId = -1;
            }
        }
    }

    private BlockPos findContainerPos() {
        if (this.lastInteractPos != null && MeteorClient.mc.world != null && MeteorClient.mc.world.getTime() - this.lastInteractTime <= 5L && HeBlockUtils.isContainer(this.lastInteractPos)) {
            return this.lastInteractPos;
        } else {
            if (MeteorClient.mc.crosshairTarget instanceof BlockHitResult blockHitResult) {
                BlockPos pos = blockHitResult.getBlockPos();
                if (HeBlockUtils.isContainer(pos)) {
                    return pos;
                }
            }

            return null;
        }
    }

    public void clearTick() {
        if (!(MeteorClient.mc.currentScreen instanceof HandledScreen)) {
            this.reset();
        }
    }

    private void reset() {
        this.currentContainerPos = null;
        this.lastInteractPos = null;
        this.lastSyncId = -1;
        this.lastRevision = -1;
    }

    public void update(ScreenHandler screenHandler) {
        if (this.currentContainerPos != null) {
            if (screenHandler.syncId != this.lastSyncId || screenHandler.getRevision() != this.lastRevision) {
                this.lastSyncId = screenHandler.syncId;
                this.lastRevision = screenHandler.getRevision();
                int size = HeInvUtils.getScreenMainSize();
                ItemStack[] stacks = new ItemStack[size];

                for (int slotIndex = 0; slotIndex < size; slotIndex++) {
                    ItemStack stack = screenHandler.getSlot(slotIndex).getStack();
                    stacks[slotIndex] = stack == null ? ItemStack.EMPTY : stack;
                }

                StorageWarp storageWarp = new StorageWarp(stacks);
                List<BlockPos> chestPositions = PosUtils.getChestPositions(this.currentContainerPos);
                if (chestPositions.size() > 1) {
                    DoublePos doublePos = new DoublePos(chestPositions.get(0), chestPositions.get(1));
                    this.doubleMarkMap.put(doublePos, storageWarp);
                } else {
                    this.markMap.put(chestPositions.getFirst(), storageWarp);
                }
            }
        }
    }

    public void renderWorld(WorldEntityRenderEvent event) {
        this.renderSingleMarks(event);
        this.renderDoubleMarks(event);
    }

    private void renderSingleMarks(WorldEntityRenderEvent event) {
        Vec3d cameraPos = event.getPos();
        this.markMap.entrySet().removeIf(entry -> !HeBlockUtils.isContainer(entry.getKey()));

        for (Map.Entry<BlockPos, StorageWarp> entry : this.markMap.entrySet()) {
            BlockPos blockPos = entry.getKey();
            StorageWarp storageWarp = entry.getValue();
            Direction direction = this.findBestDirection(blockPos, cameraPos);
            this.renderMark(event, blockPos, direction, cameraPos, storageWarp);
        }
    }

    private void renderDoubleMarks(WorldEntityRenderEvent event) {
        Vec3d cameraPos = event.getPos();
        this.doubleMarkMap
            .entrySet()
            .removeIf(entry -> !HeBlockUtils.isContainer(entry.getKey().getPos1()) || !HeBlockUtils.isContainer(entry.getKey().getPos2()));

        for (Map.Entry<DoublePos, StorageWarp> entry : this.doubleMarkMap.entrySet()) {
            DoublePos doublePos = entry.getKey();
            StorageWarp storageWarp = entry.getValue();
            Direction direction = null;
            BlockPos markBlockPos = null;
            double bestScore = -Double.MAX_VALUE;

            for (BlockPos cornerPos : Arrays.asList(doublePos.getPos1(), doublePos.getPos2())) {
                Vec3d cornerCenter = new Vec3d(cornerPos.getX() + 0.5, cornerPos.getY() + 0.5, cornerPos.getZ() + 0.5);

                for (Direction candidate : Direction.values()) {
                    double score = this.getDirectionScore(cornerCenter, cameraPos, candidate);
                    if (score > 0.0 && score > bestScore && !this.isDirectionBlocked(cornerPos, candidate)) {
                        bestScore = score;
                        direction = candidate;
                        markBlockPos = cornerPos;
                    }
                }
            }

            if (direction != null) {
                this.renderMark(event, markBlockPos, direction, cameraPos, storageWarp);
            }
        }
    }

    private void renderMark(WorldEntityRenderEvent event, BlockPos blockPos, Direction direction, Vec3d cameraPos, StorageWarp storageWarp) {
        Vec3d markPos = this.getFaceMarkPos(blockPos, direction);
        double distance = cameraPos.distanceTo(markPos);
        if (!(distance > this.markDistance.get())) {
            ItemBo itemBo = storageWarp.getBestItem();
            ItemStack iconStack;
            ItemStack overlayStack = null;
            if (itemBo == null) {
                iconStack = Items.BARRIER.getDefaultStack();
            } else if (HeItemUtils.isShulkerBox(itemBo.getItem())) {
                iconStack = itemBo.getItem().getDefaultStack();
                ItemStack containerStack = storageWarp.getStack();
                if (!containerStack.isEmpty()) {
                    overlayStack = containerStack;
                }
            } else {
                iconStack = storageWarp.getStack();
            }

            MatrixStack matrixStack = event.getMatrixStack();
            matrixStack.push();
            matrixStack.translate(markPos.x - cameraPos.x, markPos.y - cameraPos.y, markPos.z - cameraPos.z);
            float rotationX;
            float rotationY;
            if (direction.getAxis().isHorizontal()) {
                rotationX = 0.0F;
                rotationY = 180.0F - direction.getPositiveHorizontalDegrees();
            } else {
                rotationX = -90 * direction.getDirection().offset();
                rotationY = 180.0F;
            }

            matrixStack.multiply(RotationAxis.POSITIVE_X.rotationDegrees(rotationX));
            matrixStack.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(rotationY));
            int light = WorldRenderer.getLightmapCoordinates(MeteorClient.mc.world, blockPos.offset(direction));
            float scale = this.markScale.get().floatValue();
            float halfScale = scale * 0.5F;
            if (overlayStack != null) {
                float mainScale = scale * 0.8F;
                this.renderItemIcon(event, matrixStack, iconStack, light, mainScale);
                matrixStack.translate(0.0, 0.0, -0.25 * mainScale);
                this.renderItemIcon(event, matrixStack, overlayStack, light, halfScale * 0.6F);
            } else {
                this.renderItemIcon(event, matrixStack, iconStack, light, halfScale);
            }

            matrixStack.pop();
        }
    }

    private void renderItemIcon(WorldEntityRenderEvent event, MatrixStack matrixStack, ItemStack stack, int light, float scale) {
        matrixStack.push();
        matrixStack.scale(scale, scale, scale);
        this.getItemRenderState(stack).render(matrixStack, event.getCommandQueue(), light, OverlayTexture.DEFAULT_UV, 0);
        matrixStack.pop();
    }

    private ItemRenderState getItemRenderState(ItemStack stack) {
        return this.itemRenderStateMap.computeIfAbsent(new ItemBo(stack), value -> {
            ItemRenderState itemRenderState = new ItemRenderState();
            MeteorClient.mc.getItemModelManager().clearAndUpdate(itemRenderState, stack, ItemDisplayContext.FIXED, MeteorClient.mc.world, null, 0);
            return itemRenderState;
        });
    }

    private Direction findBestDirection(BlockPos blockPos, Vec3d cameraPos) {
        Vec3d centerPos = new Vec3d(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5);
        List<Direction> directions = Arrays.stream(Direction.values())
            .sorted((value1, value2) -> Double.compare(this.getDirectionScore(centerPos, cameraPos, value2), this.getDirectionScore(centerPos, cameraPos, value1)))
            .toList();

        for (Direction direction : directions) {
            if (this.getDirectionScore(centerPos, cameraPos, direction) <= 0.0) {
                break;
            }

            if (!this.isDirectionBlocked(blockPos, direction)) {
                return direction;
            }
        }

        return directions.getFirst();
    }

    private double getDirectionScore(Vec3d centerPos, Vec3d cameraPos, Direction direction) {
        Vec3d faceCenter = this.getFaceCenter(centerPos, direction);
        Vec3d offset = cameraPos.subtract(faceCenter);
        Vec3i directionVec = direction.getVector();
        return offset.x * directionVec.getX() + offset.y * directionVec.getY() + offset.z * directionVec.getZ();
    }

    private Vec3d getFaceCenter(Vec3d pos, Direction direction) {
        return switch (direction) {
            case UP -> pos.add(0.0, 0.51, 0.0);
            case DOWN -> pos.add(0.0, -0.51, 0.0);
            case NORTH -> pos.add(0.0, 0.0, -0.51);
            case SOUTH -> pos.add(0.0, 0.0, 0.51);
            case WEST -> pos.add(-0.51, 0.0, 0.0);
            case EAST -> pos.add(0.51, 0.0, 0.0);
        };
    }

    private boolean isDirectionBlocked(BlockPos blockPos, Direction direction) {
        BlockPos adjacentPos = blockPos.offset(direction);
        BlockState blockState = MeteorClient.mc.world.getBlockState(adjacentPos);
        if (blockState.isAir()) {
            return false;
        } else if (blockState.isOpaque() && blockState.isFullCube(MeteorClient.mc.world, adjacentPos)) {
            return true;
        } else {
            BlockEntity blockEntity = MeteorClient.mc.world.getBlockEntity(adjacentPos);
            return blockEntity instanceof Inventory;
        }
    }

    private Vec3d getFaceMarkPos(BlockPos blockPos, Direction direction) {
        double x = blockPos.getX() + 0.5;
        double y = blockPos.getY() + 0.5;
        double z = blockPos.getZ() + 0.5;

        switch (direction) {
            case UP:
                y += 0.51;
                break;
            case DOWN:
                y -= 0.51;
                break;
            case NORTH:
                z -= 0.51;
                break;
            case SOUTH:
                z += 0.51;
                break;
            case WEST:
                x -= 0.51;
                break;
            case EAST:
                x += 0.51;
        }

        return new Vec3d(x, y, z);
    }

    public void tick() {
    }

    public void clearAll() {
        this.markMap.clear();
        this.doubleMarkMap.clear();
        this.itemRenderStateMap.clear();
        this.reset();
    }
}

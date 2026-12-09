package com.xiaohe66.mc.meteor.lotus.modules;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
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
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class ContainerMarkRenderer {
    private final Setting<Double> markScale;
    private final Setting<Integer> markDistance;
    private final Setting<Boolean> persistCache;
    private final Map<BlockPos, StorageWarp> markMap = new HashMap<>();
    private final Map<DoublePos, StorageWarp> doubleMarkMap = new HashMap<>();
    private final Map<ItemBo, ItemStackRenderState> itemRenderStateMap = new HashMap<>();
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
        if (this.persistCache.get() && MeteorClient.mc.level != null) {
            if (!this.markMap.isEmpty() || !this.doubleMarkMap.isEmpty()) {
                ContainerMarkStateManager.save(LotusUtils.getServerId(), LotusUtils.getWorldId(), this.markMap, this.doubleMarkMap, MeteorClient.mc.level.registryAccess());
            }
        }
    }

    public void loadCache() {
        if (this.persistCache.get()) {
            ContainerMarkStateManager.load(LotusUtils.getServerId(), LotusUtils.getWorldId(), this.markMap, this.doubleMarkMap, MeteorClient.mc.level.registryAccess());
        }
    }

    public void deleteCache() {
        ContainerMarkStateManager.delete(LotusUtils.getServerId(), LotusUtils.getWorldId());
    }

    public void onInteractBlock(InteractBlockEvent event) {
        BlockPos pos = event.result.getBlockPos();
        if (HeBlockUtils.isContainer(pos)) {
            this.lastInteractPos = pos.immutable();
            this.lastInteractTime = MeteorClient.mc.level == null ? -1L : MeteorClient.mc.level.getGameTime();
        } else {
            this.lastInteractPos = null;
        }
    }

    public void onOpenScreen(OpenScreenEvent event) {
        if (event.screen instanceof AbstractContainerScreen<?> handledScreen) {
            if (handledScreen.getMenu() instanceof InventoryMenu || handledScreen.getMenu() instanceof CreativeModeInventoryScreen.ItemPickerMenu) {
                this.reset();
                return;
            }

            BlockPos pos = this.findContainerPos();
            if (pos != null) {
                this.currentContainerPos = pos.immutable();
                this.lastSyncId = -1;
            }
        }
    }

    private BlockPos findContainerPos() {
        if (this.lastInteractPos != null && MeteorClient.mc.level != null && MeteorClient.mc.level.getGameTime() - this.lastInteractTime <= 5L && HeBlockUtils.isContainer(this.lastInteractPos)) {
            return this.lastInteractPos;
        } else {
            if (MeteorClient.mc.hitResult instanceof BlockHitResult blockHitResult) {
                BlockPos pos = blockHitResult.getBlockPos();
                if (HeBlockUtils.isContainer(pos)) {
                    return pos;
                }
            }

            return null;
        }
    }

    public void clearTick() {
        if (!(MeteorClient.mc.screen instanceof AbstractContainerScreen)) {
            this.reset();
        }
    }

    public void reset() {
        this.currentContainerPos = null;
        this.lastInteractPos = null;
        this.lastSyncId = -1;
        this.lastRevision = -1;
    }

    public void update(AbstractContainerMenu screenHandler) {
        if (this.currentContainerPos != null) {
            if (screenHandler.containerId != this.lastSyncId || screenHandler.getStateId() != this.lastRevision) {
                this.lastSyncId = screenHandler.containerId;
                this.lastRevision = screenHandler.getStateId();
                int size = HeInvUtils.getScreenMainSize();
                ItemStack[] stacks = new ItemStack[size];

                for (int slotIndex = 0; slotIndex < size; slotIndex++) {
                    ItemStack stack = screenHandler.getSlot(slotIndex).getItem();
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
        Vec3 cameraPos = event.getPos();
        this.markMap.entrySet().removeIf(entry -> !HeBlockUtils.isContainer(entry.getKey()));

        for (Map.Entry<BlockPos, StorageWarp> entry : this.markMap.entrySet()) {
            BlockPos blockPos = entry.getKey();
            StorageWarp storageWarp = entry.getValue();
            Direction direction = this.findBestDirection(blockPos, cameraPos);
            this.renderMark(event, blockPos, direction, cameraPos, storageWarp);
        }
    }

    private void renderDoubleMarks(WorldEntityRenderEvent event) {
        Vec3 cameraPos = event.getPos();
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
                Vec3 cornerCenter = new Vec3(cornerPos.getX() + 0.5, cornerPos.getY() + 0.5, cornerPos.getZ() + 0.5);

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

    private void renderMark(WorldEntityRenderEvent event, BlockPos blockPos, Direction direction, Vec3 cameraPos, StorageWarp storageWarp) {
        Vec3 markPos = this.getFaceMarkPos(blockPos, direction);
        double distance = cameraPos.distanceTo(markPos);
        if (!(distance > this.markDistance.get())) {
            ItemBo itemBo = storageWarp.getBestItem();
            ItemStack iconStack;
            ItemStack overlayStack = null;
            if (itemBo == null) {
                iconStack = Items.BARRIER.getDefaultInstance();
            } else if (HeItemUtils.isShulkerBox(itemBo.getItem())) {
                iconStack = itemBo.getItem().getDefaultInstance();
                ItemStack containerStack = storageWarp.getStack();
                if (!containerStack.isEmpty()) {
                    overlayStack = containerStack;
                }
            } else {
                iconStack = storageWarp.getStack();
            }

            PoseStack matrixStack = event.getMatrixStack();
            matrixStack.pushPose();
            matrixStack.translate(markPos.x - cameraPos.x, markPos.y - cameraPos.y, markPos.z - cameraPos.z);
            float rotationX;
            float rotationY;
            if (direction.getAxis().isHorizontal()) {
                rotationX = 0.0F;
                rotationY = 180.0F - direction.toYRot();
            } else {
                rotationX = -90 * direction.getAxisDirection().getStep();
                rotationY = 180.0F;
            }

            matrixStack.mulPose(Axis.XP.rotationDegrees(rotationX));
            matrixStack.mulPose(Axis.YP.rotationDegrees(rotationY));
            int light = LevelRenderer.getLightCoords(MeteorClient.mc.level, blockPos.relative(direction));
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

            matrixStack.popPose();
        }
    }

    private void renderItemIcon(WorldEntityRenderEvent event, PoseStack matrixStack, ItemStack stack, int light, float scale) {
        matrixStack.pushPose();
        matrixStack.scale(scale, scale, scale);
        this.getItemRenderState(stack).submit(matrixStack, event.getCommandQueue(), light, OverlayTexture.NO_OVERLAY, 0);
        matrixStack.popPose();
    }

    private ItemStackRenderState getItemRenderState(ItemStack stack) {
        return this.itemRenderStateMap.computeIfAbsent(new ItemBo(stack), value -> {
            ItemStackRenderState itemRenderState = new ItemStackRenderState();
            MeteorClient.mc.getItemModelResolver().updateForTopItem(itemRenderState, stack, ItemDisplayContext.FIXED, MeteorClient.mc.level, null, 0);
            return itemRenderState;
        });
    }

    private Direction findBestDirection(BlockPos blockPos, Vec3 cameraPos) {
        Vec3 centerPos = new Vec3(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5);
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

    private double getDirectionScore(Vec3 centerPos, Vec3 cameraPos, Direction direction) {
        Vec3 faceCenter = this.getFaceCenter(centerPos, direction);
        Vec3 offset = cameraPos.subtract(faceCenter);
        Vec3i directionVec = direction.getUnitVec3i();
        return offset.x * directionVec.getX() + offset.y * directionVec.getY() + offset.z * directionVec.getZ();
    }

    private Vec3 getFaceCenter(Vec3 pos, Direction direction) {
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
        BlockPos adjacentPos = blockPos.relative(direction);
        BlockState blockState = MeteorClient.mc.level.getBlockState(adjacentPos);
        if (blockState.isAir()) {
            return false;
        } else if (blockState.canOcclude() && blockState.isCollisionShapeFullBlock(MeteorClient.mc.level, adjacentPos)) {
            return true;
        } else {
            BlockEntity blockEntity = MeteorClient.mc.level.getBlockEntity(adjacentPos);
            return blockEntity instanceof Container;
        }
    }

    private Vec3 getFaceMarkPos(BlockPos blockPos, Direction direction) {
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

        return new Vec3(x, y, z);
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

package com.xiaohe66.mc.meteor.lotus.modules;

import com.xiaohe66.mc.meteor.lotus.bo.DoublePos;
import com.xiaohe66.mc.meteor.lotus.bo.ItemBo;
import com.xiaohe66.mc.meteor.lotus.bo.StorageWarp;
import com.xiaohe66.mc.meteor.lotus.util.HeBlockUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import com.xiaohe66.mc.meteor.lotus.util.HePosUtils;
import com.xiaohe66.mc.meteor.lotus.util.ShulkerBoxReader;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.utils.world.Dir;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.enums.ChestType;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public class ContainerHighlightRenderer {
    private final ContainerMarkRenderer markRenderer;
    private final Setting<Boolean> highlightChests;
    private final Setting<Boolean> highlightFrames;
    private final Setting<Integer> highlightDistance;
    private final Setting<SettingColor> highlightColor;
    private final Setting<Integer> markDistance;
    private final List<BlockPos> highlightBlockPosList = new ArrayList<>();
    private final List<DoublePos> highlightDoublePosList = new ArrayList<>();
    private final Set<ItemFrameEntity> highlightItemFrames = new HashSet<>();
    private int selectedSlot = -1;

    public ContainerHighlightRenderer(ContainerMarkRenderer markRenderer, Setting<Boolean> highlightChests, Setting<Boolean> highlightFrames, Setting<Integer> highlightDistance, Setting<SettingColor> highlightColor, Setting<Integer> markDistance) {
        this.markRenderer = markRenderer;
        this.highlightChests = highlightChests;
        this.highlightFrames = highlightFrames;
        this.highlightDistance = highlightDistance;
        this.highlightColor = highlightColor;
        this.markDistance = markDistance;
    }

    public void render3D(Render3DEvent event) {
        int selected = MeteorClient.mc.player.getInventory().getSelectedSlot();
        if (selected != this.selectedSlot) {
            this.selectedSlot = selected;
            this.refresh();
        }

        Vec3d cameraPos = HePosUtils.getCameraPos();
        if (this.highlightChests.get()) {
            for (BlockPos blockPos : this.highlightBlockPosList) {
                this.renderChestHighlight(event, blockPos, cameraPos);
            }

            for (DoublePos doublePos : this.highlightDoublePosList) {
                this.renderDoubleChestHighlight(event, doublePos, cameraPos);
            }
        }

        if (this.highlightFrames.get()) {
            this.renderItemFrameHighlight(event, cameraPos);
        }
    }

    private void refresh() {
        this.clear();
        ItemStack stack = MeteorClient.mc.player.getInventory().getStack(this.selectedSlot);
        if (stack != null && !stack.isEmpty()) {
            if (HeItemUtils.isShulkerBox(stack.getItem())) {
                ShulkerBoxReader reader = new ShulkerBoxReader(stack);
                if (!reader.isEmpty()) {
                    stack = reader.getMaximumItem();
                }
            }

            ItemBo itemBo = new ItemBo(stack);

            for (Map.Entry<BlockPos, StorageWarp> entry : this.markRenderer.getMarkMap().entrySet()) {
                StorageWarp storageWarp = entry.getValue();
                if (storageWarp.contains(itemBo)) {
                    this.highlightBlockPosList.add(entry.getKey());
                }
            }

            for (Map.Entry<DoublePos, StorageWarp> entry : this.markRenderer.getDoubleMarkMap().entrySet()) {
                StorageWarp storageWarp = entry.getValue();
                if (storageWarp.contains(itemBo)) {
                    this.highlightDoublePosList.add(entry.getKey());
                }
            }

            int range = this.markDistance.get();

            for (ItemFrameEntity itemFrame : MeteorClient.mc.world.getEntitiesByClass(ItemFrameEntity.class, MeteorClient.mc.player.getBoundingBox().expand(range), value -> true)) {
                ItemStack heldStack = itemFrame.getHeldItemStack();
                if (heldStack != null && !heldStack.isEmpty()) {
                    if (HeItemUtils.isShulkerBox(heldStack.getItem())) {
                        ShulkerBoxReader reader = new ShulkerBoxReader(heldStack);
                        if (!reader.isEmpty()) {
                            heldStack = reader.getMaximumItem();
                        }
                    }

                    ItemBo heldItemBo = new ItemBo(heldStack);
                    if (itemBo.equals(heldItemBo)) {
                        this.highlightItemFrames.add(itemFrame);
                    }
                }
            }
        }
    }

    private void renderItemFrameHighlight(Render3DEvent event, Vec3d cameraPos) {
        int maxDistance = this.highlightDistance.get();

        for (ItemFrameEntity itemFrame : this.highlightItemFrames) {
            if (itemFrame.isAlive()) {
                BlockPos blockPos = itemFrame.getBlockPos();
                double distance = cameraPos.distanceTo(blockPos.toCenterPos());
                if (!(distance > maxDistance)) {
                    Box box = itemFrame.getBoundingBox();
                    event.renderer.box(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, this.highlightColor.get(), this.highlightColor.get(), ShapeMode.Both, 0);
                }
            }
        }
    }

    private void renderChestHighlight(Render3DEvent event, BlockPos blockPos, Vec3d cameraPos) {
        if (HeBlockUtils.isContainer(blockPos)) {
            double distance = cameraPos.distanceTo(blockPos.toCenterPos());
            if (!(distance > this.highlightDistance.get())) {
                double minX = blockPos.getX();
                double minY = blockPos.getY();
                double minZ = blockPos.getZ();
                double maxX = blockPos.getX() + 1;
                double maxY = blockPos.getY() + 1;
                double maxZ = blockPos.getZ() + 1;
                BlockEntity blockEntity = MeteorClient.mc.world.getBlockEntity(blockPos);
                int excludeDir = 0;
                if (blockEntity instanceof ChestBlockEntity) {
                    double inset = 0.0625;
                    minX += inset;
                    minZ += inset;
                    maxX -= inset;
                    maxY -= inset * 2.0;
                    maxZ -= inset;
                }

                event.renderer.box(minX, minY, minZ, maxX, maxY, maxZ, this.highlightColor.get(), this.highlightColor.get(), ShapeMode.Both, excludeDir);
            }
        }
    }

    private void renderDoubleChestHighlight(Render3DEvent event, DoublePos doublePos, Vec3d cameraPos) {
        BlockPos pos1 = doublePos.getPos1();
        BlockPos pos2 = doublePos.getPos2();
        if (HeBlockUtils.isContainer(pos1) && HeBlockUtils.isContainer(pos2)) {
            double midX = (pos1.getX() + pos2.getX()) / 2.0 + 0.5;
            double midY = (pos1.getY() + pos2.getY()) / 2.0 + 0.5;
            double midZ = (pos1.getZ() + pos2.getZ()) / 2.0 + 0.5;
            double distance = cameraPos.distanceTo(new Vec3d(midX, midY, midZ));
            if (!(distance > this.highlightDistance.get())) {
                double minX = Math.min(pos1.getX(), pos2.getX());
                double minY = Math.min(pos1.getY(), pos2.getY());
                double minZ = Math.min(pos1.getZ(), pos2.getZ());
                double maxX = Math.max(pos1.getX(), pos2.getX()) + 1;
                double maxY = Math.max(pos1.getY(), pos2.getY()) + 1;
                double maxZ = Math.max(pos1.getZ(), pos2.getZ()) + 1;
                BlockEntity blockEntity = MeteorClient.mc.world.getBlockEntity(pos1);
                int excludeDir = 0;
                if (blockEntity instanceof ChestBlockEntity) {
                    double inset = 0.0625;
                    BlockState blockState = MeteorClient.mc.world.getBlockState(pos1);
                    if (blockState.getBlock() instanceof ChestBlock && blockState.get(ChestBlock.CHEST_TYPE) != ChestType.SINGLE) {
                        Direction facing = blockState.get(ChestBlock.FACING);
                        excludeDir = Dir.get(facing);
                    }

                    if (Dir.isNot(excludeDir, (byte)32)) {
                        minX += inset;
                    }

                    if (Dir.isNot(excludeDir, (byte)8)) {
                        minZ += inset;
                    }

                    if (Dir.isNot(excludeDir, (byte)64)) {
                        maxX -= inset;
                    }

                    maxY -= inset * 2.0;
                    if (Dir.isNot(excludeDir, (byte)16)) {
                        maxZ -= inset;
                    }
                }

                event.renderer.box(minX, minY, minZ, maxX, maxY, maxZ, this.highlightColor.get(), this.highlightColor.get(), ShapeMode.Both, excludeDir);
            }
        }
    }

    public void reset() {
        this.selectedSlot = -1;
        this.clear();
    }

    private void clear() {
        this.highlightBlockPosList.clear();
        this.highlightDoublePosList.clear();
        this.highlightItemFrames.clear();
    }
}

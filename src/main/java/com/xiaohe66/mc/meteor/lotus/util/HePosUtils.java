package com.xiaohe66.mc.meteor.lotus.util;

import com.xiaohe66.mc.meteor.lotus.bo.ItemBo;
import com.xiaohe66.mc.meteor.lotus.bo.StorageItem;
import com.xiaohe66.mc.meteor.lotus.bo.StoragePos;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.render.Freecam;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ButtonBlock;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.enums.ChestType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.thrown.ExperienceBottleEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.function.BooleanBiFunction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Direction.Axis;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;

public class HePosUtils {
    public static boolean isEntityInside(BlockPos pos, BlockState state) {
        VoxelShape shape = state.getCollisionShape(MeteorClient.mc.world, pos);
        if (shape.isEmpty()) {
            return false;
        }
        shape = shape.offset(pos.getX(), pos.getY(), pos.getZ());
        Box box = new Box(pos);

        for (Entity entity : MeteorClient.mc
            .world
            .getOtherEntities(
                null,
                box,
                value -> value.isAlive()
                    && !(value instanceof ItemEntity)
                    && !(value instanceof ExperienceOrbEntity)
                    && !(value instanceof ExperienceBottleEntity)
                    && !(value instanceof ArrowEntity)
                    && !(value instanceof EndCrystalEntity)
            )) {
            if (VoxelShapes.matchesAnywhere(shape, VoxelShapes.cuboid(entity.getBoundingBox()), BooleanBiFunction.AND)) {
                return true;
            }
        }

        return false;
    }

    /**
     * 掃描活塞式卸貨機器（按鈕在箱子旁 1 格）。
     */
    public static Map<ItemBo, StoragePos> scanFramesPiston(int range, int verticalRange) {
        BlockPos playerPos = MeteorClient.mc.player.getBlockPos();
        int x = playerPos.getX();
        int y = playerPos.getY();
        int z = playerPos.getZ();
        List<ItemFrameEntity> frames = MeteorClient.mc
            .world
            .getEntitiesByClass(
                ItemFrameEntity.class, new Box(x - range, y, z - range, x + range, y + verticalRange, z + range), value -> !value.getHeldItemStack().isEmpty()
            );
        Vec3d playerEyePos = MeteorClient.mc.player.getEntityPos();
        Map<ItemBo, StoragePos> result = new HashMap<>();

        for (ItemFrameEntity frame : frames) {
            ItemStack stack = frame.getHeldItemStack();
            ItemBo itemBo = new ItemBo(stack);
            BlockPos framePos = frame.getBlockPos();
            BlockPos attachedPos = frame.getAttachedBlockPos();
            BlockPos putPos = attachedPos.add(0, 1, 0).offset(frame.getFacing().getOpposite());
            if (MeteorClient.mc.world.getBlockState(putPos).getBlock() != Blocks.CHEST) {
                continue;
            }
            BlockPos kitPos = framePos.add(0, -2, 0);
            BlockState kitState = MeteorClient.mc.world.getBlockState(kitPos);
            if (!(kitState.isAir() || kitState.getBlock() instanceof ShulkerBoxBlock)) {
                continue;
            }
            BlockPos pistonPos = kitPos.add(0, -1, 0);
            if (!(MeteorClient.mc.world.getBlockState(pistonPos).getBlock() == Blocks.PISTON && kitPos.getY() == MeteorClient.mc.player.getBlockPos().getY())) {
                continue;
            }
            BlockPos btnPos = kitPos.offset(frame.getFacing());
            BlockPos takePos = putPos.add(0, -2, 0);
            if (!(MeteorClient.mc.world.getBlockState(btnPos).getBlock() instanceof ButtonBlock)) {
                continue;
            }

            StoragePos storagePos = new StoragePos(StorageItem.valueOf(itemBo), framePos, putPos, takePos, kitPos, btnPos);
            StoragePos existing = result.get(itemBo);
            if (existing == null) {
                result.put(itemBo, storagePos);
            } else {
                ChatUtils.warning("存在多个位置: %s", itemBo.getName());
                double newDistance = storagePos.getBtnPos().toCenterPos().distanceTo(playerEyePos);
                double oldDistance = existing.getBtnPos().toCenterPos().distanceTo(playerEyePos);
                if (newDistance < oldDistance) {
                    result.put(itemBo, storagePos);
                }
            }
        }

        return result;
    }

    /**
     * 掃描普通卸貨機器（按鈕在箱子旁 2 格）。
     */
    public static Map<ItemBo, StoragePos> scanFrames(int range, int verticalRange) {
        BlockPos playerPos = MeteorClient.mc.player.getBlockPos();
        int x = playerPos.getX();
        int y = playerPos.getY();
        int z = playerPos.getZ();
        List<ItemFrameEntity> frames = MeteorClient.mc
            .world
            .getEntitiesByClass(
                ItemFrameEntity.class, new Box(x - range, y, z - range, x + range, y + verticalRange, z + range), value -> !value.getHeldItemStack().isEmpty()
            );
        Vec3d playerEyePos = MeteorClient.mc.player.getEntityPos();
        Map<ItemBo, StoragePos> result = new HashMap<>();

        for (ItemFrameEntity frame : frames) {
            ItemStack stack = frame.getHeldItemStack();
            ItemBo itemBo = new ItemBo(stack);
            BlockPos framePos = frame.getBlockPos();
            BlockPos attachedPos = frame.getAttachedBlockPos();
            Direction facing = frame.getFacing();
            BlockPos putPos = attachedPos.add(0, 1, 0).offset(facing.getOpposite());
            if (MeteorClient.mc.world.getBlockState(putPos).getBlock() != Blocks.CHEST) {
                continue;
            }
            BlockPos kitPos = framePos.add(0, -2, 0);
            BlockState kitState = MeteorClient.mc.world.getBlockState(kitPos);
            if (!(kitState.isAir() || kitState.getBlock() instanceof ShulkerBoxBlock) || kitPos.getY() != MeteorClient.mc.player.getBlockPos().getY()) {
                continue;
            }
            BlockPos btnPos = kitPos.offset(facing, 2);
            BlockPos takePos = putPos.add(0, -2, 0);

            StoragePos storagePos = new StoragePos(StorageItem.valueOf(itemBo), framePos, putPos, takePos, kitPos, btnPos);
            StoragePos existing = result.get(itemBo);
            if (existing == null) {
                result.put(itemBo, storagePos);
            } else {
                ChatUtils.warning("存在多个位置: %s", itemBo.getName());
                double newDistance = storagePos.getBtnPos().toCenterPos().distanceTo(playerEyePos);
                double oldDistance = existing.getBtnPos().toCenterPos().distanceTo(playerEyePos);
                if (newDistance < oldDistance) {
                    result.put(itemBo, storagePos);
                }
            }
        }

        return result;
    }

    /**
     * 掃描展示框下方可放潛影盒的位置（卸貨點）。
     */
    public static Map<ItemBo, BlockPos> getItemFrameKitPosMap(int range) {
        List<ItemFrameEntity> frames = MeteorClient.mc.world.getEntitiesByClass(ItemFrameEntity.class, MeteorClient.mc.player.getBoundingBox().expand(range), value -> true);
        Map<ItemBo, BlockPos> kitPosMap = new HashMap<>();
        Vec3d playerEyePos = MeteorClient.mc.player.getEntityPos();

        for (ItemFrameEntity frame : frames) {
            ItemStack stack = frame.getHeldItemStack();
            if (!stack.isEmpty()) {
                BlockPos framePos = frame.getBlockPos();
                BlockPos putPos = framePos.offset(Axis.Y, -2);
                BlockState putPosState = MeteorClient.mc.world.getBlockState(putPos);
                if (HeItemUtils.isShulkerBox(putPosState.getBlock().asItem())) {
                    ItemBo itemBo = new ItemBo(stack);
                    BlockPos existing = kitPosMap.get(itemBo);
                    if (existing == null) {
                        kitPosMap.put(itemBo, putPos);
                    } else {
                        ChatUtils.warning("存在多个卸货点: " + itemBo.getName());
                        double newDistance = putPos.toCenterPos().distanceTo(playerEyePos);
                        double oldDistance = existing.toCenterPos().distanceTo(playerEyePos);
                        if (newDistance < oldDistance) {
                            kitPosMap.put(itemBo, putPos);
                        }
                    }
                }
            }
        }

        if (kitPosMap.isEmpty()) {
            ChatUtils.warning("没有符合条件的盒子");
        } else {
            StringBuilder builder = new StringBuilder();

            for (ItemBo itemBo : kitPosMap.keySet()) {
                builder.append(',').append(itemBo.getName());
            }

            ChatUtils.info("成功识别: " + builder.substring(1));
        }

        return kitPosMap;
    }

    /**
     * 取得與展示框所在箱子成對的另一半箱子位置。
     */
    public static Optional<BlockPos> getOtherChestPos(ItemFrameEntity itemFrame) {
        BlockPos attachedPos = itemFrame.getAttachedBlockPos();
        if (attachedPos == null) {
            return Optional.empty();
        }
        BlockPos chestPos = attachedPos.offset(itemFrame.getFacing().getOpposite());
        BlockState chestState = MeteorClient.mc.world.getBlockState(chestPos);
        if (chestState.getBlock() != Blocks.CHEST) {
            return Optional.empty();
        }
        ChestType chestType = chestState.get(ChestBlock.CHEST_TYPE);
        if (chestType == ChestType.SINGLE) {
            return Optional.empty();
        }
        if (!(MeteorClient.mc.world.getBlockEntity(chestPos) instanceof ChestBlockEntity)) {
            return Optional.empty();
        }

        Direction facing = chestState.get(ChestBlock.FACING);
        BlockPos otherPos = null;
        if (chestType == ChestType.LEFT) {
            otherPos = getRightChestPos(chestPos, facing);
        } else if (chestType == ChestType.RIGHT) {
            otherPos = getLeftChestPos(chestPos, facing);
        }

        if (otherPos == null) {
            return Optional.empty();
        }
        BlockState otherState = MeteorClient.mc.world.getBlockState(otherPos);
        if (otherState.getBlock() != Blocks.CHEST) {
            return Optional.empty();
        }
        ChestType otherChestType = otherState.get(ChestBlock.CHEST_TYPE);
        if (otherChestType == ChestType.SINGLE) {
            return Optional.empty();
        }
        Direction otherFacing = otherState.get(ChestBlock.FACING);
        if (facing != otherFacing) {
            return Optional.empty();
        }

        boolean typesMatch = chestType == ChestType.LEFT && otherChestType == ChestType.RIGHT || chestType == ChestType.RIGHT && otherChestType == ChestType.LEFT;
        return typesMatch ? Optional.of(otherPos) : Optional.empty();
    }

    public static Vec3d getCameraPos() {
        Freecam freecam = Modules.get().get(Freecam.class);
        return freecam != null && freecam.isActive() ? new Vec3d(freecam.pos.x, freecam.pos.y, freecam.pos.z) : MeteorClient.mc.player.getEntityPos();
    }

    public static BlockPos getBlockPos(Vec3d pos) {
        int playerY = MeteorClient.mc.player.getBlockY();
        if (pos.y < playerY - 0.75 || pos.y > playerY + 2.3) {
            return null;
        }
        double range = 2.030625;
        Vec3d playerPos = MeteorClient.mc.player.getEntityPos();
        BlockPos floored = BlockPos.ofFloored(pos);
        BlockPos nearest = null;
        double minDistance = Double.MAX_VALUE;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos candidate = floored.add(dx, 0, dz).withY(playerY);
                double dX = candidate.getX() + 0.5 - pos.x;
                double dZ = candidate.getZ() + 0.5 - pos.z;
                if (!(dX * dX + dZ * dZ > range) && isStandableSpot(candidate)) {
                    double distance = candidate.toCenterPos().squaredDistanceTo(playerPos);
                    if (distance < minDistance) {
                        minDistance = distance;
                        nearest = candidate;
                    }
                }
            }
        }

        return nearest;
    }

    private static BlockPos getRightChestPos(BlockPos pos, Direction facing) {
        return switch (facing) {
            case NORTH -> pos.east();
            case SOUTH -> pos.west();
            case WEST -> pos.north();
            case EAST -> pos.south();
            default -> null;
        };
    }

    private static BlockPos getLeftChestPos(BlockPos pos, Direction facing) {
        return switch (facing) {
            case NORTH -> pos.west();
            case SOUTH -> pos.east();
            case WEST -> pos.south();
            case EAST -> pos.north();
            default -> null;
        };
    }

    private static boolean isStandableSpot(BlockPos pos) {
        if (!MeteorClient.mc.world.getBlockState(pos).getCollisionShape(MeteorClient.mc.world, pos).isEmpty()) {
            return false;
        }
        BlockPos upPos = pos.up();
        if (!MeteorClient.mc.world.getBlockState(upPos).getCollisionShape(MeteorClient.mc.world, upPos).isEmpty()) {
            return false;
        }
        BlockPos downPos = pos.down();
        return !MeteorClient.mc.world.getBlockState(downPos).getCollisionShape(MeteorClient.mc.world, downPos).isEmpty();
    }
}

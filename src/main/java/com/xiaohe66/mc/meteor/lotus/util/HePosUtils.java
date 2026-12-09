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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownExperienceBottle;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public class HePosUtils {
    public static boolean isEntityInside(BlockPos pos, BlockState state) {
        VoxelShape shape = state.getCollisionShape(MeteorClient.mc.level, pos);
        if (shape.isEmpty()) {
            return false;
        }
        shape = shape.move(pos.getX(), pos.getY(), pos.getZ());
        AABB box = new AABB(pos);

        for (Entity entity : MeteorClient.mc
            .level
            .getEntities(
                (Entity) null,
                box,
                value -> value.isAlive()
                    && !(value instanceof ItemEntity)
                    && !(value instanceof ExperienceOrb)
                    && !(value instanceof ThrownExperienceBottle)
                    && !(value instanceof Arrow)
                    && !(value instanceof EndCrystal)
            )) {
            if (Shapes.joinIsNotEmpty(shape, Shapes.create(entity.getBoundingBox()), BooleanOp.AND)) {
                return true;
            }
        }

        return false;
    }

    /**
     * 掃描活塞式卸貨機器（按鈕在箱子旁 1 格）。
     */
    public static Map<ItemBo, StoragePos> scanFramesPiston(int range, int verticalRange) {
        BlockPos playerPos = MeteorClient.mc.player.blockPosition();
        int x = playerPos.getX();
        int y = playerPos.getY();
        int z = playerPos.getZ();
        List<ItemFrame> frames = MeteorClient.mc
            .level
            .getEntitiesOfClass(
                ItemFrame.class, new AABB(x - range, y, z - range, x + range, y + verticalRange, z + range), value -> !value.getItem().isEmpty()
            );
        Vec3 playerEyePos = MeteorClient.mc.player.position();
        Map<ItemBo, StoragePos> result = new HashMap<>();

        for (ItemFrame frame : frames) {
            ItemStack stack = frame.getItem();
            ItemBo itemBo = new ItemBo(stack);
            BlockPos framePos = frame.blockPosition();
            BlockPos attachedPos = frame.getPos();
            BlockPos putPos = attachedPos.above().relative(frame.getDirection().getOpposite());
            if (MeteorClient.mc.level.getBlockState(putPos).getBlock() != Blocks.CHEST) {
                continue;
            }
            BlockPos kitPos = framePos.below(2);
            BlockState kitState = MeteorClient.mc.level.getBlockState(kitPos);
            if (!(kitState.isAir() || kitState.getBlock() instanceof ShulkerBoxBlock)) {
                continue;
            }
            BlockPos pistonPos = kitPos.below();
            if (!(MeteorClient.mc.level.getBlockState(pistonPos).getBlock() == Blocks.PISTON && kitPos.getY() == MeteorClient.mc.player.blockPosition().getY())) {
                continue;
            }
            BlockPos btnPos = kitPos.relative(frame.getDirection());
            BlockPos takePos = putPos.below(2);
            if (!(MeteorClient.mc.level.getBlockState(btnPos).getBlock() instanceof ButtonBlock)) {
                continue;
            }

            StoragePos storagePos = new StoragePos(StorageItem.valueOf(itemBo), framePos, putPos, takePos, kitPos, btnPos);
            StoragePos existing = result.get(itemBo);
            if (existing == null) {
                result.put(itemBo, storagePos);
            } else {
                ChatUtils.warning("存在多个位置: %s", itemBo.getName());
                double newDistance = storagePos.getBtnPos().getCenter().distanceTo(playerEyePos);
                double oldDistance = existing.getBtnPos().getCenter().distanceTo(playerEyePos);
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
        BlockPos playerPos = MeteorClient.mc.player.blockPosition();
        int x = playerPos.getX();
        int y = playerPos.getY();
        int z = playerPos.getZ();
        List<ItemFrame> frames = MeteorClient.mc
            .level
            .getEntitiesOfClass(
                ItemFrame.class, new AABB(x - range, y, z - range, x + range, y + verticalRange, z + range), value -> !value.getItem().isEmpty()
            );
        Vec3 playerEyePos = MeteorClient.mc.player.position();
        Map<ItemBo, StoragePos> result = new HashMap<>();

        for (ItemFrame frame : frames) {
            ItemStack stack = frame.getItem();
            ItemBo itemBo = new ItemBo(stack);
            BlockPos framePos = frame.blockPosition();
            BlockPos attachedPos = frame.getPos();
            Direction facing = frame.getDirection();
            BlockPos putPos = attachedPos.above().relative(facing.getOpposite());
            if (MeteorClient.mc.level.getBlockState(putPos).getBlock() != Blocks.CHEST) {
                continue;
            }
            BlockPos kitPos = framePos.below(2);
            BlockState kitState = MeteorClient.mc.level.getBlockState(kitPos);
            if (!(kitState.isAir() || kitState.getBlock() instanceof ShulkerBoxBlock) || kitPos.getY() != MeteorClient.mc.player.blockPosition().getY()) {
                continue;
            }
            BlockPos btnPos = kitPos.relative(facing, 2);
            BlockPos takePos = putPos.below(2);

            StoragePos storagePos = new StoragePos(StorageItem.valueOf(itemBo), framePos, putPos, takePos, kitPos, btnPos);
            StoragePos existing = result.get(itemBo);
            if (existing == null) {
                result.put(itemBo, storagePos);
            } else {
                ChatUtils.warning("存在多个位置: %s", itemBo.getName());
                double newDistance = storagePos.getBtnPos().getCenter().distanceTo(playerEyePos);
                double oldDistance = existing.getBtnPos().getCenter().distanceTo(playerEyePos);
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
        List<ItemFrame> frames = MeteorClient.mc.level.getEntitiesOfClass(ItemFrame.class, MeteorClient.mc.player.getBoundingBox().inflate(range), value -> true);
        Map<ItemBo, BlockPos> kitPosMap = new HashMap<>();
        Vec3 playerEyePos = MeteorClient.mc.player.position();

        for (ItemFrame frame : frames) {
            ItemStack stack = frame.getItem();
            if (!stack.isEmpty()) {
                BlockPos framePos = frame.blockPosition();
                BlockPos putPos = framePos.relative(Direction.Axis.Y, -2);
                BlockState putPosState = MeteorClient.mc.level.getBlockState(putPos);
                if (HeItemUtils.isShulkerBox(putPosState.getBlock().asItem())) {
                    ItemBo itemBo = new ItemBo(stack);
                    BlockPos existing = kitPosMap.get(itemBo);
                    if (existing == null) {
                        kitPosMap.put(itemBo, putPos);
                    } else {
                        ChatUtils.warning("存在多个卸货点: " + itemBo.getName());
                        double newDistance = putPos.getCenter().distanceTo(playerEyePos);
                        double oldDistance = existing.getCenter().distanceTo(playerEyePos);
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
    public static Optional<BlockPos> getOtherChestPos(ItemFrame itemFrame) {
        BlockPos attachedPos = itemFrame.getPos();
        if (attachedPos == null) {
            return Optional.empty();
        }
        BlockPos chestPos = attachedPos.relative(itemFrame.getDirection().getOpposite());
        BlockState chestState = MeteorClient.mc.level.getBlockState(chestPos);
        if (chestState.getBlock() != Blocks.CHEST) {
            return Optional.empty();
        }
        ChestType chestType = chestState.getValue(ChestBlock.TYPE);
        if (chestType == ChestType.SINGLE) {
            return Optional.empty();
        }
        if (!(MeteorClient.mc.level.getBlockEntity(chestPos) instanceof ChestBlockEntity)) {
            return Optional.empty();
        }

        Direction facing = chestState.getValue(ChestBlock.FACING);
        BlockPos otherPos = null;
        if (chestType == ChestType.LEFT) {
            otherPos = getRightChestPos(chestPos, facing);
        } else if (chestType == ChestType.RIGHT) {
            otherPos = getLeftChestPos(chestPos, facing);
        }

        if (otherPos == null) {
            return Optional.empty();
        }
        BlockState otherState = MeteorClient.mc.level.getBlockState(otherPos);
        if (otherState.getBlock() != Blocks.CHEST) {
            return Optional.empty();
        }
        ChestType otherChestType = otherState.getValue(ChestBlock.TYPE);
        if (otherChestType == ChestType.SINGLE) {
            return Optional.empty();
        }
        Direction otherFacing = otherState.getValue(ChestBlock.FACING);
        if (facing != otherFacing) {
            return Optional.empty();
        }

        boolean typesMatch = chestType == ChestType.LEFT && otherChestType == ChestType.RIGHT || chestType == ChestType.RIGHT && otherChestType == ChestType.LEFT;
        return typesMatch ? Optional.of(otherPos) : Optional.empty();
    }

    public static Vec3 getCameraPos() {
        Freecam freecam = Modules.get().get(Freecam.class);
        return freecam != null && freecam.isActive() ? new Vec3(freecam.pos.x, freecam.pos.y, freecam.pos.z) : MeteorClient.mc.player.position();
    }

    public static BlockPos getBlockPos(Vec3 pos) {
        int playerY = MeteorClient.mc.player.getBlockY();
        if (pos.y < playerY - 0.75 || pos.y > playerY + 2.3) {
            return null;
        }
        double range = 2.030625;
        Vec3 playerPos = MeteorClient.mc.player.position();
        BlockPos floored = BlockPos.containing(pos);
        BlockPos nearest = null;
        double minDistance = Double.MAX_VALUE;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos candidate = floored.offset(dx, 0, dz).atY(playerY);
                double dX = candidate.getX() + 0.5 - pos.x;
                double dZ = candidate.getZ() + 0.5 - pos.z;
                if (!(dX * dX + dZ * dZ > range) && isStandableSpot(candidate)) {
                    double distance = candidate.getCenter().distanceToSqr(playerPos);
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
        if (!MeteorClient.mc.level.getBlockState(pos).getCollisionShape(MeteorClient.mc.level, pos).isEmpty()) {
            return false;
        }
        BlockPos upPos = pos.above();
        if (!MeteorClient.mc.level.getBlockState(upPos).getCollisionShape(MeteorClient.mc.level, upPos).isEmpty()) {
            return false;
        }
        BlockPos downPos = pos.below();
        return !MeteorClient.mc.level.getBlockState(downPos).getCollisionShape(MeteorClient.mc.level, downPos).isEmpty();
    }
}

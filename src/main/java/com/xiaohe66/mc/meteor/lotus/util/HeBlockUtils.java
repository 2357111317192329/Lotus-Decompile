package com.xiaohe66.mc.meteor.lotus.util;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.EnchantingTableBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public class HeBlockUtils {
    /**
     * 玩家是否正按著潛行鍵且處於潛行狀態（工作區版本特有的判斷）。
     */
    public static boolean isSneaking() {
        return MeteorClient.mc.options.keyShift.isDown() && MeteorClient.mc.player.isShiftKeyDown();
    }

    public static boolean isClickable(BlockPos pos) {
        return isClickable(pos, false);
    }

    public static boolean isClickable(BlockPos pos, boolean allowClick) {
        BlockState state = MeteorClient.mc.level.getBlockState(pos);
        if (state.getShape(MeteorClient.mc.level, pos).isEmpty()) {
            return false;
        }
        if (allowClick) {
            return true;
        }
        Block block = state.getBlock();
        return isInteractableBlock(block) ? isSneaking() : true;
    }

    public static boolean isReplaceable(BlockPos pos) {
        return MeteorClient.mc.level.getBlockState(pos).canBeReplaced();
    }

    public static boolean hasLineOfSight(Vec3 target, Direction side) {
        if (side == null) {
            return false;
        }
        BlockHitResult result = MeteorClient.mc
            .level
            .clip(
                new ClipContext(
                    MeteorClient.mc.player.getEyePosition(), target, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, MeteorClient.mc.player
                )
            );
        return result == null || result.getType() == Type.MISS;
    }

    public static void open(BlockPos pos) {
        Direction clickSide = findClickSide(pos);
        if (clickSide != null) {
            open(pos, clickSide);
        } else {
            ChatUtils.warning("未找到合适的点击面");
        }
    }

    public static void open(BlockPos pos, Direction side) {
        HeRotationUtils.keepRotation(pos, side);
        Vec3i vector = side.getUnitVec3i();
        double offset = 0.45;
        Vec3 hitPos = new Vec3(pos.getX() + 0.5 + vector.getX() * offset, pos.getY() + 0.5 + vector.getY() * offset, pos.getZ() + 0.5 + vector.getZ() * offset);
        open(pos, side, hitPos);
    }

    public static void open(BlockPos pos, Direction side, Vec3 hitPos) {
        BlockHitResult result = new BlockHitResult(hitPos, side, pos, false);
        MeteorClient.mc.gameMode.useItemOn(MeteorClient.mc.player, InteractionHand.MAIN_HAND, result);
    }

    public static boolean clickAdjacentBlock(BlockPos pos) {
        Direction clickSide = getClickSide(pos);
        if (clickSide == null) {
            return false;
        }
        BlockPos neighborPos = pos.relative(clickSide.getOpposite());
        return clickBlock(neighborPos, clickSide);
    }

    public static boolean clickAdjacentBlock(BlockPos pos, Direction side) {
        BlockPos neighborPos = pos.relative(side);
        return clickBlock(neighborPos, side.getOpposite());
    }

    public static boolean clickBlock(BlockPos pos, Direction side) {
        Vec3 hitPos = getClickPoint(pos, side);
        return clickBlock(pos, side, hitPos);
    }

    @Deprecated
    public static boolean place(BlockPos pos, int slot, boolean checkEntities, Direction side) {
        if (slot < 0 || slot > 8) {
            return false;
        }
        Block toPlace = Blocks.OBSIDIAN;
        Inventory inventory = MeteorClient.mc.player.getInventory();
        ItemStack stack = inventory.getItem(slot);
        if (stack.getItem() instanceof BlockItem blockItem) {
            toPlace = blockItem.getBlock();
        }

        if (!BlockUtils.canPlaceBlock(pos, checkEntities, toPlace)) {
            return false;
        }
        BlockPos neighborPos = pos.relative(side);
        Vec3i vector = side.getOpposite().getUnitVec3i();
        double offset = 0.45;
        Vec3 hitPos = new Vec3(
            neighborPos.getX() + 0.5 + vector.getX() * offset, neighborPos.getY() + 0.5 + vector.getY() * offset, neighborPos.getZ() + 0.5 + vector.getZ() * offset
        );
        BlockHitResult result = new BlockHitResult(hitPos, side.getOpposite(), neighborPos, false);
        if (inventory.getSelectedSlot() != slot) {
            InvUtils.swap(slot, false);
        }

        HeRotationUtils.rotate(hitPos, () -> BlockUtils.interact(result, InteractionHand.MAIN_HAND, true));
        return true;
    }

    public static boolean placeBlock(BlockPos pos, Direction faceDirection) {
        Direction clickSide = getClickSide(pos);
        if (clickSide == null) {
            return false;
        }
        BlockPos neighborPos = pos.relative(clickSide.getOpposite());
        return placeBlock(neighborPos, clickSide, faceDirection, Vec3.ZERO);
    }

    public static boolean placeBlock(BlockPos pos, Direction faceDirection, Direction blockFacing) {
        BlockPos neighborPos = pos.relative(blockFacing);
        return placeBlock(neighborPos, blockFacing.getOpposite(), faceDirection, Vec3.ZERO);
    }

    public static boolean placeSlab(BlockPos pos, BlockState state) {
        if (!state.hasProperty(BlockStateProperties.SLAB_TYPE)) {
            return clickAdjacentBlock(pos);
        }
        SlabType slabType = state.getValue(BlockStateProperties.SLAB_TYPE);
        Direction clickSide = getSlabPlaceDirection(pos, slabType == SlabType.TOP);
        if (clickSide == null) {
            return false;
        }
        BlockPos neighborPos = pos.relative(clickSide.getOpposite());
        if (slabType == SlabType.TOP || slabType == SlabType.BOTTOM) {
            double yOffset = slabType == SlabType.TOP ? 0.25 : -0.25;
            return clickBlock(neighborPos, clickSide, getClickPoint(neighborPos, clickSide).add(0.0, yOffset, 0.0));
        }
        if (slabType == SlabType.DOUBLE) {
            return clickBlockWithOffset(neighborPos, clickSide, new Vec3(0.0, 0.25, 0.0));
        }
        return clickAdjacentBlock(pos);
    }

    public static boolean placeStairs(BlockPos pos, BlockState state) {
        Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        Half blockHalf = state.getValue(BlockStateProperties.HALF);
        if (blockHalf == Half.TOP) {
            Direction clickSide = getSlabPlaceDirection(pos, true);
            if (clickSide == null) {
                return false;
            }
            BlockPos neighborPos = pos.relative(clickSide.getOpposite());
            return placeBlock(neighborPos, clickSide, facing, new Vec3(0.0, 0.25, 0.0));
        }
        Direction clickSide = getSlabPlaceDirection(pos, false);
        if (clickSide == null) {
            return false;
        }
        BlockPos neighborPos = pos.relative(clickSide.getOpposite());
        return placeBlock(neighborPos, clickSide, facing, new Vec3(0.0, -0.25, 0.0));
    }

    public static boolean placeTorch(BlockPos pos, BlockState state) {
        if (isWallTorch(state.getBlock())) {
            Direction facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING);
            BlockPos wallPos = pos.relative(facing.getOpposite());
            BlockState wallState = MeteorClient.mc.level.getBlockState(wallPos);
            if (wallState.isAir() || !wallState.getFluidState().isEmpty()) {
                return false;
            }
            if (hasLineOfSight(wallPos, facing)) {
                return clickBlock(wallPos, facing);
            }
            return false;
        }
        BlockPos downPos = pos.below();
        BlockState downState = MeteorClient.mc.level.getBlockState(downPos);
        boolean supported = !downState.isAir() && Block.canSupportCenter(MeteorClient.mc.level, downPos, Direction.UP);
        if (supported && hasLineOfSight(downPos, Direction.UP)) {
            return clickBlock(downPos, Direction.UP);
        }
        return false;
    }

    public static boolean placeHopper(BlockPos pos, BlockState state) {
        Vec3 hitPos = getHopperClickPoint(pos, state);
        if (hitPos == null) {
            return false;
        }
        Direction facing = state.getValue(BlockStateProperties.FACING_HOPPER);
        return clickBlock(pos.relative(facing), facing.getOpposite(), hitPos);
    }

    public static Vec3 getHopperClickPoint(BlockPos pos, BlockState state) {
        Direction facing = state.getValue(BlockStateProperties.FACING_HOPPER);
        BlockPos targetPos = pos.relative(facing);
        BlockState targetState = MeteorClient.mc.level.getBlockState(targetPos);
        if (targetState.isAir() || !targetState.getFluidState().isEmpty()) {
            return null;
        }
        Direction clickSide = facing.getOpposite();
        return findVisiblePoint(getClickPoint(targetPos, clickSide), clickSide, true);
    }

    public static Direction getSlabPlaceDirection(BlockPos pos, boolean isTopHalf) {
        Set<Direction> visibleSides = getVisibleDirections(MeteorClient.mc.player.getEyePosition(), pos.getCenter());
        if (visibleSides.remove(Direction.DOWN) && isTopHalf) {
            BlockState state = MeteorClient.mc.level.getBlockState(pos.above());
            if (isSolid(state)) {
                return Direction.DOWN;
            }
        }

        if (visibleSides.remove(Direction.UP) && !isTopHalf) {
            BlockState state = MeteorClient.mc.level.getBlockState(pos.below());
            if (isSolid(state)) {
                return Direction.UP;
            }
        }

        for (Direction direction : visibleSides) {
            BlockState neighborState = MeteorClient.mc.level.getBlockState(pos.relative(direction.getOpposite()));
            if (!isSolid(neighborState)) {
                continue;
            }

            if (!(neighborState.getBlock() instanceof SlabBlock)) {
                return direction;
            }

            SlabType slabType = neighborState.getValue(BlockStateProperties.SLAB_TYPE);
            if (slabType == SlabType.DOUBLE || slabType == SlabType.BOTTOM && !isTopHalf || slabType == SlabType.TOP && isTopHalf) {
                return direction;
            }
        }

        return null;
    }

    public static boolean isNotSolid(BlockState state) {
        return !isSolid(state);
    }

    public static boolean isSolid(BlockState state) {
        return !state.isAir() && state.getFluidState().isEmpty();
    }

    public static boolean isAboveClear(BlockPos pos) {
        BlockPos upPos = pos.above();
        return MeteorClient.mc.level.getBlockState(upPos).getCollisionShape(MeteorClient.mc.level, upPos).isEmpty();
    }

    public static boolean isReplaceable(BlockState state, BlockPos pos) {
        return state.getCollisionShape(MeteorClient.mc.level, pos).isEmpty() && state.getFluidState().isEmpty();
    }

    public static boolean isRail(BlockState state) {
        return state.is(BlockTags.RAILS);
    }

    public static boolean isTorch(Block block) {
        return block == Blocks.TORCH
            || block == Blocks.WALL_TORCH
            || block == Blocks.REDSTONE_TORCH
            || block == Blocks.REDSTONE_WALL_TORCH
            || block == Blocks.SOUL_TORCH
            || block == Blocks.SOUL_WALL_TORCH;
    }

    public static boolean isWallTorch(Block block) {
        return block == Blocks.WALL_TORCH || block == Blocks.REDSTONE_WALL_TORCH || block == Blocks.SOUL_WALL_TORCH;
    }

    public static List<BlockPos> listPosInSphere(int range, BlockPos pos) {
        Vec3 center = pos.getCenter();
        List<BlockPos> posList = new ArrayList<>();

        for (int x = pos.getX() - range; x < pos.getX() + range; x++) {
            for (int z = pos.getZ() - range; z < pos.getZ() + range; z++) {
                for (int y = pos.getY() - range; y < pos.getY() + range; y++) {
                    BlockPos curPos = new BlockPos(x, y, z);
                    if (!(curPos.getCenter().distanceTo(center) > range) && !posList.contains(curPos)) {
                        posList.add(curPos);
                    }
                }
            }
        }

        return posList;
    }

    public static List<BlockPos> listPosInSphere(int xRange, int yRange, BlockPos pos) {
        List<BlockPos> posList = new ArrayList<>();

        for (int x = pos.getX() - xRange; x < pos.getX() + xRange; x++) {
            for (int z = pos.getZ() - xRange; z < pos.getZ() + xRange; z++) {
                for (int y = pos.getY() - yRange; y < pos.getY() + yRange; y++) {
                    BlockPos curPos = new BlockPos(x, y, z);
                    posList.add(curPos);
                }
            }
        }

        return posList;
    }

    public static Direction getBlockFacingDirection(BlockState state) {
        if (state.hasProperty(BlockStateProperties.FACING)) {
            return state.getValue(BlockStateProperties.FACING);
        } else if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return state.getValue(BlockStateProperties.HORIZONTAL_FACING);
        } else if (state.hasProperty(BlockStateProperties.AXIS)) {
            Direction.Axis axis = state.getValue(BlockStateProperties.AXIS);
            return Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE);
        } else {
            return null;
        }
    }

    public static Vec3 getFaceCenter(BlockPos pos, Direction direction) {
        AABB bounds = MeteorClient.mc.level.getBlockState(pos).getShape(MeteorClient.mc.level, pos).bounds();
        double x = pos.getX() + bounds.minX + (bounds.maxX - bounds.minX) * 0.5;
        double y = pos.getY() + bounds.minY + (bounds.maxY - bounds.minY) * 0.5;
        double z = pos.getZ() + bounds.minZ + (bounds.maxZ - bounds.minZ) * 0.5;
        return new Vec3(
            x + direction.getStepX() * (bounds.maxX - bounds.minX) * 0.5,
            y + direction.getStepY() * (bounds.maxY - bounds.minY) * 0.5,
            z + direction.getStepZ() * (bounds.maxZ - bounds.minZ) * 0.5
        );
    }

    public static BlockPos getCanStandPos(BlockPos pos, int range) {
        for (int x = pos.getX() - range; x <= pos.getX() + range; x++) {
            for (int z = pos.getZ() - range; z <= pos.getZ() + range; z++) {
                BlockPos curPos = new BlockPos(x, pos.getY(), z);
                if (canStand(curPos)) {
                    return curPos;
                }
            }
        }

        return null;
    }

    public static boolean canStand(BlockPos pos) {
        return MeteorClient.mc.level.getBlockState(pos).isAir() && MeteorClient.mc.level.getBlockState(pos.above()).isAir();
    }

    public static Block getBlock(BlockPos pos) {
        return MeteorClient.mc.level.getBlockState(pos).getBlock();
    }

    public static Direction getClickSide(BlockPos pos) {
        Set<Direction> visibleSides = getVisibleDirections(MeteorClient.mc.player.getEyePosition(), pos.getCenter());

        for (Direction direction : Direction.values()) {
            BlockState state = MeteorClient.mc.level.getBlockState(pos.relative(direction));
            if (!state.isAir()) {
                Block block = state.getBlock();
                if (!(block instanceof LiquidBlock) && (!isInteractableBlock(block) || isSneaking()) && visibleSides.contains(direction.getOpposite())) {
                    return direction.getOpposite();
                }
            }
        }

        return null;
    }

    public static Set<Direction> getVisibleDirections(Vec3 from, Vec3 to) {
        return getVisibleDirections(from.x, from.y, from.z, to.x, to.y, to.z);
    }

    public static Set<Direction> getVisibleDirections(double fromX, double fromY, double fromZ, double toX, double toY, double toZ) {
        double dx = fromX - toX;
        double dy = fromY - toY;
        double dz = fromZ - toZ;
        Set<Direction> directions = new HashSet<>(6);
        if (dy > 0.5) {
            directions.add(Direction.UP);
        } else if (dy < -0.5) {
            directions.add(Direction.DOWN);
        } else {
            directions.add(Direction.UP);
            directions.add(Direction.DOWN);
        }

        if (dx > 0.5) {
            directions.add(Direction.EAST);
        } else if (dx < -0.5) {
            directions.add(Direction.WEST);
        } else {
            directions.add(Direction.EAST);
            directions.add(Direction.WEST);
        }

        if (dz > 0.5) {
            directions.add(Direction.SOUTH);
        } else if (dz < -0.5) {
            directions.add(Direction.NORTH);
        } else {
            directions.add(Direction.SOUTH);
            directions.add(Direction.NORTH);
        }

        return directions;
    }

    public static Direction getPlaceSide(BlockPos pos, double maxDistance, double unused) {
        double nearestDistance = 2.147483647E9;
        Direction bestSide = null;
        Vec3 eyePos = MeteorClient.mc.player.getEyePosition();
        Set<Direction> visibleSides = getVisibleDirections(eyePos, pos.getCenter());

        for (Direction direction : Direction.values()) {
            if (visibleSides.contains(direction.getOpposite())) {
                BlockPos neighborPos = pos.relative(direction);
                if (isClickable(neighborPos) && !isReplaceable(neighborPos)) {
                    Vec3 clickPoint = getClickPoint(neighborPos, direction.getOpposite());
                    if (hasLineOfSight(clickPoint, direction.getOpposite())) {
                        double distance = eyePos.distanceToSqr(clickPoint);
                        if (!(Mth.sqrt((float)distance) > maxDistance) && distance < nearestDistance) {
                            bestSide = direction;
                            nearestDistance = distance;
                        }
                    }
                }
            }
        }

        return bestSide;
    }

    public static float getDirectionYaw(Direction direction) {
        if (direction == null) {
            return 0.0F;
        } else {
            return switch (direction) {
                case NORTH -> 180.0F;
                case WEST -> 90.0F;
                case EAST -> -90.0F;
                default -> 0.0F;
            };
        }
    }

    public static boolean isContainer(BlockPos pos) {
        if (!MeteorClient.mc.level.isLoaded(pos)) {
            return true;
        }
        BlockEntity blockEntity = MeteorClient.mc.level.getBlockEntity(pos);
        return blockEntity instanceof Container;
    }

    public static boolean isInteractableBlock(Block block) {
        return block instanceof ChestBlock
            || block instanceof EnderChestBlock
            || block instanceof CraftingTableBlock
            || block instanceof FurnaceBlock
            || block instanceof AnvilBlock
            || block instanceof BrewingStandBlock
            || block instanceof HopperBlock
            || block instanceof DispenserBlock
            || block instanceof EnchantingTableBlock
            || block instanceof ShulkerBoxBlock
            || block instanceof BarrelBlock
            || block instanceof BedBlock
            || block instanceof TrapDoorBlock;
    }

    public static boolean isObserverOrHopper(Block block) {
        return block == Blocks.OBSERVER || block == Blocks.HOPPER;
    }

    private static Direction findClickSide(BlockPos pos) {
        Vec3 eyePos = MeteorClient.mc.player.getEyePosition();
        Set<Direction> visibleSides = getVisibleDirections(eyePos, pos.getCenter());
        Direction airSide = null;
        double airDistance = Double.MAX_VALUE;
        Direction blockSide = null;
        double blockDistance = Double.MAX_VALUE;

        for (Direction direction : visibleSides) {
            BlockPos neighborPos = pos.relative(direction);
            BlockState neighborState = MeteorClient.mc.level.getBlockState(neighborPos);
            Vec3 faceCenter = pos.getCenter().add(direction.getStepX() * 0.5, direction.getStepY() * 0.5, direction.getStepZ() * 0.5);
            double distance = eyePos.distanceToSqr(faceCenter);
            if (neighborState.isAir()) {
                if (distance < airDistance) {
                    airDistance = distance;
                    airSide = direction;
                }
            } else if (isNonFullCube(neighborState, neighborPos) && distance < blockDistance) {
                blockDistance = distance;
                blockSide = direction;
            }
        }

        return airSide != null ? airSide : blockSide;
    }

    private static boolean clickBlockWithOffset(BlockPos pos, Direction side, Vec3 offset) {
        return clickBlock(pos, side, pos.getCenter().add(offset));
    }

    private static boolean clickBlock(BlockPos pos, Direction side, Vec3 hitPos) {
        float yaw = MeteorClient.mc.player.getYRot();
        float pitch = MeteorClient.mc.player.getXRot();
        HeRotation rotation = HeRotationUtils.getRotation(hitPos);
        HeRotationUtils.rotateSilent(rotation.getYaw(), rotation.getPitch());
        BlockHitResult result = new BlockHitResult(hitPos, side, pos, false);
        boolean clicked = interact(result);
        HeRotationUtils.rotateSilent(yaw, pitch);
        return clicked;
    }

    private static boolean interact(BlockHitResult result) {
        BlockState state = MeteorClient.mc.level.getBlockState(result.getBlockPos());
        if (isInteractableBlock(state.getBlock()) && !isSneaking()) {
            return false;
        }
        InteractionResult actionResult = MeteorClient.mc.gameMode.useItemOn(MeteorClient.mc.player, InteractionHand.MAIN_HAND, result);
        if (actionResult.consumesAction()) {
            MeteorClient.mc.player.swing(InteractionHand.MAIN_HAND);
        }
        return actionResult.consumesAction();
    }

    private static boolean placeBlock(BlockPos pos, Direction clickSide, Direction faceDirection, Vec3 offset) {
        Vec3 clickPoint = pos.getCenter().add(clickSide.getUnitVec3().scale(0.5)).add(offset);
        Vec3 visiblePoint = findVisiblePoint(clickPoint, clickSide, true);
        if (visiblePoint == null) {
            return false;
        }
        HeRotation rotation = HeRotationUtils.getRotation(visiblePoint);
        HeRotationUtils.rotateSilent(rotation.getYaw(), rotation.getPitch());
        float yaw = getDirectionYaw(faceDirection);
        float pitch = faceDirection == Direction.UP ? -90.0F : (faceDirection == Direction.DOWN ? 90.0F : 5.0F);
        HeRotationUtils.rotateSilent(yaw, pitch);
        BlockHitResult result = new BlockHitResult(visiblePoint, clickSide, pos, false);
        return interact(result);
    }

    private static boolean isNonFullCube(BlockState state, BlockPos pos) {
        if (!state.isAir() && state.getFluidState().isEmpty()) {
            VoxelShape shape = state.getShape(MeteorClient.mc.level, pos);
            return shape.isEmpty() ? false : !Block.isShapeFullBlock(shape);
        }
        return false;
    }

    private static Vec3 getClickPoint(BlockPos pos, Direction side) {
        VoxelShape shape = MeteorClient.mc.level.getBlockState(pos).getShape(MeteorClient.mc.level, pos);
        if (shape.isEmpty()) {
            return new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        }
        AABB bounds = shape.bounds();
        double halfWidth = (bounds.maxX - bounds.minX) * 0.5;
        double halfHeight = (bounds.maxY - bounds.minY) * 0.5;
        double halfDepth = (bounds.maxZ - bounds.minZ) * 0.5;
        double x = pos.getX() + bounds.minX + halfWidth;
        double y = pos.getY() + bounds.minY + halfHeight;
        double z = pos.getZ() + bounds.minZ + halfDepth;
        return new Vec3(x + side.getStepX() * halfWidth, y + side.getStepY() * halfHeight, z + side.getStepZ() * halfDepth);
    }

    private static boolean hasLineOfSight(Vec3 from, Vec3 to) {
        BlockHitResult result = MeteorClient.mc.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, MeteorClient.mc.player));
        return result == null || result.getType() == Type.MISS;
    }

    private static Vec3 findVisiblePoint(Vec3 target, Direction side, boolean includeYOffset) {
        Vec3 eyePos = MeteorClient.mc.player.getEyePosition();
        if (hasLineOfSight(eyePos, target)) {
            return target;
        }
        double xOffset = side.getAxis() == Direction.Axis.X ? 0.0 : 0.25;
        double yOffset = side.getAxis() == Direction.Axis.Y ? 0.0 : 0.25;
        double zOffset = side.getAxis() == Direction.Axis.Z ? 0.0 : 0.25;
        if (!includeYOffset) {
            yOffset = 0.0;
        }

        Vec3 visiblePoint = null;
        double nearestDistance = Double.MAX_VALUE;

        for (double offsetX : new double[]{-xOffset, 0.0, xOffset}) {
            for (double offsetY : new double[]{-yOffset, 0.0, yOffset}) {
                for (double offsetZ : new double[]{-zOffset, 0.0, zOffset}) {
                    if (offsetX != 0.0 || offsetY != 0.0 || offsetZ != 0.0) {
                        Vec3 candidate = target.add(offsetX, offsetY, offsetZ);
                        if (hasLineOfSight(eyePos, candidate)) {
                            double distance = eyePos.distanceToSqr(candidate);
                            if (distance < nearestDistance) {
                                nearestDistance = distance;
                                visiblePoint = candidate;
                            }
                        }
                    }
                }
            }
        }

        return visiblePoint;
    }

    /**
     * 檢查指定位置的點擊面（{@code side} 方向上取到的點）是否能直接看見。
     */
    private static boolean hasLineOfSight(BlockPos pos, Direction side) {
        return side != null && hasLineOfSight(getClickPoint(pos, side), side);
    }
}

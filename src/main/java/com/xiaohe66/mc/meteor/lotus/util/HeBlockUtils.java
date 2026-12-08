package com.xiaohe66.mc.meteor.lotus.util;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import net.minecraft.block.AnvilBlock;
import net.minecraft.block.BarrelBlock;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.BrewingStandBlock;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.CraftingTableBlock;
import net.minecraft.block.DispenserBlock;
import net.minecraft.block.EnchantingTableBlock;
import net.minecraft.block.EnderChestBlock;
import net.minecraft.block.FluidBlock;
import net.minecraft.block.FurnaceBlock;
import net.minecraft.block.HopperBlock;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.block.enums.SlabType;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.math.Direction.Axis;
import net.minecraft.util.math.Direction.AxisDirection;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

public class HeBlockUtils {
    /**
     * 玩家是否正按著潛行鍵且處於潛行狀態（工作區版本特有的判斷）。
     */
    public static boolean isSneaking() {
        return MeteorClient.mc.options.sneakKey.isPressed() && MeteorClient.mc.player.isSneaking();
    }

    public static boolean isClickable(BlockPos pos) {
        return isClickable(pos, false);
    }

    public static boolean isClickable(BlockPos pos, boolean allowClick) {
        BlockState state = MeteorClient.mc.world.getBlockState(pos);
        if (state.getOutlineShape(MeteorClient.mc.world, pos).isEmpty()) {
            return false;
        }
        if (allowClick) {
            return true;
        }
        Block block = state.getBlock();
        return isInteractableBlock(block) ? isSneaking() : true;
    }

    public static boolean isReplaceable(BlockPos pos) {
        return MeteorClient.mc.world.getBlockState(pos).isReplaceable();
    }

    public static boolean hasLineOfSight(Vec3d target, Direction side) {
        if (side == null) {
            return false;
        }
        BlockHitResult result = MeteorClient.mc
            .world
            .raycast(new RaycastContext(MeteorClient.mc.player.getEyePos(), target, ShapeType.COLLIDER, FluidHandling.NONE, MeteorClient.mc.player));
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
        Vec3i vector = side.getVector();
        double offset = 0.45;
        Vec3d hitPos = new Vec3d(pos.getX() + 0.5 + vector.getX() * offset, pos.getY() + 0.5 + vector.getY() * offset, pos.getZ() + 0.5 + vector.getZ() * offset);
        open(pos, side, hitPos);
    }

    public static void open(BlockPos pos, Direction side, Vec3d hitPos) {
        BlockHitResult result = new BlockHitResult(hitPos, side, pos, false);
        MeteorClient.mc.interactionManager.interactBlock(MeteorClient.mc.player, Hand.MAIN_HAND, result);
    }

    public static boolean clickAdjacentBlock(BlockPos pos) {
        Direction clickSide = getClickSide(pos);
        if (clickSide == null) {
            return false;
        }
        BlockPos neighborPos = pos.offset(clickSide.getOpposite());
        return clickBlock(neighborPos, clickSide);
    }

    public static boolean clickAdjacentBlock(BlockPos pos, Direction side) {
        BlockPos neighborPos = pos.offset(side);
        return clickBlock(neighborPos, side.getOpposite());
    }

    public static boolean clickBlock(BlockPos pos, Direction side) {
        Vec3d hitPos = getClickPoint(pos, side);
        return clickBlock(pos, side, hitPos);
    }

    @Deprecated
    public static boolean place(BlockPos pos, int slot, boolean checkEntities, Direction side) {
        if (slot < 0 || slot > 8) {
            return false;
        }
        Block toPlace = Blocks.OBSIDIAN;
        PlayerInventory inventory = MeteorClient.mc.player.getInventory();
        ItemStack stack = inventory.getStack(slot);
        if (stack.getItem() instanceof BlockItem blockItem) {
            toPlace = blockItem.getBlock();
        }

        if (!BlockUtils.canPlaceBlock(pos, checkEntities, toPlace)) {
            return false;
        }
        BlockPos neighborPos = pos.offset(side);
        Vec3i vector = side.getOpposite().getVector();
        double offset = 0.45;
        Vec3d hitPos = new Vec3d(
            neighborPos.getX() + 0.5 + vector.getX() * offset, neighborPos.getY() + 0.5 + vector.getY() * offset, neighborPos.getZ() + 0.5 + vector.getZ() * offset
        );
        BlockHitResult result = new BlockHitResult(hitPos, side.getOpposite(), neighborPos, false);
        if (inventory.getSelectedSlot() != slot) {
            InvUtils.swap(slot, false);
        }

        HeRotationUtils.rotate(hitPos, () -> BlockUtils.interact(result, Hand.MAIN_HAND, true));
        return true;
    }

    public static boolean placeBlock(BlockPos pos, Direction faceDirection) {
        Direction clickSide = getClickSide(pos);
        if (clickSide == null) {
            return false;
        }
        BlockPos neighborPos = pos.offset(clickSide.getOpposite());
        return placeBlock(neighborPos, clickSide, faceDirection, Vec3d.ZERO);
    }

    public static boolean placeBlock(BlockPos pos, Direction faceDirection, Direction blockFacing) {
        BlockPos neighborPos = pos.offset(blockFacing);
        return placeBlock(neighborPos, blockFacing.getOpposite(), faceDirection, Vec3d.ZERO);
    }

    public static boolean placeSlab(BlockPos pos, BlockState state) {
        if (!state.getProperties().contains(Properties.SLAB_TYPE)) {
            return clickAdjacentBlock(pos);
        }
        SlabType slabType = state.get(Properties.SLAB_TYPE);
        Direction clickSide = getSlabPlaceDirection(pos, slabType == SlabType.TOP);
        if (clickSide == null) {
            return false;
        }
        BlockPos neighborPos = pos.offset(clickSide.getOpposite());
        if (slabType == SlabType.TOP || slabType == SlabType.BOTTOM) {
            double yOffset = slabType == SlabType.TOP ? 0.25 : -0.25;
            return clickBlock(neighborPos, clickSide, getClickPoint(neighborPos, clickSide).add(0.0, yOffset, 0.0));
        }
        if (slabType == SlabType.DOUBLE) {
            return clickBlockWithOffset(neighborPos, clickSide, new Vec3d(0.0, 0.25, 0.0));
        }
        return clickAdjacentBlock(pos);
    }

    public static boolean placeStairs(BlockPos pos, BlockState state) {
        Direction facing = state.get(Properties.HORIZONTAL_FACING);
        BlockHalf blockHalf = state.get(Properties.BLOCK_HALF);
        if (blockHalf == BlockHalf.TOP) {
            Direction clickSide = getSlabPlaceDirection(pos, true);
            if (clickSide == null) {
                return false;
            }
            BlockPos neighborPos = pos.offset(clickSide.getOpposite());
            return placeBlock(neighborPos, clickSide, facing, new Vec3d(0.0, 0.25, 0.0));
        }
        Direction clickSide = getSlabPlaceDirection(pos, false);
        if (clickSide == null) {
            return false;
        }
        BlockPos neighborPos = pos.offset(clickSide.getOpposite());
        return placeBlock(neighborPos, clickSide, facing, new Vec3d(0.0, -0.25, 0.0));
    }

    public static boolean placeTorch(BlockPos pos, BlockState state) {
        if (isWallTorch(state.getBlock())) {
            Direction facing = state.get(Properties.HORIZONTAL_FACING);
            BlockPos wallPos = pos.offset(facing.getOpposite());
            BlockState wallState = MeteorClient.mc.world.getBlockState(wallPos);
            if (wallState.isAir() || !wallState.getFluidState().isEmpty()) {
                return false;
            }
            if (hasLineOfSight(wallPos, facing)) {
                return clickBlock(wallPos, facing);
            }
            return false;
        }
        BlockPos downPos = pos.down();
        BlockState downState = MeteorClient.mc.world.getBlockState(downPos);
        boolean supported = !downState.isAir() && Block.sideCoversSmallSquare(MeteorClient.mc.world, downPos, Direction.UP);
        if (supported && hasLineOfSight(downPos, Direction.UP)) {
            return clickBlock(downPos, Direction.UP);
        }
        return false;
    }

    public static boolean placeHopper(BlockPos pos, BlockState state) {
        Vec3d hitPos = getHopperClickPoint(pos, state);
        if (hitPos == null) {
            return false;
        }
        Direction facing = state.get(Properties.HOPPER_FACING);
        return clickBlock(pos.offset(facing), facing.getOpposite(), hitPos);
    }

    public static Vec3d getHopperClickPoint(BlockPos pos, BlockState state) {
        Direction facing = state.get(Properties.HOPPER_FACING);
        BlockPos targetPos = pos.offset(facing);
        BlockState targetState = MeteorClient.mc.world.getBlockState(targetPos);
        if (targetState.isAir() || !targetState.getFluidState().isEmpty()) {
            return null;
        }
        Direction clickSide = facing.getOpposite();
        return findVisiblePoint(getClickPoint(targetPos, clickSide), clickSide, true);
    }

    public static Direction getSlabPlaceDirection(BlockPos pos, boolean isTopHalf) {
        Set<Direction> visibleSides = getVisibleDirections(MeteorClient.mc.player.getEyePos(), pos.toCenterPos());
        if (visibleSides.remove(Direction.DOWN) && isTopHalf) {
            BlockState state = MeteorClient.mc.world.getBlockState(pos.up());
            if (isSolid(state)) {
                return Direction.DOWN;
            }
        }

        if (visibleSides.remove(Direction.UP) && !isTopHalf) {
            BlockState state = MeteorClient.mc.world.getBlockState(pos.down());
            if (isSolid(state)) {
                return Direction.UP;
            }
        }

        for (Direction direction : visibleSides) {
            BlockState neighborState = MeteorClient.mc.world.getBlockState(pos.offset(direction.getOpposite()));
            if (!isSolid(neighborState)) {
                continue;
            }

            if (!(neighborState.getBlock() instanceof SlabBlock)) {
                return direction;
            }

            SlabType slabType = neighborState.get(Properties.SLAB_TYPE);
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
        BlockPos upPos = pos.up();
        return MeteorClient.mc.world.getBlockState(upPos).getCollisionShape(MeteorClient.mc.world, upPos).isEmpty();
    }

    public static boolean isReplaceable(BlockState state, BlockPos pos) {
        return state.getCollisionShape(MeteorClient.mc.world, pos).isEmpty() && state.getFluidState().isEmpty();
    }

    public static boolean isRail(BlockState state) {
        return state.isIn(BlockTags.RAILS);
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
        Vec3d center = pos.toCenterPos();
        List<BlockPos> posList = new ArrayList<>();

        for (int x = pos.getX() - range; x < pos.getX() + range; x++) {
            for (int z = pos.getZ() - range; z < pos.getZ() + range; z++) {
                for (int y = pos.getY() - range; y < pos.getY() + range; y++) {
                    BlockPos curPos = new BlockPos(x, y, z);
                    if (!(curPos.toCenterPos().distanceTo(center) > range) && !posList.contains(curPos)) {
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
        if (state.contains(Properties.FACING)) {
            return state.get(Properties.FACING);
        } else if (state.contains(Properties.HORIZONTAL_FACING)) {
            return state.get(Properties.HORIZONTAL_FACING);
        } else if (state.contains(Properties.AXIS)) {
            Axis axis = state.get(Properties.AXIS);
            return Direction.from(axis, AxisDirection.POSITIVE);
        } else {
            return null;
        }
    }

    public static Vec3d getFaceCenter(BlockPos pos, Direction direction) {
        Box bounds = MeteorClient.mc.world.getBlockState(pos).getOutlineShape(MeteorClient.mc.world, pos).getBoundingBox();
        double x = pos.getX() + bounds.minX + (bounds.maxX - bounds.minX) * 0.5;
        double y = pos.getY() + bounds.minY + (bounds.maxY - bounds.minY) * 0.5;
        double z = pos.getZ() + bounds.minZ + (bounds.maxZ - bounds.minZ) * 0.5;
        return new Vec3d(
            x + direction.getOffsetX() * (bounds.maxX - bounds.minX) * 0.5,
            y + direction.getOffsetY() * (bounds.maxY - bounds.minY) * 0.5,
            z + direction.getOffsetZ() * (bounds.maxZ - bounds.minZ) * 0.5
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
        return MeteorClient.mc.world.getBlockState(pos).isAir() && MeteorClient.mc.world.getBlockState(pos.up()).isAir();
    }

    public static Block getBlock(BlockPos pos) {
        return MeteorClient.mc.world.getBlockState(pos).getBlock();
    }

    public static Direction getClickSide(BlockPos pos) {
        Set<Direction> visibleSides = getVisibleDirections(MeteorClient.mc.player.getEyePos(), pos.toCenterPos());

        for (Direction direction : Direction.values()) {
            BlockState state = MeteorClient.mc.world.getBlockState(pos.offset(direction));
            if (!state.isAir()) {
                Block block = state.getBlock();
                if (!(block instanceof FluidBlock) && (!isInteractableBlock(block) || isSneaking()) && visibleSides.contains(direction.getOpposite())) {
                    return direction.getOpposite();
                }
            }
        }

        return null;
    }

    public static Set<Direction> getVisibleDirections(Vec3d from, Vec3d to) {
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
        Vec3d eyePos = MeteorClient.mc.player.getEyePos();
        Set<Direction> visibleSides = getVisibleDirections(eyePos, pos.toCenterPos());

        for (Direction direction : Direction.values()) {
            if (visibleSides.contains(direction.getOpposite())) {
                BlockPos neighborPos = pos.offset(direction);
                if (isClickable(neighborPos) && !isReplaceable(neighborPos)) {
                    Vec3d clickPoint = getClickPoint(neighborPos, direction.getOpposite());
                    if (hasLineOfSight(clickPoint, direction.getOpposite())) {
                        double distance = eyePos.squaredDistanceTo(clickPoint);
                        if (!(MathHelper.sqrt((float)distance) > maxDistance) && distance < nearestDistance) {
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
        if (!MeteorClient.mc.world.isPosLoaded(pos)) {
            return true;
        }
        BlockEntity blockEntity = MeteorClient.mc.world.getBlockEntity(pos);
        return blockEntity instanceof Inventory;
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
            || block instanceof TrapdoorBlock;
    }

    public static boolean isObserverOrHopper(Block block) {
        return block == Blocks.OBSERVER || block == Blocks.HOPPER;
    }

    private static Direction findClickSide(BlockPos pos) {
        Vec3d eyePos = MeteorClient.mc.player.getEyePos();
        Set<Direction> visibleSides = getVisibleDirections(eyePos, pos.toCenterPos());
        Direction airSide = null;
        double airDistance = Double.MAX_VALUE;
        Direction blockSide = null;
        double blockDistance = Double.MAX_VALUE;

        for (Direction direction : visibleSides) {
            BlockPos neighborPos = pos.offset(direction);
            BlockState neighborState = MeteorClient.mc.world.getBlockState(neighborPos);
            Vec3d faceCenter = pos.toCenterPos().add(direction.getOffsetX() * 0.5, direction.getOffsetY() * 0.5, direction.getOffsetZ() * 0.5);
            double distance = eyePos.squaredDistanceTo(faceCenter);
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

    private static boolean clickBlockWithOffset(BlockPos pos, Direction side, Vec3d offset) {
        return clickBlock(pos, side, pos.toCenterPos().add(offset));
    }

    private static boolean clickBlock(BlockPos pos, Direction side, Vec3d hitPos) {
        float yaw = MeteorClient.mc.player.getYaw();
        float pitch = MeteorClient.mc.player.getPitch();
        HeRotation rotation = HeRotationUtils.getRotation(hitPos);
        HeRotationUtils.rotateSilent(rotation);
        BlockHitResult result = new BlockHitResult(hitPos, side, pos, false);
        boolean clicked = interact(result);
        HeRotationUtils.rotateSilent(yaw, pitch);
        return clicked;
    }

    private static boolean interact(BlockHitResult result) {
        BlockState state = MeteorClient.mc.world.getBlockState(result.getBlockPos());
        if (isInteractableBlock(state.getBlock()) && !isSneaking()) {
            return false;
        }
        ActionResult actionResult = MeteorClient.mc.interactionManager.interactBlock(MeteorClient.mc.player, Hand.MAIN_HAND, result);
        if (actionResult.isAccepted()) {
            MeteorClient.mc.player.swingHand(Hand.MAIN_HAND);
        }
        return actionResult.isAccepted();
    }

    private static boolean placeBlock(BlockPos pos, Direction clickSide, Direction faceDirection, Vec3d offset) {
        Vec3d clickPoint = pos.toCenterPos().add(new Vec3d(clickSide.getUnitVector()).multiply(0.5)).add(offset);
        Vec3d visiblePoint = findVisiblePoint(clickPoint, clickSide, true);
        if (visiblePoint == null) {
            return false;
        }
        HeRotation rotation = HeRotationUtils.getRotation(visiblePoint);
        HeRotationUtils.rotateSilent(rotation);
        float yaw = getDirectionYaw(faceDirection);
        float pitch = faceDirection == Direction.UP ? -90.0F : (faceDirection == Direction.DOWN ? 90.0F : 5.0F);
        HeRotationUtils.rotateSilent(yaw, pitch);
        BlockHitResult result = new BlockHitResult(visiblePoint, clickSide, pos, false);
        return interact(result);
    }

    private static boolean isNonFullCube(BlockState state, BlockPos pos) {
        if (!state.isAir() && state.getFluidState().isEmpty()) {
            VoxelShape shape = state.getOutlineShape(MeteorClient.mc.world, pos);
            return shape.isEmpty() ? false : !Block.isShapeFullCube(shape);
        }
        return false;
    }

    private static Vec3d getClickPoint(BlockPos pos, Direction side) {
        VoxelShape shape = MeteorClient.mc.world.getBlockState(pos).getOutlineShape(MeteorClient.mc.world, pos);
        if (shape.isEmpty()) {
            return new Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        }
        Box bounds = shape.getBoundingBox();
        double halfWidth = (bounds.maxX - bounds.minX) * 0.5;
        double halfHeight = (bounds.maxY - bounds.minY) * 0.5;
        double halfDepth = (bounds.maxZ - bounds.minZ) * 0.5;
        double x = pos.getX() + bounds.minX + halfWidth;
        double y = pos.getY() + bounds.minY + halfHeight;
        double z = pos.getZ() + bounds.minZ + halfDepth;
        return new Vec3d(x + side.getOffsetX() * halfWidth, y + side.getOffsetY() * halfHeight, z + side.getOffsetZ() * halfDepth);
    }

    private static boolean hasLineOfSight(Vec3d from, Vec3d to) {
        BlockHitResult result = MeteorClient.mc.world.raycast(new RaycastContext(from, to, ShapeType.COLLIDER, FluidHandling.NONE, MeteorClient.mc.player));
        return result == null || result.getType() == Type.MISS;
    }

    private static Vec3d findVisiblePoint(Vec3d target, Direction side, boolean includeYOffset) {
        Vec3d eyePos = MeteorClient.mc.player.getEyePos();
        if (hasLineOfSight(eyePos, target)) {
            return target;
        }
        double xOffset = side.getAxis() == Axis.X ? 0.0 : 0.25;
        double yOffset = side.getAxis() == Axis.Y ? 0.0 : 0.25;
        double zOffset = side.getAxis() == Axis.Z ? 0.0 : 0.25;
        if (!includeYOffset) {
            yOffset = 0.0;
        }

        Vec3d visiblePoint = null;
        double nearestDistance = Double.MAX_VALUE;

        for (double offsetX : new double[]{-xOffset, 0.0, xOffset}) {
            for (double offsetY : new double[]{-yOffset, 0.0, yOffset}) {
                for (double offsetZ : new double[]{-zOffset, 0.0, zOffset}) {
                    if (offsetX != 0.0 || offsetY != 0.0 || offsetZ != 0.0) {
                        Vec3d candidate = target.add(offsetX, offsetY, offsetZ);
                        if (hasLineOfSight(eyePos, candidate)) {
                            double distance = eyePos.squaredDistanceTo(candidate);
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

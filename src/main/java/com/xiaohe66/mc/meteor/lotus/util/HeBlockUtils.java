package com.xiaohe66.mc.meteor.lotus.util;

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
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.RaycastContext;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;

public class HeBlockUtils {
   public HeBlockUtils() {
   }

   public static boolean isClickable(BlockPos var0) {
      return isClickable(var0, false);
   }

   public static boolean isClickable(BlockPos pos, boolean allowClick) {
      BlockState var2 = MeteorClient.mc.world.getBlockState(pos);
      if (var2.getOutlineShape(MeteorClient.mc.world, pos).isEmpty()) {
         return false;
      }

      if (allowClick) {
         return true;
      }

      Block var3 = var2.getBlock();
      return isInteractableBlock(var3) ? MeteorClient.mc.player.isSneaking() : true;
   }

   public static boolean hasLineOfSight(BlockPos var0, Direction var1) {
      return var1 == null ? false : hasLineOfSight(getClickPoint(var0, var1), var1);
   }

   public static boolean isReplaceable(BlockPos pos) {
      return MeteorClient.mc.world.getBlockState(pos).isReplaceable();
   }

   public static boolean hasLineOfSight(Vec3d target, Direction side) {
      if (side == null) {
         return false;
      }

      HitResult var2 = MeteorClient.mc
         .world
         .raycast(
            new RaycastContext(MeteorClient.mc.player.getEyePos(), target, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, MeteorClient.mc.player)
         );
      return var2 == null || var2.getType() == HitResult.Type.MISS;
   }

   public static void clickAdjacentBlock(BlockPos pos) {
      Direction var1 = findClickSide(pos);
      if (var1 != null) {
         open(pos, var1);
      } else {
         ChatUtils.warning("未找到合适的点击面");
      }
   }

   private static Direction findClickSide(BlockPos pos) {
      Vec3d var1 = MeteorClient.mc.player.getEyePos();
      Set<Direction> var2 = getVisibleDirections(var1, pos.toCenterPos());
      Direction var3 = null;
      double var4 = 1.7976931348623157E308;
      Direction var6 = null;
      double var7 = 1.7976931348623157E308;

      for (Direction var10 : var2) {
         BlockPos var11 = pos.offset(var10);
         BlockState var12 = MeteorClient.mc.world.getBlockState(var11);
         Vec3d var13 = pos.toCenterPos().add(var10.getOffsetX() * 0.5, var10.getOffsetY() * 0.5, var10.getOffsetZ() * 0.5);
         double var14 = var1.squaredDistanceTo(var13);
         if (var12.isAir()) {
            if (var14 < var4) {
               var4 = var14;
               var3 = var10;
            }
         } else if (isNonFullCube(var12, var11) && var14 < var7) {
            var7 = var14;
            var6 = var10;
         }
      }

      return var3 != null ? var3 : var6;
   }

   public static void open(BlockPos pos, Direction side) {
      HeRotationUtils.keepRotation(pos, side);
      Vec3i var2 = side.getVector();
      double var3 = 0.45;
      Vec3d var5 = new Vec3d(
         pos.getX() + 0.5 + var2.getX() * var3,
         pos.getY() + 0.5 + var2.getY() * var3,
         pos.getZ() + 0.5 + var2.getZ() * var3
      );
      open(pos, side, var5);
   }

   public static void open(BlockPos pos, Direction side, Vec3d hitPos) {
      BlockHitResult var3 = new BlockHitResult(hitPos, side, pos, false);
      MeteorClient.mc.interactionManager.interactBlock(MeteorClient.mc.player, Hand.MAIN_HAND, var3);
   }

   public static boolean isContainer(BlockPos pos) {
      Direction var1 = getClickSide(pos);
      if (var1 == null) {
         return false;
      }

      BlockPos var2 = pos.offset(var1.getOpposite());
      return clickBlock(var2, var1);
   }

   public static boolean placeBlock(BlockPos pos, Direction faceDirection) {
      BlockPos var2 = pos.offset(faceDirection);
      return clickBlock(var2, faceDirection.getOpposite());
   }

   public static boolean clickBlock(BlockPos var0, Direction var1) {
      Vec3d var2 = getClickPoint(var0, var1);
      return clickBlock(var0, var1, var2);
   }

   private static boolean clickBlockWithOffset(BlockPos pos, Direction side, Vec3d offset) {
      return clickBlock(pos, side, pos.toCenterPos().add(offset));
   }

   private static boolean clickBlock(BlockPos var0, Direction var1, Vec3d var2) {
      float var3 = MeteorClient.mc.player.getYaw();
      float var4 = MeteorClient.mc.player.getPitch();
      HeRotation var5 = HeRotationUtils.getRotation(var2);
      HeRotationUtils.keepRotation(var5);
      BlockHitResult var6 = new BlockHitResult(var2, var1, var0, false);
      boolean var7 = interact(var6);
      HeRotationUtils.rotateSilent(var3, var4);
      return var7;
   }

   private static boolean interact(BlockHitResult result) {
      BlockState var1 = MeteorClient.mc.world.getBlockState(result.getBlockPos());
      boolean var2 = isInteractableBlock(var1.getBlock()) && !MeteorClient.mc.player.isSneaking();
      if (var2) {
         HePlayerUtils.startSneaking();
      }

      ActionResult var3 = MeteorClient.mc.interactionManager.interactBlock(MeteorClient.mc.player, Hand.MAIN_HAND, result);
      if (var3.isAccepted()) {
         MeteorClient.mc.player.swingHand(Hand.MAIN_HAND);
      }

      if (var2) {
         HePlayerUtils.stopSneaking();
      }

      return var3.isAccepted();
   }

   @Deprecated
   public static boolean place(BlockPos blockPos, int slot, boolean checkEntities, Direction side) {
      if (slot >= 0 && slot <= 8) {
         Block var4 = Blocks.OBSIDIAN;
         PlayerInventory var5 = MeteorClient.mc.player.getInventory();
         ItemStack var6 = var5.getStack(slot);
         if (var6.getItem() instanceof BlockItem var7) {
            var4 = var7.getBlock();
         }

         if (!BlockUtils.canPlaceBlock(blockPos, checkEntities, var4)) {
            return false;
         }

         BlockPos var13 = blockPos.offset(side);
         Vec3i var14 = side.getOpposite().getVector();
         double var9 = 0.45;
         Vec3d var11 = new Vec3d(
            var13.getX() + 0.5 + var14.getX() * var9,
            var13.getY() + 0.5 + var14.getY() * var9,
            var13.getZ() + 0.5 + var14.getZ() * var9
         );
         BlockHitResult var12 = new BlockHitResult(var11, side.getOpposite(), var13, false);
         if (var5.getSelectedSlot() != slot) {
            InvUtils.swap(slot, false);
         }

         HeRotationUtils.rotate(var11, () -> BlockUtils.interact(var12, Hand.MAIN_HAND, true));
         return true;
      } else {
         return false;
      }
   }

   public static boolean placeBlockAtSide(BlockPos var0, Direction var1) {
      Direction var2 = getClickSide(var0);
      if (var2 == null) {
         return false;
      }

      BlockPos var3 = var0.offset(var2.getOpposite());
      return placeBlock(var3, var2, var1, Vec3d.ZERO);
   }

   public static boolean placeBlock(BlockPos var0, Direction var1, Direction var2) {
      BlockPos var3 = var0.offset(var2);
      Direction var4 = var2.getOpposite();
      return placeBlock(var3, var4, var1, Vec3d.ZERO);
   }

   private static boolean placeBlock(BlockPos var0, Direction var1, Direction var2, Vec3d var3) {
      Vec3d var4 = var0.toCenterPos().add(new Vec3d(var1.getUnitVector()).multiply(0.5)).add(var3);
      Vec3d var5 = findVisiblePoint(var4, var1, true);
      if (var5 == null) {
         var5 = var4;
      }

      HeRotation var6 = HeRotationUtils.getRotation(var5);
      HeRotationUtils.keepRotation(var6);
      float var7 = getDirectionYaw(var2);
      float var8;
      if (var2 == Direction.UP) {
         var8 = -90.0F;
      } else if (var2 == Direction.DOWN) {
         var8 = 90.0F;
      } else {
         var8 = 5.0F;
      }

      HeRotationUtils.rotateSilent(var7, var8);
      BlockHitResult var9 = new BlockHitResult(var5, var1, var0, false);
      return interact(var9);
   }

   public static void placeSlab(BlockPos pos, BlockState state) {
      if (!state.getProperties().contains(Properties.SLAB_TYPE)) {
         isContainer(pos);
      } else {
         SlabType var2 = (SlabType)state.get(Properties.SLAB_TYPE);
         Direction var3 = getSlabPlaceDirection(pos, var2 == SlabType.TOP);
         if (var3 != null) {
            BlockPos var4 = pos.offset(var3.getOpposite());
            if (var2 == SlabType.TOP || var2 == SlabType.BOTTOM) {
               double var5 = var2 == SlabType.TOP ? 0.25 : -0.25;
               clickBlock(var4, var3, getClickPoint(var4, var3).add(0.0, var5, 0.0));
            } else if (var2 == SlabType.DOUBLE) {
               clickBlockWithOffset(var4, var3, new Vec3d(0.0, 0.25, 0.0));
            } else {
               isContainer(pos);
            }
         }
      }
   }

   public static void placeStairs(BlockPos pos, BlockState state) {
      Direction var2 = (Direction)state.get(Properties.HORIZONTAL_FACING);
      BlockHalf var3 = (BlockHalf)state.get(Properties.BLOCK_HALF);
      if (var3 == BlockHalf.TOP) {
         Direction var4 = getSlabPlaceDirection(pos, true);
         if (var4 == null) {
            return;
         }

         BlockPos var5 = pos.offset(var4.getOpposite());
         placeBlock(var5, var4, var2, new Vec3d(0.0, 0.25, 0.0));
      } else {
         Direction var6 = getSlabPlaceDirection(pos, false);
         if (var6 == null) {
            return;
         }

         BlockPos var7 = pos.offset(var6.getOpposite());
         placeBlock(var7, var6, var2, new Vec3d(0.0, -0.25, 0.0));
      }
   }

   public static void placeTorch(BlockPos pos, BlockState state) {
      if (isWallTorch(state.getBlock())) {
         Direction var2 = (Direction)state.get(Properties.HORIZONTAL_FACING);
         BlockPos var3 = pos.offset(var2.getOpposite());
         BlockState var4 = MeteorClient.mc.world.getBlockState(var3);
         if (var4.isAir() || !var4.getFluidState().isEmpty()) {
            return;
         }

         if (hasLineOfSight(var3, var2)) {
            clickBlock(var3, var2);
         }
      } else {
         BlockPos var5 = pos.down();
         BlockState var6 = MeteorClient.mc.world.getBlockState(var5);
         boolean var7 = !var6.isAir() && Block.sideCoversSmallSquare(MeteorClient.mc.world, var5, Direction.UP);
         if (var7 && hasLineOfSight(var5, Direction.UP)) {
            clickBlock(var5, Direction.UP);
         }
      }
   }

   public static void placeHopper(BlockPos pos, BlockState state) {
      Direction var2 = (Direction)state.get(Properties.HOPPER_FACING);
      BlockPos var3 = pos.offset(var2);
      BlockState var4 = MeteorClient.mc.world.getBlockState(var3);
      if (!var4.isAir() && var4.getFluidState().isEmpty()) {
         if (hasLineOfSight(var3, var2.getOpposite())) {
            clickBlock(var3, var2.getOpposite());
         }
      }
   }

   public static Direction getSlabPlaceDirection(BlockPos pos, boolean isTopHalf) {
      Set<Direction> var2 = getVisibleDirections(MeteorClient.mc.player.getEyePos(), pos.toCenterPos());
      if (var2.remove(Direction.DOWN) && isTopHalf) {
         BlockState var3 = MeteorClient.mc.world.getBlockState(pos.up());
         if (isSolid(var3)) {
            return Direction.DOWN;
         }
      }

      if (var2.remove(Direction.UP) && !isTopHalf) {
         BlockState var7 = MeteorClient.mc.world.getBlockState(pos.down());
         if (isSolid(var7)) {
            return Direction.UP;
         }
      }

      for (Direction var4 : var2) {
         BlockState var5 = MeteorClient.mc.world.getBlockState(pos.offset(var4.getOpposite()));
         if (isSolid(var5)) {
            if (!(var5.getBlock() instanceof SlabBlock)) {
               return var4;
            }

            SlabType var6 = (SlabType)var5.get(Properties.SLAB_TYPE);
            if (var6 == SlabType.DOUBLE || var6 == SlabType.BOTTOM && !isTopHalf || var6 == SlabType.TOP && isTopHalf) {
               return var4;
            }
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
      BlockPos var1 = pos.up();
      return MeteorClient.mc.world.getBlockState(var1).getCollisionShape(MeteorClient.mc.world, var1).isEmpty();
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

   private static boolean isNonFullCube(BlockState state, BlockPos pos) {
      if (!state.isAir() && state.getFluidState().isEmpty()) {
         VoxelShape var2 = state.getOutlineShape(MeteorClient.mc.world, pos);
         return var2.isEmpty() ? false : !Block.isShapeFullCube(var2);
      } else {
         return false;
      }
   }

   public static List<BlockPos> listPosInSphere(int range, BlockPos pos) {
      Vec3d var2 = pos.toCenterPos();
      List var3 = new ArrayList();

      for (int var4 = pos.getX() - range; var4 < pos.getX() + range; var4++) {
         for (int var5 = pos.getZ() - range; var5 < pos.getZ() + range; var5++) {
            for (int var6 = pos.getY() - range; var6 < pos.getY() + range; var6++) {
               BlockPos var7 = new BlockPos(var4, var6, var5);
               if (!(var7.toCenterPos().distanceTo(var2) > range) && !var3.contains(var7)) {
                  var3.add(var7);
               }
            }
         }
      }

      return var3;
   }

   public static List<BlockPos> listPosInSphere(int xRange, int yRange, BlockPos pos) {
      List var3 = new ArrayList();

      for (int var4 = pos.getX() - xRange; var4 < pos.getX() + xRange; var4++) {
         for (int var5 = pos.getZ() - xRange; var5 < pos.getZ() + xRange; var5++) {
            for (int var6 = pos.getY() - yRange; var6 < pos.getY() + yRange; var6++) {
               BlockPos var7 = new BlockPos(var4, var6, var5);
               var3.add(var7);
            }
         }
      }

      return var3;
   }

   public static Direction getBlockFacingDirection(BlockState state) {
      if (state.contains(Properties.FACING)) {
         return (Direction)state.get(Properties.FACING);
      } else if (state.contains(Properties.HORIZONTAL_FACING)) {
         return (Direction)state.get(Properties.HORIZONTAL_FACING);
      } else if (state.contains(Properties.AXIS)) {
         Direction.Axis var1 = (Direction.Axis)state.get(Properties.AXIS);
         return Direction.from(var1, Direction.AxisDirection.POSITIVE);
      } else {
         return null;
      }
   }

   public static Vec3d getFaceCenter(BlockPos pos, Direction direction) {
      Box var2 = MeteorClient.mc.world.getBlockState(pos).getOutlineShape(MeteorClient.mc.world, pos).getBoundingBox();
      double var3 = pos.getX() + var2.minX + (var2.maxX - var2.minX) * 0.5;
      double var5 = pos.getY() + var2.minY + (var2.maxY - var2.minY) * 0.5;
      double var7 = pos.getZ() + var2.minZ + (var2.maxZ - var2.minZ) * 0.5;
      return new Vec3d(
         var3 + direction.getOffsetX() * (var2.maxX - var2.minX) * 0.5,
         var5 + direction.getOffsetY() * (var2.maxY - var2.minY) * 0.5,
         var7 + direction.getOffsetZ() * (var2.maxZ - var2.minZ) * 0.5
      );
   }

   private static Vec3d getClickPoint(BlockPos pos, Direction side) {
      VoxelShape var2 = MeteorClient.mc.world.getBlockState(pos).getOutlineShape(MeteorClient.mc.world, pos);
      if (var2.isEmpty()) {
         return new Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
      }

      Box var3 = var2.getBoundingBox();
      double var4 = (var3.maxX - var3.minX) * 0.5;
      double var6 = (var3.maxY - var3.minY) * 0.5;
      double var8 = (var3.maxZ - var3.minZ) * 0.5;
      double var10 = pos.getX() + var3.minX + var4;
      double var12 = pos.getY() + var3.minY + var6;
      double var14 = pos.getZ() + var3.minZ + var8;
      return new Vec3d(var10 + side.getOffsetX() * var4, var12 + side.getOffsetY() * var6, var14 + side.getOffsetZ() * var8);
   }

   private static boolean hasLineOfSight(Vec3d from, Vec3d to) {
      HitResult var2 = MeteorClient.mc
         .world
         .raycast(new RaycastContext(from, to, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, MeteorClient.mc.player));
      return var2 == null || var2.getType() == HitResult.Type.MISS;
   }

   private static Vec3d findVisiblePoint(Vec3d target, Direction side, boolean includeYOffset) {
      Vec3d var3 = MeteorClient.mc.player.getEyePos();
      if (hasLineOfSight(var3, target)) {
         return target;
      }

      double var4 = side.getAxis() == Direction.Axis.X ? 0.0 : 0.25;
      double var6 = side.getAxis() == Direction.Axis.Y ? 0.0 : 0.25;
      double var8 = side.getAxis() == Direction.Axis.Z ? 0.0 : 0.25;
      if (!includeYOffset) {
         var6 = 0.0;
      }

      Vec3d var10 = null;
      double var11 = 1.7976931348623157E308;

      for (double var16 : new double[]{-var4, 0.0, var4}) {
         for (double var21 : new double[]{-var6, 0.0, var6}) {
            for (double var26 : new double[]{-var8, 0.0, var8}) {
               if (var16 != 0.0 || var21 != 0.0 || var26 != 0.0) {
                  Vec3d var28 = target.add(var16, var21, var26);
                  if (hasLineOfSight(var3, var28)) {
                     double var29 = var3.squaredDistanceTo(var28);
                     if (var29 < var11) {
                        var11 = var29;
                        var10 = var28;
                     }
                  }
               }
            }
         }
      }

      return var10;
   }

   public static BlockPos getCanStandPos(BlockPos pos, int range) {
      for (int var2 = pos.getX() - range; var2 <= pos.getX() + range; var2++) {
         for (int var3 = pos.getZ() - range; var3 <= pos.getZ() + range; var3++) {
            BlockPos var4 = new BlockPos(var2, pos.getY(), var3);
            if (canStand(var4)) {
               return var4;
            }
         }
      }

      return null;
   }

   public static boolean canStand(BlockPos blockPos) {
      return MeteorClient.mc.world.getBlockState(blockPos).isAir() && MeteorClient.mc.world.getBlockState(blockPos.up()).isAir();
   }

   public static Block getBlock(BlockPos pos) {
      return MeteorClient.mc.world.getBlockState(pos).getBlock();
   }

   public static Direction getClickSide(BlockPos pos) {
      Set var1 = getVisibleDirections(MeteorClient.mc.player.getEyePos(), pos.toCenterPos());

      for (Direction var5 : Direction.values()) {
         BlockState var6 = MeteorClient.mc.world.getBlockState(pos.offset(var5));
         if (!var6.isAir()) {
            Block var7 = var6.getBlock();
            if (!(var7 instanceof FluidBlock) && (!isInteractableBlock(var7) || MeteorClient.mc.player.isSneaking()) && var1.contains(var5.getOpposite())
               )
             {
               return var5.getOpposite();
            }
         }
      }

      return null;
   }

   public static Set<Direction> getVisibleDirections(Vec3d var0, Vec3d var1) {
      return getVisibleDirections(var0.x, var0.y, var0.z, var1.x, var1.y, var1.z);
   }

   public static Set<Direction> getVisibleDirections(double fromX, double fromY, double fromZ, double toX, double toY, double toZ) {
      double var12 = fromX - toX;
      double var14 = fromY - toY;
      double var16 = fromZ - toZ;
      Set var18 = new HashSet(6);
      if (var14 > 0.5) {
         var18.add(Direction.UP);
      } else if (var14 < -0.5) {
         var18.add(Direction.DOWN);
      } else {
         var18.add(Direction.UP);
         var18.add(Direction.DOWN);
      }

      if (var12 > 0.5) {
         var18.add(Direction.EAST);
      } else if (var12 < -0.5) {
         var18.add(Direction.WEST);
      } else {
         var18.add(Direction.EAST);
         var18.add(Direction.WEST);
      }

      if (var16 > 0.5) {
         var18.add(Direction.SOUTH);
      } else if (var16 < -0.5) {
         var18.add(Direction.NORTH);
      } else {
         var18.add(Direction.SOUTH);
         var18.add(Direction.NORTH);
      }

      return var18;
   }

   public static Direction getPlaceSide(BlockPos pos, double maxDistance, double unused) {
      double var5 = 2.147483647E9;
      Direction var7 = null;
      Vec3d var8 = MeteorClient.mc.player.getEyePos();
      Set var9 = getVisibleDirections(var8, pos.toCenterPos());

      for (Direction var13 : Direction.values()) {
         if (var9.contains(var13.getOpposite())) {
            BlockPos var14 = pos.offset(var13);
            if (isClickable(var14) && !isReplaceable(var14)) {
               Vec3d var15 = getClickPoint(var14, var13.getOpposite());
               if (hasLineOfSight(var15, var13.getOpposite())) {
                  double var16 = var8.squaredDistanceTo(var15);
                  if (!(MathHelper.sqrt((float)var16) > maxDistance) && var16 < var5) {
                     var7 = var13;
                     var5 = var16;
                  }
               }
            }
         }
      }

      return var7;
   }

   public static float getDirectionYaw(Direction direction) {
      if (direction == null) {
         return 0.0F;
      }

      return switch (direction) {
         case NORTH -> 180.0F;
         case WEST -> 90.0F;
         case EAST -> -90.0F;
         default -> 0.0F;
      };
   }

   public static boolean hasBlockEntity(BlockPos var0) {
      if (!MeteorClient.mc.world.isPosLoaded(var0)) {
         return true;
      }

      BlockEntity var1 = MeteorClient.mc.world.getBlockEntity(var0);
      return var1 instanceof Inventory;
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
}

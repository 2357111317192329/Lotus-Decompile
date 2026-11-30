package com.xiaohe66.mc.meteor.lotus;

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
   public static boolean a() {
      return MeteorClient.mc.options.sneakKey.isPressed() && MeteorClient.mc.player.isSneaking();
   }

   public static boolean a(BlockPos blockPos) {
      return a(blockPos, false);
   }

   public static boolean a(BlockPos blockPos, boolean condition) {
      BlockState blockState = MeteorClient.mc.world.getBlockState(blockPos);
      if (blockState.getOutlineShape(MeteorClient.mc.world, blockPos).isEmpty()) {
         return false;
      } else if (condition) {
         return true;
      } else {
         Block block = blockState.getBlock();
         return c(block) ? a() : true;
      }
   }

   public static boolean a(BlockPos blockPos, Direction direction) {
      return direction == null ? false : a(g(blockPos, direction), direction);
   }

   public static boolean b(BlockPos blockPos) {
      return MeteorClient.mc.world.getBlockState(blockPos).isReplaceable();
   }

   public static boolean a(Vec3d position, Direction direction) {
      if (direction == null) {
         return false;
      } else {
         BlockHitResult blockHitResult = MeteorClient.mc
            .world
            .raycast(new RaycastContext(MeteorClient.mc.player.getEyePos(), position, ShapeType.COLLIDER, FluidHandling.NONE, MeteorClient.mc.player));
         return blockHitResult == null || blockHitResult.getType() == Type.MISS;
      }
   }

   public static void c(BlockPos blockPos) {
      Direction direction = j(blockPos);
      if (direction != null) {
         b(blockPos, direction);
      } else {
         ChatUtils.warning("未找到合适的点击面", new Object[0]);
      }
   }

   private static Direction j(BlockPos blockPos) {
      Vec3d position = MeteorClient.mc.player.getEyePos();
      Set<Direction> directions = a(position, blockPos.toCenterPos());
      Direction direction = null;
      double decimalValue = Double.MAX_VALUE;
      Direction direction2 = null;
      double decimalValue2 = Double.MAX_VALUE;

      for (Direction direction3 : directions) {
         BlockPos blockPos2 = blockPos.offset(direction3);
         BlockState blockState = MeteorClient.mc.world.getBlockState(blockPos2);
         Vec3d position2 = blockPos.toCenterPos().add(direction3.getOffsetX() * 0.5, direction3.getOffsetY() * 0.5, direction3.getOffsetZ() * 0.5);
         double distanceSquared = position.squaredDistanceTo(position2);
         if (blockState.isAir()) {
            if (distanceSquared < decimalValue) {
               decimalValue = distanceSquared;
               direction = direction3;
            }
         } else if (b(blockState, blockPos2) && distanceSquared < decimalValue2) {
            decimalValue2 = distanceSquared;
            direction2 = direction3;
         }
      }

      return direction != null ? direction : direction2;
   }

   public static void b(BlockPos blockPos, Direction direction) {
      HeRotationUtils.a(blockPos, direction);
      Vec3i offset = direction.getVector();
      double decimalValue = 0.45;
      Vec3d z = new Vec3d(blockPos.getX() + 0.5 + offset.getX() * decimalValue, blockPos.getY() + 0.5 + offset.getY() * decimalValue, blockPos.getZ() + 0.5 + offset.getZ() * decimalValue);
      a(blockPos, direction, z);
   }

   public static void a(BlockPos blockPos, Direction direction, Vec3d position) {
      BlockHitResult blockHitResult = new BlockHitResult(position, direction, blockPos, false);
      MeteorClient.mc.interactionManager.interactBlock(MeteorClient.mc.player, Hand.MAIN_HAND, blockHitResult);
   }

   public static boolean d(BlockPos blockPos) {
      Direction direction = h(blockPos);
      if (direction == null) {
         return false;
      } else {
         BlockPos blockPos2 = blockPos.offset(direction.getOpposite());
         return d(blockPos2, direction);
      }
   }

   public static boolean c(BlockPos blockPos, Direction direction) {
      BlockPos blockPos2 = blockPos.offset(direction);
      return d(blockPos2, direction.getOpposite());
   }

   public static boolean d(BlockPos blockPos, Direction direction) {
      Vec3d position = g(blockPos, direction);
      return c(blockPos, direction, position);
   }

   private static boolean b(BlockPos blockPos, Direction direction, Vec3d position) {
      return c(blockPos, direction, blockPos.toCenterPos().add(position));
   }

   private static boolean c(BlockPos blockPos, Direction direction, Vec3d position) {
      float yaw = MeteorClient.mc.player.getYaw();
      float pitch = MeteorClient.mc.player.getPitch();
      HeRotation heRotation = HeRotationUtils.c(position);
      HeRotationUtils.a(heRotation);
      BlockHitResult blockHitResult = new BlockHitResult(position, direction, blockPos, false);
      boolean condition = a(blockHitResult);
      HeRotationUtils.a(yaw, pitch);
      return condition;
   }

   private static boolean a(BlockHitResult blockHitResult) {
      BlockState blockState = MeteorClient.mc.world.getBlockState(blockHitResult.getBlockPos());
      if (c(blockState.getBlock()) && !a()) {
         return false;
      } else {
         ActionResult actionResult = MeteorClient.mc.interactionManager.interactBlock(MeteorClient.mc.player, Hand.MAIN_HAND, blockHitResult);
         if (actionResult.isAccepted()) {
            MeteorClient.mc.player.swingHand(Hand.MAIN_HAND);
         }

         return actionResult.isAccepted();
      }
   }

   @Deprecated
   public static boolean a(BlockPos blockPos, int slotIndex, boolean condition, Direction direction) {
      if (slotIndex >= 0 && slotIndex <= 8) {
         Block block = Blocks.OBSIDIAN;
         PlayerInventory inventory = MeteorClient.mc.player.getInventory();
         ItemStack stack = inventory.getStack(slotIndex);
         if (stack.getItem() instanceof BlockItem blockItem) {
            block = blockItem.getBlock();
         }

         if (!BlockUtils.canPlaceBlock(blockPos, condition, block)) {
            return false;
         } else {
            BlockPos blockPos2 = blockPos.offset(direction);
            Vec3i offset = direction.getOpposite().getVector();
            double decimalValue = 0.45;
            Vec3d z = new Vec3d(
               blockPos2.getX() + 0.5 + offset.getX() * decimalValue, blockPos2.getY() + 0.5 + offset.getY() * decimalValue, blockPos2.getZ() + 0.5 + offset.getZ() * decimalValue
            );
            BlockHitResult blockHitResult = new BlockHitResult(z, direction.getOpposite(), blockPos2, false);
            if (inventory.getSelectedSlot() != slotIndex) {
               InvUtils.swap(slotIndex, false);
            }

            HeRotationUtils.a(z, () -> BlockUtils.interact(blockHitResult, Hand.MAIN_HAND, true));
            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean e(BlockPos blockPos, Direction direction) {
      Direction direction2 = h(blockPos);
      if (direction2 == null) {
         return false;
      } else {
         BlockPos blockPos2 = blockPos.offset(direction2.getOpposite());
         return a(blockPos2, direction2, direction, Vec3d.ZERO);
      }
   }

   public static boolean a(BlockPos blockPos, Direction direction, Direction direction2) {
      BlockPos blockPos2 = blockPos.offset(direction2);
      Direction oppositeDirection = direction2.getOpposite();
      return a(blockPos2, oppositeDirection, direction, Vec3d.ZERO);
   }

   private static boolean a(BlockPos blockPos, Direction direction, Direction direction2, Vec3d position) {
      Vec3d position2 = blockPos.toCenterPos().add(new Vec3d(direction.getUnitVector()).multiply(0.5)).add(position);
      Vec3d position3 = a(position2, direction, true);
      if (position3 == null) {
         return false;
      } else {
         HeRotation heRotation = HeRotationUtils.c(position3);
         HeRotationUtils.a(heRotation);
         float floatValue = a(direction2);
         float floatValue2;
         if (direction2 == Direction.UP) {
            floatValue2 = -90.0F;
         } else if (direction2 == Direction.DOWN) {
            floatValue2 = 90.0F;
         } else {
            floatValue2 = 5.0F;
         }

         HeRotationUtils.a(floatValue, floatValue2);
         BlockHitResult blockHitResult = new BlockHitResult(position3, direction, blockPos, false);
         return a(blockHitResult);
      }
   }

   public static boolean a(BlockPos blockPos, BlockState blockState) {
      if (!blockState.getProperties().contains(Properties.SLAB_TYPE)) {
         return d(blockPos);
      } else {
         SlabType slabType = (SlabType)blockState.get(Properties.SLAB_TYPE);
         Direction direction = b(blockPos, slabType == SlabType.TOP);
         if (direction == null) {
            return false;
         } else {
            BlockPos blockPos2 = blockPos.offset(direction.getOpposite());
            if (slabType == SlabType.TOP || slabType == SlabType.BOTTOM) {
               double decimalValue = slabType == SlabType.TOP ? 0.25 : -0.25;
               return c(blockPos2, direction, g(blockPos2, direction).add(0.0, decimalValue, 0.0));
            } else {
               return slabType == SlabType.DOUBLE ? b(blockPos2, direction, new Vec3d(0.0, 0.25, 0.0)) : d(blockPos);
            }
         }
      }
   }

   public static boolean b(BlockPos blockPos, BlockState blockState) {
      Direction direction = (Direction)blockState.get(Properties.HORIZONTAL_FACING);
      BlockHalf blockHalf = (BlockHalf)blockState.get(Properties.BLOCK_HALF);
      if (blockHalf == BlockHalf.TOP) {
         Direction direction2 = b(blockPos, true);
         if (direction2 == null) {
            return false;
         } else {
            BlockPos blockPos2 = blockPos.offset(direction2.getOpposite());
            return a(blockPos2, direction2, direction, new Vec3d(0.0, 0.25, 0.0));
         }
      } else {
         Direction direction3 = b(blockPos, false);
         if (direction3 == null) {
            return false;
         } else {
            BlockPos blockPos3 = blockPos.offset(direction3.getOpposite());
            return a(blockPos3, direction3, direction, new Vec3d(0.0, -0.25, 0.0));
         }
      }
   }

   public static boolean c(BlockPos blockPos, BlockState blockState) {
      if (b(blockState.getBlock())) {
         Direction direction = (Direction)blockState.get(Properties.HORIZONTAL_FACING);
         BlockPos blockPos2 = blockPos.offset(direction.getOpposite());
         BlockState blockState2 = MeteorClient.mc.world.getBlockState(blockPos2);
         if (blockState2.isAir() || !blockState2.getFluidState().isEmpty()) {
            return false;
         }

         if (a(blockPos2, direction)) {
            return d(blockPos2, direction);
         }
      } else {
         BlockPos blockPos3 = blockPos.down();
         BlockState blockState3 = MeteorClient.mc.world.getBlockState(blockPos3);
         boolean condition = !blockState3.isAir() && Block.sideCoversSmallSquare(MeteorClient.mc.world, blockPos3, Direction.UP);
         if (condition && a(blockPos3, Direction.UP)) {
            return d(blockPos3, Direction.UP);
         }
      }

      return false;
   }

   public static boolean d(BlockPos blockPos, BlockState blockState) {
      Vec3d position = e(blockPos, blockState);
      if (position == null) {
         return false;
      } else {
         Direction direction = (Direction)blockState.get(Properties.HOPPER_FACING);
         return c(blockPos.offset(direction), direction.getOpposite(), position);
      }
   }

   public static Vec3d e(BlockPos blockPos, BlockState blockState) {
      Direction direction = (Direction)blockState.get(Properties.HOPPER_FACING);
      BlockPos blockPos2 = blockPos.offset(direction);
      BlockState blockState2 = MeteorClient.mc.world.getBlockState(blockPos2);
      if (!blockState2.isAir() && blockState2.getFluidState().isEmpty()) {
         Direction oppositeDirection = direction.getOpposite();
         return a(g(blockPos2, oppositeDirection), oppositeDirection, true);
      } else {
         return null;
      }
   }

   public static Direction b(BlockPos blockPos, boolean condition) {
      Set<Direction> directions = a(MeteorClient.mc.player.getEyePos(), blockPos.toCenterPos());
      if (directions.remove(Direction.DOWN) && condition) {
         BlockState blockState = MeteorClient.mc.world.getBlockState(blockPos.up());
         if (b(blockState)) {
            return Direction.DOWN;
         }
      }

      if (directions.remove(Direction.UP) && !condition) {
         BlockState blockState2 = MeteorClient.mc.world.getBlockState(blockPos.down());
         if (b(blockState2)) {
            return Direction.UP;
         }
      }

      for (Direction direction : directions) {
         BlockState blockState3 = MeteorClient.mc.world.getBlockState(blockPos.offset(direction.getOpposite()));
         if (b(blockState3)) {
            if (!(blockState3.getBlock() instanceof SlabBlock)) {
               return direction;
            }

            SlabType slabType = (SlabType)blockState3.get(Properties.SLAB_TYPE);
            if (slabType == SlabType.DOUBLE || slabType == SlabType.BOTTOM && !condition || slabType == SlabType.TOP && condition) {
               return direction;
            }
         }
      }

      return null;
   }

   public static boolean a(BlockState blockState) {
      return !b(blockState);
   }

   public static boolean b(BlockState blockState) {
      return !blockState.isAir() && blockState.getFluidState().isEmpty();
   }

   public static boolean e(BlockPos blockPos) {
      BlockPos blockPos2 = blockPos.up();
      return MeteorClient.mc.world.getBlockState(blockPos2).getCollisionShape(MeteorClient.mc.world, blockPos2).isEmpty();
   }

   public static boolean a(BlockState blockState, BlockPos blockPos) {
      return blockState.getCollisionShape(MeteorClient.mc.world, blockPos).isEmpty() && blockState.getFluidState().isEmpty();
   }

   public static boolean c(BlockState blockState) {
      return blockState.isIn(BlockTags.RAILS);
   }

   public static boolean a(Block block) {
      return block == Blocks.TORCH
         || block == Blocks.WALL_TORCH
         || block == Blocks.REDSTONE_TORCH
         || block == Blocks.REDSTONE_WALL_TORCH
         || block == Blocks.SOUL_TORCH
         || block == Blocks.SOUL_WALL_TORCH;
   }

   public static boolean b(Block block) {
      return block == Blocks.WALL_TORCH || block == Blocks.REDSTONE_WALL_TORCH || block == Blocks.SOUL_WALL_TORCH;
   }

   private static boolean b(BlockState blockState, BlockPos blockPos) {
      if (!blockState.isAir() && blockState.getFluidState().isEmpty()) {
         VoxelShape voxelShape = blockState.getOutlineShape(MeteorClient.mc.world, blockPos);
         return voxelShape.isEmpty() ? false : !Block.isShapeFullCube(voxelShape);
      } else {
         return false;
      }
   }

   public static List<BlockPos> a(int number, BlockPos blockPos) {
      Vec3d position = blockPos.toCenterPos();
      ArrayList items = new ArrayList();

      for (int x = blockPos.getX() - number; x < blockPos.getX() + number; x++) {
         for (int z = blockPos.getZ() - number; z < blockPos.getZ() + number; z++) {
            for (int y = blockPos.getY() - number; y < blockPos.getY() + number; y++) {
               BlockPos blockPos2 = new BlockPos(x, y, z);
               if (!(blockPos2.toCenterPos().distanceTo(position) > number) && !items.contains(blockPos2)) {
                  items.add(blockPos2);
               }
            }
         }
      }

      return items;
   }

   public static List<BlockPos> a(int number, int number2, BlockPos blockPos) {
      ArrayList items = new ArrayList();

      for (int x = blockPos.getX() - number; x < blockPos.getX() + number; x++) {
         for (int z = blockPos.getZ() - number; z < blockPos.getZ() + number; z++) {
            for (int y = blockPos.getY() - number2; y < blockPos.getY() + number2; y++) {
               BlockPos blockPos2 = new BlockPos(x, y, z);
               items.add(blockPos2);
            }
         }
      }

      return items;
   }

   public static Direction d(BlockState blockState) {
      if (blockState.contains(Properties.FACING)) {
         return (Direction)blockState.get(Properties.FACING);
      } else if (blockState.contains(Properties.HORIZONTAL_FACING)) {
         return (Direction)blockState.get(Properties.HORIZONTAL_FACING);
      } else if (blockState.contains(Properties.AXIS)) {
         Axis axis = (Axis)blockState.get(Properties.AXIS);
         return Direction.from(axis, AxisDirection.POSITIVE);
      } else {
         return null;
      }
   }

   public static Vec3d f(BlockPos blockPos, Direction direction) {
      Box bounds = MeteorClient.mc.world.getBlockState(blockPos).getOutlineShape(MeteorClient.mc.world, blockPos).getBoundingBox();
      double x = blockPos.getX() + bounds.minX + (bounds.maxX - bounds.minX) * 0.5;
      double y = blockPos.getY() + bounds.minY + (bounds.maxY - bounds.minY) * 0.5;
      double z = blockPos.getZ() + bounds.minZ + (bounds.maxZ - bounds.minZ) * 0.5;
      return new Vec3d(
         x + direction.getOffsetX() * (bounds.maxX - bounds.minX) * 0.5,
         y + direction.getOffsetY() * (bounds.maxY - bounds.minY) * 0.5,
         z + direction.getOffsetZ() * (bounds.maxZ - bounds.minZ) * 0.5
      );
   }

   private static Vec3d g(BlockPos blockPos, Direction direction) {
      VoxelShape voxelShape = MeteorClient.mc.world.getBlockState(blockPos).getOutlineShape(MeteorClient.mc.world, blockPos);
      if (voxelShape.isEmpty()) {
         return new Vec3d(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5);
      } else {
         Box bounds = voxelShape.getBoundingBox();
         double decimalValue = (bounds.maxX - bounds.minX) * 0.5;
         double decimalValue2 = (bounds.maxY - bounds.minY) * 0.5;
         double decimalValue3 = (bounds.maxZ - bounds.minZ) * 0.5;
         double x = blockPos.getX() + bounds.minX + decimalValue;
         double y = blockPos.getY() + bounds.minY + decimalValue2;
         double z = blockPos.getZ() + bounds.minZ + decimalValue3;
         return new Vec3d(x + direction.getOffsetX() * decimalValue, y + direction.getOffsetY() * decimalValue2, z + direction.getOffsetZ() * decimalValue3);
      }
   }

   private static boolean b(Vec3d position, Vec3d position2) {
      BlockHitResult blockHitResult = MeteorClient.mc.world.raycast(new RaycastContext(position, position2, ShapeType.COLLIDER, FluidHandling.NONE, MeteorClient.mc.player));
      return blockHitResult == null || blockHitResult.getType() == Type.MISS;
   }

   private static Vec3d a(Vec3d position, Direction direction, boolean condition) {
      Vec3d position2 = MeteorClient.mc.player.getEyePos();
      if (b(position2, position)) {
         return position;
      } else {
         double decimalValue = direction.getAxis() == Axis.X ? 0.0 : 0.25;
         double decimalValue2 = direction.getAxis() == Axis.Y ? 0.0 : 0.25;
         double decimalValue3 = direction.getAxis() == Axis.Z ? 0.0 : 0.25;
         if (!condition) {
            decimalValue2 = 0.0;
         }

         Vec3d position3 = null;
         double decimalValue4 = Double.MAX_VALUE;

         for (double decimalValue5 : new double[]{-decimalValue, 0.0, decimalValue}) {
            for (double decimalValue6 : new double[]{-decimalValue2, 0.0, decimalValue2}) {
               for (double decimalValue7 : new double[]{-decimalValue3, 0.0, decimalValue3}) {
                  if (decimalValue5 != 0.0 || decimalValue6 != 0.0 || decimalValue7 != 0.0) {
                     Vec3d position4 = position.add(decimalValue5, decimalValue6, decimalValue7);
                     if (b(position2, position4)) {
                        double distanceSquared = position2.squaredDistanceTo(position4);
                        if (distanceSquared < decimalValue4) {
                           decimalValue4 = distanceSquared;
                           position3 = position4;
                        }
                     }
                  }
               }
            }
         }

         return position3;
      }
   }

   public static BlockPos a(BlockPos blockPos, int number) {
      for (int x = blockPos.getX() - number; x <= blockPos.getX() + number; x++) {
         for (int z = blockPos.getZ() - number; z <= blockPos.getZ() + number; z++) {
            BlockPos y = new BlockPos(x, blockPos.getY(), z);
            if (f(y)) {
               return y;
            }
         }
      }

      return null;
   }

   public static boolean f(BlockPos blockPos) {
      return MeteorClient.mc.world.getBlockState(blockPos).isAir() && MeteorClient.mc.world.getBlockState(blockPos.up()).isAir();
   }

   public static Block g(BlockPos blockPos) {
      return MeteorClient.mc.world.getBlockState(blockPos).getBlock();
   }

   public static Direction h(BlockPos blockPos) {
      Set elements = a(MeteorClient.mc.player.getEyePos(), blockPos.toCenterPos());

      for (Direction direction : Direction.values()) {
         BlockState blockState = MeteorClient.mc.world.getBlockState(blockPos.offset(direction));
         if (!blockState.isAir()) {
            Block block = blockState.getBlock();
            if (!(block instanceof FluidBlock) && (!c(block) || a()) && elements.contains(direction.getOpposite())) {
               return direction.getOpposite();
            }
         }
      }

      return null;
   }

   public static Set<Direction> a(Vec3d position, Vec3d position2) {
      return a(position.x, position.y, position.z, position2.x, position2.y, position2.z);
   }

   public static Set<Direction> a(double decimalValue, double decimalValue2, double decimalValue3, double decimalValue4, double decimalValue5, double decimalValue6) {
      double decimalValue7 = decimalValue - decimalValue4;
      double decimalValue8 = decimalValue2 - decimalValue5;
      double decimalValue9 = decimalValue3 - decimalValue6;
      HashSet elements = new HashSet(6);
      if (decimalValue8 > 0.5) {
         elements.add(Direction.UP);
      } else if (decimalValue8 < -0.5) {
         elements.add(Direction.DOWN);
      } else {
         elements.add(Direction.UP);
         elements.add(Direction.DOWN);
      }

      if (decimalValue7 > 0.5) {
         elements.add(Direction.EAST);
      } else if (decimalValue7 < -0.5) {
         elements.add(Direction.WEST);
      } else {
         elements.add(Direction.EAST);
         elements.add(Direction.WEST);
      }

      if (decimalValue9 > 0.5) {
         elements.add(Direction.SOUTH);
      } else if (decimalValue9 < -0.5) {
         elements.add(Direction.NORTH);
      } else {
         elements.add(Direction.SOUTH);
         elements.add(Direction.NORTH);
      }

      return elements;
   }

   public static Direction a(BlockPos blockPos, double decimalValue, double decimalValue2) {
      double decimalValue3 = 2.147483647E9;
      Direction direction = null;
      Vec3d position = MeteorClient.mc.player.getEyePos();
      Set elements = a(position, blockPos.toCenterPos());

      for (Direction direction2 : Direction.values()) {
         if (elements.contains(direction2.getOpposite())) {
            BlockPos blockPos2 = blockPos.offset(direction2);
            if (a(blockPos2) && !b(blockPos2)) {
               Vec3d oppositeDirection = g(blockPos2, direction2.getOpposite());
               if (a(oppositeDirection, direction2.getOpposite())) {
                  double distanceSquared = position.squaredDistanceTo(oppositeDirection);
                  if (!(MathHelper.sqrt((float)distanceSquared) > decimalValue) && distanceSquared < decimalValue3) {
                     direction = direction2;
                     decimalValue3 = distanceSquared;
                  }
               }
            }
         }
      }

      return direction;
   }

   public static float a(Direction direction) {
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

   public static boolean i(BlockPos blockPos) {
      if (!MeteorClient.mc.world.isPosLoaded(blockPos)) {
         return true;
      } else {
         BlockEntity blockEntity = MeteorClient.mc.world.getBlockEntity(blockPos);
         return blockEntity instanceof Inventory;
      }
   }

   public static boolean c(Block block) {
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

   public static boolean d(Block block) {
      return block == Blocks.OBSERVER || block == Blocks.HOPPER;
   }
}

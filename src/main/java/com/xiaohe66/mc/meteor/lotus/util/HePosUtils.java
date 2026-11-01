package com.xiaohe66.mc.meteor.lotus.util;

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
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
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

public class HePosUtils {
   public HePosUtils() {
   }

   public static boolean isEntityInside(BlockPos pos, BlockState state) {
      VoxelShape var2 = state.getCollisionShape(MeteorClient.mc.world, pos);
      if (var2.isEmpty()) {
         return false;
      }

      var2 = var2.offset(pos.getX(), pos.getY(), pos.getZ());
      Box var3 = new Box(pos);

      for (Entity var6 : MeteorClient.mc
         .world
         .getOtherEntities(
            null,
            var3,
            var0 -> var0.isAlive()
               && !(var0 instanceof ItemEntity)
               && !(var0 instanceof ExperienceOrbEntity)
               && !(var0 instanceof ExperienceBottleEntity)
               && !(var0 instanceof ArrowEntity)
               && !(var0 instanceof EndCrystalEntity)
         )) {
         if (VoxelShapes.matchesAnywhere(var2, VoxelShapes.cuboid(var6.getBoundingBox()), BooleanBiFunction.AND)) {
            return true;
         }
      }

      return false;
   }

   public static Map<ItemBo, StoragePos> scanFramesPiston(int range, int verticalRange) {
      BlockPos var2 = MeteorClient.mc.player.getBlockPos();
      int var3 = var2.getX();
      int var4 = var2.getY();
      int var5 = var2.getZ();
      List<ItemFrameEntity> var6 = MeteorClient.mc
         .world
         .getEntitiesByClass(
            ItemFrameEntity.class,
            new Box(var3 - range, var4, var5 - range, var3 + range, var4 + verticalRange, var5 + range),
            var0 -> !var0.getHeldItemStack().isEmpty()
         );
      Vec3d var7 = MeteorClient.mc.player.getEntityPos();
      Map<ItemBo, StoragePos> var8 = new HashMap<>();

      for (ItemFrameEntity var10 : var6) {
         ItemStack var11 = var10.getHeldItemStack();
         ItemBo var12 = new ItemBo(var11);
         BlockPos var13 = var10.getBlockPos();
         BlockPos var14 = var10.getAttachedBlockPos();
         BlockPos var15 = var14.add(0, 1, 0).offset(var10.getFacing().getOpposite());
         if (MeteorClient.mc.world.getBlockState(var15).getBlock() == Blocks.CHEST) {
            BlockPos var16 = var13.add(0, -2, 0);
            BlockState var17 = MeteorClient.mc.world.getBlockState(var16);
            if (var17.isAir() || var17.getBlock() instanceof ShulkerBoxBlock) {
               BlockPos var18 = var16.add(0, -1, 0);
               if (MeteorClient.mc.world.getBlockState(var18).getBlock() == Blocks.PISTON
                  && var16.getY() == MeteorClient.mc.player.getBlockPos().getY()) {
                  BlockPos var19 = var16.offset(var10.getFacing());
                  BlockPos var20 = var15.add(0, -2, 0);
                  if (MeteorClient.mc.world.getBlockState(var19).getBlock() instanceof ButtonBlock) {
                     StorageItem var21 = StorageItem.valueOf(var12);
                     StoragePos var22 = new StoragePos(var21, var13, var15, var20, var16, var19);
                     StoragePos var23 = (StoragePos)var8.get(var12);
                     if (var23 == null) {
                        var8.put(var12, var22);
                     } else {
                        ChatUtils.warning("存在多个位置: %s", var12.getName());
                        double var24 = var22.getBtnPos().toCenterPos().distanceTo(var7);
                        double var26 = var23.getBtnPos().toCenterPos().distanceTo(var7);
                        if (var24 < var26) {
                           var8.put(var12, var22);
                        }
                     }
                  }
               }
            }
         }
      }

      return var8;
   }

   public static Map<ItemBo, StoragePos> scanFrames(int range, int verticalRange) {
      BlockPos var2 = MeteorClient.mc.player.getBlockPos();
      int var3 = var2.getX();
      int var4 = var2.getY();
      int var5 = var2.getZ();
      List<ItemFrameEntity> var6 = MeteorClient.mc
         .world
         .getEntitiesByClass(
            ItemFrameEntity.class,
            new Box(var3 - range, var4, var5 - range, var3 + range, var4 + verticalRange, var5 + range),
            var0 -> !var0.getHeldItemStack().isEmpty()
         );
      Vec3d var7 = MeteorClient.mc.player.getEntityPos();
      Map<ItemBo, StoragePos> var8 = new HashMap<>();

      for (ItemFrameEntity var10 : var6) {
         ItemStack var11 = var10.getHeldItemStack();
         ItemBo var12 = new ItemBo(var11);
         BlockPos var13 = var10.getBlockPos();
         BlockPos var14 = var10.getAttachedBlockPos();
         Direction var15 = var10.getFacing();
         BlockPos var16 = var14.add(0, 1, 0).offset(var15.getOpposite());
         if (MeteorClient.mc.world.getBlockState(var16).getBlock() == Blocks.CHEST) {
            BlockPos var17 = var13.add(0, -2, 0);
            BlockState var18 = MeteorClient.mc.world.getBlockState(var17);
            if ((var18.isAir() || var18.getBlock() instanceof ShulkerBoxBlock)
               && var17.getY() == MeteorClient.mc.player.getBlockPos().getY()) {
               BlockPos var19 = var17.offset(var15, 2);
               BlockPos var20 = var16.add(0, -2, 0);
               StorageItem var21 = StorageItem.valueOf(var12);
               StoragePos var22 = new StoragePos(var21, var13, var16, var20, var17, var19);
               StoragePos var23 = (StoragePos)var8.get(var12);
               if (var23 == null) {
                  var8.put(var12, var22);
               } else {
                  ChatUtils.warning("存在多个位置: %s", var12.getName());
                  double var24 = var22.getBtnPos().toCenterPos().distanceTo(var7);
                  double var26 = var23.getBtnPos().toCenterPos().distanceTo(var7);
                  if (var24 < var26) {
                     var8.put(var12, var22);
                  }
               }
            }
         }
      }

      return var8;
   }

   public static Map<ItemBo, BlockPos> getItemFrameKitPosMap(int range) {
      List<ItemFrameEntity> var1 = MeteorClient.mc.world.getEntitiesByClass(ItemFrameEntity.class, MeteorClient.mc.player.getBoundingBox().expand(range), var0 -> true);
      Map<ItemBo, BlockPos> var2 = new HashMap<>();

      for (ItemFrameEntity var4 : var1) {
         ItemStack var5 = var4.getHeldItemStack();
         if (!var5.isEmpty()) {
            BlockPos var6 = var4.getBlockPos();
            BlockPos var7 = var6.offset(Direction.Axis.Y, -2);
            BlockState var8 = MeteorClient.mc.world.getBlockState(var7);
            if (HeItemUtils.isShulkerBox(var8.getBlock().asItem())) {
               ItemBo var9 = new ItemBo(var5);
               var2.put(var9, var7);
            }
         }
      }

      if (var2.isEmpty()) {
         ChatUtils.warning("没有符合条件的盒子");
      } else {
         StringBuilder var10 = new StringBuilder();

         for (ItemBo var12 : var2.keySet()) {
            var10.append(',').append(var12.getName());
         }

         ChatUtils.info("成功识别: " + var10.substring(1));
      }

      return var2;
   }

   public static Optional<BlockPos> getOtherChestPos(ItemFrameEntity itemFrame) {
      BlockPos var1 = itemFrame.getAttachedBlockPos();
      if (var1 == null) {
         return Optional.empty();
      }

      BlockPos var2 = var1.offset(itemFrame.getFacing().getOpposite());
      BlockState var3 = MeteorClient.mc.world.getBlockState(var2);
      if (var3.getBlock() != Blocks.CHEST) {
         return Optional.empty();
      }

      ChestType var4 = (ChestType)var3.get(ChestBlock.CHEST_TYPE);
      if (var4 == ChestType.SINGLE) {
         return Optional.empty();
      }

      if (MeteorClient.mc.world.getBlockEntity(var2) instanceof ChestBlockEntity var6) {
         Direction var7 = (Direction)var3.get(ChestBlock.FACING);
         BlockPos var8 = null;
         if (var4 == ChestType.LEFT) {
            var8 = getRightChestPos(var2, var7);
         } else if (var4 == ChestType.RIGHT) {
            var8 = getLeftChestPos(var2, var7);
         }

         if (var8 == null) {
            return Optional.empty();
         }

         BlockState var9 = MeteorClient.mc.world.getBlockState(var8);
         if (var9.getBlock() != Blocks.CHEST) {
            return Optional.empty();
         }

         ChestType var10 = (ChestType)var9.get(ChestBlock.CHEST_TYPE);
         if (var10 == ChestType.SINGLE) {
            return Optional.empty();
         }

         Direction var11 = (Direction)var9.get(ChestBlock.FACING);
         if (var7 != var11) {
            return Optional.empty();
         }

         boolean var12 = var4 == ChestType.LEFT && var10 == ChestType.RIGHT || var4 == ChestType.RIGHT && var10 == ChestType.LEFT;
         return !var12 ? Optional.empty() : Optional.of(var8);
      } else {
         return Optional.empty();
      }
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

   public static Vec3d getCameraPos() {
      Freecam var0 = Modules.get().get(Freecam.class);
      return var0 != null && var0.isActive() ? new Vec3d(var0.pos.x, var0.pos.y, var0.pos.z) : MeteorClient.mc.player.getEntityPos();
   }

   public static BlockPos getBlockPos(Vec3d pos) {
      int var1 = MeteorClient.mc.player.getBlockY();
      if (!(pos.y < var1 - 0.75) && !(pos.y > var1 + 2.3)) {
         double var2 = 2.030625;
         Vec3d var4 = MeteorClient.mc.player.getEntityPos();
         BlockPos var5 = BlockPos.ofFloored(pos);
         BlockPos var6 = null;
         double var7 = 1.7976931348623157E308;

         for (int var9 = -1; var9 <= 1; var9++) {
            for (int var10 = -1; var10 <= 1; var10++) {
               BlockPos var11 = var5.add(var9, 0, var10).withY(var1);
               double var12 = var11.getX() + 0.5 - pos.x;
               double var14 = var11.getZ() + 0.5 - pos.z;
               if (!(var12 * var12 + var14 * var14 > var2) && isStandableSpot(var11)) {
                  double var16 = var11.toCenterPos().squaredDistanceTo(var4);
                  if (var16 < var7) {
                     var7 = var16;
                     var6 = var11;
                  }
               }
            }
         }

         return var6;
      } else {
         return null;
      }
   }

   private static boolean isStandableSpot(BlockPos pos) {
      if (!MeteorClient.mc.world.getBlockState(pos).getCollisionShape(MeteorClient.mc.world, pos).isEmpty()) {
         return false;
      }

      BlockPos var1 = pos.up();
      if (!MeteorClient.mc.world.getBlockState(var1).getCollisionShape(MeteorClient.mc.world, var1).isEmpty()) {
         return false;
      }

      BlockPos var2 = pos.down();
      return !MeteorClient.mc.world.getBlockState(var2).getCollisionShape(MeteorClient.mc.world, var2).isEmpty();
   }
}

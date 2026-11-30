package com.xiaohe66.mc.meteor.lotus;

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
   public static boolean a(BlockPos blockPos, BlockState blockState) {
      VoxelShape voxelShape = blockState.getCollisionShape(MeteorClient.mc.world, blockPos);
      if (voxelShape.isEmpty()) {
         return false;
      } else {
         voxelShape = voxelShape.offset(blockPos.getX(), blockPos.getY(), blockPos.getZ());
         Box bounds = new Box(blockPos);

         for (Entity entity : MeteorClient.mc
            .world
            .getOtherEntities(
               null,
               bounds,
               value -> value.isAlive()
                  && !(value instanceof ItemEntity)
                  && !(value instanceof ExperienceOrbEntity)
                  && !(value instanceof ExperienceBottleEntity)
                  && !(value instanceof ArrowEntity)
                  && !(value instanceof EndCrystalEntity)
            )) {
            if (VoxelShapes.matchesAnywhere(voxelShape, VoxelShapes.cuboid(entity.getBoundingBox()), BooleanBiFunction.AND)) {
               return true;
            }
         }

         return false;
      }
   }

   public static Map<ItemBo, StoragePos> a(int number, int number2) {
      BlockPos blockPos = MeteorClient.mc.player.getBlockPos();
      int x = blockPos.getX();
      int y = blockPos.getY();
      int z = blockPos.getZ();
      List<ItemFrameEntity> itemFrameEntityList = MeteorClient.mc
         .world
         .getEntitiesByClass(
            ItemFrameEntity.class, new Box(x - number, y, z - number, x + number, y + number2, z + number), value -> !value.getHeldItemStack().isEmpty()
         );
      Vec3d position = MeteorClient.mc.player.getEntityPos();
      HashMap lookup = new HashMap();

      for (ItemFrameEntity itemFrameEntity : itemFrameEntityList) {
         ItemStack heldStack = itemFrameEntity.getHeldItemStack();
         ItemBo itemBo = new ItemBo(heldStack);
         BlockPos blockPos2 = itemFrameEntity.getBlockPos();
         BlockPos attachedPos = itemFrameEntity.getAttachedBlockPos();
         BlockPos blockPos3 = attachedPos.add(0, 1, 0).offset(itemFrameEntity.getFacing().getOpposite());
         if (MeteorClient.mc.world.getBlockState(blockPos3).getBlock() == Blocks.CHEST) {
            BlockPos blockPos4 = blockPos2.add(0, -2, 0);
            BlockState blockState = MeteorClient.mc.world.getBlockState(blockPos4);
            if (blockState.isAir() || blockState.getBlock() instanceof ShulkerBoxBlock) {
               BlockPos blockPos5 = blockPos4.add(0, -1, 0);
               if (MeteorClient.mc.world.getBlockState(blockPos5).getBlock() == Blocks.PISTON && blockPos4.getY() == MeteorClient.mc.player.getBlockPos().getY()) {
                  BlockPos blockPos6 = blockPos4.offset(itemFrameEntity.getFacing());
                  BlockPos blockPos7 = blockPos3.add(0, -2, 0);
                  if (MeteorClient.mc.world.getBlockState(blockPos6).getBlock() instanceof ButtonBlock) {
                     StorageItem storageItem = StorageItem.a(itemBo);
                     StoragePos storagePos = new StoragePos(storageItem, blockPos2, blockPos3, blockPos7, blockPos4, blockPos6);
                     StoragePos storagePos2 = (StoragePos)lookup.get(itemBo);
                     if (storagePos2 == null) {
                        lookup.put(itemBo, storagePos);
                     } else {
                        ChatUtils.warning("存在多个位置: %s", new Object[]{itemBo.e()});
                        double decimalValue = storagePos.f().toCenterPos().distanceTo(position);
                        double decimalValue2 = storagePos2.f().toCenterPos().distanceTo(position);
                        if (decimalValue < decimalValue2) {
                           lookup.put(itemBo, storagePos);
                        }
                     }
                  }
               }
            }
         }
      }

      return lookup;
   }

   public static Map<ItemBo, StoragePos> b(int number, int number2) {
      BlockPos blockPos = MeteorClient.mc.player.getBlockPos();
      int x = blockPos.getX();
      int y = blockPos.getY();
      int z = blockPos.getZ();
      List<ItemFrameEntity> itemFrameEntityList = MeteorClient.mc
         .world
         .getEntitiesByClass(
            ItemFrameEntity.class, new Box(x - number, y, z - number, x + number, y + number2, z + number), value -> !value.getHeldItemStack().isEmpty()
         );
      Vec3d position = MeteorClient.mc.player.getEntityPos();
      HashMap lookup = new HashMap();

      for (ItemFrameEntity itemFrameEntity : itemFrameEntityList) {
         ItemStack heldStack = itemFrameEntity.getHeldItemStack();
         ItemBo itemBo = new ItemBo(heldStack);
         BlockPos blockPos2 = itemFrameEntity.getBlockPos();
         BlockPos attachedPos = itemFrameEntity.getAttachedBlockPos();
         Direction facing = itemFrameEntity.getFacing();
         BlockPos blockPos3 = attachedPos.add(0, 1, 0).offset(facing.getOpposite());
         if (MeteorClient.mc.world.getBlockState(blockPos3).getBlock() == Blocks.CHEST) {
            BlockPos blockPos4 = blockPos2.add(0, -2, 0);
            BlockState blockState = MeteorClient.mc.world.getBlockState(blockPos4);
            if ((blockState.isAir() || blockState.getBlock() instanceof ShulkerBoxBlock) && blockPos4.getY() == MeteorClient.mc.player.getBlockPos().getY()) {
               BlockPos blockPos5 = blockPos4.offset(facing, 2);
               BlockPos blockPos6 = blockPos3.add(0, -2, 0);
               StorageItem storageItem = StorageItem.a(itemBo);
               StoragePos storagePos = new StoragePos(storageItem, blockPos2, blockPos3, blockPos6, blockPos4, blockPos5);
               StoragePos storagePos2 = (StoragePos)lookup.get(itemBo);
               if (storagePos2 == null) {
                  lookup.put(itemBo, storagePos);
               } else {
                  ChatUtils.warning("存在多个位置: %s", new Object[]{itemBo.e()});
                  double decimalValue = storagePos.f().toCenterPos().distanceTo(position);
                  double decimalValue2 = storagePos2.f().toCenterPos().distanceTo(position);
                  if (decimalValue < decimalValue2) {
                     lookup.put(itemBo, storagePos);
                  }
               }
            }
         }
      }

      return lookup;
   }

   public static Map<ItemBo, BlockPos> a(int number) {
      List<ItemFrameEntity> itemFrameEntityList = MeteorClient.mc.world.getEntitiesByClass(ItemFrameEntity.class, MeteorClient.mc.player.getBoundingBox().expand(number), value -> true);
      HashMap<ItemBo, BlockPos> blockPosByItemBo = new HashMap<>();
      Vec3d position = MeteorClient.mc.player.getEntityPos();

      for (ItemFrameEntity itemFrameEntity : itemFrameEntityList) {
         ItemStack heldStack = itemFrameEntity.getHeldItemStack();
         if (!heldStack.isEmpty()) {
            BlockPos blockPos = itemFrameEntity.getBlockPos();
            BlockPos blockPos2 = blockPos.offset(Axis.Y, -2);
            BlockState blockState = MeteorClient.mc.world.getBlockState(blockPos2);
            if (HeItemUtils.a(blockState.getBlock().asItem())) {
               ItemBo itemBo = new ItemBo(heldStack);
               BlockPos blockPos3 = (BlockPos)blockPosByItemBo.get(itemBo);
               if (blockPos3 == null) {
                  blockPosByItemBo.put(itemBo, blockPos2);
               } else {
                  ChatUtils.warning("存在多个卸货点: " + itemBo.e(), new Object[0]);
                  double decimalValue = blockPos2.toCenterPos().distanceTo(position);
                  double decimalValue2 = blockPos3.toCenterPos().distanceTo(position);
                  if (decimalValue < decimalValue2) {
                     blockPosByItemBo.put(itemBo, blockPos2);
                  }
               }
            }
         }
      }

      if (blockPosByItemBo.isEmpty()) {
         ChatUtils.warning("没有符合条件的盒子", new Object[0]);
      } else {
         StringBuilder textBuilder = new StringBuilder();

         for (ItemBo itemBo2 : blockPosByItemBo.keySet()) {
            textBuilder.append(',').append(itemBo2.e());
         }

         ChatUtils.info("成功识别: " + textBuilder.substring(1), new Object[0]);
      }

      return blockPosByItemBo;
   }

   public static Optional<BlockPos> a(ItemFrameEntity itemFrameEntity) {
      BlockPos attachedPos = itemFrameEntity.getAttachedBlockPos();
      if (attachedPos == null) {
         return Optional.empty();
      } else {
         BlockPos blockPos = attachedPos.offset(itemFrameEntity.getFacing().getOpposite());
         BlockState blockState = MeteorClient.mc.world.getBlockState(blockPos);
         if (blockState.getBlock() != Blocks.CHEST) {
            return Optional.empty();
         } else {
            ChestType chestType = (ChestType)blockState.get(ChestBlock.CHEST_TYPE);
            if (chestType == ChestType.SINGLE) {
               return Optional.empty();
            } else if (MeteorClient.mc.world.getBlockEntity(blockPos) instanceof ChestBlockEntity chestBlockEntity) {
               Direction direction = (Direction)blockState.get(ChestBlock.FACING);
               BlockPos blockPos2 = null;
               if (chestType == ChestType.LEFT) {
                  blockPos2 = a(blockPos, direction);
               } else if (chestType == ChestType.RIGHT) {
                  blockPos2 = b(blockPos, direction);
               }

               if (blockPos2 == null) {
                  return Optional.empty();
               } else {
                  BlockState blockState2 = MeteorClient.mc.world.getBlockState(blockPos2);
                  if (blockState2.getBlock() != Blocks.CHEST) {
                     return Optional.empty();
                  } else {
                     ChestType chestType2 = (ChestType)blockState2.get(ChestBlock.CHEST_TYPE);
                     if (chestType2 == ChestType.SINGLE) {
                        return Optional.empty();
                     } else {
                        Direction direction2 = (Direction)blockState2.get(ChestBlock.FACING);
                        if (direction != direction2) {
                           return Optional.empty();
                        } else {
                           boolean condition = chestType == ChestType.LEFT && chestType2 == ChestType.RIGHT || chestType == ChestType.RIGHT && chestType2 == ChestType.LEFT;
                           return !condition ? Optional.empty() : Optional.of(blockPos2);
                        }
                     }
                  }
               }
            } else {
               return Optional.empty();
            }
         }
      }
   }

   private static BlockPos a(BlockPos blockPos, Direction direction) {
      return switch (direction) {
         case NORTH -> blockPos.east();
         case SOUTH -> blockPos.west();
         case WEST -> blockPos.north();
         case EAST -> blockPos.south();
         default -> null;
      };
   }

   private static BlockPos b(BlockPos blockPos, Direction direction) {
      return switch (direction) {
         case NORTH -> blockPos.west();
         case SOUTH -> blockPos.east();
         case WEST -> blockPos.south();
         case EAST -> blockPos.north();
         default -> null;
      };
   }

   public static Vec3d a() {
      Freecam freecam = (Freecam)Modules.get().get(Freecam.class);
      return freecam != null && freecam.isActive() ? new Vec3d(freecam.pos.x, freecam.pos.y, freecam.pos.z) : MeteorClient.mc.player.getEntityPos();
   }

   public static BlockPos a(Vec3d position) {
      int number = MeteorClient.mc.player.getBlockY();
      if (!(position.y < number - 0.75) && !(position.y > number + 2.3)) {
         double decimalValue = 2.030625;
         Vec3d position2 = MeteorClient.mc.player.getEntityPos();
         BlockPos blockPos = BlockPos.ofFloored(position);
         BlockPos blockPos2 = null;
         double decimalValue2 = Double.MAX_VALUE;

         for (int index = -1; index <= 1; index++) {
            for (int index2 = -1; index2 <= 1; index2++) {
               BlockPos blockPos3 = blockPos.add(index, 0, index2).withY(number);
               double x = blockPos3.getX() + 0.5 - position.x;
               double z = blockPos3.getZ() + 0.5 - position.z;
               if (!(x * x + z * z > decimalValue) && a(blockPos3)) {
                  double decimalValue3 = blockPos3.toCenterPos().squaredDistanceTo(position2);
                  if (decimalValue3 < decimalValue2) {
                     decimalValue2 = decimalValue3;
                     blockPos2 = blockPos3;
                  }
               }
            }
         }

         return blockPos2;
      } else {
         return null;
      }
   }

   private static boolean a(BlockPos blockPos) {
      if (!MeteorClient.mc.world.getBlockState(blockPos).getCollisionShape(MeteorClient.mc.world, blockPos).isEmpty()) {
         return false;
      } else {
         BlockPos blockPos2 = blockPos.up();
         if (!MeteorClient.mc.world.getBlockState(blockPos2).getCollisionShape(MeteorClient.mc.world, blockPos2).isEmpty()) {
            return false;
         } else {
            BlockPos blockPos3 = blockPos.down();
            return !MeteorClient.mc.world.getBlockState(blockPos3).getCollisionShape(MeteorClient.mc.world, blockPos3).isEmpty();
         }
      }
   }
}

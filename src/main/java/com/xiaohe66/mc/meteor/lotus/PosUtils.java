package com.xiaohe66.mc.meteor.lotus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PosUtils {
   private static final Logger LOGGER = LoggerFactory.getLogger(PosUtils.class);

   public static void a(BlockPos blockPos, ClientPlayerEntity clientPlayerEntity) {
      double x = blockPos.getX() - clientPlayerEntity.getX();
      double y = blockPos.getY() - clientPlayerEntity.getY();
      double z = blockPos.getZ() - clientPlayerEntity.getZ();
      LOGGER.info(
         "[{},{},{}] - [{},{},{}] = [{},{},{}]",
         new Object[]{
            blockPos.getX(),
            blockPos.getY(),
            blockPos.getZ(),
            String.format("%.2f", clientPlayerEntity.getX()),
            String.format("%.2f", clientPlayerEntity.getY()),
            String.format("%.2f", clientPlayerEntity.getZ()),
            String.format("%.2f", x),
            String.format("%.2f", y),
            String.format("%.2f", z)
         }
      );
   }

   public static List<BlockPos> a(BlockPos blockPos) {
      BlockState blockState = MeteorClient.mc.world.getBlockState(blockPos);
      if (!(blockState.getBlock() instanceof ChestBlock)) {
         return Collections.singletonList(blockPos);
      } else {
         ArrayList items = new ArrayList(2);
         items.add(blockPos);
         ChestType chestType = (ChestType)blockState.get(ChestBlock.CHEST_TYPE);
         if (chestType != ChestType.SINGLE) {
            Direction direction = (Direction)blockState.get(ChestBlock.FACING);
            Direction direction2 = chestType == ChestType.LEFT ? direction.rotateYClockwise() : direction.rotateYCounterclockwise();
            BlockPos blockPos2 = blockPos.offset(direction2);
            BlockState blockState2 = MeteorClient.mc.world.getBlockState(blockPos2);
            if (blockState2.getBlock() instanceof ChestBlock && blockState2.get(ChestBlock.FACING) == direction) {
               items.add(blockPos2);
            }
         }

         return items;
      }
   }
}

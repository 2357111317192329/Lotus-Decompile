package com.xiaohe66.mc.meteor.lotus.util;

import net.minecraft.block.BlockState;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import meteordevelopment.meteorclient.MeteorClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class PosUtils {
   private static final Logger log = LoggerFactory.getLogger(PosUtils.class);

   public PosUtils() {
   }

   public static void printPlayerDiff(BlockPos blockPos, ClientPlayerEntity player) {
      double var2 = blockPos.getX() - player.getX();
      double var4 = blockPos.getY() - player.getY();
      double var6 = blockPos.getZ() - player.getZ();
      log.info(
         "[{},{},{}] - [{},{},{}] = [{},{},{}]",
         blockPos.getX(),
         blockPos.getY(),
         blockPos.getZ(),
         String.format("%.2f", player.getX()),
         String.format("%.2f", player.getY()),
         String.format("%.2f", player.getZ()),
         String.format("%.2f", var2),
         String.format("%.2f", var4),
         String.format("%.2f", var6)
      );
   }

   public static List<BlockPos> getChestPositions(BlockPos pos) {
      BlockState var1 = MeteorClient.mc.world.getBlockState(pos);
      if (!(var1.getBlock() instanceof ChestBlock)) {
         return Collections.singletonList(pos);
      }

      List var2 = new ArrayList(2);
      var2.add(pos);
      ChestType var3 = (ChestType)var1.get(ChestBlock.CHEST_TYPE);
      if (var3 != ChestType.SINGLE) {
         Direction var4 = (Direction)var1.get(ChestBlock.FACING);
         Direction var5 = var3 == ChestType.LEFT ? var4.rotateYClockwise() : var4.rotateYCounterclockwise();
         BlockPos var6 = pos.offset(var5);
         BlockState var7 = MeteorClient.mc.world.getBlockState(var6);
         if (var7.getBlock() instanceof ChestBlock && var7.get(ChestBlock.FACING) == var4) {
            var2.add(var6);
         }
      }

      return var2;
   }
}

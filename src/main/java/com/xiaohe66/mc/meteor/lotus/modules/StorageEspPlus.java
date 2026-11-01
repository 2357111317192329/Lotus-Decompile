package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.xiaohe66.mc.meteor.lotus.event.StorageEspLineEvent;
import com.xiaohe66.mc.meteor.lotus.event.StorageFinderEvent;
import com.xiaohe66.mc.meteor.lotus.util.Const;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;

public class StorageEspPlus extends Module {
   private static final Cache<String, Boolean> storageStatusCache = CacheBuilder.newBuilder()
      .maximumSize(1024L)
      .expireAfterWrite(5L, TimeUnit.SECONDS)
      .expireAfterAccess(5L, TimeUnit.SECONDS)
      .build();
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   public final Setting<Boolean> storageEspEnable = this.sgGeneral.add(new Builder().name("存储透视增强").description("减少存储透视的连接线").defaultValue(true).build());
   public final Setting<Boolean> stashFinderEnable = this.sgGeneral.add(new Builder().name("存储查找器增强").description("减少存储查找器的提示").defaultValue(true).build());
   private final Setting<List<Block>> excludeBlock = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.BlockListSetting.Builder()
            .name("排除方块")
            .description("附近有指定方块时不显示连接线")
            .defaultValue(
               Blocks.WAXED_COPPER_BLOCK,
               Blocks.WAXED_OXIDIZED_COPPER,
               Blocks.MOSSY_COBBLESTONE,
               Blocks.MOSSY_STONE_BRICKS,
               Blocks.NETHER_BRICKS,
               Blocks.BLACKSTONE,
               Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS
            )
            .build()
      );
   private final Setting<Integer> excludeRange = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.IntSetting.Builder().name("排除范围").description("排除范围").min(1).sliderMax(5).defaultValue(3).build());
   private final Setting<Integer> excludeValue = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.IntSetting.Builder().name("排除阈值").description("达到阈值后不显示连接线").min(1).sliderMax(10).defaultValue(5).build()
      );
   private final Setting<Integer> storageQty = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.IntSetting.Builder()
            .name("强制容器数")
            .description("当附近的容器达到指定数量时，强制显示连接线")
            .min(1)
            .sliderMax(10)
            .defaultValue(3)
            .build()
      );

   public StorageEspPlus() {
      super(Const.CATEGORY, "V存储查找增强", "给[存储透视]和[存储查找器]增加排除遗迹的选项");
   }

   @EventHandler
   private void onEvent(StorageEspLineEvent event) {
      if (this.storageEspEnable.get() && this.testInStructure(event.getBlockEntity())) {
         event.cancel();
      }
   }

   @EventHandler
   private void onEvent(StorageFinderEvent event) {
      if (this.stashFinderEnable.get() && this.testInStructure(event.getBlockEntity())) {
         event.cancel();
      }
   }

   private boolean testInStructure(BlockEntity blockEntity) {
      BlockPos var2 = blockEntity.getPos();
      String var3 = var2.getX() + "_" + var2.getY() + "_" + var2.getZ();

      try {
         return (Boolean)storageStatusCache.get(var3, () -> this.doTestInStructure(blockEntity));
      } catch (ExecutionException var5) {
         var5.printStackTrace();
         return false;
      }
   }

   private boolean doTestInStructure(BlockEntity blockEntity) {
      int var2 = this.excludeRange.get() - 1;
      List<Block> var3 = this.excludeBlock.get();
      Set<Item> var4 = var3.stream().map(Block::asItem).collect(Collectors.toSet());
      int var5 = 0;
      int var6 = 0;
      BlockPos var7 = blockEntity.getPos();
      int var8 = var7.getX() - var2;
      int var9 = var7.getX() + var2;
      int var10 = var7.getY() - var2;
      int var11 = var7.getY() + var2;
      int var12 = var7.getZ() - var2;
      int var13 = var7.getZ() + var2;

      for (int var14 = var8; var14 <= var9; var14++) {
         for (int var15 = var10; var15 <= var11; var15++) {
            for (int var16 = var12; var16 <= var13; var16++) {
               BlockPos var17 = new BlockPos(var14, var15, var16);
               BlockState var18 = MeteorClient.mc.world.getBlockState(var17);
               Item var19 = var18.getBlock().asItem();
               if (var19 == Items.CHEST || var19 == Items.TRAPPED_CHEST || var19 == Items.HOPPER) {
                  var6++;
               } else if (var4.contains(var19)) {
                  var5++;
               }
            }
         }
      }

      return var6 < this.storageQty.get() && var5 >= this.excludeValue.get();
   }
}

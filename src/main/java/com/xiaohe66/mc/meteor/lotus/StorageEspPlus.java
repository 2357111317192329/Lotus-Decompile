package com.xiaohe66.mc.meteor.lotus;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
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
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;

public class StorageEspPlus extends Module {
   private static final Cache<String, Boolean> cache = CacheBuilder.newBuilder()
      .maximumSize(1024L)
      .expireAfterWrite(5L, TimeUnit.SECONDS)
      .expireAfterAccess(5L, TimeUnit.SECONDS)
      .build();
   private final SettingGroup defaultSettingGroup = this.settings.getDefaultGroup();
   public final Setting<Boolean> enhanceStorageEsp = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("存储透视增强")).description("减少存储透视的连接线")).defaultValue(true)).build());
   public final Setting<Boolean> enhanceStorageFinder = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("存储查找器增强")).description("减少存储查找器的提示")).defaultValue(true)).build());
   private final Setting<List<Block>> excludedBlocks = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BlockListSetting.Builder)((meteordevelopment.meteorclient.settings.BlockListSetting.Builder)new meteordevelopment.meteorclient.settings.BlockListSetting.Builder()
                  .name("排除方块"))
               .description("附近有指定方块时不显示连接线"))
            .defaultValue(
               new Block[]{
                  Blocks.WAXED_COPPER_BLOCK,
                  Blocks.WAXED_OXIDIZED_COPPER,
                  Blocks.MOSSY_COBBLESTONE,
                  Blocks.MOSSY_STONE_BRICKS,
                  Blocks.NETHER_BRICKS,
                  Blocks.BLACKSTONE,
                  Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS
               }
            )
            .build()
      );
   private final Setting<Integer> exclusionRange = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("排除范围"))
                  .description("排除范围"))
               .min(1)
               .sliderMax(5)
               .defaultValue(3))
            .build()
      );
   private final Setting<Integer> exclusionThreshold = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("排除阈值"))
                  .description("达到阈值后不显示连接线"))
               .min(1)
               .sliderMax(10)
               .defaultValue(5))
            .build()
      );
   private final Setting<Integer> forcedContainerCount = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("强制容器数"))
                  .description("当附近的容器达到指定数量时，强制显示连接线"))
               .min(1)
               .sliderMax(10)
               .defaultValue(3))
            .build()
      );

   public StorageEspPlus() {
      super(Const.category, "V存储查找增强", "给[存储透视]和[存储查找器]增加排除遗迹的选项");
   }

   @EventHandler
   private void onEvent(StorageEspLineEvent event) {
      if ((Boolean)this.enhanceStorageEsp.get() && this.a(event.a())) {
         event.e();
      }
   }

   @EventHandler
   private void onEvent(StorageFinderEvent event) {
      if ((Boolean)this.enhanceStorageFinder.get() && this.a(event.a())) {
         event.e();
      }
   }

   private boolean a(BlockEntity blockEntity) {
      BlockPos position = blockEntity.getPos();
      String z = position.getX() + "_" + position.getY() + "_" + position.getZ();

      try {
         return (Boolean)cache.get(z, () -> this.b(blockEntity));
      } catch (ExecutionException exception) {
         exception.printStackTrace();
         return false;
      }
   }

   private boolean b(BlockEntity blockEntity) {
      int number = (Integer)this.exclusionRange.get() - 1;
      List<Block> blocks = this.excludedBlocks.get();
      Set elements = blocks.stream().map(Block::asItem).collect(Collectors.toSet());
      int index = 0;
      int index2 = 0;
      BlockPos position = blockEntity.getPos();
      int x = position.getX() - number;
      int x2 = position.getX() + number;
      int y = position.getY() - number;
      int y2 = position.getY() + number;
      int z = position.getZ() - number;
      int z2 = position.getZ() + number;

      for (int index3 = x; index3 <= x2; index3++) {
         for (int index4 = y; index4 <= y2; index4++) {
            for (int index5 = z; index5 <= z2; index5++) {
               BlockPos blockPos = new BlockPos(index3, index4, index5);
               BlockState blockState = MeteorClient.mc.world.getBlockState(blockPos);
               Item item = blockState.getBlock().asItem();
               if (item == Items.CHEST || item == Items.TRAPPED_CHEST || item == Items.HOPPER) {
                  index2++;
               } else if (elements.contains(item)) {
                  index++;
               }
            }
         }
      }

      return index2 < (Integer)this.forcedContainerCount.get() && index >= (Integer)this.exclusionThreshold.get();
   }
}

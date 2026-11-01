package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.enums.SlabType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Pair;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import com.xiaohe66.mc.meteor.lotus.modules.printer.PrinterBlockState;
import com.xiaohe66.mc.meteor.lotus.modules.printer.PrinterMode;
import com.xiaohe66.mc.meteor.lotus.modules.printer.PrinterSorter;
import com.xiaohe66.mc.meteor.lotus.util.HeBlockUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.HePosUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeRotationUtils;
import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent.Post;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.DoubleSetting.Builder;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class Printer extends BaseModule {
   private static final Logger log = LoggerFactory.getLogger(Printer.class);
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgPlatform = this.settings.createGroup("平台打印");
   private final SettingGroup sgAntiMob = this.settings.createGroup("防刷怪");
   private final SettingGroup sgRendering = this.settings.createGroup("渲染");
   private final Setting<Double> printingRange = this.sgGeneral
      .add(new Builder().name("放置范围(格)").description("放置范围(格)").defaultValue(4.1).min(1.0).sliderMin(1.0).max(6.0).sliderMax(6.0).build());
   private final Setting<Integer> blocksPerTick = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.IntSetting.Builder()
            .name("打印数量(每tick)")
            .description("打印数量(每tick)")
            .defaultValue(1)
            .min(1)
            .sliderMax(16)
            .build()
      );
   private final Setting<List<Block>> blacklist = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.BlockListSetting.Builder().name("黑名单").description("不允许放置的方块").build());
   private final Setting<Integer> placeCooldown = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.IntSetting.Builder()
            .name("放置超时")
            .description("同一位置失败后冷却 tick")
            .defaultValue(20)
            .min(0)
            .sliderMax(100)
            .build()
      );
   private final Setting<Integer> maxRayCheckPerTick = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.IntSetting.Builder()
            .name("面校验上限(每tick)")
            .description("每tick进行射线面校验的最大次数。射线校验开销大, 限制后可防止扫描大量不可达位置时掉帧; 调低可减少卡顿, 但打印响应会变慢")
            .defaultValue(16)
            .min(1)
            .sliderMax(64)
            .build()
      );
   private final Setting<PrinterSorter> sortAlgorithm = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("优先打印"))
                  .description("打印的优先级"))
               .defaultValue(PrinterSorter.近处))
            .build()
      );
   private final Setting<PrinterMode> printerMode = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("打印模式"))
                  .description("打印模式"))
               .defaultValue(PrinterMode.投影打印))
            .build()
      );
   private final Setting<List<Block>> platformBlocks = this.sgPlatform
      .add(
         new meteordevelopment.meteorclient.settings.BlockListSetting.Builder()
            .name("平台方块")
            .description("搭建平台时使用的方块")
            .defaultValue(Blocks.STONE_BRICKS, Blocks.STONE_BRICK_SLAB, Blocks.SMOOTH_STONE, Blocks.SMOOTH_STONE_SLAB)
            .visible(() -> this.printerMode.get() == PrinterMode.平台打印)
            .build()
      );
   private final Setting<Boolean> topSlab = this.sgPlatform
      .add(
         new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
            .name("是否上半砖")
            .description("在打印半砖时, 打印上半砖还是下半砖")
            .defaultValue(true)
            .visible(() -> this.printerMode.get() == PrinterMode.平台打印)
            .build()
      );
   private final Setting<List<Block>> antiMobBlocks = this.sgAntiMob
      .add(
         new meteordevelopment.meteorclient.settings.BlockListSetting.Builder()
            .name("防刷怪方块")
            .description("在做防刷怪时使用的方块")
            .defaultValue(
               Blocks.ACTIVATOR_RAIL,
               Blocks.COBBLESTONE_SLAB,
               Blocks.DETECTOR_RAIL,
               Blocks.POWERED_RAIL,
               Blocks.RAIL,
               Blocks.STONE_BRICK_SLAB,
               Blocks.SMOOTH_STONE_SLAB
            )
            .visible(() -> this.printerMode.get() == PrinterMode.防刷怪)
            .build()
      );
   private final Setting<Boolean> antiSmallMobs = this.sgAntiMob
      .add(
         new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
            .name("防矮小生物")
            .description("对仅有1格净空的位置(蜘蛛/洞穴蜘蛛/蠹虫/末影螨)也放置防刷怪方块")
            .defaultValue(false)
            .visible(() -> this.printerMode.get() == PrinterMode.防刷怪)
            .build()
      );
   private final Setting<Integer> fadeTime = this.sgRendering
      .add(
         new meteordevelopment.meteorclient.settings.IntSetting.Builder().name("渲染淡出时间(tick)").description("渲染淡出时间").defaultValue(5).sliderRange(1, 20).build()
      );
   private final Setting<SettingColor> colour = this.sgRendering
      .add(
         new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
            .name("渲染颜色")
            .description("渲染颜色")
            .defaultValue(new SettingColor(95, 190, 255))
            .build()
      );
   private final List<Pair<Integer, BlockPos>> renderPosList = new ArrayList<>();
   private final Map<BlockPos, Integer> placeCooldownMap = new HashMap<>();
   private final List<PrinterBlockState> needPlaceBlockList = new ArrayList<>();
   private int nextBlockIndex = 0;
   private WorldSchematic schematicWorld;
   private Supplier<List<BlockPos>> blockPosSupplier;

   public Printer() {
      super("A打印机", "3c专用。投影打印、平台打印、防刷怪。使用前请使用Via跨版本到1.20.6以下", 0);
   }

   @Override
   public void onActivate() {
      if (this.printerMode.get() == PrinterMode.投影打印) {
         this.schematicWorld = SchematicWorldHandler.getSchematicWorld();
         if (this.schematicWorld == null) {
            this.warning("未加载投影");
            this.toggle();
         }
      }
   }

   @EventHandler
   private void onTick(Post var1) {
      if (!this.isReady()) {
         this.toggle();
      } else {
         this.renderPosList.forEach(var0 -> var0.setLeft((Integer)var0.getLeft() - 1));
         this.renderPosList.removeIf(var0 -> (Integer)var0.getLeft() <= 0);
         this.placeCooldownMap.replaceAll((var0, var1x) -> var1x - 1);
         this.placeCooldownMap.entrySet().removeIf(var0 -> var0.getValue() <= 0);
         if (this.checkAndDecrement()) {
            try {
               List var2;
               if (this.printerMode.get() == PrinterMode.投影打印) {
                  var2 = this.getSchematicPlaceBlocks();
               } else if (this.printerMode.get() == PrinterMode.平台打印) {
                  if (this.platformBlocks.get().isEmpty()) {
                     this.warning("平台方块至少选择1个");
                     this.toggle();
                     return;
                  }

                  var2 = this.getPlatformPlaceBlocks();
               } else {
                  if (this.printerMode.get() != PrinterMode.防刷怪) {
                     return;
                  }

                  if (this.antiMobBlocks.get().isEmpty()) {
                     this.warning("防刷怪方块至少选择1个");
                     this.toggle();
                     return;
                  }

                  var2 = this.getAntiMobPlaceBlocks();
               }

               this.selectBlocksToPlace(var2);
               this.placeBlocks();
               this.setDelay();
            } catch (Exception var3) {
               log.error("onTickPost error", var3);
               this.error("onTickPost error:" + var3.getMessage());
            }
         }
      }
   }

   private void placeBlocks() {
      HeInvUtils.stopSprinting();

      try {
         for (PrinterBlockState var2 : this.needPlaceBlockList) {
            BlockPos var3 = var2.getBlockPos();
            BlockState var4 = null;
            Block var5 = null;
            int var6 = -1;

            for (BlockState var8 : var2.getCandidateStates()) {
               var5 = var8.getBlock();
               Item var9 = var5.asItem();
               var6 = HeInvUtils.findItemSlot(var9);
               if (var6 != -1) {
                  var4 = var8;
                  break;
               }
            }

            if (var4 == null) {
               return;
            }

            HeInvUtils.swapTo(var6);
            Collection var13 = var4.getProperties();
            if (var5 instanceof SlabBlock) {
               HeBlockUtils.placeSlab(var3, var4);
            } else if (var5 instanceof StairsBlock) {
               HeBlockUtils.placeStairs(var3, var4);
            } else if (var2.requiresSneaking()) {
               clickPlace(var2, var3);
            } else if (HeBlockUtils.isTorch(var5)) {
               HeBlockUtils.placeTorch(var3, var4);
            } else if (var13.contains(Properties.FACING)) {
               placeDirectional(var4, var5, var3, Properties.FACING, var2.getClickDirection());
            } else if (var13.contains(Properties.HOPPER_FACING)) {
               HeBlockUtils.placeHopper(var3, var4);
            } else if (var13.contains(Properties.HORIZONTAL_FACING)) {
               placeDirectional(var4, var5, var3, Properties.HORIZONTAL_FACING, var2.getClickDirection());
            } else {
               clickPlace(var2, var3);
            }

            this.renderPosList.add(new Pair(this.fadeTime.get(), var3));
            this.placeCooldownMap.put(var3, this.placeCooldown.get());
            HeInvUtils.swapTo(var6);
            HeInvUtils.sendCloseScreenPacket();
         }
      } finally {
         HeInvUtils.startSprinting();
      }

      this.needPlaceBlockList.clear();
   }

   private static void clickPlace(PrinterBlockState var0, BlockPos var1) {
      Direction var2 = var0.getClickDirection();
      if (var2 != null) {
         HeBlockUtils.placeBlock(var1, var2);
      } else {
         HeBlockUtils.isContainer(var1);
      }
   }

   private static void placeDirectional(
      BlockState blockState, Block block, BlockPos blockPos, EnumProperty<Direction> property, Direction clickDirection
   ) {
      Direction var5 = (Direction)blockState.get(property);
      Direction var6 = HeBlockUtils.isObserverOrHopper(block) ? var5 : var5.getOpposite();
      if (clickDirection != null) {
         HeBlockUtils.placeBlock(blockPos, var6, clickDirection);
      } else {
         HeBlockUtils.placeBlockAtSide(blockPos, var6);
      }
   }

   private void selectBlocksToPlace(List<PrinterBlockState> blocks) {
      if (this.needPlaceBlockList.isEmpty() && !blocks.isEmpty()) {
         int var2 = this.maxRayCheckPerTick.get();
         int var3 = blocks.size();
         int var4 = 0;

         for (int var5 = 0; var5 < var3 && var2 > 0; var5++) {
            PrinterBlockState var6 = (PrinterBlockState)blocks.get((this.nextBlockIndex + var5) % var3);
            var4++;
            BlockPos var7 = var6.getBlockPos();
            if (var7.getY() <= DataManager.getRenderLayerRange().getLayerMax()) {
               BlockState var8 = var6.getTargetState();
               if (this.printerMode.get() == PrinterMode.防刷怪) {
                  boolean var9 = var8.getBlock() instanceof PlantBlock;
                  if (!var8.isAir() && !var9 || this.antiMobBlocks.get().contains(var8.getBlock())) {
                     continue;
                  }
               } else if (HeBlockUtils.isSolid(var8)) {
                  continue;
               }

               if ((this.placeCooldown.get() == 0 || !this.placeCooldownMap.containsKey(var7)) && var8.isReplaceable()) {
                  for (BlockState var10 : var6.getCandidateStates()) {
                     if (var10 != null && !var10.isAir()) {
                        Block var11 = var10.getBlock();
                        if (!this.blacklist.get().contains(var11)) {
                           Item var12 = var11.asItem();
                           if (var12 instanceof BlockItem var13 && HeInvUtils.isInHotbar(var12) && !HePosUtils.isEntityInside(var7, var10)) {
                              var2--;
                              Direction var14 = HeBlockUtils.getPlaceSide(var7, this.printingRange.get(), 0.0);
                              if (var14 != null) {
                                 var6.setClickDirection(var14);
                                 this.needPlaceBlockList.add(var6);
                              }
                              break;
                           }
                        }
                     }
                  }

                  if (this.needPlaceBlockList.size() >= this.blocksPerTick.get()) {
                     break;
                  }
               }
            }
         }

         this.nextBlockIndex = (this.nextBlockIndex + var4) % var3;
      }
   }

   private List<PrinterBlockState> getAntiMobPlaceBlocks() {
      List<Block> var1 = this.antiMobBlocks.get();
      List var2 = var1.stream()
         .<BlockState>map(Block::getDefaultState)
         .map(var0 -> var0.getBlock() instanceof SlabBlock ? (BlockState)var0.with(SlabBlock.TYPE, SlabType.BOTTOM) : var0)
         .toList();
      int var3 = (int)Math.ceil(this.printingRange.get());
      double var4 = this.printingRange.get() * this.printingRange.get();
      List var6 = new ArrayList();
      BlockPos var7 = this.mc.player.getBlockPos();

      for (int var8 = -var3; var8 <= var3; var8++) {
         for (int var9 = -var3; var9 <= var3; var9++) {
            int var10 = 2147483647;

            for (int var11 = 1; var11 >= -var3; var11--) {
               BlockPos var12 = var7.add(var8, var11, var9);
               BlockState var13 = this.mc.world.getBlockState(var12);
               if (HeBlockUtils.isReplaceable(var13, var12)) {
                  BlockState var14 = this.mc.world.getBlockState(var12.down());
                  if (HeBlockUtils.isSolid(var14) && BlockUtils.isValidSpawnBlock(var14) && (HeBlockUtils.isAboveClear(var12) || this.antiSmallMobs.get())) {
                     var10 = var11;
                     break;
                  }
               }
            }

            if (var10 != 2147483647) {
               BlockPos var15 = var7.add(var8, var10, var9);
               double var16 = this.mc.player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(var15));
               if (!(var16 > var4)) {
                  PrinterBlockState var17 = new PrinterBlockState(var15, var16);
                  var17.setCandidateStates(var2);
                  var17.setTargetState(this.mc.world.getBlockState(var15));
                  var17.setRequiresSneaking(true);
                  var6.add(var17);
               }
            }
         }
      }

      this.sortAlgorithm.get().sort(var6);
      return var6;
   }

   private List<PrinterBlockState> getPlatformPlaceBlocks() {
      List var1 = new ArrayList();
      BlockPos var2 = this.getPlatformCenterPos();
      Vec3d var3 = this.mc.player.getEyePos();
      double var4 = this.printingRange.get() * this.printingRange.get();
      List<Block> var6 = this.platformBlocks.get();
      SlabType var7 = this.topSlab.get() ? SlabType.TOP : SlabType.BOTTOM;
      List var8 = var6.stream()
         .<BlockState>map(Block::getDefaultState)
         .map(var1x -> var1x.getBlock() instanceof SlabBlock ? (BlockState)var1x.with(SlabBlock.TYPE, var7) : var1x)
         .toList();
      int var9 = this.printingRange.get().intValue();
      int var10 = var2.getX() - var9;

      for (int var11 = var2.getX() + var9; var10 <= var11; var10++) {
         int var12 = var2.getZ() - var9;

         for (int var13 = var2.getZ() + var9; var12 <= var13; var12++) {
            BlockPos var14 = new BlockPos(var10, var2.getY(), var12);
            double var15 = var3.squaredDistanceTo(var14.toCenterPos());
            if (!(var15 > var4)) {
               PrinterBlockState var17 = new PrinterBlockState(var14, var15);
               BlockState var18 = this.mc.world.getBlockState(var14);
               var17.setCandidateStates(var8);
               var17.setTargetState(var18);
               var17.setRequiresSneaking(true);
               var1.add(var17);
            }
         }
      }

      this.sortAlgorithm.get().sort(var1);
      return var1;
   }

   private BlockPos getPlatformCenterPos() {
      Vec3d var1 = this.mc.player.getEntityPos();
      BlockPos var2 = this.mc.player.getBlockPos();
      if (var1.getY() - var2.getY() >= 0.5) {
         var2 = var2.up();
      }

      for (int var3 = 0; var3 < 3; var3++) {
         var2 = var2.down();
         Vec3d var4 = var2.toCenterPos();
         boolean var5 = var1.getX() < var4.getX();
         boolean var6 = var1.getZ() < var4.getZ();
         List<BlockPos> var7 = new ArrayList(4);
         var7.add(var2);
         if (var5 && var6) {
            var7.add(var2.west());
            var7.add(var2.north().west());
            var7.add(var2.north());
         } else if (!var5 && var6) {
            var7.add(var2.east());
            var7.add(var2.north().east());
            var7.add(var2.north());
         } else if (var5) {
            var7.add(var2.west());
            var7.add(var2.south().west());
            var7.add(var2.south());
         } else {
            var7.add(var2.east());
            var7.add(var2.south().east());
            var7.add(var2.south());
         }

         for (BlockPos var9 : var7) {
            BlockState var10 = this.mc.world.getBlockState(var9);
            if (HeBlockUtils.isSolid(var10)) {
               return var2;
            }
         }
      }

      return this.mc.player.getBlockPos().down();
   }

   private List<PrinterBlockState> getSchematicPlaceBlocks() {
      int var1 = (int)Math.ceil(this.printingRange.get());
      double var2 = this.printingRange.get() * this.printingRange.get();
      List var4 = new ArrayList();
      List<BlockPos> var5;
      if (this.blockPosSupplier != null) {
         var5 = this.blockPosSupplier.get();
      } else {
         int var6 = var1 * 2 + 1;
         BlockPos var7 = this.mc.player.getBlockPos();
         var5 = new ArrayList<BlockPos>(var6 * var6 * var6);

         for (int var8 = -var1; var8 < var1; var8++) {
            for (int var9 = -var1; var9 <= var1; var9++) {
               for (int var10 = -var1; var10 <= var1; var10++) {
                  var5.add(var7.add(var9, var8, var10));
               }
            }
         }
      }

      for (BlockPos var14 : var5) {
         if (DataManager.getRenderLayerRange().isPositionWithinRange(var14)) {
            double var15 = this.mc.player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(var14));
            if (!(var15 > var2)) {
               PrinterBlockState var16 = new PrinterBlockState(var14, var15);
               BlockState var11 = this.schematicWorld.getBlockState(var14);
               BlockState var12 = this.mc.world.getBlockState(var14);
               var16.setCandidateStates(Collections.singletonList(var11));
               var16.setTargetState(var12);
               var4.add(var16);
            }
         }
      }

      if (this.blockPosSupplier == null) {
         this.sortAlgorithm.get().sort(var4);
      }

      return var4;
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      this.renderPosList
         .forEach(
            var2 -> {
               Color var3 = new Color(
                  this.colour.get().r,
                  this.colour.get().g,
                  this.colour.get().b,
                  (int)((float)((Integer)var2.getLeft()).intValue() / this.fadeTime.get().intValue() * this.colour.get().a)
               );
               event.renderer.box((BlockPos)var2.getRight(), var3, null, ShapeMode.Sides, 0);
            }
         );
   }

   public void startPrinting() {
      if (this.printerMode.get() != PrinterMode.投影打印) {
         this.printerMode.set(PrinterMode.投影打印);
      }

      if (!this.isActive()) {
         this.toggle();
      }
   }

   public void setBlockPosSupplier(Supplier<List<BlockPos>> supplier) {
      this.blockPosSupplier = supplier;
   }

   public void reset() {
      this.renderPosList.clear();
      this.placeCooldownMap.clear();
      this.nextBlockIndex = 0;
   }

   @Override
   public void onDeactivate() {
      this.reset();
      HeRotationUtils.clearKeptRotation();
      this.blockPosSupplier = null;
   }
}

package com.xiaohe66.mc.meteor.lotus;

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
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.render.FreeLook;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ChestBlock;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.enums.ChestType;
import net.minecraft.block.enums.SlabType;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Direction.Axis;
import net.minecraft.util.shape.VoxelShape;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Printer extends BaseModule {
   private static final Logger LOGGER = LoggerFactory.getLogger(Printer.class);
   private final SettingGroup generalSettings = this.settings.getDefaultGroup();
   private final SettingGroup platformSettings = this.settings.createGroup("平台打印");
   private final SettingGroup spawnProofSettings = this.settings.createGroup("防刷怪");
   private final SettingGroup renderSettings = this.settings.createGroup("渲染");
   private final Setting<Double> placementRange = this.generalSettings
      .add(((Builder)((Builder)new Builder().name("放置范围(格)")).description("放置范围(格)")).defaultValue(4.1).min(1.0).sliderMin(1.0).max(6.0).sliderMax(6.0).build());
   private final Setting<Integer> placementsPerTick = this.generalSettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("打印数量(每tick)"))
                  .description("打印数量(每tick)"))
               .defaultValue(1))
            .min(1)
            .sliderMax(16)
            .build()
      );
   private final Setting<Boolean> freeLookMovement = this.generalSettings
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                        .name("自由视角移动"))
                     .description("开启后自动启用 FreeLook(相机模式), 并按相机视角重映射 WASD 按键: 手动走位方向相对相机视角而非玩家实体朝向(相机可自由转动, 按 W 即朝屏幕方向走, 边走边打印)。关闭模块或本开关时自动复位按键与 FreeLook"))
                  .defaultValue(false))
               .onChanged(this::b))
            .build()
      );
   private final Setting<List<Block>> blacklistedBlocks = this.generalSettings
      .add(
         ((meteordevelopment.meteorclient.settings.BlockListSetting.Builder)((meteordevelopment.meteorclient.settings.BlockListSetting.Builder)new meteordevelopment.meteorclient.settings.BlockListSetting.Builder()
                  .name("黑名单"))
               .description("不允许放置的方块"))
            .build()
      );
   private final Setting<Integer> placementTimeout = this.generalSettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("放置超时"))
                  .description("同一位置失败后冷却 tick"))
               .defaultValue(10))
            .min(0)
            .sliderMax(40)
            .build()
      );
   private final Setting<Integer> faceCheckLimitPerTick = this.generalSettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("面校验上限(每tick)"))
                  .description("每tick进行射线面校验的最大次数。射线校验开销大, 限制后可防止扫描大量不可达位置时掉帧; 调低可减少卡顿, 但打印响应会变慢"))
               .defaultValue(16))
            .min(1)
            .sliderMax(64)
            .build()
      );
   private final Setting<PrinterSorter> placementPriority = this.generalSettings
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("优先打印"))
                  .description("打印的优先级"))
               .defaultValue(PrinterSorter.b))
            .build()
      );
   private final Setting<PrinterMode> printerMode = this.generalSettings
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("打印模式"))
                  .description("打印模式"))
               .defaultValue(PrinterMode.a))
            .build()
      );
   private final Setting<List<Block>> platformBlocks = this.platformSettings
      .add(
         ((meteordevelopment.meteorclient.settings.BlockListSetting.Builder)((meteordevelopment.meteorclient.settings.BlockListSetting.Builder)((meteordevelopment.meteorclient.settings.BlockListSetting.Builder)new meteordevelopment.meteorclient.settings.BlockListSetting.Builder()
                     .name("平台方块"))
                  .description("搭建平台时使用的方块"))
               .defaultValue(new Block[]{Blocks.STONE_BRICKS, Blocks.STONE_BRICK_SLAB, Blocks.SMOOTH_STONE, Blocks.SMOOTH_STONE_SLAB})
               .visible(() -> this.printerMode.get() == PrinterMode.b))
            .build()
      );
   private final Setting<Boolean> upperSlab = this.platformSettings
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                        .name("是否上半砖"))
                     .description("在打印半砖时, 打印上半砖还是下半砖"))
                  .defaultValue(true))
               .visible(() -> this.printerMode.get() == PrinterMode.b))
            .build()
      );
   private final Setting<List<Block>> spawnProofBlocks = this.spawnProofSettings
      .add(
         ((meteordevelopment.meteorclient.settings.BlockListSetting.Builder)((meteordevelopment.meteorclient.settings.BlockListSetting.Builder)((meteordevelopment.meteorclient.settings.BlockListSetting.Builder)new meteordevelopment.meteorclient.settings.BlockListSetting.Builder()
                     .name("防刷怪方块"))
                  .description("在做防刷怪时使用的方块"))
               .defaultValue(
                  new Block[]{
                     Blocks.ACTIVATOR_RAIL,
                     Blocks.COBBLESTONE_SLAB,
                     Blocks.DETECTOR_RAIL,
                     Blocks.POWERED_RAIL,
                     Blocks.RAIL,
                     Blocks.STONE_BRICK_SLAB,
                     Blocks.SMOOTH_STONE_SLAB
                  }
               )
               .visible(() -> this.printerMode.get() == PrinterMode.c))
            .build()
      );
   private final Setting<Boolean> preventSmallMobSpawns = this.spawnProofSettings
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                        .name("防矮小生物"))
                     .description("对仅有1格净空的位置(蜘蛛/洞穴蜘蛛/蠹虫/末影螨)也放置防刷怪方块"))
                  .defaultValue(false))
               .visible(() -> this.printerMode.get() == PrinterMode.c))
            .build()
      );
   private final Setting<Integer> renderFadeTicks = this.renderSettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("渲染淡出时间(tick)"))
                  .description("渲染淡出时间"))
               .defaultValue(5))
            .sliderRange(1, 20)
            .build()
      );
   private final Setting<SettingColor> renderColor = this.renderSettings
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("渲染颜色"))
               .description("渲染颜色"))
            .defaultValue(new SettingColor(95, 190, 255))
            .build()
      );
   private final List<ObjectInt<BlockPos>> renderedPlacements = new ArrayList<>();
   private final Map<BlockPos, Integer> placementCooldowns = new HashMap<>();
   private final MovementHandler movementHandler = new MovementHandler();
   private boolean externallyControlled;
   private final List<PrinterBlockState> pendingPlacements = new ArrayList<>();
   private int scanIndex = 0;
   private Integer platformY;
   private static final int DEFAULT_FACE_CHECK_LIMIT = 5;
   private WorldSchematic schematicWorld;
   private Supplier<List<BlockPos>> candidatePositionSupplier;

   public Printer() {
      super("A打印机", "3c专用。投影打印、平台打印、防刷怪。使用前请使用Via跨版本到1.20.6以下", 0);
   }

   public void onActivate() {
      if (this.printerMode.get() == PrinterMode.a) {
         this.schematicWorld = SchematicWorldHandler.getSchematicWorld();
         if (this.schematicWorld == null) {
            this.warning("未加载投影", new Object[0]);
            this.toggle();
         }
      }

      if (this.printerMode.get() == PrinterMode.b) {
         this.platformY = this.z();
         if (this.platformY == null) {
            this.warning("未找到脚下的平台方块, 站到平台上后自动重试", new Object[0]);
         }
      } else {
         this.platformY = null;
      }

      if (this.isActive() && (Boolean)this.freeLookMovement.get() && !this.externallyControlled) {
         LotusUtils.f();
      }
   }

   @EventHandler
   private void onTickPost(Post event) {
      if (!this.h()) {
         this.toggle();
      } else {
         this.c();
         this.renderedPlacements.forEach(ObjectInt::decrement);
         this.renderedPlacements.removeIf(ObjectInt::isNonPositive);
         this.placementCooldowns.replaceAll((value, value2) -> value2 - 1);
         this.placementCooldowns.entrySet().removeIf(value3 -> value3.getValue() <= 0);
         if (this.d()) {
            try {
               List items;
               if (this.printerMode.get() == PrinterMode.a) {
                  items = this.A();
               } else if (this.printerMode.get() == PrinterMode.b) {
                  if (((List)this.platformBlocks.get()).isEmpty()) {
                     this.warning("平台方块至少选择1个", new Object[0]);
                     this.toggle();
                     return;
                  }

                  items = this.y();
               } else {
                  if (this.printerMode.get() != PrinterMode.c) {
                     return;
                  }

                  if (((List)this.spawnProofBlocks.get()).isEmpty()) {
                     this.warning("防刷怪方块至少选择1个", new Object[0]);
                     this.toggle();
                     return;
                  }

                  items = this.x();
               }

               this.a(items);
               this.w();
               this.l();
            } catch (Exception exception) {
               LOGGER.error("onTickPost error", exception);
               this.error("onTickPost error:" + exception.getMessage(), new Object[0]);
            }
         }
      }
   }

   private void b(boolean condition) {
      if (condition) {
         if (this.isActive()) {
            LotusUtils.f();
         }
      } else {
         LotusUtils.g();
      }
   }

   private void c() {
      if ((Boolean)this.freeLookMovement.get()) {
         FreeLook freeLook = (FreeLook)Modules.get().get(FreeLook.class);
         float yaw = freeLook.isActive() ? freeLook.cameraYaw : this.mc.player.getYaw();
         this.movementHandler.a(yaw);
      }
   }

   private void w() {
      for (PrinterBlockState printerBlockState : this.pendingPlacements) {
         BlockPos blockPos = printerBlockState.a();
         BlockState blockState = null;
         Block block = null;
         int number = -1;

         for (BlockState blockState2 : printerBlockState.c()) {
            block = blockState2.getBlock();
            Item item = block.asItem();
            number = HeInvUtils.a(item);
            if (number != -1) {
               blockState = blockState2;
               break;
            }
         }

         if (blockState == null) {
            return;
         }

         BlockState blockState3 = blockState;
         Block block2 = block;
         HeInvUtils.a(number, () -> {
            Collection collection = blockState3.getProperties();
            boolean condition;
            if (block2 instanceof SlabBlock) {
               condition = HeBlockUtils.a(blockPos, blockState3);
            } else if (block2 instanceof StairsBlock) {
               condition = HeBlockUtils.b(blockPos, blockState3);
            } else if (printerBlockState.e()) {
               condition = a(printerBlockState, blockPos);
            } else if (HeBlockUtils.a(block2)) {
               condition = HeBlockUtils.c(blockPos, blockState3);
            } else if (collection.contains(Properties.FACING)) {
               condition = a(blockState3, block2, blockPos, Properties.FACING, printerBlockState.f());
            } else if (collection.contains(Properties.HOPPER_FACING)) {
               condition = HeBlockUtils.d(blockPos, blockState3);
            } else if (collection.contains(Properties.HORIZONTAL_FACING)) {
               condition = a(blockState3, block2, blockPos, Properties.HORIZONTAL_FACING, printerBlockState.f());
            } else {
               condition = a(printerBlockState, blockPos);
            }

            if (condition) {
               this.renderedPlacements.add(ObjectInt.of(blockPos, (Integer)this.renderFadeTicks.get()));
            }

            this.placementCooldowns.put(blockPos, (Integer)this.placementTimeout.get());
         });
      }

      this.pendingPlacements.clear();
   }

   private static boolean a(PrinterBlockState printerBlockState, BlockPos blockPos) {
      Direction direction = printerBlockState.f();
      return direction != null ? HeBlockUtils.c(blockPos, direction) : HeBlockUtils.d(blockPos);
   }

   private static boolean a(BlockState blockState, Block block, BlockPos blockPos, EnumProperty<Direction> enumProperty, Direction direction) {
      Direction direction2 = (Direction)blockState.get(enumProperty);
      Direction direction3 = HeBlockUtils.d(block) ? direction2 : direction2.getOpposite();
      return direction != null ? HeBlockUtils.a(blockPos, direction3, direction) : HeBlockUtils.e(blockPos, direction3);
   }

   private void a(List<PrinterBlockState> printerBlockStateList) {
      if (this.pendingPlacements.isEmpty() && !printerBlockStateList.isEmpty()) {
         int index = (Integer)this.faceCheckLimitPerTick.get();
         int size = printerBlockStateList.size();
         int index2 = 0;

         for (int index3 = 0; index3 < size && index > 0; index3++) {
            PrinterBlockState printerBlockState = (PrinterBlockState)printerBlockStateList.get((this.scanIndex + index3) % size);
            index2++;
            BlockPos blockPos = printerBlockState.a();
            if (blockPos.getY() <= DataManager.getRenderLayerRange().getLayerMax()) {
               BlockState blockState = printerBlockState.d();
               if (this.printerMode.get() == PrinterMode.c) {
                  boolean condition = blockState.getBlock() instanceof PlantBlock;
                  if (!blockState.isAir() && !condition || ((List)this.spawnProofBlocks.get()).contains(blockState.getBlock())) {
                     continue;
                  }
               } else if (HeBlockUtils.b(blockState)) {
                  continue;
               }

               if (((Integer)this.placementTimeout.get() == 0 || !this.placementCooldowns.containsKey(blockPos)) && blockState.isReplaceable()) {
                  for (BlockState blockState2 : printerBlockState.c()) {
                     if (blockState2 != null && !blockState2.isAir()) {
                        Block block = blockState2.getBlock();
                        if (!((List)this.blacklistedBlocks.get()).contains(block)) {
                           Item item = block.asItem();
                           if (item instanceof BlockItem blockItem
                              && HeInvUtils.b(item)
                              && !HePosUtils.a(blockPos, blockState2)
                              && !this.a(printerBlockState, blockState2)
                              && (!blockState2.getProperties().contains(Properties.HOPPER_FACING) || HeBlockUtils.e(blockPos, blockState2) != null)) {
                              index--;
                              Direction direction = HeBlockUtils.a(blockPos, (Double)this.placementRange.get(), 0.0);
                              if (direction != null) {
                                 printerBlockState.a(direction);
                                 this.pendingPlacements.add(printerBlockState);
                              }
                              break;
                           }
                        }
                     }
                  }

                  if (this.pendingPlacements.size() >= (Integer)this.placementsPerTick.get()) {
                     break;
                  }
               }
            }
         }

         this.scanIndex = (this.scanIndex + index2) % size;
      }
   }

   private boolean a(PrinterBlockState printerBlockState, BlockState blockState) {
      BlockPos blockPos = this.a(printerBlockState.a(), blockState);
      if (blockPos != null && this.b(blockPos, blockState)) {
         double decimalValue = this.mc.player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(blockPos));
         return printerBlockState.b() < decimalValue;
      } else {
         return false;
      }
   }

   private BlockPos a(BlockPos blockPos, BlockState blockState) {
      if (!(blockState.getBlock() instanceof ChestBlock)) {
         return null;
      } else {
         ChestType chestType = (ChestType)blockState.get(ChestBlock.CHEST_TYPE);
         if (chestType == ChestType.SINGLE) {
            return null;
         } else {
            Direction direction = (Direction)blockState.get(ChestBlock.FACING);
            Direction direction2 = chestType == ChestType.LEFT ? direction.rotateYClockwise() : direction.rotateYCounterclockwise();
            return blockPos.offset(direction2);
         }
      }
   }

   private boolean b(BlockPos blockPos, BlockState blockState) {
      BlockState blockState2 = this.mc.world.getBlockState(blockPos);
      return !(blockState2.getBlock() instanceof ChestBlock) ? true : blockState2.get(ChestBlock.FACING) != blockState.get(ChestBlock.FACING);
   }

   private List<PrinterBlockState> x() {
      List<Block> blocks = this.spawnProofBlocks.get();
      List items = blocks.stream()
         .<BlockState>map(Block::getDefaultState)
         .map(value -> value.getBlock() instanceof SlabBlock ? (BlockState)value.with(SlabBlock.TYPE, SlabType.BOTTOM) : value)
         .toList();
      int number = (int)Math.ceil((Double)this.placementRange.get());
      double decimalValue = (Double)this.placementRange.get() * (Double)this.placementRange.get();
      ArrayList items2 = new ArrayList();
      BlockPos blockPos = this.mc.player.getBlockPos();

      for (int index = -number; index <= number; index++) {
         for (int index2 = -number; index2 <= number; index2++) {
            int number2 = Integer.MAX_VALUE;

            for (int index3 = 1; index3 >= -number; index3--) {
               BlockPos blockPos2 = blockPos.add(index, index3, index2);
               BlockState blockState = this.mc.world.getBlockState(blockPos2);
               if (HeBlockUtils.a(blockState, blockPos2)) {
                  BlockState blockState2 = this.mc.world.getBlockState(blockPos2.down());
                  if (HeBlockUtils.b(blockState2) && BlockUtils.isValidSpawnBlock(blockState2) && (HeBlockUtils.e(blockPos2) || (Boolean)this.preventSmallMobSpawns.get())) {
                     number2 = index3;
                     break;
                  }
               }
            }

            if (number2 != Integer.MAX_VALUE) {
               BlockPos blockPos3 = blockPos.add(index, number2, index2);
               double decimalValue2 = this.mc.player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(blockPos3));
               if (!(decimalValue2 > decimalValue)) {
                  PrinterBlockState printerBlockState = new PrinterBlockState(blockPos3, decimalValue2);
                  printerBlockState.a(items);
                  printerBlockState.a(this.mc.world.getBlockState(blockPos3));
                  printerBlockState.a(true);
                  items2.add(printerBlockState);
               }
            }
         }
      }

      ((PrinterSorter)this.placementPriority.get()).a(items2);
      return items2;
   }

   private List<PrinterBlockState> y() {
      ArrayList items = new ArrayList();
      if (this.platformY == null) {
         this.platformY = this.z();
         if (this.platformY == null) {
            return items;
         }
      }

      if (this.mc.player.getY() <= this.platformY.intValue()) {
         return items;
      } else {
         BlockPos blockPos = this.mc.player.getBlockPos();
         BlockPos z2 = new BlockPos(blockPos.getX(), this.platformY, blockPos.getZ());
         Vec3d position = this.mc.player.getEyePos();
         double decimalValue = (Double)this.placementRange.get() * (Double)this.placementRange.get();
         List<Block> blocks = this.platformBlocks.get();
         SlabType slabType = this.upperSlab.get() ? SlabType.TOP : SlabType.BOTTOM;
         List items2 = blocks.stream()
            .<BlockState>map(Block::getDefaultState)
            .map(value -> value.getBlock() instanceof SlabBlock ? (BlockState)value.with(SlabBlock.TYPE, slabType) : value)
            .toList();
         int number = ((Double)this.placementRange.get()).intValue();
         int x2 = z2.getX() - number;

         for (int x3 = z2.getX() + number; x2 <= x3; x2++) {
            int z3 = z2.getZ() - number;

            for (int z4 = z2.getZ() + number; z3 <= z4; z3++) {
               BlockPos y2 = new BlockPos(x2, z2.getY(), z3);
               double decimalValue2 = position.squaredDistanceTo(y2.toCenterPos());
               if (!(decimalValue2 > decimalValue)) {
                  PrinterBlockState printerBlockState = new PrinterBlockState(y2, decimalValue2);
                  BlockState blockState = this.mc.world.getBlockState(y2);
                  printerBlockState.a(items2);
                  printerBlockState.a(blockState);
                  printerBlockState.a(true);
                  items.add(printerBlockState);
               }
            }
         }

         ((PrinterSorter)this.placementPriority.get()).a(items);
         return items;
      }
   }

   private Integer z() {
      if (this.mc.player != null && this.mc.world != null) {
         Vec3d position = this.mc.player.getEntityPos();
         BlockPos blockPos = this.mc.player.getBlockPos();
         int x2 = position.getX() < blockPos.getX() + 0.5 ? -1 : 1;
         int z2 = position.getZ() < blockPos.getZ() + 0.5 ? -1 : 1;
         ArrayList<BlockPos> positions = new ArrayList<>(4);
         positions.add(blockPos);
         positions.add(blockPos.add(x2, 0, 0));
         positions.add(blockPos.add(0, 0, z2));
         positions.add(blockPos.add(x2, 0, z2));
         Integer number = null;

         for (BlockPos blockPos2 : positions) {
            for (int index = 0; index >= -5; index--) {
               BlockPos z3 = new BlockPos(blockPos2.getX(), blockPos.getY() + index, blockPos2.getZ());
               if (this.a(this.mc.world.getBlockState(z3), z3, position.getY())) {
                  if (number == null || z3.getY() > number) {
                     number = z3.getY();
                  }
                  break;
               }
            }
         }

         return number;
      } else {
         return null;
      }
   }

   private boolean a(BlockState blockState, BlockPos blockPos, double decimalValue) {
      if (!blockState.isAir() && blockState.getFluidState().isEmpty()) {
         VoxelShape voxelShape = blockState.getCollisionShape(this.mc.world, blockPos);
         return voxelShape.isEmpty() ? false : blockPos.getY() + voxelShape.getMax(Axis.Y) <= decimalValue + 1.0E-4;
      } else {
         return false;
      }
   }

   private List<PrinterBlockState> A() {
      int number = (int)Math.ceil((Double)this.placementRange.get());
      double decimalValue = (Double)this.placementRange.get() * (Double)this.placementRange.get();
      ArrayList items = new ArrayList();
      List<BlockPos> positions;
      if (this.candidatePositionSupplier != null) {
         positions = this.candidatePositionSupplier.get();
      } else {
         int number2 = number * 2 + 1;
         BlockPos blockPos = this.mc.player.getBlockPos();
         positions = new ArrayList<>(number2 * number2 * number2);

         for (int index = -number; index < number; index++) {
            for (int index2 = -number; index2 <= number; index2++) {
               for (int index3 = -number; index3 <= number; index3++) {
                  positions.add(blockPos.add(index2, index, index3));
               }
            }
         }
      }

      for (BlockPos blockPos2 : positions) {
         if (DataManager.getRenderLayerRange().isPositionWithinRange(blockPos2)) {
            double decimalValue2 = this.mc.player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(blockPos2));
            if (!(decimalValue2 > decimalValue)) {
               PrinterBlockState printerBlockState = new PrinterBlockState(blockPos2, decimalValue2);
               BlockState blockState = this.schematicWorld.getBlockState(blockPos2);
               BlockState blockState2 = this.mc.world.getBlockState(blockPos2);
               printerBlockState.a(Collections.singletonList(blockState));
               printerBlockState.a(blockState2);
               items.add(printerBlockState);
            }
         }
      }

      if (this.candidatePositionSupplier == null) {
         ((PrinterSorter)this.placementPriority.get()).a(items);
      }

      return items;
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      this.renderedPlacements
         .forEach(
            value -> {
               Color color = new Color(
                  ((SettingColor)this.renderColor.get()).r,
                  ((SettingColor)this.renderColor.get()).g,
                  ((SettingColor)this.renderColor.get()).b,
                  (int)((float)value.getCount() / ((Integer)this.renderFadeTicks.get()).intValue() * ((SettingColor)this.renderColor.get()).a)
               );
               event.renderer.box(value.getValue(), color, null, ShapeMode.Sides, 0);
            }
         );
   }

   public void a(boolean externallyControlled) {
      this.externallyControlled = externallyControlled;
   }

   public void a() {
      if (this.printerMode.get() != PrinterMode.a) {
         this.printerMode.set(PrinterMode.a);
      }

      if (!this.isActive()) {
         this.toggle();
      }
   }

   public void a(Supplier<List<BlockPos>> candidatePositionSupplier) {
      this.candidatePositionSupplier = candidatePositionSupplier;
   }

   public void b() {
      this.renderedPlacements.clear();
      this.placementCooldowns.clear();
      this.scanIndex = 0;
   }

   public void onDeactivate() {
      this.b();
      this.platformY = null;
      HeRotationUtils.b();
      this.candidatePositionSupplier = null;
      if ((Boolean)this.freeLookMovement.get() && !this.externallyControlled) {
         this.movementHandler.a();
         LotusUtils.g();
      }
   }
}

package com.xiaohe66.mc.meteor.lotus;

import com.mojang.blaze3d.vertex.VertexFormatElement;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.BlockUpdateEvent;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WSection;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.containers.WVerticalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.gui.widgets.pressable.WCheckbox;
import meteordevelopment.meteorclient.gui.widgets.pressable.WMinus;
import meteordevelopment.meteorclient.renderer.Renderer3D;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.render.Freecam;
import meteordevelopment.meteorclient.utils.misc.Pool;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils.MobSpawn;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SnowBlock;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.BlockPos.Mutable;
import net.minecraft.world.LightType;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

public class RedstoneAssist extends Module {
   private static final Identifier identifier = Identifier.of("lotus", "textures/misc/light_level_numbers.png");
   private static final float[] floatValueArray = new float[]{-1.0F, -1.0F, 1.0F, 1.0F};
   private static final float[] floatValueArray2 = new float[]{1.0F, -1.0F, -1.0F, 1.0F};
   private static final float[] floatValueArray3 = new float[]{0.0F, 0.0F, 0.25F, 0.25F};
   private static final float[] floatValueArray4 = new float[]{0.0F, 0.25F, 0.25F, 0.0F};
   private final List<SphereConfig> sphereConfigList = new ArrayList<>();
   private final Map<SphereConfig, LongArrayList> longArrayListBySphereConfig = new HashMap<>();
   private final Map<SphereConfig, Integer> numberBySphereConfig = new HashMap<>();
   private final Pool<Marker> pool = new Pool(Marker::new);
   private final List<Marker> markerList = new ArrayList<>();
   private final Mutable mutablePos = new Mutable();
   private final Mutable mutablePos2 = new Mutable();
   private BlockPos blockPos;
   private Direction direction;
   private int tickCounter;
   private int lastScanTick;
   private boolean rescanPending = true;
   private final SettingGroup defaultSettingGroup = this.settings.getDefaultGroup();
   private final SettingGroup lightDisplaySettings = this.settings.createGroup("亮度显示");
   private final BoolSetting showLightLevel = (BoolSetting)this.lightDisplaySettings
      .add(((Builder)((Builder)((Builder)((Builder)new Builder().name("亮度显示")).description("渲染亮度数值")).defaultValue(true)).onChanged(this::a)).build());
   private final Setting<Integer> horizontalRange = this.lightDisplaySettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("水平范围"))
                     .description("水平扫描半径（格）"))
                  .defaultValue(32))
               .min(1)
               .sliderMax(64)
               .onChanged(value -> this.rescanPending = true))
            .build()
      );
   private final Setting<Integer> verticalRange = this.lightDisplaySettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("垂直范围"))
                     .description("垂直扫描半径（格）"))
                  .defaultValue(24))
               .min(1)
               .sliderMax(64)
               .onChanged(value2 -> this.rescanPending = true))
            .build()
      );
   private final Setting<Integer> rescanDistance = this.lightDisplaySettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("重扫距离"))
                  .description("移动超过该格数才重扫亮度（水平/垂直任一方向）"))
               .defaultValue(4))
            .min(1)
            .sliderMax(16)
            .build()
      );
   private final Setting<Integer> fallbackRescanInterval = this.lightDisplaySettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("兜底重扫间隔"))
                  .description("即使没移动，也至少间隔这么多 tick 重扫一次（20 tick = 1 秒）"))
               .defaultValue(20))
            .min(1)
            .sliderMax(200)
            .build()
      );
   private final Setting<Boolean> rescanOnBlockChange = this.lightDisplaySettings
      .add(((Builder)((Builder)((Builder)new Builder().name("方块变化重扫")).description("扫描范围内方块发生变化时立即重扫（站着挖/放方块也能刷新）")).defaultValue(true)).build());
   private final Setting<Boolean> renderThroughWalls = this.lightDisplaySettings
      .add(((Builder)((Builder)((Builder)new Builder().name("透视显示")).description("允许透过方块看到显示")).defaultValue(false)).build());
   private final Setting<Integer> spawnLightThreshold = this.lightDisplaySettings
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("刷怪阈值"))
                     .description("低于此亮度可能刷怪（原版1.21为0, 旧版为7, 下界猪人为11）"))
                  .defaultValue(0))
               .min(0)
               .sliderMax(15)
               .onChanged(value3 -> this.rescanPending = true))
            .build()
      );
   private final Setting<Boolean> showBoxes = this.lightDisplaySettings
      .add(((Builder)((Builder)((Builder)new Builder().name("显示方框")).description("危险区域显示方框")).defaultValue(true)).build());
   private final Setting<Boolean> showNumbers = this.lightDisplaySettings.add(((Builder)((Builder)((Builder)new Builder().name("显示数字")).description("显示亮度数值")).defaultValue(true)).build());
   private final Setting<Double> numberScale = this.lightDisplaySettings
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                  .name("数字大小"))
               .description("数字显示大小"))
            .defaultValue(0.1)
            .min(0.01)
            .sliderMax(0.2)
            .decimalPlaces(2)
            .build()
      );
   private final Setting<SettingColor> spawnableColor = this.lightDisplaySettings
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("刷怪颜色"))
               .description("可能刷怪时的显示颜色"))
            .defaultValue(new SettingColor(200, 0, 0))
            .build()
      );
   private final Setting<SettingColor> safeColor = this.lightDisplaySettings
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("安全颜色"))
               .description("亮度安全时的显示颜色"))
            .defaultValue(new SettingColor(0, 200, 0))
            .build()
      );
   private final Setting<Boolean> includeSmallMobs = this.lightDisplaySettings
      .add(
         ((Builder)((Builder)((Builder)((Builder)new Builder().name("含矮小生物")).description("对仅有1格净空的位置(蜘蛛/洞穴蜘蛛/蠹虫/末影螨)也显示为可刷怪")).defaultValue(false))
               .onChanged(value4 -> this.rescanPending = true))
            .build()
      );

   public RedstoneAssist() {
      super(Const.category, "V生电辅助", "显示方块亮度等级和刷怪风险区域");
   }

   public void onActivate() {
      this.rescanPending = true;
      this.blockPos = null;
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.world != null && this.mc.player != null) {
         this.tickCounter++;
         this.c();
         if ((Boolean)this.showLightLevel.get() && this.a()) {
            this.b();
            this.blockPos = BlockPos.ofFloored(HePosUtils.a());
            this.direction = this.d();
            this.lastScanTick = this.tickCounter;
            this.rescanPending = false;
         }
      }
   }

   private boolean a() {
      if (!this.rescanPending && this.blockPos != null) {
         if (this.tickCounter - this.lastScanTick >= (Integer)this.fallbackRescanInterval.get()) {
            return true;
         } else {
            Vec3d position = HePosUtils.a();
            int number = (Integer)this.rescanDistance.get();
            return !(Math.abs(position.x - this.blockPos.getX()) > number) && !(Math.abs(position.y - this.blockPos.getY()) > number) && !(Math.abs(position.z - this.blockPos.getZ()) > number)
               ? this.direction != this.d()
               : true;
         }
      } else {
         return true;
      }
   }

   @EventHandler
   private void onBlockUpdate(BlockUpdateEvent event) {
      if ((Boolean)this.showLightLevel.get() && (Boolean)this.rescanOnBlockChange.get() && this.blockPos != null) {
         BlockPos blockPos2 = event.pos;
         if (Math.abs(blockPos2.getX() - this.blockPos.getX()) <= (Integer)this.horizontalRange.get()
            && Math.abs(blockPos2.getY() - this.blockPos.getY()) <= (Integer)this.verticalRange.get()
            && Math.abs(blockPos2.getZ() - this.blockPos.getZ()) <= (Integer)this.horizontalRange.get()) {
            this.rescanPending = true;
         }
      }
   }

   private void b() {
      this.pool.freeAll(this.markerList);
      this.markerList.clear();
      Vec3d position = HePosUtils.a();
      int number = MathHelper.floor(position.x);
      int number2 = MathHelper.floor(position.y);
      int number3 = MathHelper.floor(position.z);
      int number4 = (Integer)this.horizontalRange.get();
      int number5 = (Integer)this.verticalRange.get();
      int number6 = number4 * number4;
      int number7 = (Integer)this.spawnLightThreshold.get();
      boolean condition = (Boolean)this.includeSmallMobs.get();
      int number8 = Math.max(this.mc.world.getBottomY(), number2 - number5);
      int number9 = Math.min(this.mc.world.getTopYInclusive(), number2 + number5);
      Mutable mutablePos3 = this.mutablePos;
      WorldChunk worldChunk = null;
      ChunkSection[] chunkSectionArray = null;
      int number10 = Integer.MIN_VALUE;
      int number11 = Integer.MIN_VALUE;
      int number12 = Integer.MIN_VALUE;

      for (int index = number - number4; index <= number + number4; index++) {
         int number13 = index - number;
         int number14 = number13 * number13;

         for (int index2 = number3 - number4; index2 <= number3 + number4; index2++) {
            int number15 = index2 - number3;
            if (number14 + number15 * number15 <= number6) {
               int number16 = index >> 4;
               int number17 = index2 >> 4;
               if (number16 != number11 || number17 != number12) {
                  worldChunk = this.mc.world.getChunk(number16, number17);
                  chunkSectionArray = worldChunk.getSectionArray();
                  number11 = number16;
                  number12 = number17;
                  int number18 = worldChunk.getHighestNonEmptySection();
                  number10 = number18 < 0 ? Integer.MIN_VALUE : this.mc.world.getBottomY() + (number18 << 4) + 15;
               }

               if (!worldChunk.isEmpty()) {
                  int number19 = Math.min(number9, number10);
                  if (number19 >= number8) {
                     BlockState blockState = this.mc.world.getBlockState(mutablePos3.set(index, number8 - 1, index2));
                     int number20 = Integer.MIN_VALUE;

                     for (int index3 = number8; index3 <= number19; index3++) {
                        int number21 = this.mc.world.getSectionIndex(index3);
                        if (number21 != number20) {
                           number20 = number21;
                           if (number21 >= 0 && number21 < chunkSectionArray.length && chunkSectionArray[number21].isEmpty()) {
                              index3 = (index3 & -16) + 15;
                              blockState = Blocks.AIR.getDefaultState();
                              continue;
                           }
                        }

                        mutablePos3.set(index, index3, index2);
                        BlockState blockState2 = worldChunk.getBlockState(mutablePos3);
                        if (!blockState2.isAir() && HeBlockUtils.c(blockState2)) {
                           blockState = blockState2;
                        } else {
                           MobSpawn mobSpawn = this.a(mutablePos3, blockState2, blockState, number7);
                           if (mobSpawn != MobSpawn.Always && mobSpawn != MobSpawn.Potential) {
                              if (HeBlockUtils.a(blockState2, mutablePos3)) {
                                 this.mutablePos2.set(index, index3 - 1, index2);
                                 if (blockState.isSolidBlock(this.mc.world, this.mutablePos2) && (HeBlockUtils.e(mutablePos3) || condition)) {
                                    this.markerList.add(((Marker)this.pool.get()).a(mutablePos3, true, this.a(mutablePos3)));
                                 }
                              }
                           } else if (HeBlockUtils.e(mutablePos3) || condition) {
                              this.markerList.add(((Marker)this.pool.get()).a(mutablePos3, false, this.a(mutablePos3)));
                           }

                           blockState = blockState2;
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void c() {
      for (SphereConfig sphereConfig : this.sphereConfigList) {
         if ((Boolean)sphereConfig.c.get() && (Boolean)sphereConfig.h.get()) {
            int number = this.numberBySphereConfig.getOrDefault(sphereConfig, 0);
            if (number > 0) {
               this.numberBySphereConfig.put(sphereConfig, number - 1);
            } else {
               this.numberBySphereConfig.put(sphereConfig, (Integer)sphereConfig.i.get());
               BlockPos blockPos2 = (BlockPos)sphereConfig.d.get();
               int number2 = (Integer)sphereConfig.e.get();
               double x2 = blockPos2.getX() + 0.5;
               double y2 = blockPos2.getY() + 0.5;
               double z2 = blockPos2.getZ() + 0.5;
               double decimalValue = (double)number2 * number2;
               LongArrayList longArrayList = this.longArrayListBySphereConfig.computeIfAbsent(sphereConfig, sphereConfig2 -> new LongArrayList());
               longArrayList.clear();
               Mutable mutablePos3 = this.mutablePos;
               int x3 = blockPos2.getX() - number2;
               int x4 = blockPos2.getX() + number2;
               int number3 = Math.max(this.mc.world.getBottomY(), blockPos2.getY() - number2);
               int number4 = Math.min(this.mc.world.getTopYInclusive(), blockPos2.getY() + number2);
               int z3 = blockPos2.getZ() - number2;
               int z4 = blockPos2.getZ() + number2;
               boolean condition = (Boolean)sphereConfig.m.get();

               for (int index = x3; index <= x4; index++) {
                  double decimalValue2 = index + 0.5 - x2;
                  double decimalValue3 = decimalValue2 * decimalValue2;

                  for (int index2 = z3; index2 <= z4; index2++) {
                     double decimalValue4 = index2 + 0.5 - z2;
                     double decimalValue5 = decimalValue3 + decimalValue4 * decimalValue4;
                     if (!(decimalValue5 > decimalValue)) {
                        double decimalValue6 = decimalValue - decimalValue5;

                        for (int index3 = number3; index3 <= number4; index3++) {
                           double decimalValue7 = index3 + 0.5 - y2;
                           if (!(decimalValue7 * decimalValue7 > decimalValue6)) {
                              mutablePos3.set(index, index3, index2);
                              if (this.a(this.mc.world.getBlockState(mutablePos3), mutablePos3)) {
                                 mutablePos3.set(index, index3 + 1, index2);
                                 BlockState blockState = this.mc.world.getBlockState(mutablePos3);
                                 if (HeBlockUtils.a(blockState, mutablePos3) && !HeBlockUtils.c(blockState) && (HeBlockUtils.e(mutablePos3) || condition)) {
                                    longArrayList.add(BlockPos.asLong(index, index3, index2));
                                 }
                              }
                           }
                        }
                     }
                  }
               }

               Vec3d position = HePosUtils.a();
               longArrayList.sort((value, value2) -> Double.compare(a(value, position), a(value2, position)));
            }
         }
      }
   }

   private static double a(long longValue, Vec3d position) {
      double decimalValue = BlockPos.unpackLongX(longValue) + 0.5 - position.x;
      double decimalValue2 = BlockPos.unpackLongY(longValue) + 0.5 - position.y;
      double decimalValue3 = BlockPos.unpackLongZ(longValue) + 0.5 - position.z;
      return decimalValue * decimalValue + decimalValue2 * decimalValue2 + decimalValue3 * decimalValue3;
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (!this.markerList.isEmpty() || !this.sphereConfigList.isEmpty()) {
         Renderer3D renderer3D = this.renderThroughWalls.get() ? event.renderer : event.depthRenderer;
         if ((Boolean)this.showLightLevel.get() && (Boolean)this.showBoxes.get()) {
            for (Marker marker : this.markerList) {
               if (!marker.d) {
                  this.a(renderer3D, marker, (Color)this.spawnableColor.get(), marker.b + 0.01);
               }
            }
         }

         for (SphereConfig sphereConfig : this.sphereConfigList) {
            if ((Boolean)sphereConfig.c.get()) {
               this.b(renderer3D, sphereConfig);
               if ((Boolean)sphereConfig.h.get()) {
                  Renderer3D renderer3D2 = sphereConfig.l.get() ? event.renderer : event.depthRenderer;
                  this.a(renderer3D2, sphereConfig);
               }
            }
         }
      }
   }

   @EventHandler
   private void onWorldRender(WorldEntityRenderEvent event) {
      if ((Boolean)this.showLightLevel.get() && (Boolean)this.showNumbers.get() && !this.markerList.isEmpty()) {
         RenderLayer renderLayer = this.renderThroughWalls.get() ? RenderLayers.textSeeThrough(identifier) : RenderLayers.text(identifier);
         boolean condition = renderLayer.getVertexFormat().contains(VertexFormatElement.UV2);
         Vec3d position = event.c();
         double decimalValue = (Double)this.numberScale.get() * 2.0;
         double decimalValue2 = Math.toRadians(180.0 - this.d().getPositiveHorizontalDegrees());
         float floatValue = (float)Math.cos(decimalValue2);
         float floatValue2 = (float)Math.sin(decimalValue2);
         float[] floatValueArray5 = new float[4];
         float[] floatValueArray6 = new float[4];

         for (int index = 0; index < 4; index++) {
            floatValueArray5[index] = (float)((floatValueArray[index] * floatValue - floatValueArray2[index] * floatValue2) * decimalValue);
            floatValueArray6[index] = (float)((-floatValueArray[index] * floatValue2 - floatValueArray2[index] * floatValue) * decimalValue);
         }

         event.b()
            .submitCustom(
               event.a(),
               renderLayer,
               (value, value2) -> {
                  for (Marker marker : this.markerList) {
                     float floatValue3 = (float)(marker.a + 0.5 - position.x);
                     float floatValue4 = (float)(marker.b + 0.01 - position.y);
                     float floatValue5 = (float)(marker.c + 0.5 - position.z);
                     int number = MathHelper.clamp(marker.e, 0, 15);
                     float floatValue6 = (number & 3) * 0.25F;
                     float floatValue7 = (number >> 2) * 0.25F;
                     Color color = marker.d ? (Color)this.safeColor.get() : (Color)this.spawnableColor.get();
                     int number2 = color.r;
                     int number3 = color.g;
                     int number4 = color.b;
                     int number5 = color.a;

                     for (int index2 = 0; index2 < 4; index2++) {
                        VertexConsumer vertexConsumer = value2.vertex(value, floatValue3 + floatValueArray5[index2], floatValue4, floatValue5 + floatValueArray6[index2])
                           .color(number2, number3, number4, number5)
                           .texture(floatValue6 + floatValueArray3[index2], floatValue7 + floatValueArray4[index2]);
                        if (condition) {
                           vertexConsumer.light(15728880);
                        }
                     }
                  }
               }
            );
      }
   }

   private void a(Renderer3D renderer3D, Marker marker, Color color, double decimalValue) {
      double decimalValue2 = 0.05;
      renderer3D.line(marker.a + decimalValue2, decimalValue, marker.c + decimalValue2, marker.a + 1.0 - decimalValue2, decimalValue, marker.c + decimalValue2, color);
      renderer3D.line(marker.a + 1.0 - decimalValue2, decimalValue, marker.c + decimalValue2, marker.a + 1.0 - decimalValue2, decimalValue, marker.c + 1.0 - decimalValue2, color);
      renderer3D.line(marker.a + 1.0 - decimalValue2, decimalValue, marker.c + 1.0 - decimalValue2, marker.a + decimalValue2, decimalValue, marker.c + 1.0 - decimalValue2, color);
      renderer3D.line(marker.a + decimalValue2, decimalValue, marker.c + 1.0 - decimalValue2, marker.a + decimalValue2, decimalValue, marker.c + decimalValue2, color);
   }

   private void a(Renderer3D renderer3D, SphereConfig sphereConfig) {
      LongArrayList longArrayList = this.longArrayListBySphereConfig.get(sphereConfig);
      if (longArrayList != null && !longArrayList.isEmpty()) {
         Color color = (Color)sphereConfig.j.get();
         Color color2 = new Color(color.r, color.g, color.b, Math.min(255, color.a + 100));
         int number = Math.min(longArrayList.size(), (Integer)sphereConfig.k.get());

         for (int index = 0; index < number; index++) {
            long longValue = longArrayList.getLong(index);
            double decimalValue = BlockPos.unpackLongX(longValue);
            double decimalValue2 = BlockPos.unpackLongZ(longValue);
            double decimalValue3 = BlockPos.unpackLongY(longValue) + 1.005;
            renderer3D.quad(decimalValue, decimalValue3, decimalValue2, decimalValue, decimalValue3, decimalValue2 + 1.0, decimalValue + 1.0, decimalValue3, decimalValue2 + 1.0, decimalValue + 1.0, decimalValue3, decimalValue2, color);
            renderer3D.line(decimalValue, decimalValue3, decimalValue2, decimalValue + 1.0, decimalValue3, decimalValue2, color2);
            renderer3D.line(decimalValue + 1.0, decimalValue3, decimalValue2, decimalValue + 1.0, decimalValue3, decimalValue2 + 1.0, color2);
            renderer3D.line(decimalValue + 1.0, decimalValue3, decimalValue2 + 1.0, decimalValue, decimalValue3, decimalValue2 + 1.0, color2);
            renderer3D.line(decimalValue, decimalValue3, decimalValue2 + 1.0, decimalValue, decimalValue3, decimalValue2, color2);
         }
      }
   }

   private void b(Renderer3D renderer3D, SphereConfig sphereConfig) {
      BlockPos blockPos2 = (BlockPos)sphereConfig.d.get();
      double x2 = blockPos2.getX() + 0.5;
      double y2 = blockPos2.getY() + 0.5;
      double z2 = blockPos2.getZ() + 0.5;
      double decimalValue = ((Integer)sphereConfig.e.get()).intValue();
      int number = (Integer)sphereConfig.f.get();
      Color color = (Color)sphereConfig.g.get();
      int number2 = Math.max(2, number / 2);

      for (int index = 1; index < number2; index++) {
         double decimalValue2 = Math.PI * index / number2;
         double decimalValue3 = y2 + decimalValue * Math.cos(decimalValue2);
         double decimalValue4 = decimalValue * Math.sin(decimalValue2);

         for (int index2 = 0; index2 < number; index2++) {
            double decimalValue5 = (Math.PI * 2) * index2 / number;
            double decimalValue6 = (Math.PI * 2) * ((index2 + 1) % number) / number;
            double decimalValue7 = x2 + decimalValue4 * Math.cos(decimalValue5);
            double decimalValue8 = z2 + decimalValue4 * Math.sin(decimalValue5);
            double decimalValue9 = x2 + decimalValue4 * Math.cos(decimalValue6);
            double decimalValue10 = z2 + decimalValue4 * Math.sin(decimalValue6);
            renderer3D.line(decimalValue7, decimalValue3, decimalValue8, decimalValue9, decimalValue3, decimalValue10, color);
         }
      }

      for (int index3 = 0; index3 < number; index3++) {
         double decimalValue11 = (Math.PI * 2) * index3 / number;

         for (int index4 = 0; index4 < number2; index4++) {
            double decimalValue12 = Math.PI * index4 / number2;
            double decimalValue13 = Math.PI * (index4 + 1) / number2;
            double decimalValue14 = x2 + decimalValue * Math.sin(decimalValue12) * Math.cos(decimalValue11);
            double decimalValue15 = y2 + decimalValue * Math.cos(decimalValue12);
            double decimalValue16 = z2 + decimalValue * Math.sin(decimalValue12) * Math.sin(decimalValue11);
            double decimalValue17 = x2 + decimalValue * Math.sin(decimalValue13) * Math.cos(decimalValue11);
            double decimalValue18 = y2 + decimalValue * Math.cos(decimalValue13);
            double decimalValue19 = z2 + decimalValue * Math.sin(decimalValue13) * Math.sin(decimalValue11);
            renderer3D.line(decimalValue14, decimalValue15, decimalValue16, decimalValue17, decimalValue18, decimalValue19, color);
         }
      }
   }

   private int a(BlockPos blockPos2) {
      return this.mc.world.getLightLevel(LightType.BLOCK, blockPos2);
   }

   private MobSpawn a(BlockPos blockPos2, BlockState blockState, BlockState blockState2, int number) {
      boolean condition = blockState.getBlock() instanceof SnowBlock && (Integer)blockState.get(SnowBlock.LAYERS) == 1;
      if (!HeBlockUtils.a(blockState, blockPos2) && !condition) {
         return MobSpawn.Never;
      } else if (!BlockUtils.isValidSpawnBlock(blockState2)) {
         return MobSpawn.Never;
      } else if (this.mc.world.getLightLevel(LightType.BLOCK, blockPos2) > number) {
         return MobSpawn.Never;
      } else {
         return this.mc.world.getLightLevel(LightType.SKY, blockPos2) > number ? MobSpawn.Potential : MobSpawn.Always;
      }
   }

   private boolean a(BlockState blockState, BlockPos blockPos2) {
      return blockState.isSolidBlock(this.mc.world, blockPos2) && blockState.isOpaque() && blockState.isFullCube(this.mc.world, blockPos2);
   }

   private Direction d() {
      Freecam freecam = (Freecam)Modules.get().get(Freecam.class);
      return freecam != null && freecam.isActive() ? Direction.fromHorizontalDegrees(freecam.yaw) : this.mc.player.getHorizontalFacing();
   }

   public WWidget getWidget(GuiTheme guiTheme) {
      WVerticalList wVerticalList = guiTheme.verticalList();
      this.a(guiTheme, wVerticalList);
      return wVerticalList;
   }

   private void a(GuiTheme guiTheme, WVerticalList wVerticalList) {
      WSection wSection = (WSection)wVerticalList.add(guiTheme.section("球体渲染 (" + this.sphereConfigList.size() + ")")).expandX().widget();
      WTable wTable = (WTable)wSection.add(guiTheme.table()).expandX().widget();

      for (SphereConfig sphereConfig : this.sphereConfigList) {
         WCheckbox wCheckbox = (WCheckbox)wTable.add(guiTheme.checkbox((Boolean)sphereConfig.c.get())).widget();
         wCheckbox.action = () -> sphereConfig.c.set(wCheckbox.checked);
         String text = (String)sphereConfig.b.get() + " 半径=" + sphereConfig.e.get();
         wTable.add(guiTheme.label(text)).expandX().widget();
         WButton wButton = (WButton)wTable.add(guiTheme.button(GuiRenderer.EDIT)).widget();
         wButton.action = () -> this.mc.setScreen(new SphereEditScreen(guiTheme, sphereConfig));
         WButton wButton2 = (WButton)wTable.add(guiTheme.button("定位到玩家")).widget();
         wButton2.action = () -> {
            Vec3d position = HePosUtils.a();
            sphereConfig.d.set(BlockPos.ofFloored(position));
         };
         WMinus wMinus = (WMinus)wTable.add(guiTheme.minus()).widget();
         wMinus.action = () -> {
            this.sphereConfigList.remove(sphereConfig);
            this.longArrayListBySphereConfig.remove(sphereConfig);
            this.numberBySphereConfig.remove(sphereConfig);
            wVerticalList.clear();
            this.a(guiTheme, wVerticalList);
         };
         wTable.row();
      }

      WTable wTable2 = (WTable)wVerticalList.add(guiTheme.table()).expandX().widget();
      WButton wButton3 = (WButton)wTable2.add(guiTheme.button("添加球体")).expandX().widget();
      wButton3.action = () -> {
         Vec3d position2 = HePosUtils.a();
         BlockPos blockPos2 = BlockPos.ofFloored(position2);
         this.sphereConfigList.add(new SphereConfig("球体" + (this.sphereConfigList.size() + 1), blockPos2));
         wVerticalList.clear();
         this.a(guiTheme, wVerticalList);
      };
      wTable2.row();
   }

   public NbtCompound toTag() {
      NbtCompound nbtCompound = super.toTag();
      NbtList nbtList = new NbtList();

      for (SphereConfig sphereConfig : this.sphereConfigList) {
         nbtList.add(sphereConfig.settings.toTag());
      }

      nbtCompound.put("spheres", nbtList);
      return nbtCompound;
   }

   public Module fromTag(NbtCompound nbtCompound) {
      super.fromTag(nbtCompound);
      this.sphereConfigList.clear();
      this.longArrayListBySphereConfig.clear();
      this.numberBySphereConfig.clear();
      if (nbtCompound.contains("spheres")) {
         for (NbtElement nbtElement : nbtCompound.getListOrEmpty("spheres")) {
            if (nbtElement.getType() == 10) {
               SphereConfig sphereConfig = new SphereConfig("", BlockPos.ORIGIN);
               sphereConfig.settings.fromTag((NbtCompound)nbtElement);
               this.sphereConfigList.add(sphereConfig);
            }
         }
      }

      return this;
   }

   private void a(boolean condition) {
      if (!condition) {
         this.pool.freeAll(this.markerList);
         this.markerList.clear();
         this.blockPos = null;
      } else {
         this.rescanPending = true;
      }
   }

   public void onDeactivate() {
      super.onDeactivate();
      this.a(false);
      this.longArrayListBySphereConfig.clear();
      this.numberBySphereConfig.clear();
   }

   // $VF: synthetic method
   public Object a(NbtCompound nbtCompound) {
      return this.fromTag(nbtCompound);
   }
}

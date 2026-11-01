package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.block.BlockState;
import net.minecraft.block.SnowBlock;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.LightType;
import com.xiaohe66.mc.meteor.lotus.modules.redstone.Marker;
import com.xiaohe66.mc.meteor.lotus.modules.redstone.SphereConfig;
import com.xiaohe66.mc.meteor.lotus.modules.redstone.SphereEditScreen;
import com.xiaohe66.mc.meteor.lotus.util.Const;
import com.xiaohe66.mc.meteor.lotus.util.HeBlockUtils;
import com.xiaohe66.mc.meteor.lotus.util.HePosUtils;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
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

public class RedstoneAssist extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup lightOverlayGroup = this.settings.createGroup("亮度显示");
   private final BoolSetting lightOverlay = this.lightOverlayGroup
      .add(new Builder().name("亮度显示").description("渲染亮度数值").defaultValue(true).onChanged(this::onLightOverlayChanged).build());
   private final Setting<Integer> horizontalRange = this.lightOverlayGroup
      .add(new meteordevelopment.meteorclient.settings.IntSetting.Builder().name("水平范围").description("水平扫描范围（格）").defaultValue(32).min(1).sliderMax(64).build());
   private final Setting<Integer> verticalRange = this.lightOverlayGroup
      .add(new meteordevelopment.meteorclient.settings.IntSetting.Builder().name("垂直范围").description("垂直扫描范围（格）").defaultValue(24).min(1).sliderMax(64).build());
   private final Setting<Boolean> seeThroughBlocks = this.lightOverlayGroup
      .add(new Builder().name("透视显示").description("允许透过方块看到显示").defaultValue(false).build());
   private final Setting<Integer> spawnThreshold = this.lightOverlayGroup
      .add(
         new meteordevelopment.meteorclient.settings.IntSetting.Builder()
            .name("刷怪阈值")
            .description("低于此亮度可能刷怪（原版1.21为0, 旧版为7, 下界猪人为11）")
            .defaultValue(0)
            .min(0)
            .sliderMax(15)
            .build()
      );
   private final Setting<Boolean> showBox = this.lightOverlayGroup.add(new Builder().name("显示方框").description("危险区域显示方框").defaultValue(true).build());
   private final Setting<Boolean> showNumber = this.lightOverlayGroup.add(new Builder().name("显示数字").description("显示亮度数值").defaultValue(true).build());
   private final Setting<Double> numberScale = this.lightOverlayGroup
      .add(
         new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
            .name("数字大小")
            .description("数字显示大小")
            .defaultValue(0.1)
            .min(0.01)
            .sliderMax(0.2)
            .decimalPlaces(2)
            .build()
      );
   private final Setting<SettingColor> spawnColor = this.lightOverlayGroup
      .add(
         new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
            .name("刷怪颜色")
            .description("可能刷怪时的显示颜色")
            .defaultValue(new SettingColor(200, 0, 0))
            .build()
      );
   private final Setting<SettingColor> safeColor = this.lightOverlayGroup
      .add(
         new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
            .name("安全颜色")
            .description("亮度安全时的显示颜色")
            .defaultValue(new SettingColor(0, 200, 0))
            .build()
      );
   private final Setting<Boolean> includeSmallMobs = this.lightOverlayGroup
      .add(new Builder().name("含矮小生物").description("对仅有1格净空的位置(蜘蛛/洞穴蜘蛛/蠹虫/末影螨)也显示为可刷怪").defaultValue(false).build());
   private final List<SphereConfig> sphereConfigs = new ArrayList<>();
   private final Map<SphereConfig, List<BlockPos>> spawnableBlocksMap = new HashMap<>();
   private final Map<SphereConfig, Integer> scanCooldownMap = new HashMap<>();
   private final Pool<Marker> markerPool = new Pool<>(Marker::new);
   private final List<Marker> markers = new ArrayList<>();
   private static final boolean[][] DIGIT_SEGMENTS = new boolean[][]{
      {true, true, true, false, true, true, true},
      {false, false, true, false, false, true, false},
      {true, false, true, true, true, false, true},
      {true, false, true, true, false, true, true},
      {false, true, true, true, false, true, false},
      {true, true, false, true, false, true, true},
      {true, true, false, true, true, true, true},
      {true, false, true, false, false, true, false},
      {true, true, true, true, true, true, true},
      {true, true, true, true, false, true, true}
   };
   private static final double[][][] SEGMENT_LINES = new double[10][7][4];
   private final double[] cornersCache = new double[8];

   public RedstoneAssist() {
      super(Const.CATEGORY, "V生电辅助", "显示方块亮度等级和刷怪风险区域");
   }

   @EventHandler
   private void onTick(Pre var1) {
      if (this.lightOverlay.get()) {
         this.markerPool.freeAll(this.markers);
         this.markers.clear();
         Vec3d var2 = HePosUtils.getCameraPos();
         int var3 = (int)Math.floor(var2.x);
         int var4 = (int)Math.floor(var2.y);
         int var5 = (int)Math.floor(var2.z);
         int var6 = this.horizontalRange.get();
         int var7 = this.verticalRange.get();
         BlockPos.Mutable var8 = new BlockPos.Mutable();

         for (int var9 = var3 - var6; var9 <= var3 + var6; var9++) {
            for (int var10 = var5 - var6; var10 <= var5 + var6; var10++) {
               for (int var11 = Math.max(this.mc.world.getBottomY(), var4 - var7);
                  var11 <= var4 + var7 && var11 <= this.mc.world.getHeight();
                  var11++
               ) {
                  var8.set(var9, var11, var10);
                  BlockState var12 = this.mc.world.getBlockState(var8);
                  if (var12.isAir() || !HeBlockUtils.isRail(var12)) {
                     MobSpawn var13 = this.getMobSpawn(var8, var12, this.spawnThreshold.get());
                     if (var13 != MobSpawn.Always && var13 != MobSpawn.Potential) {
                        if (HeBlockUtils.isReplaceable(var12, var8)) {
                           BlockPos var16 = var8.down();
                           if (this.isValidSpawnBase(var16) && (HeBlockUtils.isAboveClear(var8) || this.includeSmallMobs.get())) {
                              int var15 = this.getLightLevel(var8);
                              this.markers.add(this.markerPool.get().set(var8, true, var15));
                           }
                        }
                     } else if (HeBlockUtils.isAboveClear(var8) || this.includeSmallMobs.get()) {
                        int var14 = this.getLightLevel(var8);
                        this.markers.add(this.markerPool.get().set(var8, false, var14));
                     }
                  }
               }
            }
         }
      }

      this.scanSpheres();
   }

   private void scanSpheres() {
      for (SphereConfig var2 : this.sphereConfigs) {
         if (var2.enabled.get() && var2.showSpawnableBlocks.get()) {
            Integer var3 = this.scanCooldownMap.getOrDefault(var2, 0);
            if (var3 > 0) {
               this.scanCooldownMap.put(var2, var3 - 1);
            } else {
               this.scanCooldownMap.put(var2, var2.scanInterval.get());
               BlockPos var4 = var2.center.get();
               int var5 = var2.radius.get();
               double var6 = var4.getX() + 0.5;
               double var8 = var4.getY() + 0.5;
               double var10 = var4.getZ() + 0.5;
               double var12 = (double)var5 * var5;
               List var14 = new ArrayList();
               BlockPos.Mutable var15 = new BlockPos.Mutable();
               int var16 = var4.getX() - var5;
               int var17 = var4.getX() + var5;
               int var18 = Math.max(this.mc.world.getBottomY(), var4.getY() - var5);
               int var19 = Math.min(this.mc.world.getHeight(), var4.getY() + var5);
               int var20 = var4.getZ() - var5;
               int var21 = var4.getZ() + var5;

               for (int var22 = var16; var22 <= var17; var22++) {
                  for (int var23 = var20; var23 <= var21; var23++) {
                     for (int var24 = var18; var24 <= var19; var24++) {
                        double var25 = var22 + 0.5 - var6;
                        double var27 = var24 + 0.5 - var8;
                        double var29 = var23 + 0.5 - var10;
                        if (!(var25 * var25 + var27 * var27 + var29 * var29 > var12)) {
                           var15.set(var22, var24, var23);
                           BlockState var31 = this.mc.world.getBlockState(var15);
                           if (this.isFullOpaqueCube(var31, var15)) {
                              var15.set(var22, var24 + 1, var23);
                              BlockState var32 = this.mc.world.getBlockState(var15);
                              if (HeBlockUtils.isReplaceable(var32, var15)
                                 && !HeBlockUtils.isRail(var32)
                                 && (HeBlockUtils.isAboveClear(var15) || var2.includeSmallMobs.get())) {
                                 var14.add(new BlockPos(var22, var24, var23));
                              }
                           }
                        }
                     }
                  }
               }

               this.spawnableBlocksMap.put(var2, var14);
            }
         }
      }
   }

   @EventHandler
   private void onRender(Render3DEvent render3DEvent) {
      Renderer3D var2 = this.seeThroughBlocks.get() ? render3DEvent.renderer : render3DEvent.depthRenderer;
      Direction var3 = this.getCameraFacing();

      for (Marker var5 : this.markers) {
         this.renderMarker(var2, var5, var3);
      }

      for (SphereConfig var8 : this.sphereConfigs) {
         if (var8.enabled.get()) {
            this.renderSphereWireframe(var2, var8);
            if (var8.showSpawnableBlocks.get()) {
               Renderer3D var6 = var8.seeThrough.get() ? render3DEvent.renderer : render3DEvent.depthRenderer;
               this.renderSpawnableBlocks(var6, var8);
            }
         }
      }
   }

   private void renderMarker(Renderer3D renderer3D, Marker marker, Direction facing) {
      Color var4 = marker.safe ? this.safeColor.get() : this.spawnColor.get();
      double var5 = marker.y + 0.01;
      if (this.showBox.get() && !marker.safe) {
         this.renderBox(renderer3D, marker, var4, var5);
      }

      if (this.showNumber.get()) {
         this.renderNumber(renderer3D, marker, var4, var5, facing);
      }
   }

   private void renderBox(Renderer3D renderer3D, Marker marker, Color color, double y) {
      double var6 = 0.05;
      renderer3D.line(marker.x + var6, y, marker.z + var6, marker.x + 1.0 - var6, y, marker.z + var6, color);
      renderer3D.line(marker.x + 1.0 - var6, y, marker.z + var6, marker.x + 1.0 - var6, y, marker.z + 1.0 - var6, color);
      renderer3D.line(marker.x + 1.0 - var6, y, marker.z + 1.0 - var6, marker.x + var6, y, marker.z + 1.0 - var6, color);
      renderer3D.line(marker.x + var6, y, marker.z + 1.0 - var6, marker.x + var6, y, marker.z + var6, color);
   }

   private void renderNumber(Renderer3D renderer3D, Marker marker, Color color, double y, Direction facing) {
      double var7 = marker.x + 0.5;
      double var9 = marker.z + 0.5;
      double var11 = this.numberScale.get();
      if (marker.lightLevel >= 0 && marker.lightLevel <= 9) {
         this.calculateCorners(var7, var9, var11, facing, this.cornersCache);
         this.renderDigit7Segment(renderer3D, color, this.cornersCache, y, marker.lightLevel);
      } else if (marker.lightLevel >= 10 && marker.lightLevel <= 15) {
         double var13 = 0.05;
         double var15 = var11 * 0.9;
         double var17 = var15 + var13;
         double var19;
         double var21;
         double var23;
         double var25;
         switch (facing) {
            case NORTH:
               var19 = var7 - var17 - 0.1;
               var21 = var9;
               var23 = var7 + var17 - 0.1;
               var25 = var9;
               break;
            case SOUTH:
               var19 = var7 - var17 + 0.1;
               var21 = var9;
               var23 = var7 + var17 + 0.1;
               var25 = var9;
               break;
            case WEST:
               var19 = var7;
               var21 = var9 - var17 + 0.1;
               var23 = var7;
               var25 = var9 + var17 + 0.1;
               break;
            case EAST:
               var19 = var7;
               var21 = var9 - var17 - 0.1;
               var23 = var7;
               var25 = var9 + var17 - 0.1;
               break;
            default:
               var19 = var7 - var17;
               var21 = var9;
               var23 = var7 + var17;
               var25 = var9;
         }

         if (facing != Direction.NORTH && facing != Direction.EAST) {
            this.calculateCorners(var23, var25, var15, facing, this.cornersCache);
            this.renderDigit7Segment(renderer3D, color, this.cornersCache, y, marker.lightLevel / 10);
            this.calculateCorners(var19, var21, var15, facing, this.cornersCache);
            this.renderDigit7Segment(renderer3D, color, this.cornersCache, y, marker.lightLevel % 10);
         } else {
            this.calculateCorners(var23, var25, var15, facing, this.cornersCache);
            this.renderDigit7Segment(renderer3D, color, this.cornersCache, y, marker.lightLevel % 10);
            this.calculateCorners(var19, var21, var15, facing, this.cornersCache);
            this.renderDigit7Segment(renderer3D, color, this.cornersCache, y, marker.lightLevel / 10);
         }
      }
   }

   private void calculateCorners(double centerX, double centerZ, double halfWidth, Direction facing, double[] corners) {
      double var9 = halfWidth * 2.0;
      switch (facing) {
         case NORTH:
            corners[0] = centerX - halfWidth;
            corners[1] = centerZ - var9;
            corners[2] = centerX + halfWidth;
            corners[3] = centerZ - var9;
            corners[4] = centerX + halfWidth;
            corners[5] = centerZ + var9;
            corners[6] = centerX - halfWidth;
            corners[7] = centerZ + var9;
            break;
         case SOUTH:
            corners[0] = centerX + halfWidth;
            corners[1] = centerZ + var9;
            corners[2] = centerX - halfWidth;
            corners[3] = centerZ + var9;
            corners[4] = centerX - halfWidth;
            corners[5] = centerZ - var9;
            corners[6] = centerX + halfWidth;
            corners[7] = centerZ - var9;
            break;
         case WEST:
            corners[0] = centerX - var9;
            corners[1] = centerZ + halfWidth;
            corners[2] = centerX - var9;
            corners[3] = centerZ - halfWidth;
            corners[4] = centerX + var9;
            corners[5] = centerZ - halfWidth;
            corners[6] = centerX + var9;
            corners[7] = centerZ + halfWidth;
            break;
         case EAST:
            corners[0] = centerX + var9;
            corners[1] = centerZ - halfWidth;
            corners[2] = centerX + var9;
            corners[3] = centerZ + halfWidth;
            corners[4] = centerX - var9;
            corners[5] = centerZ + halfWidth;
            corners[6] = centerX - var9;
            corners[7] = centerZ - halfWidth;
            break;
         default:
            corners[0] = centerX - halfWidth;
            corners[1] = centerZ - var9;
            corners[2] = centerX + halfWidth;
            corners[3] = centerZ - var9;
            corners[4] = centerX + halfWidth;
            corners[5] = centerZ + var9;
            corners[6] = centerX - halfWidth;
            corners[7] = centerZ + var9;
      }
   }

   private void renderDigit7Segment(Renderer3D renderer3D, Color color, double[] corners, double y, int digit) {
      double var7 = corners[0];
      double var9 = corners[1];
      double var11 = corners[2];
      double var13 = corners[3];
      double var15 = corners[6];
      double var17 = corners[7];
      double var19 = var11 - var7;
      double var21 = var13 - var9;
      double var23 = (var15 - var7) * 0.5;
      double var25 = (var17 - var9) * 0.5;
      boolean[] var27 = DIGIT_SEGMENTS[digit];
      double[][] var28 = SEGMENT_LINES[digit];

      for (int var29 = 0; var29 < 7; var29++) {
         if (var27[var29]) {
            double[] var30 = var28[var29];
            double var31 = var7 + var30[0] * var19 + var30[1] * var23;
            double var33 = var9 + var30[0] * var21 + var30[1] * var25;
            double var35 = var7 + var30[2] * var19 + var30[3] * var23;
            double var37 = var9 + var30[2] * var21 + var30[3] * var25;
            this.drawThickLine(renderer3D, color, var31, y, var33, var35, y, var37);
         }
      }
   }

   private void drawThickLine(Renderer3D renderer3D, Color color, double x1, double y, double z1, double x2, double y2, double z2) {
      double var15 = x2 - x1;
      double var17 = z2 - z1;
      double var19 = Math.sqrt(var15 * var15 + var17 * var17);
      if (!(var19 < 1.0E-4)) {
         double var21 = var15 / var19;
         double var23 = var17 / var19;
         double var25 = -var23 * 0.025;
         double var27 = var21 * 0.025;
         double var29 = x1 + var25;
         double var31 = z1 + var27;
         double var33 = x1 - var25;
         double var35 = z1 - var27;
         double var37 = x2 - var25;
         double var39 = z2 - var27;
         double var41 = x2 + var25;
         double var43 = z2 + var27;
         renderer3D.quad(var29, y, var31, var33, y, var35, var37, y2, var39, var41, y2, var43, color);
      }
   }

   private void renderSpawnableBlocks(Renderer3D renderer3D, SphereConfig config) {
      List<BlockPos> var3 = this.spawnableBlocksMap.get(config);
      if (var3 != null && !var3.isEmpty()) {
         Color var4 = config.spawnableBlockColor.get();
         Color var5 = new Color(var4.r, var4.g, var4.b, Math.min(255, var4.a + 100));
         Vec3d var6 = HePosUtils.getCameraPos();
         double var7 = var6.x;
         double var9 = var6.y;
         double var11 = var6.z;
         int var13 = Math.min(var3.size(), config.renderLimit.get());
         List<BlockPos> var14 = new ArrayList<BlockPos>(var3);
         var14.sort((var6x, var7x) -> {
            double var8 = var6x.getSquaredDistance(var7, var9, var11);
            double var10 = var7x.getSquaredDistance(var7, var9, var11);
            return Double.compare(var8, var10);
         });

         for (int var15 = 0; var15 < var13; var15++) {
            BlockPos var16 = (BlockPos)var14.get(var15);
            double var17 = var16.getX();
            double var19 = var16.getY();
            double var21 = var16.getZ();
            double var23 = var19 + 1.005;
            renderer3D.quad(var17, var23, var21, var17, var23, var21 + 1.0, var17 + 1.0, var23, var21 + 1.0, var17 + 1.0, var23, var21, var4);
            renderer3D.line(var17, var23, var21, var17 + 1.0, var23, var21, var5);
            renderer3D.line(var17 + 1.0, var23, var21, var17 + 1.0, var23, var21 + 1.0, var5);
            renderer3D.line(var17 + 1.0, var23, var21 + 1.0, var17, var23, var21 + 1.0, var5);
            renderer3D.line(var17, var23, var21 + 1.0, var17, var23, var21, var5);
         }
      }
   }

   private void renderSphereWireframe(Renderer3D renderer3D, SphereConfig config) {
      BlockPos var3 = config.center.get();
      double var4 = var3.getX() + 0.5;
      double var6 = var3.getY() + 0.5;
      double var8 = var3.getZ() + 0.5;
      double var10 = config.radius.get().intValue();
      int var12 = config.segments.get();
      Color var13 = config.wireframeColor.get();
      int var14 = Math.max(2, var12 / 2);

      for (int var15 = 1; var15 < var14; var15++) {
         double var16 = 3.141592653589793 * var15 / var14;
         double var18 = var6 + var10 * Math.cos(var16);
         double var20 = var10 * Math.sin(var16);

         for (int var22 = 0; var22 < var12; var22++) {
            double var23 = 6.283185307179586 * var22 / var12;
            double var25 = 6.283185307179586 * ((var22 + 1) % var12) / var12;
            double var27 = var4 + var20 * Math.cos(var23);
            double var29 = var8 + var20 * Math.sin(var23);
            double var31 = var4 + var20 * Math.cos(var25);
            double var33 = var8 + var20 * Math.sin(var25);
            renderer3D.line(var27, var18, var29, var31, var18, var33, var13);
         }
      }

      for (int var35 = 0; var35 < var12; var35++) {
         double var36 = 6.283185307179586 * var35 / var12;

         for (int var37 = 0; var37 < var14; var37++) {
            double var19 = 3.141592653589793 * var37 / var14;
            double var21 = 3.141592653589793 * (var37 + 1) / var14;
            double var38 = var4 + var10 * Math.sin(var19) * Math.cos(var36);
            double var39 = var6 + var10 * Math.cos(var19);
            double var40 = var8 + var10 * Math.sin(var19) * Math.sin(var36);
            double var41 = var4 + var10 * Math.sin(var21) * Math.cos(var36);
            double var42 = var6 + var10 * Math.cos(var21);
            double var43 = var8 + var10 * Math.sin(var21) * Math.sin(var36);
            renderer3D.line(var38, var39, var40, var41, var42, var43, var13);
         }
      }
   }

   private int getLightLevel(BlockPos pos) {
      return this.mc.world.getLightLevel(LightType.BLOCK, pos);
   }

   private MobSpawn getMobSpawn(BlockPos pos, BlockState state, int threshold) {
      boolean var4 = state.getBlock() instanceof SnowBlock && (Integer)state.get(SnowBlock.LAYERS) == 1;
      if (!HeBlockUtils.isReplaceable(state, pos) && !var4) {
         return MobSpawn.Never;
      } else if (!BlockUtils.isValidSpawnBlock(this.mc.world.getBlockState(pos.down()))) {
         return MobSpawn.Never;
      } else if (this.mc.world.getLightLevel(LightType.BLOCK, pos) > threshold) {
         return MobSpawn.Never;
      } else {
         return this.mc.world.getLightLevel(LightType.SKY, pos) > threshold ? MobSpawn.Potential : MobSpawn.Always;
      }
   }

   private boolean isValidSpawnBase(BlockPos pos) {
      BlockState var2 = this.mc.world.getBlockState(pos);
      return var2.isSolidBlock(this.mc.world, pos);
   }

   private boolean isFullOpaqueCube(BlockState state, BlockPos pos) {
      return state.isSolidBlock(this.mc.world, pos) && state.isOpaque() && state.isFullCube(this.mc.world, pos);
   }

   private Direction getCameraFacing() {
      Freecam var1 = Modules.get().get(Freecam.class);
      return var1 != null && var1.isActive() ? Direction.fromHorizontalDegrees(var1.yaw) : this.mc.player.getHorizontalFacing();
   }

   @Override
   public WWidget getWidget(GuiTheme guiTheme) {
      WVerticalList var2 = guiTheme.verticalList();
      this.fillSphereWidgets(guiTheme, var2);
      return var2;
   }

   private void fillSphereWidgets(GuiTheme guiTheme, WVerticalList wVerticalList) {
      WSection var3 = wVerticalList.add(guiTheme.section("球体渲染 (" + this.sphereConfigs.size() + ")")).expandX().widget();
      WTable var4 = var3.add(guiTheme.table()).expandX().widget();

      for (SphereConfig var6 : this.sphereConfigs) {
         WCheckbox var7 = var4.add(guiTheme.checkbox(var6.enabled.get())).widget();
         var7.action = () -> var6.enabled.set(var7.checked);
         String var8 = var6.name.get() + " 半径=" + var6.radius.get();
         var4.add(guiTheme.label(var8)).expandX().widget();
         WButton var9 = var4.add(guiTheme.button(GuiRenderer.EDIT)).widget();
         var9.action = () -> this.mc.setScreen(new SphereEditScreen(guiTheme, var6));
         WButton var10 = var4.add(guiTheme.button("定位到玩家")).widget();
         var10.action = () -> {
            Vec3d var1 = HePosUtils.getCameraPos();
            var6.center.set(BlockPos.ofFloored(var1));
         };
         WMinus var11 = var4.add(guiTheme.minus()).widget();
         var11.action = () -> {
            this.sphereConfigs.remove(var6);
            this.spawnableBlocksMap.remove(var6);
            this.scanCooldownMap.remove(var6);
            wVerticalList.clear();
            this.fillSphereWidgets(guiTheme, wVerticalList);
         };
         var4.row();
      }

      WTable var12 = wVerticalList.add(guiTheme.table()).expandX().widget();
      WButton var13 = var12.add(guiTheme.button("添加球体")).expandX().widget();
      var13.action = () -> {
         Vec3d var3x = HePosUtils.getCameraPos();
         BlockPos var4x = BlockPos.ofFloored(var3x);
         this.sphereConfigs.add(new SphereConfig("球体" + (this.sphereConfigs.size() + 1), var4x));
         wVerticalList.clear();
         this.fillSphereWidgets(guiTheme, wVerticalList);
      };
      var12.row();
   }

   @Override
   public NbtCompound toTag() {
      NbtCompound var1 = super.toTag();
      NbtList var2 = new NbtList();

      for (SphereConfig var4 : this.sphereConfigs) {
         var2.add(var4.settings.toTag());
      }

      var1.put("spheres", var2);
      return var1;
   }

   @Override
   public Module fromTag(NbtCompound tag) {
      super.fromTag(tag);
      this.sphereConfigs.clear();
      this.spawnableBlocksMap.clear();
      this.scanCooldownMap.clear();
      if (tag.contains("spheres")) {
         for (NbtElement var4 : tag.getListOrEmpty("spheres")) {
            if (var4.getType() == 10) {
               SphereConfig var5 = new SphereConfig("", BlockPos.ORIGIN);
               var5.settings.fromTag((NbtCompound)var4);
               this.sphereConfigs.add(var5);
            }
         }
      }

      return this;
   }

   private void onLightOverlayChanged(boolean enabled) {
      if (!enabled) {
         this.markerPool.freeAll(this.markers);
         this.markers.clear();
      }
   }

   @Override
   public void onDeactivate() {
      super.onDeactivate();
      this.onLightOverlayChanged(false);
      this.spawnableBlocksMap.clear();
      this.scanCooldownMap.clear();
   }

   static {
      for (int var0 = 0; var0 <= 9; var0++) {
         boolean[] var1 = DIGIT_SEGMENTS[var0];
         double[][] var2 = SEGMENT_LINES[var0];
         if (var1[0]) {
            var2[0][0] = 0.0;
            var2[0][1] = 0.0;
            var2[0][2] = 1.0;
            var2[0][3] = 0.0;
         }

         if (var1[1]) {
            var2[1][0] = 0.0;
            var2[1][1] = 0.0;
            var2[1][2] = 0.0;
            var2[1][3] = 1.0;
         }

         if (var1[2]) {
            var2[2][0] = 1.0;
            var2[2][1] = 0.0;
            var2[2][2] = 1.0;
            var2[2][3] = 1.0;
         }

         if (var1[3]) {
            var2[3][0] = 0.0;
            var2[3][1] = 1.0;
            var2[3][2] = 1.0;
            var2[3][3] = 1.0;
         }

         if (var1[4]) {
            var2[4][0] = 0.0;
            var2[4][1] = 1.0;
            var2[4][2] = 0.0;
            var2[4][3] = 2.0;
         }

         if (var1[5]) {
            var2[5][0] = 1.0;
            var2[5][1] = 1.0;
            var2[5][2] = 1.0;
            var2[5][3] = 2.0;
         }

         if (var1[6]) {
            var2[6][0] = 0.0;
            var2[6][1] = 2.0;
            var2[6][2] = 1.0;
            var2[6][3] = 2.0;
         }
      }
   }
}

package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameMode;
import com.xiaohe66.mc.meteor.lotus.modules.spiral.MosquitoCoilData;
import com.xiaohe66.mc.meteor.lotus.modules.spiral.MosquitoCoilStateManager;
import com.xiaohe66.mc.meteor.lotus.modules.spiral.Pitch40Controller;
import com.xiaohe66.mc.meteor.lotus.modules.spiral.SpiralNavigator;
import com.xiaohe66.mc.meteor.lotus.modules.step.Steps;
import com.xiaohe66.mc.meteor.lotus.util.LotusUtils;
import com.xiaohe66.mc.meteor.lotus.util.TaskUtils;
import java.util.concurrent.TimeUnit;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BlockPosSetting.Builder;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;

public class MosquitoCoilScan extends StepModule {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   public final Setting<BlockPos> center = this.sgGeneral
      .add(new Builder().name("中心坐标").description("螺旋线中心点，仅使用 X 和 Z 坐标，Y 坐标无效").defaultValue(new BlockPos(0, 0, 0)).build());
   public final Setting<Integer> spiralSpacing = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.IntSetting.Builder()
            .name("螺距")
            .description("每完整旋转一圈半径增加的量（区块）")
            .defaultValue(64)
            .min(10)
            .sliderMax(640)
            .build()
      );
   public final Setting<Integer> heightRange = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.IntSetting.Builder()
            .name("高度范围")
            .description("飞行高度范围（上限 - 范围 = 下限）")
            .defaultValue(40)
            .min(40)
            .sliderMax(80)
            .build()
      );
   public final Setting<Integer> minHeight = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.IntSetting.Builder()
            .name("高度下限")
            .description("允许下降的最低高度，低于此时会用烟花恢复高度")
            .defaultValue(320)
            .min(1)
            .sliderMax(1024)
            .build()
      );
   public final Setting<Boolean> clockwise = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.BoolSetting.Builder().name("顺时针").description("true=顺时针，false=逆时针").defaultValue(true).build());
   public final Setting<Boolean> autoReplaceElytra = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.BoolSetting.Builder().name("自动更换鞘翅").description("鞘翅耐久过低时自动从背包更换").defaultValue(true).build());
   public final Setting<Boolean> autoFly = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.BoolSetting.Builder().name("自动飞行").description("开启后才会执行 Pitch40 自动飞行控制").defaultValue(true).build());
   public final Setting<Integer> maxRenderLength = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.IntSetting.Builder()
            .name("最大渲染长度")
            .description("螺旋线最多渲染多少长度（块），0=无限制。超出后只保留当前位置附近")
            .defaultValue(2048)
            .min(512)
            .sliderMax(4096)
            .build()
      );
   private final SettingGroup sgControl = this.settings.createGroup("控制");
   public final Setting<Double> turnSensitivity = this.sgControl
      .add(
         new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
            .name("转向灵敏度")
            .description("每 tick 最大转向角度，值越大转弯越灵敏（°/tick）")
            .defaultValue(10.0)
            .min(0.0)
            .sliderMax(180.0)
            .build()
      );
   public final Setting<Double> lookaheadDistance = this.sgControl
      .add(
         new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
            .name("前瞻距离")
            .description("飞行路径跟踪的提前距离（块），值越大飞行越平滑")
            .defaultValue(6.0)
            .min(1.0)
            .sliderMax(32.0)
            .build()
      );
   private static final int UNUSED_CONSTANT = 2;
   private final SpiralNavigator navigator;
   private final Pitch40Controller pitchController;
   private MosquitoCoilData scanData;
   private boolean started;
   private long lastElytraReplaceTime;
   private long lastGlidePacketTime;
   private long lastSaveTime = 0L;

   public MosquitoCoilScan() {
      super("H螺旋扫图", "以阿基米德螺旋线方式自动使用Pitch40鞘翅飞行扫描地图。核心算法源于<Wandelion>的 MilkyAddon 中的 SpiralFlight。哞~");
      this.navigator = new SpiralNavigator(this);
      this.pitchController = new Pitch40Controller(this);
      this.addStep(Steps.NEXT, this::onMovement);
      this.addStep(Steps.FLY, this::onFly);
   }

   @Override
   public void onActivate() {
      if (this.isReady()) {
         LotusUtils.enableFreeLook();
         this.delayedStart();
      }
   }

   protected void delayedStart() {
      this.stopTask();
      GameMode var1 = this.mc.interactionManager.getCurrentGameMode();
      if (var1 != GameMode.SPECTATOR && var1 != GameMode.ADVENTURE) {
         this.delayTask = TaskUtils.run(() -> {
            this.delayTask = null;
            if (this.started) {
               this.warning("启动");
               this.step = Steps.NEXT;
            } else {
               this.warning("延迟启动");
               this.delayedStart();
            }
         }, 1000L, TimeUnit.MILLISECONDS);
      }
   }

   private void onMovement() {
      if (!this.autoFly.get()) {
         this.warning("已开启无动力模式");
         this.startFlying();
      } else {
         ItemStack var1 = this.mc.player.getEquippedStack(EquipmentSlot.CHEST);
         if (var1.getItem() == Items.ELYTRA) {
            if (this.mc.player.isOnGround()) {
               this.mc.options.jumpKey.setPressed(true);
            } else {
               this.mc.options.jumpKey.setPressed(false);
               if (!this.mc.player.isGliding()) {
                  if (!(this.mc.player.fallDistance <= 0.0)) {
                     long var4 = System.currentTimeMillis();
                     if (var4 - this.lastGlidePacketTime > 500L) {
                        this.lastGlidePacketTime = var4;
                        this.mc.getNetworkHandler().sendPacket(new ClientCommandC2SPacket(this.mc.player, ClientCommandC2SPacket.Mode.START_FALL_FLYING));
                     }
                  }
               } else {
                  this.mc.player.setPitch(-80.0F);
                  boolean var2 = this.mc.player.getVelocity().y < 1.0;
                  if (var2) {
                     if (this.mc.player.getY() < this.minHeight.get() + this.heightRange.get()) {
                        this.pitchController.launchFirework();
                     } else {
                        this.lastSaveTime = System.currentTimeMillis();
                        if (this.mc.player.isGliding()) {
                           this.startFlying();
                           this.warning("起飞完毕");
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void startFlying() {
      this.navigator.reset(this.center.get().getX(), this.center.get().getZ(), this.spiralSpacing.get() * 16, this.clockwise.get());
      if (this.scanData != null) {
         BlockPos var1 = this.center.get();
         if (this.scanData.centerX == var1.getX() && this.scanData.centerZ == var1.getZ()) {
            double var2 = this.navigator.getAngle(this.mc.player.getX(), this.mc.player.getZ());
            this.navigator.setCurrentAngle(var2);
            this.warning("恢复上次扫图进度（θ=%.2f，上次进度 θ=%.2f）", var2, this.scanData.angle);
         }
      }

      this.pitchController.start();
      this.step = Steps.FLY;
   }

   private void onFly() {
      if (this.autoFly.get()) {
         if (!this.mc.player.isGliding()) {
            this.step = Steps.NEXT;
            return;
         }

         this.pitchController.tick();
         this.setForwardKey(true);
         this.isElytraUsable();
      }

      this.navigator.update();
      this.autoSave();
   }

   private void loadSavedData() {
      String var1 = LotusUtils.getServerId();
      String var2 = LotusUtils.getWorldId();
      MosquitoCoilData var3 = MosquitoCoilStateManager.load(var1, var2);
      if (var3 != null) {
         this.center.set(new BlockPos(var3.centerX, 0, var3.centerZ));
      }

      this.scanData = var3;
   }

   public void start() {
      this.loadSavedData();
      this.started = true;
   }

   @Override
   public void stop() {
      this.started = false;
      if (this.isActive()) {
         this.saveData();
      }
   }

   private boolean isElytraUsable() {
      ItemStack var1 = this.mc.player.getEquippedStack(EquipmentSlot.CHEST);
      boolean var2 = var1.getItem() != Items.ELYTRA || var1.getMaxDamage() - var1.getDamage() <= 2;
      long var3 = System.currentTimeMillis();
      if (var2 && var3 - this.lastElytraReplaceTime > 1000L) {
         ItemStack var5 = this.findPlayerStack(var0 -> var0.getItem() == Items.ELYTRA && var0.getMaxDamage() - var0.getDamage() > 2);
         if (var5.isEmpty()) {
            this.warning("背包中的鞘翅耐久用光了！");
         } else if (this.autoReplaceElytra.get()) {
            InvUtils.move().from(this.getCurPlayerSlot()).toArmor(2);
            this.lastElytraReplaceTime = var3;
            return false;
         }
      }

      return true;
   }

   @EventHandler
   private void onRender3D(Render3DEvent event) {
      if (this.isReady()) {
         double var2 = this.spiralSpacing.get() * 16 / 6.283185307179586;
         boolean var4 = this.clockwise.get();
         double var5 = this.navigator.getCenterX();
         double var7 = this.navigator.getCenterZ();
         double var9 = this.pitchController.getHeightLimit() - this.heightRange.get().intValue() / 2.0;
         double var11 = this.navigator.getCurrentAngle();
         double var13 = 0.05;
         double var19 = var4 ? var13 : -var13;
         double var17;
         double var35;
         if (this.maxRenderLength.get() > 0) {
            double var21 = this.maxRenderLength.get().intValue();
            double var23 = var21 * 0.25;
            double var25 = var21 * 0.75;
            int var27 = var4 ? -1 : 1;
            var35 = this.getAngleAtDistance(var11, var27, var23, var2, var5, var7, var4);
            var35 = var4 ? Math.max(0.0, var35) : Math.min(0.0, var35);
            int var28 = var4 ? 1 : -1;
            var17 = this.getAngleAtDistance(var11, var28, var25, var2, var5, var7, var4);
         } else {
            var17 = var11 + (var4 ? 12.566370614359172 : -12.566370614359172);
            var35 = 0.0;
         }

         double[] var36 = SpiralNavigator.spiralPoint(var35, var2, var5, var7, var4);
         double var22 = var36[0];
         double var24 = var36[1];

         for (double var26 = var35 + var19; var4 ? var26 <= var17 : var26 >= var17; var26 += var19) {
            double[] var37 = SpiralNavigator.spiralPoint(var26, var2, var5, var7, var4);
            double var29 = var37[0];
            double var31 = var37[1];
            boolean var33 = var4 ? var26 <= var11 : var26 >= var11;
            Color var34 = var33 ? new Color(0, 255, 0, 180) : new Color(255, 255, 255, 180);
            event.renderer.line(var22, var9, var24, var29, var9, var31, var34);
            var22 = var29;
            var24 = var31;
         }
      }
   }

   @Override
   public void onDeactivate() {
      super.onDeactivate();
      this.setForwardKey(false);
      LotusUtils.disableFreeLook();
      this.saveData();
   }

   private void setForwardKey(boolean pressed) {
      if (this.mc.options != null && this.mc.options.forwardKey != null) {
         this.mc.options.forwardKey.setPressed(pressed);
      }
   }

   private double getAngleAtDistance(
      double startAngle, int direction, double maxDistance, double circumference, double centerX, double centerZ, boolean clockwise
   ) {
      if (maxDistance <= 0.0) {
         return startAngle;
      }

      double var13 = 0.05;
      double var15 = startAngle;
      double var17 = 0.0;
      double[] var19 = SpiralNavigator.spiralPoint(var15, circumference, centerX, centerZ, clockwise);

      while (var17 < maxDistance) {
         var15 += direction * var13;
         if (clockwise && var15 < 0.0) {
            return 0.0;
         }

         if (!clockwise && var15 > 0.0) {
            return 0.0;
         }

         double[] var20 = SpiralNavigator.spiralPoint(var15, circumference, centerX, centerZ, clockwise);
         double var21 = var20[0] - var19[0];
         double var23 = var20[1] - var19[1];
         var17 += Math.sqrt(var21 * var21 + var23 * var23);
         var19 = var20;
      }

      return var15;
   }

   private void autoSave() {
      long var1 = System.currentTimeMillis();
      if (var1 - this.lastSaveTime >= 300000L) {
         this.saveData();
         this.lastSaveTime = var1;
      }
   }

   private void saveData() {
      String var1 = LotusUtils.getServerId();
      String var2 = LotusUtils.getWorldId();
      if (this.scanData == null) {
         this.scanData = new MosquitoCoilData();
      }

      this.scanData.centerX = this.center.get().getX();
      this.scanData.centerZ = this.center.get().getZ();
      this.scanData.angle = this.navigator.getCurrentAngle();
      this.scanData.savedAt = System.currentTimeMillis();
      this.scanData.dimensionId = var2;
      MosquitoCoilStateManager.save(var1, var2, this.scanData);
   }
}

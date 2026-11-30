package com.xiaohe66.mc.meteor.lotus;

import java.util.concurrent.TimeUnit;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BlockPosSetting.Builder;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket;
import net.minecraft.network.packet.c2s.play.ClientCommandC2SPacket.Mode;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameMode;

public class MosquitoCoilScan extends StepModule {
   private final SettingGroup defaultSettingGroup2 = this.settings.getDefaultGroup();
   public final Setting<BlockPos> centerPos = this.defaultSettingGroup2
      .add(((Builder)((Builder)((Builder)new Builder().name("中心坐标")).description("螺旋线中心点，仅使用 X 和 Z 坐标，Y 坐标无效")).defaultValue(new BlockPos(0, 0, 0))).build());
   public final Setting<Integer> spiralSpacing = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("螺距"))
                  .description("每完整旋转一圈半径增加的量（区块）"))
               .defaultValue(64))
            .min(10)
            .sliderMax(640)
            .build()
      );
   public final Setting<Integer> heightRange = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("高度范围"))
                  .description("飞行高度范围（上限 - 范围 = 下限）"))
               .defaultValue(40))
            .min(40)
            .sliderMax(80)
            .build()
      );
   public final Setting<Integer> minHeight = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("高度下限"))
                  .description("允许下降的最低高度，低于此时会用烟花恢复高度"))
               .defaultValue(320))
            .min(1)
            .sliderMax(1024)
            .build()
      );
   public final Setting<Boolean> clockwise = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("顺时针"))
                  .description("true=顺时针，false=逆时针"))
               .defaultValue(true))
            .build()
      );
   public final Setting<Boolean> autoReplaceElytra = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("自动更换鞘翅"))
                  .description("鞘翅耐久过低时自动从背包更换"))
               .defaultValue(true))
            .build()
      );
   public final Setting<Boolean> autoFly = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("自动飞行"))
                  .description("开启后才会执行 Pitch40 自动飞行控制"))
               .defaultValue(true))
            .build()
      );
   public final Setting<Integer> maxRenderLength = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("最大渲染长度"))
                  .description("螺旋线最多渲染多少长度（块），0=无限制。超出后只保留当前位置附近"))
               .defaultValue(2048))
            .min(512)
            .sliderMax(4096)
            .build()
      );
   private final SettingGroup controlSettings = this.settings.createGroup("控制");
   public final Setting<Double> turnSensitivity = this.controlSettings
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                  .name("转向灵敏度"))
               .description("每 tick 最大转向角度，值越大转弯越灵敏（°/tick）"))
            .defaultValue(10.0)
            .min(0.0)
            .sliderMax(180.0)
            .build()
      );
   public final Setting<Double> lookAheadDistance = this.controlSettings
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                  .name("前瞻距离"))
               .description("飞行路径跟踪的提前距离（块），值越大飞行越平滑"))
            .defaultValue(6.0)
            .min(1.0)
            .sliderMax(32.0)
            .build()
      );
   private static final int x = 2;
   private final SpiralNavigator spiralNavigator;
   private final Pitch40Controller pitch40Controller;
   private MosquitoCoilData mosquitoCoilData;
   private boolean B;
   private long lastElytraSwapMillis;
   private long D;
   private long lastSaveMillis = 0L;

   public MosquitoCoilScan() {
      super("H螺旋扫图", "以阿基米德螺旋线方式自动使用Pitch40鞘翅飞行扫描地图。核心算法源于<Wandelion>的 MilkyAddon 中的 SpiralFlight。哞~");
      this.spiralNavigator = new SpiralNavigator(this);
      this.pitch40Controller = new Pitch40Controller(this);
      this.a(Steps.NEXT, this::C);
      this.a(Steps.FLY, this::E);
   }

   public void onActivate() {
      if (this.h()) {
         LotusUtils.f();
         this.a_();
      }
   }

   @Override
   protected void a_() {
      this.A();
      GameMode gameMode = this.mc.interactionManager.getCurrentGameMode();
      if (gameMode != GameMode.SPECTATOR && gameMode != GameMode.ADVENTURE) {
         this.restartTask = TaskUtils.a(() -> {
            this.restartTask = null;
            if (this.B) {
               this.warning("启动", new Object[0]);
               this.currentStep = Steps.NEXT;
            } else {
               this.warning("延迟启动", new Object[0]);
               this.a_();
            }
         }, 1000L, TimeUnit.MILLISECONDS);
      }
   }

   private void C() {
      if (!(Boolean)this.autoFly.get()) {
         this.warning("已开启无动力模式", new Object[0]);
         this.D();
      } else {
         ItemStack stack = this.mc.player.getEquippedStack(EquipmentSlot.CHEST);
         if (stack.getItem() == Items.ELYTRA) {
            if (this.mc.player.isOnGround()) {
               this.mc.options.jumpKey.setPressed(true);
            } else {
               this.mc.options.jumpKey.setPressed(false);
               if (!this.mc.player.isGliding()) {
                  if (!(this.mc.player.fallDistance <= 0.0)) {
                     long timestampMillis = System.currentTimeMillis();
                     if (timestampMillis - this.D > 500L) {
                        this.D = timestampMillis;
                        this.mc.getNetworkHandler().sendPacket(new ClientCommandC2SPacket(this.mc.player, Mode.START_FALL_FLYING));
                     }
                  }
               } else {
                  this.mc.player.setPitch(-80.0F);
                  boolean condition = this.mc.player.getVelocity().y < 1.0;
                  if (condition) {
                     if (this.mc.player.getY() < (Integer)this.minHeight.get() + (Integer)this.heightRange.get()) {
                        this.pitch40Controller.c();
                     } else {
                        this.lastSaveMillis = System.currentTimeMillis();
                        if (this.mc.player.isGliding()) {
                           this.D();
                           this.warning("起飞完毕", new Object[0]);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void D() {
      this.spiralNavigator.a(((BlockPos)this.centerPos.get()).getX(), ((BlockPos)this.centerPos.get()).getZ(), (Integer)this.spiralSpacing.get() * 16, (Boolean)this.clockwise.get());
      if (this.mosquitoCoilData != null) {
         BlockPos blockPos = (BlockPos)this.centerPos.get();
         if (this.mosquitoCoilData.centerX == blockPos.getX() && this.mosquitoCoilData.centerZ == blockPos.getZ()) {
            double decimalValue = this.spiralNavigator.a(this.mc.player.getX(), this.mc.player.getZ());
            this.spiralNavigator.a(decimalValue);
            this.warning("恢复上次扫图进度（θ=%.2f，上次进度 θ=%.2f）", new Object[]{decimalValue, this.mosquitoCoilData.progressAngle});
         }
      }

      this.pitch40Controller.a();
      this.currentStep = Steps.FLY;
   }

   private void E() {
      if ((Boolean)this.autoFly.get()) {
         if (!this.mc.player.isGliding()) {
            this.currentStep = Steps.NEXT;
            return;
         }

         this.pitch40Controller.b();
         this.a(true);
         this.G();
      }

      this.spiralNavigator.a();
      this.H();
   }

   private void F() {
      String text = LotusUtils.b();
      String text2 = LotusUtils.a();
      MosquitoCoilData mosquitoCoilData2 = MosquitoCoilStateManager.a(text, text2);
      if (mosquitoCoilData2 != null) {
         this.centerPos.set(new BlockPos(mosquitoCoilData2.centerX, 0, mosquitoCoilData2.centerZ));
      }

      this.mosquitoCoilData = mosquitoCoilData2;
   }

   public void w() {
      this.F();
      this.B = true;
   }

   public void x() {
      this.B = false;
      if (this.isActive()) {
         this.I();
      }
   }

   private boolean G() {
      ItemStack stack = this.mc.player.getEquippedStack(EquipmentSlot.CHEST);
      boolean condition = stack.getItem() != Items.ELYTRA || stack.getMaxDamage() - stack.getDamage() <= 2;
      long timestampMillis = System.currentTimeMillis();
      if (condition && timestampMillis - this.lastElytraSwapMillis > 1000L) {
         ItemStack stack2 = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value -> value.getItem() == Items.ELYTRA && value.getMaxDamage() - value.getDamage() > 2);
         if (stack2.isEmpty()) {
            this.warning("背包中的鞘翅耐久用光了！", new Object[0]);
         } else if ((Boolean)this.autoReplaceElytra.get()) {
            InvUtils.move().from(this.t()).toArmor(2);
            this.lastElytraSwapMillis = timestampMillis;
            return false;
         }
      }

      return true;
   }

   @EventHandler
   private void onRender3D(Render3DEvent event) {
      if (this.h()) {
         double decimalValue = (Integer)this.spiralSpacing.get() * 16 / (Math.PI * 2);
         boolean condition = (Boolean)this.clockwise.get();
         double decimalValue2 = this.spiralNavigator.c();
         double decimalValue3 = this.spiralNavigator.d();
         double decimalValue4 = this.pitch40Controller.e() - ((Integer)this.heightRange.get()).intValue() / 2.0;
         double decimalValue5 = this.spiralNavigator.b();
         double decimalValue6 = 0.05;
         double decimalValue7 = condition ? decimalValue6 : -decimalValue6;
         double decimalValue8;
         double decimalValue9;
         if ((Integer)this.maxRenderLength.get() > 0) {
            double decimalValue10 = ((Integer)this.maxRenderLength.get()).intValue();
            double decimalValue11 = decimalValue10 * 0.25;
            double decimalValue12 = decimalValue10 * 0.75;
            int number = condition ? -1 : 1;
            decimalValue9 = this.a(decimalValue5, number, decimalValue11, decimalValue, decimalValue2, decimalValue3, condition);
            decimalValue9 = condition ? Math.max(0.0, decimalValue9) : Math.min(0.0, decimalValue9);
            int number2 = condition ? 1 : -1;
            decimalValue8 = this.a(decimalValue5, number2, decimalValue12, decimalValue, decimalValue2, decimalValue3, condition);
         } else {
            decimalValue8 = decimalValue5 + (condition ? Math.PI * 4 : -Math.PI * 4);
            decimalValue9 = 0.0;
         }

         double[] decimalValueArray = SpiralNavigator.a(decimalValue9, decimalValue, decimalValue2, decimalValue3, condition);
         double decimalValue13 = decimalValueArray[0];
         double decimalValue14 = decimalValueArray[1];

         for (double index = decimalValue9 + decimalValue7; condition ? index <= decimalValue8 : index >= decimalValue8; index += decimalValue7) {
            double[] decimalValueArray2 = SpiralNavigator.a(index, decimalValue, decimalValue2, decimalValue3, condition);
            double decimalValue15 = decimalValueArray2[0];
            double decimalValue16 = decimalValueArray2[1];
            boolean condition2 = condition ? index <= decimalValue5 : index >= decimalValue5;
            Color color = condition2 ? new Color(0, 255, 0, 180) : new Color(255, 255, 255, 180);
            event.renderer.line(decimalValue13, decimalValue4, decimalValue14, decimalValue15, decimalValue4, decimalValue16, color);
            decimalValue13 = decimalValue15;
            decimalValue14 = decimalValue16;
         }
      }
   }

   @Override
   public void onDeactivate() {
      super.onDeactivate();
      this.a(false);
      LotusUtils.g();
      this.I();
   }

   private void a(boolean condition) {
      if (this.mc.options != null && this.mc.options.forwardKey != null) {
         this.mc.options.forwardKey.setPressed(condition);
      }
   }

   private double a(double decimalValue, int number, double decimalValue2, double decimalValue3, double decimalValue4, double decimalValue5, boolean condition) {
      if (decimalValue2 <= 0.0) {
         return decimalValue;
      } else {
         double decimalValue6 = 0.05;
         double total = decimalValue;
         double total2 = 0.0;
         double[] decimalValueArray = SpiralNavigator.a(decimalValue, decimalValue3, decimalValue4, decimalValue5, condition);

         while (total2 < decimalValue2) {
            total += number * decimalValue6;
            if (condition && total < 0.0) {
               return 0.0;
            }

            if (!condition && total > 0.0) {
               return 0.0;
            }

            double[] decimalValueArray2 = SpiralNavigator.a(total, decimalValue3, decimalValue4, decimalValue5, condition);
            double decimalValue7 = decimalValueArray2[0] - decimalValueArray[0];
            double decimalValue8 = decimalValueArray2[1] - decimalValueArray[1];
            total2 += Math.sqrt(decimalValue7 * decimalValue7 + decimalValue8 * decimalValue8);
            decimalValueArray = decimalValueArray2;
         }

         return total;
      }
   }

   private void H() {
      long timestampMillis = System.currentTimeMillis();
      if (timestampMillis - this.lastSaveMillis >= 300000L) {
         this.I();
         this.lastSaveMillis = timestampMillis;
      }
   }

   private void I() {
      String text = LotusUtils.b();
      String text2 = LotusUtils.a();
      if (this.mosquitoCoilData == null) {
         this.mosquitoCoilData = new MosquitoCoilData();
      }

      this.mosquitoCoilData.centerX = ((BlockPos)this.centerPos.get()).getX();
      this.mosquitoCoilData.centerZ = ((BlockPos)this.centerPos.get()).getZ();
      this.mosquitoCoilData.progressAngle = this.spiralNavigator.b();
      this.mosquitoCoilData.savedAtMillis = System.currentTimeMillis();
      this.mosquitoCoilData.dimensionKey = text2;
      MosquitoCoilStateManager.a(text, text2, this.mosquitoCoilData);
   }
}

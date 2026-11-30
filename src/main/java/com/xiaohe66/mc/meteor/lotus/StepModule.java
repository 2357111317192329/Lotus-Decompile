package com.xiaohe66.mc.meteor.lotus;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameMode;

public class StepModule extends BaseModule {
   protected Step currentStep = Steps.NONE;
   protected Step afterWalkStep;
   protected Step afterCloseStep = Steps.NONE;
   protected int afterCloseDelayTicks;
   protected BooleanSupplier closeScreenCondition = () -> true;
   protected Map<Step, Runnable> stepHandlers = new HashMap<>();
   protected final Setting<Keybind> quickStopKey;
   protected ScheduledFuture<?> restartTask;
   protected final Setting<Integer> restartDelaySeconds = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("重启延时")).description("重启延时（秒）")).min(1).sliderMax(200).defaultValue(2)).build());

   public StepModule(String moduleName, String moduleDescription) {
      super(moduleName, moduleDescription);
      this.w();
      this.quickStopKey = this.x();
   }

   public StepModule(String moduleName, String moduleDescription, int number) {
      super(moduleName, moduleDescription, number);
      this.w();
      this.quickStopKey = this.x();
   }

   public StepModule(String moduleName, String moduleDescription, int number, int number2) {
      super(moduleName, moduleDescription, number, number2);
      this.w();
      this.quickStopKey = this.x();
   }

   private void w() {
      this.a(Steps.NONE, this::z);
      this.a(Steps.CLOSE_SCREEN, this::y);
   }

   private Setting<Keybind> x() {
      return !this.a()
         ? null
         : this.defaultSettingGroup
            .add(
               ((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)new meteordevelopment.meteorclient.settings.KeybindSetting.Builder()
                              .name("快速停止键"))
                           .description("按下后关闭当前模块"))
                        .defaultValue(Keybind.fromKey(256)))
                     .visible(this::a))
                  .action(this::C)
                  .build()
            );
   }

   protected boolean a() {
      return false;
   }

   protected boolean b() {
      return true;
   }

   private void C() {
      if (this.isActive() && this.b()) {
         this.toggle();
         this.warning("已快速关闭", new Object[0]);
      }
   }

   @EventHandler
   protected void onTick(Pre event) {
      if (this.h() && this.isActive()) {
         if (this.d()) {
            Runnable action = this.stepHandlers.get(this.currentStep);
            if (action != null) {
               try {
                  action.run();
               } catch (Throwable error) {
                  error.printStackTrace();
                  this.error("发生未知异常 : " + error.getMessage(), new Object[0]);
                  this.toggle();
               }
            } else {
               this.warning("未处理状态 : " + this.currentStep.a(), new Object[0]);
               this.toggle();
            }
         }
      }
   }

   protected void a(Step afterCloseStep) {
      this.afterCloseStep = afterCloseStep;
      this.currentStep = Steps.CLOSE_SCREEN;
   }

   protected void y() {
      if (!this.closeScreenCondition.getAsBoolean()) {
         this.l();
      } else {
         HeInvUtils.a();
         if (this.afterCloseStep != null) {
            this.currentStep = this.afterCloseStep;
         }

         if (this.afterCloseDelayTicks > 0) {
            this.c(this.afterCloseDelayTicks);
            this.afterCloseDelayTicks = 0;
         } else {
            this.l();
         }
      }
   }

   protected void e(int afterCloseDelayTicks) {
      this.afterCloseDelayTicks = afterCloseDelayTicks;
   }

   protected void b(Step step) {
      this.a(step, () -> true);
   }

   protected void a(Step step, BooleanSupplier closeScreenCondition) {
      this.closeScreenCondition = closeScreenCondition;
      this.a(step);
      this.l();
   }

   protected void c(Step currentStep) {
      this.currentStep = currentStep;
      this.l();
   }

   protected void z() {
   }

   protected void a(String text) {
      this.warning(text, new Object[0]);
      this.currentStep = Steps.NONE;
      this.afterCloseStep = Steps.NONE;
   }

   protected void a(Step step, Runnable action) {
      this.stepHandlers.put(step, action);
   }

   protected void A() {
      if (this.restartTask != null) {
         this.restartTask.cancel(false);
         this.restartTask = null;
      }
   }

   protected void a_() {
      this.d(Steps.NEXT);
   }

   protected void d(Step currentStep) {
      this.A();
      GameMode gameMode = this.mc.interactionManager.getCurrentGameMode();
      if (gameMode != GameMode.SPECTATOR && gameMode != GameMode.ADVENTURE) {
         this.restartTask = TaskUtils.a(() -> {
            this.info("启动", new Object[0]);
            this.currentStep = currentStep;
            this.restartTask = null;
         }, ((Integer)this.restartDelaySeconds.get()).intValue(), TimeUnit.SECONDS);
      }
   }

   protected void B() {
      this.currentStep = Steps.NONE;
      this.A();
   }

   public void onDeactivate() {
      this.B();
   }

   protected boolean a(StoragePos storagePos6) {
      return this.mc.player.getEntityPos().distanceTo(storagePos6.f().toCenterPos()) > 1.0;
   }

   protected boolean a(BlockPos blockPos5, double decimalValue) {
      return this.mc.player.getEntityPos().distanceTo(blockPos5.toCenterPos()) > decimalValue;
   }

   protected boolean b(BlockPos blockPos5, double decimalValue) {
      return this.mc.player.getEyePos().distanceTo(blockPos5.toCenterPos()) > decimalValue;
   }
}

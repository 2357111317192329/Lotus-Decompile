package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameMode;
import com.xiaohe66.mc.meteor.lotus.bo.StoragePos;
import com.xiaohe66.mc.meteor.lotus.modules.step.Step;
import com.xiaohe66.mc.meteor.lotus.modules.step.Steps;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.TaskUtils;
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

public class StepModule extends BaseModule {
   protected Step step = Steps.NONE;
   protected Step walkingNext;
   protected Step closeScreenAfter = Steps.NONE;
   protected int closeScreenAfterDelay;
   protected BooleanSupplier closeCheck = () -> true;
   protected Map<Step, Runnable> stepDispatch = new HashMap<>();
   protected final Setting<Keybind> quickStopKeybind;
   protected ScheduledFuture<?> delayTask;
   protected final Setting<Integer> restartDelay = this.sgGeneral
      .add(new Builder().name("重启延时").description("重启延时（秒）").min(1).sliderMax(200).defaultValue(2).build());

   public StepModule(String name, String description) {
      super(name, description);
      this.init();
      this.quickStopKeybind = this.createKeybindSetting();
   }

   public StepModule(String name, String description, int defaultDelay) {
      super(name, description, defaultDelay);
      this.init();
      this.quickStopKeybind = this.createKeybindSetting();
   }

   public StepModule(String name, String description, int defaultDelay, int max) {
      super(name, description, defaultDelay, max);
      this.init();
      this.quickStopKeybind = this.createKeybindSetting();
   }

   private void init() {
      this.addStep(Steps.NONE, this::none);
      this.addStep(Steps.CLOSE_SCREEN, this::closeScreen);
   }

   private Setting<Keybind> createKeybindSetting() {
      return !this.useQuickStopKeybind()
         ? null
         : this.sgGeneral
            .add(
               new meteordevelopment.meteorclient.settings.KeybindSetting.Builder()
                  .name("快速停止键")
                  .description("按下后关闭当前模块")
                  .defaultValue(Keybind.fromKey(256))
                  .visible(this::useQuickStopKeybind)
                  .action(this::onQuickStopKeybind)
                  .build()
            );
   }

   protected boolean useQuickStopKeybind() {
      return false;
   }

   protected boolean allowQuickStop() {
      return true;
   }

   private void onQuickStopKeybind() {
      if (this.isActive() && this.allowQuickStop()) {
         this.toggle();
         this.warning("已快速关闭");
      }
   }

   @EventHandler
   protected void onTick(Pre var1) {
      if (this.isReady() && this.isActive()) {
         if (this.checkAndDecrement()) {
            Runnable var2 = this.stepDispatch.get(this.step);
            if (var2 != null) {
               try {
                  var2.run();
               } catch (Throwable var4) {
                  var4.printStackTrace();
                  this.error("发生未知异常 : " + var4.getMessage());
                  this.toggle();
               }
            } else {
               this.warning("未处理状态 : " + this.step.getName());
               this.toggle();
            }
         }
      }
   }

   protected void closeNext(Step nextStep) {
      this.closeScreenAfter = nextStep;
      this.step = Steps.CLOSE_SCREEN;
   }

   protected void closeScreen() {
      if (!this.closeCheck.getAsBoolean()) {
         this.setDelay();
      } else {
         HeInvUtils.closeCurScreen();
         if (this.closeScreenAfter != null) {
            this.step = this.closeScreenAfter;
         }

         if (this.closeScreenAfterDelay > 0) {
            this.setDelay(this.closeScreenAfterDelay);
            this.closeScreenAfterDelay = 0;
         } else {
            this.setDelay();
         }
      }
   }

   protected void setCloseScreenAfterDelay(int closeScreenAfterDelay) {
      this.closeScreenAfterDelay = closeScreenAfterDelay;
   }

   protected void delayCloseNext(Step var1) {
      this.delayCloseNext(var1, () -> true);
   }

   protected void delayCloseNext(Step nextStep, BooleanSupplier closeCheck) {
      this.closeCheck = closeCheck;
      this.closeNext(nextStep);
      this.setDelay();
   }

   protected void delayNext(Step nextStep) {
      this.step = nextStep;
      this.setDelay();
   }

   protected void none() {
   }

   protected void breakStep(String msg) {
      this.warning(msg);
      this.step = Steps.NONE;
      this.closeScreenAfter = Steps.NONE;
   }

   protected void addStep(Step step, Runnable runnable) {
      this.stepDispatch.put(step, runnable);
   }

   protected void stopTask() {
      if (this.delayTask != null) {
         this.delayTask.cancel(false);
         this.delayTask = null;
      }
   }

   protected void delayStart() {
      this.delayStart(Steps.NEXT);
   }

   protected void delayStart(Step nextStep) {
      this.stopTask();
      GameMode var2 = this.mc.interactionManager.getCurrentGameMode();
      if (var2 != GameMode.SPECTATOR && var2 != GameMode.ADVENTURE) {
         this.delayTask = TaskUtils.run(() -> {
            this.info("启动");
            this.step = nextStep;
            this.delayTask = null;
         }, this.restartDelay.get().intValue(), TimeUnit.SECONDS);
      }
   }

   protected void stop() {
      this.step = Steps.NONE;
      this.stopTask();
   }

   @Override
   public void onDeactivate() {
      this.stop();
   }

   protected boolean notInOperationRange(StoragePos pos) {
      return this.mc.player.getEntityPos().distanceTo(pos.getBtnPos().toCenterPos()) > 1.0;
   }

   protected boolean isTooFar(BlockPos blockPos, double range) {
      return this.mc.player.getEntityPos().distanceTo(blockPos.toCenterPos()) > range;
   }

   protected boolean isEyeTooFar(BlockPos blockPos, double range) {
      return this.mc.player.getEyePos().distanceTo(blockPos.toCenterPos()) > range;
   }
}

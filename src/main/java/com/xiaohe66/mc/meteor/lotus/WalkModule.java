package com.xiaohe66.mc.meteor.lotus;

import baritone.api.BaritoneAPI;
import baritone.api.IBaritone;
import baritone.api.Settings;
import baritone.api.event.events.PathEvent;
import baritone.api.event.listener.AbstractGameEventListener;
import baritone.api.pathing.goals.GoalNear;
import baritone.api.process.ICustomGoalProcess;
import net.minecraft.util.math.BlockPos;

public class WalkModule extends StepModule implements AbstractGameEventListener {
   protected static final IBaritone baritone = BaritoneAPI.getProvider().getPrimaryBaritone();
   protected static final ICustomGoalProcess customGoalProcess = baritone.getCustomGoalProcess();
   protected static final Settings baritoneSettings = BaritoneAPI.getSettings();

   public WalkModule(String moduleName, String moduleDescription) {
      super(moduleName, moduleDescription);
      this.w();
   }

   public WalkModule(String moduleName, String moduleDescription, int number) {
      super(moduleName, moduleDescription, number);
      this.w();
   }

   public WalkModule(String moduleName, String moduleDescription, int number, int number2) {
      super(moduleName, moduleDescription, number, number2);
      this.w();
   }

   private void w() {
      baritone.getGameEventHandler().registerEventListener(this);
      this.a(Steps.WALKING, this::z);
   }

   public void onActivate() {
      super.onActivate();
      baritoneSettings.allowBreak.value = false;
      baritoneSettings.allowPlace.value = false;
   }

   public void onPathEvent(PathEvent event) {
      if (event == PathEvent.CANCELED && this.afterWalkStep != null) {
         this.currentStep = this.afterWalkStep;
         this.afterWalkStep = null;
      }
   }

   protected void a(BlockPos blockPos5, int number, Step step, String text) {
      double decimalValue = this.mc.player.getEntityPos().distanceTo(blockPos5.toCenterPos());
      if (decimalValue > 1000.0) {
         this.warning("移动距离超过1000格, 功能关闭", new Object[0]);
         this.toggle();
      } else {
         if (decimalValue > number) {
            if (text != null) {
               this.info(text, new Object[0]);
            }

            this.afterWalkStep = step;
            this.a(blockPos5, number);
         } else {
            this.currentStep = step;
         }
      }
   }

   protected void a(BlockPos blockPos5, int number) {
      customGoalProcess.setGoalAndPath(new GoalNear(blockPos5, number));
      this.currentStep = Steps.WALKING;
   }

   protected void a(BlockPos blockPos5, int number, Step step) {
      this.afterWalkStep = step;
      this.a(blockPos5, number);
   }

   protected void a(StoragePos storagePos6, String text, Step step) {
      this.info(text, new Object[0]);
      this.a(storagePos6.f(), 0);
      this.afterWalkStep = step;
   }

   @Override
   public void onDeactivate() {
      super.onDeactivate();
      baritone.getCommandManager().execute("cancel");
      baritoneSettings.allowBreak.value = true;
      baritoneSettings.allowPlace.value = true;
   }
}

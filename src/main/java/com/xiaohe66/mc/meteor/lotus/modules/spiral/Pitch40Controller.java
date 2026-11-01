package com.xiaohe66.mc.meteor.lotus.modules.spiral;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import com.xiaohe66.mc.meteor.lotus.modules.MosquitoCoilScan;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import meteordevelopment.meteorclient.utils.player.ChatUtils;

public class Pitch40Controller {
   private static final float INIT_PITCH = 37.72F;
   private static final float MIN_PITCH = -54.77F;
   private static final float ASCEND_STEP = 0.9F;
   private static final float DESCEND_STEP = 5.45F;
   private static final float ASCEND_JITTER = 0.5F;
   private static final float DESCEND_JITTER = 1.0F;
   private final MinecraftClient mc = MinecraftClient.getInstance();
   private final MosquitoCoilScan scan;
   private float currentPitch = 37.72F;
   private volatile boolean ascending = true;
   private volatile double heightLimit;
   private long lastFireworkTime;
   private boolean needClimb;

   public Pitch40Controller(MosquitoCoilScan scan) {
      this.scan = scan;
   }

   public void start() {
      this.currentPitch = 37.72F;
      this.heightLimit = this.mc.player.getY();
      this.needClimb = true;
      this.ascending = false;
   }

   public void tick() {
      double var1 = this.mc.player.getY();
      if (this.ascending && var1 < this.getDiveThreshold()) {
         this.ascending = false;
      }

      if (var1 < this.scan.minHeight.get().intValue()) {
         this.needClimb = true;
      }

      if (this.ascending) {
         if (this.currentPitch < 37.72F) {
            this.currentPitch = this.currentPitch + this.withJitter(0.9F, 0.5F);
         }
      } else {
         if (this.currentPitch > -54.77F) {
            this.currentPitch = this.currentPitch - this.withJitter(5.45F, 1.0F);
            if (this.currentPitch < -54.77F) {
               this.currentPitch = -54.77F;
            }
         }

         if (this.currentPitch <= -54.77F) {
            if (this.needClimb) {
               boolean var3 = this.mc.player.getVelocity().y < 1.0;
               if (var3) {
                  if (var1 > this.scan.minHeight.get() + this.scan.heightRange.get()) {
                     this.needClimb = false;
                     this.heightLimit = var1;
                     this.ascending = true;
                     ChatUtils.warning("调整高度上限 : %.1f", this.heightLimit);
                  } else {
                     this.launchFirework();
                  }
               }
            } else {
               this.ascending = true;
            }
         }
      }

      this.mc.player.setPitch(this.currentPitch);
   }

   public void launchFirework() {
      long var1 = System.currentTimeMillis();
      if (var1 - this.lastFireworkTime > 2000L) {
         boolean var3 = this.hasFirework();
         if (var3) {
            ChatUtils.warning("使用烟花拉升高度 : %.1f", this.mc.player.getY());
            this.lastFireworkTime = var1;
            this.mc.interactionManager.interactItem(this.mc.player, Hand.MAIN_HAND);
         }
      }
   }

   private boolean hasFirework() {
      ItemStack var1 = this.mc.player.getMainHandStack();
      if (var1.getItem() == Items.FIREWORK_ROCKET) {
         return true;
      }

      int var2 = this.findFireworkSlot();
      if (var2 == -1) {
         ChatUtils.warning("缺少烟花火箭");
      } else {
         HeInvUtils.swapTo(var2);
      }

      return false;
   }

   private int findFireworkSlot() {
      for (int var1 = 0; var1 < 9; var1++) {
         ItemStack var2 = this.mc.player.getInventory().getStack(var1);
         if (var2.getItem() == Items.FIREWORK_ROCKET) {
            return var1;
         }
      }

      for (int var3 = 9; var3 < 36; var3++) {
         ItemStack var4 = this.mc.player.getInventory().getStack(var3);
         if (var4.getItem() == Items.FIREWORK_ROCKET) {
            return var3;
         }
      }

      return -1;
   }

   public double getDiveThreshold() {
      return this.heightLimit - this.scan.heightRange.get().intValue();
   }

   private float withJitter(float base, float jitter) {
      return (float)(base + jitter * (Math.random() - 0.5));
   }

   public double getHeightLimit() {
      return this.heightLimit;
   }
}

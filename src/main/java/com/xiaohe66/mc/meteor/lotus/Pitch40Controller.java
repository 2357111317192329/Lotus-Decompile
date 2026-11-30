package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

public class Pitch40Controller {
   private static final float a = 37.72F;
   private static final float b = -54.77F;
   private static final float c = 0.9F;
   private static final float d = 5.45F;
   private static final float e = 0.5F;
   private static final float f = 1.0F;
   private final MinecraftClient client = MinecraftClient.getInstance();
   private final MosquitoCoilScan mosquitoCoilScan;
   private float i = 37.72F;
   private volatile boolean j = true;
   private volatile double k;
   private long l;
   private boolean m;

   public Pitch40Controller(MosquitoCoilScan mosquitoCoilScan) {
      this.mosquitoCoilScan = mosquitoCoilScan;
   }

   public void a() {
      this.i = 37.72F;
      this.k = this.client.player.getY();
      this.m = true;
      this.j = false;
   }

   public void b() {
      double y = this.client.player.getY();
      if (this.j && y < this.d()) {
         this.j = false;
      }

      if (y < ((Integer)this.mosquitoCoilScan.minHeight.get()).intValue()) {
         this.m = true;
      }

      if (this.j) {
         if (this.i < 37.72F) {
            this.i = this.i + this.a(0.9F, 0.5F);
         }
      } else {
         if (this.i > -54.77F) {
            this.i = this.i - this.a(5.45F, 1.0F);
            if (this.i < -54.77F) {
               this.i = -54.77F;
            }
         }

         if (this.i <= -54.77F) {
            if (this.m) {
               boolean condition = this.client.player.getVelocity().y < 1.0;
               if (condition) {
                  if (y > (Integer)this.mosquitoCoilScan.minHeight.get() + (Integer)this.mosquitoCoilScan.heightRange.get()) {
                     this.m = false;
                     this.k = y;
                     this.j = true;
                     ChatUtils.warning("调整高度上限 : %.1f", new Object[]{this.k});
                  } else {
                     this.c();
                  }
               }
            } else {
               this.j = true;
            }
         }
      }

      this.client.player.setPitch(this.i);
   }

   public void c() {
      long timestampMillis = System.currentTimeMillis();
      if (timestampMillis - this.l > 2000L) {
         boolean condition = this.f();
         if (condition) {
            ChatUtils.warning("使用烟花拉升高度 : %.1f", new Object[]{this.client.player.getY()});
            this.l = timestampMillis;
            this.client.interactionManager.interactItem(this.client.player, Hand.MAIN_HAND);
         }
      }
   }

   private boolean f() {
      ItemStack stack = this.client.player.getMainHandStack();
      if (stack.getItem() == Items.FIREWORK_ROCKET) {
         return true;
      } else {
         int number = this.g();
         if (number == -1) {
            ChatUtils.warning("缺少烟花火箭", new Object[0]);
         } else {
            HeInvUtils.a(number);
         }

         return false;
      }
   }

   private int g() {
      for (int slotIndex = 0; slotIndex < 9; slotIndex++) {
         ItemStack stack = this.client.player.getInventory().getStack(slotIndex);
         if (stack.getItem() == Items.FIREWORK_ROCKET) {
            return slotIndex;
         }
      }

      for (int slotIndex2 = 9; slotIndex2 < 36; slotIndex2++) {
         ItemStack stack2 = this.client.player.getInventory().getStack(slotIndex2);
         if (stack2.getItem() == Items.FIREWORK_ROCKET) {
            return slotIndex2;
         }
      }

      return -1;
   }

   public double d() {
      return this.k - ((Integer)this.mosquitoCoilScan.heightRange.get()).intValue();
   }

   private float a(float floatValue, float floatValue2) {
      return (float)(floatValue + floatValue2 * (Math.random() - 0.5));
   }

   public double e() {
      return this.k;
   }
}

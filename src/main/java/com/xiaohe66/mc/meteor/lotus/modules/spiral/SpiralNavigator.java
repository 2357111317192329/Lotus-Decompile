package com.xiaohe66.mc.meteor.lotus.modules.spiral;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import com.xiaohe66.mc.meteor.lotus.modules.MosquitoCoilScan;

public class SpiralNavigator {
   private static final double STEP_LENGTH = 1.5;
   private static final double STOP_DISTANCE = 8.0;
   private static final double HALF_STEP = 0.5;
   private static final double TURN_STEP = 3.0;
   private static final int MAX_SAMPLES = 192;
   private static final double SEARCH_RANGE = 0.8;
   private static final int REFINE_ROUNDS = 3;
   private static final double MIN_TURN = 1.0E-4;
   private static final double MAX_TURN = 0.25;
   private final MinecraftClient mc = MinecraftClient.getInstance();
   private final MosquitoCoilScan scan;
   private double centerX;
   private double centerZ;
   private double currentAngle;
   private boolean clockwise;
   private double radius;

   public SpiralNavigator(MosquitoCoilScan scan) {
      this.scan = scan;
   }

   public void reset(double centerX, double centerZ, double radius, boolean clockwise) {
      this.centerX = centerX;
      this.centerZ = centerZ;
      this.radius = radius;
      this.clockwise = clockwise;
      this.currentAngle = 0.0;
   }

   public double getAngle(double x, double z) {
      double var5 = this.radius / 6.283185307179586;
      double var7 = this.clockwise ? 1.0 : -1.0;
      double var9 = x - this.centerX;
      double var11 = z - this.centerZ;
      double var13 = Math.sqrt(var9 * var9 + var11 * var11);
      double var15 = Math.max(var13 / var5, Math.abs(this.currentAngle)) + 12.566370614359172;
      var15 = Math.min(var15, 5000.0);
      double var17 = 0.0;
      double var19 = 1.7976931348623157E308;
      double var21 = 0.5;
      int var23 = (int)(var15 / var21) + 100;

      for (int var24 = 0; var24 <= var23; var24++) {
         double var25 = var7 * var24 * var21;
         double var27 = squaredDistanceTo(var25, var5, this.centerX, this.centerZ, x, z, this.clockwise);
         if (var27 < var19) {
            var19 = var27;
            var17 = var25;
         }
      }

      double[] var30 = this.refineAngle(var17, var5, this.centerX, this.centerZ, x, z, this.clockwise, var21 * 2.0, 192, 3);
      return var30[0];
   }

   public void update() {
      double var1 = this.mc.player.getX();
      double var3 = this.mc.player.getZ();
      double var5 = this.radius / 6.283185307179586;
      boolean var7 = this.clockwise;
      double var8 = this.scan.lookaheadDistance.get();
      double var10 = var7 ? this.currentAngle : -this.currentAngle;
      double var12 = Math.max(0.0, var5 * var10);
      double var14 = 1.5 / Math.max(1.0E-6, Math.sqrt(var12 * var12 + var5 * var5));
      var14 = clampAbs(var14, 1.0E-4, 0.25);
      double var16 = var7 ? var14 : -var14;
      double[] var18 = this.refineAngle(this.currentAngle, var5, this.centerX, this.centerZ, var1, var3, var7, 0.8, 192, 3);
      double var19 = var18[0];
      double var21 = var18[1];
      double var23 = 3.0 * Math.abs(var16);
      this.currentAngle = clampAngle(this.currentAngle, var19, var23, var7);
      double var25 = this.currentAngle;
      if (var21 <= 8.0) {
         var25 += (var7 ? 1.0 : -1.0) * Math.abs(var16) * 0.5;
      }

      double var27 = predictAngle(var25, var8, var5, var7);
      double[] var29 = spiralPoint(var27, var5, this.centerX, this.centerZ, var7);
      double var30 = Math.toDegrees(Math.atan2(var29[1] - var3, var29[0] - var1)) - 90.0;
      this.rotateYaw((float)var30, this.scan.turnSensitivity.get().floatValue());
   }

   private void rotateYaw(float targetYaw, float maxTurn) {
      float var3 = this.mc.player.getYaw();
      float var4 = wrapDegrees(targetYaw - var3);
      if (maxTurn <= 0.0F) {
         this.mc.player.setYaw(var3 + var4);
      } else {
         float var5 = MathHelper.clamp(var4, -maxTurn, maxTurn);
         this.mc.player.setYaw(var3 + var5);
      }
   }

   private static float wrapDegrees(double degrees) {
      float var2 = (float)degrees;

      while (var2 <= -180.0F) {
         var2 += 360.0F;
      }

      while (var2 > 180.0F) {
         var2 -= 360.0F;
      }

      return var2;
   }

   private static double predictAngle(double angle, double maxDistance, double radius, boolean clockwise) {
      double var7 = 0.0;
      double var9 = angle;
      int var11 = 0;

      while (var7 < maxDistance && var11++ < 4096) {
         double var12 = clockwise ? var9 : -var9;
         double var14 = Math.max(0.0, radius * var12);
         double var16 = 1.5 / Math.max(1.0E-6, Math.sqrt(var14 * var14 + radius * radius));
         var16 = clampAbs(var16, 1.0E-4, 0.25);
         double var18 = clockwise ? var16 : -var16;
         var7 += 1.5;
         var9 += var18;
      }

      return var9;
   }

   private double[] refineAngle(
      double startAngle,
      double radius,
      double centerX,
      double centerZ,
      double targetX,
      double targetZ,
      boolean clockwise,
      double searchRange,
      int samples,
      int refineRounds
   ) {
      double var18 = startAngle;
      double var20 = 1.7976931348623157E308;

      for (int var22 = 0; var22 < samples; var22++) {
         double var23 = startAngle + ((double)var22 / (samples - 1) - 0.5) * 2.0 * searchRange;
         double var25 = squaredDistanceTo(var23, radius, centerX, centerZ, targetX, targetZ, clockwise);
         if (var25 < var20) {
            var20 = var25;
            var18 = var23;
         }
      }

      double var35 = var18 - searchRange / 6.0;
      double var24 = var18 + searchRange / 6.0;

      for (int var26 = 0; var26 < refineRounds; var26++) {
         double var27 = var35 + (var24 - var35) / 3.0;
         double var29 = var24 - (var24 - var35) / 3.0;
         double var31 = squaredDistanceTo(var27, radius, centerX, centerZ, targetX, targetZ, clockwise);
         double var33 = squaredDistanceTo(var29, radius, centerX, centerZ, targetX, targetZ, clockwise);
         if (var31 < var33) {
            var24 = var29;
            var18 = var27;
            var20 = var31;
         } else {
            var35 = var27;
            var18 = var29;
            var20 = var33;
         }
      }

      return new double[]{var18, Math.sqrt(var20)};
   }

   private static double squaredDistanceTo(double angle, double radius, double centerX, double centerZ, double targetX, double targetZ, boolean clockwise) {
      double[] var13 = spiralPoint(angle, radius, centerX, centerZ, clockwise);
      double var14 = var13[0] - targetX;
      double var16 = var13[1] - targetZ;
      return var14 * var14 + var16 * var16;
   }

   private static double clampAngle(double current, double target, double maxChange, boolean clockwise) {
      if (clockwise) {
         if (target < current) {
            target = current;
         }

         double var9 = Math.min(target - current, maxChange);
         if (var9 < 0.0) {
            var9 = 0.0;
         }

         return current + var9;
      } else {
         if (target > current) {
            target = current;
         }

         double var7 = Math.min(current - target, maxChange);
         if (var7 < 0.0) {
            var7 = 0.0;
         }

         return current - var7;
      }
   }

   public static double[] spiralPoint(double angle, double radius, double centerX, double centerZ, boolean clockwise) {
      double var9 = clockwise ? angle : -angle;
      double var11 = Math.max(0.0, radius * var9);
      double var13 = centerX + var11 * Math.cos(angle);
      double var15 = centerZ + var11 * Math.sin(angle);
      return new double[]{var13, var15};
   }

   private static double clampAbs(double value, double min, double max) {
      double var6 = Math.signum(value == 0.0 ? 1.0 : value);
      double var8 = Math.abs(value);
      if (var8 < min) {
         var8 = min;
      }

      if (var8 > max) {
         var8 = max;
      }

      return var6 * var8;
   }

   public double getCurrentAngle() {
      return this.currentAngle;
   }

   public void setCurrentAngle(double currentAngle) {
      this.currentAngle = currentAngle;
   }

   public double getCenterX() {
      return this.centerX;
   }

   public double getCenterZ() {
      return this.centerZ;
   }

   public boolean isClockwise() {
      return this.clockwise;
   }

   public double getRadius() {
      return this.radius;
   }
}

package com.xiaohe66.mc.meteor.lotus;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;

public class SpiralNavigator {
   private static final double a = 1.5;
   private static final double b = 8.0;
   private static final double c = 0.5;
   private static final double d = 3.0;
   private static final int e = 192;
   private static final double f = 0.8;
   private static final int g = 3;
   private static final double h = 1.0E-4;
   private static final double i = 0.25;
   private final MinecraftClient client = MinecraftClient.getInstance();
   private final MosquitoCoilScan mosquitoCoilScan;
   private double l;
   private double m;
   private double n;
   private boolean o;
   private double p;

   public SpiralNavigator(MosquitoCoilScan mosquitoCoilScan) {
      this.mosquitoCoilScan = mosquitoCoilScan;
   }

   public void a(double decimalValue, double decimalValue2, double decimalValue3, boolean condition) {
      this.l = decimalValue;
      this.m = decimalValue2;
      this.p = decimalValue3;
      this.o = condition;
      this.n = 0.0;
   }

   public double a(double decimalValue, double decimalValue2) {
      double decimalValue3 = this.p / (Math.PI * 2);
      double decimalValue4 = this.o ? 1.0 : -1.0;
      double decimalValue5 = decimalValue - this.l;
      double decimalValue6 = decimalValue2 - this.m;
      double decimalValue7 = Math.sqrt(decimalValue5 * decimalValue5 + decimalValue6 * decimalValue6);
      double decimalValue8 = Math.max(decimalValue7 / decimalValue3, Math.abs(this.n)) + (Math.PI * 4);
      decimalValue8 = Math.min(decimalValue8, 5000.0);
      double decimalValue9 = 0.0;
      double decimalValue10 = Double.MAX_VALUE;
      double decimalValue11 = 0.5;
      int number = (int)(decimalValue8 / decimalValue11) + 100;

      for (int index = 0; index <= number; index++) {
         double decimalValue12 = decimalValue4 * index * decimalValue11;
         double decimalValue13 = a(decimalValue12, decimalValue3, this.l, this.m, decimalValue, decimalValue2, this.o);
         if (decimalValue13 < decimalValue10) {
            decimalValue10 = decimalValue13;
            decimalValue9 = decimalValue12;
         }
      }

      double[] decimalValueArray = this.a(decimalValue9, decimalValue3, this.l, this.m, decimalValue, decimalValue2, this.o, decimalValue11 * 2.0, 192, 3);
      return decimalValueArray[0];
   }

   public void a() {
      double x = this.client.player.getX();
      double z = this.client.player.getZ();
      double decimalValue = this.p / (Math.PI * 2);
      boolean condition = this.o;
      double decimalValue2 = (Double)this.mosquitoCoilScan.lookAheadDistance.get();
      double decimalValue3 = condition ? this.n : -this.n;
      double decimalValue4 = Math.max(0.0, decimalValue * decimalValue3);
      double decimalValue5 = 1.5 / Math.max(1.0E-6, Math.sqrt(decimalValue4 * decimalValue4 + decimalValue * decimalValue));
      decimalValue5 = a(decimalValue5, 1.0E-4, 0.25);
      double decimalValue6 = condition ? decimalValue5 : -decimalValue5;
      double[] decimalValueArray = this.a(this.n, decimalValue, this.l, this.m, x, z, condition, 0.8, 192, 3);
      double decimalValue7 = decimalValueArray[0];
      double decimalValue8 = decimalValueArray[1];
      double decimalValue9 = 3.0 * Math.abs(decimalValue6);
      this.n = c(this.n, decimalValue7, decimalValue9, condition);
      double total = this.n;
      if (decimalValue8 <= 8.0) {
         total += (condition ? 1.0 : -1.0) * Math.abs(decimalValue6) * 0.5;
      }

      double decimalValue10 = b(total, decimalValue2, decimalValue, condition);
      double[] decimalValueArray2 = a(decimalValue10, decimalValue, this.l, this.m, condition);
      double decimalValue11 = Math.toDegrees(Math.atan2(decimalValueArray2[1] - z, decimalValueArray2[0] - x)) - 90.0;
      this.a((float)decimalValue11, ((Double)this.mosquitoCoilScan.turnSensitivity.get()).floatValue());
   }

   private void a(float floatValue, float floatValue2) {
      float yaw = this.client.player.getYaw();
      float floatValue3 = b(floatValue - yaw);
      if (floatValue2 <= 0.0F) {
         this.client.player.setYaw(yaw + floatValue3);
      } else {
         float floatValue4 = MathHelper.clamp(floatValue3, -floatValue2, floatValue2);
         this.client.player.setYaw(yaw + floatValue4);
      }
   }

   private static float b(double decimalValue) {
      float total = (float)decimalValue;

      while (total <= -180.0F) {
         total += 360.0F;
      }

      while (total > 180.0F) {
         total -= 360.0F;
      }

      return total;
   }

   private static double b(double decimalValue, double decimalValue2, double decimalValue3, boolean condition) {
      double index = 0.0;
      double total = decimalValue;
      int index2 = 0;

      while (index < decimalValue2 && index2++ < 4096) {
         double decimalValue4 = condition ? total : -total;
         double decimalValue5 = Math.max(0.0, decimalValue3 * decimalValue4);
         double decimalValue6 = 1.5 / Math.max(1.0E-6, Math.sqrt(decimalValue5 * decimalValue5 + decimalValue3 * decimalValue3));
         decimalValue6 = a(decimalValue6, 1.0E-4, 0.25);
         double decimalValue7 = condition ? decimalValue6 : -decimalValue6;
         index++;
         total += decimalValue7;
      }

      return total;
   }

   private double[] a(double decimalValue, double decimalValue2, double decimalValue3, double decimalValue4, double decimalValue5, double decimalValue6, boolean condition, double decimalValue7, int number, int number2) {
      double decimalValue8 = decimalValue;
      double decimalValue9 = Double.MAX_VALUE;

      for (int index = 0; index < number; index++) {
         double decimalValue10 = decimalValue + ((double)index / (number - 1) - 0.5) * 2.0 * decimalValue7;
         double decimalValue11 = a(decimalValue10, decimalValue2, decimalValue3, decimalValue4, decimalValue5, decimalValue6, condition);
         if (decimalValue11 < decimalValue9) {
            decimalValue9 = decimalValue11;
            decimalValue8 = decimalValue10;
         }
      }

      double decimalValue12 = decimalValue8 - decimalValue7 / 6.0;
      double decimalValue13 = decimalValue8 + decimalValue7 / 6.0;

      for (int index2 = 0; index2 < number2; index2++) {
         double decimalValue14 = decimalValue12 + (decimalValue13 - decimalValue12) / 3.0;
         double decimalValue15 = decimalValue13 - (decimalValue13 - decimalValue12) / 3.0;
         double decimalValue16 = a(decimalValue14, decimalValue2, decimalValue3, decimalValue4, decimalValue5, decimalValue6, condition);
         double decimalValue17 = a(decimalValue15, decimalValue2, decimalValue3, decimalValue4, decimalValue5, decimalValue6, condition);
         if (decimalValue16 < decimalValue17) {
            decimalValue13 = decimalValue15;
            decimalValue8 = decimalValue14;
            decimalValue9 = decimalValue16;
         } else {
            decimalValue12 = decimalValue14;
            decimalValue8 = decimalValue15;
            decimalValue9 = decimalValue17;
         }
      }

      return new double[]{decimalValue8, Math.sqrt(decimalValue9)};
   }

   private static double a(double decimalValue, double decimalValue2, double decimalValue3, double decimalValue4, double decimalValue5, double decimalValue6, boolean condition) {
      double[] decimalValueArray = a(decimalValue, decimalValue2, decimalValue3, decimalValue4, condition);
      double decimalValue7 = decimalValueArray[0] - decimalValue5;
      double decimalValue8 = decimalValueArray[1] - decimalValue6;
      return decimalValue7 * decimalValue7 + decimalValue8 * decimalValue8;
   }

   private static double c(double decimalValue, double decimalValue2, double decimalValue3, boolean condition) {
      if (condition) {
         if (decimalValue2 < decimalValue) {
            decimalValue2 = decimalValue;
         }

         double decimalValue4 = Math.min(decimalValue2 - decimalValue, decimalValue3);
         if (decimalValue4 < 0.0) {
            decimalValue4 = 0.0;
         }

         return decimalValue + decimalValue4;
      } else {
         if (decimalValue2 > decimalValue) {
            decimalValue2 = decimalValue;
         }

         double decimalValue5 = Math.min(decimalValue - decimalValue2, decimalValue3);
         if (decimalValue5 < 0.0) {
            decimalValue5 = 0.0;
         }

         return decimalValue - decimalValue5;
      }
   }

   public static double[] a(double decimalValue, double decimalValue2, double decimalValue3, double decimalValue4, boolean condition) {
      double decimalValue5 = condition ? decimalValue : -decimalValue;
      double decimalValue6 = Math.max(0.0, decimalValue2 * decimalValue5);
      double decimalValue7 = decimalValue3 + decimalValue6 * Math.cos(decimalValue);
      double decimalValue8 = decimalValue4 + decimalValue6 * Math.sin(decimalValue);
      return new double[]{decimalValue7, decimalValue8};
   }

   private static double a(double decimalValue, double decimalValue2, double decimalValue3) {
      double decimalValue4 = Math.signum(decimalValue == 0.0 ? 1.0 : decimalValue);
      double decimalValue5 = Math.abs(decimalValue);
      if (decimalValue5 < decimalValue2) {
         decimalValue5 = decimalValue2;
      }

      if (decimalValue5 > decimalValue3) {
         decimalValue5 = decimalValue3;
      }

      return decimalValue4 * decimalValue5;
   }

   public double b() {
      return this.n;
   }

   public void a(double decimalValue) {
      this.n = decimalValue;
   }

   public double c() {
      return this.l;
   }

   public double d() {
      return this.m;
   }

   public boolean e() {
      return this.o;
   }

   public double f() {
      return this.p;
   }
}

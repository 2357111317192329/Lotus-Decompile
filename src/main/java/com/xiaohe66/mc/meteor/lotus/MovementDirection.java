package com.xiaohe66.mc.meteor.lotus;

public enum MovementDirection {
   a(0.0F),
   b(45.0F),
   c(90.0F),
   d(135.0F),
   e(180.0F),
   f(-135.0F),
   g(-90.0F),
   h(-45.0F),
   i(Float.NaN);

   private final float j;

   private MovementDirection(float floatValue) {
      this.j = floatValue;
   }

   public float a() {
      return this.j;
   }

   public static MovementDirection a(float floatValue) {
      floatValue = MovementHandler.b(floatValue);
      MovementDirection movementDirection = i;
      float floatValue2 = Float.MAX_VALUE;

      for (MovementDirection movementDirection2 : values()) {
         if (movementDirection2 != i) {
            float floatValue3 = Math.abs(MovementHandler.b(floatValue - movementDirection2.j));
            if (floatValue3 < floatValue2) {
               floatValue2 = floatValue3;
               movementDirection = movementDirection2;
            }
         }
      }

      return movementDirection;
   }

   // $VF: synthetic method
   private static MovementDirection[] b() {
      return new MovementDirection[]{a, b, c, d, e, f, g, h, i};
   }
}

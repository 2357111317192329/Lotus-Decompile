package com.xiaohe66.mc.meteor.lotus;

public class HeRotation {
   private float yaw;
   private float pitch;

   public HeRotation(float floatValue, float floatValue2) {
      this.yaw = floatValue;
      this.pitch = floatValue2;
   }

   public float getYaw() {
      return this.yaw;
   }

   public void setYaw(float floatValue) {
      this.yaw = floatValue;
   }

   public float getPitch() {
      return this.pitch;
   }

   public void setPitch(float floatValue) {
      this.pitch = floatValue;
   }
}

package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.MeteorClient;
import org.lwjgl.glfw.GLFW;

public class MovementHandler {
   private MovementDirection movementDirection = MovementDirection.i;

   public void a(float floatValue) {
      boolean condition = this.a(87);
      boolean condition2 = this.a(83);
      boolean condition3 = this.a(65);
      boolean condition4 = this.a(68);
      MovementDirection movementDirection2 = this.a(condition, condition2, condition3, condition4);
      if (movementDirection2 == MovementDirection.i) {
         this.a();
      } else {
         float yaw = MeteorClient.mc.player.getYaw();
         float floatValue2 = movementDirection2.a();
         float floatValue3 = floatValue2 + yaw;
         float floatValue4 = floatValue3 - floatValue;
         MovementDirection movementDirection3 = MovementDirection.a(floatValue4);
         if (movementDirection3 != this.movementDirection) {
            this.a(movementDirection3);
            this.movementDirection = movementDirection3;
         }
      }
   }

   public void a() {
      this.b();
      this.movementDirection = MovementDirection.i;
   }

   private boolean a(int number) {
      return GLFW.glfwGetKey(MeteorClient.mc.getWindow().getHandle(), number) == 1;
   }

   void b() {
      MeteorClient.mc.options.forwardKey.setPressed(false);
      MeteorClient.mc.options.backKey.setPressed(false);
      MeteorClient.mc.options.leftKey.setPressed(false);
      MeteorClient.mc.options.rightKey.setPressed(false);
   }

   private MovementDirection a(boolean condition, boolean condition2, boolean condition3, boolean condition4) {
      if (condition && condition3) {
         return MovementDirection.b;
      } else if (condition && condition4) {
         return MovementDirection.h;
      } else if (condition2 && condition3) {
         return MovementDirection.d;
      } else if (condition2 && condition4) {
         return MovementDirection.f;
      } else if (condition) {
         return MovementDirection.a;
      } else if (condition2) {
         return MovementDirection.e;
      } else if (condition3) {
         return MovementDirection.c;
      } else {
         return condition4 ? MovementDirection.g : MovementDirection.i;
      }
   }

   private void a(MovementDirection movementDirection2) {
      this.b();
      switch (movementDirection2) {
         case a:
            MeteorClient.mc.options.forwardKey.setPressed(true);
            break;
         case b:
            MeteorClient.mc.options.forwardKey.setPressed(true);
            MeteorClient.mc.options.leftKey.setPressed(true);
            break;
         case c:
            MeteorClient.mc.options.leftKey.setPressed(true);
            break;
         case d:
            MeteorClient.mc.options.backKey.setPressed(true);
            MeteorClient.mc.options.leftKey.setPressed(true);
            break;
         case e:
            MeteorClient.mc.options.backKey.setPressed(true);
            break;
         case f:
            MeteorClient.mc.options.backKey.setPressed(true);
            MeteorClient.mc.options.rightKey.setPressed(true);
            break;
         case g:
            MeteorClient.mc.options.rightKey.setPressed(true);
            break;
         case h:
            MeteorClient.mc.options.forwardKey.setPressed(true);
            MeteorClient.mc.options.rightKey.setPressed(true);
         case i:
      }
   }

   static float b(float total) {
      total %= 360.0F;
      if (total >= 180.0F) {
         total -= 360.0F;
      }

      if (total < -180.0F) {
         total += 360.0F;
      }

      return total;
   }
}

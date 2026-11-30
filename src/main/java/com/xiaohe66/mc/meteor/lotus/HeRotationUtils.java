package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket.Full;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public class HeRotationUtils {
   private static final HeRotation heRotation = new HeRotation(0.0F, 0.0F);
   private static HeRotation heRotation2;

   public static void a(Vec3d position) {
      double yaw = Rotations.getYaw(position);
      double pitch = Rotations.getPitch(position);
      Rotations.rotate(yaw, pitch);
   }

   public static void a(BlockPos blockPos) {
      double yaw = Rotations.getYaw(blockPos);
      double pitch = Rotations.getPitch(blockPos);
      Rotations.rotate(yaw, pitch);
   }

   public static void a(Vec3d position, Runnable action) {
      double yaw = Rotations.getYaw(position);
      double pitch = Rotations.getPitch(position);
      Rotations.rotate(yaw, pitch, 6666, action);
   }

   public static void a(BlockPos blockPos, Runnable action) {
      double yaw = Rotations.getYaw(blockPos);
      double pitch = Rotations.getPitch(blockPos);
      Rotations.rotate(yaw, pitch, 6666, action);
   }

   public static void b(Vec3d position) {
      HeRotation heRotation3 = c(position);
      a(heRotation3);
   }

   public static void a(BlockPos blockPos, Direction direction) {
      HeRotation heRotation3 = b(blockPos, direction);
      a(heRotation3);
   }

   public static void a(HeRotation heRotation3) {
      a(heRotation3.getYaw(), heRotation3.getPitch());
   }

   public static void a(float floatValue, float floatValue2) {
      MeteorClient.mc
         .getNetworkHandler()
         .sendPacket(
            new Full(
               MeteorClient.mc.player.getX(),
               MeteorClient.mc.player.getY(),
               MeteorClient.mc.player.getZ(),
               floatValue,
               floatValue2,
               MeteorClient.mc.player.isOnGround(),
               MeteorClient.mc.player.horizontalCollision
            )
         );
      Rotations.setCamRotation(floatValue, floatValue2);
   }

   public static HeRotation a() {
      return heRotation2;
   }

   public static void b() {
      if (heRotation2 != null) {
         heRotation2 = null;
      }
   }

   public static HeRotation c(Vec3d position) {
      Vec3d position2 = MeteorClient.mc.player.getEyePos();
      double decimalValue = position.x - position2.x;
      double decimalValue2 = position.y - position2.y;
      double decimalValue3 = position.z - position2.z;
      double decimalValue4 = Math.sqrt(decimalValue * decimalValue + decimalValue3 * decimalValue3);
      float floatValue = (float)Math.toDegrees(Math.atan2(decimalValue3, decimalValue)) - 90.0F;
      float floatValue2 = (float)(-Math.toDegrees(Math.atan2(decimalValue2, decimalValue4)));
      return new HeRotation(floatValue, floatValue2);
   }

   public static HeRotation b(BlockPos blockPos, Direction direction) {
      Vec3d z = new Vec3d(blockPos.getX() + 0.5, blockPos.getY() + 0.5, blockPos.getZ() + 0.5);
      Vec3d position = new Vec3d(direction.getUnitVector()).multiply(0.5);
      Vec3d position2 = z.add(position);
      return c(position2);
   }

   public static void b(float floatValue, float floatValue2) {
      ChatUtils.info("保持角度", new Object[0]);
      heRotation2 = heRotation;
      heRotation2.setYaw(floatValue);
      heRotation2.setPitch(floatValue2);
   }
}

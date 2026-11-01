package com.xiaohe66.mc.meteor.lotus.util;

import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;

public class HeRotationUtils {
   private static final HeRotation rotationBuffer = new HeRotation(0.0F, 0.0F);
   private static HeRotation keptRotation;

   public HeRotationUtils() {
   }

   public static void rotate(Vec3d vec3d) {
      double var1 = Rotations.getYaw(vec3d);
      double var3 = Rotations.getPitch(vec3d);
      Rotations.rotate(var1, var3);
   }

   public static void rotate(BlockPos var0) {
      double var1 = Rotations.getYaw(var0);
      double var3 = Rotations.getPitch(var0);
      Rotations.rotate(var1, var3);
   }

   public static void rotate(Vec3d var0, Runnable var1) {
      double var2 = Rotations.getYaw(var0);
      double var4 = Rotations.getPitch(var0);
      Rotations.rotate(var2, var4, 6666, var1);
   }

   public static void rotate(BlockPos var0, Runnable var1) {
      double var2 = Rotations.getYaw(var0);
      double var4 = Rotations.getPitch(var0);
      Rotations.rotate(var2, var4, 6666, var1);
   }

   public static void keepRotation(Vec3d pos) {
      HeRotation var1 = getRotation(pos);
      keepRotation(var1);
   }

   public static void keepRotation(BlockPos var0, Direction var1) {
      HeRotation var2 = getRotation(var0, var1);
      keepRotation(var2);
   }

   public static void keepRotation(HeRotation var0) {
      rotateSilent(var0.getYaw(), var0.getPitch());
   }

   public static void rotateSilent(float yaw, float pitch) {
      MeteorClient.mc
         .getNetworkHandler()
         .sendPacket(
            new PlayerMoveC2SPacket.Full(
               MeteorClient.mc.player.getX(),
               MeteorClient.mc.player.getY(),
               MeteorClient.mc.player.getZ(),
               yaw,
               pitch,
               MeteorClient.mc.player.isOnGround(),
               MeteorClient.mc.player.horizontalCollision
            )
         );
      Rotations.setCamRotation(yaw, pitch);
   }

   public static HeRotation getKeptRotation() {
      return keptRotation;
   }

   public static void clearKeptRotation() {
      if (keptRotation != null) {
         keptRotation = null;
      }
   }

   public static HeRotation getRotation(Vec3d pos) {
      Vec3d var1 = MeteorClient.mc.player.getEyePos();
      double var2 = pos.x - var1.x;
      double var4 = pos.y - var1.y;
      double var6 = pos.z - var1.z;
      double var8 = Math.sqrt(var2 * var2 + var6 * var6);
      float var10 = (float)Math.toDegrees(Math.atan2(var6, var2)) - 90.0F;
      float var11 = (float)(-Math.toDegrees(Math.atan2(var4, var8)));
      return new HeRotation(var10, var11);
   }

   public static HeRotation getRotation(BlockPos var0, Direction var1) {
      Vec3d var2 = new Vec3d(var0.getX() + 0.5, var0.getY() + 0.5, var0.getZ() + 0.5);
      Vec3d var3 = new Vec3d(var1.getUnitVector()).multiply(0.5);
      Vec3d var4 = var2.add(var3);
      return getRotation(var4);
   }

   public static void keepRotation(float var0, float var1) {
      ChatUtils.info("保持角度");
      keptRotation = rotationBuffer;
      keptRotation.setYaw(var0);
      keptRotation.setPitch(var1);
   }
}

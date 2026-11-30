package com.xiaohe66.mc.meteor.lotus;

import java.util.UUID;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public class VillagerEntityWarp {
   private static final MinecraftClient client = MinecraftClient.getInstance();
   private final VillagerType villagerType;
   private final UUID uUID;
   private final BlockPos blockPos;
   private final Vec3d position;
   private final Direction direction;
   private final BlockPos blockPos2;
   private long h;
   private long i;

   public VillagerEntityWarp(VillagerType villagerType2, UUID uUID2, BlockPos blockPos3) {
      this(villagerType2, uUID2, blockPos3, null, null);
   }

   public VillagerEntityWarp(VillagerType villagerType, UUID uUID, BlockPos blockPos, Direction direction, BlockPos blockPos2) {
      this.villagerType = villagerType;
      this.uUID = uUID;
      this.blockPos = blockPos;
      this.position = blockPos.toCenterPos();
      this.direction = direction;
      this.blockPos2 = blockPos2;
   }

   public UUID a() {
      return this.uUID;
   }

   public VillagerEntity b() {
      try {
         return (VillagerEntity)client.world.getEntityLookup().get(this.uUID);
      } catch (Exception exception) {
         ChatUtils.error("获取村民状态异常 : " + exception.getMessage(), new Object[0]);
         exception.printStackTrace();
         return null;
      }
   }

   public VillagerType c() {
      return this.villagerType;
   }

   public BlockPos d() {
      return this.blockPos;
   }

   public Vec3d e() {
      return this.position;
   }

   public long f() {
      return this.h;
   }

   public void a(long longValue) {
      this.h = longValue;
   }

   public long g() {
      return this.i;
   }

   public void b(long longValue) {
      this.i = longValue;
   }

   public long h() {
      return this.h % 24000L;
   }

   public long i() {
      return this.h / 24000L;
   }

   public Direction j() {
      return this.direction;
   }

   public BlockPos k() {
      return this.blockPos2;
   }
}

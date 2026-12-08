package com.xiaohe66.mc.meteor.lotus.util;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket.Full;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public class HeRotationUtils {
    private static final HeRotation ROTATION_BUFFER = new HeRotation(0.0F, 0.0F);
    private static HeRotation keptRotation;

    public static void rotate(Vec3d pos) {
        double yaw = Rotations.getYaw(pos);
        double pitch = Rotations.getPitch(pos);
        Rotations.rotate(yaw, pitch);
    }

    public static void rotate(BlockPos pos) {
        double yaw = Rotations.getYaw(pos);
        double pitch = Rotations.getPitch(pos);
        Rotations.rotate(yaw, pitch);
    }

    public static void rotate(Vec3d pos, Runnable action) {
        double yaw = Rotations.getYaw(pos);
        double pitch = Rotations.getPitch(pos);
        Rotations.rotate(yaw, pitch, 6666, action);
    }

    public static void rotate(BlockPos pos, Runnable action) {
        double yaw = Rotations.getYaw(pos);
        double pitch = Rotations.getPitch(pos);
        Rotations.rotate(yaw, pitch, 6666, action);
    }

    /**
     * 直接發送封包把視角轉到指定座標（工作區版本的做法，不經過 keptRotation 緩衝）。
     */
    public static void keepRotation(Vec3d pos) {
        rotateSilent(getRotation(pos));
    }

    public static void keepRotation(BlockPos pos, Direction side) {
        rotateSilent(getRotation(pos, side));
    }

    /**
     * 直接發送封包把視角轉到指定角度（工作區版本的做法，不經過 keptRotation 緩衝）。
     */
    public static void rotateSilent(HeRotation rotation) {
        rotateSilent(rotation.getYaw(), rotation.getPitch());
    }

    public static void rotateSilent(float yaw, float pitch) {
        MeteorClient.mc
            .getNetworkHandler()
            .sendPacket(
                new Full(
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
        Vec3d eyePos = MeteorClient.mc.player.getEyePos();
        double dx = pos.x - eyePos.x;
        double dy = pos.y - eyePos.y;
        double dz = pos.z - eyePos.z;
        double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
        float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horizontalDistance)));
        return new HeRotation(yaw, pitch);
    }

    public static HeRotation getRotation(BlockPos pos, Direction side) {
        Vec3d center = new Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        Vec3d sideOffset = new Vec3d(side.getUnitVector()).multiply(0.5);
        Vec3d target = center.add(sideOffset);
        return getRotation(target);
    }

    /**
     * 記錄「保持角度」，供 {@link #getKeptRotation()} 取用。
     */
    public static void keepRotation(float yaw, float pitch) {
        ChatUtils.info("保持角度");
        keptRotation = ROTATION_BUFFER;
        keptRotation.setYaw(yaw);
        keptRotation.setPitch(pitch);
    }
}

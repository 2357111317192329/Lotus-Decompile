package com.xiaohe66.mc.meteor.lotus.util;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.phys.Vec3;

public class HeRotationUtils {
    private static final HeRotation ROTATION_BUFFER = new HeRotation(0.0F, 0.0F);
    private static HeRotation keptRotation;

    public static void rotate(Vec3 pos) {
        double yaw = Rotations.getYaw(pos);
        double pitch = Rotations.getPitch(pos);
        Rotations.rotate(yaw, pitch);
    }

    public static void rotate(BlockPos pos) {
        double yaw = Rotations.getYaw(pos);
        double pitch = Rotations.getPitch(pos);
        Rotations.rotate(yaw, pitch);
    }

    public static void rotate(Vec3 pos, Runnable action) {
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
    public static void keepRotation(Vec3 pos) {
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
            .getConnection()
            .send(
                new ServerboundMovePlayerPacket.PosRot(
                    MeteorClient.mc.player.getX(),
                    MeteorClient.mc.player.getY(),
                    MeteorClient.mc.player.getZ(),
                    yaw,
                    pitch,
                    MeteorClient.mc.player.onGround(),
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

    public static HeRotation getRotation(Vec3 pos) {
        Vec3 eyePos = MeteorClient.mc.player.getEyePosition();
        double dx = pos.x - eyePos.x;
        double dy = pos.y - eyePos.y;
        double dz = pos.z - eyePos.z;
        double horizontalDistance = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float)Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
        float pitch = (float)(-Math.toDegrees(Math.atan2(dy, horizontalDistance)));
        return new HeRotation(yaw, pitch);
    }

    public static HeRotation getRotation(BlockPos pos, Direction side) {
        Vec3 center = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        Vec3 sideOffset = new Vec3(side.step()).scale(0.5);
        Vec3 target = center.add(sideOffset);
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

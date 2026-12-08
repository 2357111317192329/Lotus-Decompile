package com.xiaohe66.mc.meteor.lotus.util;

import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.network.packet.c2s.play.PlayerInputC2SPacket;
import net.minecraft.util.PlayerInput;

public class HePlayerUtils {
    public static void startSneaking() {
        PlayerInput playerInput = new PlayerInput(false, false, false, false, false, true, false);
        MeteorClient.mc.player.networkHandler.sendPacket(new PlayerInputC2SPacket(playerInput));
    }

    public static void stopSneaking() {
        PlayerInput playerInput = new PlayerInput(false, false, false, false, false, false, false);
        MeteorClient.mc.player.networkHandler.sendPacket(new PlayerInputC2SPacket(playerInput));
    }
}

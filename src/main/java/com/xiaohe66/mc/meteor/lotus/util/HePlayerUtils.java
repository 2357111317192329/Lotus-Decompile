package com.xiaohe66.mc.meteor.lotus.util;

import net.minecraft.network.packet.c2s.play.PlayerInputC2SPacket;
import net.minecraft.util.PlayerInput;
import meteordevelopment.meteorclient.MeteorClient;

public class HePlayerUtils {
   public HePlayerUtils() {
   }

   public static void startSneaking() {
      PlayerInput var0 = new PlayerInput(false, false, false, false, false, true, false);
      MeteorClient.mc.player.networkHandler.sendPacket(new PlayerInputC2SPacket(var0));
   }

   public static void stopSneaking() {
      PlayerInput var0 = new PlayerInput(false, false, false, false, false, false, false);
      MeteorClient.mc.player.networkHandler.sendPacket(new PlayerInputC2SPacket(var0));
   }
}

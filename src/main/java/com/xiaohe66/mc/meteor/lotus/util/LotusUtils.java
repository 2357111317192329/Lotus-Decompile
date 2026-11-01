package com.xiaohe66.mc.meteor.lotus.util;

import net.minecraft.client.network.ServerInfo;
import com.xiaohe66.mc.meteor.lotus.mixin.KillAuraAccessor;
import com.xiaohe66.mc.meteor.lotus.modules.LotusHelper;
import com.xiaohe66.mc.meteor.lotus.modules.Printer;
import java.io.File;
import java.io.IOException;
import java.util.Locale;
import java.util.Set;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.systems.modules.combat.KillAura;
import meteordevelopment.meteorclient.systems.modules.render.FreeLook;
import meteordevelopment.meteorclient.systems.modules.render.FreeLook.Mode;
import meteordevelopment.meteorclient.utils.player.ChatUtils;

public class LotusUtils {
   private static String serverId = "none";
   private static String worldId = "none";
   private static Set<Integer> lockedSlots;

   private LotusUtils() {
   }

   public static String getWorldId() {
      if (MeteorClient.mc.world != null) {
         worldId = MeteorClient.mc.world.getRegistryKey().getValue().toString();
      }

      return worldId;
   }

   public static String getServerId() {
      return serverId;
   }

   public static void setServerId(boolean useAddress) {
      ServerInfo var1 = MeteorClient.mc.getCurrentServerEntry();
      if (var1 != null) {
         if (useAddress) {
            String var2 = "[\\\\/:*?\"<>|]";
            serverId = var1.address.replaceAll(var2, "_");
         } else {
            serverId = var1.name;
         }
      } else if (MeteorClient.mc.getServer() != null) {
         serverId = MeteorClient.mc.getServer().getSaveProperties().getLevelName();
      } else {
         serverId = "other";
      }
   }

   public static void openFolder(File folder) {
      String var1 = System.getProperty("os.name").toLowerCase(Locale.ROOT);

      try {
         if (var1.contains("win")) {
            Runtime.getRuntime().exec(new String[]{"explorer.exe", folder.getAbsolutePath()});
         } else if (var1.contains("mac")) {
            Runtime.getRuntime().exec(new String[]{"open", folder.getAbsolutePath()});
         } else {
            Runtime.getRuntime().exec(new String[]{"xdg-open", folder.getAbsolutePath()});
         }
      } catch (IOException var3) {
         ChatUtils.error("打开文件夹失败 : %s", var3.getMessage());
      }
   }

   public static Set<Integer> getLockedSlots() {
      if (lockedSlots == null) {
         LotusHelper var0 = Modules.get().get(LotusHelper.class);
         lockedSlots = var0.getLockedSlots();
      }

      return lockedSlots;
   }

   public static boolean isLockedSlot(int slot) {
      return getLockedSlots().contains(slot);
   }

   public static void enableKillAura() {
      KillAura var0 = Modules.get().get(KillAura.class);
      if (!var0.isActive()) {
         ChatUtils.info("开启杀戮");
         KillAuraAccessor var1 = (KillAuraAccessor)var0;
         var1.getAutoSwitch().set(true);
         var1.getSwapBack().set(false);
         var0.toggle();
      }
   }

   public static void disableKillAura() {
      KillAura var0 = Modules.get().get(KillAura.class);
      if (var0.isActive()) {
         ChatUtils.info("关闭杀戮");
         var0.toggle();
      }
   }

   public static void enableFreeLook() {
      FreeLook var0 = Modules.get().get(FreeLook.class);
      if (!var0.isActive()) {
         if (var0.mode.get() != Mode.Camera) {
            var0.mode.set(Mode.Camera);
         }

         var0.toggle();
      }
   }

   public static void disableFreeLook() {
      FreeLook var0 = Modules.get().get(FreeLook.class);
      if (var0.isActive()) {
         var0.toggle();
      }
   }

   public static void startPrinter() {
      Printer var0 = Modules.get().get(Printer.class);
      var0.startPrinting();
   }

   public static void stopPrinter() {
      Printer var0 = Modules.get().get(Printer.class);
      if (var0.isActive()) {
         var0.toggle();
      }
   }
}

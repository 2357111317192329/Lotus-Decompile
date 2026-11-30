package com.xiaohe66.mc.meteor.lotus;

import com.xiaohe66.mc.meteor.lotus.mixin.KillAuraAccessor;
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
import net.minecraft.client.network.ServerInfo;

public class LotusUtils {
   private static String a = "none";
   private static String b = "none";
   private static Set<Integer> numbers;

   private LotusUtils() {
   }

   public static String a() {
      if (MeteorClient.mc.world != null) {
         b = MeteorClient.mc.world.getRegistryKey().getValue().toString();
      }

      return b;
   }

   public static String b() {
      return a;
   }

   public static void a(boolean condition) {
      ServerInfo serverInfo = MeteorClient.mc.getCurrentServerEntry();
      if (serverInfo != null) {
         if (condition) {
            String text = "[\\\\/:*?\"<>|]";
            a = serverInfo.address.replaceAll(text, "_");
         } else {
            a = serverInfo.name;
         }
      } else if (MeteorClient.mc.getServer() != null) {
         a = MeteorClient.mc.getServer().getSaveProperties().getLevelName();
      } else {
         a = "other";
      }
   }

   public static void a(File file) {
      String text = System.getProperty("os.name").toLowerCase(Locale.ROOT);

      try {
         if (text.contains("win")) {
            Runtime.getRuntime().exec(new String[]{"explorer.exe", file.getAbsolutePath()});
         } else if (text.contains("mac")) {
            Runtime.getRuntime().exec(new String[]{"open", file.getAbsolutePath()});
         } else {
            Runtime.getRuntime().exec(new String[]{"xdg-open", file.getAbsolutePath()});
         }
      } catch (IOException ioException) {
         ChatUtils.error("打开文件夹失败 : %s", new Object[]{ioException.getMessage()});
      }
   }

   public static Set<Integer> c() {
      if (numbers == null) {
         LotusHelper lotusHelper = (LotusHelper)Modules.get().get(LotusHelper.class);
         numbers = lotusHelper.a();
      }

      return numbers;
   }

   public static boolean a(int number) {
      return c().contains(number);
   }

   public static void d() {
      KillAura killAura = (KillAura)Modules.get().get(KillAura.class);
      if (!killAura.isActive()) {
         ChatUtils.info("开启杀戮", new Object[0]);
         KillAuraAccessor killAuraAccessor = (KillAuraAccessor)killAura;
         killAuraAccessor.getAutoSwitch().set(true);
         killAuraAccessor.getSwapBack().set(false);
         killAura.toggle();
      }
   }

   public static void e() {
      KillAura killAura = (KillAura)Modules.get().get(KillAura.class);
      if (killAura.isActive()) {
         ChatUtils.info("关闭杀戮", new Object[0]);
         killAura.toggle();
      }
   }

   public static void f() {
      FreeLook freeLook = (FreeLook)Modules.get().get(FreeLook.class);
      if (!freeLook.isActive()) {
         if (freeLook.mode.get() != Mode.Camera) {
            freeLook.mode.set(Mode.Camera);
         }

         freeLook.toggle();
      }
   }

   public static void g() {
      FreeLook freeLook = (FreeLook)Modules.get().get(FreeLook.class);
      if (freeLook.isActive()) {
         freeLook.toggle();
      }
   }

   public static void h() {
      Printer printer = (Printer)Modules.get().get(Printer.class);
      a(printer, printer::a);
   }

   public static void i() {
      Printer printer = (Printer)Modules.get().get(Printer.class);
      a(printer, () -> {
         if (printer.isActive()) {
            printer.toggle();
         }
      });
   }

   private static void a(Printer printer, Runnable action) {
      printer.a(true);

      try {
         action.run();
      } finally {
         printer.a(false);
      }
   }
}

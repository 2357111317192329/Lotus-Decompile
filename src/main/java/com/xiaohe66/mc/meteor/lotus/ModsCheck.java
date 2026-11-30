package com.xiaohe66.mc.meteor.lotus;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ModsCheck {
   private static final Logger LOGGER = LoggerFactory.getLogger(ModsCheck.class);
   private static Boolean b;
   private static Boolean c;
   private static Boolean d;

   public static boolean a() {
      if (b == null) {
         try {
            Class.forName("fi.dy.masa.litematica.world.SchematicWorldHandler");
            b = true;
         } catch (ClassNotFoundException exception) {
            LOGGER.warn("缺少<投影>");
            b = false;
         }
      }

      return b;
   }

   public static boolean b() {
      if (c == null) {
         try {
            Class.forName("baritone.api.BaritoneAPI");
            c = true;
         } catch (ClassNotFoundException exception) {
            LOGGER.warn("缺少<男中音>");
            c = false;
         }
      }

      return c;
   }

   public static boolean c() {
      if (d == null) {
         try {
            Class.forName("com.github.benmanes.caffeine.cache.Caffeine");
            d = true;
         } catch (ClassNotFoundException exception) {
            LOGGER.warn("缺少<地图三件套>");
            d = false;
         }
      }

      return d;
   }
}

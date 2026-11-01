package com.xiaohe66.mc.meteor.lotus.util;

import java.util.HashMap;
import java.util.Map;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.EntrypointContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class MeteorModUtils {
   private static final Logger log = LoggerFactory.getLogger(MeteorModUtils.class);
   private static final Map<String, String> packageToModIdMap = new HashMap<>();
   private static final Map<Class<?>, String> classToModIdMap = new HashMap<>();

   public MeteorModUtils() {
   }

   public static String getModId(Module var0) {
      return var0 == null ? "meteor" : getModId(var0.addon);
   }

   public static String getModId(MeteorAddon var0) {
      return var0 == null ? "meteor" : getModId(var0.getPackage());
   }

   public static String getModId(String var0) {
      if (packageToModIdMap.isEmpty()) {
         initModIdMap();
      }

      return packageToModIdMap.getOrDefault(var0, "meteor");
   }

   public static String getModId(Class<?> entrypointClass) {
      return classToModIdMap.computeIfAbsent(entrypointClass, var1 -> {
         for (EntrypointContainer var3 : FabricLoader.getInstance().getEntrypointContainers("meteor", entrypointClass)) {
            try {
               return var3.getProvider().getMetadata().getId();
            } catch (Exception var5) {
               log.warn("Failed to map addon to mod id", var5);
            }
         }

         return "other";
      });
   }

   private static void initModIdMap() {
      for (EntrypointContainer var1 : FabricLoader.getInstance().getEntrypointContainers("meteor", MeteorAddon.class)) {
         try {
            MeteorAddon var2 = (MeteorAddon)var1.getEntrypoint();
            if (!"meteordevelopment.meteorclient".equals(var2.getPackage())) {
               ModMetadata var3 = var1.getProvider().getMetadata();
               packageToModIdMap.put(var2.getPackage(), var3.getId());
            }
         } catch (Exception var4) {
            log.warn("Failed to map addon to mod id", var4);
         }
      }
   }
}

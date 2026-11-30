package com.xiaohe66.mc.meteor.lotus;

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
   private static final Logger LOGGER = LoggerFactory.getLogger(MeteorModUtils.class);
   private static final Map<String, String> textByText = new HashMap<>();
   private static final Map<Class<?>, String> textByClass = new HashMap<>();

   public static String a(Module module) {
      return module == null ? "meteor" : a(module.addon);
   }

   public static String a(MeteorAddon meteorAddon) {
      return meteorAddon == null ? "meteor" : a(meteorAddon.getPackage());
   }

   public static String a(String text) {
      if (textByText.isEmpty()) {
         a();
      }

      return textByText.getOrDefault(text, "meteor");
   }

   public static String a(Class<?> value) {
      return textByClass.computeIfAbsent(value, value2 -> {
         for (EntrypointContainer entrypointContainer : FabricLoader.getInstance().getEntrypointContainers("meteor", value)) {
            try {
               return entrypointContainer.getProvider().getMetadata().getId();
            } catch (Exception exception) {
               LOGGER.warn("Failed to map addon to mod id", exception);
            }
         }

         return "other";
      });
   }

   private static void a() {
      for (EntrypointContainer entrypointContainer : FabricLoader.getInstance().getEntrypointContainers("meteor", MeteorAddon.class)) {
         try {
            MeteorAddon meteorAddon = (MeteorAddon)entrypointContainer.getEntrypoint();
            if (!"meteordevelopment.meteorclient".equals(meteorAddon.getPackage())) {
               ModMetadata modMetadata = entrypointContainer.getProvider().getMetadata();
               textByText.put(meteorAddon.getPackage(), modMetadata.getId());
            }
         } catch (Exception exception) {
            LOGGER.warn("Failed to map addon to mod id", exception);
         }
      }
   }
}

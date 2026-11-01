package com.xiaohe66.mc.meteor.lotus.util;

import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.xiaohe66.mc.meteor.lotus.modules.clearup.ClearUpMapping;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Stream;
import java.util.Set;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class ConfigUtils {
   private static final Logger LOGGER = LoggerFactory.getLogger(ConfigUtils.class);
   private static final Gson GSON = new Gson();

   private ConfigUtils() {
   }

   public static Path resolveConfigPath(String path) {
      return Const.LOTUS_DIR.resolve(path);
   }

   public static Map<String, List<String>> readConfig(String path) {
      if (path != null && !path.isBlank()) {
         Path var1 = resolveConfigPath(path);
         if (!Files.exists(var1)) {
            return null;
         }

         try {
            String var2 = Files.readString(var1);
            JsonObject var3 = GSON.fromJson(var2, JsonObject.class);
            if (var3 == null) {
               return null;
            }

            Map var4 = new LinkedHashMap();

            for (String var6 : var3.keySet()) {
               List var7 = new ArrayList();
               JsonElement var8 = var3.get(var6);
               if (var8 != null && var8.isJsonArray()) {
                  for (JsonElement var10 : var8.getAsJsonArray()) {
                     var7.add(var10.getAsString());
                  }
               }

               var4.put(var6, var7);
            }

            return var4;
         } catch (Exception var11) {
            LOGGER.error("读取配置文件失败: {}", var1, var11);
            return null;
         }
      } else {
         return null;
      }
   }

   public static Map<Item, ClearUpMapping> loadMappings(String path) {
      Map var1 = new HashMap();
      Map<String, List<String>> var2 = readConfig(path);
      if (var2 == null) {
         ChatUtils.warning("散装物品配置加载失败, 请检查文件: " + resolveConfigPath(path));
         return var1;
      }

      for (Entry<String, List<String>> var4 : var2.entrySet()) {
         Item var5 = parseItem((String)var4.getKey());
         if (var5 == null) {
            ChatUtils.warning("无法识别的目标物品: " + (String)var4.getKey());
         } else {
            Set var6 = new HashSet();

            for (String var8 : (List<String>)var4.getValue()) {
               Item var9 = parseItem(var8);
               if (var9 == null) {
                  ChatUtils.warning("无法识别的关联物品: " + var8);
               } else {
                  var6.add(var9);
               }
            }

            var1.put(var5, new ClearUpMapping(var5, var6, true));
         }
      }

      return var1;
   }

   public static void saveMappings(String path, Map<Item, ClearUpMapping> mappings) {
      Map var2 = new LinkedHashMap();

      for (ClearUpMapping var4 : mappings.values()) {
         String var5 = Registries.ITEM.getId(var4.getTargetItem()).getPath();
         List var6 = var4.getRelatedItems().stream().map(Registries.ITEM::getId).map(Identifier::toShortString).toList();
         var2.put(var5, var6);
      }

      String var8 = GSON.toJson(var2);
      Path var9 = resolveConfigPath(path);
      Path var10 = var9.getParent();

      try {
         if (var10 != null && !Files.exists(var10)) {
            Files.createDirectories(var10);
         }

         if (!Files.exists(var9)) {
            Files.createFile(var9);
         }

         Files.writeString(var9, var8, StandardOpenOption.TRUNCATE_EXISTING);
         ChatUtils.warning("写入成功 : %s", var9);
      } catch (IOException var7) {
         ChatUtils.error("写入失败 : %s", var9);
      }
   }

   public static String[] listConfigFiles() {
      Path var0 = Const.LOTUS_DIR.resolve("warehouse");
      if (!Files.isDirectory(var0)) {
         return new String[]{"none"};
      }

      List<String> var1 = new ArrayList<>();

      try (Stream<Path> var2 = Files.list(var0)) {
         var2.filter(var0x -> Files.isRegularFile(var0x))
            .filter(var0x -> var0x.getFileName().toString().endsWith(".json"))
            .filter(ConfigUtils::isValidConfig)
            .forEach(var1x -> var1.add(var1x.getFileName().toString()));
      } catch (IOException var7) {
         LOGGER.error("读取 warehouse 文件夹失败", var7);
         return new String[0];
      }

      var1.sort(String::compareTo);
      return var1.toArray(new String[0]);
   }

   private static boolean isValidConfig(Path path) {
      try {
         String var1 = Files.readString(path);
         JsonObject var2 = GSON.fromJson(var1, JsonObject.class);
         return var2 != null;
      } catch (Exception var3) {
         return false;
      }
   }

   private static Item parseItem(String id) {
      Identifier var1 = Identifier.tryParse(id);
      if (var1 == null) {
         return null;
      }

      Item var2 = (Item)Registries.ITEM.get(var1);
      return var2 == Items.AIR ? null : var2;
   }
}

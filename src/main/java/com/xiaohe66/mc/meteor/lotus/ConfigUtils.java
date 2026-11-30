package com.xiaohe66.mc.meteor.lotus;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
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
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ConfigUtils {
   private static final Logger LOGGER = LoggerFactory.getLogger(ConfigUtils.class);
   private static final Gson GSON = new Gson();

   private ConfigUtils() {
   }

   public static Path a(String text) {
      return Const.path.resolve(text);
   }

   public static Map<String, List<String>> b(String text) {
      if (text != null && !text.isBlank()) {
         Path path = a(text);
         if (!Files.exists(path)) {
            return null;
         } else {
            try {
               String fileContents = Files.readString(path);
               JsonObject jsonObject = (JsonObject)GSON.fromJson(fileContents, JsonObject.class);
               if (jsonObject == null) {
                  return null;
               } else {
                  LinkedHashMap linkedHashMap = new LinkedHashMap();

                  for (String text2 : jsonObject.keySet()) {
                     ArrayList items = new ArrayList();
                     JsonElement jsonElement = jsonObject.get(text2);
                     if (jsonElement != null && jsonElement.isJsonArray()) {
                        for (JsonElement jsonElement2 : jsonElement.getAsJsonArray()) {
                           items.add(jsonElement2.getAsString());
                        }
                     }

                     linkedHashMap.put(text2, items);
                  }

                  return linkedHashMap;
               }
            } catch (Exception exception) {
               LOGGER.error("读取配置文件失败: {}", path, exception);
               return null;
            }
         }
      } else {
         return null;
      }
   }

   public static Map<Item, ClearUpMapping> c(String text) {
      HashMap lookup = new HashMap();
      Map<String, List<String>> textsByText = b(text);
      if (textsByText == null) {
         ChatUtils.warning("散装物品配置加载失败, 请检查文件: " + a(text), new Object[0]);
         return lookup;
      } else {
         for (Entry<String, List<String>> entry : textsByText.entrySet()) {
            Item key = d((String)entry.getKey());
            if (key == null) {
               ChatUtils.warning("无法识别的目标物品: " + (String)entry.getKey(), new Object[0]);
            } else {
               HashSet elements = new HashSet();

               for (String text2 : entry.getValue()) {
                  Item item = d(text2);
                  if (item == null) {
                     ChatUtils.warning("无法识别的关联物品: " + text2, new Object[0]);
                  } else {
                     elements.add(item);
                  }
               }

               lookup.put(key, new ClearUpMapping(key, elements, true));
            }
         }

         return lookup;
      }
   }

   public static void a(String text, Map<Item, ClearUpMapping> clearUpMappingByItem) {
      LinkedHashMap linkedHashMap = new LinkedHashMap();

      for (ClearUpMapping clearUpMapping : clearUpMappingByItem.values()) {
         String path = Registries.ITEM.getId(clearUpMapping.a()).getPath();
         List items = clearUpMapping.b().stream().map(Registries.ITEM::getId).map(Identifier::toShortString).toList();
         linkedHashMap.put(path, items);
      }

      String text2 = GSON.toJson(linkedHashMap);
      Path path2 = a(text);
      Path parentPath = path2.getParent();

      try {
         if (parentPath != null && !Files.exists(parentPath)) {
            Files.createDirectories(parentPath);
         }

         if (!Files.exists(path2)) {
            Files.createFile(path2);
         }

         Files.writeString(path2, text2, StandardOpenOption.TRUNCATE_EXISTING);
         ChatUtils.warning("写入成功 : %s", new Object[]{path2});
      } catch (IOException ioException) {
         ChatUtils.error("写入失败 : %s", new Object[]{path2});
      }
   }

   public static String[] a() {
      Path path = Const.path.resolve("warehouse");
      if (!Files.isDirectory(path)) {
         return new String[]{"none"};
      } else {
         ArrayList<String> texts = new ArrayList<>();

         try (Stream<Path> pathList = Files.list(path)) {
            pathList.filter(path2 -> Files.isRegularFile(path2))
               .filter(path3 -> path3.getFileName().toString().endsWith(".json"))
               .filter(ConfigUtils::a)
               .forEach(path4 -> texts.add(path4.getFileName().toString()));
         } catch (IOException ioException) {
            LOGGER.error("读取 warehouse 文件夹失败", ioException);
            return new String[0];
         }

         texts.sort(String::compareTo);
         return texts.toArray(new String[0]);
      }
   }

   private static boolean a(Path path) {
      try {
         String fileContents = Files.readString(path);
         JsonObject jsonObject = (JsonObject)GSON.fromJson(fileContents, JsonObject.class);
         return jsonObject != null;
      } catch (Exception exception) {
         return false;
      }
   }

   private static Item d(String text) {
      Identifier identifier = Identifier.tryParse(text);
      if (identifier == null) {
         return null;
      } else {
         Item item = (Item)Registries.ITEM.get(identifier);
         return item == Items.AIR ? null : item;
      }
   }
}

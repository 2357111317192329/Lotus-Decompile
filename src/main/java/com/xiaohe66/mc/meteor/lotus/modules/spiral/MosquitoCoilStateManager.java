package com.xiaohe66.mc.meteor.lotus.modules.spiral;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.xiaohe66.mc.meteor.lotus.util.Const;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class MosquitoCoilStateManager {
   private static final Logger log = LoggerFactory.getLogger(MosquitoCoilStateManager.class);
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

   public MosquitoCoilStateManager() {
   }

   public static void save(String serverIdentifier, String dimensionId, MosquitoCoilData data) {
      if (data != null && serverIdentifier != null && !serverIdentifier.isBlank() && dimensionId != null && !dimensionId.isBlank()) {
         try {
            Path var3 = getSaveDir(serverIdentifier);
            Files.createDirectories(var3);
            Path var4 = var3.resolve(sanitizeFileName(dimensionId) + ".json");
            Files.writeString(var4, GSON.toJson(data));
         } catch (IOException var5) {
            log.error("保存蚊香扫图状态失败", var5);
         }
      }
   }

   public static MosquitoCoilData load(String serverIdentifier, String dimensionId) {
      if (serverIdentifier != null && !serverIdentifier.isBlank() && dimensionId != null && !dimensionId.isBlank()) {
         try {
            Path var2 = getSaveDir(serverIdentifier).resolve(sanitizeFileName(dimensionId) + ".json");
            if (!Files.exists(var2)) {
               return null;
            }

            String var3 = Files.readString(var2);
            return GSON.fromJson(var3, MosquitoCoilData.class);
         } catch (IOException var4) {
            log.error("加载蚊香扫图状态失败", var4);
            return null;
         }
      } else {
         return null;
      }
   }

   public static void delete(String serverIdentifier, String dimensionId) {
      if (serverIdentifier != null && !serverIdentifier.isBlank() && dimensionId != null && !dimensionId.isBlank()) {
         try {
            Path var2 = getSaveDir(serverIdentifier).resolve(sanitizeFileName(dimensionId) + ".json");
            Files.deleteIfExists(var2);
         } catch (IOException var3) {
            log.error("删除蚊香扫图状态失败", var3);
         }
      }
   }

   private static Path getSaveDir(String serverIdentifier) {
      String var1 = serverIdentifier.replaceAll("[\\\\/:*?\"<>|]", "_");
      return Const.LOTUS_DIR.resolve("search").resolve(var1);
   }

   private static String sanitizeFileName(String name) {
      return name.replaceAll("[\\\\/:*?\"<>|]", "_");
   }
}

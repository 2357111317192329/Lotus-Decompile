package com.xiaohe66.mc.meteor.lotus;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MosquitoCoilStateManager {
   private static final Logger LOGGER = LoggerFactory.getLogger(MosquitoCoilStateManager.class);
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

   public static void a(String text, String text2, MosquitoCoilData mosquitoCoilData) {
      if (mosquitoCoilData != null && text != null && !text.isBlank() && text2 != null && !text2.isBlank()) {
         try {
            Path path = a(text);
            Files.createDirectories(path);
            Path path2 = path.resolve(b(text2) + ".json");
            Files.writeString(path2, GSON.toJson(mosquitoCoilData));
         } catch (IOException ioException) {
            LOGGER.error("保存蚊香扫图状态失败", ioException);
         }
      }
   }

   public static MosquitoCoilData a(String text, String text2) {
      if (text != null && !text.isBlank() && text2 != null && !text2.isBlank()) {
         try {
            Path path = a(text).resolve(b(text2) + ".json");
            if (!Files.exists(path)) {
               return null;
            } else {
               String fileContents = Files.readString(path);
               return (MosquitoCoilData)GSON.fromJson(fileContents, MosquitoCoilData.class);
            }
         } catch (IOException ioException) {
            LOGGER.error("加载蚊香扫图状态失败", ioException);
            return null;
         }
      } else {
         return null;
      }
   }

   public static void b(String text, String text2) {
      if (text != null && !text.isBlank() && text2 != null && !text2.isBlank()) {
         try {
            Path path = a(text).resolve(b(text2) + ".json");
            Files.deleteIfExists(path);
         } catch (IOException ioException) {
            LOGGER.error("删除蚊香扫图状态失败", ioException);
         }
      }
   }

   private static Path a(String text) {
      String text2 = text.replaceAll("[\\\\/:*?\"<>|]", "_");
      return Const.path.resolve("search").resolve(text2);
   }

   private static String b(String text) {
      return text.replaceAll("[\\\\/:*?\"<>|]", "_");
   }
}

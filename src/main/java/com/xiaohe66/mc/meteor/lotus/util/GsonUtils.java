package com.xiaohe66.mc.meteor.lotus.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.lang.reflect.Type;


public class GsonUtils {
   public static final Gson GSON;

   private GsonUtils() {
   }

   public static String toJson(Object object) {
      return GSON.toJson(object);
   }

   public static JsonObject parseObject(String json) {
      return JsonParser.parseString(json).getAsJsonObject();
   }

   public static JsonArray parseArray(String json) {
      return JsonParser.parseString(json).getAsJsonArray();
   }

   public static <T> T fromJson(String json, Class<T> clazz) {
      return GSON.fromJson(json, clazz);
   }

   public static <T> T fromJson(String var0, Type var1) {
      return GSON.fromJson(var0, var1);
   }

   static {
      GsonBuilder var0 = new GsonBuilder();
      GSON = var0.create();
   }
}

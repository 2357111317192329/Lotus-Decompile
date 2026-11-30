package com.xiaohe66.mc.meteor.lotus;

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

   public static String a(Object value) {
      return GSON.toJson(value);
   }

   public static JsonObject a(String text) {
      return JsonParser.parseString(text).getAsJsonObject();
   }

   public static JsonArray b(String text) {
      return JsonParser.parseString(text).getAsJsonArray();
   }

   public static <T> T a(String text, Class<T> value) {
      return (T)GSON.fromJson(text, value);
   }

   public static <T> T a(String text, Type type) {
      return (T)GSON.fromJson(text, type);
   }

   static {
      GsonBuilder gsonBuilder = new GsonBuilder();
      GSON = gsonBuilder.create();
   }
}

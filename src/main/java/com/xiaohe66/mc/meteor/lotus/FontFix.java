package com.xiaohe66.mc.meteor.lotus;

import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.TextureFormat;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;
import meteordevelopment.meteorclient.renderer.MeshBuilder;
import meteordevelopment.meteorclient.renderer.Texture;
import meteordevelopment.meteorclient.utils.render.color.Color;
import org.lwjgl.BufferUtils;
import org.lwjgl.stb.STBTTFontinfo;
import org.lwjgl.stb.STBTTPackContext;
import org.lwjgl.stb.STBTTPackRange;
import org.lwjgl.stb.STBTTPackedchar;
import org.lwjgl.stb.STBTruetype;
import org.lwjgl.stb.STBTTPackedchar.Buffer;
import org.lwjgl.system.MemoryStack;

public class FontFix {
   public final Texture texture;
   private final int b;
   private final float c;
   private final float d;
   private final Int2ObjectOpenHashMap<FontGlyphMetrics> int2ObjectOpenHashMap = new Int2ObjectOpenHashMap();
   private static final int f = 2048;
   private final ByteBuffer byteBuffer;
   private final STBTTFontinfo sTBTTFontinfo;
   private final ByteBuffer byteBuffer2;
   private final STBTTPackContext sTBTTPackContext;
   private long k = 0L;
   private int l = 0;
   private final int m = 7;

   public FontFix(ByteBuffer byteBuffer, int number) {
      this.byteBuffer = byteBuffer;
      this.b = number;
      this.sTBTTFontinfo = STBTTFontinfo.create();
      STBTruetype.stbtt_InitFont(this.sTBTTFontinfo, byteBuffer);
      this.byteBuffer2 = BufferUtils.createByteBuffer(4194304);
      this.sTBTTPackContext = STBTTPackContext.create();
      STBTruetype.stbtt_PackBegin(this.sTBTTPackContext, this.byteBuffer2, 2048, 2048, 0, 1);
      this.texture = new Texture(2048, 2048, TextureFormat.RED8, FilterMode.LINEAR, FilterMode.LINEAR);
      this.c = STBTruetype.stbtt_ScaleForPixelHeight(this.sTBTTFontinfo, number);
      MemoryStack memoryStack = MemoryStack.stackPush();

      try {
         IntBuffer intBuffer = memoryStack.mallocInt(1);
         STBTruetype.stbtt_GetFontVMetrics(this.sTBTTFontinfo, intBuffer, null, null);
         this.d = intBuffer.get(0);
      } catch (Throwable error) {
         if (memoryStack != null) {
            try {
               memoryStack.close();
            } catch (Throwable error2) {
               error.addSuppressed(error2);
            }
         }

         throw error;
      }

      if (memoryStack != null) {
         memoryStack.close();
      }

      this.b();
   }

   private void b() {
      Buffer buffer = STBTTPackedchar.create(128);
      org.lwjgl.stb.STBTTPackRange.Buffer buffer2 = STBTTPackRange.create(1);
      buffer2.put(STBTTPackRange.create().set(this.b, 32, null, 128, buffer, (byte)2, (byte)2));
      buffer2.flip();
      STBTruetype.stbtt_PackFontRanges(this.sTBTTPackContext, this.byteBuffer, 0, buffer2);

      for (int index = 0; index < buffer.capacity(); index++) {
         STBTTPackedchar sTBTTPackedchar = (STBTTPackedchar)buffer.get(index);
         this.a(index + 32, sTBTTPackedchar);
      }

      this.texture.upload(this.byteBuffer2);
   }

   private void a(List<Integer> numbers) {
      if (System.currentTimeMillis() - this.k > 100L) {
         this.k = System.currentTimeMillis();
         this.l = 0;
      }

      if (this.l < 7) {
         for (Integer number : numbers) {
            this.a(number);
         }

         this.texture.upload(this.byteBuffer2);
         this.l++;
      }
   }

   private void a(int number) {
      if (!this.int2ObjectOpenHashMap.containsKey(number)) {
         Buffer buffer = STBTTPackedchar.create(1);
         org.lwjgl.stb.STBTTPackRange.Buffer buffer2 = STBTTPackRange.create(1);
         buffer2.put(STBTTPackRange.create().set(this.b, number, null, 1, buffer, (byte)2, (byte)2));
         buffer2.flip();
         STBTruetype.stbtt_PackFontRanges(this.sTBTTPackContext, this.byteBuffer, 0, buffer2);
         STBTTPackedchar sTBTTPackedchar = (STBTTPackedchar)buffer.get(0);
         this.a(number, sTBTTPackedchar);
      }
   }

   private void a(int number, STBTTPackedchar sTBTTPackedchar) {
      float floatValue = 4.8828125E-4F;
      float floatValue2 = 4.8828125E-4F;
      this.int2ObjectOpenHashMap
         .put(
            number,
            new FontGlyphMetrics(
               sTBTTPackedchar.xoff(), sTBTTPackedchar.yoff(), sTBTTPackedchar.xoff2(), sTBTTPackedchar.yoff2(), sTBTTPackedchar.x0() * floatValue, sTBTTPackedchar.y0() * floatValue2, sTBTTPackedchar.x1() * floatValue, sTBTTPackedchar.y1() * floatValue2, sTBTTPackedchar.xadvance()
            )
         );
   }

   public double a(String text, int number) {
      double total = 0.0;
      if (this.a(text)) {
         return total;
      } else {
         for (int index = 0; index < number; index++) {
            char character = text.charAt(index);
            FontGlyphMetrics fontGlyphMetrics = (FontGlyphMetrics)this.int2ObjectOpenHashMap.get(character);
            if (fontGlyphMetrics != null) {
               total += fontGlyphMetrics.xAdvance();
            }
         }

         return total;
      }
   }

   public int a() {
      return this.b;
   }

   private boolean a(String text) {
      boolean condition = false;
      ArrayList items = null;

      for (int index = 0; index < text.length(); index++) {
         char character = text.charAt(index);
         FontGlyphMetrics fontGlyphMetrics = (FontGlyphMetrics)this.int2ObjectOpenHashMap.get(character);
         if (fontGlyphMetrics == null) {
            if (items == null) {
               items = new ArrayList();
            }

            items.add(Integer.valueOf(character));
            condition = true;
         }
      }

      if (items != null) {
         this.a(items);
      }

      return condition;
   }

   public double a(MeshBuilder meshBuilder, String text, double total, double total2, Color color, double decimalValue) {
      if (this.a(text)) {
         return total;
      } else {
         total2 += this.d * this.c * decimalValue;
         int length = text.length();
         meshBuilder.ensureCapacity(length * 4, length * 6);

         for (int index = 0; index < length; index++) {
            char character = text.charAt(index);
            FontGlyphMetrics fontGlyphMetrics = (FontGlyphMetrics)this.int2ObjectOpenHashMap.get(character);
            if (fontGlyphMetrics != null) {
               meshBuilder.quad(
                  meshBuilder.vec2(total + fontGlyphMetrics.x0() * decimalValue, total2 + fontGlyphMetrics.y0() * decimalValue).vec2(fontGlyphMetrics.u0(), fontGlyphMetrics.v0()).color(color).next(),
                  meshBuilder.vec2(total + fontGlyphMetrics.x0() * decimalValue, total2 + fontGlyphMetrics.y1() * decimalValue).vec2(fontGlyphMetrics.u0(), fontGlyphMetrics.v1()).color(color).next(),
                  meshBuilder.vec2(total + fontGlyphMetrics.x1() * decimalValue, total2 + fontGlyphMetrics.y1() * decimalValue).vec2(fontGlyphMetrics.u1(), fontGlyphMetrics.v1()).color(color).next(),
                  meshBuilder.vec2(total + fontGlyphMetrics.x1() * decimalValue, total2 + fontGlyphMetrics.y0() * decimalValue).vec2(fontGlyphMetrics.u1(), fontGlyphMetrics.v0()).color(color).next()
               );
               total += fontGlyphMetrics.xAdvance() * decimalValue;
            }
         }

         return total;
      }
   }
}

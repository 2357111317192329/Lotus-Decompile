package com.xiaohe66.mc.meteor.lotus.util;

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
   private final int fontSize;
   private final float scale;
   private final float ascent;
   private final Int2ObjectOpenHashMap<FontFix.GlyphQuad> glyphs = new Int2ObjectOpenHashMap<>();
   private static final int ATLAS_SIZE = 2048;
   private final ByteBuffer fontBuffer;
   private final STBTTFontinfo fontInfo;
   private final ByteBuffer bitmap;
   private final STBTTPackContext packContext;
   private long lastPackTime = 0L;
   private int packCount = 0;
   private final int MAX_PACKS = 7;

   public FontFix(ByteBuffer fontBuffer, int fontSize) {
      this.fontBuffer = fontBuffer;
      this.fontSize = fontSize;
      this.fontInfo = STBTTFontinfo.create();
      STBTruetype.stbtt_InitFont(this.fontInfo, fontBuffer);
      this.bitmap = BufferUtils.createByteBuffer(4194304);
      this.packContext = STBTTPackContext.create();
      STBTruetype.stbtt_PackBegin(this.packContext, this.bitmap, 2048, 2048, 0, 1);
      this.texture = new Texture(2048, 2048, TextureFormat.RED8, FilterMode.LINEAR, FilterMode.LINEAR);
      this.scale = STBTruetype.stbtt_ScaleForPixelHeight(this.fontInfo, fontSize);

      try (MemoryStack var3 = MemoryStack.stackPush()) {
         IntBuffer var4 = var3.mallocInt(1);
         STBTruetype.stbtt_GetFontVMetrics(this.fontInfo, var4, null, null);
         this.ascent = var4.get(0);
      }

      this.packInitialGlyphs();
   }

   private void packInitialGlyphs() {
      Buffer var1 = STBTTPackedchar.create(128);
      org.lwjgl.stb.STBTTPackRange.Buffer var2 = STBTTPackRange.create(1);
      var2.put(STBTTPackRange.create().set(this.fontSize, 32, null, 128, var1, (byte)2, (byte)2));
      var2.flip();
      STBTruetype.stbtt_PackFontRanges(this.packContext, this.fontBuffer, 0, var2);

      for (int var3 = 0; var3 < var1.capacity(); var3++) {
         STBTTPackedchar var4 = var1.get(var3);
         this.putGlyphQuad(var3 + 32, var4);
      }

      this.texture.upload(this.bitmap);
   }

   private void addGlyphs(List<Integer> codepoints) {
      if (System.currentTimeMillis() - this.lastPackTime > 100L) {
         this.lastPackTime = System.currentTimeMillis();
         this.packCount = 0;
      }

      if (this.packCount < 7) {
         for (Integer var3 : codepoints) {
            this.addGlyph(var3);
         }

         this.texture.upload(this.bitmap);
         this.packCount++;
      }
   }

   private void addGlyph(int codepoint) {
      if (!this.glyphs.containsKey(codepoint)) {
         Buffer var2 = STBTTPackedchar.create(1);
         org.lwjgl.stb.STBTTPackRange.Buffer var3 = STBTTPackRange.create(1);
         var3.put(STBTTPackRange.create().set(this.fontSize, codepoint, null, 1, var2, (byte)2, (byte)2));
         var3.flip();
         STBTruetype.stbtt_PackFontRanges(this.packContext, this.fontBuffer, 0, var3);
         STBTTPackedchar var4 = var2.get(0);
         this.putGlyphQuad(codepoint, var4);
      }
   }

   private void putGlyphQuad(int codepoint, STBTTPackedchar packedChar) {
      float var3 = 4.8828125E-4F;
      float var4 = 4.8828125E-4F;
      this.glyphs
         .put(
            codepoint,
            new FontFix.GlyphQuad(
               packedChar.xoff(),
               packedChar.yoff(),
               packedChar.xoff2(),
               packedChar.yoff2(),
               packedChar.x0() * var3,
               packedChar.y0() * var4,
               packedChar.x1() * var3,
               packedChar.y1() * var4,
               packedChar.xadvance()
            )
         );
   }

   public double getWidth(String text, int length) {
      double var3 = 0.0;
      if (this.ensureGlyphs(text)) {
         return var3;
      }

      for (int var5 = 0; var5 < length; var5++) {
         char var6 = text.charAt(var5);
         FontFix.GlyphQuad var7 = this.glyphs.get(var6);
         if (var7 != null) {
            var3 += var7.xAdvance;
         }
      }

      return var3;
   }

   public int getFontSize() {
      return this.fontSize;
   }

   private boolean ensureGlyphs(String text) {
      boolean var2 = false;
      List var3 = null;

      for (int var4 = 0; var4 < text.length(); var4++) {
         char var5 = text.charAt(var4);
         FontFix.GlyphQuad var6 = this.glyphs.get(var5);
         if (var6 == null) {
            if (var3 == null) {
               var3 = new ArrayList();
            }

            var3.add(Integer.valueOf(var5));
            var2 = true;
         }
      }

      if (var3 != null) {
         this.addGlyphs(var3);
      }

      return var2;
   }

   public double render(MeshBuilder meshBuilder, String text, double x, double y, Color color, double scale) {
      if (this.ensureGlyphs(text)) {
         return x;
      }

      y += this.ascent * this.scale * scale;
      int var10 = text.length();
      meshBuilder.ensureCapacity(var10 * 4, var10 * 6);

      for (int var11 = 0; var11 < var10; var11++) {
         char var12 = text.charAt(var11);
         FontFix.GlyphQuad var13 = this.glyphs.get(var12);
         if (var13 != null) {
            meshBuilder.quad(
               meshBuilder.vec2(x + var13.x0 * scale, y + var13.y0 * scale).vec2(var13.u0, var13.v0).color(color).next(),
               meshBuilder.vec2(x + var13.x0 * scale, y + var13.y1 * scale).vec2(var13.u0, var13.v1).color(color).next(),
               meshBuilder.vec2(x + var13.x1 * scale, y + var13.y1 * scale).vec2(var13.u1, var13.v1).color(color).next(),
               meshBuilder.vec2(x + var13.x1 * scale, y + var13.y0 * scale).vec2(var13.u1, var13.v0).color(color).next()
            );
            x += var13.xAdvance * scale;
         }
      }

      return x;
   }

   record GlyphQuad(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, float xAdvance) {
   }
}

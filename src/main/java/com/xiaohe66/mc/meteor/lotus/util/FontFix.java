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
    private static final int ATLAS_SIZE = 2048;

    public final Texture texture;

    private final int fontSize;

    private final float scale;

    private final float ascent;

    private final Int2ObjectOpenHashMap<FontGlyphMetrics> glyphs = new Int2ObjectOpenHashMap<>();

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

        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer ascentBuffer = stack.mallocInt(1);
            STBTruetype.stbtt_GetFontVMetrics(this.fontInfo, ascentBuffer, null, null);
            this.ascent = ascentBuffer.get(0);
        }

        this.packInitialGlyphs();
    }

    private void packInitialGlyphs() {
        Buffer packedChars = STBTTPackedchar.create(128);
        STBTTPackRange.Buffer packRange = STBTTPackRange.create(1);
        packRange.put(STBTTPackRange.create().set(this.fontSize, 32, null, 128, packedChars, (byte) 2, (byte) 2));
        packRange.flip();
        STBTruetype.stbtt_PackFontRanges(this.packContext, this.fontBuffer, 0, packRange);

        for (int index = 0; index < packedChars.capacity(); index++) {
            STBTTPackedchar packedChar = packedChars.get(index);
            this.putGlyphQuad(index + 32, packedChar);
        }

        this.texture.upload(this.bitmap);
    }

    private void addGlyphs(List<Integer> codepoints) {
        if (System.currentTimeMillis() - this.lastPackTime > 100L) {
            this.lastPackTime = System.currentTimeMillis();
            this.packCount = 0;
        }

        if (this.packCount < this.MAX_PACKS) {
            for (Integer codepoint : codepoints) {
                this.addGlyph(codepoint);
            }

            this.texture.upload(this.bitmap);
            this.packCount++;
        }
    }

    private void addGlyph(int codepoint) {
        if (!this.glyphs.containsKey(codepoint)) {
            Buffer packedChars = STBTTPackedchar.create(1);
            STBTTPackRange.Buffer packRange = STBTTPackRange.create(1);
            packRange.put(STBTTPackRange.create().set(this.fontSize, codepoint, null, 1, packedChars, (byte) 2, (byte) 2));
            packRange.flip();
            STBTruetype.stbtt_PackFontRanges(this.packContext, this.fontBuffer, 0, packRange);
            STBTTPackedchar packedChar = packedChars.get(0);
            this.putGlyphQuad(codepoint, packedChar);
        }
    }

    private void putGlyphQuad(int codepoint, STBTTPackedchar packedChar) {
        float uvScaleX = 4.8828125E-4F;
        float uvScaleY = 4.8828125E-4F;
        this.glyphs
                .put(
                        codepoint,
                        new FontGlyphMetrics(
                                packedChar.xoff(), packedChar.yoff(), packedChar.xoff2(), packedChar.yoff2(), packedChar.x0() * uvScaleX, packedChar.y0() * uvScaleY, packedChar.x1() * uvScaleX, packedChar.y1() * uvScaleY, packedChar.xadvance()
                        )
                );
    }

    public double getWidth(String text, int length) {
        double width = 0.0;

        if (this.ensureGlyphs(text)) {
            return width;
        } else {
            for (int index = 0; index < length; index++) {
                char character = text.charAt(index);
                FontGlyphMetrics glyph = this.glyphs.get(character);

                if (glyph != null) {
                    width += glyph.advance();
                }
            }

            return width;
        }
    }

    public int getFontSize() {
        return this.fontSize;
    }

    private boolean ensureGlyphs(String text) {
        boolean added = false;
        ArrayList<Integer> missingGlyphs = null;

        for (int index = 0; index < text.length(); index++) {
            char character = text.charAt(index);
            FontGlyphMetrics glyph = this.glyphs.get(character);

            if (glyph == null) {
                if (missingGlyphs == null) {
                    missingGlyphs = new ArrayList<>();
                }

                missingGlyphs.add((int) character);
                added = true;
            }
        }

        if (missingGlyphs != null) {
            this.addGlyphs(missingGlyphs);
        }

        return added;
    }

    public double render(MeshBuilder meshBuilder, String text, double x, double y, Color color, double scale) {
        if (this.ensureGlyphs(text)) {
            return x;
        } else {
            y += this.ascent * this.scale * scale;
            int length = text.length();
            meshBuilder.ensureCapacity(length * 4, length * 6);

            for (int index = 0; index < length; index++) {
                char character = text.charAt(index);
                FontGlyphMetrics glyph = this.glyphs.get(character);

                if (glyph != null) {
                    meshBuilder.quad(
                            meshBuilder.vec2(x + glyph.xoff() * scale, y + glyph.yoff() * scale).vec2(glyph.u0(), glyph.v0()).color(color).next(),
                            meshBuilder.vec2(x + glyph.xoff() * scale, y + glyph.yoff2() * scale).vec2(glyph.u0(), glyph.v1()).color(color).next(),
                            meshBuilder.vec2(x + glyph.xoff2() * scale, y + glyph.yoff2() * scale).vec2(glyph.u1(), glyph.v1()).color(color).next(),
                            meshBuilder.vec2(x + glyph.xoff2() * scale, y + glyph.yoff() * scale).vec2(glyph.u1(), glyph.v0()).color(color).next()
                    );
                    x += glyph.advance() * scale;
                }
            }

            return x;
        }
    }
}

package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.util.FontFix;
import java.io.IOException;
import java.nio.ByteBuffer;
import meteordevelopment.meteorclient.renderer.MeshBuilder;
import meteordevelopment.meteorclient.renderer.MeshRenderer;
import meteordevelopment.meteorclient.renderer.MeteorRenderPipelines;
import meteordevelopment.meteorclient.renderer.text.CustomTextRenderer;
import meteordevelopment.meteorclient.renderer.text.Font;
import meteordevelopment.meteorclient.renderer.text.FontFace;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CustomTextRenderer.class, remap = false)
public abstract class CustomTextRendererMixin {
    @Shadow
    @Final
    private MeshBuilder mesh;
    @Shadow
    private boolean building;
    @Shadow
    private boolean scaleOnly;
    @Shadow
    private double fontScale;
    @Shadow
    private double scale;
    @Shadow
    @Final
    private Font[] fonts;
    @Unique
    private FontFix[] lotus$fixedFonts = new FontFix[5];
    @Unique
    private FontFix lotus$fixedFont;

    @Inject(method = "<init>", at = @At("RETURN"))
    public void onInit(FontFace fontFace, CallbackInfo ci) throws IOException {
        ByteBuffer fontBuffer = fontFace.readToDirectByteBuffer();

        for (int i = 0; i < this.lotus$fixedFonts.length; i++) {
            this.lotus$fixedFonts[i] = new FontFix(fontBuffer, (int)Math.round(27.0 * (i * 0.5 + 1.0)));
        }
    }

    @Overwrite
    public double getWidth(String text, int count, boolean shadow) {
        if (text.isEmpty()) {
            return 0.0;
        }

        FontFix font = this.building ? this.lotus$fixedFont : this.lotus$fixedFonts[0];
        return (font.getWidth(text, count) + (shadow ? 1 : 0)) * this.scale / 1.5;
    }

    @Overwrite
    public double getHeight(boolean shadow) {
        FontFix font = this.building ? this.lotus$fixedFont : this.lotus$fixedFonts[0];
        return (font.getFontSize() + 1 + (shadow ? 1 : 0)) * this.scale / 1.5;
    }

    @Overwrite
    public void begin(double scale, boolean scaleOnly, boolean maxSize) {
        if (this.building) {
            throw new RuntimeException("CustomTextRenderer.begin() called twice");
        }

        if (!scaleOnly) {
            this.mesh.begin();
        }

        if (maxSize) {
            this.lotus$fixedFont = this.lotus$fixedFonts[this.lotus$fixedFonts.length - 1];
        } else {
            double roundedScale = Math.floor(scale * 10.0) / 10.0;
            int index;

            if (roundedScale >= 3.0) {
                index = 5;
            } else if (roundedScale >= 2.5) {
                index = 4;
            } else if (roundedScale >= 2.0) {
                index = 3;
            } else if (roundedScale >= 1.5) {
                index = 2;
            } else {
                index = 1;
            }

            this.lotus$fixedFont = this.lotus$fixedFonts[index - 1];
        }

        this.building = true;
        this.scaleOnly = scaleOnly;
        this.fontScale = this.lotus$fixedFont.getFontSize() / 27.0;
        this.scale = 1.0 + (scale - this.fontScale) / this.fontScale;
    }

    @Overwrite
    public void end() {
        if (!this.building) {
            throw new RuntimeException("CustomTextRenderer.end() called without calling begin()");
        }

        if (!this.scaleOnly) {
            this.mesh.end();
            MeshRenderer.begin()
                .attachments(MinecraftClient.getInstance().getFramebuffer())
                .pipeline(MeteorRenderPipelines.UI_TEXT)
                .mesh(this.mesh)
                .sampler("u_Texture", this.lotus$fixedFont.texture.getGlTextureView(), this.lotus$fixedFont.texture.getSampler())
                .end();
        }

        this.building = false;
        this.scale = 1.0;
    }

    @Overwrite
    public double render(String text, double x, double y, Color color, boolean shadow) {
        boolean wasBuilding = this.building;
        if (!wasBuilding) {
            this.begin(1.0, false, false);
        }

        double width;
        if (shadow) {
            int shadowAlpha = CustomTextRenderer.SHADOW_COLOR.a;
            CustomTextRenderer.SHADOW_COLOR.a = (int)(color.a / 255.0 * shadowAlpha);
            width = this.lotus$fixedFont
                .render(
                    this.mesh,
                    text,
                    x + this.fontScale * this.scale / 1.5,
                    y + this.fontScale * this.scale / 1.5,
                    CustomTextRenderer.SHADOW_COLOR,
                    this.scale / 1.5
                );
            this.lotus$fixedFont.render(this.mesh, text, x, y, color, this.scale / 1.5);
            CustomTextRenderer.SHADOW_COLOR.a = shadowAlpha;
        } else {
            width = this.lotus$fixedFont.render(this.mesh, text, x, y, color, this.scale / 1.5);
        }

        if (!wasBuilding) {
            this.end();
        }

        return width;
    }

    @Overwrite
    public void destroy() {
        for (Font font : this.fonts) {
            if (font != null) {
                font.texture.close();
            }
        }

        for (FontFix fixedFont : this.lotus$fixedFonts) {
            if (fixedFont != null) {
                fixedFont.texture.close();
            }
        }
    }
}

package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.FontFix;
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
   public void onInit(FontFace fontFace, CallbackInfo callbackInfo) throws IOException {
      ByteBuffer byteBuffer = fontFace.readToDirectByteBuffer();

      for (int index = 0; index < this.lotus$fixedFonts.length; index++) {
         this.lotus$fixedFonts[index] = new FontFix(byteBuffer, (int)Math.round(27.0 * (index * 0.5 + 1.0)));
      }
   }

   @Overwrite
   public double getWidth(String text, int number, boolean condition) {
      if (text.isEmpty()) {
         return 0.0;
      } else {
         FontFix fontFix = this.building ? this.lotus$fixedFont : this.lotus$fixedFonts[0];
         return (fontFix.a(text, number) + (condition ? 1 : 0)) * this.scale / 1.5;
      }
   }

   @Overwrite
   public double getHeight(boolean condition) {
      FontFix fontFix = this.building ? this.lotus$fixedFont : this.lotus$fixedFonts[0];
      return (fontFix.a() + 1 + (condition ? 1 : 0)) * this.scale / 1.5;
   }

   @Overwrite
   public void begin(double decimalValue, boolean condition, boolean condition2) {
      if (this.building) {
         throw new RuntimeException("CustomTextRenderer.begin() called twice");
      } else {
         if (!condition) {
            this.mesh.begin();
         }

         if (condition2) {
            this.lotus$fixedFont = this.lotus$fixedFonts[this.lotus$fixedFonts.length - 1];
         } else {
            double decimalValue2 = Math.floor(decimalValue * 10.0) / 10.0;
            byte byteValue;
            if (decimalValue2 >= 3.0) {
               byteValue = 5;
            } else if (decimalValue2 >= 2.5) {
               byteValue = 4;
            } else if (decimalValue2 >= 2.0) {
               byteValue = 3;
            } else if (decimalValue2 >= 1.5) {
               byteValue = 2;
            } else {
               byteValue = 1;
            }

            this.lotus$fixedFont = this.lotus$fixedFonts[byteValue - 1];
         }

         this.building = true;
         this.scaleOnly = condition;
         this.fontScale = this.lotus$fixedFont.a() / 27.0;
         this.scale = 1.0 + (decimalValue - this.fontScale) / this.fontScale;
      }
   }

   @Overwrite
   public void end() {
      if (!this.building) {
         throw new RuntimeException("CustomTextRenderer.end() called without calling begin()");
      } else {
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
   }

   @Overwrite
   public double render(String text, double decimalValue, double decimalValue2, Color color, boolean condition) {
      boolean condition2 = this.building;
      if (!condition2) {
         this.begin(1.0, false, false);
      }

      double decimalValue3;
      if (condition) {
         int number = CustomTextRenderer.SHADOW_COLOR.a;
         CustomTextRenderer.SHADOW_COLOR.a = (int)(color.a / 255.0 * number);
         decimalValue3 = this.lotus$fixedFont
            .a(
               this.mesh,
               text,
               decimalValue + this.fontScale * this.scale / 1.5,
               decimalValue2 + this.fontScale * this.scale / 1.5,
               CustomTextRenderer.SHADOW_COLOR,
               this.scale / 1.5
            );
         this.lotus$fixedFont.a(this.mesh, text, decimalValue, decimalValue2, color, this.scale / 1.5);
         CustomTextRenderer.SHADOW_COLOR.a = number;
      } else {
         decimalValue3 = this.lotus$fixedFont.a(this.mesh, text, decimalValue, decimalValue2, color, this.scale / 1.5);
      }

      if (!condition2) {
         this.end();
      }

      return decimalValue3;
   }

   @Overwrite
   public void destroy() {
      for (Font font : this.fonts) {
         if (font != null) {
            font.texture.close();
         }
      }

      for (FontFix fontFix : this.lotus$fixedFonts) {
         if (fontFix != null) {
            fontFix.texture.close();
         }
      }
   }
}

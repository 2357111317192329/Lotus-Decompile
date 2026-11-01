package com.xiaohe66.mc.meteor.lotus.mixin;

import net.minecraft.client.MinecraftClient;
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

   public CustomTextRendererMixin() {
   }

   @Inject(method = "<init>", at = @At("RETURN"))
   public void onInit(FontFace var1, CallbackInfo var2) throws IOException {
      ByteBuffer var3 = var1.readToDirectByteBuffer();

      for (int var4 = 0; var4 < this.lotus$fixedFonts.length; var4++) {
         this.lotus$fixedFonts[var4] = new FontFix(var3, (int)Math.round(27.0 * (var4 * 0.5 + 1.0)));
      }
   }

   @Overwrite
   public double getWidth(String var1, int var2, boolean var3) {
      if (var1.isEmpty()) {
         return 0.0;
      }

      FontFix var4 = this.building ? this.lotus$fixedFont : this.lotus$fixedFonts[0];
      return (var4.getWidth(var1, var2) + (var3 ? 1 : 0)) * this.scale / 1.5;
   }

   @Overwrite
   public double getHeight(boolean var1) {
      FontFix var2 = this.building ? this.lotus$fixedFont : this.lotus$fixedFonts[0];
      return (var2.getFontSize() + 1 + (var1 ? 1 : 0)) * this.scale / 1.5;
   }

   @Overwrite
   public void begin(double var1, boolean var3, boolean var4) {
      if (this.building) {
         throw new RuntimeException("CustomTextRenderer.begin() called twice");
      }

      if (!var3) {
         this.mesh.begin();
      }

      if (var4) {
         this.lotus$fixedFont = this.lotus$fixedFonts[this.lotus$fixedFonts.length - 1];
      } else {
         double var5 = Math.floor(var1 * 10.0) / 10.0;
         byte var7;
         if (var5 >= 3.0) {
            var7 = 5;
         } else if (var5 >= 2.5) {
            var7 = 4;
         } else if (var5 >= 2.0) {
            var7 = 3;
         } else if (var5 >= 1.5) {
            var7 = 2;
         } else {
            var7 = 1;
         }

         this.lotus$fixedFont = this.lotus$fixedFonts[var7 - 1];
      }

      this.building = true;
      this.scaleOnly = var3;
      this.fontScale = this.lotus$fixedFont.getFontSize() / 27.0;
      this.scale = 1.0 + (var1 - this.fontScale) / this.fontScale;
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
   public double render(String var1, double var2, double var4, Color var6, boolean var7) {
      boolean var8 = this.building;
      if (!var8) {
         this.begin(1.0, false, false);
      }

      double var9;
      if (var7) {
         int var11 = CustomTextRenderer.SHADOW_COLOR.a;
         CustomTextRenderer.SHADOW_COLOR.a = (int)(var6.a / 255.0 * var11);
         var9 = this.lotus$fixedFont
            .render(
               this.mesh,
               var1,
               var2 + this.fontScale * this.scale / 1.5,
               var4 + this.fontScale * this.scale / 1.5,
               CustomTextRenderer.SHADOW_COLOR,
               this.scale / 1.5
            );
         this.lotus$fixedFont.render(this.mesh, var1, var2, var4, var6, this.scale / 1.5);
         CustomTextRenderer.SHADOW_COLOR.a = var11;
      } else {
         var9 = this.lotus$fixedFont.render(this.mesh, var1, var2, var4, var6, this.scale / 1.5);
      }

      if (!var8) {
         this.end();
      }

      return var9;
   }

   @Overwrite
   public void destroy() {
      for (Font var4 : this.fonts) {
         if (var4 != null) {
            var4.texture.close();
         }
      }

      for (FontFix var8 : this.lotus$fixedFonts) {
         if (var8 != null) {
            var8.texture.close();
         }
      }
   }
}

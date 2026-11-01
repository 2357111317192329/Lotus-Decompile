package com.xiaohe66.mc.meteor.lotus.mixin;

import net.minecraft.block.entity.BlockEntity;
import com.xiaohe66.mc.meteor.lotus.event.StorageEspLineEvent;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.renderer.Renderer3D;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.render.StorageESP;
import meteordevelopment.meteorclient.utils.render.color.Color;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(value = StorageESP.class, remap = false)
public abstract class MixinStorageESP {
   @Shadow
   @Final
   private Setting<Boolean> tracers;
   @Unique
   private BlockEntity blockEntity;

   public MixinStorageESP() {
   }

   @Redirect(
      method = "onRender",
      at = @At(
         value = "INVOKE",
         target = "Lmeteordevelopment/meteorclient/renderer/Renderer3D;line(DDDDDDLmeteordevelopment/meteorclient/utils/render/color/Color;)V"
      )
   )
   private void injectInvokeLine(Renderer3D var1, double var2, double var4, double var6, double var8, double var10, double var12, Color var14) {
      if (this.tracers.get() && this.blockEntity != null) {
         StorageEspLineEvent var15 = new StorageEspLineEvent(this.blockEntity);
         MeteorClient.EVENT_BUS.post(var15);
         if (var15.isCancel()) {
            return;
         }
      }

      var1.line(var2, var4, var6, var8, var10, var12, var14, var14);
   }

   @Inject(method = "getBlockEntityColor", at = @At("HEAD"))
   private void injectGetBlockEntityColor(BlockEntity var1, CallbackInfo var2) {
      this.blockEntity = var1;
   }
}

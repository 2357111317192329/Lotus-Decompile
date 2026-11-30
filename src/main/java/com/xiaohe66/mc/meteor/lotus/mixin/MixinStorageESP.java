package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.StorageEspLineEvent;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.renderer.Renderer3D;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.systems.modules.render.StorageESP;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.block.entity.BlockEntity;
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

   @Redirect(
      method = "onRender",
      at = @At(
         value = "INVOKE",
         target = "Lmeteordevelopment/meteorclient/renderer/Renderer3D;line(DDDDDDLmeteordevelopment/meteorclient/utils/render/color/Color;)V"
      )
   )
   private void injectInvokeLine(Renderer3D renderer3D, double decimalValue, double decimalValue2, double decimalValue3, double decimalValue4, double decimalValue5, double decimalValue6, Color color) {
      if ((Boolean)this.tracers.get() && this.blockEntity != null) {
         StorageEspLineEvent event = new StorageEspLineEvent(this.blockEntity);
         MeteorClient.EVENT_BUS.post(event);
         if (event.f()) {
            return;
         }
      }

      renderer3D.line(decimalValue, decimalValue2, decimalValue3, decimalValue4, decimalValue5, decimalValue6, color, color);
   }

   @Inject(method = "getBlockEntityColor", at = @At("HEAD"))
   private void injectGetBlockEntityColor(BlockEntity blockEntity2, CallbackInfo callbackInfo) {
      this.blockEntity = blockEntity2;
   }
}

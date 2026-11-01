package com.xiaohe66.mc.meteor.lotus.mixin;

import net.minecraft.component.ComponentsAccess;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.item.Item;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import com.xiaohe66.mc.meteor.lotus.event.ContainerTooltipTextEvent;
import java.util.function.Consumer;
import meteordevelopment.meteorclient.MeteorClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(ContainerComponent.class)
public abstract class ContainerComponentMixin {
   public ContainerComponentMixin() {
   }

   @Inject(method = "appendTooltip", at = @At("HEAD"), cancellable = true)
   private void onAppendTooltip(Item.TooltipContext var1, Consumer<Text> var2, TooltipType var3, ComponentsAccess var4, CallbackInfo var5) {
      ContainerTooltipTextEvent var6 = ContainerTooltipTextEvent.get();
      MeteorClient.EVENT_BUS.post(var6);
      if (var6.isCancelled()) {
         var5.cancel();
      }
   }
}

package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.ContainerTooltipTextEvent;
import java.util.function.Consumer;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.component.ComponentsAccess;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.item.Item.TooltipContext;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ContainerComponent.class)
public abstract class ContainerComponentMixin {
   @Inject(method = "appendTooltip", at = @At("HEAD"), cancellable = true)
   private void onAppendTooltip(TooltipContext tooltipContext, Consumer<Text> consumer, TooltipType tooltipType, ComponentsAccess componentsAccess, CallbackInfo callbackInfo) {
      ContainerTooltipTextEvent event = ContainerTooltipTextEvent.a();
      MeteorClient.EVENT_BUS.post(event);
      if (event.g()) {
         callbackInfo.cancel();
      }
   }
}

package com.xiaohe66.mc.meteor.lotus.mixin;

import com.xiaohe66.mc.meteor.lotus.DrawMouseoverTooltipEvent;
import com.xiaohe66.mc.meteor.lotus.HandledScreenRenderEvent;
import com.xiaohe66.mc.meteor.lotus.IsPointOverSlotEvent;
import com.xiaohe66.mc.meteor.lotus.MouseClickEvent;
import com.xiaohe66.mc.meteor.lotus.MouseDragEvent;
import com.xiaohe66.mc.meteor.lotus.MouseReleaseEvent;
import com.xiaohe66.mc.meteor.lotus.MouseScrollEvent;
import com.xiaohe66.mc.meteor.lotus.ScreenCloseEvent;
import meteordevelopment.meteorclient.MeteorClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.ScreenHandlerProvider;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HandledScreen.class)
public abstract class HandledScreenMixin<T extends ScreenHandler> implements ScreenHandlerProvider<T> {
   @Shadow
   protected int x;
   @Shadow
   protected int y;

   @Inject(
      method = "renderMain",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/client/gui/screen/ingame/HandledScreen;drawSlots(Lnet/minecraft/client/gui/DrawContext;II)V",
         shift = Shift.AFTER
      )
   )
   private void onRender(DrawContext drawContext, int number, int number2, float floatValue, CallbackInfo callbackInfo) {
      HandledScreen handledScreen = (HandledScreen)(Object)this;
      Slot slot = null;

      for (Slot slot2 : handledScreen.getScreenHandler().slots) {
         if (number >= this.x + slot2.x - 1 && number < this.x + slot2.x + 17 && number2 >= this.y + slot2.y - 1 && number2 < this.y + slot2.y + 17) {
            slot = slot2;
            break;
         }
      }

      MeteorClient.EVENT_BUS.post(HandledScreenRenderEvent.a(drawContext, handledScreen.getTextRenderer(), number, number2, slot));
   }

   @Inject(method = "isPointOverSlot", at = @At("HEAD"), cancellable = true)
   private void onIsPointOverSlot(Slot slot, double decimalValue, double decimalValue2, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
      IsPointOverSlotEvent event = IsPointOverSlotEvent.a(slot, decimalValue, decimalValue2);
      MeteorClient.EVENT_BUS.post(event);
      if (event.g()) {
         callbackInfoReturnable.setReturnValue(event.d());
      }
   }

   @Inject(method = "drawMouseoverTooltip", at = @At("HEAD"), cancellable = true)
   private void onDrawMouseoverTooltip(DrawContext drawContext, int number, int number2, CallbackInfo callbackInfo) {
      DrawMouseoverTooltipEvent event = DrawMouseoverTooltipEvent.a(drawContext, number, number2);
      MeteorClient.EVENT_BUS.post(event);
      if (event.g()) {
         callbackInfo.cancel();
      }
   }

   @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
   private void onMouseScrolled(double decimalValue, double decimalValue2, double decimalValue3, double decimalValue4, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
      MouseScrollEvent event = MouseScrollEvent.a(decimalValue, decimalValue2, decimalValue4, this.x, this.y);
      MeteorClient.EVENT_BUS.post(event);
      if (event.isCancelled()) {
         callbackInfoReturnable.setReturnValue(true);
         callbackInfoReturnable.cancel();
      }
   }

   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
   private void onMouseClicked(Click click, boolean condition, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
      MouseClickEvent event = MouseClickEvent.a(click.x(), click.y(), click.button(), condition, this.x, this.y);
      MeteorClient.EVENT_BUS.post(event);
      if (event.isCancelled()) {
         callbackInfoReturnable.setReturnValue(true);
         callbackInfoReturnable.cancel();
      }
   }

   @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
   private void onMouseReleased(Click click, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
      MouseReleaseEvent event = MouseReleaseEvent.a(click.x(), click.y(), click.button(), this.x, this.y);
      MeteorClient.EVENT_BUS.post(event);
      if (event.isCancelled()) {
         callbackInfoReturnable.setReturnValue(true);
         callbackInfoReturnable.cancel();
      }
   }

   @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
   private void onMouseDragged(Click click, double decimalValue, double decimalValue2, CallbackInfoReturnable<Boolean> callbackInfoReturnable) {
      MouseDragEvent event = MouseDragEvent.a(click.x(), click.y(), click.button(), decimalValue, decimalValue2, this.x, this.y);
      MeteorClient.EVENT_BUS.post(event);
      if (event.isCancelled()) {
         callbackInfoReturnable.setReturnValue(true);
         callbackInfoReturnable.cancel();
      }
   }

   @Inject(method = "close", at = @At("HEAD"))
   private void onClose(CallbackInfo callbackInfo) {
      MeteorClient.EVENT_BUS.post(ScreenCloseEvent.a());
   }

   @Inject(method = "removed", at = @At("HEAD"))
   private void onRemoved(CallbackInfo callbackInfo) {
      MeteorClient.EVENT_BUS.post(ScreenCloseEvent.a());
   }
}

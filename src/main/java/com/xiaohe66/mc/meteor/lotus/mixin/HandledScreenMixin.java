package com.xiaohe66.mc.meteor.lotus.mixin;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.ScreenHandlerProvider;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import com.xiaohe66.mc.meteor.lotus.event.DrawMouseoverTooltipEvent;
import com.xiaohe66.mc.meteor.lotus.event.HandledScreenRenderEvent;
import com.xiaohe66.mc.meteor.lotus.event.IsPointOverSlotEvent;
import com.xiaohe66.mc.meteor.lotus.event.MouseClickEvent;
import com.xiaohe66.mc.meteor.lotus.event.MouseDragEvent;
import com.xiaohe66.mc.meteor.lotus.event.MouseReleaseEvent;
import com.xiaohe66.mc.meteor.lotus.event.MouseScrollEvent;
import com.xiaohe66.mc.meteor.lotus.event.ScreenCloseEvent;
import meteordevelopment.meteorclient.MeteorClient;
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

   public HandledScreenMixin() {
   }

   @Inject(
      method = "renderMain",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/ingame/HandledScreen;drawSlots(Lnet/minecraft/client/gui/DrawContext;II)V", shift = Shift.AFTER)
   )
   private void onRender(DrawContext var1, int var2, int var3, float var4, CallbackInfo var5) {
      HandledScreen var6 = (HandledScreen)(Object)this;
      Slot var7 = null;

      for (Slot var9 : var6.getScreenHandler().slots) {
         if (var2 >= this.x + var9.x - 1
            && var2 < this.x + var9.x + 17
            && var3 >= this.y + var9.y - 1
            && var3 < this.y + var9.y + 17) {
            var7 = var9;
            break;
         }
      }

      MeteorClient.EVENT_BUS.post(HandledScreenRenderEvent.get(var1, var6.getTextRenderer(), var2, var3, var7));
   }

   @Inject(method = "isPointOverSlot", at = @At("HEAD"), cancellable = true)
   private void onIsPointOverSlot(Slot var1, double var2, double var4, CallbackInfoReturnable<Boolean> var6) {
      IsPointOverSlotEvent var7 = IsPointOverSlotEvent.get(var1, var2, var4);
      MeteorClient.EVENT_BUS.post(var7);
      if (var7.isCancelled()) {
         var6.setReturnValue(var7.getResult());
      }
   }

   @Inject(method = "drawMouseoverTooltip", at = @At("HEAD"), cancellable = true)
   private void onDrawMouseoverTooltip(DrawContext var1, int var2, int var3, CallbackInfo var4) {
      DrawMouseoverTooltipEvent var5 = DrawMouseoverTooltipEvent.get(var1, var2, var3);
      MeteorClient.EVENT_BUS.post(var5);
      if (var5.isCancelled()) {
         var4.cancel();
      }
   }

   @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
   private void onMouseScrolled(double var1, double var3, double var5, double var7, CallbackInfoReturnable<Boolean> var9) {
      MouseScrollEvent var10 = MouseScrollEvent.get(var1, var3, var7, this.x, this.y);
      MeteorClient.EVENT_BUS.post(var10);
      if (var10.isCancelled()) {
         var9.setReturnValue(true);
         var9.cancel();
      }
   }

   @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
   private void onMouseClicked(Click var1, boolean var2, CallbackInfoReturnable<Boolean> var3) {
      MouseClickEvent var4 = MouseClickEvent.get(var1.x(), var1.y(), var1.button(), var2, this.x, this.y);
      MeteorClient.EVENT_BUS.post(var4);
      if (var4.isCancelled()) {
         var3.setReturnValue(true);
         var3.cancel();
      }
   }

   @Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true)
   private void onMouseReleased(Click var1, CallbackInfoReturnable<Boolean> var2) {
      MouseReleaseEvent var3 = MouseReleaseEvent.get(var1.x(), var1.y(), var1.button(), this.x, this.y);
      MeteorClient.EVENT_BUS.post(var3);
      if (var3.isCancelled()) {
         var2.setReturnValue(true);
         var2.cancel();
      }
   }

   @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
   private void onMouseDragged(Click var1, double var2, double var4, CallbackInfoReturnable<Boolean> var6) {
      MouseDragEvent var7 = MouseDragEvent.get(var1.x(), var1.y(), var1.button(), var2, var4, this.x, this.y);
      MeteorClient.EVENT_BUS.post(var7);
      if (var7.isCancelled()) {
         var6.setReturnValue(true);
         var6.cancel();
      }
   }

   @Inject(method = "close", at = @At("HEAD"))
   private void onClose(CallbackInfo var1) {
      MeteorClient.EVENT_BUS.post(ScreenCloseEvent.get());
   }

   @Inject(method = "removed", at = @At("HEAD"))
   private void onRemoved(CallbackInfo var1) {
      MeteorClient.EVENT_BUS.post(ScreenCloseEvent.get());
   }
}

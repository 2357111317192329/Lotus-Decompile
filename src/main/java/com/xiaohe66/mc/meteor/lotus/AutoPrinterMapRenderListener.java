package com.xiaohe66.mc.meteor.lotus;

import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.math.BlockPos;

class AutoPrinterMapRenderListener {
   // $VF: synthetic field
   final AutoPrinterMap printerModule;

   AutoPrinterMapRenderListener(AutoPrinterMap printerModule) {
      this.printerModule = printerModule;
   }

   @EventHandler
   private void onRenderWorld(Render3DEvent event) {
      if ((Boolean)this.printerModule.renderMapRegion.get() && AutoPrinterMap.a(this.printerModule).player != null && AutoPrinterMap.b(this.printerModule).world != null) {
         BlockPos blockPos = AutoPrinterMap.c(this.printerModule).player.getBlockPos();
         int regionCoordinate = Math.floorDiv(blockPos.getX() + 64, 128) * 128 - 64;
         int regionCoordinate2 = Math.floorDiv(blockPos.getZ() + 64, 128) * 128 - 64;
         int y = blockPos.getY();
         event.renderer.box(regionCoordinate, y, regionCoordinate2, regionCoordinate + 128, y + 2, regionCoordinate2 + 128, AutoPrinterMap.REGION_FILL_COLOR, AutoPrinterMap.REGION_OUTLINE_COLOR, ShapeMode.Both, 2);
      }
   }
}

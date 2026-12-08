package com.xiaohe66.mc.meteor.lotus.modules;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.math.BlockPos;

/**
 * 渲染 AutoPrinterMap 当前所在地图画区块(128x128)的边框与填充。
 *
 * <p>仅当 {@link AutoPrinterMap#renderMapRegion} 开启时渲染; 该开关不受模块启停影响,
 * 以便模块关闭后仍能对照区块位置排查问题。
 */
class AutoPrinterMapRenderListener {
    private final AutoPrinterMap printerModule;

    AutoPrinterMapRenderListener(AutoPrinterMap printerModule) {
        this.printerModule = printerModule;
    }

    @EventHandler
    private void onRenderWorld(Render3DEvent event) {
        if (!this.printerModule.renderMapRegion.get()) {
            return;
        }
        if (MeteorClient.mc.player == null || MeteorClient.mc.world == null) {
            return;
        }
        BlockPos playerPos = MeteorClient.mc.player.getBlockPos();
        int minX = Math.floorDiv(playerPos.getX() + 64, 128) * 128 - 64;
        int minZ = Math.floorDiv(playerPos.getZ() + 64, 128) * 128 - 64;
        int y = playerPos.getY();
        event.renderer.box(
            minX, y, minZ, minX + 128, y + 2, minZ + 128,
            AutoPrinterMap.REGION_FILL_COLOR, AutoPrinterMap.REGION_OUTLINE_COLOR,
            ShapeMode.Both, 2);
    }
}

package com.xiaohe66.mc.meteor.lotus.event;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public class DrawMouseoverTooltipEvent extends Event {
    private static final DrawMouseoverTooltipEvent INSTANCE = new DrawMouseoverTooltipEvent();
    private GuiGraphicsExtractor drawContext;
    private int mouseX;
    private int mouseY;

    public DrawMouseoverTooltipEvent() {
        super(Stage.Pre);
    }

    public static DrawMouseoverTooltipEvent get(GuiGraphicsExtractor drawContext, int mouseX, int mouseY) {
        INSTANCE.setCancelled(false);
        INSTANCE.drawContext = drawContext;
        INSTANCE.mouseX = mouseX;
        INSTANCE.mouseY = mouseY;
        return INSTANCE;
    }

    public GuiGraphicsExtractor getDrawContext() {
        return this.drawContext;
    }

    public int getMouseX() {
        return this.mouseX;
    }

    public int getMouseY() {
        return this.mouseY;
    }
}

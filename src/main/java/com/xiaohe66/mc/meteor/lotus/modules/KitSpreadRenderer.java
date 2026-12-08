package com.xiaohe66.mc.meteor.lotus.modules;

import com.xiaohe66.mc.meteor.lotus.event.MouseScrollEvent;
import com.xiaohe66.mc.meteor.lotus.event.ScreenRenderEvent;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.ShulkerBoxReader;

import java.util.ArrayList;
import java.util.List;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;
import org.joml.Matrix3x2fStack;

public class KitSpreadRenderer {
    private static final int SLOT_SIZE = 18;
    private static final int SLOT_PADDING = 2;
    protected final MinecraftClient client = MinecraftClient.getInstance();
    private final Setting<Integer> top;
    private final Setting<Integer> left;
    private final Setting<Integer> spacing;
    private final Setting<Double> scale;
    private final Setting<Boolean> compact;
    private final Setting<Integer> backgroundAlpha;
    private int scrollOffset;
    private int lastSyncId;

    public KitSpreadRenderer(Setting<Integer> top, Setting<Integer> left, Setting<Integer> spacing, Setting<Double> scale, Setting<Boolean> compact, Setting<Integer> backgroundAlpha) {
        this.top = top;
        this.left = left;
        this.spacing = spacing;
        this.scale = scale;
        this.compact = compact;
        this.backgroundAlpha = backgroundAlpha;
        this.scrollOffset = 0;
        this.lastSyncId = 0;
    }

    public void onOpenScreen(ScreenRenderEvent event) {
        List<ShulkerBoxReader> readerList = this.collectReaders();
        if (!readerList.isEmpty()) {
            if (this.lastSyncId != this.client.player.currentScreenHandler.syncId) {
                this.scrollOffset = 0;
                this.lastSyncId = this.client.player.currentScreenHandler.syncId;
            }
            DrawContext drawContext = event.getDrawContext();
            drawContext.createNewRootLayer();
            Matrix3x2fStack matrices = drawContext.getMatrices();
            matrices.pushMatrix();
            float scaleFactor = this.scale.get().floatValue();
            matrices.scale(scaleFactor, scaleFactor);
            float scrollOffsetScaled = this.scrollOffset / scaleFactor;
            int leftPos = this.left.get();
            int topPos = this.top.get() + (int)scrollOffsetScaled;
            ItemStack tooltipStack = ItemStack.EMPTY;
            for (ShulkerBoxReader reader : readerList) {
                List<ItemStack> stacks = this.compact.get() ? reader.getCondensed() : new ArrayList<>(reader.getStacks());
                if (!this.compact.get()) {
                    while (stacks.size() < 27) {
                        stacks.add(ItemStack.EMPTY);
                    }
                }
                int itemCount = this.compact.get() ? (int)stacks.stream().filter(stack -> !stack.isEmpty()).count() : stacks.size();
                int rowCount = Math.max(1, (itemCount - 1) / 9 + 1);
                int colCount = MathHelper.clamp(itemCount, 1, 9);
                int boxWidth = colCount * 18 + 4;
                int boxHeight = rowCount * 18 + 4;
                int boxColor = reader.getColor();
                int bgColor = this.backgroundAlpha.get() << 24;
                drawContext.fill(leftPos, topPos, leftPos + boxWidth, topPos + boxHeight, bgColor);
                drawContext.fill(leftPos, topPos - 1, leftPos + boxWidth, topPos, boxColor);
                int index = 0;
                for (ItemStack stack : stacks) {
                    if (!this.compact.get() || !stack.isEmpty()) {
                        int col = index % 9;
                        int row = index / 9;
                        int x = leftPos + 2 + col * 18;
                        int y = topPos + 2 + row * 18;
                        this.drawStack(drawContext, event.getTextRenderer(), stack, x, y);
                        if (this.isMouseOverSlot(event.getMouseX(), event.getMouseY(), x, y, scaleFactor)) {
                            tooltipStack = stack;
                        }
                        index++;
                    }
                }
                if (reader.getOriginItemStackCount() > 1) {
                    String countText = "x" + reader.getOriginItemStackCount();
                    int countX = leftPos + boxWidth + 2;
                    int countY = topPos + boxHeight - 9 - 2;
                    drawContext.drawText(event.getTextRenderer(), countText, countX, countY, Color.GREEN.getPacked(), true);
                }
                topPos += boxHeight + this.spacing.get();
            }
            if (!tooltipStack.isEmpty()) {
                float inverseScale = 1.0F / scaleFactor;
                matrices.pushMatrix();
                matrices.scale(inverseScale, inverseScale);
                drawContext.drawItemTooltip(event.getTextRenderer(), tooltipStack, event.getMouseX(), event.getMouseY());
                matrices.popMatrix();
            }
            matrices.popMatrix();
        }
    }

    public void onMouseScroll(MouseScrollEvent event) {
        List<ShulkerBoxReader> readerList = this.collectReaders();
        if (!readerList.isEmpty()) {
            float total = 0.0F;
            for (ShulkerBoxReader reader : readerList) {
                List<ItemStack> stacks = this.compact.get() ? reader.getCondensed() : reader.getStacks();
                int itemCount = this.compact.get() ? (int)stacks.stream().filter(stack -> !stack.isEmpty()).count() : 27;
                int rowCount = Math.max(1, (itemCount - 1) / 9 + 1);
                total += rowCount * 18 + 4 + this.spacing.get();
            }
            total += this.spacing.get();
            float scaleFactor = this.scale.get().floatValue();
            float maxScroll = Math.min(-total + this.client.getWindow().getScaledHeight() / scaleFactor, 0.0F);
            this.scrollOffset = (int)MathHelper.clamp(this.scrollOffset + Math.ceil(event.getVerticalAmount()) * 15.0, maxScroll, 0.0);
        }
    }

    private List<ShulkerBoxReader> collectReaders() {
        List<ShulkerBoxReader> readerList = new ArrayList<>();
        for (ItemStack stack : HeInvUtils.findAndMargeShulkerBox()) {
            ShulkerBoxReader reader = new ShulkerBoxReader(stack);
            if (!reader.isEmpty()) {
                readerList.add(reader);
            }
        }
        return readerList;
    }

    private void drawStack(DrawContext drawContext, TextRenderer textRenderer, ItemStack stack, int x, int y) {
        if (!stack.isEmpty()) {
            drawContext.drawItem(stack, x, y);
            if (stack.getCount() > 999) {
                String countText = "%.1fk".formatted(stack.getCount() / 1000.0F);
                drawContext.drawStackOverlay(textRenderer, stack, x, y, countText);
            } else {
                drawContext.drawStackOverlay(textRenderer, stack, x, y);
            }
        }
    }

    private boolean isMouseOverSlot(int mouseX, int mouseY, int slotX, int slotY, float scaleFactor) {
        int scaledX = (int)(mouseX / scaleFactor);
        int scaledY = (int)(mouseY / scaleFactor);
        return scaledX >= slotX && scaledX < slotX + 18 && scaledY >= slotY && scaledY < slotY + 18;
    }
}

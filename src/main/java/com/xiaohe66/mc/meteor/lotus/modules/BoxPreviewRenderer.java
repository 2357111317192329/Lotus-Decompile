package com.xiaohe66.mc.meteor.lotus.modules;

import com.xiaohe66.mc.meteor.lotus.event.ContainerTooltipTextEvent;
import com.xiaohe66.mc.meteor.lotus.event.DrawMouseoverTooltipEvent;
import com.xiaohe66.mc.meteor.lotus.event.IsPointOverSlotEvent;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;

import java.util.ArrayList;
import java.util.List;

import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.events.render.TooltipDataEvent;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.tooltip.BundleTooltipComponent;
import meteordevelopment.meteorclient.utils.tooltip.ContainerTooltipComponent;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTextTooltip;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import org.joml.Vector2i;

/**
 * 盒子／收納袋內容的固定預覽。
 * 用設定的固定鍵把盒子釘住後，以 tooltip 形式顯示內容格，
 * 並可再從第一層釘住第二層。
 */
public class BoxPreviewRenderer {
    private final Setting<Boolean> enabled;
    private final Setting<Keybind> pinKey;
    private final ItemStack[] containerStacks = new ItemStack[27];
    private Slot pinnedSlot;
    private boolean keyPressed = false;
    private final BoxPreviewLayout firstGrid = new BoxPreviewLayout();
    private final BoxPreviewLayout secondGrid = new BoxPreviewLayout();
    private int pinnedIndex = -1;

    public BoxPreviewRenderer(Setting<Boolean> enabled, Setting<Keybind> pinKey) {
        this.enabled = enabled;
        this.pinKey = pinKey;
    }

    /** 取消原版容器 tooltip，改由固定預覽繪製。 */
    public void cancelTooltip(ContainerTooltipTextEvent event) {
        if (this.enabled.get() && MeteorClient.mc.screen instanceof AbstractContainerScreen) {
            event.cancel();
        }
    }

    /** 把盒子／收納袋內容圖塞進 Meteor 的 tooltip data 事件。 */
    public void onTooltipData(TooltipDataEvent event) {
        if (this.enabled.get() && MeteorClient.mc.screen instanceof AbstractContainerScreen) {
            ItemStack stack = event.itemStack;
            if (HeItemUtils.isShulkerBox(stack.getItem())) {
                if (Utils.hasItems(stack)) {
                    Utils.getItemsInContainerItem(stack, this.containerStacks);
                    event.tooltipData = new ContainerTooltipComponent(this.containerStacks, Utils.getShulkerColor(stack));
                }
            } else {
                BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
                if (bundle != null && !bundle.isEmpty()) {
                    event.tooltipData = new BundleTooltipComponent(this.toArray(bundle), bundle);
                }
            }
        }
    }

    /** 完整重置（清除固定、清除按鍵狀態）。 */
    public void reset() {
        this.clearPin();
        this.keyPressed = false;
    }

    /** 固定期間強制原版的格子懸停結果。 */
    public void isPointOverSlot(IsPointOverSlotEvent event) {
        if (!this.enabled.get()) {
            this.clearPin();
        } else if (this.pinnedSlot != null) {
            AbstractContainerMenu screenHandler = MeteorClient.mc.player.containerMenu;
            if (this.pinnedSlot.hasItem() && screenHandler.slots.contains(this.pinnedSlot)) {
                event.setResult(event.getSlot() == this.pinnedSlot && screenHandler.getCarried().isEmpty());
                event.cancel();
            } else {
                this.clearPin();
            }
        }
    }

    /** 繪製固定預覽並取消原版的滑鼠懸停 tooltip。 */
    public void drawPinned(DrawMouseoverTooltipEvent event) {
        if (this.enabled.get() && this.pinnedSlot != null) {
            this.draw(event.getDrawContext(), event.getMouseX(), event.getMouseY());
            event.cancel();
        }
    }

    private void draw(GuiGraphicsExtractor drawContext, int mouseX, int mouseY) {
        ItemStack stack = this.pinnedSlot.getItem();
        if (!stack.isEmpty() && this.isValidStack(stack)) {
            this.draw(drawContext, this.firstGrid, stack);
            if (this.pinnedIndex >= 0) {
                ItemStack subStack = this.findStackByIndex(this.firstGrid, this.pinnedIndex);
                if (subStack != null && this.isValidStack(subStack)) {
                    this.draw(drawContext, this.secondGrid, subStack);
                } else {
                    this.pinnedIndex = -1;
                }
            }

            if (this.pinnedIndex < 0 || !this.drawHovered(drawContext, this.secondGrid, mouseX, mouseY) && !this.secondGrid.isPointInTooltip(mouseX, mouseY)) {
                this.drawHovered(drawContext, this.firstGrid, mouseX, mouseY);
            }
        } else {
            this.clearPin();
        }
    }

    private boolean isValidStack(ItemStack stack) {
        if (HeItemUtils.isShulkerBox(stack.getItem())) {
            return Utils.hasItems(stack);
        } else {
            BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
            return bundle != null && !bundle.isEmpty();
        }
    }

    /** 處理容器介面開啟時的固定鍵按下。 */
    public void updatePinned(int mouseX, int mouseY, Slot hoveredSlot) {
        Keybind key = this.pinKey.get();
        boolean pressed = key.isSet() && key.isPressed();
        if (pressed && !this.keyPressed) {
            if (this.pinnedSlot == null) {
                if (hoveredSlot != null && hoveredSlot.hasItem() && this.isValidStack(hoveredSlot.getItem())) {
                    this.pinnedSlot = hoveredSlot;
                    this.firstGrid.x = mouseX;
                    this.firstGrid.y = mouseY;
                }
            } else if (this.pinnedIndex >= 0 && this.secondGrid.isPointInTooltip(mouseX, mouseY)) {
                this.pinnedIndex = -1;
            } else {
                BoxPreviewItemCell cell = this.findRect(this.firstGrid, mouseX, mouseY);
                if (cell != null && this.isValidStack(cell.stack())) {
                    if (this.pinnedIndex == cell.index()) {
                        this.pinnedIndex = -1;
                    } else {
                        this.pinnedIndex = cell.index();
                        this.secondGrid.x = mouseX;
                        this.secondGrid.y = mouseY;
                    }
                } else {
                    this.clearPin();
                }
            }
        }

        this.keyPressed = pressed;
    }

    private void draw(GuiGraphicsExtractor drawContext, BoxPreviewLayout grid, ItemStack stack) {
        Font textRenderer = MeteorClient.mc.font;
        BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        boolean isBundle = !HeItemUtils.isShulkerBox(stack.getItem()) && bundle != null && !bundle.isEmpty();
        ArrayList<ClientTooltipComponent> components = new ArrayList<>();

        for (Component text : Screen.getTooltipFromItem(MeteorClient.mc, stack)) {
            components.add(new ClientTextTooltip(text.getVisualOrderText()));
        }

        if (isBundle) {
            components.add(new BundleTooltipComponent(this.toArray(bundle), bundle));
        } else {
            Utils.getItemsInContainerItem(stack, this.containerStacks);
            components.add(new ContainerTooltipComponent(this.containerStacks, Utils.getShulkerColor(stack)));
        }

        ClientTooltipPositioner positioner = (screenWidth, screenHeight, mouseX, mouseY, tooltipWidth, tooltipHeight) -> {
            int tooltipX = grid.x + 12;
            int tooltipY = grid.y - 12;
            if (tooltipX + tooltipWidth > screenWidth) {
                tooltipX = Math.max(tooltipX - 24 - tooltipWidth, 4);
            }

            if (tooltipY + tooltipHeight + 3 > screenHeight) {
                tooltipY = screenHeight - tooltipHeight - 3;
            }

            grid.tx = tooltipX;
            grid.ty = tooltipY;
            grid.tw = tooltipWidth;
            grid.th = tooltipHeight;
            return new Vector2i(tooltipX, tooltipY);
        };
        drawContext.tooltip(textRenderer, components, grid.x, grid.y, positioner, stack.get(DataComponents.TOOLTIP_STYLE));
        grid.rects.clear();
        int y = grid.ty;

        for (int i = 0; i < components.size() - 1; i++) {
            y += components.get(i).getHeight(textRenderer) + (i == 0 ? 2 : 0);
        }

        if (isBundle) {
            this.buildBundleGrid(grid, bundle, y);
        } else {
            this.buildShulkerGrid(grid, grid.tx + 8, y + 7);
        }
    }

    private void buildShulkerGrid(BoxPreviewLayout grid, int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int index = row * 9 + col;
                ItemStack stack = this.containerStacks[index];
                if (stack != null && !stack.isEmpty()) {
                    int cellX = x + col * 18;
                    int cellY = y + row * 18;
                    grid.rects.add(new BoxPreviewItemCell(cellX, cellY, 18, cellX, cellY, index, stack));
                }
            }
        }
    }

    private void buildBundleGrid(BoxPreviewLayout grid, BundleContents bundle, int y) {
        List<ItemStack> stacks = bundle.itemCopyStream().toList();
        for (int index = 0; index < stacks.size(); index++) {
            int cellX = grid.tx + 8 + index % 8 * 24;
            int cellY = y + 8 + index / 8 * 24;
            grid.rects.add(new BoxPreviewItemCell(cellX, cellY, 24, cellX + 4, cellY + 4, index, stacks.get(index)));
        }
    }

    private boolean drawHovered(GuiGraphicsExtractor drawContext, BoxPreviewLayout grid, int mouseX, int mouseY) {
        BoxPreviewItemCell cell = this.findRect(grid, mouseX, mouseY);
        if (cell == null) {
            return false;
        } else {
            drawContext.fill(cell.fillX(), cell.fillY(), cell.fillX() + 16, cell.fillY() + 16, -2130706433);
            drawContext.setTooltipForNextFrame(MeteorClient.mc.font, cell.stack(), mouseX, mouseY);
            return true;
        }
    }

    private BoxPreviewItemCell findRect(BoxPreviewLayout grid, int mouseX, int mouseY) {
        for (BoxPreviewItemCell cell : grid.rects) {
            if (mouseX >= cell.x() && mouseX < cell.x() + cell.size() && mouseY >= cell.y() && mouseY < cell.y() + cell.size()) {
                return cell;
            }
        }

        return null;
    }

    private ItemStack findStackByIndex(BoxPreviewLayout grid, int index) {
        for (BoxPreviewItemCell cell : grid.rects) {
            if (cell.index() == index) {
                return cell.stack();
            }
        }

        return null;
    }

    private ItemStack[] toArray(BundleContents bundle) {
        List<ItemStack> stacks = bundle.itemCopyStream().toList();
        ItemStack[] array = new ItemStack[stacks.size()];

        for (int index = 0; index < stacks.size(); index++) {
            array[index] = stacks.get(index);
        }

        return array;
    }

    private void clearPin() {
        this.pinnedSlot = null;
        this.pinnedIndex = -1;
    }
}

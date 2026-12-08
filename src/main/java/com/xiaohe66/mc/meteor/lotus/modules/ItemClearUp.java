package com.xiaohe66.mc.meteor.lotus.modules;

import com.xiaohe66.mc.meteor.lotus.bo.ItemBo;
import com.xiaohe66.mc.meteor.lotus.event.MouseClickEvent;
import com.xiaohe66.mc.meteor.lotus.event.MouseDragEvent;
import com.xiaohe66.mc.meteor.lotus.event.MouseReleaseEvent;
import com.xiaohe66.mc.meteor.lotus.event.MouseScrollEvent;
import com.xiaohe66.mc.meteor.lotus.event.ScreenCloseEvent;
import com.xiaohe66.mc.meteor.lotus.modules.clearup.ItemClearUpEntry;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import com.xiaohe66.mc.meteor.lotus.util.LotusUtils;
import com.xiaohe66.mc.meteor.lotus.util.NumberNameComparator;
import com.xiaohe66.mc.meteor.lotus.util.ShulkerBoxReader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.KeybindSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.BundleContentsComponent;
import net.minecraft.component.type.MapIdComponent;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import org.lwjgl.glfw.GLFW;

/**
 * 快捷物品操作：拖拽整组移动、同类移动/丢弃、区域排序。
 */
public class ItemClearUp extends BaseModule {
    private static final Comparator<ItemStack> ITEM_ID_COMPARATOR =
        Comparator.comparingInt(stack -> Registries.ITEM.getRawId(stack.getItem()));
    private static final Comparator<ItemStack> ITEM_COUNT_COMPARATOR =
        (left, right) -> Integer.compare(right.getCount(), left.getCount());
    private static final Comparator<ItemStack> MAP_NAME_COMPARATOR = (left, right) -> left.getItem() == Items.FILLED_MAP
            && right.getItem() == Items.FILLED_MAP
        ? NumberNameComparator.INSTANCE.compare(getDisplayName(left), getDisplayName(right))
        : 0;
    private static final Comparator<ItemStack> SHULKER_CONTENT_COMPARATOR = Comparator.comparing(ItemClearUp::getShulkerContentKey);
    private static final Comparator<ItemStack> SORT_COMPARATOR = ITEM_ID_COMPARATOR
        .thenComparing(MAP_NAME_COMPARATOR)
        .thenComparing(SHULKER_CONTENT_COMPARATOR)
        .thenComparing(ITEM_COUNT_COMPARATOR);
    private static final int DRAG_MODE_TAKE = 1;
    private static final int DRAG_MODE_PUT = 2;

    private final Setting<Integer> operationsPerTick = sgGeneral.add(new IntSetting.Builder()
        .name("操作数")
        .description("每 tick 执行的物品操作数量（排序点击与移动/丢弃任务合计）")
        .min(1)
        .sliderMax(9)
        .defaultValue(2)
        .build()
    );
    private final Setting<Boolean> scrollMove = sgGeneral.add(new BoolSetting.Builder()
        .name("拖拽操作")
        .description("按住绑定的 键位 拖拽鼠标，整组移动经过的物品")
        .defaultValue(true)
        .build()
    );
    private final Setting<Keybind> scrollMoveKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("拖拽操作-键位")
        .description("按住绑定的 键位 拖拽鼠标，整组移动经过的物品")
        .defaultValue(Keybind.fromKey(340))
        .visible(this.scrollMove::get)
        .build()
    );
    private final Setting<Boolean> sameClickMove = sgGeneral.add(new BoolSetting.Builder()
        .name("同类操作")
        .description("按住绑定的 键位 点击物品移动同类型，拖拽到界面外丢弃同类型")
        .defaultValue(true)
        .build()
    );
    private final Setting<Keybind> sameClickMoveKey = sgGeneral.add(new KeybindSetting.Builder()
        .name("同类操作-键位")
        .description("按住绑定的 键位 点击物品移动同类型，拖拽到界面外丢弃同类型")
        .defaultValue(Keybind.fromKey(342))
        .build()
    );
    private final Setting<Boolean> sortEnabled = sgGeneral.add(new BoolSetting.Builder()
        .name("物品排序")
        .description("按下绑定键位对当前区域物品进行排序")
        .defaultValue(true)
        .build()
    );
    private final Setting<Keybind> sortKeybind = sgGeneral.add(new KeybindSetting.Builder()
        .name("排序键位")
        .description("按下后对当前区域物品进行排序（容器/背包）")
        .defaultValue(Keybind.fromKey(82))
        .visible(this.sortEnabled::get)
        .action(() -> {
            if (this.sortEnabled.get()) {
                this.startSort();
            }
        })
        .build()
    );
    private final Setting<Boolean> sortHotbar = sgGeneral.add(new BoolSetting.Builder()
        .name("排序快捷栏")
        .description("排序背包时是否包含快捷栏")
        .defaultValue(false)
        .visible(this.sortEnabled::get)
        .build()
    );
    private final Setting<Boolean> scrollTransfer = sgGeneral.add(new BoolSetting.Builder()
        .name("滚轮移动")
        .description("启用后，在背包/容器界面中滚动鼠标滚轮可快速转移单个物品")
        .defaultValue(true)
        .build()
    );

    private final LinkedHashSet<Integer> taskSet = new LinkedHashSet<>();
    private final List<Integer> sortClickTaskList = new ArrayList<>();
    private ItemStack dragItemStack;
    private boolean dragStartedInContainer;
    private boolean isDropMode;
    private int dragMode = 0;

    public ItemClearUp() {
        super("L快捷物品操作", "快捷物品操作：shift 拖拽移动、alt 同类移动/丢弃、R 排序", 0);
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (this.isCreativeOtherTab()) {
            this.clearQueue();
        } else if (this.isContainerOpen()) {
            if (!this.sortClickTaskList.isEmpty() || !this.taskSet.isEmpty()) {
                int remaining = Math.max(1, this.operationsPerTick.get());
                int handled = 0;
                while (!this.sortClickTaskList.isEmpty() && remaining > 0) {
                    Integer slotId = this.sortClickTaskList.removeFirst();
                    InvUtils.click().slotId(slotId);
                    remaining--;
                    handled++;
                }
                while (remaining > 0 && !this.taskSet.isEmpty()) {
                    Integer slotId = this.taskSet.removeFirst();
                    if (this.dragMode != 0) {
                        if (this.handleDragTask(slotId)) {
                            remaining--;
                            handled++;
                        }
                    } else {
                        ItemStack stack = this.getItemStackBySlotId(slotId);
                        if (stack.isEmpty()) {
                            this.warning("想移动, 但格子空了 : " + slotId);
                        } else {
                            if (this.isContainer(slotId)) {
                                if (!this.hasRoomFor(stack, true)) {
                                    this.warning("背包满了");
                                    this.clearQueue();
                                    return;
                                }
                            } else if (!this.hasRoomFor(stack, false)) {
                                this.warning("容器满了");
                                this.clearQueue();
                                return;
                            }
                            if (this.isDropMode) {
                                InvUtils.drop().slotId(slotId);
                            } else {
                                InvUtils.shiftClick().slotId(slotId);
                            }
                            remaining--;
                            handled++;
                        }
                    }
                }
                if (handled > 0) {
                    this.setDelay();
                }
            }
        }
    }

    /**
     * 对当前区域（容器或背包）的物品排序。
     */
    public void startSort() {
        if (this.mc.currentScreen instanceof HandledScreen) {
            if (!this.isCreativeOtherTab()) {
                ScreenHandler handler = this.mc.player.currentScreenHandler;
                List<Integer> sortSlotList = this.getSortableSlots();
                if (!sortSlotList.isEmpty()) {
                    int slotCount = sortSlotList.size();
                    ArrayList<ItemStack> currentStacks = new ArrayList<>(slotCount);
                    for (Integer slotId : sortSlotList) {
                        currentStacks.add(handler.getSlot(slotId).getStack().copy());
                    }
                    this.clearQueue();
                    ArrayList<ItemStack> bundleStacks = new ArrayList<>();
                    ArrayList<ItemStack> normalStacks = new ArrayList<>(slotCount);
                    for (ItemStack stack : currentStacks) {
                        if (!stack.isEmpty() && HeItemUtils.isBundle(stack.getItem())) {
                            bundleStacks.add(stack.copy());
                        } else {
                            normalStacks.add(stack);
                        }
                    }
                    List<ItemStack> sortedNormalStacks = this.mergeAndSortItemStacks(normalStacks);
                    if (!bundleStacks.isEmpty()) {
                        bundleStacks.sort(SORT_COMPARATOR);
                        this.placeBundleStacks(sortSlotList, currentStacks, bundleStacks, sortedNormalStacks.size());
                    }
                    List<Integer> sortSlots;
                    List<ItemStack> sortStacks;
                    if (bundleStacks.isEmpty()) {
                        sortSlots = sortSlotList;
                        sortStacks = currentStacks;
                    } else {
                        sortSlots = new ArrayList<>(slotCount);
                        sortStacks = new ArrayList<>(slotCount);
                        for (int i = 0; i < slotCount; i++) {
                            ItemStack stack = currentStacks.get(i);
                            if (stack.isEmpty() || !HeItemUtils.isBundle(stack.getItem())) {
                                sortSlots.add(sortSlotList.get(i));
                                sortStacks.add(stack);
                            }
                        }
                    }
                    this.placeNormalStacks(sortSlots, sortStacks, sortedNormalStacks);
                }
            }
        }
    }

    /**
     * 把收纳袋放到排序后的末尾，其余物品前移。
     */
    private void placeBundleStacks(
        List<Integer> sortSlotList,
        List<ItemStack> currentStacks,
        List<ItemStack> bundleStacks,
        int startIndex
    ) {
        int slotCount = sortSlotList.size();
        for (int i = 0; i < bundleStacks.size(); i++) {
            int targetIndex = startIndex + i;
            ItemStack bundleStack = bundleStacks.get(i);
            ItemStack targetStack = currentStacks.get(targetIndex);
            if (!isSame(targetStack, bundleStack)) {
                int sourceIndex = -1;
                for (int j = 0; j < startIndex; j++) {
                    if (isSame(currentStacks.get(j), bundleStack)) {
                        sourceIndex = j;
                        break;
                    }
                }
                if (sourceIndex < 0) {
                    for (int j = slotCount - 1; j > targetIndex; j--) {
                        if (isSame(currentStacks.get(j), bundleStack)) {
                            sourceIndex = j;
                            break;
                        }
                    }
                }
                if (sourceIndex < 0) {
                    this.warning("错误的状态3");
                    return;
                }
                int sourceSlot = sortSlotList.get(sourceIndex);
                int targetSlot = sortSlotList.get(targetIndex);
                ItemStack sourceStack = currentStacks.get(sourceIndex);
                if (targetStack.isEmpty()) {
                    this.sortClickTaskList.add(sourceSlot);
                    this.sortClickTaskList.add(targetSlot);
                    currentStacks.set(sourceIndex, ItemStack.EMPTY);
                    currentStacks.set(targetIndex, sourceStack);
                } else {
                    int emptySlot = this.findEmptySortSlot(sortSlotList, currentStacks);
                    if (emptySlot < 0) {
                        this.warning("没有空格，跳过收纳袋排序");
                        return;
                    }
                    this.sortClickTaskList.add(targetSlot);
                    this.sortClickTaskList.add(emptySlot);
                    this.sortClickTaskList.add(sourceSlot);
                    this.sortClickTaskList.add(targetSlot);
                    this.sortClickTaskList.add(emptySlot);
                    this.sortClickTaskList.add(sourceSlot);
                    currentStacks.set(sourceIndex, targetStack);
                    currentStacks.set(targetIndex, sourceStack);
                }
            }
        }
    }

    /**
     * 找一个可用于周转的空格子。
     */
    private int findEmptySortSlot(List<Integer> sortSlotList, List<ItemStack> currentStacks) {
        for (int i = 0; i < currentStacks.size(); i++) {
            if (currentStacks.get(i).isEmpty()) {
                return sortSlotList.get(i);
            }
        }
        ScreenHandler handler = this.mc.player.currentScreenHandler;
        int startSlot;
        int endSlot;
        if (handler instanceof PlayerScreenHandler) {
            startSlot = 9;
            endSlot = 45;
        } else {
            startSlot = 0;
            endSlot = handler.slots.size();
        }
        for (int slotId = startSlot; slotId < endSlot; slotId++) {
            if (handler.getSlot(slotId).getStack().isEmpty()) {
                return slotId;
            }
        }
        return -1;
    }

    /**
     * 按目标列表摆放普通物品。
     */
    private void placeNormalStacks(List<Integer> sortSlotList, List<ItemStack> currentStacks, List<ItemStack> sortedStacks) {
        int slotCount = sortSlotList.size();
        for (int index = 0; index < sortedStacks.size(); index++) {
            ItemStack targetStack = sortedStacks.get(index);
            ItemStack currentStack = currentStacks.get(index);
            if (!isSameCount(currentStack, targetStack)) {
                int sourceIndex;
                for (sourceIndex = slotCount - 1; sourceIndex >= 0; sourceIndex--) {
                    ItemStack candidateStack = currentStacks.get(sourceIndex);
                    if (isSame(candidateStack, targetStack)) {
                        if (sourceIndex >= sortedStacks.size()) {
                            break;
                        }
                        if (!isSame(candidateStack, sortedStacks.get(sourceIndex))) {
                            break;
                        }
                    }
                }
                if (sourceIndex >= 0 && sourceIndex != index) {
                    this.sortClickTaskList.add(sortSlotList.get(sourceIndex));
                    this.sortClickTaskList.add(sortSlotList.get(index));
                    ItemStack sourceStack = currentStacks.get(sourceIndex);
                    currentStacks.set(sourceIndex, ItemStack.EMPTY);
                    ItemStack overflowStack;
                    if (canMerge(currentStack, sourceStack)) {
                        int diff = currentStack.getMaxCount() - currentStack.getCount() - sourceStack.getCount();
                        if (diff >= 0) {
                            currentStacks.get(index).increment(sourceStack.getCount());
                            index--;
                            continue;
                        }
                        overflowStack = sourceStack.copyWithCount(-diff);
                        currentStacks.get(index).setCount(currentStacks.get(index).getMaxCount());
                    } else {
                        overflowStack = currentStack;
                        currentStacks.set(index, sourceStack);
                        index--;
                    }
                    while (!overflowStack.isEmpty()) {
                        int nextIndex;
                        for (nextIndex = index + 1; nextIndex < sortedStacks.size(); nextIndex++) {
                            ItemStack sortedStack = sortedStacks.get(nextIndex);
                            if (isSameItem(sortedStack, overflowStack)) {
                                ItemStack nextStack = currentStacks.get(nextIndex);
                                if (!isSameItem(nextStack, sortedStack)) {
                                    this.sortClickTaskList.add(sortSlotList.get(nextIndex));
                                    currentStacks.set(nextIndex, overflowStack);
                                    overflowStack = nextStack;
                                    break;
                                }
                                if (canMerge(nextStack, overflowStack)) {
                                    this.sortClickTaskList.add(sortSlotList.get(nextIndex));
                                    int diff = nextStack.getMaxCount() - nextStack.getCount() - overflowStack.getCount();
                                    if (diff < 0) {
                                        nextStack.setCount(nextStack.getMaxCount());
                                        overflowStack.setCount(-diff);
                                    } else {
                                        nextStack.increment(overflowStack.getCount());
                                        overflowStack = ItemStack.EMPTY;
                                        index--;
                                    }
                                    break;
                                }
                            }
                        }
                        if (nextIndex >= sortedStacks.size()) {
                            this.warning("错误的状态2");
                            break;
                        }
                    }
                }
            }
        }
    }

    /**
     * 当前可参与排序的槽位 id 列表。
     */
    private List<Integer> getSortableSlots() {
        ArrayList<Integer> sortableSlots = new ArrayList<>();
        if (this.isContainerOpen()) {
            int endSlot = this.getScreenMainSize();
            for (int slotId = 0; slotId < endSlot; slotId++) {
                sortableSlots.add(slotId);
            }
            return sortableSlots;
        }
        Set<Integer> lockedSlots = LotusUtils.getLockedSlots();
        for (int slotId = 9; slotId < 36; slotId++) {
            if (!lockedSlots.contains(slotId)) {
                sortableSlots.add(slotId);
            }
        }
        if (this.sortHotbar.get()) {
            for (int slotId = 36; slotId < 45; slotId++) {
                if (!lockedSlots.contains(slotId - 36)) {
                    sortableSlots.add(slotId);
                }
            }
        }
        return sortableSlots;
    }

    /**
     * 合并同种物品并排序。
     */
    private List<ItemStack> mergeAndSortItemStacks(List<ItemStack> stacks) {
        LinkedHashMap<ItemClearUpEntry, ItemStack> stackByEntry = new LinkedHashMap<>();
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) {
                ItemClearUpEntry entry = new ItemClearUpEntry(new ItemBo(stack, true), getShulkerContentKey(stack));
                ItemStack existStack = stackByEntry.get(entry);
                if (existStack == null) {
                    stackByEntry.put(entry, stack.copy());
                } else {
                    existStack.setCount(existStack.getCount() + stack.getCount());
                }
            }
        }
        ArrayList<ItemStack> mergedStacks = new ArrayList<>();
        for (Map.Entry<ItemClearUpEntry, ItemStack> mapEntry : stackByEntry.entrySet()) {
            ItemStack stack = mapEntry.getValue();
            int maxCount = stack.getMaxCount();
            int restCount = stack.getCount();
            while (restCount >= maxCount) {
                mergedStacks.add(stack.copyWithCount(maxCount));
                restCount -= maxCount;
            }
            if (restCount > 0) {
                mergedStacks.add(stack.copyWithCount(restCount));
            }
        }
        mergedStacks.sort(SORT_COMPARATOR);
        return mergedStacks;
    }

    @EventHandler
    private void onMouseClick(MouseClickEvent event) {
        if (this.mc.currentScreen instanceof HandledScreen) {
            if (event.button == 0) {
                Slot slot = this.getSlotAt(event.mouseX, event.mouseY, event.screenX, event.screenY);
                if (slot != null && slot.hasStack()) {
                    boolean heldAlt = this.isHeldAlt();
                    boolean heldShift = this.isHeldShift();
                    if (!heldAlt && !heldShift) {
                        this.dragItemStack = slot.getStack().copy();
                        this.dragStartedInContainer = this.isContainer(slot.id);
                    } else if (heldAlt) {
                        boolean inContainer = this.isContainer(slot.id);
                        this.addTaskSameItem(inContainer, slot.getStack());
                        event.cancel();
                    }
                }
            }
        }
    }

    /**
     * 把与来源物品同类（含界伏盒/收纳袋内容一致）的槽位加入任务。
     *
     * @param startFromContainer true 表示从容器区开始扫描
     */
    private void addTaskSameItem(boolean startFromContainer, ItemStack sourceStack) {
        DefaultedList<Slot> slots = this.mc.player.currentScreenHandler.slots;
        int startSlot;
        int endSlot;
        if (startFromContainer) {
            startSlot = 0;
            endSlot = this.getScreenMainSize();
        } else {
            startSlot = this.getScreenMainSize();
            endSlot = startSlot + this.getPlayerMainSize();
        }
        Item item = sourceStack.getItem();
        boolean isShulker = HeItemUtils.isShulkerBox(item);
        boolean isBundle = HeItemUtils.isBundle(item);
        if (!isShulker && !isBundle) {
            boolean needContentMatch = item == Items.ENCHANTED_BOOK || item == Items.OMINOUS_BOTTLE;
            ItemBo sourceItemBo = needContentMatch ? new ItemBo(sourceStack) : null;
            for (int index = startSlot; index < endSlot; index++) {
                Slot slot = slots.get(index);
                ItemStack stack = slot.getStack();
                if (stack.getItem() == item && (!needContentMatch || sourceItemBo.equals(new ItemBo(stack)))) {
                    this.addTask(slot);
                }
            }
        } else {
            Set<ItemBo> contentSet = getInnerContentSet(sourceStack);
            for (int index = startSlot; index < endSlot; index++) {
                Slot slot = slots.get(index);
                ItemStack stack = slot.getStack();
                Item innerItem = stack.getItem();
                boolean matches = isShulker ? HeItemUtils.isShulkerBox(innerItem) : HeItemUtils.isBundle(innerItem);
                if (matches && contentSet.equals(getInnerContentSet(stack))) {
                    this.addTask(slot);
                }
            }
        }
    }

    /**
     * 读取界伏盒/收纳袋内的物品集合。
     */
    private static Set<ItemBo> getInnerContentSet(ItemStack stack) {
        if (HeItemUtils.isShulkerBox(stack.getItem())) {
            return new ShulkerBoxReader(stack).getItemBoSet();
        }
        HashSet<ItemBo> contentSet = new HashSet<>();
        BundleContentsComponent bundleContents = stack.get(DataComponentTypes.BUNDLE_CONTENTS);
        if (bundleContents != null && !bundleContents.isEmpty()) {
            for (ItemStack content : bundleContents.iterate()) {
                contentSet.add(new ItemBo(content));
            }
        }
        return contentSet;
    }

    /**
     * 界伏盒内容的比较键（非界伏盒返回空串）。
     */
    private static String getShulkerContentKey(ItemStack stack) {
        if (!HeItemUtils.isShulkerBox(stack.getItem())) {
            return "";
        }
        ArrayList<String> keys = new ArrayList<>();
        for (ItemStack content : new ShulkerBoxReader(stack)) {
            if (!content.isEmpty()) {
                keys.add(
                    "%05d#%d".formatted(Registries.ITEM.getRawId(content.getItem()), content.getComponents().hashCode())
                );
            }
        }
        keys.sort(null);
        return String.join(",", keys);
    }

    @EventHandler
    private void onMouseDrag(MouseDragEvent event) {
        if (this.mc.currentScreen instanceof HandledScreen) {
            if (!this.isCreativeOtherTab()) {
                if (this.isKitInCursor()) {
                    this.updateDragMode(event);
                } else if (this.scrollMove.get() && this.isHeldShift()) {
                    Slot slot = this.getSlotAt(event.mouseX, event.mouseY, event.screenX, event.screenY);
                    if (slot != null && slot.hasStack()) {
                        this.addTask(slot);
                        event.cancel();
                    }
                }
            }
        }
    }

    /**
     * 光标持有收纳袋时，按下左右键确定本次拖拽的取/放模式。
     */
    private void updateDragMode(MouseDragEvent event) {
        boolean leftPressed = event.button == 0;
        boolean rightPressed = event.button == 1;
        if (leftPressed || rightPressed) {
            event.cancel();
            Slot slot = this.getSlotAt(event.mouseX, event.mouseY, event.screenX, event.screenY);
            if (slot != null) {
                if (leftPressed) {
                    if (!slot.hasStack()) {
                        return;
                    }
                    this.dragMode = DRAG_MODE_TAKE;
                } else {
                    if (slot.hasStack()) {
                        return;
                    }
                    this.dragMode = DRAG_MODE_PUT;
                }
                this.addTask(slot);
            }
        }
    }

    /**
     * 处理拖拽模式下的单个任务槽位，返回是否已执行。
     */
    private boolean handleDragTask(int slotId) {
        if (!this.isKitInCursor()) {
            this.clearQueue();
            return false;
        }
        boolean hasStack = !this.getItemStackBySlotId(slotId).isEmpty();
        if (this.dragMode == DRAG_MODE_TAKE) {
            if (!hasStack) {
                return false;
            }
            InvUtils.click().slotId(slotId);
            return true;
        }
        if (hasStack) {
            return false;
        }
        this.mc.interactionManager.clickSlot(
            this.mc.player.currentScreenHandler.syncId, slotId, 1, SlotActionType.PICKUP, this.mc.player
        );
        return true;
    }

    private boolean isKitInCursor() {
        ItemStack cursorStack = this.mc.player.currentScreenHandler.getCursorStack();
        return !cursorStack.isEmpty() && HeItemUtils.isBundle(cursorStack.getItem());
    }

    @EventHandler
    private void onMouseRelease(MouseReleaseEvent event) {
        if ((event.button == 0 || event.button == 1) && this.dragMode != 0) {
            this.clearQueue();
            event.cancel();
        } else if (event.button == 0) {
            if (this.isHeldAlt()) {
                Slot slot = this.getSlotAt(event.mouseX, event.mouseY, event.screenX, event.screenY);
                if (slot == null && this.dragItemStack != null) {
                    ItemStack stack = this.dragItemStack;
                    boolean startedInContainer = this.dragStartedInContainer;
                    this.clearQueue();
                    this.isDropMode = true;
                    if (!this.isContainerOpen()) {
                        this.addTaskSameItem(false, stack);
                    } else {
                        this.addTaskSameItem(startedInContainer, stack);
                    }
                    return;
                }
            }
            this.isDropMode = false;
        }
    }

    @EventHandler
    private void onMouseScroll(MouseScrollEvent event) {
        if (this.scrollTransfer.get()) {
            if (this.mc.currentScreen instanceof HandledScreen) {
                if (!this.isCreativeOtherTab()) {
                    Slot slot = this.getSlotAt(event.getMouseX(), event.getMouseY(), event.getScreenX(), event.getScreenY());
                    if (slot != null && slot.hasStack()) {
                        double verticalAmount = event.getVerticalAmount();
                        if (verticalAmount != 0.0) {
                            boolean scrollUp = verticalAmount > 0.0;
                            boolean isInventoryArea = this.isInventoryArea(slot.id);
                            boolean isHotbarArea = this.isHotbarArea(slot.id);
                            ItemStack stack = slot.getStack();
                            int fromSlot = -1;
                            int toSlot = -1;
                            if (scrollUp) {
                                if (isInventoryArea) {
                                    fromSlot = this.findSourceSlot(stack, false);
                                    if (this.isSameSlot(slot, stack)) {
                                        toSlot = slot.id;
                                    }
                                } else if (isHotbarArea) {
                                    fromSlot = slot.id;
                                    toSlot = this.findTargetSlot(stack, true);
                                }
                            } else if (isInventoryArea) {
                                fromSlot = slot.id;
                                toSlot = this.findTargetSlot(stack, false);
                            } else if (isHotbarArea) {
                                fromSlot = this.findSourceSlot(stack, true);
                                if (this.isSameSlot(slot, stack)) {
                                    toSlot = slot.id;
                                }
                            }
                            if (fromSlot != -1 && toSlot != -1) {
                                HeInvUtils.moveOneFromSlot(fromSlot, toSlot);
                                event.cancel();
                            }
                        }
                    }
                }
            }
        }
    }

    @EventHandler
    private void onScreenClose(ScreenCloseEvent event) {
        this.clearQueue();
    }

    /**
     * 创造模式物品栏且不在“背包”页签时，格子布局与背包不同。
     */
    private boolean isCreativeOtherTab() {
        return this.mc.currentScreen instanceof CreativeInventoryScreen creativeScreen
            ? !creativeScreen.isInventoryTabSelected()
            : false;
    }

    /**
     * 当前是否打开了容器界面（非玩家背包）。
     */
    private boolean isContainerOpen() {
        return this.mc.currentScreen instanceof HandledScreen
            ? !(this.mc.player.currentScreenHandler instanceof PlayerScreenHandler)
            : false;
    }

    private Slot getSlotAt(double mouseX, double mouseY, int screenX, int screenY) {
        ScreenHandler handler = this.mc.player.currentScreenHandler;
        for (Slot slot : handler.slots) {
            int slotX = slot.x + screenX;
            int slotY = slot.y + screenY;
            if (mouseX >= slotX && mouseX < slotX + 18 && mouseY >= slotY && mouseY < slotY + 18) {
                return slot;
            }
        }
        return null;
    }

    private void addTask(Slot slot) {
        this.taskSet.add(slot.id);
    }

    private void clearQueue() {
        this.isDropMode = false;
        this.dragItemStack = null;
        this.dragStartedInContainer = false;
        this.dragMode = 0;
        this.taskSet.clear();
        this.sortClickTaskList.clear();
    }

    private boolean isSameSlot(Slot slot, ItemStack stack) {
        return isEmptyOrCanMerge(slot.getStack(), stack);
    }

    private static boolean isEmptyOrCanMerge(ItemStack left, ItemStack right) {
        return left.isEmpty() ? true : canMerge(left, right);
    }

    /**
     * 判断目标区域（背包或容器）是否有位置容纳该物品。
     *
     * @param inInventory true 检查玩家背包，false 检查当前容器
     */
    private boolean hasRoomFor(ItemStack stack, boolean inInventory) {
        if (inInventory) {
            PlayerInventory inventory = this.getPlayerInventory();
            for (int index = 0; index < this.getPlayerMainSize(); index++) {
                if (isEmptyOrCanMerge(inventory.getStack(index), stack)) {
                    return true;
                }
            }
            return false;
        }
        ScreenHandler handler = this.mc.player.currentScreenHandler;
        for (int index = 0; index < this.getScreenMainSize(); index++) {
            if (isEmptyOrCanMerge(handler.getSlot(index).getStack(), stack)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 背包区（背包主区域）。
     */
    private boolean isInventoryArea(int slotId) {
        return !(this.mc.player.currentScreenHandler instanceof PlayerScreenHandler)
            ? this.isContainer(slotId)
            : slotId >= 9 && slotId < 36;
    }

    /**
     * 快捷栏区（或容器的非背包区）。
     */
    private boolean isHotbarArea(int slotId) {
        return !(this.mc.player.currentScreenHandler instanceof PlayerScreenHandler)
            ? !this.isContainer(slotId)
            : slotId >= 36 && slotId < 45;
    }

    /**
     * 找可存放该物品的目标槽位：优先可合并，其次空格。
     *
     * @param inventoryArea true 背包区，false 快捷栏区
     */
    private int findTargetSlot(ItemStack stack, boolean inventoryArea) {
        ScreenHandler handler = this.mc.player.currentScreenHandler;
        for (Slot slot : handler.slots) {
            if ((!inventoryArea || this.isInventoryArea(slot.id))
                && (inventoryArea || this.isHotbarArea(slot.id))
                && slot.hasStack()
                && canMerge(slot.getStack(), stack)) {
                return slot.id;
            }
        }
        for (Slot slot : handler.slots) {
            if ((!inventoryArea || this.isInventoryArea(slot.id))
                && (inventoryArea || this.isHotbarArea(slot.id))
                && !slot.hasStack()) {
                return slot.id;
            }
        }
        return -1;
    }

    /**
     * 找与该物品相同的来源槽位。
     *
     * @param inventoryArea true 背包区，false 快捷栏区
     */
    private int findSourceSlot(ItemStack stack, boolean inventoryArea) {
        ScreenHandler handler = this.mc.player.currentScreenHandler;
        for (Slot slot : handler.slots) {
            if ((!inventoryArea || this.isInventoryArea(slot.id))
                && (inventoryArea || this.isHotbarArea(slot.id))
                && slot.hasStack()
                && isSame(slot.getStack(), stack)) {
                return slot.id;
            }
        }
        return -1;
    }

    private boolean isHeldShift() {
        long windowHandle = this.mc.getWindow().getHandle();
        return this.scrollMove.get() && GLFW.glfwGetKey(windowHandle, this.scrollMoveKey.get().getValue()) == 1;
    }

    private boolean isHeldAlt() {
        long windowHandle = this.mc.getWindow().getHandle();
        return this.sameClickMove.get() && GLFW.glfwGetKey(windowHandle, this.sameClickMoveKey.get().getValue()) == 1;
    }

    /**
     * 两个物品堆是否属于同一种物品（含内容、地图 id、自定义名称）。
     */
    public static boolean isSame(ItemStack left, ItemStack right) {
        if (!isSameItem(left, right)) {
            return false;
        }
        return !isSameMapId(left, right) ? false : isSameName(left, right);
    }

    /**
     * 两个物品堆是否同类且数量相同。
     */
    public static boolean isSameCount(ItemStack left, ItemStack right) {
        if (!isSameItem(left, right)) {
            return false;
        }
        if (left.getCount() != right.getCount()) {
            return false;
        }
        return !isSameMapId(left, right) ? false : isSameName(left, right);
    }

    /**
     * 比较物品类型与内部内容（不比较地图 id 与自定义名称）。
     */
    private static boolean isSameItem(ItemStack left, ItemStack right) {
        if (left.getItem() != right.getItem()) {
            return false;
        }
        if (left.getItem() == Items.OMINOUS_BOTTLE) {
            return Objects.equals(new ItemBo(left), new ItemBo(right));
        }
        return !HeItemUtils.isShulkerBox(left.getItem()) ? true : getShulkerContentKey(left).equals(getShulkerContentKey(right));
    }

    /**
     * 能否合并（同种物品且未达上限）。
     */
    public static boolean canMerge(ItemStack left, ItemStack right) {
        if (left.getItem() != right.getItem()) {
            return false;
        }
        if (left.getCount() >= left.getMaxCount()) {
            return false;
        }
        if (left.getItem() == Items.OMINOUS_BOTTLE && !Objects.equals(new ItemBo(left), new ItemBo(right))) {
            return false;
        }
        return !isSameMapId(left, right) ? false : isSameName(left, right);
    }

    /**
     * filled_map 需要比较地图 id。
     */
    private static boolean isSameMapId(ItemStack left, ItemStack right) {
        if (left.getItem() != Items.FILLED_MAP) {
            return true;
        }
        MapIdComponent leftId = left.get(DataComponentTypes.MAP_ID);
        MapIdComponent rightId = right.get(DataComponentTypes.MAP_ID);
        return leftId != null && rightId != null ? leftId.id() == rightId.id() : leftId == rightId;
    }

    private static String getDisplayName(ItemStack stack) {
        return stack.getName().getString();
    }

    /**
     * 比较自定义名称。
     */
    private static boolean isSameName(ItemStack left, ItemStack right) {
        Text leftName = left.getCustomName();
        Text rightName = right.getCustomName();
        if (leftName == null && rightName == null) {
            return true;
        }
        return leftName != null && rightName != null ? leftName.getString().equals(rightName.getString()) : false;
    }

    /**
     * 是否正在执行排序点击（供自动打印机等模块等待）。
     */
    public boolean isSortingInProgress() {
        return !this.sortClickTaskList.isEmpty();
    }

    @Override
    public void onDeactivate() {
        this.clearQueue();
    }
}

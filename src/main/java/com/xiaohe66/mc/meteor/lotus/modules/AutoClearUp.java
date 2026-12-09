package com.xiaohe66.mc.meteor.lotus.modules;

import com.xiaohe66.mc.meteor.lotus.bo.ItemBo;
import com.xiaohe66.mc.meteor.lotus.bo.StoragePos;
import com.xiaohe66.mc.meteor.lotus.modules.clearup.ClearUpMapping;
import com.xiaohe66.mc.meteor.lotus.modules.step.Steps;
import com.xiaohe66.mc.meteor.lotus.util.ConfigUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import com.xiaohe66.mc.meteor.lotus.util.HePosUtils;
import com.xiaohe66.mc.meteor.lotus.util.LotusUtils;
import com.xiaohe66.mc.meteor.lotus.util.ShulkerBoxReader;
import com.xiaohe66.mc.meteor.lotus.util.WarehouseHelper;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.screens.settings.ItemListSettingScreen;
import meteordevelopment.meteorclient.gui.screens.settings.ItemSettingScreen;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WSection;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.containers.WVerticalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.gui.widgets.pressable.WCheckbox;
import meteordevelopment.meteorclient.gui.widgets.pressable.WMinus;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.ItemListSetting;
import meteordevelopment.meteorclient.settings.ItemSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.state.BlockState;

public class AutoClearUp extends WarehouseModule {
    private final Setting<Integer> scanRange = sgGeneral.add(new IntSetting.Builder()
        .name("扫描范围")
        .description("检测展示框和箱子的范围")
        .defaultValue(50)
        .min(1)
        .sliderMax(100)
        .build());
    private final Setting<Integer> operationCount = sgGeneral.add(new IntSetting.Builder()
        .name("操作数")
        .description("每次操作的物品数量")
        .min(1)
        .sliderMax(27)
        .defaultValue(18)
        .build());
    private final Setting<Integer> takeEmptyCount = sgGeneral.add(new IntSetting.Builder()
        .name("拿取空盒数")
        .description("拿取空盒时, 需要拿的空盒数量")
        .min(1)
        .sliderMax(9)
        .defaultValue(2)
        .build());
    private final Setting<Item> emptyBoxMarker = sgGeneral.add(new ItemSetting.Builder()
        .name("空盒标识")
        .description("空盒箱子展示框上的物品")
        .filter(HeItemUtils::isShulkerBox)
        .defaultValue(Items.SHULKER_BOX)
        .build());
    private final Setting<Item> sortBoxMarker = sgGeneral.add(new ItemSetting.Builder()
        .name("待整理标识")
        .description("待整理箱子展示框上的物品")
        .filter(HeItemUtils::isShulkerBox)
        .defaultValue(Items.WHITE_SHULKER_BOX)
        .build());
    private final Setting<Item> unsortableMarker = sgGeneral.add(new ItemSetting.Builder()
        .name("无法整理标识")
        .description("无法整理箱子展示框上的物品")
        .filter(HeItemUtils::isShulkerBox)
        .defaultValue(Items.BLUE_SHULKER_BOX)
        .build());
    private final Setting<String> configPath = sgGeneral.add(new StringSetting.Builder()
        .name("散装物品配置")
        .description("散装物品分类配置文件路径(相对Lotus文件夹, 也可填绝对路径), 文件格式: {\"目标物品id\":[\"关联物品id\", ...]}, 修改后需重新初始化")
        .defaultValue("warehouse/mappings.json")
        .build());
    private final Setting<Boolean> initSetting = sgGeneral.add(new BoolSetting.Builder()
        .name("初始化")
        .description("使用前需要先初始化，保存所有箱子位置")
        .defaultValue(false)
        .onChanged(this::doInit)
        .build());
    private final Map<Item, ClearUpMapping> mappings = new LinkedHashMap<>();
    private final WarehouseHelper warehouseHelper = new WarehouseHelper();
    private StoragePos emptyPos;
    private StoragePos sortPos;
    private StoragePos unsortablePos;
    private StoragePos currentKit;
    private ItemBo currentItem;
    private Set<Item> currentRelatedItems;
    private StoragePos currentBreakKit;
    private boolean allDone;
    private int operationCounter = 0;

    public AutoClearUp() {
        super("S自动分类", "有价值物品打包、散装物品装箱, 需要在lotus简易仓库才可使用。由资深猎人<jiafog199>友情赞助开发");
        this.addStep(Steps.NEXT, this::dispatch);
        this.addStep(Steps.PUT_ITEM, this::putMappedItem);
        this.addStep(Steps.PUT_ITEM2, this::putSortItem);
        this.addStep(Steps.TAKE_ITEM, this::takeItem);
        this.addStep(Steps.PLACE_EMPTY_KIT, () -> this.placeEmptyKit(this.currentKit));
        this.addStep(Steps.TAKE_EMPTY_KIT, () -> this.takeEmptyKit(this.emptyPos, this.takeEmptyCount.get()));
        this.addStep(Steps.PUT_EMPTY_KIT, () -> this.putKit(this.emptyPos));
        this.addStep(Steps.TAKE_KIT, this::takeKit);
        this.addStep(Steps.PUT_KIT, this::putMappedKit);
        this.addStep(Steps.PUT_MISC_KIT, this::putMiscKit);
        this.addStep(Steps.PLACE_KIT, () -> this.placeKit(this.sortPos, this::containsMapped));
        this.addStep(Steps.BREAK_KIT, () -> this.breakKit(this.currentBreakKit));
    }

    @Override
    protected boolean useQuickStopKeybind() {
        return true;
    }

    @Override
    protected boolean allowQuickStop() {
        return this.step != Steps.WALKING;
    }

    @Override
    public void onActivate() {
        super.onActivate();
        if (!this.warehouseHelper.hasConfig()) {
            this.warning("启动前没有初始化, 自动初始化");
            this.doInit(true);
            if (!this.warehouseHelper.hasConfig()) {
                this.warning("自动初始化失败");
                this.toggle();
                return;
            }
        }

        this.allDone = false;
        this.dispatch();
    }

    private void doInit(Boolean condition) {
        if (Boolean.TRUE.equals(condition)) {
            this.initSetting.set(false);
            if (this.mc.player != null && this.mc.level != null) {
                boolean initialized = this.initWarehouse();
                if (!initialized) {
                    this.clearWarehouse();
                }
            } else {
                this.warning("玩家或世界未加载");
            }
        }
    }

    private boolean initWarehouse() {
        this.clearWarehouse();
        this.warehouseHelper.init(this.scanRange.get(), this.getEnabledMappings());
        Map<ItemBo, StoragePos> frameMap = HePosUtils.scanFrames(this.scanRange.get(), 4);
        this.sortPos = frameMap.remove(ItemBo.of(this.sortBoxMarker.get()));
        this.emptyPos = frameMap.remove(ItemBo.of(this.emptyBoxMarker.get()));
        this.unsortablePos = frameMap.remove(ItemBo.of(this.unsortableMarker.get()));
        if (this.emptyPos == null) {
            this.warning("未检测到<空盒位置>，请在对应展示框放置" + Names.get(this.emptyBoxMarker.get()));
            return false;
        } else if (this.sortPos == null) {
            this.warning("未检测到<待整理位置>，请在对应展示框放置" + Names.get(this.sortBoxMarker.get()));
            return false;
        } else if (this.unsortablePos == null) {
            this.warning("未检测到<无法整理位置>，请在对应展示框放置" + Names.get(this.unsortableMarker.get()));
            return false;
        } else {
            this.info("初始化完毕！");
            return true;
        }
    }

    private void dispatch() {
        List<ItemEntity> itemEntities = this.mc.level
            .getEntitiesOfClass(ItemEntity.class, this.mc.player.getBoundingBox().inflate(5.0), value -> HeItemUtils.isShulkerBox(value.getItem().getItem()));
        if (!itemEntities.isEmpty()) {
            ItemEntity itemEntity = itemEntities.getFirst();
            BlockPos blockPos = null;
            if (itemEntity.getY() != this.mc.player.getBlockY()) {
                blockPos = HePosUtils.getBlockPos(itemEntity.position());
            }

            if (blockPos == null) {
                blockPos = itemEntity.blockPosition();
            }

            this.gotoTargetIfNeed(blockPos, 0, Steps.NEXT, "捡kit");
        } else {
            int emptyCount = 0;
            int lastSlot = -1;

            while (true) {
                ShulkerBoxReader reader = this.findShulkerInPlayer(reader2 -> true);
                if (reader == null) {
                    break;
                }

                int curSlot = this.getCurPlayerSlot();
                if (lastSlot == curSlot) {
                    break;
                }

                if (lastSlot == -1) {
                    lastSlot = curSlot;
                }

                if (reader.isEmpty()) {
                    if (++emptyCount >= this.takeEmptyCount.get()) {
                        this.step = Steps.PUT_EMPTY_KIT;
                        return;
                    }
                } else {
                    if (reader.isSameItem()) {
                        ItemBo kitItemBo = reader.getFirstItemBo();
                        if (this.warehouseHelper.isMapped(kitItemBo)) {
                            this.step = Steps.PUT_KIT;
                        } else {
                            this.step = Steps.PUT_MISC_KIT;
                        }

                        return;
                    }

                    Map<ItemBo, Integer> qtyMap = reader.readItemQtyMap();
                    boolean noMapped = true;

                    for (Entry<ItemBo, Integer> entry : qtyMap.entrySet()) {
                        if (this.warehouseHelper.isMapped(entry.getKey())) {
                            noMapped = false;
                            break;
                        }
                    }

                    if (noMapped) {
                        this.step = Steps.PUT_MISC_KIT;
                        return;
                    }
                }
            }

            Set<Integer> excludeSlots = Set.of(this.mc.player.getInventory().getSelectedSlot());
            Map<ItemBo, Integer> playerItems = HeInvUtils.countItems(excludeSlots, null);
            ItemBo mappedItemBo = this.warehouseHelper.findNearestMapped(playerItems.keySet());
            if (mappedItemBo != null) {
                this.currentKit = this.warehouseHelper.getMappedPosition(mappedItemBo);
                this.currentRelatedItems = this.warehouseHelper.getRelatedItems(mappedItemBo.getItem());
                this.step = Steps.PUT_ITEM2;
            } else {
                mappedItemBo = this.warehouseHelper.findNearestUnmapped(playerItems.keySet());
                if (mappedItemBo != null) {
                    this.currentKit = this.warehouseHelper.getUnmappedPosition(mappedItemBo);
                    this.currentItem = mappedItemBo;
                    this.step = Steps.PUT_ITEM;
                } else if (this.allDone) {
                    this.warning("分类完成");
                    this.toggle();
                } else {
                    this.operationCounter = 0;
                    this.step = Steps.TAKE_ITEM;
                }
            }
        }
    }

    private void putMappedKit() {
        ShulkerBoxReader reader = this.findShulkerInPlayer(reader2 -> {
            if (reader2.isSameItem()) {
                ItemBo kitItemBo = reader2.getFirstItemBo();
                return this.warehouseHelper.isMapped(kitItemBo);
            } else {
                return false;
            }
        });
        if (reader == null) {
            this.delayNext(Steps.NEXT);
        } else {
            ItemBo kitItemBo = reader.getFirstItemBo();
            StoragePos pos = this.warehouseHelper.getUnmappedPosition(kitItemBo);
            if (pos == null) {
                pos = this.warehouseHelper.getMappedPosition(kitItemBo);
            }

            if (this.notInOperationRange(pos)) {
                this.gotoTarget(pos.getBtnPos(), 0, Steps.PUT_KIT);
            } else {
                this.openChest(pos.getPutPos(), value -> {
                    if (this.isContainerFull()) {
                        this.breakStep("箱子满了");
                    } else {
                        InvUtils.shiftClick().slot(this.getCurPlayerSlot());
                        this.setDelay();
                    }
                });
            }
        }
    }

    private void putMiscKit() {
        ShulkerBoxReader reader = this.findShulkerInPlayer(reader2 -> {
            if (reader2.isEmpty()) {
                return false;
            } else if (reader2.isSameItem()) {
                ItemBo kitItemBo = reader2.getFirstItemBo();
                return !this.warehouseHelper.isMapped(kitItemBo);
            } else {
                Map<ItemBo, Integer> qtyMap = reader2.readItemQtyMap();

                for (Entry<ItemBo, Integer> entry : qtyMap.entrySet()) {
                    if (this.warehouseHelper.isMapped(entry.getKey())) {
                        return false;
                    }
                }

                return true;
            }
        });
        if (reader == null) {
            this.delayNext(Steps.NEXT);
        } else if (this.notInOperationRange(this.unsortablePos)) {
            this.gotoTarget(this.unsortablePos.getBtnPos(), 0, Steps.PUT_MISC_KIT);
        } else {
            this.openChest(this.unsortablePos.getPutPos(), value -> {
                if (this.isContainerFull()) {
                    this.breakStep("箱子满了");
                } else {
                    InvUtils.shiftClick().slot(this.getCurPlayerSlot());
                    this.setDelay();
                }
            });
        }
    }

    private void takeKit() {
        if (this.operationCounter >= this.operationCount.get()) {
            this.delayNext(Steps.NEXT);
        } else if (this.notInOperationRange(this.sortPos)) {
            this.gotoTarget(this.sortPos.getBtnPos(), 0, Steps.TAKE_KIT);
        } else {
            this.openChest(this.sortPos.getTakePos(), value -> {
                ItemStack stack = this.nextScreenStack(value2 -> {
                    ItemBo itemBo = new ItemBo(value2);
                    return this.warehouseHelper.isMapped(itemBo);
                });
                if (!stack.isEmpty()) {
                    this.info("拿取物品: " + Names.get(stack));
                    InvUtils.shiftClick().slotId(this.getCurScreenSlot());
                    this.setDelay();
                    this.operationCounter++;
                } else {
                    ShulkerBoxReader reader = this.findShulkerInScreen(this::containsMapped);
                    if (reader == null) {
                        this.allDone = true;
                        this.delayNext(Steps.NEXT);
                    } else {
                        this.info("拿取kit");
                        InvUtils.shiftClick().slotId(this.getCurScreenSlot());
                        this.delayCloseNext(Steps.PLACE_KIT);
                    }
                }
            });
        }
    }

    private void takeItem() {
        if (this.operationCounter >= this.operationCount.get()) {
            this.delayNext(Steps.NEXT);
        } else {
            BlockState blockState = this.mc.level.getBlockState(this.sortPos.getKitPos());
            if (blockState.isAir()) {
                this.delayNext(Steps.PLACE_KIT);
            } else if (!(blockState.getBlock() instanceof ShulkerBoxBlock)) {
                this.breakStep("<kit位置>被占用");
            } else if (this.notInOperationRange(this.sortPos)) {
                this.gotoTarget(this.sortPos.getBtnPos(), 0, Steps.TAKE_ITEM);
            } else {
                this.openChest(this.sortPos.getKitPos(), value -> {
                    ItemStack stack = this.nextScreenStack(value2 -> {
                        ItemBo itemBo = new ItemBo(value2);
                        return this.warehouseHelper.isMapped(itemBo);
                    });
                    if (stack.isEmpty()) {
                        this.currentBreakKit = this.sortPos;
                        this.delayCloseNext(Steps.BREAK_KIT);
                    } else {
                        this.info("拿取物品: " + Names.get(stack));
                        InvUtils.shiftClick().slotId(this.getCurScreenSlot());
                        this.setDelay();
                        this.operationCounter++;
                    }
                });
            }
        }
    }

    private void putMappedItem() {
        BlockState blockState = this.mc.level.getBlockState(this.currentKit.getKitPos());
        if (blockState.isAir()) {
            this.delayNext(Steps.PLACE_EMPTY_KIT);
        } else if (!(blockState.getBlock() instanceof ShulkerBoxBlock)) {
            this.breakStep("<kit位置>被占用");
        } else if (this.notInOperationRange(this.currentKit)) {
            this.gotoTarget(this.currentKit.getBtnPos(), 0, Steps.PUT_ITEM);
        } else {
            ItemStack stack = this.findPlayerStack(value -> this.isNotSelectedSlot() && new ItemBo(value).equals(this.currentItem));
            if (stack.isEmpty()) {
                this.delayNext(Steps.NEXT);
            } else {
                this.openChest(this.currentKit.getKitPos(), value2 -> {
                    if (this.isContainerFull()) {
                        this.info("[%s]盒子满了", this.currentItem.getName());
                        this.currentBreakKit = this.currentKit;
                        this.delayCloseNext(Steps.BREAK_KIT);
                    } else {
                        InvUtils.shiftClick().slot(this.getCurPlayerSlot());
                        this.setDelay();
                    }
                });
            }
        }
    }

    private void putSortItem() {
        if (this.notInOperationRange(this.currentKit)) {
            this.gotoTarget(this.currentKit.getBtnPos(), 0, Steps.PUT_ITEM2);
        } else {
            ItemStack stack = this.findPlayerStack(value -> this.isNotSelectedSlot() && this.currentRelatedItems.contains(value.getItem()));
            if (stack.isEmpty()) {
                this.delayNext(Steps.NEXT);
            } else {
                this.openChest(this.currentKit.getPutPos(), value2 -> {
                    if (this.isContainerFull()) {
                        this.warning("箱子满了, 等待一会……");
                        this.setDelay(this.delay.get() * 10);
                    } else {
                        InvUtils.shiftClick().slot(this.getCurPlayerSlot());
                        this.setDelay();
                    }
                });
            }
        }
    }

    @Override
    public CompoundTag toTag() {
        CompoundTag nbtCompound = super.toTag();
        ListTag nbtList = new ListTag();

        for (ClearUpMapping mapping : this.mappings.values()) {
            nbtList.add(mapping.toTag());
        }

        nbtCompound.put("clearUpMappings", nbtList);
        return nbtCompound;
    }

    @Override
    public Module fromTag(CompoundTag nbtCompound) {
        super.fromTag(nbtCompound);
        if (nbtCompound.contains("clearUpMappings")) {
            ListTag nbtList = nbtCompound.getListOrEmpty("clearUpMappings");
            this.mappings.clear();

            for (Tag nbtElement : nbtList) {
                if (nbtElement instanceof CompoundTag elementCompound) {
                    ClearUpMapping mapping = new ClearUpMapping().loadFromTag(elementCompound);
                    this.mappings.put(mapping.getTargetItem(), mapping);
                }
            }
        }

        return this;
    }

    @Override
    public WWidget getWidget(GuiTheme guiTheme) {
        WVerticalList wVerticalList = guiTheme.verticalList();
        this.buildWidget(guiTheme, wVerticalList);
        return wVerticalList;
    }

    private void buildWidget(GuiTheme guiTheme, WVerticalList wVerticalList) {
        WSection wSection = wVerticalList.add(guiTheme.section("散装物品分类 (" + this.mappings.size() + ")")).expandX().widget();
        WTable wTable = wSection.add(guiTheme.table()).expandX().widget();

        for (ClearUpMapping mapping : new ArrayList<>(this.mappings.values())) {
            Item item = mapping.getTargetItem();
            ItemStack stack = mapping.getTargetItem().getDefaultInstance();
            wTable.add(guiTheme.item(stack));
            WButton wButton = wTable.add(guiTheme.button(Names.get(mapping.getTargetItem()))).expandX().widget();
            wButton.action = () -> {
                ItemSetting itemSetting = new ItemSetting.Builder()
                    .name("target-item")
                    .description("")
                    .defaultValue(mapping.getTargetItem())
                    .onChanged(value -> {
                        this.mappings.remove(item);
                        mapping.setTargetItem(value);
                        this.mappings.put(value, mapping);
                        wVerticalList.clear();
                        this.buildWidget(guiTheme, wVerticalList);
                    })
                    .build();
                this.mc.setScreen(new ItemSettingScreen(guiTheme, itemSetting));
            };
            String text = mapping.getRelatedItems().isEmpty() ? "空" : mapping.getRelatedItems().size() + " 个物品";
            WButton relatedButton = wTable.add(guiTheme.button(text)).expandX().widget();
            relatedButton.action = () -> {
                ItemListSetting itemListSetting = new ItemListSetting.Builder()
                    .name("related-items")
                    .description("")
                    .defaultValue(mapping.getRelatedItems().toArray(new Item[0]))
                    .onChanged(value2 -> mapping.setRelatedItems(new HashSet<>(value2)))
                    .build();
                ItemListSettingScreen itemListSettingScreen = new ItemListSettingScreen(guiTheme, itemListSetting);
                itemListSettingScreen.onClosed(() -> {
                    wVerticalList.clear();
                    this.buildWidget(guiTheme, wVerticalList);
                });
                this.mc.setScreen(itemListSettingScreen);
            };
            WCheckbox wCheckbox = wTable.add(guiTheme.checkbox(mapping.isEnabled())).widget();
            wCheckbox.action = () -> mapping.setEnabled(wCheckbox.checked);
            WMinus wMinus = wTable.add(guiTheme.minus()).widget();
            wMinus.action = () -> {
                this.mappings.remove(mapping.getTargetItem());
                wVerticalList.clear();
                this.buildWidget(guiTheme, wVerticalList);
            };
            wTable.row();
        }

        WTable wTable2 = wVerticalList.add(guiTheme.table()).expandX().widget();
        WButton addButton = wTable2.add(guiTheme.button("新增分类")).expandX().widget();
        addButton.action = () -> {
            this.mappings.put(Items.AIR, new ClearUpMapping());
            wVerticalList.clear();
            this.buildWidget(guiTheme, wVerticalList);
        };
        WButton importButton = wTable2.add(guiTheme.button("导入配置")).expandX().widget();
        importButton.action = () -> {
            this.warning("导入配置");
            this.mappings.clear();
            Map<Item, ClearUpMapping> loaded = ConfigUtils.loadMappings(this.configPath.get());
            this.mappings.putAll(loaded);
            this.warning("已加载散装物品分类: " + loaded.size() + " 组");
            wVerticalList.clear();
            this.buildWidget(guiTheme, wVerticalList);
        };
        WButton exportButton = wTable2.add(guiTheme.button("导出配置")).expandX().widget();
        exportButton.action = () -> {
            this.warning("导出配置");
            ConfigUtils.saveMappings(this.configPath.get(), this.mappings);
        };
        WButton openFolderButton = wTable2.add(guiTheme.button("打开配置文件夹")).expandX().widget();
        openFolderButton.action = () -> {
            File file = ConfigUtils.resolveConfigPath(this.configPath.get()).getParent().toFile();
            LotusUtils.openFolder(file);
        };
        wTable2.row();
    }

    private boolean containsMapped(ShulkerBoxReader reader) {
        Map<ItemBo, Integer> lookup = reader.readItemQtyMap();
        Iterator<Entry<ItemBo, Integer>> iterator = lookup.entrySet().iterator();
        if (iterator.hasNext()) {
            Entry<ItemBo, Integer> entry = iterator.next();
            ItemBo itemBo2 = entry.getKey();
            return this.warehouseHelper.isMapped(itemBo2);
        } else {
            return false;
        }
    }

    private boolean isNotSelectedSlot() {
        return this.getCurPlayerSlot() != this.mc.player.getInventory().getSelectedSlot();
    }

    private void clearWarehouse() {
        this.warehouseHelper.clear();
        this.sortPos = null;
        this.emptyPos = null;
        this.unsortablePos = null;
        this.currentKit = null;
        this.currentItem = null;
        this.currentRelatedItems = null;
    }

    @Override
    public void onDeactivate() {
        super.onDeactivate();
        this.currentKit = null;
        this.operationCounter = 0;
        HeInvUtils.closeCurScreen();
    }

    public Map<Item, ClearUpMapping> getEnabledMappings() {
        HashMap<Item, ClearUpMapping> result = new HashMap<>();

        for (Entry<Item, ClearUpMapping> entry : this.mappings.entrySet()) {
            if (entry.getValue().isEnabled()) {
                result.put(entry.getKey(), entry.getValue());
            }
        }

        return result;
    }
}

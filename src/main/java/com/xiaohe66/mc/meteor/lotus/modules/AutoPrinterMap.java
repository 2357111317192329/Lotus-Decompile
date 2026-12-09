package com.xiaohe66.mc.meteor.lotus.modules;

import com.xiaohe66.mc.meteor.lotus.modules.step.Step;
import com.xiaohe66.mc.meteor.lotus.modules.step.Steps;
import com.xiaohe66.mc.meteor.lotus.util.HeBlockUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeRotationUtils;
import com.xiaohe66.mc.meteor.lotus.util.LotusUtils;
import com.xiaohe66.mc.meteor.lotus.util.NumberNameComparator;

import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.data.SchematicHolder;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacementManager;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import meteordevelopment.meteorclient.MeteorClient;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.containers.WVerticalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.StringSetting;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.meteorclient.utils.player.SlotUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundRenameItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.CartographyTableMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;

public class AutoPrinterMap extends WalkModule {
    public final Setting<Integer> extraSupplyAmount = sgGeneral.add(new IntSetting.Builder()
        .name("额外补货量")
        .description("补货时, 至少多补的数量")
        .min(0)
        .sliderMax(64)
        .defaultValue(32)
        .build());
    private final Setting<Boolean> autoNaming = sgGeneral.add(new BoolSetting.Builder()
        .name("自动命名")
        .description("自动将成品地图画按投影名称命名")
        .defaultValue(true)
        .build());
    private final Setting<Integer> pauseTicks = sgGeneral.add(new IntSetting.Builder()
        .name("暂停时间(tick)")
        .description("画完一张后的暂停时间")
        .min(0)
        .sliderMax(2000)
        .defaultValue(200)
        .build());
    private final Setting<String> schematicPath = sgGeneral.add(new StringSetting.Builder()
        .name("投影路径(相对)")
        .description("投影文件相对schematics文件夹的路径, 修改后会自动获取目录下的投影")
        .defaultValue("lotus/map")
        .onChanged(this::updateSchematicNames)
        .build());
    private final Setting<String> schematicName = sgGeneral.add(new StringSetting.Builder()
        .name("投影名称")
        .description("需要打印投影的文件名称, 不要带扩展名, 多个使用英文逗号分开")
        .build());
    final Setting<Boolean> renderMapRegion = sgGeneral.add(new BoolSetting.Builder()
        .name("渲染地图画区块")
        .description("在玩家所在高度渲染当前地图画区块(128x128)的边框, 不受模块开关限制, 初始化失败时会自动开启")
        .defaultValue(false)
        .build());
    private final Setting<Boolean> initSetting = sgGeneral.add(new BoolSetting.Builder()
        .name("初始化")
        .description("使用前需要先初始化")
        .defaultValue(false)
        .onChanged(this::initScan)
        .build());

    private static final SchematicPlacementManager placementManager = DataManager.getSchematicPlacementManager();
    private static final int MAP_SIZE = 128;
    private static final int SCAN_RADIUS = 2;
    static final Color REGION_OUTLINE_COLOR = Color.ORANGE;
    static final Color REGION_FILL_COLOR = new Color(255, 170, 0, 45);

    private final Map<Item, List<BlockPos>> itemChestPosMap;
    private final List<List<BlockPos>> printRows;
    private final Map<Item, Integer> rowNeedCount;
    private final Map<Item, Integer> restockList;
    private final List<BlockPos> breakQueue;
    private final AutoPrinterMapRenderListener renderListener = new AutoPrinterMapRenderListener(this);
    private BlockPos mapOrigin;
    private BlockPos mapCenter;
    private BlockPos supplyChestPos;
    private BlockPos outputChestPos;
    private BlockPos cartographyTablePos;
    private BlockPos anvilPos;
    private String mapName;
    private Item restockItem;
    private int restockAmount;
    private BlockPos restockPos;
    private BlockPos currentBreakPos;
    private boolean sortingInProgress;
    private WorldSchematic schematicWorld;
    private int currentRow;
    private int rowIndex;
    private BlockPos currentPrintPos;

    public AutoPrinterMap() {
        super("M制图师", "自动打印地图画(仅地毯), 需要搭配<Lotus-制图平台>使用, 投影原点必须是左上角。补给箱需提供空地图、玻璃板、铁砧和经验瓶。由<1n8>友情协助开发。");
        this.itemChestPosMap = new HashMap<>();
        this.printRows = new LinkedList<>();
        this.rowNeedCount = new HashMap<>();
        this.restockList = new HashMap<>();
        this.breakQueue = new ArrayList<>();
        MeteorClient.EVENT_BUS.subscribe(this.renderListener);
        this.addStep(Steps.LOAD_SCHEMATIC, this::loadSchematic);
        this.addStep(Steps.CHECK_BACKPACK, this::checkBackpack);
        this.addStep(Steps.TAKE_ITEM, this::restock);
        this.addStep(Steps.READY, this::prepare);
        this.addStep(Steps.NEXT, this::movement);
        this.addStep(Steps.BREAK, this::breakWrongBlocks);
        this.addStep(Steps.OPEN_PRINTER, this::openPrinter);
        this.addStep(Steps.SUPPLY, this::supply);
        this.addStep(Steps.DRAW, this::drawMap);
        this.addStep(Steps.USE, this::anvilNaming);
        this.addStep(Steps.LOCK, this::lockMap);
        this.addStep(Steps.PUT, this::putMap);
        this.addStep(Steps.SORT, this::sortInventory);
    }

    @Override
    protected boolean useQuickStopKeybind() {
        return true;
    }

    @Override
    protected boolean allowQuickStop() {
        return this.step != Steps.WALKING && this.step != Steps.NEXT;
    }

    @Override
    public void onActivate() {
        if (this.printRows.isEmpty()) {
            this.warning("启动前没有初始化, 自动初始化");
            this.initScan(true);
            if (this.printRows.isEmpty()) {
                this.warning("自动初始化失败");
                this.toggle();
                return;
            }
        }
        super.onActivate();
        LotusUtils.enableFreeLook();
        this.warning("延迟启动...");
        this.delayStart(Steps.LOAD_SCHEMATIC);
    }

    @Override
    public void onDeactivate() {
        super.onDeactivate();
        LotusUtils.stopPrinter();
        LotusUtils.disableFreeLook();
        this.resetState();
    }

    @Override
    public WWidget getWidget(GuiTheme guiTheme) {
        WVerticalList list = guiTheme.verticalList();
        WTable table = (WTable)list.add(guiTheme.table()).expandX().widget();
        WButton schematicButton = (WButton)table.add(guiTheme.button("打开投影目录")).expandX().widget();
        schematicButton.action = () -> {
            Path path = DataManager.getSchematicsBaseDirectory();
            File file = path.toFile();
            LotusUtils.openFolder(file);
        };
        WButton mapButton = (WButton)table.add(guiTheme.button("打开地图画目录")).expandX().widget();
        mapButton.action = () -> {
            File file = this.ensureSchematicDirectory().toFile();
            LotusUtils.openFolder(file);
        };
        return list;
    }

    private void prepare() {
        this.resetState();
        this.currentRow = 0;
        this.rowIndex = 0;
        this.schematicWorld = SchematicWorldHandler.getSchematicWorld();
        this.preparePrinter();
        this.countRowNeeds();
    }

    private void movement() {
        List<BlockPos> toPlaceList = null;
        while (true) {
            List<BlockPos> rowPosList = this.printRows.get(this.currentRow);
            this.currentPrintPos = rowPosList.get(this.rowIndex);
            List<BlockPos> scanPosList = this.getScanPositions(this.currentPrintPos);
            toPlaceList = new ArrayList<>(scanPosList.size());
            for (BlockPos pos : scanPosList) {
                BlockState schematicState = this.schematicWorld.getBlockState(pos);
                if (schematicState.isAir()) continue;
                BlockState worldState = this.mc.level.getBlockState(pos);
                Item item = schematicState.getBlock().asItem();
                if (item == worldState.getBlock().asItem()) continue;
                if (!worldState.isAir() && worldState.getBlock() != Blocks.WATER) {
                    this.breakQueue.add(pos);
                    continue;
                }
                toPlaceList.add(pos);
            }
            if (!this.breakQueue.isEmpty()) {
                LotusUtils.stopPrinter();
                this.step = Steps.BREAK;
                return;
            }
            if (!toPlaceList.isEmpty()) break;
            ++this.rowIndex;
            if (this.rowIndex >= rowPosList.size()) {
                this.countRowNeeds();
                return;
            }
        }
        AABB playerBox = this.mc.player.getBoundingBox();
        if (!playerBox.intersects(new AABB(this.currentPrintPos))) {
            this.gotoTarget(this.currentPrintPos, 0, Steps.NEXT);
            return;
        }
        boolean blocked = true;
        BlockPos moveTarget = null;
        for (BlockPos pos : toPlaceList) {
            BlockState schematicState = this.schematicWorld.getBlockState(pos);
            Item item = schematicState.getBlock().asItem();
            ItemStack foundStack = this.findPlayerStack(itemStack -> itemStack.getItem() == item);
            if (foundStack.isEmpty()) {
                this.info("缺少物品, 重新检查物品量");
                this.countRowNeeds();
                return;
            }
            if (playerBox.intersects(new AABB(pos))) continue;
            blocked = false;
            if (this.currentRow % 2 == 0) {
                if (pos.getX() < this.currentPrintPos.getX() - 2) {
                    moveTarget = pos;
                }
            } else if (pos.getX() > this.currentPrintPos.getX() + 2) {
                moveTarget = pos;
            }
        }
        if (!blocked) {
            if (moveTarget != null) {
                this.info("检测到前面出现错误, 回去修复");
                --this.rowIndex;
            }
            return;
        }
        this.info("可能挡住脚下了, 尝试移动");
        int[] horizontalOffsets = this.currentRow % 2 == 0 ? new int[]{-1, -2, 1, 2} : new int[]{1, 1, -2};
        BlockPos movePos = null;
        for (int horizontalOffset : horizontalOffsets) {
            BlockPos checkPos = this.currentPrintPos.offset(horizontalOffset, 0, 0);
            BlockState checkSchematicState = this.schematicWorld.getBlockState(checkPos);
            if (checkSchematicState.isAir() || HeItemUtils.isCarpet(this.mc.level.getBlockState(checkPos).getBlock().asItem())) {
                movePos = checkPos;
                break;
            }
        }
        if (movePos == null) {
            this.warning("找不到可以移动的位置...");
            return;
        }
        this.gotoTarget(movePos, 0, Steps.NEXT);
    }

    private void putMap() {
        ItemStack filledMapStack = this.findPlayerStack(itemStack -> itemStack.getItem() == Items.FILLED_MAP);
        if (filledMapStack.isEmpty()) {
            this.closeScreen();
            this.removeCurrentSchematic();
            this.step = Steps.LOAD_SCHEMATIC;
            this.info("暂停一会, 等待水收回...");
            this.setDelay(this.pauseTicks.get());
            return;
        }
        MapItemSavedData mapState = MapItem.getSavedData(filledMapStack, this.mc.level);
        if (!mapState.locked) {
            this.step = Steps.LOCK;
            return;
        }
        if (this.autoNaming.get()) {
            Component customName = filledMapStack.get(DataComponents.CUSTOM_NAME);
            if (customName == null || !this.mapName.equals(customName.getString())) {
                this.step = Steps.USE;
                return;
            }
        }
        BlockPos targetPos = this.atPlayerY(this.outputChestPos);
        if (this.isTooFar(targetPos, 1.0)) {
            this.info("前往放入成品");
            this.gotoTarget(targetPos, 0, Steps.PUT);
            return;
        }
        this.openChest(this.outputChestPos, screenHandler -> {
            this.info("放入成品地图");
            InvUtils.shiftClick().slot(this.getCurPlayerSlot());
            this.setDelay();
        });
    }

    private void lockMap() {
        if (this.mc.level.getBlockState(this.cartographyTablePos).getBlock() != Blocks.CARTOGRAPHY_TABLE) {
            this.warning("制图台位置错误, 稍后重启");
            this.restartFrom(Steps.LOCK);
            return;
        }
        BlockPos targetPos = this.atPlayerY(this.cartographyTablePos);
        if (this.isTooFar(targetPos, 1.0)) {
            this.info("前往制图台");
            this.gotoTarget(targetPos, 0, Steps.LOCK);
            return;
        }
        if (this.mc.player.containerMenu instanceof InventoryMenu) {
            if (targetPos != this.cartographyTablePos) {
                HeBlockUtils.open(this.cartographyTablePos, Direction.UP);
            } else {
                HeBlockUtils.open(this.cartographyTablePos);
            }
            this.setDelay();
            return;
        }
        AbstractContainerMenu screenHandler = this.mc.player.containerMenu;
        if (screenHandler instanceof CartographyTableMenu cartographyHandler) {
            if (cartographyHandler.getSlot(0).getItem().isEmpty()) {
                ItemStack filledMapStack = this.findPlayerStack(itemStack -> itemStack.getItem() == Items.FILLED_MAP);
                if (filledMapStack.isEmpty()) {
                    this.warning("身上没有已绘制的地图, 重新绘制");
                    this.closeNext(Steps.SUPPLY);
                    return;
                }
                MapItemSavedData mapState = MapItem.getSavedData(filledMapStack, this.mc.level);
                if (mapState.locked) {
                    this.info("已锁定, 不需要锁定");
                    this.closeNext(Steps.USE);
                    return;
                }
                InvUtils.shiftClick().slot(this.getCurPlayerSlot());
            } else if (cartographyHandler.getSlot(1).getItem().isEmpty()) {
                ItemStack glassPaneStack = this.findPlayerStack(itemStack -> itemStack.getItem() == Items.GLASS_PANE);
                if (glassPaneStack.isEmpty()) {
                    this.warning("身上没有玻璃板, 去补给");
                    this.closeNext(Steps.SUPPLY);
                    return;
                }
                InvUtils.shiftClick().slot(this.getCurPlayerSlot());
            } else if (!cartographyHandler.getSlot(2).getItem().isEmpty()) {
                this.info("锁定地图");
                InvUtils.shiftClick().slotId(2);
                this.closeNext(this.autoNaming.get() ? Steps.USE : Steps.PUT);
            }
            this.setDelay();
        }
    }

    private void anvilNaming() {
        if (!this.autoNaming.get()) {
            this.putMap();
            return;
        }
        AbstractContainerMenu screenHandler = this.mc.player.containerMenu;
        if (screenHandler instanceof AnvilMenu anvilHandler) {
            if (anvilHandler.getSlot(0).getItem().isEmpty()) {
                ItemStack mapStack = this.findPlayerStack(this::needsNaming);
                if (mapStack.isEmpty()) {
                    this.closeNext(Steps.PUT);
                    return;
                }
                InvUtils.shiftClick().slot(this.getCurPlayerSlot());
            } else {
                ItemStack resultStack = anvilHandler.getSlot(2).getItem();
                Component resultName = resultStack.get(DataComponents.CUSTOM_NAME);
                if (resultName != null && this.mapName.equals(resultName.getString())) {
                    this.info("命名完成: %s", this.mapName);
                    InvUtils.shiftClick().slotId(2);
                    this.closeNext(Steps.PUT);
                    return;
                }
                this.info("命名地图: %s", this.mapName);
                anvilHandler.setItemName(this.mapName);
                if (this.mc.screen instanceof AnvilScreen anvilScreen) {
                    anvilScreen.name.setValue(this.mapName);
                    anvilScreen.name.setCursorPosition(this.mapName.length());
                }
                this.mc.getConnection().send(new ServerboundRenameItemPacket(this.mapName));
            }
            this.setDelay();
        } else if (this.mc.player.experienceLevel < 1) {
            ItemStack xpStack = this.findPlayerStack(itemStack -> itemStack.getItem() == Items.EXPERIENCE_BOTTLE);
            if (xpStack.isEmpty()) {
                this.info("缺少XP, 前往补给");
                this.step = Steps.SUPPLY;
            } else {
                HeInvUtils.swapTo(this.getCurPlayerSlot());
                Rotations.rotate(this.mc.player.getYRot(), 90.0, () -> this.mc.gameMode.useItem(this.mc.player, InteractionHand.MAIN_HAND));
                this.setDelay(20);
            }
        } else {
            BlockPos targetPos = this.atPlayerY(this.anvilPos);
            if (this.isTooFar(targetPos, 1.0)) {
                this.info("前往铁砧");
                this.gotoTarget(targetPos, 0, Steps.USE);
            } else if (!(this.mc.level.getBlockState(this.anvilPos).getBlock() instanceof AnvilBlock)) {
                ItemStack anvilStack = this.findPlayerStack(itemStack -> itemStack.getItem() == Items.ANVIL);
                if (anvilStack.isEmpty()) {
                    this.info("铁砧损坏且背包没有铁砧, 前往补给");
                    this.step = Steps.SUPPLY;
                } else {
                    this.info("补放铁砧");
                    HeInvUtils.swapTo(this.getCurPlayerSlot());
                    HeBlockUtils.clickAdjacentBlock(this.anvilPos);
                    this.setDelay();
                }
            } else if (this.mc.player.containerMenu instanceof InventoryMenu) {
                if (targetPos != this.anvilPos) {
                    HeBlockUtils.open(this.anvilPos, Direction.UP);
                } else {
                    HeBlockUtils.open(this.anvilPos);
                }
                this.setDelay();
            }
        }
    }

    private boolean needsNaming(ItemStack stack) {
        if (stack.getItem() != Items.FILLED_MAP) {
            return false;
        }
        Component customName = stack.get(DataComponents.CUSTOM_NAME);
        return customName == null || !this.mapName.equals(customName.getString());
    }

    private void drawMap() {
        ItemStack filledMapStack = this.findPlayerStack(itemStack -> itemStack.getItem() == Items.FILLED_MAP);
        if (!filledMapStack.isEmpty()) {
            this.warning("地图绘制完成");
            this.step = Steps.LOCK;
            return;
        }
        if (!(this.mc.player.containerMenu instanceof InventoryMenu)) {
            this.closeNext(Steps.DRAW);
            return;
        }
        ItemStack emptyMapStack = this.findPlayerStack(itemStack -> itemStack.getItem() == Items.MAP);
        if (emptyMapStack.isEmpty()) {
            this.step = Steps.SUPPLY;
            return;
        }
        if (this.isTooFar(this.mapCenter, 2.0)) {
            this.warning("前往地图中心");
            this.gotoTarget(this.mapCenter, 1, Steps.DRAW);
            return;
        }
        int slot = this.getCurPlayerSlot();
        if (slot != this.mc.player.getInventory().getSelectedSlot()) {
            HeInvUtils.swapTo(slot);
            this.setDelay();
            return;
        }
        this.warning("绘制地图, 并等待加载...");
        this.mc.gameMode.useItem(this.mc.player, InteractionHand.MAIN_HAND);
        this.setDelay(this.pauseTicks.get());
    }

    private void supply() {
        Inventory inventory = this.mc.player.getInventory();
        boolean hasEmptyMaps = false;
        boolean hasGlassPanes = false;
        boolean hasAnvils = false;
        boolean hasXpBottles = false;
        for (int slotIndex = 0; slotIndex < 36; slotIndex++) {
            Item item = inventory.getItem(slotIndex).getItem();
            if (item == Items.GLASS_PANE) {
                hasGlassPanes = true;
            } else if (item == Items.MAP) {
                hasEmptyMaps = true;
            } else if (item == Items.ANVIL) {
                hasAnvils = true;
            } else if (item == Items.EXPERIENCE_BOTTLE) {
                hasXpBottles = true;
            }
        }
        boolean needAnvil = !hasAnvils && !(this.mc.level.getBlockState(this.anvilPos).getBlock() instanceof AnvilBlock);
        boolean needXp = !hasXpBottles && this.mc.player.experienceLevel < 1;
        if (hasEmptyMaps && hasGlassPanes && !needAnvil && !needXp) {
            this.closeNext(Steps.DRAW);
            return;
        }
        BlockPos supplyTargetPos = this.atPlayerY(this.supplyChestPos);
        if (this.isTooFar(supplyTargetPos, 1.0)) {
            this.info("前往补给");
            this.gotoTarget(supplyTargetPos, 0, Steps.SUPPLY);
            return;
        }
        boolean needsEmptyMaps = !hasEmptyMaps;
        boolean needsGlassPanes = !hasGlassPanes;
        Direction openDirection = supplyTargetPos != this.supplyChestPos ? Direction.UP : null;
        this.openKit(this.supplyChestPos, openDirection, screenHandler -> {
            ItemStack supplyStack = this.nextScreenStack(itemStack -> {
                Item item = itemStack.getItem();
                return needsEmptyMaps && item == Items.MAP
                    || needsGlassPanes && item == Items.GLASS_PANE
                    || needAnvil && item == Items.ANVIL
                    || needXp && item == Items.EXPERIENCE_BOTTLE;
            });
            if (supplyStack.isEmpty()) {
                List<String> missingItems = new ArrayList<>();
                if (needsEmptyMaps) {
                    missingItems.add(Names.get(Items.MAP));
                }
                if (needsGlassPanes) {
                    missingItems.add(Names.get(Items.GLASS_PANE));
                }
                if (needAnvil) {
                    missingItems.add(Names.get(Items.ANVIL));
                }
                if (needXp) {
                    missingItems.add(Names.get(Items.EXPERIENCE_BOTTLE));
                }
                this.warning("无法补给, 缺少物品: %s, 稍后重启", String.join(", ", missingItems));
                this.restartFrom(Steps.SUPPLY);
                return;
            }
            int emptySlot = this.getFirstEmptySlot();
            if (emptySlot != -1) {
                this.info("补给: %s", Names.get(supplyStack));
                if (supplyStack.getItem() == Items.EXPERIENCE_BOTTLE) {
                    InvUtils.shiftClick().slotId(this.getCurScreenSlot());
                } else {
                    int slotId = SlotUtils.indexToId(emptySlot);
                    HeInvUtils.moveOneFromSlot(this.getCurScreenSlot(), slotId);
                }
                this.setDelay();
                return;
            }
            ItemStack carpetStack = this.findPlayerStack(itemStack -> HeItemUtils.isCarpet(itemStack.getItem()));
            if (!carpetStack.isEmpty()) {
                this.info("背包没有空位, 丢弃地毯: %s", Names.get(carpetStack));
                InvUtils.drop().slot(this.getCurPlayerSlot());
                this.setDelay();
                return;
            }
            this.warning("身上没有空位, 且没有可丢弃的地毯, 稍后重启");
            this.restartFrom(Steps.SUPPLY);
        });
    }

    private void breakWrongBlocks() {
        while (true) {
            if (this.currentBreakPos == null) {
                if (this.breakQueue.isEmpty()) {
                    this.step = Steps.OPEN_PRINTER;
                    return;
                }
                this.currentBreakPos = this.breakQueue.removeFirst();
            }
            BlockState schematicState = this.schematicWorld.getBlockState(this.currentBreakPos);
            BlockState worldState = this.mc.level.getBlockState(this.currentBreakPos);
            Item item = schematicState.getBlock().asItem();
            if (item != worldState.getBlock().asItem() && !worldState.isAir()) {
                if (this.isEyeTooFar(this.currentBreakPos, 4.1)) {
                    BlockPos walkPos = new BlockPos(this.currentBreakPos.getX(), this.currentPrintPos.getY(), this.currentPrintPos.getZ());
                    this.gotoTarget(walkPos, 1, Steps.BREAK);
                    return;
                }
                LotusUtils.stopPrinter();
                HeRotationUtils.rotate(this.currentBreakPos, () -> BlockUtils.breakBlock(this.currentBreakPos, true));
                return;
            }
            this.currentBreakPos = null;
        }
    }

    private void restock() {
        if (this.restockItem == null) {
            if (this.restockList.isEmpty()) {
                this.checkBackpack();
                return;
            }
            List<BlockPos> rowPosList = this.printRows.get(this.currentRow);
            int index = Math.clamp(this.rowIndex, 0, rowPosList.size() - 1);
            Vec3 targetCenter = rowPosList.get(index).getCenter();
            Vec3 playerPos = this.mc.player.position();
            double nearestDistance = Double.MAX_VALUE;
            BlockPos nearestChestPos = null;
            Item nearestItem = null;
            for (Item item : this.restockList.keySet()) {
                for (BlockPos chestPos : this.itemChestPosMap.get(item)) {
                    Vec3 chestCenter = chestPos.getCenter();
                    double rowDistance = targetCenter.distanceTo(chestCenter);
                    double playerDistance = playerPos.distanceTo(chestCenter);
                    double minDistance = Math.min(rowDistance, playerDistance);
                    if (minDistance < nearestDistance) {
                        nearestDistance = minDistance;
                        nearestChestPos = chestPos;
                        nearestItem = item;
                    }
                }
            }
            if (nearestChestPos == null) {
                String missingItems = this.restockList.keySet().stream().map(Names::get).collect(Collectors.joining(","));
                this.breakStep("无法补货, 缺少补给点: " + missingItems);
                return;
            }
            this.restockPos = nearestChestPos;
            this.restockItem = nearestItem;
            this.restockAmount = this.restockList.remove(nearestItem) + this.extraSupplyAmount.get();
        }
        if (this.isTooFar(this.restockPos, 3.0)) {
            this.info("前往补货: %s = %s", Names.get(this.restockItem), this.restockAmount);
            this.gotoTarget(this.restockPos, 2, Steps.TAKE_ITEM);
            return;
        }
        ItemClearUp itemClearUp = Modules.get().get(ItemClearUp.class);
        if (itemClearUp.isSortingInProgress() || itemClearUp.getDelayTimer() > 0) {
            return;
        }
        this.openChest(this.restockPos, screenHandler -> {
            if (this.isInvFull()) {
                this.info("背包满了, 尝试清理");
                Map<Item, Integer> inventoryCounts = this.countInventoryCarpets();
                Item dropItem = this.findItemToDrop(inventoryCounts);
                if (dropItem != Items.AIR) {
                    ItemStack dropStack = this.findPlayerStack(itemStack -> itemStack.getItem() == dropItem);
                    if (!dropStack.isEmpty()) {
                        this.info("丢弃无用地毯: %s", Names.get(dropItem));
                        InvUtils.drop().slot(this.getCurPlayerSlot());
                        this.setDelay();
                        return;
                    }
                }
                this.warning("无法清理背包, 尝试整理");
                this.delayCloseNext(Steps.SORT);
                return;
            }
            ItemStack supplyStack = this.nextScreenStack(itemStack -> itemStack.getItem() == this.restockItem);
            if (supplyStack.isEmpty()) {
                this.warning("无法补货: %s, 稍后重启", Names.get(this.restockItem));
                this.restartFrom(Steps.CHECK_BACKPACK);
                return;
            }
            int count = supplyStack.getCount();
            InvUtils.shiftClick().slotId(this.getCurScreenSlot());
            if (this.restockAmount <= count) {
                this.restockItem = null;
                this.closeNext(Steps.TAKE_ITEM);
            } else {
                this.restockAmount -= count;
            }
            this.setDelay();
        });
    }

    private Item findItemToDrop(Map<Item, Integer> inventoryCounts) {
        for (Entry<Item, Integer> entry : inventoryCounts.entrySet()) {
            Item item = entry.getKey();
            if (!this.rowNeedCount.containsKey(item)) {
                return item;
            }
            if (entry.getValue() > this.rowNeedCount.get(item) + 64) {
                return item;
            }
        }
        return Items.AIR;
    }

    private void checkBackpack() {
        Map<Item, Integer> inventoryCounts = this.countInventoryCarpets();
        this.restockList.clear();
        for (Entry<Item, Integer> entry : this.rowNeedCount.entrySet()) {
            Item item = entry.getKey();
            int needCount = entry.getValue();
            Integer haveCount = inventoryCounts.get(item);
            if (haveCount == null) {
                this.restockList.put(item, needCount);
            } else if (haveCount < needCount) {
                this.restockList.put(item, needCount - haveCount);
            }
        }
        if (this.restockList.isEmpty()) {
            this.preparePrinter();
            this.step = Steps.NEXT;
        } else {
            LotusUtils.stopPrinter();
            this.restockItem = null;
            this.step = Steps.TAKE_ITEM;
        }
    }

    private void countRowNeeds() {
        int rowWidth = 5;
        int startRow = this.currentRow;
        while (this.currentRow < this.printRows.size()) {
            this.rowNeedCount.clear();
            int rowStartX = rowWidth * this.currentRow;
            int rowEndX = rowStartX + rowWidth - 1;
            rowEndX = Math.min(rowEndX, 127);
            rowStartX = Math.clamp(rowStartX, 0, rowEndX - 2);
            for (int x = rowStartX; x <= rowEndX; x++) {
                for (int z = 0; z < 128; z++) {
                    BlockPos pos = this.mapOrigin.offset(z, 0, x);
                    BlockState schematicState = this.schematicWorld.getBlockState(pos);
                    if (schematicState.isAir()) continue;
                    BlockState worldState = this.mc.level.getBlockState(pos);
                    Item item = schematicState.getBlock().asItem();
                    if (item == worldState.getBlock().asItem()) continue;
                    if (worldState.getBlock() == Blocks.VOID_AIR) {
                        this.warning("区块未加载, 稍后重启");
                        this.restartFrom(Steps.NEXT);
                        return;
                    }
                    this.rowNeedCount.merge(item, 1, Integer::sum);
                }
            }
            if (!this.rowNeedCount.isEmpty()) {
                this.info("开始打印第[%s]行, 共[%s]行", this.currentRow + 1, this.printRows.size());
                this.rowIndex = 0;
                this.checkBackpack();
                return;
            }
            ++this.currentRow;
            if (this.currentRow >= this.printRows.size()) {
                if (startRow == 0) {
                    this.finishPrinting();
                } else {
                    this.currentRow = 0;
                    this.rowIndex = 0;
                }
                return;
            }
        }
        this.finishPrinting();
    }

    private Map<Item, Integer> countInventoryCarpets() {
        Inventory inventory = this.mc.player.getInventory();
        Map<Item, Integer> carpetCountMap = new HashMap<>();
        for (int slotIndex = 0; slotIndex < 36; slotIndex++) {
            ItemStack stack = inventory.getItem(slotIndex);
            Item item = stack.getItem();
            if (HeItemUtils.isCarpet(item)) {
                carpetCountMap.merge(item, stack.getCount(), Integer::sum);
            }
        }
        return carpetCountMap;
    }

    private void loadSchematic() {
        String schematicNames = this.schematicName.get();
        if (StringUtils.isBlank(schematicNames)) {
            this.warning("所有投影都打印完毕, 结束");
            this.toggle();
            return;
        }
        String[] nameArray = schematicNames.split(",");
        SchematicPlacement selectedPlacement = placementManager.getSelectedSchematicPlacement();
        if (selectedPlacement != null && selectedPlacement.isEnabled()) {
            Path selectedPath = selectedPlacement.getSchematicFile();
            if (selectedPath != null) {
                for (String name : nameArray) {
                    if (name.equals(selectedPlacement.getName())) {
                        this.info("继续打印");
                        this.mapName = name;
                        this.prepare();
                        return;
                    }
                }
            }
            selectedPlacement.setEnabled(false);
        }
        Path schematicFile = DataManager.getSchematicsBaseDirectory().resolve(this.schematicPath.get() + File.separator + nameArray[0] + ".litematic");
        LitematicaSchematic litematicaSchematic = SchematicHolder.getInstance().getOrLoad(schematicFile);
        if (litematicaSchematic == null) {
            this.warning("投影文件加载失败: %s", schematicFile);
            return;
        }
        SchematicPlacement newPlacement = SchematicPlacement.createFor(litematicaSchematic, this.mapOrigin, nameArray[0], true, true);
        placementManager.addSchematicPlacement(newPlacement, false);
        placementManager.setSelectedSchematicPlacement(newPlacement);
        this.mapName = nameArray[0];
        this.warning("加载投影: %s", schematicFile.getFileName());
        this.delayNext(Steps.READY);
    }

    private void removeCurrentSchematic() {
        SchematicPlacement selectedPlacement = placementManager.getSelectedSchematicPlacement();
        if (selectedPlacement != null && selectedPlacement.isEnabled()) {
            this.warning("移除投影 : %s", selectedPlacement.getName());
            selectedPlacement.setEnabled(false);
            String remainingNames = Stream.of(this.schematicName.get().split(","))
                .filter(name -> !name.equals(selectedPlacement.getName()))
                .collect(Collectors.joining(","));
            this.schematicName.set(remainingNames);
            placementManager.removeSchematicPlacement(selectedPlacement);
        }
    }

    private void initScan(Boolean enable) {
        if (!Boolean.TRUE.equals(enable)) {
            return;
        }
        this.initSetting.set(false);
        if (this.mc.player == null || this.mc.level == null) {
            this.breakStep("玩家或世界未加载");
            return;
        }
        this.resetState();
        BlockPos playerPos = this.mc.player.blockPosition();
        int regionMinX = Math.floorDiv(playerPos.getX() + 64, 128) * 128 - 64;
        int regionMinZ = Math.floorDiv(playerPos.getZ() + 64, 128) * 128 - 64;
        this.mapOrigin = new BlockPos(regionMinX, playerPos.getY(), regionMinZ);
        int searchRange = 128;
        AABB bounds = new AABB(
            playerPos.getX() - searchRange, playerPos.getY() - 2, playerPos.getZ() - searchRange,
            playerPos.getX() + searchRange, playerPos.getY() + 4, playerPos.getZ() + searchRange);
        List<ItemFrame> itemFrames = this.mc.level.getEntitiesOfClass(ItemFrame.class, bounds, itemFrame -> !itemFrame.getItem().isEmpty());
        this.itemChestPosMap.clear();
        for (ItemFrame itemFrame : itemFrames) {
            BlockPos attachedPos = itemFrame.getPos();
            if (attachedPos == null) continue;
            BlockPos chestPos = attachedPos.relative(itemFrame.getDirection().getOpposite());
            Block block = this.mc.level.getBlockState(chestPos).getBlock();
            if (block != Blocks.CHEST && block != Blocks.TRAPPED_CHEST) continue;
            Item item = itemFrame.getItem().getItem();
            if (item == Items.REDSTONE) {
                this.supplyChestPos = chestPos;
            } else if (item == Items.REDSTONE_BLOCK) {
                this.outputChestPos = chestPos;
            } else if (HeItemUtils.isCarpet(item)) {
                this.itemChestPosMap.computeIfAbsent(item, key -> new ArrayList<>()).add(chestPos);
            }
        }
        if (this.supplyChestPos == null) {
            this.breakStep("未识别到<补给>容器");
            return;
        }
        if (this.outputChestPos == null) {
            this.breakStep("未识别到<输出>容器");
            return;
        }
        this.mapCenter = this.mapOrigin.offset(64, 0, 64);
        this.cartographyTablePos = this.findBlock(block -> block == Blocks.CARTOGRAPHY_TABLE);
        if (this.cartographyTablePos == null) {
            this.breakStep("未识别到<制图台>");
            this.warning("请检查是否对齐地图画区块: 玩家需站在该区块内, 可对照脚下的区块边框");
            return;
        }
        this.anvilPos = this.findBlock(block -> block instanceof AnvilBlock);
        if (this.anvilPos == null) {
            this.breakStep("未识别到<铁砧>");
            return;
        }
        if (this.itemChestPosMap.size() < HeItemUtils.CARPETS.size()) {
            List<Item> remainingCarpets = new ArrayList<>(HeItemUtils.CARPETS);
            for (Item item : this.itemChestPosMap.keySet()) {
                remainingCarpets.remove(item);
            }
            String missingItems = remainingCarpets.stream().map(Names::get).collect(Collectors.joining(","));
            this.warnAndEnableRegion("缺少地毯容器: %s", missingItems);
            return;
        }
        this.printRows.clear();
        byte step = 2;
        byte rowStride = 5;
        byte startX = 2;
        byte endX = 126;
        int z = 2;
        while (true) {
            List<BlockPos> row = new ArrayList<>();
            for (byte x = startX; x <= endX; x += step) {
                row.add(this.mapOrigin.offset(x, 0, z));
            }
            row.add(this.mapOrigin.offset(127, 0, z));
            this.printRows.add(row);
            z += rowStride;
            if (z >= 128) {
                if (z < 130) {
                    List<BlockPos> edgeRow = new ArrayList<>();
                    for (byte x = endX; x >= 0; x -= step) {
                        edgeRow.add(this.mapOrigin.offset(x, 0, endX));
                    }
                    edgeRow.add(this.mapOrigin.offset(0, 0, z));
                    this.printRows.add(edgeRow);
                }
                break;
            }
            List<BlockPos> returnRow = new ArrayList<>();
            for (byte x = endX; x >= 0; x -= step) {
                returnRow.add(this.mapOrigin.offset(x, 0, z));
            }
            returnRow.add(this.mapOrigin.offset(0, 0, z));
            this.printRows.add(returnRow);
            z += rowStride;
            if (z >= 128) {
                if (z < 130) {
                    List<BlockPos> edgeRow = new ArrayList<>();
                    for (byte x = startX; x < 128; x += step) {
                        edgeRow.add(this.mapOrigin.offset(x, 0, endX));
                    }
                    edgeRow.add(this.mapOrigin.offset(127, 0, z));
                    this.printRows.add(edgeRow);
                }
                break;
            }
        }
        int supplyPointCount = this.itemChestPosMap.values().stream().mapToInt(List::size).sum();
        this.warning("初始化成功, 共[%s]个补给点, 共需打印[%s]行", supplyPointCount, this.printRows.size() + 1);
        if (this.renderMapRegion.get()) {
            this.renderMapRegion.set(false);
            this.warning("已自动关闭<渲染地图画区块>");
        }
    }

    /**
     * 警告并自动开启地图画区块渲染, 方便玩家对照区块位置排查初始化问题。
     */
    private void warnAndEnableRegion(String message, Object... args) {
        this.warning(message, args);
        if (!this.renderMapRegion.get()) {
            this.renderMapRegion.set(true);
            this.warning("已自动开启<渲染地图画区块>");
        }
    }

    private BlockPos findBlock(Predicate<Block> predicate) {
        int searchRange = 8;
        for (int y = -2; y <= 1; y++) {
            for (int x = -searchRange; x < searchRange; x++) {
                for (int z = -searchRange; z < searchRange; z++) {
                    BlockPos pos = this.mapCenter.offset(x, y, z);
                    Block block = this.mc.level.getBlockState(pos).getBlock();
                    if (predicate.test(block)) {
                        return pos;
                    }
                }
            }
        }
        return null;
    }

    private List<BlockPos> getScanPositions(BlockPos pos) {
        int rowWidth = 5;
        List<BlockPos> scanPositions = new ArrayList<>((2 + rowWidth + 1) * rowWidth);
        if (this.currentRow % 2 == 0) {
            int startX = Math.max(-2 - rowWidth, this.mapOrigin.getX() - pos.getX());
            for (int x = startX; x <= 1; x++) {
                for (int z = -2; z <= 2; z++) {
                    scanPositions.add(pos.offset(x, 0, z));
                }
            }
        } else {
            int startX = Math.min(2 + rowWidth, this.mapOrigin.getX() + 127 - pos.getX());
            for (int x = startX; x >= -1; x--) {
                for (int z = -2; z <= 2; z++) {
                    scanPositions.add(pos.offset(x, 0, z));
                }
            }
        }
        return scanPositions;
    }

    private List<BlockPos> getNeededPositions(BlockPos pos) {
        List<BlockPos> neededPositions = new ArrayList<>();
        if (this.currentRow % 2 == 0) {
            for (int z = -2; z <= 2; z++) {
                this.collectNeededPositions(pos, 2, z, neededPositions);
            }
        } else {
            for (int z = 2; z >= -2; z--) {
                this.collectNeededPositions(pos, 2, z, neededPositions);
            }
        }
        return neededPositions;
    }

    private void collectNeededPositions(BlockPos pos, int range, int z, List<BlockPos> outList) {
        int[] offsets = new int[range * 2 + 1];
        int writeIndex = 1;
        int value = 1;
        while (writeIndex <= range) {
            offsets[value] = -writeIndex;
            offsets[++value] = writeIndex++;
            ++value;
        }
        for (int offset : offsets) {
            BlockPos checkPos = pos.offset(z, 0, offset);
            BlockState schematicState = this.schematicWorld.getBlockState(checkPos);
            if (schematicState.isAir()) continue;
            BlockState worldState = this.mc.level.getBlockState(checkPos);
            Item item = schematicState.getBlock().asItem();
            Block worldBlock = worldState.getBlock();
            if (item == worldBlock.asItem() || !worldState.isAir() && worldBlock != Blocks.WATER) continue;
            outList.add(checkPos);
        }
    }

    private void sortInventory() {
        ItemClearUp itemClearUp = Modules.get().get(ItemClearUp.class);
        if (!itemClearUp.isActive()) {
            this.warning("快捷物品操作模块未开启, 跳过排序");
            itemClearUp.toggle();
        } else if (!(this.mc.screen instanceof InventoryScreen)) {
            this.mc.setScreen(new InventoryScreen(this.mc.player));
            this.setDelay();
        } else if (!this.sortingInProgress) {
            itemClearUp.startSort();
            this.sortingInProgress = true;
            this.setDelay();
        } else if (itemClearUp.isSortingInProgress()) {
            this.setDelay();
        } else {
            this.sortingInProgress = false;
            this.mc.setScreen(null);
            this.delayNext(Steps.TAKE_ITEM);
        }
    }

    private void openPrinter() {
        this.preparePrinter();
        this.delayNext(Steps.NEXT);
    }

    private void preparePrinter() {
        this.setupPrinterSupplier();
        LotusUtils.startPrinter();
    }

    private void setupPrinterSupplier() {
        Printer printer = Modules.get().get(Printer.class);
        printer.setBlockPosSupplier(() -> {
            if (this.currentPrintPos == null) {
                return Collections.emptyList();
            }
            if (this.mc.player.position().distanceTo(this.currentPrintPos.getCenter()) > 10.0) {
                return Collections.emptyList();
            }
            return this.getNeededPositions(this.currentPrintPos);
        });
    }

    private void finishPrinting() {
        this.info("地毯打印完毕, 开始绘制地图");
        LotusUtils.stopPrinter();
        this.step = Steps.SUPPLY;
    }

    private void resetState() {
        this.rowNeedCount.clear();
        this.restockList.clear();
        this.breakQueue.clear();
        this.restockItem = null;
        this.restockPos = null;
        this.currentBreakPos = null;
        this.sortingInProgress = false;
        this.currentPrintPos = null;
    }

    private void restartFrom(Step nextStep) {
        HeInvUtils.closeCurScreen();
        this.stop();
        this.delayStart(nextStep);
    }

    private void updateSchematicNames(String pathValue) {
        Collection<File> files = this.listLitematicFiles();
        String names = files.stream().map(File::getName).map(name -> {
            int dotIndex = name.indexOf(46);
            return dotIndex > 0 ? name.substring(0, dotIndex) : name;
        }).sorted(NumberNameComparator.INSTANCE).collect(Collectors.joining(","));
        if (!names.isEmpty()) {
            this.info("投影文件已更新, 请重新打开界面 : %s", names);
            this.schematicName.set(names);
        }
    }

    private Collection<File> listLitematicFiles() {
        Path path = this.getSchematicDirectory();
        File file = path.toFile();
        return file.exists() && file.isDirectory() ? FileUtils.listFiles(file, new String[]{".litematic"}, false) : Collections.<File>emptyList();
    }

    private Path ensureSchematicDirectory() {
        Path path = this.getSchematicDirectory();
        try {
            Files.createDirectories(path);
        } catch (IOException e) {
            this.error("创建投影目录失败 : {}", e.getMessage());
        }
        return path;
    }

    private Path getSchematicDirectory() {
        String relativePath = this.schematicPath.get();
        return DataManager.getSchematicsBaseDirectory().resolve(relativePath);
    }

    private BlockPos atPlayerY(BlockPos pos) {
        int playerY = this.mc.player.getBlockY();
        return pos.getY() < playerY ? new BlockPos(pos.getX(), playerY, pos.getZ()) : pos;
    }
}

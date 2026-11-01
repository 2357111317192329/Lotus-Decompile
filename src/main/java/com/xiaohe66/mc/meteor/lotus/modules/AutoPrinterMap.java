package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.block.AnvilBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.gui.screen.ingame.AnvilScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.FilledMapItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.item.map.MapState;
import net.minecraft.network.packet.c2s.play.RenameItemC2SPacket;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.screen.CartographyTableScreenHandler;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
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
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.containers.WVerticalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.player.Rotations;
import meteordevelopment.meteorclient.utils.player.SlotUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;


public class AutoPrinterMap extends WalkModule {
   public final Setting<Integer> extraSupplyAmount = this.sgGeneral
      .add(new Builder().name("额外补货量").description("补货时, 至少多补的数量").min(0).sliderMax(64).defaultValue(32).build());
   private final Setting<Boolean> autoNaming = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.BoolSetting.Builder().name("自动命名").description("自动将成品地图画按投影名称命名").defaultValue(true).build());
   private final Setting<Integer> pauseTicks = this.sgGeneral
      .add(new Builder().name("暂停时间(tick)").description("画完一张后的暂停时间").min(0).sliderMax(2000).defaultValue(200).build());
   private final Setting<String> schematicPath = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.StringSetting.Builder()
            .name("投影路径(相对)")
            .description("投影文件相对schematics文件夹的路径, 修改后会自动获取目录下的投影")
            .defaultValue("lotus/map")
            .onChanged(this::updateSchematicNames)
            .build()
      );
   private final Setting<String> schematicName = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.StringSetting.Builder().name("投影名称").description("需要打印投影的文件名称, 不要带扩展名, 多个使用英文逗号分开").build());
   private final Setting<Boolean> initSetting = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
            .name("初始化")
            .description("使用前需要先初始化")
            .defaultValue(false)
            .onChanged(this::initScan)
            .build()
      );
   private static final SchematicPlacementManager placementManager = DataManager.getSchematicPlacementManager();
   private static final int MAP_SIZE = 128;
   private static final int UNUSED_CONSTANT = 2;
   private BlockPos mapOrigin;
   private BlockPos mapCenter;
   private BlockPos supplyChestPos;
   private BlockPos outputChestPos;
   private BlockPos cartographyTablePos;
   private BlockPos anvilPos;
   private String mapName;
   private final Map<Item, List<BlockPos>> itemChestPosMap = new HashMap<>();
   private final List<List<BlockPos>> printRows = new LinkedList<>();
   private final Map<Item, Integer> rowNeedCount = new HashMap<>();
   private final Map<Item, Integer> restockList = new HashMap<>();
   private Item restockItem;
   private int restockAmount;
   private BlockPos restockPos;
   private final List<BlockPos> breakQueue = new ArrayList<>();
   private BlockPos currentBreakPos;
   private boolean sortingInProgress;
   private WorldSchematic schematicWorld;
   private int currentRow;
   private int rowIndex;
   private BlockPos currentPrintPos;

   public AutoPrinterMap() {
      super("M制图师", "自动打印地图画(仅地毯), 需要搭配<Lotus-制图平台>使用, 投影原点必须是左上角。补给箱需提供空地图、玻璃板、铁砧和经验瓶。由<1n8>友情协助开发。");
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

   private void prepare() {
      this.resetState();
      this.currentRow = 0;
      this.rowIndex = 0;
      this.schematicWorld = SchematicWorldHandler.getSchematicWorld();
      this.preparePrinter();
      this.countRowNeeds();
   }

   private void movement() {
      while (true) {
         List var2 = this.printRows.get(this.currentRow);
         this.currentPrintPos = (BlockPos)var2.get(this.rowIndex);
         List<BlockPos> var3 = this.getScanPositions(this.currentPrintPos);
         List<BlockPos> var1 = new ArrayList<BlockPos>(var3.size());

         for (BlockPos var5 : var3) {
            BlockState var6 = this.schematicWorld.getBlockState(var5);
            if (!var6.isAir()) {
               BlockState var7 = this.mc.world.getBlockState(var5);
               Item var8 = var6.getBlock().asItem();
               if (var8 != var7.getBlock().asItem()) {
                  if (!var7.isAir() && var7.getBlock() != Blocks.WATER) {
                     this.breakQueue.add(var5);
                  } else {
                     var1.add(var5);
                  }
               }
            }
         }

         if (!this.breakQueue.isEmpty()) {
            this.step = Steps.BREAK;
            return;
         }

         if (var1.isEmpty()) {
            this.rowIndex++;
            if (this.rowIndex < var2.size()) {
               continue;
            }

            this.countRowNeeds();
            return;
         }

         Box var13 = this.mc.player.getBoundingBox();
         if (!var13.intersects(new Box(this.currentPrintPos))) {
            this.gotoTarget(this.currentPrintPos, 0, Steps.NEXT);
            return;
         }

         boolean var14 = true;
         BlockPos var15 = null;

         for (BlockPos var18 : var1) {
            BlockState var20 = this.schematicWorld.getBlockState(var18);
            Item var22 = var20.getBlock().asItem();
            ItemStack var9 = this.findPlayerStack(var1x -> var1x.getItem() == var22);
            if (var9.isEmpty()) {
               this.info("缺少物品, 重新检查物品量");
               this.countRowNeeds();
               return;
            }

            if (!var13.intersects(new Box(var18))) {
               var14 = false;
               if (this.currentRow % 2 == 0) {
                  if (var18.getX() < this.currentPrintPos.getX() - 2) {
                     var15 = var18;
                  }
               } else if (var18.getX() > this.currentPrintPos.getX() + 2) {
                  var15 = var18;
               }
            }
         }

         BlockPos var10;
         label103: {
            if (!var14) {
               if (var15 != null) {
                  this.info("检测到前面出现错误, 回去修复");
                  this.rowIndex--;
               }
            } else {
               this.info("可能挡住脚下了, 尝试移动");
               int[] var17 = this.currentRow % 2 == 0 ? new int[]{-1, -2, 1, 2} : new int[]{1, 1, -2};

               for (int var24 : var17) {
                  var10 = this.currentPrintPos.add(var24, 0, 0);
                  BlockState var11 = this.schematicWorld.getBlockState(var10);
                  if (var11.isAir()) {
                     break label103;
                  }

                  BlockState var12 = this.mc.world.getBlockState(var10);
                  if (HeItemUtils.isCarpet(var12.getBlock().asItem())) {
                     break label103;
                  }
               }

               this.warning("找不到可以移动的位置...");
            }

            return;
         }

         this.gotoTarget(var10, 0, Steps.NEXT);
         return;
      }
   }

   private void putMap() {
      ItemStack var1 = this.findPlayerStack(var0 -> var0.getItem() == Items.FILLED_MAP);
      if (var1.isEmpty()) {
         this.closeScreen();
         this.removeCurrentSchematic();
         this.step = Steps.LOAD_SCHEMATIC;
         this.info("暂停一会, 等待水收回...");
         this.setDelay(this.pauseTicks.get());
      } else {
         MapState var2 = FilledMapItem.getMapState(var1, this.mc.world);
         if (!var2.locked) {
            this.step = Steps.LOCK;
         } else {
            if (this.autoNaming.get()) {
               Text var3 = var1.getCustomName();
               if (var3 == null || !this.mapName.equals(var3.getString())) {
                  this.step = Steps.USE;
                  return;
               }
            }

            BlockPos var4 = this.atPlayerY(this.outputChestPos);
            if (this.isTooFar(var4, 1.0)) {
               this.info("前往放入成品");
               this.gotoTarget(var4, 0, Steps.PUT);
            } else {
               this.openChest(this.outputChestPos, var1x -> {
                  this.info("放入成品地图");
                  InvUtils.shiftClick().slot(this.getCurPlayerSlot());
                  this.setDelay();
               });
            }
         }
      }
   }

   private void lockMap() {
      if (this.mc.world.getBlockState(this.cartographyTablePos).getBlock() != Blocks.CARTOGRAPHY_TABLE) {
         this.warning("制图台位置错误, 稍后重启");
         this.restartFrom(Steps.LOCK);
      } else {
         BlockPos var1 = this.atPlayerY(this.cartographyTablePos);
         if (this.isTooFar(var1, 1.0)) {
            this.info("前往制图台");
            this.gotoTarget(var1, 0, Steps.LOCK);
         } else {
            if (this.mc.player.currentScreenHandler instanceof PlayerScreenHandler) {
               if (var1 != this.cartographyTablePos) {
                  HeBlockUtils.open(this.cartographyTablePos, Direction.UP);
               } else {
                  HeBlockUtils.clickAdjacentBlock(this.cartographyTablePos);
               }

               this.setDelay();
            } else if (this.mc.player.currentScreenHandler instanceof CartographyTableScreenHandler var2) {
               if (var2.getSlot(0).getStack().isEmpty()) {
                  ItemStack var5 = this.findPlayerStack(var0 -> var0.getItem() == Items.FILLED_MAP);
                  if (var5.isEmpty()) {
                     this.warning("身上没有已绘制的地图, 重新绘制");
                     this.closeNext(Steps.SUPPLY);
                     return;
                  }

                  MapState var4 = FilledMapItem.getMapState(var5, this.mc.world);
                  if (var4.locked) {
                     this.info("已锁定, 不需要锁定");
                     this.closeNext(Steps.USE);
                     return;
                  }

                  InvUtils.shiftClick().slot(this.getCurPlayerSlot());
               } else if (var2.getSlot(1).getStack().isEmpty()) {
                  ItemStack var6 = this.findPlayerStack(var0 -> var0.getItem() == Items.GLASS_PANE);
                  if (var6.isEmpty()) {
                     this.warning("身上没有玻璃板, 去补给");
                     this.closeNext(Steps.SUPPLY);
                     return;
                  }

                  InvUtils.shiftClick().slot(this.getCurPlayerSlot());
               } else if (!var2.getSlot(2).getStack().isEmpty()) {
                  this.info("锁定地图");
                  InvUtils.shiftClick().slotId(2);
                  this.closeNext(this.autoNaming.get() ? Steps.USE : Steps.PUT);
               }

               this.setDelay();
            }
         }
      }
   }

   private void anvilNaming() {
      if (!this.autoNaming.get()) {
         this.putMap();
      } else if (this.mc.player.currentScreenHandler instanceof AnvilScreenHandler var6) {
         if (var6.getSlot(0).getStack().isEmpty()) {
            ItemStack var8 = this.findPlayerStack(this::needsNaming);
            if (var8.isEmpty()) {
               this.closeNext(Steps.PUT);
               return;
            }

            InvUtils.shiftClick().slot(this.getCurPlayerSlot());
         } else {
            ItemStack var9 = var6.getSlot(2).getStack();
            Text var3 = var9.getCustomName();
            if (var3 != null && this.mapName.equals(var3.getString())) {
               this.info("命名完成: %s", this.mapName);
               InvUtils.shiftClick().slotId(2);
               this.closeNext(Steps.PUT);
               return;
            }

            this.info("命名地图: %s", this.mapName);
            var6.setNewItemName(this.mapName);
            TextFieldWidget var4 = ((AnvilScreen)this.mc.currentScreen).nameField;
            var4.setText(this.mapName);
            var4.setCursorToEnd(false);
            this.mc.player.networkHandler.sendPacket(new RenameItemC2SPacket(this.mapName));
         }

         this.setDelay();
      } else if (this.mc.player.experienceLevel < 1) {
         ItemStack var5 = this.findPlayerStack(var0 -> var0.getItem() == Items.EXPERIENCE_BOTTLE);
         if (var5.isEmpty()) {
            this.info("缺少XP, 前往补给");
            this.step = Steps.SUPPLY;
         } else {
            HeInvUtils.swapTo(this.getCurPlayerSlot());
            Rotations.rotate(this.mc.player.getYaw(), 90.0, () -> this.mc.interactionManager.interactItem(this.mc.player, Hand.MAIN_HAND));
            this.setDelay(20);
         }
      } else {
         BlockPos var1 = this.atPlayerY(this.anvilPos);
         if (this.isTooFar(var1, 1.0)) {
            this.info("前往铁砧");
            this.gotoTarget(var1, 0, Steps.USE);
         } else if (!(this.mc.world.getBlockState(this.anvilPos).getBlock() instanceof AnvilBlock)) {
            ItemStack var7 = this.findPlayerStack(var0 -> var0.getItem() == Items.ANVIL);
            if (var7.isEmpty()) {
               this.info("铁砧损坏且背包没有铁砧, 前往补给");
               this.step = Steps.SUPPLY;
            } else {
               this.info("补放铁砧");
               HeInvUtils.swapTo(this.getCurPlayerSlot());
               HeBlockUtils.isContainer(this.anvilPos);
               this.setDelay();
            }
         } else {
            if (this.mc.player.currentScreenHandler instanceof PlayerScreenHandler) {
               if (var1 != this.anvilPos) {
                  HeBlockUtils.open(this.anvilPos, Direction.UP);
               } else {
                  HeBlockUtils.clickAdjacentBlock(this.anvilPos);
               }

               this.setDelay();
            }
         }
      }
   }

   private boolean needsNaming(ItemStack stack) {
      if (stack.getItem() != Items.FILLED_MAP) {
         return false;
      }

      Text var2 = stack.getCustomName();
      return var2 == null || !this.mapName.equals(var2.getString());
   }

   private void drawMap() {
      ItemStack var1 = this.findPlayerStack(var0 -> var0.getItem() == Items.FILLED_MAP);
      if (!var1.isEmpty()) {
         this.warning("地图绘制完成");
         this.step = Steps.LOCK;
      } else if (!(this.mc.player.currentScreenHandler instanceof PlayerScreenHandler)) {
         this.closeNext(Steps.DRAW);
      } else {
         ItemStack var2 = this.findPlayerStack(var0 -> var0.getItem() == Items.MAP);
         if (var2.isEmpty()) {
            this.step = Steps.SUPPLY;
         } else if (this.isTooFar(this.mapCenter, 2.0)) {
            this.warning("前往地图中心");
            this.gotoTarget(this.mapCenter, 1, Steps.DRAW);
         } else {
            int var3 = this.getCurPlayerSlot();
            if (var3 != this.mc.player.getInventory().getSelectedSlot()) {
               HeInvUtils.swapTo(var3);
               this.setDelay();
            } else {
               this.warning("绘制地图, 并等待加载...");
               this.mc.interactionManager.interactItem(this.mc.player, Hand.MAIN_HAND);
               this.setDelay(this.pauseTicks.get());
            }
         }
      }
   }

   private void supply() {
      PlayerInventory var1 = this.mc.player.getInventory();
      boolean var2 = false;
      boolean var3 = false;
      boolean var4 = false;
      boolean var5 = false;

      for (int var6 = 0; var6 < 36; var6++) {
         Item var7 = var1.getStack(var6).getItem();
         if (var7 == Items.GLASS_PANE) {
            var3 = true;
         } else if (var7 == Items.MAP) {
            var2 = true;
         } else if (var7 == Items.ANVIL) {
            var4 = true;
         } else if (var7 == Items.EXPERIENCE_BOTTLE) {
            var5 = true;
         }
      }

      boolean var12 = !var4 && !(this.mc.world.getBlockState(this.anvilPos).getBlock() instanceof AnvilBlock);
      boolean var13 = !var5 && this.mc.player.experienceLevel < 1;
      if (var2 && var3 && !var12 && !var13) {
         this.closeNext(Steps.DRAW);
      } else {
         BlockPos var8 = this.atPlayerY(this.supplyChestPos);
         if (this.isTooFar(var8, 1.0)) {
            this.info("前往补给");
            this.gotoTarget(var8, 0, Steps.SUPPLY);
         } else {
            boolean var9 = !var2;
            boolean var10 = !var3;
            Direction var11 = var8 != this.supplyChestPos ? Direction.UP : null;
            this.openKit(
               this.supplyChestPos,
               var11,
               var5x -> {
                  ItemStack var6x = this.findScreenStack(
                     var4xx -> {
                        Item var5xx = var4xx.getItem();
                        return var9 && var5xx == Items.MAP
                           || var10 && var5xx == Items.GLASS_PANE
                           || var12 && var5xx == Items.ANVIL
                           || var13 && var5xx == Items.EXPERIENCE_BOTTLE;
                     }
                  );
                  if (var6x.isEmpty()) {
                     this.warning("无法补给, 稍后重启");
                     this.restartFrom(Steps.SUPPLY);
                  } else {
                     int var7x = this.getFirstEmptySlot();
                     if (var7x != -1) {
                        this.info("补给: %s", Names.get(var6x));
                        if (var6x.getItem() == Items.EXPERIENCE_BOTTLE) {
                           InvUtils.shiftClick().slotId(this.getCurScreenSlot());
                        } else {
                           int var8x = SlotUtils.indexToId(var7x);
                           HeInvUtils.moveOneFromSlot(this.getCurScreenSlot(), var8x);
                        }

                        this.setDelay();
                     } else {
                        ItemStack var9x = this.findPlayerStack(var0 -> HeItemUtils.isCarpet(var0.getItem()));
                        if (!var9x.isEmpty()) {
                           this.info("背包没有空位, 丢弃地毯: %s", Names.get(var9x));
                           InvUtils.drop().slot(this.getCurPlayerSlot());
                           this.setDelay();
                           return;
                        }

                        this.warning("身上没有空位, 且没有可丢弃的地毯, 稍后重启");
                        this.restartFrom(Steps.SUPPLY);
                     }
                  }
               }
            );
         }
      }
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

         BlockState var1 = this.schematicWorld.getBlockState(this.currentBreakPos);
         BlockState var2 = this.mc.world.getBlockState(this.currentBreakPos);
         Item var3 = var1.getBlock().asItem();
         if (var3 != var2.getBlock().asItem() && !var2.isAir()) {
            if (this.isEyeTooFar(this.currentBreakPos, 4.1)) {
               BlockPos var4 = new BlockPos(this.currentBreakPos.getX(), this.currentPrintPos.getY(), this.currentPrintPos.getZ());
               this.gotoTarget(var4, 1, Steps.BREAK);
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

         List var1 = this.printRows.get(this.currentRow);
         int var2 = Math.clamp(this.rowIndex, 0, var1.size() - 1);
         Vec3d var3 = ((BlockPos)var1.get(var2)).toCenterPos();
         Vec3d var4 = this.mc.player.getEntityPos();
         double var5 = 1.7976931348623157E308;
         BlockPos var7 = null;
         Item var8 = null;

         for (Item var10 : this.restockList.keySet()) {
            for (BlockPos var13 : this.itemChestPosMap.get(var10)) {
               Vec3d var14 = var13.toCenterPos();
               double var15 = var3.distanceTo(var14);
               double var17 = var4.distanceTo(var14);
               double var19 = Math.min(var15, var17);
               if (var19 < var5) {
                  var5 = var19;
                  var7 = var13;
                  var8 = var10;
               }
            }
         }

         if (var7 == null) {
            String var22 = this.restockList.keySet().stream().map(Names::get).collect(Collectors.joining(","));
            this.breakStep("无法补货, 缺少补给点: " + var22);
            return;
         }

         this.restockPos = var7;
         this.restockItem = var8;
         this.restockAmount = this.restockList.remove(var8) + this.extraSupplyAmount.get();
      }

      if (this.isTooFar(this.restockPos, 3.0)) {
         this.info("前往补货: %s = %s", Names.get(this.restockItem), this.restockAmount);
         this.gotoTarget(this.restockPos, 2, Steps.TAKE_ITEM);
      } else {
         ItemClearUp var21 = Modules.get().get(ItemClearUp.class);
         if (!var21.startSort() && var21.getDelayTimer() <= 0) {
            this.openChest(this.restockPos, var1x -> {
               if (this.isInvFull()) {
                  this.info("背包满了, 尝试清理");
                  Map var5x = this.countInventoryCarpets();
                  Item var6 = this.findItemToDrop(var5x);
                  if (var6 != Items.AIR) {
                     ItemStack var4x = this.findPlayerStack(var1xx -> var1xx.getItem() == var6);
                     if (!var4x.isEmpty()) {
                        this.info("丢弃无用地毯: %s", Names.get(var6));
                        InvUtils.drop().slot(this.getCurPlayerSlot());
                        this.setDelay();
                        return;
                     }
                  }

                  this.warning("无法清理背包, 尝试整理");
                  this.delayCloseNext(Steps.SORT);
               } else {
                  ItemStack var2x = this.findScreenStack(var1xx -> var1xx.getItem() == this.restockItem);
                  if (var2x.isEmpty()) {
                     this.warning("无法补货: %s, 稍后重启", Names.get(this.restockItem));
                     this.restartFrom(Steps.CHECK_BACKPACK);
                  } else {
                     int var3x = var2x.getCount();
                     InvUtils.shiftClick().slotId(this.getCurScreenSlot());
                     if (this.restockAmount <= var3x) {
                        this.restockItem = null;
                        this.closeNext(Steps.TAKE_ITEM);
                     } else {
                        this.restockAmount -= var3x;
                     }

                     this.setDelay();
                  }
               }
            });
         }
      }
   }

   private Item findItemToDrop(Map<Item, Integer> inventoryCounts) {
      for (Entry var3 : inventoryCounts.entrySet()) {
         Item var4 = (Item)var3.getKey();
         if (!this.rowNeedCount.containsKey(var4)) {
            return var4;
         }

         if ((Integer)var3.getValue() > this.rowNeedCount.get(var4) + 64) {
            return var4;
         }
      }

      return Items.AIR;
   }

   private void checkBackpack() {
      Map var1 = this.countInventoryCarpets();
      this.restockList.clear();

      for (Entry var3 : this.rowNeedCount.entrySet()) {
         Item var4 = (Item)var3.getKey();
         int var5 = (Integer)var3.getValue();
         Integer var6 = (Integer)var1.get(var4);
         if (var6 == null) {
            this.restockList.put(var4, var5);
         } else if (var6 < var5) {
            this.restockList.put(var4, var5 - var6);
         }
      }

      if (this.restockList.isEmpty()) {
         this.step = Steps.NEXT;
      } else {
         this.restockItem = null;
         this.step = Steps.TAKE_ITEM;
      }
   }

   private void countRowNeeds() {
      byte var1 = 5;
      int var2 = this.currentRow;

      while (this.currentRow < this.printRows.size()) {
         this.rowNeedCount.clear();
         int var3 = var1 * this.currentRow;
         int var4 = var3 + var1 - 1;
         var4 = Math.min(var4, 127);
         var3 = Math.clamp(var3, 0, var4 - 2);

         for (int var5 = var3; var5 <= var4; var5++) {
            for (int var6 = 0; var6 < 128; var6++) {
               BlockPos var7 = this.mapOrigin.add(var6, 0, var5);
               BlockState var8 = this.schematicWorld.getBlockState(var7);
               if (!var8.isAir()) {
                  BlockState var9 = this.mc.world.getBlockState(var7);
                  Item var10 = var8.getBlock().asItem();
                  if (var10 != var9.getBlock().asItem()) {
                     if (var9.getBlock() == Blocks.VOID_AIR) {
                        this.warning("区块未加载, 稍后重启");
                        this.restartFrom(Steps.NEXT);
                        return;
                     }

                     this.rowNeedCount.merge(var10, 1, Integer::sum);
                  }
               }
            }
         }

         if (!this.rowNeedCount.isEmpty()) {
            this.info("开始打印第[%s]行, 共[%s]行", this.currentRow + 1, this.printRows.size());
            this.rowIndex = 0;
            this.checkBackpack();
            return;
         }

         this.currentRow++;
         if (this.currentRow >= this.printRows.size()) {
            if (var2 == 0) {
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
      PlayerInventory var1 = this.mc.player.getInventory();
      Map<Item, Integer> var2 = new HashMap<Item, Integer>();

      for (int var3 = 0; var3 < 36; var3++) {
         ItemStack var4 = var1.getStack(var3);
         Item var5 = var4.getItem();
         if (HeItemUtils.isCarpet(var5)) {
            var2.merge(var5, var4.getCount(), Integer::sum);
         }
      }

      return var2;
   }

   private void loadSchematic() {
      String var1 = this.schematicName.get();
      if (StringUtils.isBlank(var1)) {
         this.warning("所有投影都打印完毕, 结束");
         this.toggle();
      } else {
         String[] var2 = var1.split(",");
         SchematicPlacement var3 = placementManager.getSelectedSchematicPlacement();
         if (var3 != null && var3.isEnabled()) {
            Path var4 = var3.getSchematicFile();
            if (var4 != null) {
               for (String var8 : var2) {
                  if (var8.equals(var3.getName())) {
                     this.info("继续打印");
                     this.mapName = var8;
                     this.prepare();
                     return;
                  }
               }
            }

            var3.setEnabled(false);
         }

         String var9 = this.schematicPath.get() + File.separator + var2[0] + ".litematic";
         Path var10 = DataManager.getSchematicsBaseDirectory().resolve(var9);
         LitematicaSchematic var11 = SchematicHolder.getInstance().getOrLoad(var10);
         if (var11 == null) {
            this.warning("投影文件加载失败: %s", var10);
         } else {
            SchematicPlacement var12 = SchematicPlacement.createFor(var11, this.mapOrigin, var2[0], true, true);
            placementManager.addSchematicPlacement(var12, false);
            placementManager.setSelectedSchematicPlacement(var12);
            this.mapName = var2[0];
            this.warning("加载投影: %s", var10.getFileName());
            this.delayNext(Steps.READY);
         }
      }
   }

   private void removeCurrentSchematic() {
      SchematicPlacement var1 = placementManager.getSelectedSchematicPlacement();
      if (var1 != null && var1.isEnabled()) {
         this.warning("移除投影 : %s", var1.getName());
         var1.setEnabled(false);
         String var2 = Stream.of(this.schematicName.get().split(",")).filter(var1x -> !var1x.equals(var1.getName())).collect(Collectors.joining(","));
         this.schematicName.set(var2);
         placementManager.removeSchematicPlacement(var1);
      }
   }

   private void initScan(Boolean enable) {
      if (Boolean.TRUE.equals(enable)) {
         this.initSetting.set(false);
         if (this.mc.player != null && this.mc.world != null) {
            this.resetState();
            BlockPos var2 = this.mc.player.getBlockPos();
            int var3 = Math.floorDiv(var2.getX() + 64, 128) * 128 - 64;
            int var4 = Math.floorDiv(var2.getZ() + 64, 128) * 128 - 64;
            this.mapOrigin = new BlockPos(var3, var2.getY(), var4);
            BlockPos var5 = this.mc.player.getBlockPos();
            short var6 = 128;
            Box var7 = new Box(
               var5.getX() - var6,
               var5.getY() - 2,
               var5.getZ() - var6,
               var5.getX() + var6,
               var5.getY() + 4,
               var5.getZ() + var6
            );
            List<ItemFrameEntity> var8 = this.mc.world.getEntitiesByClass(ItemFrameEntity.class, var7, var0 -> !var0.getHeldItemStack().isEmpty());
            this.itemChestPosMap.clear();

            for (ItemFrameEntity var10 : var8) {
               BlockPos var11 = var10.getAttachedBlockPos();
               if (var11 != null) {
                  BlockPos var12 = var11.offset(var10.getFacing().getOpposite());
                  BlockState var13 = this.mc.world.getBlockState(var12);
                  Block var14 = var13.getBlock();
                  if (var14 == Blocks.CHEST || var14 == Blocks.TRAPPED_CHEST) {
                     ItemStack var15 = var10.getHeldItemStack();
                     Item var16 = var15.getItem();
                     if (var16 == Items.REDSTONE) {
                        this.supplyChestPos = var12;
                     } else if (var16 == Items.REDSTONE_BLOCK) {
                        this.outputChestPos = var12;
                     } else if (HeItemUtils.isCarpet(var16)) {
                        List var17 = this.itemChestPosMap.computeIfAbsent(var16, var0 -> new ArrayList<>());
                        var17.add(var12);
                     }
                  }
               }
            }

            if (this.supplyChestPos == null) {
               this.warning("未识别到<补给>容器");
            } else if (this.outputChestPos == null) {
               this.warning("未识别到<输出>容器");
            } else {
               this.mapCenter = this.mapOrigin.add(64, 0, 64);
               this.cartographyTablePos = this.findBlock(var0 -> var0 == Blocks.CARTOGRAPHY_TABLE);
               if (this.cartographyTablePos == null) {
                  this.warning("未识别到<制图台>");
               } else {
                  this.anvilPos = this.findBlock(var0 -> var0 instanceof AnvilBlock);
                  if (this.anvilPos == null) {
                     this.warning("未识别到<铁砧>");
                  } else if (this.itemChestPosMap.size() < HeItemUtils.CARPETS.size()) {
                     List<Item> var19 = new ArrayList<Item>(HeItemUtils.CARPETS);

                     for (Item var24 : this.itemChestPosMap.keySet()) {
                        var19.remove(var24);
                     }

                     String var22 = var19.stream().map(Names::get).collect(Collectors.joining(","));
                     this.warning("缺少地毯容器: %s", var22);
                  } else {
                     this.printRows.clear();
                     byte var18 = 2;
                     byte var20 = 5;
                     byte var23 = 2;
                     byte var25 = 126;
                     int var26 = 2;

                     while (true) {
                        List var28 = new ArrayList();

                        for (byte var30 = var23; var30 <= var25; var30 += var18) {
                           var28.add(this.mapOrigin.add(var30, 0, var26));
                        }

                        var28.add(this.mapOrigin.add(127, 0, var26));
                        this.printRows.add(var28);
                        var26 += var20;
                        if (var26 >= 128) {
                           if (var26 < 130) {
                              List var32 = new ArrayList();

                              for (byte var35 = var25; var35 >= 0; var35 -= var18) {
                                 var32.add(this.mapOrigin.add(var35, 0, var25));
                              }

                              var32.add(this.mapOrigin.add(0, 0, var26));
                              this.printRows.add(var32);
                           }
                           break;
                        }

                        List var31 = new ArrayList();

                        for (byte var33 = var25; var33 >= 0; var33 -= var18) {
                           var31.add(this.mapOrigin.add(var33, 0, var26));
                        }

                        var31.add(this.mapOrigin.add(0, 0, var26));
                        this.printRows.add(var31);
                        var26 += var20;
                        if (var26 >= 128) {
                           if (var26 < 130) {
                              List var34 = new ArrayList();

                              for (byte var36 = var23; var36 < 128; var36 += var18) {
                                 var34.add(this.mapOrigin.add(var36, 0, var25));
                              }

                              var34.add(this.mapOrigin.add(127, 0, var26));
                              this.printRows.add(var34);
                           }
                           break;
                        }
                     }

                     int var29 = this.itemChestPosMap.values().stream().mapToInt(List::size).sum();
                     this.warning("初始化成功, 共[%s]个补给点, 共需打印[%s]行", var29, this.printRows.size() + 1);
                  }
               }
            }
         } else {
            this.warning("玩家或世界未加载");
         }
      }
   }

   private BlockPos findBlock(Predicate<Block> var1) {
      byte var2 = 8;

      for (int var3 = -2; var3 <= 1; var3++) {
         for (int var4 = -var2; var4 < var2; var4++) {
            for (int var5 = -var2; var5 < var2; var5++) {
               BlockPos var6 = this.mapCenter.add(var4, var3, var5);
               Block var7 = this.mc.world.getBlockState(var6).getBlock();
               if (var1.test(var7)) {
                  return var6;
               }
            }
         }
      }

      return null;
   }

   private List<BlockPos> getScanPositions(BlockPos pos) {
      byte var2 = 5;
      List var3 = new ArrayList((2 + var2 + 1) * var2);
      if (this.currentRow % 2 == 0) {
         int var4 = Math.max(-2 - var2, this.mapOrigin.getX() - pos.getX());

         for (int var5 = var4; var5 <= 1; var5++) {
            for (int var6 = -2; var6 <= 2; var6++) {
               var3.add(pos.add(var5, 0, var6));
            }
         }
      } else {
         int var7 = Math.min(2 + var2, this.mapOrigin.getX() + 127 - pos.getX());

         for (int var8 = var7; var8 >= -1; var8--) {
            for (int var9 = -2; var9 <= 2; var9++) {
               var3.add(pos.add(var8, 0, var9));
            }
         }
      }

      return var3;
   }

   private List<BlockPos> getNeededPositions(BlockPos pos) {
      List var2 = new ArrayList();
      if (this.currentRow % 2 == 0) {
         for (int var3 = -2; var3 <= 2; var3++) {
            this.collectNeededPositions(pos, 2, var3, var2);
         }
      } else {
         for (int var4 = 2; var4 >= -2; var4--) {
            this.collectNeededPositions(pos, 2, var4, var2);
         }
      }

      return var2;
   }

   private void collectNeededPositions(BlockPos var1, int var2, int var3, List<BlockPos> var4) {
      int[] var5 = new int[var2 * 2 + 1];
      int var6 = 1;
      int var7 = 1;

      while (var6 <= var2) {
         var5[var7] = -var6;
         var5[++var7] = var6;
         var7++;
         var6++;
      }

      for (int var9 : var5) {
         BlockPos var10 = var1.add(var3, 0, var9);
         BlockState var11 = this.schematicWorld.getBlockState(var10);
         if (!var11.isAir()) {
            BlockState var12 = this.mc.world.getBlockState(var10);
            Item var13 = var11.getBlock().asItem();
            Block var14 = var12.getBlock();
            if (var13 != var14.asItem() && (var12.isAir() || var14 == Blocks.WATER)) {
               var4.add(var10);
            }
         }
      }
   }

   private void sortInventory() {
      ItemClearUp var1 = Modules.get().get(ItemClearUp.class);
      if (!var1.isActive()) {
         this.warning("快捷物品操作模块未开启, 跳过排序");
         var1.toggle();
      } else if (!(this.mc.currentScreen instanceof InventoryScreen)) {
         this.mc.setScreen(new InventoryScreen(this.mc.player));
         this.setDelay();
      } else if (!this.sortingInProgress) {
         var1.a();
         this.sortingInProgress = true;
         this.setDelay();
      } else if (var1.startSort()) {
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
      Printer var1 = Modules.get().get(Printer.class);
      var1.setBlockPosSupplier(
         () -> {
            if (this.currentPrintPos == null) {
               return Collections.emptyList();
            } else {
               return this.mc.player.getEntityPos().distanceTo(this.currentPrintPos.toCenterPos()) > 10.0
                  ? Collections.emptyList()
                  : this.getNeededPositions(this.currentPrintPos);
            }
         }
      );
   }

   private void finishPrinting() {
      this.info("地毯打印完毕, 开始绘制地图");
      LotusUtils.stopPrinter();
      this.step = Steps.SUPPLY;
   }

   @Override
   public WWidget getWidget(GuiTheme var1) {
      WVerticalList var2 = var1.verticalList();
      WTable var3 = var2.add(var1.table()).expandX().widget();
      WButton var4 = var3.add(var1.button("打开投影目录")).expandX().widget();
      var4.action = () -> {
         Path var0 = DataManager.getSchematicsBaseDirectory();
         File var1x = var0.toFile();
         LotusUtils.openFolder(var1x);
      };
      WButton var5 = var3.add(var1.button("打开地图画目录")).expandX().widget();
      var5.action = () -> {
         File var1x = this.findCartographyTable().toFile();
         LotusUtils.openFolder(var1x);
      };
      return var2;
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
      Collection<File> var2 = this.listLitematicFiles();
      String var3 = var2.stream().map(File::getName).map(var0 -> {
         int var1 = var0.indexOf(46);
         return var1 > 0 ? var0.substring(0, var1) : var0;
      }).sorted(NumberNameComparator.INSTANCE).collect(Collectors.joining(","));
      if (!var3.isEmpty()) {
         this.info("投影文件已更新, 请重新打开界面 : %s", var3);
         this.schematicName.set(var3);
      }
   }

   private Collection<File> listLitematicFiles() {
      Path var1 = this.getSchematicDir();
      File var2 = var1.toFile();
      return var2.exists() && var2.isDirectory() ? FileUtils.listFiles(var2, new String[]{".litematic"}, false) : Collections.emptyList();
   }

   private Path findCartographyTable() {
      Path var1 = this.getSchematicDir();

      try {
         Files.createDirectories(var1);
      } catch (IOException var3) {
         this.error("创建投影目录失败 : {}", var3.getMessage());
      }

      return var1;
   }

   private Path getSchematicDir() {
      String var1 = this.schematicPath.get();
      return DataManager.getSchematicsBaseDirectory().resolve(var1);
   }

   private BlockPos atPlayerY(BlockPos pos) {
      int var2 = this.mc.player.getBlockY();
      return pos.getY() < var2 ? new BlockPos(pos.getX(), var2, pos.getZ()) : pos;
   }

   @Override
   public void onDeactivate() {
      super.onDeactivate();
      LotusUtils.stopPrinter();
      LotusUtils.disableFreeLook();
      this.resetState();
   }

}

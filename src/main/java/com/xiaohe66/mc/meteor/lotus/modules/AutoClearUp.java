package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.block.BlockState;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.BlockPos;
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
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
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
import meteordevelopment.meteorclient.settings.ItemListSetting;
import meteordevelopment.meteorclient.settings.ItemSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.InvUtils;

public class AutoClearUp extends WarehouseModule {
   private final Setting<Integer> scanRange = this.sgGeneral
      .add(new Builder().name("扫描范围").description("检测展示框和箱子的范围").defaultValue(50).min(1).sliderMax(100).build());
   private final Setting<Integer> operationCount = this.sgGeneral
      .add(new Builder().name("操作数").description("每次操作的物品数量").min(1).sliderMax(27).defaultValue(18).build());
   private final Setting<Integer> takeEmptyCount = this.sgGeneral
      .add(new Builder().name("拿取空盒数").description("拿取空盒时, 需要拿的空盒数量").min(1).sliderMax(9).defaultValue(2).build());
   private final Setting<Item> emptyBoxMarker = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.ItemSetting.Builder()
            .name("空盒标识")
            .description("空盒箱子展示框上的物品")
            .filter(HeItemUtils::isShulkerBox)
            .defaultValue(Items.SHULKER_BOX)
            .build()
      );
   private final Setting<Item> sortBoxMarker = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.ItemSetting.Builder()
            .name("待整理标识")
            .description("待整理箱子展示框上的物品")
            .filter(HeItemUtils::isShulkerBox)
            .defaultValue(Items.WHITE_SHULKER_BOX)
            .build()
      );
   private final Setting<Item> unsortableMarker = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.ItemSetting.Builder()
            .name("无法整理标识")
            .description("无法整理箱子展示框上的物品")
            .filter(HeItemUtils::isShulkerBox)
            .defaultValue(Items.BLUE_SHULKER_BOX)
            .build()
      );
   private final Setting<String> configPath = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.StringSetting.Builder()
            .name("散装物品配置")
            .description("散装物品分类配置文件路径(相对Lotus文件夹, 也可填绝对路径), 文件格式: {\"目标物品id\":[\"关联物品id\", ...]}, 修改后需重新初始化")
            .defaultValue("warehouse/mappings.json")
            .build()
      );
   private final Setting<Boolean> initSetting = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
            .name("初始化")
            .description("使用前需要先初始化，保存所有箱子位置")
            .defaultValue(false)
            .onChanged(this::doInit)
            .build()
      );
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
      this.addStep(Steps.PUT_ITEM, this::putSortItem);
      this.addStep(Steps.PUT_ITEM2, this::putMappedItem);
      this.addStep(Steps.TAKE_ITEM, this::takeKit);
      this.addStep(Steps.PLACE_EMPTY_KIT, () -> this.placeEmptyKit(this.currentKit));
      this.addStep(Steps.TAKE_EMPTY_KIT, () -> this.takeEmptyKit(this.emptyPos, this.takeEmptyCount.get()));
      this.addStep(Steps.PUT_EMPTY_KIT, () -> this.putKit(this.emptyPos));
      this.addStep(Steps.TAKE_KIT, this::takeMappedFromContainer);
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

   private void doInit(Boolean enabled) {
      if (Boolean.TRUE.equals(enabled)) {
         this.initSetting.set(false);
         if (this.mc.player != null && this.mc.world != null) {
            boolean var2 = this.initWarehouse();
            if (!var2) {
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
      Map var1 = HePosUtils.scanFrames(this.scanRange.get(), 4);
      this.sortPos = (StoragePos)var1.remove(ItemBo.of(this.sortBoxMarker.get()));
      this.emptyPos = (StoragePos)var1.remove(ItemBo.of(this.emptyBoxMarker.get()));
      this.unsortablePos = (StoragePos)var1.remove(ItemBo.of(this.unsortableMarker.get()));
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
      List var1 = this.mc
         .world
         .getEntitiesByClass(ItemEntity.class, this.mc.player.getBoundingBox().expand(5.0), var0 -> HeItemUtils.isShulkerBox(var0.getStack().getItem()));
      if (!var1.isEmpty()) {
         ItemEntity var11 = (ItemEntity)var1.getFirst();
         BlockPos var12 = null;
         if (var11.getY() != this.mc.player.getBlockY()) {
            var12 = HePosUtils.getBlockPos(var11.getEntityPos());
         }

         if (var12 == null) {
            var12 = var11.getBlockPos();
         }

         this.gotoTargetIfNeed(var12, 0, Steps.NEXT, "捡kit");
      } else {
         int var2 = 0;
         int var3 = -1;

         while (true) {
            ShulkerBoxReader var4 = this.findShulkerInPlayer(var0 -> true);
            if (var4 == null) {
               break;
            }

            int var5 = this.getCurPlayerSlot();
            if (var3 == var5) {
               break;
            }

            if (var3 == -1) {
               var3 = var5;
            }

            if (var4.isEmpty()) {
               if (++var2 >= this.takeEmptyCount.get()) {
                  this.step = Steps.PUT_EMPTY_KIT;
                  return;
               }
            } else {
               if (var4.isSameItem()) {
                  ItemBo var15 = var4.getFirstItemBo();
                  if (this.warehouseHelper.isMapped(var15)) {
                     this.step = Steps.PUT_KIT;
                  } else {
                     this.step = Steps.PUT_MISC_KIT;
                  }

                  return;
               }

               Map var6 = var4.readItemQtyMap();
               boolean var7 = true;
               Iterator var8 = var6.entrySet().iterator();

               while (true) {
                  if (var8.hasNext()) {
                     Entry var9 = (Entry)var8.next();
                     ItemBo var10 = (ItemBo)var9.getKey();
                     if (!this.warehouseHelper.isMapped(var10)) {
                        continue;
                     }

                     var7 = false;
                  }

                  if (var7) {
                     this.step = Steps.PUT_MISC_KIT;
                     return;
                  }
                  break;
               }
            }
         }

         Set var13 = Set.of(this.mc.player.getInventory().getSelectedSlot());
         Map var14 = HeInvUtils.countItems(var13, null);
         ItemBo var16 = this.warehouseHelper.findNearestMapped(var14.keySet());
         if (var16 != null) {
            this.currentKit = this.warehouseHelper.getMappedPosition(var16);
            this.currentRelatedItems = this.warehouseHelper.getRelatedItems(var16.getItem());
            this.step = Steps.PUT_ITEM2;
         } else {
            var16 = this.warehouseHelper.findNearestUnmapped(var14.keySet());
            if (var16 != null) {
               this.currentKit = this.warehouseHelper.getUnmappedPosition(var16);
               this.currentItem = var16;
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
      ShulkerBoxReader var1 = this.findShulkerInPlayer(var1x -> {
         if (var1x.isSameItem()) {
            ItemBo var2x = var1x.getFirstItemBo();
            return this.warehouseHelper.isMapped(var2x);
         } else {
            return false;
         }
      });
      if (var1 == null) {
         this.closeNext(Steps.NEXT);
      } else {
         ItemBo var2 = var1.getFirstItemBo();
         StoragePos var3 = this.warehouseHelper.getUnmappedPosition(var2);
         if (var3 == null) {
            var3 = this.warehouseHelper.getMappedPosition(var2);
         }

         if (this.notInOperationRange(var3)) {
            this.gotoTarget(var3.getBtnPos(), 0, Steps.PUT_KIT);
         } else {
            this.openChest(var3.getPutPos(), var1x -> {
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
      ShulkerBoxReader var1 = this.findShulkerInPlayer(var1x -> {
         if (var1x.isEmpty()) {
            return false;
         }

         if (var1x.isSameItem()) {
            ItemBo var6 = var1x.getFirstItemBo();
            return !this.warehouseHelper.isMapped(var6);
         }

         Map<ItemBo, Integer> var2 = var1x.readItemQtyMap();

         for (Entry var4 : var2.entrySet()) {
            ItemBo var5 = (ItemBo)var4.getKey();
            if (this.warehouseHelper.isMapped(var5)) {
               return false;
            }
         }

         return true;
      });
      if (var1 == null) {
         this.closeNext(Steps.NEXT);
      } else if (this.notInOperationRange(this.unsortablePos)) {
         this.gotoTarget(this.unsortablePos.getBtnPos(), 0, Steps.PUT_MISC_KIT);
      } else {
         this.openChest(this.unsortablePos.getPutPos(), var1x -> {
            if (this.isContainerFull()) {
               this.breakStep("箱子满了");
            } else {
               InvUtils.shiftClick().slot(this.getCurPlayerSlot());
               this.setDelay();
            }
         });
      }
   }

   private void takeMappedFromContainer() {
      if (this.operationCounter >= this.operationCount.get()) {
         this.closeNext(Steps.NEXT);
      } else if (this.notInOperationRange(this.sortPos)) {
         this.gotoTarget(this.sortPos.getBtnPos(), 0, Steps.TAKE_KIT);
      } else {
         this.openChest(this.sortPos.getTakePos(), var1 -> {
            ItemStack var2 = this.findScreenStack(var1x -> {
               ItemBo var2x = new ItemBo(var1x);
               return this.warehouseHelper.isMapped(var2x);
            });
            if (!var2.isEmpty()) {
               this.info("拿取物品: " + Names.get(var2));
               InvUtils.shiftClick().slotId(this.getCurScreenSlot());
               this.setDelay();
               this.operationCounter++;
            } else {
               ShulkerBoxReader var3 = this.findShulkerInScreen(this::containsMapped);
               if (var3 == null) {
                  this.allDone = true;
                  this.closeNext(Steps.NEXT);
               } else {
                  this.info("拿取kit");
                  InvUtils.shiftClick().slotId(this.getCurScreenSlot());
                  this.delayCloseNext(Steps.PLACE_KIT);
               }
            }
         });
      }
   }

   private void takeKit() {
      if (this.operationCounter >= this.operationCount.get()) {
         this.closeNext(Steps.NEXT);
      } else {
         BlockState var1 = this.mc.world.getBlockState(this.sortPos.getKitPos());
         if (var1.isAir()) {
            this.closeNext(Steps.PLACE_KIT);
         } else if (!(var1.getBlock() instanceof ShulkerBoxBlock)) {
            this.breakStep("<kit位置>被占用");
         } else if (this.notInOperationRange(this.sortPos)) {
            this.gotoTarget(this.sortPos.getBtnPos(), 0, Steps.TAKE_ITEM);
         } else {
            this.openChest(this.sortPos.getKitPos(), var1x -> {
               ItemStack var2 = this.findScreenStack(var1xx -> {
                  ItemBo var2x = new ItemBo(var1xx);
                  return this.warehouseHelper.isMapped(var2x);
               });
               if (var2.isEmpty()) {
                  this.currentBreakKit = this.sortPos;
                  this.delayCloseNext(Steps.BREAK_KIT);
               } else {
                  this.info("拿取物品: " + Names.get(var2));
                  InvUtils.shiftClick().slotId(this.getCurScreenSlot());
                  this.setDelay();
                  this.operationCounter++;
               }
            });
         }
      }
   }

   private void putSortItem() {
      BlockState var1 = this.mc.world.getBlockState(this.currentKit.getKitPos());
      if (var1.isAir()) {
         this.closeNext(Steps.PLACE_EMPTY_KIT);
      } else if (!(var1.getBlock() instanceof ShulkerBoxBlock)) {
         this.breakStep("<kit位置>被占用");
      } else if (this.notInOperationRange(this.currentKit)) {
         this.gotoTarget(this.currentKit.getBtnPos(), 0, Steps.PUT_ITEM);
      } else {
         ItemStack var2 = this.findPlayerStack(var1x -> this.isNotSelectedSlot() && new ItemBo(var1x).equals(this.currentItem));
         if (var2.isEmpty()) {
            this.closeNext(Steps.NEXT);
         } else {
            this.openChest(this.currentKit.getKitPos(), var1x -> {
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

   private void putMappedItem() {
      if (this.notInOperationRange(this.currentKit)) {
         this.gotoTarget(this.currentKit.getBtnPos(), 0, Steps.PUT_ITEM2);
      } else {
         ItemStack var1 = this.findPlayerStack(var1x -> this.isNotSelectedSlot() && this.currentRelatedItems.contains(var1x.getItem()));
         if (var1.isEmpty()) {
            this.closeNext(Steps.NEXT);
         } else {
            this.openChest(this.currentKit.getPutPos(), var1x -> {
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
   public NbtCompound toTag() {
      NbtCompound var1 = super.toTag();
      NbtList var2 = new NbtList();

      for (ClearUpMapping var4 : this.mappings.values()) {
         var2.add(var4.toTag());
      }

      var1.put("clearUpMappings", var2);
      return var1;
   }

   @Override
   public Module fromTag(NbtCompound tag) {
      super.fromTag(tag);
      if (tag.contains("clearUpMappings")) {
         NbtList var2 = tag.getListOrEmpty("clearUpMappings");
         this.mappings.clear();

         for (NbtElement var4 : var2) {
            if (var4.getType() == 10) {
               ClearUpMapping var5 = new ClearUpMapping().fromTag((NbtCompound)var4);
               this.mappings.put(var5.getTargetItem(), var5);
            }
         }
      }

      return this;
   }

   @Override
   public WWidget getWidget(GuiTheme theme) {
      WVerticalList var2 = theme.verticalList();
      this.buildWidget(theme, var2);
      return var2;
   }

   private void buildWidget(GuiTheme theme, WVerticalList list) {
      WSection var3 = list.add(theme.section("散装物品分类 (" + this.mappings.size() + ")")).expandX().widget();
      WTable var4 = var3.add(theme.table()).expandX().widget();

      List<ClearUpMapping> var20 = new ArrayList<>(this.mappings.values());
      for (ClearUpMapping var7 : var20) {
         Item var8 = var7.getTargetItem();
         ItemStack var9 = var7.getTargetItem().getDefaultStack();
         var4.add(theme.item(var9));
         WButton var10 = var4.add(theme.button(Names.get(var7.getTargetItem()))).expandX().widget();
         var10.action = () -> {
            ItemSetting var5 = new meteordevelopment.meteorclient.settings.ItemSetting.Builder()
               .name("target-item")
               .description("")
               .defaultValue(var7.getTargetItem())
               .onChanged(var5x -> {
                  this.mappings.remove(var8);
                  var7.setTargetItem(var5x);
                  this.mappings.put(var5x, var7);
                  list.clear();
                  this.buildWidget(theme, list);
               })
               .build();
            this.mc.setScreen(new ItemSettingScreen(theme, var5));
         };
         String var11 = var7.getRelatedItems().isEmpty() ? "空" : var7.getRelatedItems().size() + " 个物品";
         WButton var12 = var4.add(theme.button(var11)).expandX().widget();
         var12.action = () -> {
            ItemListSetting var4x = new meteordevelopment.meteorclient.settings.ItemListSetting.Builder()
               .name("related-items")
               .description("")
               .defaultValue(var7.getRelatedItems().toArray(new Item[0]))
               .onChanged(var1x -> var7.setRelatedItems(new HashSet<>(var1x)))
               .build();
            ItemListSettingScreen var5 = new ItemListSettingScreen(theme, var4x);
            var5.onClosed(() -> {
               list.clear();
               this.buildWidget(theme, list);
            });
            this.mc.setScreen(var5);
         };
         WCheckbox var13 = var4.add(theme.checkbox(var7.isEnabled())).widget();
         var13.action = () -> var7.setEnabled(var13.checked);
         WMinus var14 = var4.add(theme.minus()).widget();
         var14.action = () -> {
            this.mappings.remove(var7.getTargetItem());
            list.clear();
            this.buildWidget(theme, list);
         };
         var4.row();
      }

      WTable var15 = list.add(theme.table()).expandX().widget();
      WButton var16 = var15.add(theme.button("新增分类")).expandX().widget();
      var16.action = () -> {
         this.mappings.put(Items.AIR, new ClearUpMapping());
         list.clear();
         this.buildWidget(theme, list);
      };
      WButton var17 = var15.add(theme.button("导入配置")).expandX().widget();
      var17.action = () -> {
         this.warning("导入配置");
         this.mappings.clear();
         Map var3x = ConfigUtils.loadMappings(this.configPath.get());
         this.mappings.putAll(var3x);
         this.warning("已加载散装物品分类: " + var3x.size() + " 组");
         list.clear();
         this.buildWidget(theme, list);
      };
      WButton var18 = var15.add(theme.button("导出配置")).expandX().widget();
      var18.action = () -> {
         this.warning("导出配置");
         ConfigUtils.saveMappings(this.configPath.get(), this.mappings);
      };
      WButton var19 = var15.add(theme.button("打开配置文件夹")).expandX().widget();
      var19.action = () -> {
         File var1 = ConfigUtils.resolveConfigPath(this.configPath.get()).getParent().toFile();
         LotusUtils.openFolder(var1);
      };
      var15.row();
   }

   private boolean containsMapped(ShulkerBoxReader box) {
      Map var2 = box.readItemQtyMap();
      Iterator var3 = var2.entrySet().iterator();
      if (var3.hasNext()) {
         Entry var4 = (Entry)var3.next();
         ItemBo var5 = (ItemBo)var4.getKey();
         return this.warehouseHelper.isMapped(var5);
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
      Map var1 = new HashMap();

      for (Entry var3 : this.mappings.entrySet()) {
         if (((ClearUpMapping)var3.getValue()).isEnabled()) {
            var1.put((Item)var3.getKey(), (ClearUpMapping)var3.getValue());
         }
      }

      return var1;
   }
}

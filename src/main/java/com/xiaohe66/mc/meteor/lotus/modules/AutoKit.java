package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.block.BlockState;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import com.xiaohe66.mc.meteor.lotus.bo.ItemBo;
import com.xiaohe66.mc.meteor.lotus.bo.ItemQty;
import com.xiaohe66.mc.meteor.lotus.bo.StoragePos;
import com.xiaohe66.mc.meteor.lotus.modules.step.Steps;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import com.xiaohe66.mc.meteor.lotus.util.HePosUtils;
import com.xiaohe66.mc.meteor.lotus.util.ShulkerBoxReader;
import com.xiaohe66.mc.meteor.lotus.util.WarehouseHelper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.InvUtils;

public class AutoKit extends WarehouseModule {
   private final Setting<Integer> scanRange = this.sgGeneral
      .add(new Builder().name("扫描范围").description("检测展示框和箱子的范围").defaultValue(50).min(1).sliderMax(100).build());
   private final Setting<Integer> operationCount = this.sgGeneral
      .add(new Builder().name("操作数").description("每次操作的物品数量").min(1).sliderMax(9).defaultValue(9).build());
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
   private final Setting<Item> finishBoxMarker = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.ItemSetting.Builder()
            .name("成品标识")
            .description("成品kit箱子展示框上的物品")
            .filter(HeItemUtils::isShulkerBox)
            .defaultValue(Items.LIGHT_BLUE_SHULKER_BOX)
            .build()
      );
   private final Setting<Item> miscBoxMarker = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.ItemSetting.Builder()
            .name("杂盒标识")
            .description("杂盒箱子展示框上的物品")
            .filter(HeItemUtils::isShulkerBox)
            .defaultValue(Items.WHITE_SHULKER_BOX)
            .build()
      );
   private final Setting<Boolean> initSetting = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
            .name("初始化")
            .description("使用前需要先初始化，保存所有箱子位置并读取主手盒子作为模板")
            .defaultValue(false)
            .onChanged(this::init)
            .build()
      );
   private final WarehouseHelper warehouseHelper = new WarehouseHelper();
   private StoragePos finishedKitPos;
   private StoragePos miscKitPos;
   private StoragePos emptyKitPos;
   private final List<ItemQty> templateItemQtyList = new ArrayList<>(27);
   private final Map<ItemBo, Integer> needItemMap = new HashMap<>();
   private int itemIndex = 0;
   private ItemBo currentItem;
   private StoragePos curOperationPos;
   private StoragePos breakPos;

   public AutoKit() {
      super("S自动Kit", "自动装配Kit, 需要在<简易仓库>中使用。由资深猎人<dadou>友情赞助开发。");
      this.addStep(Steps.NEXT, this::nextStep);
      this.addStep(Steps.PUT_ITEM, this::putItem);
      this.addStep(Steps.TAKE_ITEM, this::takeItem);
      this.addStep(Steps.PUT_EMPTY_KIT, () -> this.putKit(this.finishedKitPos));
      this.addStep(Steps.TAKE_EMPTY_KIT, () -> this.takeEmptyKit(this.finishedKitPos, this.takeEmptyCount.get()));
      this.addStep(Steps.PLACE_EMPTY_KIT, () -> {
         this.placeEmptyKit(this.miscKitPos);
         this.itemIndex = 0;
      });
      this.addStep(Steps.PLACE_KIT, () -> this.placeKit(this.curOperationPos, var1 -> {
         Map var2 = var1.readItemQtyMap();
         return var2.containsKey(this.currentItem);
      }));
      this.addStep(Steps.TAKE_KIT, () -> this.takeKit(this.curOperationPos, var1 -> var1.hasItem(this.currentItem)));
      this.addStep(Steps.PUT_KIT, this::putKit);
      this.addStep(Steps.PUT_MISC_KIT, this::takeEmptyKit);
      this.addStep(Steps.BREAK_KIT, () -> this.breakKit(this.breakPos));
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
         this.init(true);
         if (!this.warehouseHelper.hasConfig()) {
            this.warning("自动初始化失败");
            this.toggle();
            return;
         }
      }

      this.itemIndex = 0;
      this.currentItem = null;
      this.curOperationPos = null;
      this.nextStep();
   }

   private void init(Boolean enabled) {
      if (Boolean.TRUE.equals(enabled)) {
         this.initSetting.set(false);
         if (this.mc.player != null && this.mc.world != null) {
            try {
               boolean var2 = this.readTemplateFromMainHand();
               if (!var2) {
                  this.placeEmptyKit();
               }
            } catch (Exception var3) {
               this.error("初始化发生异常 : %s", var3.getMessage());
            }
         } else {
            this.warning("玩家或世界未加载");
         }
      }
   }

   private boolean readTemplateFromMainHand() {
      this.placeEmptyKit();
      AutoClearUp var1 = Modules.get().get(AutoClearUp.class);
      this.warehouseHelper.init(this.scanRange.get(), var1.getEnabledMappings());
      Map var2 = this.warehouseHelper.getMappedPositions();
      this.miscKitPos = (StoragePos)var2.remove(ItemBo.of(this.finishBoxMarker.get()));
      this.finishedKitPos = (StoragePos)var2.remove(ItemBo.of(this.emptyBoxMarker.get()));
      this.emptyKitPos = (StoragePos)var2.remove(ItemBo.of(this.miscBoxMarker.get()));
      if (this.finishedKitPos == null) {
         this.warning("未检测到<空盒>位置，请在对应展示框放置" + Names.get(this.emptyBoxMarker.get()));
         return false;
      }

      if (this.miscKitPos == null) {
         this.warning("未检测到<成品盒>位置，请在对应展示框放置" + Names.get(this.finishBoxMarker.get()));
         return false;
      }

      if (this.emptyKitPos == null) {
         this.warning("未检测到<杂盒>位置，请在对应展示框放置" + Names.get(this.miscBoxMarker.get()));
         return false;
      }

      ItemStack var3 = this.mc.player.getMainHandStack();
      if (!HeItemUtils.isShulkerBox(var3.getItem())) {
         this.warning("主手未持有潜影盒，请手持模板盒子后重新初始化");
         return false;
      }

      ShulkerBoxReader var4 = new ShulkerBoxReader(var3);
      if (var4.isEmpty()) {
         this.warning("主手潜影盒为空，请放入模板物品后重新初始化");
         return false;
      }

      this.templateItemQtyList.clear();

      for (ItemStack var6 : var4) {
         if (var6.isEmpty()) {
            this.templateItemQtyList.add(null);
         } else {
            ItemBo var7 = new ItemBo(var6);
            int var8 = var6.getCount();
            if (var8 < var6.getMaxCount()) {
               int var9 = var6.getMaxCount() / 2;
               var8 = var8 >= var9 ? var9 : 1;
            }

            this.templateItemQtyList.add(new ItemQty(var7, var8));
         }
      }

      if (this.templateItemQtyList.isEmpty()) {
         this.warning("未能从主手盒子读取到模板物品");
         return false;
      } else {
         this.warehouseHelper.printIdentified();
         this.info("初始化完毕！");
         return true;
      }
   }

   private void nextStep() {
      List var1 = this.mc
         .world
         .getEntitiesByClass(ItemEntity.class, this.mc.player.getBoundingBox().expand(5.0), var0 -> HeItemUtils.isShulkerBox(var0.getStack().getItem()));
      if (!var1.isEmpty()) {
         ItemEntity var13 = (ItemEntity)var1.getFirst();
         BlockPos var14 = null;
         if (var13.getY() != this.mc.player.getBlockY()) {
            var14 = HePosUtils.getBlockPos(var13.getEntityPos());
         }

         if (var14 == null) {
            var14 = var13.getBlockPos();
         }

         this.gotoTargetIfNeed(var14, 0, Steps.NEXT, "捡kit");
      } else {
         int var2 = 0;
         int var3 = -1;

         while (true) {
            ShulkerBoxReader var4 = this.findShulkerInPlayer(var0 -> true);
            if (var4 == null) {
               break;
            }

            if (!var4.isEmpty()) {
               if (var4.matchesQtyTemplate(this.templateItemQtyList)) {
                  this.step = Steps.PUT_KIT;
               } else {
                  this.step = Steps.PUT_MISC_KIT;
               }

               return;
            }

            int var5 = this.getCurPlayerSlot();
            if (var3 == var5) {
               break;
            }

            if (var3 == -1) {
               var3 = var5;
            }

            if (++var2 >= this.takeEmptyCount.get()) {
               this.step = Steps.PUT_EMPTY_KIT;
               return;
            }
         }

         this.needItemMap.clear();
         int var15 = Math.min(this.templateItemQtyList.size(), this.itemIndex + this.operationCount.get());

         for (int var16 = this.itemIndex; var16 < var15; var16++) {
            ItemQty var6 = this.templateItemQtyList.get(var16);
            this.needItemMap.merge(var6.getItem(), var6.getCount(), Integer::sum);
         }

         if (this.needItemMap.isEmpty()) {
            this.setBreakFullKit();
         } else {
            Set var17 = this.needItemMap.keySet();
            Map var18 = HeInvUtils.countItems(this.warehouseHelper.getLockedSlots(), var17);
            Set<ItemBo> var7 = new HashSet<>();

            for (Entry var9 : this.needItemMap.entrySet()) {
               ItemBo var10 = (ItemBo)var9.getKey();
               Integer var11 = (Integer)var18.get(var10);
               if (var11 != null) {
                  Integer var12 = (Integer)var9.getValue();
                  if (var11 >= var12) {
                     var7.add(var10);
                  } else {
                     this.needItemMap.put(var10, var12 - var11);
                  }
               }
            }

            if (var7.equals(this.needItemMap)) {
               this.step = Steps.PUT_ITEM;
            } else {
               for (ItemBo var20 : var7) {
                  this.needItemMap.remove(var20);
               }

               this.step = Steps.TAKE_ITEM;
            }
         }
      }
   }

   private void putKit() {
      this.putKit(this.miscKitPos, var1 -> var1.matchesQtyTemplate(this.templateItemQtyList));
   }

   private void takeEmptyKit() {
      this.putKit(this.emptyKitPos, var1 -> !var1.isEmpty() && !var1.matchesQtyTemplate(this.templateItemQtyList));
   }

   private void takeItem() {
      if (this.needItemMap.isEmpty()) {
         this.info("拿够操作数, 去放");
         this.closeNext(Steps.PUT_ITEM);
      } else {
         ItemBo var1 = this.warehouseHelper.findNearestUnmapped(this.needItemMap.keySet());
         if (var1 == null) {
            this.warning("缺少盒装kit: %s", var1.getName());
            this.toggle();
         } else {
            this.curOperationPos = this.warehouseHelper.getUnmappedPosition(var1);
            this.currentItem = var1;
            BlockState var2 = this.mc.world.getBlockState(this.curOperationPos.getKitPos());
            if (var2.isAir()) {
               this.info("需要放kit");
               this.closeNext(Steps.PLACE_KIT);
            } else if (!(var2.getBlock() instanceof ShulkerBoxBlock)) {
               this.breakStep("<kit位置>被占用");
            } else if (this.notInOperationRange(this.curOperationPos)) {
               this.info("[%s]距离不够", this.currentItem.getName());
               HeInvUtils.closeCurScreen();
               this.gotoTarget(this.curOperationPos.getBtnPos(), 0, Steps.TAKE_ITEM);
            } else {
               this.openChest(this.curOperationPos.getKitPos(), var2x -> {
                  Integer var3 = this.needItemMap.get(var1);
                  int var4 = Math.min(var3, var1.getItem().getMaxCount());
                  ItemStack var5 = this.findScreenStack(itemStack -> var1.isSameItem(itemStack) && itemStack.getCount() >= var4);
                  if (var5.isEmpty()) {
                     this.breakPos = this.curOperationPos;
                     this.closeNext(Steps.BREAK_KIT);
                  } else {
                     int var6 = var5.getCount();
                     this.info("拿取物品: " + Names.get(var1.getItem()));
                     InvUtils.shiftClick().slotId(this.getCurScreenSlot());
                     if (var3 <= var6) {
                        this.needItemMap.remove(var1);
                     } else {
                        this.needItemMap.put(var1, var3 - var6);
                     }

                     this.setDelay();
                  }
               });
            }
         }
      }
   }

   private void putItem() {
      if (this.itemIndex >= this.templateItemQtyList.size()) {
         this.setBreakFullKit();
      } else {
         ItemQty var1 = this.templateItemQtyList.get(this.itemIndex);
         ItemStack var2 = this.findPlayerStack(var2x -> this.warehouseHelper.isUnlockedSlot(this.getCurPlayerSlot()) && matchesQty(var1, var2x));
         if (var2.isEmpty()) {
            this.info("放物品但身上没有, next");
            this.closeNext(Steps.NEXT);
         } else {
            BlockState var3 = this.mc.world.getBlockState(this.miscKitPos.getKitPos());
            if (var3.isAir()) {
               this.info("需要补空盒");
               this.closeNext(Steps.PLACE_EMPTY_KIT);
            } else if (!(var3.getBlock() instanceof ShulkerBoxBlock)) {
               this.closeScreen();
               this.breakStep("<成品位置>被占用");
            } else if (this.notInOperationRange(this.miscKitPos)) {
               this.closeScreen();
               this.gotoBtnPos(this.miscKitPos, "<放" + var1.getItem().getName() + ">距离不够, 尝试移动", Steps.PUT_ITEM);
            } else {
               this.openChest(this.miscKitPos.getKitPos(), var3x -> {
                  if (this.hasScreenFull()) {
                     this.setBreakFullKit();
                  } else {
                     ItemStack var4 = var3x.getSlot(this.itemIndex).getStack();
                     if (var4.isEmpty()) {
                        int var5 = this.getCurPlayerSlot();
                        if (var1.getCount() == var2.getCount()) {
                           InvUtils.shiftClick().slot(var5);
                        } else if (var1.getCount() == 1) {
                           HeInvUtils.moveOneFromIndex(var5, this.itemIndex);
                        } else {
                           HeInvUtils.moveHalfFromIndex(var5, this.itemIndex);
                        }

                        this.info("放入[%s]x[%s]", var1.getItem().getName(), var1.getCount());
                        this.setDelay();
                     } else if (!var1.equals(new ItemQty(var4))) {
                        this.setBreakFullKit();
                        return;
                     }

                     this.itemIndex++;
                  }
               });
            }
         }
      }
   }

   private void setBreakFullKit() {
      this.info("kit已满，挖掉存放");
      this.itemIndex = 0;
      this.breakPos = this.miscKitPos;
      this.delayCloseNext(Steps.BREAK_KIT);
   }

   private static boolean matchesQty(ItemQty itemQty, ItemStack itemStack) {
      return itemQty.getItem().isSameItem(itemStack) && itemStack.getCount() % itemQty.getCount() == 0;
   }

   private void placeEmptyKit() {
      this.warehouseHelper.clear();
      this.finishedKitPos = null;
      this.miscKitPos = null;
      this.emptyKitPos = null;
   }

   @Override
   public void onDeactivate() {
      super.onDeactivate();
      this.itemIndex = 0;
      this.currentItem = null;
      this.curOperationPos = null;
      HeInvUtils.closeCurScreen();
   }
}

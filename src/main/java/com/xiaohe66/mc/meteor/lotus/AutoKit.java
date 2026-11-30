package com.xiaohe66.mc.meteor.lotus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;

public class AutoKit extends WarehouseModule {
   private final Setting<Integer> scanRange = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("扫描范围")).description("检测展示框和箱子的范围")).defaultValue(50)).min(1).sliderMax(100).build());
   private final Setting<Integer> operationsPerTick = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("操作数")).description("每次操作的物品数量")).min(1).sliderMax(9).defaultValue(9)).build());
   private final Setting<Integer> emptyBoxTakeCount = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("拿取空盒数")).description("拿取空盒时, 需要拿的空盒数量")).min(1).sliderMax(9).defaultValue(2)).build());
   private final Setting<Item> emptyBoxMarker = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.ItemSetting.Builder)((meteordevelopment.meteorclient.settings.ItemSetting.Builder)((meteordevelopment.meteorclient.settings.ItemSetting.Builder)new meteordevelopment.meteorclient.settings.ItemSetting.Builder()
                     .name("空盒标识"))
                  .description("空盒箱子展示框上的物品"))
               .filter(HeItemUtils::a)
               .defaultValue(Items.SHULKER_BOX))
            .build()
      );
   private final Setting<Item> finishedKitMarker = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.ItemSetting.Builder)((meteordevelopment.meteorclient.settings.ItemSetting.Builder)((meteordevelopment.meteorclient.settings.ItemSetting.Builder)new meteordevelopment.meteorclient.settings.ItemSetting.Builder()
                     .name("成品标识"))
                  .description("成品kit箱子展示框上的物品"))
               .filter(HeItemUtils::a)
               .defaultValue(Items.LIGHT_BLUE_SHULKER_BOX))
            .build()
      );
   private final Setting<Item> miscellaneousBoxMarker = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.ItemSetting.Builder)((meteordevelopment.meteorclient.settings.ItemSetting.Builder)((meteordevelopment.meteorclient.settings.ItemSetting.Builder)new meteordevelopment.meteorclient.settings.ItemSetting.Builder()
                     .name("杂盒标识"))
                  .description("杂盒箱子展示框上的物品"))
               .filter(HeItemUtils::a)
               .defaultValue(Items.WHITE_SHULKER_BOX))
            .build()
      );
   private final Setting<Boolean> initialize = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                        .name("初始化"))
                     .description("使用前需要先初始化，保存所有箱子位置并读取主手盒子作为模板"))
                  .defaultValue(false))
               .onChanged(this::a))
            .build()
      );
   private final WarehouseHelper warehouseHelper = new WarehouseHelper();
   private StoragePos storagePos;
   private StoragePos storagePos2;
   private StoragePos storagePos3;
   private final List<ItemQty> itemQtyList = new ArrayList<>(27);
   private final Map<ItemBo, Integer> numberByItemBo = new HashMap<>();
   private int processingIndex = 0;
   private ItemBo itemBo;
   private StoragePos storagePos4;
   private StoragePos storagePos5;

   public AutoKit() {
      super("S自动Kit", "自动装配Kit, 需要在<简易仓库>中使用。由资深猎人<dadou>友情赞助开发。");
      this.a(Steps.NEXT, this::x);
      this.a(Steps.PUT_ITEM, this::F);
      this.a(Steps.TAKE_ITEM, this::E);
      this.a(Steps.PUT_EMPTY_KIT, () -> this.b(this.storagePos));
      this.a(Steps.TAKE_EMPTY_KIT, () -> this.a(this.storagePos, (Integer)this.emptyBoxTakeCount.get()));
      this.a(Steps.PLACE_EMPTY_KIT, () -> {
         this.c(this.storagePos2);
         this.processingIndex = 0;
      });
      this.a(Steps.PLACE_KIT, () -> this.a(this.storagePos4, shulkerBoxReader -> {
         Map lookup = shulkerBoxReader.i();
         return lookup.containsKey(this.itemBo);
      }));
      this.a(Steps.TAKE_KIT, () -> this.c(this.storagePos4, shulkerBoxReader2 -> shulkerBoxReader2.a(this.itemBo)));
      this.a(Steps.PUT_KIT, this::C);
      this.a(Steps.PUT_MISC_KIT, this::D);
      this.a(Steps.BREAK_KIT, () -> this.d(this.storagePos5));
   }

   @Override
   protected boolean a() {
      return true;
   }

   @Override
   protected boolean b() {
      return this.currentStep != Steps.WALKING;
   }

   @Override
   public void onActivate() {
      super.onActivate();
      if (!this.warehouseHelper.a()) {
         this.warning("启动前没有初始化, 自动初始化", new Object[0]);
         this.a(true);
         if (!this.warehouseHelper.a()) {
            this.warning("自动初始化失败", new Object[0]);
            this.toggle();
            return;
         }
      }

      this.processingIndex = 0;
      this.itemBo = null;
      this.storagePos4 = null;
      this.x();
   }

   private void a(Boolean condition) {
      if (Boolean.TRUE.equals(condition)) {
         this.initialize.set(false);
         if (this.mc.player != null && this.mc.world != null) {
            try {
               boolean condition2 = this.w();
               if (!condition2) {
                  this.H();
               }
            } catch (Exception exception) {
               this.error("初始化发生异常 : %s", new Object[]{exception.getMessage()});
            }
         } else {
            this.warning("玩家或世界未加载", new Object[0]);
         }
      }
   }

   private boolean w() {
      this.H();
      AutoClearUp autoClearUp = (AutoClearUp)Modules.get().get(AutoClearUp.class);
      this.warehouseHelper.a((Integer)this.scanRange.get(), autoClearUp.c());
      Map lookup = this.warehouseHelper.f();
      this.storagePos2 = (StoragePos)lookup.remove(ItemBo.a((Item)this.finishedKitMarker.get()));
      this.storagePos = (StoragePos)lookup.remove(ItemBo.a((Item)this.emptyBoxMarker.get()));
      this.storagePos3 = (StoragePos)lookup.remove(ItemBo.a((Item)this.miscellaneousBoxMarker.get()));
      if (this.storagePos == null) {
         this.warning("未检测到<空盒>位置，请在对应展示框放置" + Names.get((Item)this.emptyBoxMarker.get()), new Object[0]);
         return false;
      } else if (this.storagePos2 == null) {
         this.warning("未检测到<成品盒>位置，请在对应展示框放置" + Names.get((Item)this.finishedKitMarker.get()), new Object[0]);
         return false;
      } else if (this.storagePos3 == null) {
         this.warning("未检测到<杂盒>位置，请在对应展示框放置" + Names.get((Item)this.miscellaneousBoxMarker.get()), new Object[0]);
         return false;
      } else {
         ItemStack stack = this.mc.player.getMainHandStack();
         if (!HeItemUtils.a(stack.getItem())) {
            this.warning("主手未持有潜影盒，请手持模板盒子后重新初始化", new Object[0]);
            return false;
         } else {
            ShulkerBoxReader shulkerBoxReader = new ShulkerBoxReader(stack);
            if (shulkerBoxReader.a()) {
               this.warning("主手潜影盒为空，请放入模板物品后重新初始化", new Object[0]);
               return false;
            } else {
               this.itemQtyList.clear();
               Iterator iterator = shulkerBoxReader.m();

               while (iterator.hasNext()) {
                  ItemStack stack2 = (ItemStack)iterator.next();
                  if (stack2.isEmpty()) {
                     this.itemQtyList.add(null);
                  } else {
                     ItemBo itemBo2 = new ItemBo(stack2);
                     int count = stack2.getCount();
                     if (count < stack2.getMaxCount()) {
                        int maxCount = stack2.getMaxCount() / 2;
                        count = count >= maxCount ? maxCount : 1;
                     }

                     this.itemQtyList.add(new ItemQty(itemBo2, count));
                  }
               }

               if (this.itemQtyList.isEmpty()) {
                  this.warning("未能从主手盒子读取到模板物品", new Object[0]);
                  return false;
               } else {
                  this.warehouseHelper.b();
                  this.warning("初始化完毕！", new Object[0]);
                  return true;
               }
            }
         }
      }
   }

   private void x() {
      List items = this.mc
         .world
         .getEntitiesByClass(ItemEntity.class, this.mc.player.getBoundingBox().expand(5.0), value -> HeItemUtils.a(value.getStack().getItem()));
      if (!items.isEmpty()) {
         ItemEntity itemEntity = (ItemEntity)items.getFirst();
         BlockPos blockPos = null;
         if (itemEntity.getY() != this.mc.player.getBlockY()) {
            blockPos = HePosUtils.a(itemEntity.getEntityPos());
         }

         if (blockPos == null) {
            blockPos = itemEntity.getBlockPos();
         }

         this.a(blockPos, 0, Steps.NEXT, "捡kit");
      } else {
         int number = 0;
         int number2 = -1;

         while (true) {
            ShulkerBoxReader shulkerBoxReader = this.c(shulkerBoxReader2 -> true);
            if (shulkerBoxReader == null) {
               break;
            }

            if (!shulkerBoxReader.a()) {
               if (shulkerBoxReader.a(this.itemQtyList)) {
                  this.currentStep = Steps.PUT_KIT;
               } else {
                  this.currentStep = Steps.PUT_MISC_KIT;
               }

               return;
            }

            int number3 = this.t();
            if (number2 == number3) {
               break;
            }

            if (number2 == -1) {
               number2 = number3;
            }

            if (++number >= (Integer)this.emptyBoxTakeCount.get()) {
               this.currentStep = Steps.PUT_EMPTY_KIT;
               return;
            }
         }

         this.numberByItemBo.clear();
         int number4 = Math.min(this.itemQtyList.size(), this.processingIndex + (Integer)this.operationsPerTick.get());

         for (int index = this.processingIndex; index < number4; index++) {
            ItemQty itemQty = this.itemQtyList.get(index);
            this.numberByItemBo.merge(itemQty.getItem(), itemQty.getQuantity(), Integer::sum);
         }

         if (this.numberByItemBo.isEmpty()) {
            this.G();
         } else {
            Set elements = this.numberByItemBo.keySet();
            Map lookup = HeInvUtils.a(this.warehouseHelper.c(), elements);
            HashSet<ItemBo> itemBoSet = new HashSet<>();

            for (Entry entry : this.numberByItemBo.entrySet()) {
               ItemBo itemBo2 = (ItemBo)entry.getKey();
               Integer number5 = (Integer)lookup.get(itemBo2);
               if (number5 != null) {
                  Integer number6 = (Integer)entry.getValue();
                  if (number5 >= number6) {
                     itemBoSet.add(itemBo2);
                  } else {
                     this.numberByItemBo.put(itemBo2, number6 - number5);
                  }
               }
            }

            if (itemBoSet.equals(this.numberByItemBo.keySet())) {
               this.currentStep = Steps.PUT_ITEM;
            } else {
               for (ItemBo itemBo3 : itemBoSet) {
                  this.numberByItemBo.remove(itemBo3);
               }

               this.currentStep = Steps.TAKE_ITEM;
            }
         }
      }
   }

   private void C() {
      this.b(this.storagePos2, shulkerBoxReader -> shulkerBoxReader.a(this.itemQtyList));
   }

   private void D() {
      this.b(this.storagePos3, shulkerBoxReader -> !shulkerBoxReader.a() && !shulkerBoxReader.a(this.itemQtyList));
   }

   private void E() {
      if (this.numberByItemBo.isEmpty()) {
         this.info("拿够操作数, 去放", new Object[0]);
         this.a(Steps.PUT_ITEM);
      } else {
         ItemBo itemBo2 = this.warehouseHelper.a(this.numberByItemBo.keySet());
         if (itemBo2 == null) {
            this.warning("缺少盒装kit位置: %s", new Object[]{this.numberByItemBo.keySet().stream().map(ItemBo::e).collect(Collectors.joining(","))});
            this.toggle();
         } else {
            this.storagePos4 = this.warehouseHelper.a(itemBo2);
            this.itemBo = itemBo2;
            BlockState blockState = this.mc.world.getBlockState(this.storagePos4.e());
            if (blockState.isAir()) {
               this.info("需要放kit", new Object[0]);
               this.a(Steps.PLACE_KIT);
            } else if (!(blockState.getBlock() instanceof ShulkerBoxBlock)) {
               this.a("<kit位置>被占用");
            } else if (this.a(this.storagePos4)) {
               this.info("[%s]距离不够", new Object[]{this.itemBo.e()});
               HeInvUtils.a();
               this.a(this.storagePos4.f(), 0, Steps.TAKE_ITEM);
            } else {
               this.a(this.storagePos4.e(), value -> {
                  Integer number = this.numberByItemBo.get(itemBo2);
                  int number2 = Math.min(number, itemBo2.a().getMaxCount());
                  ItemStack stack = this.d(value2 -> itemBo2.b(value2) && value2.getCount() >= number2);
                  if (stack.isEmpty()) {
                     stack = this.d(value3 -> itemBo2.b(value3));
                  }

                  if (stack.isEmpty()) {
                     this.storagePos5 = this.storagePos4;
                     this.a(Steps.BREAK_KIT);
                  } else {
                     int count = stack.getCount();
                     this.info("拿取物品: " + Names.get(itemBo2.a()), new Object[0]);
                     InvUtils.shiftClick().slotId(this.v());
                     if (number <= count) {
                        this.numberByItemBo.remove(itemBo2);
                     } else {
                        this.numberByItemBo.put(itemBo2, number - count);
                     }

                     this.l();
                  }
               });
            }
         }
      }
   }

   private void F() {
      if (this.processingIndex >= this.itemQtyList.size()) {
         this.G();
      } else {
         ItemQty itemQty = this.itemQtyList.get(this.processingIndex);
         ItemStack stack = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value -> this.warehouseHelper.a(this.t()) && a(itemQty, value));
         if (stack.isEmpty()) {
            this.info("放物品但身上没有, next", new Object[0]);
            this.a(Steps.NEXT);
         } else {
            BlockState blockState = this.mc.world.getBlockState(this.storagePos2.e());
            if (blockState.isAir()) {
               this.info("需要补空盒", new Object[0]);
               this.a(Steps.PLACE_EMPTY_KIT);
            } else if (!(blockState.getBlock() instanceof ShulkerBoxBlock)) {
               this.y();
               this.a("<成品位置>被占用");
            } else if (this.a(this.storagePos2)) {
               this.y();
               this.a(this.storagePos2, "<放" + itemQty.getItem().e() + ">距离不够, 尝试移动", Steps.PUT_ITEM);
            } else {
               this.a(this.storagePos2.e(), value2 -> {
                  if (this.f()) {
                     this.G();
                  } else {
                     ItemStack stack2 = value2.getSlot(this.processingIndex).getStack();
                     if (stack2.isEmpty()) {
                        int number = this.t();
                        if (itemQty.getQuantity() == stack.getCount()) {
                           InvUtils.shiftClick().slot(number);
                        } else if (itemQty.getQuantity() == 1) {
                           HeInvUtils.b(number, this.processingIndex);
                        } else {
                           HeInvUtils.c(number, this.processingIndex);
                        }

                        this.info("放入[%s]x[%s]", new Object[]{itemQty.getItem().e(), itemQty.getQuantity()});
                        this.l();
                     } else if (!itemQty.equals(new ItemQty(stack2))) {
                        this.G();
                        return;
                     }

                     this.processingIndex++;
                  }
               });
            }
         }
      }
   }

   private void G() {
      this.info("kit已满，挖掉存放", new Object[0]);
      this.processingIndex = 0;
      this.storagePos5 = this.storagePos2;
      this.b(Steps.BREAK_KIT);
   }

   private static boolean a(ItemQty itemQty, ItemStack stack) {
      return itemQty.getItem().b(stack) && stack.getCount() % itemQty.getQuantity() == 0;
   }

   private void H() {
      this.warehouseHelper.j();
      this.storagePos = null;
      this.storagePos2 = null;
      this.storagePos3 = null;
   }

   @Override
   public void onDeactivate() {
      super.onDeactivate();
      this.processingIndex = 0;
      this.itemBo = null;
      this.storagePos4 = null;
      HeInvUtils.a();
   }
}

package com.xiaohe66.mc.meteor.lotus;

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

public class AutoClearUp extends WarehouseModule {
   private final Setting<Integer> scanRange = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("扫描范围")).description("检测展示框和箱子的范围")).defaultValue(50)).min(1).sliderMax(100).build());
   private final Setting<Integer> operationsPerTick = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("操作数")).description("每次操作的物品数量")).min(1).sliderMax(27).defaultValue(18)).build());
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
   private final Setting<Item> unsortedBoxMarker = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.ItemSetting.Builder)((meteordevelopment.meteorclient.settings.ItemSetting.Builder)((meteordevelopment.meteorclient.settings.ItemSetting.Builder)new meteordevelopment.meteorclient.settings.ItemSetting.Builder()
                     .name("待整理标识"))
                  .description("待整理箱子展示框上的物品"))
               .filter(HeItemUtils::a)
               .defaultValue(Items.WHITE_SHULKER_BOX))
            .build()
      );
   private final Setting<Item> unsortableBoxMarker = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.ItemSetting.Builder)((meteordevelopment.meteorclient.settings.ItemSetting.Builder)((meteordevelopment.meteorclient.settings.ItemSetting.Builder)new meteordevelopment.meteorclient.settings.ItemSetting.Builder()
                     .name("无法整理标识"))
                  .description("无法整理箱子展示框上的物品"))
               .filter(HeItemUtils::a)
               .defaultValue(Items.BLUE_SHULKER_BOX))
            .build()
      );
   private final Setting<String> looseItemConfig = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)new meteordevelopment.meteorclient.settings.StringSetting.Builder()
                     .name("散装物品配置"))
                  .description("散装物品分类配置文件路径(相对Lotus文件夹, 也可填绝对路径), 文件格式: {\"目标物品id\":[\"关联物品id\", ...]}, 修改后需重新初始化"))
               .defaultValue("warehouse/mappings.json"))
            .build()
      );
   private final Setting<Boolean> initialize = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                        .name("初始化"))
                     .description("使用前需要先初始化，保存所有箱子位置"))
                  .defaultValue(false))
               .onChanged(this::a))
            .build()
      );
   private final Map<Item, ClearUpMapping> clearUpMappingByItem = new LinkedHashMap<>();
   private final WarehouseHelper warehouseHelper = new WarehouseHelper();
   private StoragePos storagePos;
   private StoragePos storagePos2;
   private StoragePos storagePos3;
   private StoragePos storagePos4;
   private ItemBo itemBo;
   private Set<Item> items;
   private StoragePos storagePos5;
   private boolean G;
   private int H = 0;

   public AutoClearUp() {
      super("S自动分类", "有价值物品打包、散装物品装箱, 需要在lotus简易仓库才可使用。由资深猎人<jiafog199>友情赞助开发");
      this.a(Steps.NEXT, this::x);
      this.a(Steps.PUT_ITEM, this::G);
      this.a(Steps.PUT_ITEM2, this::H);
      this.a(Steps.TAKE_ITEM, this::F);
      this.a(Steps.PLACE_EMPTY_KIT, () -> this.c(this.storagePos4));
      this.a(Steps.TAKE_EMPTY_KIT, () -> this.a(this.storagePos, (Integer)this.emptyBoxTakeCount.get()));
      this.a(Steps.PUT_EMPTY_KIT, () -> this.b(this.storagePos));
      this.a(Steps.TAKE_KIT, this::E);
      this.a(Steps.PUT_KIT, this::C);
      this.a(Steps.PUT_MISC_KIT, this::D);
      this.a(Steps.PLACE_KIT, () -> this.a(this.storagePos2, this::a));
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

      this.G = false;
      this.x();
   }

   private void a(Boolean condition) {
      if (Boolean.TRUE.equals(condition)) {
         this.initialize.set(false);
         if (this.mc.player != null && this.mc.world != null) {
            boolean condition2 = this.w();
            if (!condition2) {
               this.J();
            }
         } else {
            this.warning("玩家或世界未加载", new Object[0]);
         }
      }
   }

   private boolean w() {
      this.J();
      this.warehouseHelper.a((Integer)this.scanRange.get(), this.c());
      Map lookup = HePosUtils.b((Integer)this.scanRange.get(), 4);
      this.storagePos2 = (StoragePos)lookup.remove(ItemBo.a((Item)this.unsortedBoxMarker.get()));
      this.storagePos = (StoragePos)lookup.remove(ItemBo.a((Item)this.emptyBoxMarker.get()));
      this.storagePos3 = (StoragePos)lookup.remove(ItemBo.a((Item)this.unsortableBoxMarker.get()));
      if (this.storagePos == null) {
         this.warning("未检测到<空盒位置>，请在对应展示框放置" + Names.get((Item)this.emptyBoxMarker.get()), new Object[0]);
         return false;
      } else if (this.storagePos2 == null) {
         this.warning("未检测到<待整理位置>，请在对应展示框放置" + Names.get((Item)this.unsortedBoxMarker.get()), new Object[0]);
         return false;
      } else if (this.storagePos3 == null) {
         this.warning("未检测到<无法整理位置>，请在对应展示框放置" + Names.get((Item)this.unsortableBoxMarker.get()), new Object[0]);
         return false;
      } else {
         this.info("初始化完毕！", new Object[0]);
         return true;
      }
   }

   private void x() {
      List items3 = this.mc
         .world
         .getEntitiesByClass(ItemEntity.class, this.mc.player.getBoundingBox().expand(5.0), value -> HeItemUtils.a(value.getStack().getItem()));
      if (!items3.isEmpty()) {
         ItemEntity itemEntity = (ItemEntity)items3.getFirst();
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

            int number3 = this.t();
            if (number2 == number3) {
               break;
            }

            if (number2 == -1) {
               number2 = number3;
            }

            if (shulkerBoxReader.a()) {
               if (++number >= (Integer)this.emptyBoxTakeCount.get()) {
                  this.currentStep = Steps.PUT_EMPTY_KIT;
                  return;
               }
            } else {
               if (shulkerBoxReader.d()) {
                  ItemBo itemBo2 = shulkerBoxReader.b();
                  if (this.warehouseHelper.c(itemBo2)) {
                     this.currentStep = Steps.PUT_KIT;
                  } else {
                     this.currentStep = Steps.PUT_MISC_KIT;
                  }

                  return;
               }

               Map lookup = shulkerBoxReader.i();
               boolean condition = true;
               Iterator iterator = lookup.entrySet().iterator();

               while (true) {
                  if (iterator.hasNext()) {
                     Entry entry = (Entry)iterator.next();
                     ItemBo itemBo3 = (ItemBo)entry.getKey();
                     if (!this.warehouseHelper.c(itemBo3)) {
                        continue;
                     }

                     condition = false;
                  }

                  if (condition) {
                     this.currentStep = Steps.PUT_MISC_KIT;
                     return;
                  }
                  break;
               }
            }
         }

         Set elements = Set.of(this.mc.player.getInventory().getSelectedSlot());
         Map lookup2 = HeInvUtils.a(elements, null);
         ItemBo itemBo4 = this.warehouseHelper.b(lookup2.keySet());
         if (itemBo4 != null) {
            this.storagePos4 = this.warehouseHelper.b(itemBo4);
            this.items = this.warehouseHelper.a(itemBo4.a());
            this.currentStep = Steps.PUT_ITEM2;
         } else {
            itemBo4 = this.warehouseHelper.a(lookup2.keySet());
            if (itemBo4 != null) {
               this.storagePos4 = this.warehouseHelper.a(itemBo4);
               this.itemBo = itemBo4;
               this.currentStep = Steps.PUT_ITEM;
            } else if (this.G) {
               this.warning("分类完成", new Object[0]);
               this.toggle();
            } else {
               this.H = 0;
               this.currentStep = Steps.TAKE_ITEM;
            }
         }
      }
   }

   private void C() {
      ShulkerBoxReader shulkerBoxReader = this.c(shulkerBoxReader2 -> {
         if (shulkerBoxReader2.d()) {
            ItemBo itemBo2 = shulkerBoxReader2.b();
            return this.warehouseHelper.c(itemBo2);
         } else {
            return false;
         }
      });
      if (shulkerBoxReader == null) {
         this.a(Steps.NEXT);
      } else {
         ItemBo itemBo3 = shulkerBoxReader.b();
         StoragePos storagePos6 = this.warehouseHelper.a(itemBo3);
         if (storagePos6 == null) {
            storagePos6 = this.warehouseHelper.b(itemBo3);
         }

         if (this.a(storagePos6)) {
            this.a(storagePos6.f(), 0, Steps.PUT_KIT);
         } else {
            this.a(storagePos6.c(), value -> {
               if (this.q()) {
                  this.a("箱子满了");
               } else {
                  InvUtils.shiftClick().slot(this.t());
                  this.l();
               }
            });
         }
      }
   }

   private void D() {
      ShulkerBoxReader shulkerBoxReader = this.c(shulkerBoxReader2 -> {
         if (shulkerBoxReader2.a()) {
            return false;
         } else if (shulkerBoxReader2.d()) {
            ItemBo itemBo2 = shulkerBoxReader2.b();
            return !this.warehouseHelper.c(itemBo2);
         } else {
            Map<ItemBo, Integer> numberByItemBo = shulkerBoxReader2.i();

            for (Entry entry : numberByItemBo.entrySet()) {
               ItemBo itemBo3 = (ItemBo)entry.getKey();
               if (this.warehouseHelper.c(itemBo3)) {
                  return false;
               }
            }

            return true;
         }
      });
      if (shulkerBoxReader == null) {
         this.a(Steps.NEXT);
      } else if (this.a(this.storagePos3)) {
         this.a(this.storagePos3.f(), 0, Steps.PUT_MISC_KIT);
      } else {
         this.a(this.storagePos3.c(), value -> {
            if (this.q()) {
               this.a("箱子满了");
            } else {
               InvUtils.shiftClick().slot(this.t());
               this.l();
            }
         });
      }
   }

   private void E() {
      if (this.H >= (Integer)this.operationsPerTick.get()) {
         this.a(Steps.NEXT);
      } else if (this.a(this.storagePos2)) {
         this.a(this.storagePos2.f(), 0, Steps.TAKE_KIT);
      } else {
         this.a(this.storagePos2.d(), value -> {
            ItemStack stack = this.d(value2 -> {
               ItemBo itemBo2 = new ItemBo(value2);
               return this.warehouseHelper.c(itemBo2);
            });
            if (!stack.isEmpty()) {
               this.info("拿取物品: " + Names.get(stack), new Object[0]);
               InvUtils.shiftClick().slotId(this.v());
               this.l();
               this.H++;
            } else {
               ShulkerBoxReader shulkerBoxReader = this.e(this::a);
               if (shulkerBoxReader == null) {
                  this.G = true;
                  this.a(Steps.NEXT);
               } else {
                  this.info("拿取kit", new Object[0]);
                  InvUtils.shiftClick().slotId(this.v());
                  this.b(Steps.PLACE_KIT);
               }
            }
         });
      }
   }

   private void F() {
      if (this.H >= (Integer)this.operationsPerTick.get()) {
         this.a(Steps.NEXT);
      } else {
         BlockState blockState = this.mc.world.getBlockState(this.storagePos2.e());
         if (blockState.isAir()) {
            this.a(Steps.PLACE_KIT);
         } else if (!(blockState.getBlock() instanceof ShulkerBoxBlock)) {
            this.a("<kit位置>被占用");
         } else if (this.a(this.storagePos2)) {
            this.a(this.storagePos2.f(), 0, Steps.TAKE_ITEM);
         } else {
            this.a(this.storagePos2.e(), value -> {
               ItemStack stack = this.d(value2 -> {
                  ItemBo itemBo2 = new ItemBo(value2);
                  return this.warehouseHelper.c(itemBo2);
               });
               if (stack.isEmpty()) {
                  this.storagePos5 = this.storagePos2;
                  this.b(Steps.BREAK_KIT);
               } else {
                  this.info("拿取物品: " + Names.get(stack), new Object[0]);
                  InvUtils.shiftClick().slotId(this.v());
                  this.l();
                  this.H++;
               }
            });
         }
      }
   }

   private void G() {
      BlockState blockState = this.mc.world.getBlockState(this.storagePos4.e());
      if (blockState.isAir()) {
         this.a(Steps.PLACE_EMPTY_KIT);
      } else if (!(blockState.getBlock() instanceof ShulkerBoxBlock)) {
         this.a("<kit位置>被占用");
      } else if (this.a(this.storagePos4)) {
         this.a(this.storagePos4.f(), 0, Steps.PUT_ITEM);
      } else {
         ItemStack stack = this.a((java.util.function.Predicate<ItemStack>) value -> this.I() && new ItemBo(value).equals(this.itemBo));
         if (stack.isEmpty()) {
            this.a(Steps.NEXT);
         } else {
            this.a(this.storagePos4.e(), value2 -> {
               if (this.q()) {
                  this.info("[%s]盒子满了", new Object[]{this.itemBo.e()});
                  this.storagePos5 = this.storagePos4;
                  this.b(Steps.BREAK_KIT);
               } else {
                  InvUtils.shiftClick().slot(this.t());
                  this.l();
               }
            });
         }
      }
   }

   private void H() {
      if (this.a(this.storagePos4)) {
         this.a(this.storagePos4.f(), 0, Steps.PUT_ITEM2);
      } else {
         ItemStack stack = this.a((java.util.function.Predicate<ItemStack>) value -> this.I() && this.items.contains(value.getItem()));
         if (stack.isEmpty()) {
            this.a(Steps.NEXT);
         } else {
            this.a(this.storagePos4.c(), value2 -> {
               if (this.q()) {
                  this.warning("箱子满了, 等待一会……", new Object[0]);
                  this.c((Integer)this.delayTicks.get() * 10);
               } else {
                  InvUtils.shiftClick().slot(this.t());
                  this.l();
               }
            });
         }
      }
   }

   public NbtCompound toTag() {
      NbtCompound nbtCompound = super.toTag();
      NbtList nbtList = new NbtList();

      for (ClearUpMapping clearUpMapping : this.clearUpMappingByItem.values()) {
         nbtList.add(clearUpMapping.toTag());
      }

      nbtCompound.put("clearUpMappings", nbtList);
      return nbtCompound;
   }

   public Module fromTag(NbtCompound nbtCompound) {
      super.fromTag(nbtCompound);
      if (nbtCompound.contains("clearUpMappings")) {
         NbtList nbtList = nbtCompound.getListOrEmpty("clearUpMappings");
         this.clearUpMappingByItem.clear();

         for (NbtElement nbtElement : nbtList) {
            if (nbtElement.getType() == 10) {
               ClearUpMapping clearUpMapping = new ClearUpMapping().a((NbtCompound)nbtElement);
               this.clearUpMappingByItem.put(clearUpMapping.a(), clearUpMapping);
            }
         }
      }

      return this;
   }

   public WWidget getWidget(GuiTheme guiTheme) {
      WVerticalList wVerticalList = guiTheme.verticalList();
      this.a(guiTheme, wVerticalList);
      return wVerticalList;
   }

   private void a(GuiTheme guiTheme, WVerticalList wVerticalList) {
      WSection wSection = (WSection)wVerticalList.add(guiTheme.section("散装物品分类 (" + this.clearUpMappingByItem.size() + ")")).expandX().widget();
      WTable wTable = (WTable)wSection.add(guiTheme.table()).expandX().widget();

      for (ClearUpMapping clearUpMapping : new ArrayList<>(this.clearUpMappingByItem.values())) {
         Item item = clearUpMapping.a();
         ItemStack stack = clearUpMapping.a().getDefaultStack();
         wTable.add(guiTheme.item(stack));
         WButton wButton = (WButton)wTable.add(guiTheme.button(Names.get(clearUpMapping.a()))).expandX().widget();
         wButton.action = () -> {
            ItemSetting itemSetting = ((meteordevelopment.meteorclient.settings.ItemSetting.Builder)((meteordevelopment.meteorclient.settings.ItemSetting.Builder)((meteordevelopment.meteorclient.settings.ItemSetting.Builder)((meteordevelopment.meteorclient.settings.ItemSetting.Builder)new meteordevelopment.meteorclient.settings.ItemSetting.Builder()
                           .name("target-item"))
                        .description(""))
                     .defaultValue(clearUpMapping.a()))
                  .onChanged(value -> {
                     this.clearUpMappingByItem.remove(item);
                     clearUpMapping.a(value);
                     this.clearUpMappingByItem.put(value, clearUpMapping);
                     wVerticalList.clear();
                     this.a(guiTheme, wVerticalList);
                  }))
               .build();
            this.mc.setScreen(new ItemSettingScreen(guiTheme, itemSetting));
         };
         String text = clearUpMapping.b().isEmpty() ? "空" : clearUpMapping.b().size() + " 个物品";
         WButton wButton2 = (WButton)wTable.add(guiTheme.button(text)).expandX().widget();
         wButton2.action = () -> {
            ItemListSetting itemListSetting = ((meteordevelopment.meteorclient.settings.ItemListSetting.Builder)((meteordevelopment.meteorclient.settings.ItemListSetting.Builder)((meteordevelopment.meteorclient.settings.ItemListSetting.Builder)new meteordevelopment.meteorclient.settings.ItemListSetting.Builder()
                        .name("related-items"))
                     .description(""))
                  .defaultValue(clearUpMapping.b().toArray(new Item[0]))
                  .onChanged(value2 -> clearUpMapping.a(new HashSet<>(value2))))
               .build();
            ItemListSettingScreen itemListSettingScreen = new ItemListSettingScreen(guiTheme, itemListSetting);
            itemListSettingScreen.onClosed(() -> {
               wVerticalList.clear();
               this.a(guiTheme, wVerticalList);
            });
            this.mc.setScreen(itemListSettingScreen);
         };
         WCheckbox wCheckbox = (WCheckbox)wTable.add(guiTheme.checkbox(clearUpMapping.c())).widget();
         wCheckbox.action = () -> clearUpMapping.a(wCheckbox.checked);
         WMinus wMinus = (WMinus)wTable.add(guiTheme.minus()).widget();
         wMinus.action = () -> {
            this.clearUpMappingByItem.remove(clearUpMapping.a());
            wVerticalList.clear();
            this.a(guiTheme, wVerticalList);
         };
         wTable.row();
      }

      WTable wTable2 = (WTable)wVerticalList.add(guiTheme.table()).expandX().widget();
      WButton wButton3 = (WButton)wTable2.add(guiTheme.button("新增分类")).expandX().widget();
      wButton3.action = () -> {
         this.clearUpMappingByItem.put(Items.AIR, new ClearUpMapping());
         wVerticalList.clear();
         this.a(guiTheme, wVerticalList);
      };
      WButton wButton4 = (WButton)wTable2.add(guiTheme.button("导入配置")).expandX().widget();
      wButton4.action = () -> {
         this.warning("导入配置", new Object[0]);
         this.clearUpMappingByItem.clear();
         Map lookup = ConfigUtils.c((String)this.looseItemConfig.get());
         this.clearUpMappingByItem.putAll(lookup);
         this.warning("已加载散装物品分类: " + lookup.size() + " 组", new Object[0]);
         wVerticalList.clear();
         this.a(guiTheme, wVerticalList);
      };
      WButton wButton5 = (WButton)wTable2.add(guiTheme.button("导出配置")).expandX().widget();
      wButton5.action = () -> {
         this.warning("导出配置", new Object[0]);
         ConfigUtils.a((String)this.looseItemConfig.get(), this.clearUpMappingByItem);
      };
      WButton wButton6 = (WButton)wTable2.add(guiTheme.button("打开配置文件夹")).expandX().widget();
      wButton6.action = () -> {
         File file = ConfigUtils.a((String)this.looseItemConfig.get()).getParent().toFile();
         LotusUtils.a(file);
      };
      wTable2.row();
   }

   private boolean a(ShulkerBoxReader shulkerBoxReader) {
      Map lookup = shulkerBoxReader.i();
      Iterator iterator = lookup.entrySet().iterator();
      if (iterator.hasNext()) {
         Entry entry = (Entry)iterator.next();
         ItemBo itemBo2 = (ItemBo)entry.getKey();
         return this.warehouseHelper.c(itemBo2);
      } else {
         return false;
      }
   }

   private boolean I() {
      return this.t() != this.mc.player.getInventory().getSelectedSlot();
   }

   private void J() {
      this.warehouseHelper.j();
      this.storagePos2 = null;
      this.storagePos = null;
      this.storagePos3 = null;
      this.storagePos4 = null;
      this.itemBo = null;
      this.items = null;
   }

   @Override
   public void onDeactivate() {
      super.onDeactivate();
      this.storagePos4 = null;
      this.H = 0;
      HeInvUtils.a();
   }

   public Map<Item, ClearUpMapping> c() {
      HashMap lookup = new HashMap();

      for (Entry entry : this.clearUpMappingByItem.entrySet()) {
         if (((ClearUpMapping)entry.getValue()).c()) {
            lookup.put((Item)entry.getKey(), (ClearUpMapping)entry.getValue());
         }
      }

      return lookup;
   }

   // $VF: synthetic method
   public Object a(NbtCompound nbtCompound) {
      return this.fromTag(nbtCompound);
   }
}

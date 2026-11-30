package com.xiaohe66.mc.meteor.lotus;

import com.google.common.collect.UnmodifiableIterator;
import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.materials.MaterialListEntry;
import fi.dy.masa.litematica.materials.MaterialListUtils;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.litematica.schematic.placement.SubRegionPlacement.RequiredEnabled;
import fi.dy.masa.litematica.selection.Box;
import fi.dy.masa.litematica.world.SchematicWorldHandler;
import fi.dy.masa.litematica.world.WorldSchematic;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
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
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.BlockPos.Mutable;

public class AutoStockUp extends WalkModule {
   private final Setting<Integer> scanRange = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("扫描范围")).description("检测展示框和箱子的范围")).defaultValue(50)).min(1).sliderMax(100).build());
   private final Setting<Integer> operationsPerTick = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("操作数")).description("每次操作的物品数量")).min(1).sliderMax(18).defaultValue(9)).build());
   private final Setting<Integer> fullBoxThresholdStacks = this.defaultSettingGroup
      .add(((Builder)((Builder)((Builder)new Builder().name("整盒阈值(组)")).description("当不满一盒部分超过多少组时, 备货直接拿整盒物品")).defaultValue(9)).min(1).sliderMax(27).build());
   private final Setting<Item> emptyBoxMarker = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.ItemSetting.Builder)((meteordevelopment.meteorclient.settings.ItemSetting.Builder)((meteordevelopment.meteorclient.settings.ItemSetting.Builder)new meteordevelopment.meteorclient.settings.ItemSetting.Builder()
                     .name("空盒标识"))
                  .description("空盒箱子展示框上的物品"))
               .defaultValue(Items.SHULKER_BOX))
            .build()
      );
   private final Setting<Item> stockMarker = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.ItemSetting.Builder)((meteordevelopment.meteorclient.settings.ItemSetting.Builder)((meteordevelopment.meteorclient.settings.ItemSetting.Builder)new meteordevelopment.meteorclient.settings.ItemSetting.Builder()
                     .name("备货标识"))
                  .description("备货箱子展示框上的物品, 取出的物品会存放到这里"))
               .defaultValue(Items.GREEN_SHULKER_BOX))
            .build()
      );
   private final Setting<Boolean> initialize = this.defaultSettingGroup
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                        .name("初始化"))
                     .description("使用前需要先初始化，扫描所有箱子位置并统计当前激活投影的材料"))
                  .defaultValue(false))
               .onChanged(this::a))
            .build()
      );
   private final Map<ItemBo, StoragePos> storagePosByItemBo = new HashMap<>();
   private final Map<Item, StoragePos> storagePosByItem = new HashMap<>();
   private StoragePos storagePos;
   private StoragePos storagePos2;
   private final Map<ItemBo, Integer> numberByItemBo = new LinkedHashMap<>();
   private final Map<ItemBo, Integer> numberByItemBo2 = new HashMap<>();
   private final Set<ItemBo> itemBoSet = new HashSet<>();
   private ItemBo itemBo;
   private StoragePos storagePos3;
   private StoragePos storagePos4;
   private int operationCount;
   private int F;
   private int G;

   public AutoStockUp() {
      super("S自动备货", "根据当前激活的投影取出所有需要的材料, 需要在<简易仓库>中使用。缺少的物品会跳过, 从需求量最少的物品开始备货。");
      this.a(Steps.NEXT, this::x);
      this.a(Steps.CHECK, this::w);
      this.a(Steps.PUT_ITEM, this::C);
      this.a(Steps.PUT_KIT, this::D);
      this.a(Steps.TAKE_ITEM, this::G);
      this.a(Steps.TAKE_KIT, this::E);
      this.a(Steps.PLACE_KIT, this::F);
      this.a(Steps.BREAK_KIT, this::L);
      this.a(Steps.PLACE_EMPTY_KIT2, this::K);
      this.a(Steps.TAKE_EMPTY_KIT, this::J);
   }

   @Override
   protected boolean a() {
      return true;
   }

   @Override
   protected boolean b() {
      return this.currentStep != Steps.WALKING;
   }

   private void a(Boolean condition) {
      if (Boolean.TRUE.equals(condition)) {
         this.initialize.set(false);
         if (this.mc.player != null && this.mc.world != null) {
            this.P();
            this.F = 0;
            Map<ItemBo, StoragePos> storagePosByItemBo2 = HePosUtils.a((Integer)this.scanRange.get(), 4);
            this.storagePosByItem.clear();
            AutoClearUp autoClearUp = (AutoClearUp)Modules.get().get(AutoClearUp.class);
            Map<Item, ClearUpMapping> clearUpMappingByItem = autoClearUp.c();

            for (Entry entry : clearUpMappingByItem.entrySet()) {
               ClearUpMapping clearUpMapping = (ClearUpMapping)entry.getValue();
               StoragePos storagePos5 = (StoragePos)storagePosByItemBo2.get(ItemBo.a(clearUpMapping.a()));
               if (storagePos5 != null) {
                  for (Item item : clearUpMapping.b()) {
                     this.storagePosByItem.put(item, storagePos5);
                  }
               }
            }

            this.storagePos = (StoragePos)storagePosByItemBo2.remove(ItemBo.a((Item)this.emptyBoxMarker.get()));
            this.storagePos2 = (StoragePos)storagePosByItemBo2.remove(ItemBo.a((Item)this.stockMarker.get()));
            if (this.storagePos == null) {
               this.warning("未检测到<空盒>位置, 请在任意展示框放置" + ((Item)this.stockMarker.get()).getName().getString(), new Object[0]);
            } else if (this.storagePos2 == null) {
               this.warning("未检测到<备货>位置, 请在任意展示框放置" + ((Item)this.stockMarker.get()).getName().getString(), new Object[0]);
            } else {
               this.storagePosByItemBo.clear();

               for (Entry entry2 : storagePosByItemBo2.entrySet()) {
                  ItemBo itemBo2 = (ItemBo)entry2.getKey();
                  if (!clearUpMappingByItem.containsKey(itemBo2.a())) {
                     this.storagePosByItemBo.put(itemBo2, (StoragePos)entry2.getValue());
                  }
               }

               if (this.storagePosByItemBo.isEmpty()) {
                  this.warning("未检测到<物品>位置", new Object[0]);
               } else {
                  SchematicPlacement schematicPlacement = DataManager.getSchematicPlacementManager().getSelectedSchematicPlacement();
                  if (schematicPlacement != null && schematicPlacement.isEnabled()) {
                     List<MaterialListEntry> materialListEntryList = this.a(schematicPlacement);
                     if (materialListEntryList == null) {
                        this.warning("投影世界未加载", new Object[0]);
                     } else {
                        HashMap<ItemBo, Integer> numberByItemBo3 = new HashMap<>();

                        for (MaterialListEntry materialListEntry : materialListEntryList) {
                           ItemBo itemBo3 = new ItemBo(materialListEntry.getStack());
                           numberByItemBo3.merge(itemBo3, materialListEntry.getCountTotal(), Integer::sum);
                        }

                        if (numberByItemBo3.isEmpty()) {
                           this.warning("投影<" + schematicPlacement.getName() + ">没有需要的材料", new Object[0]);
                        } else {
                           this.numberByItemBo.clear();
                           numberByItemBo3.entrySet()
                              .stream()
                              .sorted(Comparator.comparingInt(Entry::getValue))
                              .forEach(entry3 -> this.numberByItemBo.put((ItemBo)entry3.getKey(), (Integer)entry3.getValue()));
                           String text = this.numberByItemBo
                              .keySet()
                              .stream()
                              .map(itemBo4 -> !this.storagePosByItemBo.containsKey(itemBo4) && !this.storagePosByItem.containsKey(itemBo4.a()) ? itemBo4.e() + "(缺位置)" : itemBo4.e())
                              .collect(Collectors.joining(","));
                           this.info("投影材料: " + text, new Object[0]);
                           this.info("初始化完毕！", new Object[0]);
                        }
                     }
                  } else {
                     this.warning("没有激活的投影, 请先在投影中选中一个投影放置", new Object[0]);
                  }
               }
            }
         } else {
            this.warning("玩家或世界未加载", new Object[0]);
         }
      }
   }

   private List<MaterialListEntry> a(SchematicPlacement schematicPlacement) {
      WorldSchematic schematicWorld = SchematicWorldHandler.getSchematicWorld();
      if (schematicWorld == null) {
         return null;
      } else {
         Object2IntOpenHashMap object2IntOpenHashMap = new Object2IntOpenHashMap();
         Mutable mutablePos = new Mutable();
         UnmodifiableIterator unmodifiableIterator = schematicPlacement.getSubRegionBoxes(RequiredEnabled.PLACEMENT_ENABLED).values().iterator();

         while (unmodifiableIterator.hasNext()) {
            Box bounds = (Box)unmodifiableIterator.next();
            BlockPos blockPos = bounds.getPos1();
            BlockPos blockPos2 = bounds.getPos2();
            int number = Math.min(blockPos.getX(), blockPos2.getX());
            int number2 = Math.min(blockPos.getY(), blockPos2.getY());
            int number3 = Math.min(blockPos.getZ(), blockPos2.getZ());
            int number4 = Math.max(blockPos.getX(), blockPos2.getX());
            int number5 = Math.max(blockPos.getY(), blockPos2.getY());
            int number6 = Math.max(blockPos.getZ(), blockPos2.getZ());

            for (int index = number2; index <= number5; index++) {
               for (int index2 = number3; index2 <= number6; index2++) {
                  for (int index3 = number; index3 <= number4; index3++) {
                     mutablePos.set(index3, index, index2);
                     BlockState blockState = schematicWorld.getBlockState(mutablePos);
                     if (!blockState.isAir()) {
                        object2IntOpenHashMap.addTo(blockState, 1);
                     }
                  }
               }
            }
         }

         return MaterialListUtils.getMaterialList(object2IntOpenHashMap, object2IntOpenHashMap.clone(), new Object2IntOpenHashMap(), this.mc.player);
      }
   }

   @Override
   public void onActivate() {
      super.onActivate();
      if (this.storagePos2 == null || this.numberByItemBo.isEmpty()) {
         this.warning("启动前没有初始化, 自动初始化", new Object[0]);
         this.a(true);
         if (this.storagePos2 == null || this.numberByItemBo.isEmpty()) {
            this.warning("自动初始化失败", new Object[0]);
            this.toggle();
            return;
         }
      }

      this.itemBo = null;
      this.storagePos3 = null;
      this.storagePos4 = null;
      this.operationCount = 0;
      this.G = 0;
      if (this.F >= 2) {
         this.x();
      } else {
         this.numberByItemBo2.clear();
         this.a(this.storagePos2.f(), 0, Steps.CHECK, "检查已备好的物品");
      }
   }

   private void w() {
      if (this.F >= 2) {
         this.a(Steps.NEXT);
      } else if (this.a(this.storagePos2)) {
         this.a(this.storagePos2, "<检查备货>距离不够, 尝试移动", Steps.CHECK);
      } else {
         BlockPos blockPos;
         if (this.F == 0) {
            blockPos = this.storagePos2.d();
         } else {
            blockPos = this.storagePos2.e();
            BlockState blockState = this.mc.world.getBlockState(blockPos);
            if (!HeItemUtils.a(blockState.getBlock().asItem())) {
               this.a(Steps.NEXT);
               return;
            }
         }

         this.a(blockPos, value -> {
            HashMap<ItemBo, Integer> numberByItemBo3 = new HashMap<>();
            int slotIndex = 0;

            for (int index = this.o(); slotIndex < index; slotIndex++) {
               ItemStack stack = value.getSlot(slotIndex).getStack();
               if (!stack.isEmpty()) {
                  if (HeItemUtils.a(stack.getItem())) {
                     ShulkerBoxReader shulkerBoxReader = new ShulkerBoxReader(stack);

                     for (Entry entry : shulkerBoxReader.i().entrySet()) {
                        numberByItemBo3.merge((ItemBo)entry.getKey(), (Integer)entry.getValue(), Integer::sum);
                     }
                  } else {
                     numberByItemBo3.merge(new ItemBo(stack), stack.getCount(), Integer::sum);
                  }
               }
            }

            if (!numberByItemBo3.isEmpty()) {
               this.numberByItemBo.entrySet().removeIf(entry2 -> {
                  Integer number = (Integer)numberByItemBo3.get(entry2.getKey());
                  if (number == null) {
                     return false;
                  } else {
                     int number2 = entry2.getValue() - number;
                     if (number2 <= 0) {
                        this.info("已备好: " + entry2.getKey().e(), new Object[0]);
                        return true;
                     } else {
                        entry2.setValue(number2);
                        this.info("已备好部分: " + entry2.getKey().e() + ", 还差 x" + number2, new Object[0]);
                        return false;
                     }
                  }
               });
            }

            this.F++;
            this.b(Steps.CHECK);
         });
      }
   }

   private void x() {
      List items = this.mc
         .world
         .getEntitiesByClass(ItemEntity.class, this.mc.player.getBoundingBox().expand(5.0), value -> HeItemUtils.a(value.getStack().getItem()));
      if (!items.isEmpty()) {
         BlockPos blockPos = ((ItemEntity)items.getFirst()).getBlockPos();
         if (blockPos.getY() != this.mc.player.getBlockY()) {
            BlockPos z2 = new BlockPos(blockPos.getX(), this.mc.player.getBlockY(), blockPos.getZ());
            BlockPos blockPos2 = HeBlockUtils.a(z2, 1);
            if (blockPos2 != null) {
               blockPos = blockPos2;
            }
         }

         this.y();
         this.a(blockPos, 0, Steps.PUT_KIT, "捡kit");
      } else {
         if (this.operationCount >= (Integer)this.operationsPerTick.get()) {
            this.operationCount = 0;
            ItemStack stack = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value2 -> !HeItemUtils.a(value2.getItem()) && this.numberByItemBo.containsKey(new ItemBo(value2)));
            if (!stack.isEmpty()) {
               this.a(Steps.PUT_ITEM);
               return;
            }

            ShulkerBoxReader shulkerBoxReader = this.M();
            if (shulkerBoxReader != null) {
               this.a(Steps.PUT_KIT);
               return;
            }
         }

         if (!this.numberByItemBo.isEmpty() && !this.itemBoSet.containsAll(this.numberByItemBo.keySet())) {
            Iterator iterator = this.numberByItemBo.entrySet().iterator();

            StoragePos storagePos5;
            Entry entry;
            while (true) {
               if (!iterator.hasNext()) {
                  return;
               }

               entry = (Entry)iterator.next();
               this.itemBo = (ItemBo)entry.getKey();
               if (!this.itemBoSet.contains(this.itemBo)) {
                  int number = this.N();
                  if (number > 0) {
                     storagePos5 = this.storagePosByItemBo.get(this.itemBo);
                     if (storagePos5 != null) {
                        break;
                     }

                     storagePos5 = this.storagePosByItem.get(this.itemBo.a());
                     if (storagePos5 != null) {
                        break;
                     }

                     this.warning("未找到<" + this.itemBo.e() + ">的存储位置, 跳过", new Object[0]);
                     this.itemBoSet.add(this.itemBo);
                  } else {
                     this.itemBoSet.add(this.itemBo);
                  }
               }
            }

            this.G = 0;
            if (storagePos5 == this.storagePos3) {
               this.currentStep = Steps.TAKE_ITEM;
            } else {
               this.storagePos3 = storagePos5;
               this.y();
               this.a(storagePos5.f(), 0, Steps.TAKE_ITEM, "取货: " + this.itemBo.e() + " x" + entry.getValue());
            }
         } else if (this.operationCount > 0) {
            this.operationCount = (Integer)this.operationsPerTick.get();
         } else {
            this.warning("备货完毕", new Object[0]);
            this.toggle();
         }
      }
   }

   private void C() {
      BlockState blockState = this.mc.world.getBlockState(this.storagePos2.e());
      if (blockState.isAir()) {
         this.a(Steps.PLACE_EMPTY_KIT2);
      } else if (!(blockState.getBlock() instanceof ShulkerBoxBlock)) {
         this.y();
         this.a("<成品位置>被占用");
      } else if (this.a(this.storagePos2)) {
         this.a(this.storagePos2, "<存放备货物品>距离不够, 尝试移动", Steps.PUT_ITEM);
      } else {
         ItemStack stack = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value -> !HeItemUtils.a(value.getItem()) && this.numberByItemBo.containsKey(new ItemBo(value)));
         if (!stack.isEmpty()) {
            this.a(this.storagePos2.e(), value2 -> {
               if (this.q()) {
                  this.storagePos4 = this.storagePos2;
                  this.b(Steps.BREAK_KIT);
               } else {
                  InvUtils.shiftClick().slot(this.t());
                  this.l();
               }
            });
         } else {
            this.a(Steps.PUT_KIT);
         }
      }
   }

   private void D() {
      ShulkerBoxReader shulkerBoxReader = this.c(shulkerBoxReader2 -> {
         if (shulkerBoxReader2.a()) {
            return false;
         } else {
            Map<ItemBo, Integer> numberByItemBo3 = shulkerBoxReader2.i();

            for (ItemBo itemBo2 : numberByItemBo3.keySet()) {
               if (this.numberByItemBo.containsKey(itemBo2)) {
                  return true;
               }
            }

            return false;
         }
      });
      if (shulkerBoxReader != null) {
         if (this.a(this.storagePos2)) {
            this.y();
            this.a(this.storagePos2, "<存放备货>距离不够, 尝试移动", Steps.PUT_KIT);
         } else {
            this.a(this.storagePos2.c(), value -> {
               InvUtils.shiftClick().slot(this.t());

               for (Entry entry : shulkerBoxReader.i().entrySet()) {
                  this.a((ItemBo)entry.getKey(), (Integer)entry.getValue());
               }

               this.l();
            });
         }
      } else {
         ShulkerBoxReader shulkerBoxReader3 = this.c(ShulkerBoxReader::a);
         if (shulkerBoxReader3 == null) {
            this.a(Steps.NEXT);
         } else if (this.a(this.storagePos)) {
            this.a(this.storagePos, "<存放空盒>距离不够, 尝试移动", Steps.PUT_KIT);
         } else {
            this.a(this.storagePos.c(), value2 -> {
               InvUtils.shiftClick().slot(this.t());
               this.l();
            });
         }
      }
   }

   private void E() {
      int number = this.N();
      if (number <= 0) {
         this.a(Steps.NEXT);
      } else if (this.operationCount >= (Integer)this.operationsPerTick.get()) {
         this.a(Steps.PUT_ITEM);
      } else {
         if (number < (Integer)this.fullBoxThresholdStacks.get()) {
            BlockState blockState = this.mc.world.getBlockState(this.storagePos3.e());
            if (!blockState.isAir()) {
               this.a(Steps.TAKE_ITEM);
               return;
            }

            if (this.G >= 2) {
               this.a(Steps.PLACE_KIT);
               return;
            }

            if (this.G == 0) {
               this.G = 1;
            }
         }

         if (this.a(this.storagePos3)) {
            this.a(this.storagePos3, "<取货>距离不够, 尝试移动", Steps.TAKE_KIT);
         } else {
            this.a(this.storagePos3.d(), value -> {
               ShulkerBoxReader shulkerBoxReader = this.e(shulkerBoxReader2 -> this.itemBo.equals(shulkerBoxReader2.b()));
               if (shulkerBoxReader == null) {
                  this.warning("缺少: %s", new Object[]{this.itemBo.e()});
                  this.itemBoSet.add(this.itemBo);
                  this.b(Steps.NEXT);
               } else {
                  InvUtils.shiftClick().slotId(this.v());
                  Entry entry = shulkerBoxReader.i().entrySet().iterator().next();
                  if (this.G == 0) {
                     this.numberByItemBo2.merge(this.itemBo, (Integer)entry.getValue(), Integer::sum);
                     this.operationCount++;
                  } else if (this.G == 1) {
                     this.G = 2;
                  }

                  this.l();
               }
            });
         }
      }
   }

   private void F() {
      BlockState blockState = this.mc.world.getBlockState(this.storagePos3.e());
      if (!blockState.isAir()) {
         if (blockState.getBlock() instanceof ShulkerBoxBlock) {
            this.currentStep = Steps.TAKE_ITEM;
         } else {
            this.a("<取货位置>被占用");
         }
      } else {
         ShulkerBoxReader shulkerBoxReader = this.c(shulkerBoxReader2 -> {
            for (Entry entry : shulkerBoxReader2.i().entrySet()) {
               if (this.itemBo.equals(entry.getKey())) {
                  return true;
               }
            }

            return false;
         });
         if (shulkerBoxReader == null) {
            this.currentStep = Steps.TAKE_KIT;
         } else if (this.a(this.storagePos3)) {
            this.a(this.storagePos3, "<放置盒子>距离不够, 尝试移动", Steps.PLACE_KIT);
         } else {
            this.info("放置盒子: " + this.itemBo.e(), new Object[0]);
            HeInvUtils.a(this.t(), () -> HeBlockUtils.d(this.storagePos3.e()));
            this.c(Steps.TAKE_ITEM);
         }
      }
   }

   private void G() {
      int number = this.N();
      if (number <= 0) {
         this.x();
      } else if (this.operationCount >= (Integer)this.operationsPerTick.get()) {
         this.a(Steps.PUT_ITEM);
      } else {
         if (this.storagePosByItemBo.containsKey(this.itemBo)) {
            if (number >= (Integer)this.fullBoxThresholdStacks.get()) {
               this.a(Steps.TAKE_KIT);
               return;
            }

            this.I();
         } else {
            this.H();
         }
      }
   }

   private void H() {
      if (this.a(this.storagePos3)) {
         this.a(this.storagePos3, "<取物品>距离不够, 尝试移动", Steps.TAKE_ITEM);
      } else {
         this.a(this.storagePos3.d(), value -> {
            ItemStack stack = this.d(this.itemBo::b);
            if (stack.isEmpty()) {
               this.warning("缺少: %s", new Object[]{this.itemBo.e()});
               this.itemBoSet.add(this.itemBo);
               this.x();
            } else {
               InvUtils.shiftClick().slotId(this.v());
               this.numberByItemBo2.merge(this.itemBo, stack.getCount(), Integer::sum);
               this.operationCount++;
               this.l();
            }
         });
      }
   }

   private void I() {
      BlockState blockState = this.mc.world.getBlockState(this.storagePos3.e());
      if (!(blockState.getBlock() instanceof ShulkerBoxBlock)) {
         this.a(Steps.PLACE_KIT);
      } else if (this.a(this.storagePos3)) {
         this.a(this.storagePos3, "<取物品>距离不够, 尝试移动", Steps.TAKE_ITEM);
      } else {
         this.a(this.storagePos3.e(), value -> {
            ItemStack stack = this.d(this.itemBo::b);
            if (stack.isEmpty()) {
               this.info("盒子已空", new Object[0]);
               this.storagePos4 = this.storagePos3;
               this.b(Steps.BREAK_KIT);
            } else {
               InvUtils.shiftClick().slotId(this.v());
               this.numberByItemBo2.merge(this.itemBo, stack.getCount(), Integer::sum);
               this.operationCount++;
               this.l();
            }
         });
      }
   }

   private void J() {
      if (this.a(this.storagePos)) {
         this.a(this.storagePos, "<拿空盒>距离不够, 尝试移动", Steps.TAKE_EMPTY_KIT);
      } else {
         this.a(this.storagePos.d(), value -> {
            ItemStack stack = this.d(value2 -> {
               if (HeItemUtils.a(value2.getItem())) {
                  ShulkerBoxReader shulkerBoxReader = new ShulkerBoxReader(value2);
                  return shulkerBoxReader.a();
               } else {
                  return false;
               }
            });
            if (!stack.isEmpty()) {
               InvUtils.shiftClick().slotId(this.v());
               this.b(Steps.PLACE_EMPTY_KIT2);
            } else {
               this.a("<空盒箱>缺少盒子");
            }
         });
      }
   }

   private void K() {
      BlockState blockState = this.mc.world.getBlockState(this.storagePos2.e());
      if (blockState.getBlock() instanceof ShulkerBoxBlock) {
         this.currentStep = Steps.PUT_ITEM;
      } else if (!blockState.isAir()) {
         this.a("<位置>被占用: " + Names.get(this.storagePos2.a().a()));
      } else {
         ItemStack stack = this.a((java.util.function.Predicate<net.minecraft.item.ItemStack>) value -> {
            if (HeItemUtils.a(value.getItem())) {
               ShulkerBoxReader shulkerBoxReader = new ShulkerBoxReader(value);
               return shulkerBoxReader.a();
            } else {
               return false;
            }
         });
         if (stack.isEmpty()) {
            this.currentStep = Steps.TAKE_EMPTY_KIT;
         } else if (this.a(this.storagePos2)) {
            this.a(this.storagePos2.f(), 0, Steps.PLACE_EMPTY_KIT2);
         } else {
            this.info("放置空盒", new Object[0]);
            HeInvUtils.a(this.t(), () -> HeBlockUtils.d(this.storagePos2.e()));
            this.c(Steps.PUT_ITEM);
         }
      }
   }

   private void L() {
      if (this.a(this.storagePos4)) {
         this.a(this.storagePos4, "<挖盒子>距离不够, 尝试移动", Steps.BREAK_KIT);
      } else {
         Vec3d position = Vec3d.ofCenter(this.storagePos4.f()).add(0.0, -0.5, 0.0);
         BlockHitResult blockHitResult = new BlockHitResult(position, Direction.UP, this.storagePos4.f(), false);
         PlayerInteractBlockC2SPacket playerInteractBlockC2SPacket = new PlayerInteractBlockC2SPacket(Hand.MAIN_HAND, blockHitResult, 0);
         this.mc.getNetworkHandler().sendPacket(playerInteractBlockC2SPacket);
         this.currentStep = Steps.NEXT;
         this.c(40);
      }
   }

   private ShulkerBoxReader M() {
      return this.c(shulkerBoxReader -> {
         for (Entry entry : shulkerBoxReader.i().entrySet()) {
            if (this.numberByItemBo.containsKey(entry.getKey())) {
               return true;
            }
         }

         return false;
      });
   }

   private int N() {
      int number = this.O();
      return number <= 0 ? 0 : (number - 1) / this.itemBo.a().getMaxCount() + 1;
   }

   private int O() {
      int number = this.numberByItemBo.get(this.itemBo);
      int number2 = this.numberByItemBo2.getOrDefault(this.itemBo, 0);
      return number - number2;
   }

   private void a(ItemBo itemBo2, int number) {
      Integer number2 = this.numberByItemBo.get(itemBo2);
      if (number2 != null) {
         if (number2 <= number) {
            this.numberByItemBo.remove(itemBo2);
         } else {
            this.numberByItemBo.put(itemBo2, number2 - number);
         }
      }
   }

   private void P() {
      this.storagePosByItemBo.clear();
      this.numberByItemBo.clear();
      this.numberByItemBo2.clear();
      this.itemBoSet.clear();
      this.storagePos2 = null;
      this.itemBo = null;
      this.storagePos3 = null;
   }

   @Override
   public void onDeactivate() {
      super.onDeactivate();
      this.itemBo = null;
      this.storagePos3 = null;
      HeInvUtils.a();
   }
}

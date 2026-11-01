package com.xiaohe66.mc.meteor.lotus.modules;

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
import com.google.common.collect.UnmodifiableIterator;
import com.xiaohe66.mc.meteor.lotus.bo.ItemBo;
import com.xiaohe66.mc.meteor.lotus.bo.StoragePos;
import com.xiaohe66.mc.meteor.lotus.modules.clearup.ClearUpMapping;
import com.xiaohe66.mc.meteor.lotus.modules.step.Steps;
import com.xiaohe66.mc.meteor.lotus.util.HeBlockUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeItemUtils;
import com.xiaohe66.mc.meteor.lotus.util.HePosUtils;
import com.xiaohe66.mc.meteor.lotus.util.ShulkerBoxReader;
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

public class AutoStockUp extends WalkModule {
   private final Setting<Integer> scanRange = this.sgGeneral
      .add(new Builder().name("扫描范围").description("检测展示框和箱子的范围").defaultValue(50).min(1).sliderMax(100).build());
   private final Setting<Integer> operationCount = this.sgGeneral
      .add(new Builder().name("操作数").description("每次操作的物品数量").min(1).sliderMax(18).defaultValue(9).build());
   private final Setting<Integer> wholeBoxThreshold = this.sgGeneral
      .add(new Builder().name("整盒阈值(组)").description("当不满一盒部分超过多少组时, 备货直接拿整盒物品").defaultValue(9).min(1).sliderMax(27).build());
   private final Setting<Item> emptyBoxMarker = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.ItemSetting.Builder().name("空盒标识").description("空盒箱子展示框上的物品").defaultValue(Items.SHULKER_BOX).build()
      );
   private final Setting<Item> stockBoxMarker = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.ItemSetting.Builder()
            .name("备货标识")
            .description("备货箱子展示框上的物品, 取出的物品会存放到这里")
            .defaultValue(Items.GREEN_SHULKER_BOX)
            .build()
      );
   private final Setting<Boolean> initSetting = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
            .name("初始化")
            .description("使用前需要先初始化，扫描所有箱子位置并统计当前激活投影的材料")
            .defaultValue(false)
            .onChanged(this::doInit)
            .build()
      );
   private final Map<ItemBo, StoragePos> itemPositions = new HashMap<>();
   private final Map<Item, StoragePos> mappedItemPositions = new HashMap<>();
   private StoragePos emptyPos;
   private StoragePos stockPos;
   private final Map<ItemBo, Integer> needed = new LinkedHashMap<>();
   private final Map<ItemBo, Integer> taken = new HashMap<>();
   private final Set<ItemBo> skipped = new HashSet<>();
   private ItemBo currentItem;
   private StoragePos currentPos;
   private StoragePos breakPos;
   private int operationCounter;
   private int checkCounter;
   private int phaseCounter;

   public AutoStockUp() {
      super("S自动备货", "根据当前激活的投影取出所有需要的材料, 需要在<简易仓库>中使用。缺少的物品会跳过, 从需求量最少的物品开始备货。");
      this.addStep(Steps.NEXT, this::dispatch);
      this.addStep(Steps.CHECK, this::checkPrepared);
      this.addStep(Steps.PUT_ITEM, this::putItem);
      this.addStep(Steps.PUT_KIT, this::putKit);
      this.addStep(Steps.TAKE_ITEM, this::takeItem);
      this.addStep(Steps.TAKE_KIT, this::takeKit);
      this.addStep(Steps.PLACE_KIT, this::placeKit);
      this.addStep(Steps.BREAK_KIT, this::breakKit);
      this.addStep(Steps.PLACE_EMPTY_KIT2, this::placeEmptyKit);
      this.addStep(Steps.TAKE_EMPTY_KIT, this::takeEmptyKit);
   }

   @Override
   protected boolean useQuickStopKeybind() {
      return true;
   }

   @Override
   protected boolean allowQuickStop() {
      return this.step != Steps.WALKING;
   }

   private void doInit(Boolean enabled) {
      if (Boolean.TRUE.equals(enabled)) {
         this.initSetting.set(false);
         if (this.mc.player != null && this.mc.world != null) {
            this.clear();
            this.checkCounter = 0;
            Map<ItemBo, StoragePos> var2 = HePosUtils.scanFramesPiston(this.scanRange.get(), 4);
            this.mappedItemPositions.clear();
            AutoClearUp var3 = Modules.get().get(AutoClearUp.class);
            Map<Item, ClearUpMapping> var4 = var3.getEnabledMappings();

            for (Entry var6 : var4.entrySet()) {
               ClearUpMapping var7 = (ClearUpMapping)var6.getValue();
               StoragePos var8 = (StoragePos)var2.get(ItemBo.of(var7.getTargetItem()));
               if (var8 != null) {
                  for (Item var10 : var7.getRelatedItems()) {
                     this.mappedItemPositions.put(var10, var8);
                  }
               }
            }

            this.emptyPos = (StoragePos)var2.remove(ItemBo.of(this.emptyBoxMarker.get()));
            this.stockPos = (StoragePos)var2.remove(ItemBo.of(this.stockBoxMarker.get()));
            if (this.emptyPos == null) {
               this.warning("未检测到<空盒>位置, 请在任意展示框放置" + this.stockBoxMarker.get().getName().getString());
            } else if (this.stockPos == null) {
               this.warning("未检测到<备货>位置, 请在任意展示框放置" + this.stockBoxMarker.get().getName().getString());
            } else {
               this.itemPositions.clear();

               for (Entry var13 : var2.entrySet()) {
                  ItemBo var15 = (ItemBo)var13.getKey();
                  if (!var4.containsKey(var15.getItem())) {
                     this.itemPositions.put(var15, (StoragePos)var13.getValue());
                  }
               }

               if (this.itemPositions.isEmpty()) {
                  this.warning("未检测到<物品>位置");
               } else {
                  SchematicPlacement var12 = DataManager.getSchematicPlacementManager().getSelectedSchematicPlacement();
                  if (var12 != null && var12.isEnabled()) {
                     List<MaterialListEntry> var14 = this.getMaterialList(var12);
                     if (var14 == null) {
                        this.warning("投影世界未加载");
                     } else {
                        Map<ItemBo, Integer> var16 = new HashMap<>();

                        for (MaterialListEntry var19 : var14) {
                           ItemBo var20 = new ItemBo(var19.getStack());
                           var16.merge(var20, var19.getCountTotal(), Integer::sum);
                        }

                        if (var16.isEmpty()) {
                           this.warning("投影<" + var12.getName() + ">没有需要的材料");
                        } else {
                           this.needed.clear();
                           var16.entrySet()
                              .stream()
                              .sorted(Comparator.comparingInt(Entry<ItemBo, Integer>::getValue))
                              .forEach(var1 -> this.needed.put((ItemBo)var1.getKey(), (Integer)var1.getValue()));
                           String var18 = this.needed
                              .keySet()
                              .stream()
                              .map(
                                 var1 -> !this.itemPositions.containsKey(var1) && !this.mappedItemPositions.containsKey(var1.getItem())
                                    ? var1.getName() + "(缺位置)"
                                    : var1.getName()
                              )
                              .collect(Collectors.joining(","));
                           this.info("投影材料: " + var18);
                           this.info("初始化完毕！");
                        }
                     }
                  } else {
                     this.warning("没有激活的投影, 请先在投影中选中一个投影放置");
                  }
               }
            }
         } else {
            this.warning("玩家或世界未加载");
         }
      }
   }

   private List<MaterialListEntry> getMaterialList(SchematicPlacement placement) {
      WorldSchematic var2 = SchematicWorldHandler.getSchematicWorld();
      if (var2 == null) {
         return null;
      }

      Object2IntOpenHashMap var3 = new Object2IntOpenHashMap();
      BlockPos.Mutable var4 = new BlockPos.Mutable();
      Iterator var5 = placement.getSubRegionBoxes(RequiredEnabled.PLACEMENT_ENABLED).values().iterator();

      while (var5.hasNext()) {
         Box var6 = (Box)var5.next();
         BlockPos var7 = var6.getPos1();
         BlockPos var8 = var6.getPos2();
         int var9 = Math.min(var7.getX(), var8.getX());
         int var10 = Math.min(var7.getY(), var8.getY());
         int var11 = Math.min(var7.getZ(), var8.getZ());
         int var12 = Math.max(var7.getX(), var8.getX());
         int var13 = Math.max(var7.getY(), var8.getY());
         int var14 = Math.max(var7.getZ(), var8.getZ());

         for (int var15 = var10; var15 <= var13; var15++) {
            for (int var16 = var11; var16 <= var14; var16++) {
               for (int var17 = var9; var17 <= var12; var17++) {
                  var4.set(var17, var15, var16);
                  BlockState var18 = var2.getBlockState(var4);
                  if (!var18.isAir()) {
                     var3.addTo(var18, 1);
                  }
               }
            }
         }
      }

      return MaterialListUtils.getMaterialList(var3, var3.clone(), new Object2IntOpenHashMap<>(), this.mc.player);
   }

   @Override
   public void onActivate() {
      super.onActivate();
      if (this.stockPos == null || this.needed.isEmpty()) {
         this.warning("启动前没有初始化, 自动初始化");
         this.doInit(true);
         if (this.stockPos == null || this.needed.isEmpty()) {
            this.warning("自动初始化失败");
            this.toggle();
            return;
         }
      }

      this.currentItem = null;
      this.currentPos = null;
      this.breakPos = null;
      this.operationCounter = 0;
      this.phaseCounter = 0;
      if (this.checkCounter >= 2) {
         this.dispatch();
      } else {
         this.taken.clear();
         this.gotoTargetIfNeed(this.stockPos.getBtnPos(), 0, Steps.CHECK, "检查已备好的物品");
      }
   }

   private void checkPrepared() {
      if (this.checkCounter >= 2) {
         this.closeNext(Steps.NEXT);
      } else if (this.notInOperationRange(this.stockPos)) {
         this.gotoBtnPos(this.stockPos, "<检查备货>距离不够, 尝试移动", Steps.CHECK);
      } else {
         BlockPos var1;
         if (this.checkCounter == 0) {
            var1 = this.stockPos.getTakePos();
         } else {
            var1 = this.stockPos.getKitPos();
            BlockState var2 = this.mc.world.getBlockState(var1);
            if (!HeItemUtils.isShulkerBox(var2.getBlock().asItem())) {
               this.closeNext(Steps.NEXT);
               return;
            }
         }

         this.openChest(var1, var1x -> {
            Map<ItemBo, Integer> var2x = new HashMap<>();
            int var3 = 0;

            for (int var4 = this.getScreenMainSize(); var3 < var4; var3++) {
               ItemStack var5 = var1x.getSlot(var3).getStack();
               if (!var5.isEmpty()) {
                  if (HeItemUtils.isShulkerBox(var5.getItem())) {
                     ShulkerBoxReader var6 = new ShulkerBoxReader(var5);

                     for (Entry var8 : var6.readItemQtyMap().entrySet()) {
                        var2x.merge((ItemBo)var8.getKey(), (Integer)var8.getValue(), Integer::sum);
                     }
                  } else {
                     var2x.merge(new ItemBo(var5), var5.getCount(), Integer::sum);
                  }
               }
            }

            if (!var2x.isEmpty()) {
               this.needed.entrySet().removeIf(var2xx -> {
                  Integer var3x = (Integer)var2x.get(var2xx.getKey());
                  if (var3x == null) {
                     return false;
                  } else {
                     int var4x = var2xx.getValue() - var3x;
                     if (var4x <= 0) {
                        this.info("已备好: " + var2xx.getKey().getName());
                        return true;
                     } else {
                        var2xx.setValue(var4x);
                        this.info("已备好部分: " + var2xx.getKey().getName() + ", 还差 x" + var4x);
                        return false;
                     }
                  }
               });
            }

            this.checkCounter++;
            this.delayCloseNext(Steps.CHECK);
         });
      }
   }

   private void dispatch() {
      List var1 = this.mc
         .world
         .getEntitiesByClass(ItemEntity.class, this.mc.player.getBoundingBox().expand(5.0), var0 -> HeItemUtils.isShulkerBox(var0.getStack().getItem()));
      if (!var1.isEmpty()) {
         BlockPos var7 = ((ItemEntity)var1.getFirst()).getBlockPos();
         if (var7.getY() != this.mc.player.getBlockY()) {
            BlockPos var9 = new BlockPos(var7.getX(), this.mc.player.getBlockY(), var7.getZ());
            BlockPos var10 = HeBlockUtils.getCanStandPos(var9, 1);
            if (var10 != null) {
               var7 = var10;
            }
         }

         this.closeScreen();
         this.gotoTargetIfNeed(var7, 0, Steps.PUT_KIT, "捡kit");
      } else {
         if (this.operationCounter >= this.operationCount.get()) {
            this.operationCounter = 0;
            ItemStack var2 = this.findPlayerStack(var1x -> !HeItemUtils.isShulkerBox(var1x.getItem()) && this.needed.containsKey(new ItemBo(var1x)));
            if (!var2.isEmpty()) {
               this.closeNext(Steps.PUT_ITEM);
               return;
            }

            ShulkerBoxReader var3 = this.findNeededKit();
            if (var3 != null) {
               this.closeNext(Steps.PUT_KIT);
               return;
            }
         }

         if (!this.needed.isEmpty() && !this.skipped.containsAll(this.needed.keySet())) {
            Iterator var6 = this.needed.entrySet().iterator();

            StoragePos var5;
            Entry var8;
            while (true) {
               if (!var6.hasNext()) {
                  return;
               }

               var8 = (Entry)var6.next();
               this.currentItem = (ItemBo)var8.getKey();
               if (!this.skipped.contains(this.currentItem)) {
                  int var4 = this.remainingGroups();
                  if (var4 > 0) {
                     var5 = this.itemPositions.get(this.currentItem);
                     if (var5 != null) {
                        break;
                     }

                     var5 = this.mappedItemPositions.get(this.currentItem.getItem());
                     if (var5 != null) {
                        break;
                     }

                     this.warning("未找到<" + this.currentItem.getName() + ">的存储位置, 跳过");
                     this.skipped.add(this.currentItem);
                  } else {
                     this.skipped.add(this.currentItem);
                  }
               }
            }

            this.phaseCounter = 0;
            if (var5 == this.currentPos) {
               this.step = Steps.TAKE_ITEM;
            } else {
               this.currentPos = var5;
               this.closeScreen();
               this.gotoTargetIfNeed(var5.getBtnPos(), 0, Steps.TAKE_ITEM, "取货: " + this.currentItem.getName() + " x" + var8.getValue());
            }
         } else if (this.operationCounter > 0) {
            this.operationCounter = this.operationCount.get();
         } else {
            this.warning("备货完毕");
            this.toggle();
         }
      }
   }

   private void putItem() {
      BlockState var1 = this.mc.world.getBlockState(this.stockPos.getKitPos());
      if (var1.isAir()) {
         this.closeNext(Steps.PLACE_EMPTY_KIT2);
      } else if (!(var1.getBlock() instanceof ShulkerBoxBlock)) {
         this.closeScreen();
         this.breakStep("<成品位置>被占用");
      } else if (this.notInOperationRange(this.stockPos)) {
         this.gotoBtnPos(this.stockPos, "<存放备货物品>距离不够, 尝试移动", Steps.PUT_ITEM);
      } else {
         ItemStack var2 = this.findPlayerStack(var1x -> !HeItemUtils.isShulkerBox(var1x.getItem()) && this.needed.containsKey(new ItemBo(var1x)));
         if (!var2.isEmpty()) {
            this.openChest(this.stockPos.getKitPos(), var1x -> {
               if (this.isContainerFull()) {
                  this.breakPos = this.stockPos;
                  this.delayCloseNext(Steps.BREAK_KIT);
               } else {
                  InvUtils.shiftClick().slot(this.getCurPlayerSlot());
                  this.setDelay();
               }
            });
         } else {
            this.closeNext(Steps.PUT_KIT);
         }
      }
   }

   private void putKit() {
      ShulkerBoxReader var1 = this.findShulkerInPlayer(var1x -> {
         if (var1x.isEmpty()) {
            return false;
         }

         Map<ItemBo, Integer> var2x = var1x.readItemQtyMap();

         for (ItemBo var4 : var2x.keySet()) {
            if (this.needed.containsKey(var4)) {
               return true;
            }
         }

         return false;
      });
      if (var1 != null) {
         if (this.notInOperationRange(this.stockPos)) {
            this.closeScreen();
            this.gotoBtnPos(this.stockPos, "<存放备货>距离不够, 尝试移动", Steps.PUT_KIT);
         } else {
            this.openChest(this.stockPos.getPutPos(), var2x -> {
               InvUtils.shiftClick().slot(this.getCurPlayerSlot());

               for (Entry var4 : var1.readItemQtyMap().entrySet()) {
                  this.subtractNeeded((ItemBo)var4.getKey(), (Integer)var4.getValue());
               }

               this.setDelay();
            });
         }
      } else {
         ShulkerBoxReader var2 = this.findShulkerInPlayer(ShulkerBoxReader::isEmpty);
         if (var2 == null) {
            this.closeNext(Steps.NEXT);
         } else if (this.notInOperationRange(this.emptyPos)) {
            this.gotoBtnPos(this.emptyPos, "<存放空盒>距离不够, 尝试移动", Steps.PUT_KIT);
         } else {
            this.openChest(this.emptyPos.getPutPos(), var1x -> {
               InvUtils.shiftClick().slot(this.getCurPlayerSlot());
               this.setDelay();
            });
         }
      }
   }

   private void takeKit() {
      int var1 = this.remainingGroups();
      if (var1 <= 0) {
         this.closeNext(Steps.NEXT);
      } else if (this.operationCounter >= this.operationCount.get()) {
         this.closeNext(Steps.PUT_ITEM);
      } else {
         if (var1 < this.wholeBoxThreshold.get()) {
            BlockState var2 = this.mc.world.getBlockState(this.currentPos.getKitPos());
            if (!var2.isAir()) {
               this.closeNext(Steps.TAKE_ITEM);
               return;
            }

            if (this.phaseCounter >= 2) {
               this.closeNext(Steps.PLACE_KIT);
               return;
            }

            if (this.phaseCounter == 0) {
               this.phaseCounter = 1;
            }
         }

         if (this.notInOperationRange(this.currentPos)) {
            this.gotoBtnPos(this.currentPos, "<取货>距离不够, 尝试移动", Steps.TAKE_KIT);
         } else {
            this.openChest(this.currentPos.getTakePos(), var1x -> {
               ShulkerBoxReader var2x = this.findShulkerInScreen(var1xx -> this.currentItem.equals(var1xx.getFirstItemBo()));
               if (var2x == null) {
                  this.warning("缺少: %s", this.currentItem.getName());
                  this.skipped.add(this.currentItem);
                  this.delayCloseNext(Steps.NEXT);
               } else {
                  InvUtils.shiftClick().slotId(this.getCurScreenSlot());
                  Entry var3 = var2x.readItemQtyMap().entrySet().iterator().next();
                  if (this.phaseCounter == 0) {
                     this.taken.merge(this.currentItem, (Integer)var3.getValue(), Integer::sum);
                     this.operationCounter++;
                  } else if (this.phaseCounter == 1) {
                     this.phaseCounter = 2;
                  }

                  this.setDelay();
               }
            });
         }
      }
   }

   private void placeKit() {
      BlockState var1 = this.mc.world.getBlockState(this.currentPos.getKitPos());
      if (!var1.isAir()) {
         if (var1.getBlock() instanceof ShulkerBoxBlock) {
            this.step = Steps.TAKE_ITEM;
         } else {
            this.breakStep("<取货位置>被占用");
         }
      } else {
         ShulkerBoxReader var2 = this.findShulkerInPlayer(var1x -> {
            for (Entry var3 : var1x.readItemQtyMap().entrySet()) {
               if (this.currentItem.equals(var3.getKey())) {
                  return true;
               }
            }

            return false;
         });
         if (var2 == null) {
            this.step = Steps.TAKE_KIT;
         } else if (this.notInOperationRange(this.currentPos)) {
            this.gotoBtnPos(this.currentPos, "<放置盒子>距离不够, 尝试移动", Steps.PLACE_KIT);
         } else {
            this.info("放置盒子: " + this.currentItem.getName());
            HeInvUtils.withItemInHand(this.getCurPlayerSlot(), () -> HeBlockUtils.isContainer(this.currentPos.getKitPos()));
            this.delayNext(Steps.TAKE_ITEM);
         }
      }
   }

   private void takeItem() {
      int var1 = this.remainingGroups();
      if (var1 <= 0) {
         this.dispatch();
      } else if (this.operationCounter >= this.operationCount.get()) {
         this.closeNext(Steps.PUT_ITEM);
      } else {
         if (this.itemPositions.containsKey(this.currentItem)) {
            if (var1 >= this.wholeBoxThreshold.get()) {
               this.closeNext(Steps.TAKE_KIT);
               return;
            }

            this.takeFromKit();
         } else {
            this.takeFromChest();
         }
      }
   }

   private void takeFromChest() {
      if (this.notInOperationRange(this.currentPos)) {
         this.gotoBtnPos(this.currentPos, "<取物品>距离不够, 尝试移动", Steps.TAKE_ITEM);
      } else {
         this.openChest(this.currentPos.getTakePos(), var1 -> {
            ItemStack var2 = this.findScreenStack(this.currentItem::isSameItem);
            if (var2.isEmpty()) {
               this.warning("缺少: %s", this.currentItem.getName());
               this.skipped.add(this.currentItem);
               this.dispatch();
            } else {
               InvUtils.shiftClick().slotId(this.getCurScreenSlot());
               this.taken.merge(this.currentItem, var2.getCount(), Integer::sum);
               this.operationCounter++;
               this.setDelay();
            }
         });
      }
   }

   private void takeFromKit() {
      BlockState var1 = this.mc.world.getBlockState(this.currentPos.getKitPos());
      if (!(var1.getBlock() instanceof ShulkerBoxBlock)) {
         this.closeNext(Steps.PLACE_KIT);
      } else if (this.notInOperationRange(this.currentPos)) {
         this.gotoBtnPos(this.currentPos, "<取物品>距离不够, 尝试移动", Steps.TAKE_ITEM);
      } else {
         this.openChest(this.currentPos.getKitPos(), var1x -> {
            ItemStack var2 = this.findScreenStack(this.currentItem::isSameItem);
            if (var2.isEmpty()) {
               this.info("盒子已空");
               this.breakPos = this.currentPos;
               this.delayCloseNext(Steps.BREAK_KIT);
            } else {
               InvUtils.shiftClick().slotId(this.getCurScreenSlot());
               this.taken.merge(this.currentItem, var2.getCount(), Integer::sum);
               this.operationCounter++;
               this.setDelay();
            }
         });
      }
   }

   private void takeEmptyKit() {
      if (this.notInOperationRange(this.emptyPos)) {
         this.gotoBtnPos(this.emptyPos, "<拿空盒>距离不够, 尝试移动", Steps.TAKE_EMPTY_KIT);
      } else {
         this.openChest(this.emptyPos.getTakePos(), var1 -> {
            ItemStack var2 = this.findScreenStack(var0 -> {
               if (HeItemUtils.isShulkerBox(var0.getItem())) {
                  ShulkerBoxReader var1x = new ShulkerBoxReader(var0);
                  return var1x.isEmpty();
               } else {
                  return false;
               }
            });
            if (!var2.isEmpty()) {
               InvUtils.shiftClick().slotId(this.getCurScreenSlot());
               this.delayCloseNext(Steps.PLACE_EMPTY_KIT2);
            } else {
               this.breakStep("<空盒箱>缺少盒子");
            }
         });
      }
   }

   private void placeEmptyKit() {
      BlockState var1 = this.mc.world.getBlockState(this.stockPos.getKitPos());
      if (var1.getBlock() instanceof ShulkerBoxBlock) {
         this.step = Steps.PUT_ITEM;
      } else if (!var1.isAir()) {
         this.breakStep("<位置>被占用: " + Names.get(this.stockPos.getItem().getItem()));
      } else {
         ItemStack var2 = this.findPlayerStack(var0 -> {
            if (HeItemUtils.isShulkerBox(var0.getItem())) {
               ShulkerBoxReader var1x = new ShulkerBoxReader(var0);
               return var1x.isEmpty();
            } else {
               return false;
            }
         });
         if (var2.isEmpty()) {
            this.step = Steps.TAKE_EMPTY_KIT;
         } else if (this.notInOperationRange(this.stockPos)) {
            this.gotoTarget(this.stockPos.getBtnPos(), 0, Steps.PLACE_EMPTY_KIT2);
         } else {
            this.info("放置空盒");
            HeInvUtils.withItemInHand(this.getCurPlayerSlot(), () -> HeBlockUtils.isContainer(this.stockPos.getKitPos()));
            this.delayNext(Steps.PUT_ITEM);
         }
      }
   }

   private void breakKit() {
      if (this.notInOperationRange(this.breakPos)) {
         this.gotoBtnPos(this.breakPos, "<挖盒子>距离不够, 尝试移动", Steps.BREAK_KIT);
      } else {
         Vec3d var1 = Vec3d.ofCenter(this.breakPos.getBtnPos()).add(0.0, -0.5, 0.0);
         BlockHitResult var2 = new BlockHitResult(var1, Direction.UP, this.breakPos.getBtnPos(), false);
         PlayerInteractBlockC2SPacket var3 = new PlayerInteractBlockC2SPacket(Hand.MAIN_HAND, var2, 0);
         this.mc.getNetworkHandler().sendPacket(var3);
         this.step = Steps.NEXT;
         this.setDelay(40);
      }
   }

   private ShulkerBoxReader findNeededKit() {
      return this.findShulkerInPlayer(box -> {
         for (Entry var3 : box.readItemQtyMap().entrySet()) {
            if (this.needed.containsKey(var3.getKey())) {
               return true;
            }
         }

         return false;
      });
   }

   private int remainingGroups() {
      int var1 = this.remainingCount();
      return var1 <= 0 ? 0 : (var1 - 1) / this.currentItem.getItem().getMaxCount() + 1;
   }

   private int remainingCount() {
      int var1 = this.needed.get(this.currentItem);
      int var2 = this.taken.getOrDefault(this.currentItem, 0);
      return var1 - var2;
   }

   private void subtractNeeded(ItemBo itemBo, int count) {
      Integer var3 = this.needed.get(itemBo);
      if (var3 != null) {
         if (var3 <= count) {
            this.needed.remove(itemBo);
         } else {
            this.needed.put(itemBo, var3 - count);
         }
      }
   }

   private void clear() {
      this.itemPositions.clear();
      this.needed.clear();
      this.taken.clear();
      this.skipped.clear();
      this.stockPos = null;
      this.currentItem = null;
      this.currentPos = null;
   }

   @Override
   public void onDeactivate() {
      super.onDeactivate();
      this.currentItem = null;
      this.currentPos = null;
      HeInvUtils.closeCurScreen();
   }
}

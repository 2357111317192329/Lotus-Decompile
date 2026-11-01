package com.xiaohe66.mc.meteor.lotus.modules;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.decoration.ItemFrameEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.SelectMerchantTradeC2SPacket;
import net.minecraft.registry.RegistryKey;
import net.minecraft.screen.MerchantScreenHandler;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;
import net.minecraft.world.GameMode;
import baritone.api.event.listener.AbstractGameEventListener;
import com.xiaohe66.mc.meteor.lotus.bo.ItemBo;
import com.xiaohe66.mc.meteor.lotus.modules.step.Steps;
import com.xiaohe66.mc.meteor.lotus.modules.villager.VillagerEntityWarp;
import com.xiaohe66.mc.meteor.lotus.modules.villager.VillagerSettingWarp;
import com.xiaohe66.mc.meteor.lotus.modules.villager.VillagerType;
import com.xiaohe66.mc.meteor.lotus.util.EnchantmentUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.HePosUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeRotationUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import java.util.stream.Collectors;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class VillagerTrader extends WalkModule implements AbstractGameEventListener {
   private static final Logger log = LoggerFactory.getLogger(VillagerTrader.class);
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> debug = this.sgGeneral.add(new Builder().name("调试模式").description("调试模式会将一些信息输出到log中").defaultValue(false).build());
   public final Setting<Integer> supplyRange = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.IntSetting.Builder()
            .name("搜索容器范围")
            .description("开启功能时, 搜索容器的范围")
            .min(6)
            .sliderMax(100)
            .defaultValue(32)
            .build()
      );
   public final Setting<Integer> minDistance = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.IntSetting.Builder().name("操作范围").description("补给、卸货的距离").min(2).sliderMax(3).defaultValue(2).build());
   private final VillagerSettingWarp villagerSettingWarp1 = new VillagerSettingWarp(this.settings, this.sgGeneral, "牧师", VillagerType.牧师, 24);
   private final VillagerSettingWarp villagerSettingWarp2 = new VillagerSettingWarp(this.settings, this.sgGeneral, "农民", VillagerType.农民, 8);
   private final VillagerSettingWarp villagerSettingWarp3 = new VillagerSettingWarp(this.settings, this.sgGeneral, "图书管理员", VillagerType.图书管理员, 1);
   private final VillagerSettingWarp villagerSettingWarp4 = new VillagerSettingWarp(this.settings, this.sgGeneral, "盔甲匠", VillagerType.盔甲匠, 1);
   private final VillagerSettingWarp villagerSettingWarp5 = new VillagerSettingWarp(this.settings, this.sgGeneral, "武器匠", VillagerType.武器匠, 1);
   private final VillagerSettingWarp villagerSettingWarp6 = new VillagerSettingWarp(this.settings, this.sgGeneral, "工具匠", VillagerType.工具匠, 1);
   private final VillagerSettingWarp villagerSettingWarp7 = new VillagerSettingWarp(this.settings, this.sgGeneral, "其他", VillagerType.石匠, 6);
   private final Setting<Boolean> initBtn = this.sgGeneral
      .add(new Builder().name("初始化").description("使用前需要先初始化, 否则无法使用").defaultValue(false).onChanged(this::init).build());
   private static final int firstTraderTime = 2000;
   private static final int secondTraderTime = 9000;
   private final Map<VillagerType, VillagerSettingWarp> villagerSettingWarpMap;
   private List<VillagerEntityWarp> villagerList = Collections.emptyList();
   private Map<ItemBo, BlockPos> putPosMap = Collections.emptyMap();
   private BlockPos moneyPos;
   private BlockPos bookPos;
   private VillagerSettingWarp curVillagerSettingWarp;
   private BlockPos curPutPos;
   private ItemBo curPutVillagerItem;
   private BlockPos curTakePos;
   private Item curTakeItem;
   private List<ItemBo> buyVillagerItemList = Collections.emptyList();
   private VillagerEntityWarp currentVillager;
   private long waitStartTime;
   private int tradeIndex = 0;

   public VillagerTrader() {
      super("A自动村民交易", "自动和村民交易。展示框下2格的盒子卸货、最近的木桶补绿宝石, 展示框放书的箱子补给书");
      this.addStep(Steps.GOTO_PUT_ITEM, this::gotoPutIfNeed);
      this.addStep(Steps.PUT_ITEM, this::put);
      this.addStep(Steps.GOTO_TAKE_ITEM, this::gotoTakeIfNotFull);
      this.addStep(Steps.TAKE_ITEM, this::take);
      this.addStep(Steps.NEXT, this::next);
      this.addStep(Steps.WALKING, this::none);
      this.addStep(Steps.OPEN_TRADE, this::openTrade);
      this.addStep(Steps.EXECUTE_TRADE, this::executeTrade);
      this.addStep(Steps.WAIT, this::waitTrade);
      this.villagerSettingWarpMap = new LinkedHashMap<>();
      this.villagerSettingWarpMap.put(VillagerType.牧师, this.villagerSettingWarp1);
      this.villagerSettingWarpMap.put(VillagerType.农民, this.villagerSettingWarp2);
      this.villagerSettingWarpMap.put(VillagerType.图书管理员, this.villagerSettingWarp3);
      this.villagerSettingWarpMap.put(VillagerType.盔甲匠, this.villagerSettingWarp4);
      this.villagerSettingWarpMap.put(VillagerType.武器匠, this.villagerSettingWarp5);
      this.villagerSettingWarpMap.put(VillagerType.工具匠, this.villagerSettingWarp6);
   }

   @Override
   protected boolean useQuickStopKeybind() {
      return true;
   }

   @Override
   protected boolean allowQuickStop() {
      return this.step != Steps.WALKING && this.step != Steps.WAIT;
   }

   @Override
   public void onActivate() {
      if (!this.isReady()) {
         this.toggle();
      } else {
         GameMode var1 = this.mc.interactionManager.getCurrentGameMode();
         if (var1 == GameMode.CREATIVE || var1 == GameMode.SURVIVAL) {
            super.onActivate();
            if (this.villagerList.isEmpty()) {
               this.warning("启动前没有初始化, 自动初始化");
               this.init(false);
               if (this.villagerList.isEmpty()) {
                  this.warning("自动初始化失败");
                  this.toggle();
                  return;
               }
            }

            this.delayStart();
         }
      }
   }

   private void init(Boolean enable) {
      if (Boolean.TRUE.equals(enable)) {
         this.initBtn.set(false);
         this.villagerList.clear();
         List var2 = this.getVillagerEntity();
         if (var2.isEmpty()) {
            this.warning("附近没有合适村民");
         } else {
            Map var3 = HePosUtils.getItemFrameKitPosMap(this.supplyRange.get());
            if (var3.isEmpty()) {
               this.warning("找不到<卸货容器>");
            } else {
               if (this.villagerSettingWarp3.needBuyEnchantment() || this.villagerSettingWarp7.needBuyEnchantment()) {
                  BlockPos var4 = this.getTakeBookPos();
                  if (var4 == null) {
                     this.warning("找不到<书>补给位置");
                     return;
                  }

                  this.bookPos = var4;
               }

               BlockPos var12 = null;
               double var5 = 1.7976931348623157E308;

               for (BlockEntity var8 : Utils.blockEntities()) {
                  BlockEntityType var9 = var8.getType();
                  if (BlockEntityType.BARREL.equals(var9)) {
                     double var10 = this.mc.player.getEntityPos().distanceTo(var8.getPos().toCenterPos());
                     if (var10 < this.supplyRange.get().intValue() && var10 < var5) {
                        var12 = var8.getPos();
                        var5 = var10;
                     }
                  }
               }

               if (var12 == null) {
                  this.warning("找不到<绿宝石>补给位置");
               } else {
                  List<ItemBo> var13 = new ArrayList<>();
                  this.fillBuyItemList(var13, this.villagerSettingWarp1);
                  this.fillBuyItemList(var13, this.villagerSettingWarp2);
                  this.fillBuyItemList(var13, this.villagerSettingWarp3);
                  this.fillBuyItemList(var13, this.villagerSettingWarp4);
                  this.fillBuyItemList(var13, this.villagerSettingWarp5);
                  this.fillBuyItemList(var13, this.villagerSettingWarp6);
                  this.fillBuyItemList(var13, this.villagerSettingWarp7);
                  if (var13.isEmpty()) {
                     this.warning("未配置<购买物>");
                  } else {
                     for (ItemBo var15 : var13) {
                        if (!var3.containsKey(var15)) {
                           this.warning("缺少卸货容器:" + var15.getName());
                           return;
                        }
                     }

                     this.villagerList = var2;
                     this.putPosMap = var3;
                     this.moneyPos = var12;
                     this.buyVillagerItemList = var13;
                     this.waitStartTime = -1L;
                     this.tradeIndex = 0;
                     this.curVillagerSettingWarp = this.villagerSettingWarp1;
                     this.info("初始化完毕");
                  }
               }
            }
         }
      }
   }

   private BlockPos getTakeBookPos() {
      for (ItemFrameEntity var3 : this.mc
         .world
         .getEntitiesByClass(
            ItemFrameEntity.class,
            this.mc.player.getBoundingBox().expand(this.supplyRange.get().intValue()),
            var0 -> var0.getHeldItemStack().getItem() == Items.BOOK
         )) {
         Optional var4 = HePosUtils.getOtherChestPos(var3);
         if (var4.isPresent()) {
            return (BlockPos)var4.get();
         }
      }

      return null;
   }

   private void fillBuyItemList(List<ItemBo> buyVillagerItemList, VillagerSettingWarp villagerSettingWarp) {
      if (villagerSettingWarp.isOpen()) {
         for (Item var4 : villagerSettingWarp.getBuyItem()) {
            buyVillagerItemList.add(new ItemBo(var4));
         }

         if (villagerSettingWarp.getType() == VillagerType.图书管理员) {
            for (RegistryKey var6 : villagerSettingWarp.getBuyEnchantment()) {
               buyVillagerItemList.add(new ItemBo(Items.ENCHANTED_BOOK, var6));
            }
         }
      }
   }

   private void waitTrade() {
      long var1 = this.waitStartTime / 24000L;
      long var3 = this.waitStartTime % 24000L;
      long var5 = this.mcTime();
      long var7 = var5 / 24000L;
      long var9 = var5 % 24000L;
      boolean var11 = false;
      if (var3 > 9000L) {
         if (var7 > var1 && var9 > 2020L) {
            var11 = true;
         }
      } else if (var3 > 2000L) {
         if (var7 > var1 || var9 > 9000L) {
            var11 = true;
         }
      } else if (var7 > var1 || var9 > 2020L) {
         var11 = true;
      }

      if (var11) {
         this.info("开始交易");
         this.waitStartTime = -1L;
         this.step = Steps.GOTO_PUT_ITEM;
      } else {
         this.printLog("waitTrade, waitStartDay : {}, day : {}, waitStartTimeOfDay : {}, timeOfDay : {}", var1, var7, var3, var9);
         this.setDelay();
      }
   }

   private boolean needClean() {
      FindItemResult var1 = InvUtils.find(Items.EMERALD);
      int var2 = var1.found() ? var1.count() : 0;
      if (this.mc.player.currentScreenHandler instanceof MerchantScreenHandler var3) {
         ItemStack var12 = var3.getSlot(0).getStack();
         this.printLog("needClear itemStack : " + var12);
         if (var12.getItem() == Items.EMERALD) {
            var2 += var12.getCount();
         }
      }

      boolean var11 = this.curVillagerSettingWarp.needBuyEnchantment();
      if (var11) {
         int var14 = Math.min(this.curVillagerSettingWarp.getMaxMoney() * 12, 64);
         if (var2 < var14) {
            return true;
         }

         FindItemResult var15 = InvUtils.find(Items.BOOK);
         int var16 = var15.found() ? var15.count() : 0;
         if (var16 < 12) {
            return true;
         }

         PlayerInventory var17 = this.mc.player.getInventory();
         int var8 = 0;

         for (int var9 = 0; var9 < 36; var9++) {
            ItemStack var10 = var17.getStack(var9);
            if (var10.isEmpty()) {
               var8++;
            }
         }

         return var8 < 12;
      } else {
         int var13 = Math.min(this.curVillagerSettingWarp.getMaxMoney() * 12, 64);
         if (var2 < var13) {
            return true;
         }

         PlayerInventory var5 = this.mc.player.getInventory();

         for (int var6 = 0; var6 < 36; var6++) {
            ItemStack var7 = var5.getStack(var6);
            if (var7.isEmpty()) {
               return false;
            }
         }

         return true;
      }
   }

   private void executeTrade() {
      if (!(this.mc.player.currentScreenHandler instanceof MerchantScreenHandler var1)) {
         this.setDelay();
         this.step = Steps.OPEN_TRADE;
      } else {
         for (TradeOfferList var2 = var1.getRecipes(); this.tradeIndex < var2.size(); this.tradeIndex++) {
            TradeOffer var3 = (TradeOffer)var2.get(this.tradeIndex);
            ItemStack var4 = var3.getSellItem();
            Item var5 = var4.getItem();
            TradedItem var6 = var3.getFirstBuyItem();
            if (var3.getMaxUses() > var3.getUses()) {
               ItemStack var7 = var6.itemStack();
               Item var8 = var7.getItem();
               boolean var9 = false;
               if (var8 == Items.EMERALD) {
                  if (this.curVillagerSettingWarp.getBuyItem().contains(var5)) {
                     var9 = true;
                  } else if (this.curVillagerSettingWarp.getType() == VillagerType.图书管理员 && var5 == Items.ENCHANTED_BOOK) {
                     RegistryKey var10 = EnchantmentUtils.getEnchantmentOne(var4);
                     var9 = this.curVillagerSettingWarp.getBuyEnchantment().contains(var10);
                  }
               }

               if (var9) {
                  int var12 = var3.getOriginalFirstBuyItem().getCount();
                  int var11 = var12 + var3.getSpecialPrice();
                  if (var3.getDemandBonus() > 0) {
                     var11 = (int)(var11 + var12 * var3.getPriceMultiplier() * var3.getDemandBonus());
                  }

                  this.printLog("priceMultiplier : " + var3.getPriceMultiplier());
                  this.printLog("demandBonus : " + var3.getDemandBonus());
                  this.printLog("firstBuyItemCount : " + var6.count());
                  this.printLog("originCount : " + var12);
                  this.printLog("specialPrice : " + var3.getSpecialPrice());
                  this.printLog("sellCount : " + var11);
                  if (var11 <= this.curVillagerSettingWarp.getMaxMoney()) {
                     if (this.needClean()) {
                        this.delayCloseNext(Steps.GOTO_PUT_ITEM);
                        return;
                     }

                     var1.setRecipeIndex(this.tradeIndex);
                     var1.switchTo(this.tradeIndex);
                     MinecraftClient.getInstance().getNetworkHandler().sendPacket(new SelectMerchantTradeC2SPacket(this.tradeIndex));
                     InvUtils.shiftClick().slotId(2);
                     this.setDelay();
                     return;
                  }

                  this.warning("价格超过设定上限, 不交易");
               }
            }
         }

         this.currentVillager.setLastTradeTime(this.mcTime());
         this.tradeIndex = 0;
         this.delayCloseNext(Steps.NEXT);
      }
   }

   private void openTrade() {
      VillagerEntity var1 = this.currentVillager.getVillager();
      if (var1 == null) {
         this.currentVillager.setLastTradeTime(this.mcTime());
         this.next();
      } else {
         Vec3d var2 = var1.getEntityPos();
         Vec3d var3 = this.mc.player.getEntityPos();
         double var4 = var2.distanceTo(var3);
         if (var4 > this.minDistance.get().intValue() + 0.5) {
            this.printLog("distance false");
            this.currentVillager.setLastFailTime(this.mcTime());
            this.next();
         } else if (!var1.isAlive()) {
            this.info("村民挂了?");
            this.currentVillager.setLastTradeTime(this.mcTime());
            this.next();
         } else {
            this.printLog("openTrade");
            EntityHitResult var6 = ProjectileUtil.raycast(this.mc.player, var3, var2, var1.getBoundingBox(), Entity::canHit, var3.squaredDistanceTo(var2));
            if (var6 == null) {
               if (this.debug.get()) {
                  this.info("射线检测不通过");
               }

               HeRotationUtils.rotate(var1.getEyePos(), () -> {
                  this.mc.interactionManager.interactEntity(this.mc.player, var1, Hand.MAIN_HAND);
                  this.step = Steps.EXECUTE_TRADE;
               });
            } else {
               if (this.debug.get()) {
                  this.info("射线检测通过");
               }

               HeRotationUtils.rotate(var6.getPos(), () -> {
                  ActionResult var3x = this.mc.interactionManager.interactEntityAtLocation(this.mc.player, var1, var6, Hand.MAIN_HAND);
                  if (!var3x.isAccepted()) {
                     this.mc.interactionManager.interactEntity(this.mc.player, var1, Hand.MAIN_HAND);
                     this.step = Steps.EXECUTE_TRADE;
                  } else {
                     ChatUtils.error("无法打开交易界面，重试中...");
                  }
               });
            }

            this.setDelay(this.delay.get() * 2);
         }
      }
   }

   private void next() {
      if (this.needClean()) {
         boolean var1 = this.tryPut();
         if (var1) {
            return;
         }
      }

      long var18 = this.mcTime();
      long var3 = var18 % 24000L;
      long var5 = var18 / 24000L;
      this.printLog("day : " + var5);
      this.printLog("timeOfDay : " + var3);
      List<VillagerEntityWarp> var7;
      if (var3 > 9000L) {
         var7 = this.villagerList
            .stream()
            .filter(var2 -> var2.getDay() < var5 || var2.getTimeOfDay() < 8900L)
            .filter(var2 -> var2.getLastFailTime() < var18 - 100L)
            .collect(Collectors.toList());
      } else if (var3 > 2020L) {
         var7 = this.villagerList
            .stream()
            .filter(var2 -> var2.getDay() < var5 || var2.getTimeOfDay() < 2000L)
            .filter(var2 -> var2.getLastFailTime() < var18 - 100L)
            .collect(Collectors.toList());
      } else {
         var7 = this.villagerList
            .stream()
            .filter(var2 -> var2.getDay() < var5 && var2.getTimeOfDay() < 8900L)
            .filter(var2 -> var2.getLastFailTime() < var18 - 100L)
            .collect(Collectors.toList());
      }

      Map<VillagerType, List<VillagerEntityWarp>> var8 = var7.stream().collect(Collectors.groupingBy(VillagerEntityWarp::getVillagerType));
      VillagerSettingWarp var9 = null;

      for (Entry var11 : this.villagerSettingWarpMap.entrySet()) {
         if (var8.containsKey(var11.getKey())) {
            var7 = (List)var8.get(var11.getKey());
            var9 = (VillagerSettingWarp)var11.getValue();
            break;
         }
      }

      if (var9 != null) {
         this.curVillagerSettingWarp = var9;
      } else {
         var7 = var8.getOrDefault(this.villagerSettingWarp7.getType(), Collections.emptyList());
         if (!var7.isEmpty()) {
            this.curVillagerSettingWarp = this.villagerSettingWarp7;
         }
      }

      VillagerEntityWarp var19 = null;
      Vec3d var20 = this.mc.player.getEntityPos();
      double var12 = 1.7976931348623157E308;

      for (VillagerEntityWarp var15 : var7) {
         this.printLog("warpDay : {}, timeOfDay : {}", var15.getDay(), var15.getTimeOfDay());
         double var16 = var15.getOperatePosCenter().distanceTo(var20);
         if (var16 < var12) {
            var19 = var15;
            var12 = var16;
         }
      }

      if (var19 == null) {
         this.info("准备待机");
         this.waitStartTime = this.mcTime();
         this.step = Steps.GOTO_PUT_ITEM;
      } else {
         this.printLog("find next : {}", var19.getOperatePosCenter());
         this.currentVillager = var19;
         BlockPos var21 = this.currentVillager.getOperatePos();
         if (!var21.isWithinDistance(this.mc.player.getEntityPos(), 300.0)) {
            this.warning("寻路距离过远");
            this.toggle();
         } else {
            this.gotoTargetIfNeed(var21, 0, Steps.OPEN_TRADE, null);
         }
      }
   }

   private void tryNext() {
      this.step = this.waitStartTime > 0L ? Steps.WAIT : Steps.NEXT;
   }

   private void take() {
      this.openChest(this.curTakePos, var1 -> {
         FindItemResult var2 = InvUtils.find(this.curTakeItem);
         int var3 = this.curTakeItem == Items.BOOK ? 1 : this.curVillagerSettingWarp.getSupplyQty();
         if (var2.found() && var2.count() >= 64 * var3) {
            HeInvUtils.closeCurScreen();
            if (this.curTakeItem == Items.EMERALD) {
               this.gotoTakeIfNotFull();
            } else {
               this.tryNext();
            }
         } else {
            ItemStack var4 = this.findScreenStack(var5 -> var5.getItem() == this.curTakeItem);
            if (var4.isEmpty()) {
               this.warning("无法补给");
               this.stop();
               this.delayStart();
            } else {
               this.info("拿取:" + Names.get(this.curTakeItem));
               InvUtils.shiftClick().slotId(this.getCurScreenSlot());
               this.setDelay();
            }
         }
      });
   }

   private void gotoTakeIfNotFull() {
      FindItemResult var1 = InvUtils.find(Items.EMERALD);
      if (var1.found() && var1.count() >= 64 * this.curVillagerSettingWarp.getSupplyQty()) {
         boolean var2 = this.curVillagerSettingWarp.needBuyEnchantment();
         if (var2) {
            FindItemResult var3 = InvUtils.find(Items.BOOK);
            if (!var3.found() || var3.count() < 64) {
               this.curTakePos = this.bookPos;
               this.curTakeItem = Items.BOOK;
               this.gotoTargetIfNeed(this.bookPos, this.minDistance.get(), Steps.TAKE_ITEM, "补给书");
               return;
            }
         }

         this.tryNext();
      } else {
         this.curTakePos = this.moneyPos;
         this.curTakeItem = Items.EMERALD;
         this.gotoTargetIfNeed(this.moneyPos, this.minDistance.get(), Steps.TAKE_ITEM, "补给绿宝石");
      }
   }

   private boolean tryPut() {
      Vec3d var1 = this.mc.player.getEntityPos();
      ItemBo var2 = null;
      double var3 = 1.7976931348623157E308;

      for (ItemBo var6 : this.buyVillagerItemList) {
         ItemStack var7 = this.findPlayerStack(var6::isSameItem);
         if (!var7.isEmpty()) {
            BlockPos var8 = this.putPosMap.get(var6);
            double var9 = var8.toCenterPos().distanceTo(var1);
            if (var9 < var3) {
               var2 = var6;
               var3 = var9;
            }
         }
      }

      if (var2 != null) {
         this.curPutPos = this.putPosMap.get(var2);
         this.curPutVillagerItem = var2;
         this.gotoTargetIfNeed(this.curPutPos, this.minDistance.get() + 1, Steps.PUT_ITEM, "前往卸货");
         return true;
      } else {
         return false;
      }
   }

   private void put() {
      this.openChest(this.curPutPos, var1 -> {
         ItemStack var2 = this.findPlayerStack(var4 -> this.curPutVillagerItem.isSameItem(var4));
         if (var2.isEmpty()) {
            FindItemResult var3 = InvUtils.findEmpty();
            if (var3.found()) {
               HeInvUtils.closeCurScreen();
               this.gotoPutIfNeed();
            } else {
               HeInvUtils.closeCurScreen();
               this.warning("无法清空背包");
               this.stop();
               this.delayStart();
            }
         } else {
            InvUtils.shiftClick().slot(this.getCurPlayerSlot());
            this.setDelay();
         }
      });
   }

   private void gotoPutIfNeed() {
      boolean var1 = this.tryPut();
      if (!var1) {
         this.gotoTakeIfNotFull();
      }
   }

   private List<VillagerEntityWarp> getVillagerEntity() {
      List var1 = new ArrayList();

      for (Entity var3 : this.mc.world.getEntities()) {
         if (EntityType.VILLAGER.equals(var3.getType())) {
            double var4 = var3.getEntityPos().getY() - this.mc.player.getY();
            if (var4 >= -2.0 && var4 <= 2.0) {
               VillagerEntity var6 = (VillagerEntity)var3;
               VillagerType var7 = VillagerType.fromEntry(var6.getVillagerData().profession());
               if (var7 != null) {
                  VillagerSettingWarp var8 = this.villagerSettingWarpMap.getOrDefault(var7, this.villagerSettingWarp7);
                  if (var8.isOpen() && var7 == var8.getType()) {
                     BlockPos var9 = this.getOperatePos(var6, var7, Direction.EAST);
                     if (var9 == null) {
                        var9 = this.getOperatePos(var6, var7, Direction.SOUTH);
                     }

                     if (var9 == null) {
                        var9 = this.getOperatePos(var6, var7, Direction.WEST);
                     }

                     if (var9 == null) {
                        var9 = this.getOperatePos(var6, var7, Direction.NORTH);
                     }

                     if (var9 != null) {
                        var1.add(new VillagerEntityWarp(var7, var6.getUuid(), var9));
                     }
                  }
               }
            }
         }
      }

      return var1;
   }

   private BlockPos getOperatePos(VillagerEntity villager, VillagerType currentType, Direction direction) {
      BlockPos var4 = villager.getBlockPos().offset(direction);
      BlockState var5 = this.mc.world.getBlockState(var4);
      if (var5.getBlock().asItem() == currentType.getItem()) {
         BlockPos var6 = var4.offset(direction);
         BlockPos var7 = var6.add(0, 1, 0);
         if (this.mc.world.getBlockState(var7).isAir()) {
            return var6;
         }
      }

      return null;
   }

   private void printLog(String string, Object object) {
      if (this.debug.get()) {
         log.info(string, object);
      }
   }

   private void printLog(String var1, Object... var2) {
      if (this.debug.get()) {
         log.info(var1, var2);
      }
   }
}

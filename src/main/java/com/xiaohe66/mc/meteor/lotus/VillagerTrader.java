package com.xiaohe66.mc.meteor.lotus;

import baritone.api.event.listener.AbstractGameEventListener;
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
import net.minecraft.screen.ScreenHandler;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VillagerTrader extends WalkModule implements AbstractGameEventListener {
   private static final Logger LOGGER = LoggerFactory.getLogger(VillagerTrader.class);
   private final SettingGroup defaultSettingGroup2 = this.settings.getDefaultGroup();
   private final Setting<Boolean> debugMode = this.defaultSettingGroup2
      .add(((Builder)((Builder)((Builder)new Builder().name("调试模式")).description("调试模式会将一些信息输出到log中")).defaultValue(false)).build());
   public final Setting<Integer> containerSearchRange = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("搜索容器范围"))
                  .description("开启功能时, 搜索容器的范围"))
               .min(6)
               .sliderMax(100)
               .defaultValue(32))
            .build()
      );
   public final Setting<Integer> interactionRange = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("操作范围"))
                  .description("补给、卸货的距离"))
               .min(2)
               .sliderMax(3)
               .defaultValue(2))
            .build()
      );
   private final VillagerSettingWarp villagerSettingWarp = new VillagerSettingWarp(this.settings, this.defaultSettingGroup2, "牧师", VillagerType.d, 24);
   private final VillagerSettingWarp villagerSettingWarp2 = new VillagerSettingWarp(this.settings, this.defaultSettingGroup2, "农民", VillagerType.e, 8);
   private final VillagerSettingWarp villagerSettingWarp3 = new VillagerSettingWarp(this.settings, this.defaultSettingGroup2, "图书管理员", VillagerType.f, 1);
   private final VillagerSettingWarp villagerSettingWarp4 = new VillagerSettingWarp(this.settings, this.defaultSettingGroup2, "盔甲匠", VillagerType.a, 1);
   private final VillagerSettingWarp villagerSettingWarp5 = new VillagerSettingWarp(this.settings, this.defaultSettingGroup2, "武器匠", VillagerType.j, 1);
   private final VillagerSettingWarp villagerSettingWarp6 = new VillagerSettingWarp(this.settings, this.defaultSettingGroup2, "工具匠", VillagerType.i, 1);
   private final VillagerSettingWarp villagerSettingWarp7 = new VillagerSettingWarp(this.settings, this.defaultSettingGroup2, "其他", VillagerType.g, 6);
   private final Setting<Boolean> initialize = this.defaultSettingGroup2
      .add(
         ((Builder)((Builder)((Builder)((Builder)new Builder().name("初始化")).description("使用前需要先初始化, 否则无法使用")).defaultValue(false)).onChanged(this::a)).build()
      );
   private static final int B = 2000;
   private static final int C = 9000;
   private final Map<VillagerType, VillagerSettingWarp> villagerSettingWarpByVillagerType;
   private List<VillagerEntityWarp> villagerEntityWarpList = Collections.emptyList();
   private Map<ItemBo, BlockPos> blockPosByItemBo = Collections.emptyMap();
   private BlockPos blockPos;
   private BlockPos blockPos2;
   private VillagerSettingWarp villagerSettingWarp8;
   private BlockPos blockPos3;
   private ItemBo itemBo;
   private BlockPos blockPos4;
   private Item item;
   private List<ItemBo> itemBoList = Collections.emptyList();
   private VillagerEntityWarp villagerEntityWarp;
   private long tradeScheduleTime;
   private int tradeOfferIndex = 0;
   private int R;
   private long lastStatusLogMillis;

   public VillagerTrader() {
      super("A自动村民交易", "自动和村民交易。展示框下2格的盒子卸货、最近的木桶补绿宝石, 展示框放书的箱子补给书");
      this.a(Steps.GOTO_PUT_ITEM, this::M);
      this.a(Steps.PUT_ITEM, this::L);
      this.a(Steps.GOTO_TAKE_ITEM, this::J);
      this.a(Steps.TAKE_ITEM, this::I);
      this.a(Steps.NEXT, this::G);
      this.a(Steps.WALKING, this::z);
      this.a(Steps.OPEN_TRADE, this::F);
      this.a(Steps.EXECUTE_TRADE, this::E);
      this.a(Steps.WAIT, this::x);
      this.villagerSettingWarpByVillagerType = new LinkedHashMap<>();
      this.villagerSettingWarpByVillagerType.put(VillagerType.d, this.villagerSettingWarp);
      this.villagerSettingWarpByVillagerType.put(VillagerType.e, this.villagerSettingWarp2);
      this.villagerSettingWarpByVillagerType.put(VillagerType.f, this.villagerSettingWarp3);
      this.villagerSettingWarpByVillagerType.put(VillagerType.a, this.villagerSettingWarp4);
      this.villagerSettingWarpByVillagerType.put(VillagerType.j, this.villagerSettingWarp5);
      this.villagerSettingWarpByVillagerType.put(VillagerType.i, this.villagerSettingWarp6);
   }

   @Override
   protected boolean a() {
      return true;
   }

   @Override
   protected boolean b() {
      return this.currentStep != Steps.WALKING && this.currentStep != Steps.WAIT;
   }

   @Override
   public void onActivate() {
      if (!this.h()) {
         this.toggle();
      } else {
         GameMode gameMode = this.mc.interactionManager.getCurrentGameMode();
         if (gameMode == GameMode.CREATIVE || gameMode == GameMode.SURVIVAL) {
            super.onActivate();
            if (this.villagerEntityWarpList.isEmpty()) {
               this.warning("启动前没有初始化, 自动初始化", new Object[0]);
               this.a(false);
               if (this.villagerEntityWarpList.isEmpty()) {
                  this.warning("自动初始化失败", new Object[0]);
                  this.toggle();
                  return;
               }
            }

            this.warning("功能说明: 工作时间交易当天第1次, 非工作时间(15:00~次日8:00)交易当天第2次, 这样交易不会导致涨价", new Object[0]);
            this.a_();
         }
      }
   }

   private void a(Boolean condition) {
      if (Boolean.TRUE.equals(condition)) {
         this.initialize.set(false);
         this.villagerEntityWarpList.clear();
         List items = this.N();
         if (items.isEmpty()) {
            this.warning("附近没有合适村民", new Object[0]);
         } else {
            Map lookup = HePosUtils.a((Integer)this.containerSearchRange.get());
            if (lookup.isEmpty()) {
               this.warning("找不到<卸货容器>", new Object[0]);
            } else {
               if (this.villagerSettingWarp3.a() || this.villagerSettingWarp7.a()) {
                  BlockPos blockPos5 = this.w();
                  if (blockPos5 == null) {
                     this.warning("找不到<书>补给位置", new Object[0]);
                     return;
                  }

                  this.blockPos2 = blockPos5;
               }

               BlockPos blockPos6 = null;
               double decimalValue = Double.MAX_VALUE;

               for (BlockEntity blockEntity : Utils.blockEntities()) {
                  BlockEntityType blockEntityType = blockEntity.getType();
                  if (BlockEntityType.BARREL.equals(blockEntityType)) {
                     double decimalValue2 = this.mc.player.getEntityPos().distanceTo(blockEntity.getPos().toCenterPos());
                     if (decimalValue2 < ((Integer)this.containerSearchRange.get()).intValue() && decimalValue2 < decimalValue) {
                        blockPos6 = blockEntity.getPos();
                        decimalValue = decimalValue2;
                     }
                  }
               }

               if (blockPos6 == null) {
                  this.warning("找不到<绿宝石>补给位置", new Object[0]);
               } else {
                  ArrayList<ItemBo> itemBoList2 = new ArrayList<>();
                  this.a(itemBoList2, this.villagerSettingWarp);
                  this.a(itemBoList2, this.villagerSettingWarp2);
                  this.a(itemBoList2, this.villagerSettingWarp3);
                  this.a(itemBoList2, this.villagerSettingWarp4);
                  this.a(itemBoList2, this.villagerSettingWarp5);
                  this.a(itemBoList2, this.villagerSettingWarp6);
                  this.a(itemBoList2, this.villagerSettingWarp7);
                  if (itemBoList2.isEmpty()) {
                     this.warning("未配置<购买物>", new Object[0]);
                  } else {
                     for (ItemBo itemBo2 : itemBoList2) {
                        if (!lookup.containsKey(itemBo2)) {
                           this.warning("缺少卸货容器:" + itemBo2.e(), new Object[0]);
                           return;
                        }
                     }

                     this.villagerEntityWarpList = items;
                     this.blockPosByItemBo = lookup;
                     this.blockPos = blockPos6;
                     this.itemBoList = itemBoList2;
                     this.tradeScheduleTime = -1L;
                     this.tradeOfferIndex = 0;
                     this.villagerSettingWarp8 = this.villagerSettingWarp;
                     this.info("初始化完毕", new Object[0]);
                  }
               }
            }
         }
      }
   }

   private BlockPos w() {
      for (ItemFrameEntity itemFrameEntity : this.mc
         .world
         .getEntitiesByClass(
            ItemFrameEntity.class,
            this.mc.player.getBoundingBox().expand(((Integer)this.containerSearchRange.get()).intValue()),
            value -> value.getHeldItemStack().getItem() == Items.BOOK
         )) {
         Optional optionalValue = HePosUtils.a(itemFrameEntity);
         if (optionalValue.isPresent()) {
            return (BlockPos)optionalValue.get();
         }
      }

      return null;
   }

   private void a(List<ItemBo> itemBoList2, VillagerSettingWarp villagerSettingWarp9) {
      if (villagerSettingWarp9.b()) {
         for (Item item2 : villagerSettingWarp9.d()) {
            itemBoList2.add(new ItemBo(item2));
         }

         if (villagerSettingWarp9.c() == VillagerType.f) {
            for (RegistryKey registryKey : villagerSettingWarp9.g()) {
               itemBoList2.add(new ItemBo(Items.ENCHANTED_BOOK, registryKey));
            }
         }
      }
   }

   private void x() {
      long longValue = this.tradeScheduleTime / 24000L;
      long longValue2 = this.tradeScheduleTime % 24000L;
      long longValue3 = this.i();
      long longValue4 = longValue3 / 24000L;
      long longValue5 = longValue3 % 24000L;
      boolean condition = false;
      if (longValue2 > 9000L) {
         if (longValue4 > longValue && longValue5 > 2020L) {
            condition = true;
         }
      } else if (longValue2 > 2000L) {
         if (longValue4 > longValue || longValue5 > 9000L) {
            condition = true;
         }
      } else if (longValue4 > longValue || longValue5 > 2020L) {
         condition = true;
      }

      if (condition) {
         this.tradeScheduleTime = -1L;
         this.currentStep = Steps.GOTO_PUT_ITEM;
      } else {
         this.a("waitTrade, waitStartDay : {}, day : {}, waitStartTimeOfDay : {}, timeOfDay : {}", longValue, longValue4, longValue2, longValue5);
         this.l();
      }
   }

   private int C() {
      long longValue = this.i() % 24000L;
      return longValue >= 2000L && longValue < 9000L ? 1 : 2;
   }

   private static String f(int number) {
      return number == 1 ? "工作时间(8:00)" : "非工作时间(15:00)";
   }

   private boolean D() {
      FindItemResult findResult = InvUtils.find(new Item[]{Items.EMERALD});
      int count = findResult.found() ? findResult.count() : 0;
      if (this.mc.player.currentScreenHandler instanceof MerchantScreenHandler merchantScreenHandler) {
         ItemStack stack = merchantScreenHandler.getSlot(0).getStack();
         this.a("needClear itemStack : " + stack);
         if (stack.getItem() == Items.EMERALD) {
            count += stack.getCount();
         }
      }

      boolean condition = this.villagerSettingWarp8.a();
      if (condition) {
         int number = Math.min(this.villagerSettingWarp8.f() * 12, 64);
         if (count < number) {
            return true;
         } else {
            FindItemResult findResult2 = InvUtils.find(new Item[]{Items.BOOK});
            int number2 = findResult2.found() ? findResult2.count() : 0;
            if (number2 < 12) {
               return true;
            } else {
               PlayerInventory inventory = this.mc.player.getInventory();
               int index = 0;

               for (int slotIndex = 0; slotIndex < 36; slotIndex++) {
                  ItemStack stack2 = inventory.getStack(slotIndex);
                  if (stack2.isEmpty()) {
                     index++;
                  }
               }

               return index < 12;
            }
         }
      } else {
         int number3 = Math.min(this.villagerSettingWarp8.f() * 12, 64);
         if (count < number3) {
            return true;
         } else {
            PlayerInventory inventory2 = this.mc.player.getInventory();

            for (int slotIndex2 = 0; slotIndex2 < 36; slotIndex2++) {
               ItemStack stack3 = inventory2.getStack(slotIndex2);
               if (stack3.isEmpty()) {
                  return false;
               }
            }

            return true;
         }
      }
   }

   private void E() {
      if (!(this.mc.player.currentScreenHandler instanceof MerchantScreenHandler merchantScreenHandler)) {
         this.l();
         this.currentStep = Steps.OPEN_TRADE;
      } else {
         for (TradeOfferList tradeOfferList = merchantScreenHandler.getRecipes(); this.tradeOfferIndex < tradeOfferList.size(); this.tradeOfferIndex++) {
            TradeOffer tradeOffer = (TradeOffer)tradeOfferList.get(this.tradeOfferIndex);
            ItemStack stack = tradeOffer.getSellItem();
            Item item2 = stack.getItem();
            TradedItem tradedItem = tradeOffer.getFirstBuyItem();
            if (tradeOffer.getMaxUses() > tradeOffer.getUses()) {
               ItemStack stack2 = tradedItem.itemStack();
               Item item3 = stack2.getItem();
               boolean condition = false;
               if (item3 == Items.EMERALD) {
                  if (this.villagerSettingWarp8.d().contains(item2)) {
                     condition = true;
                  } else if (this.villagerSettingWarp8.c() == VillagerType.f && item2 == Items.ENCHANTED_BOOK) {
                     RegistryKey registryKey = EnchantmentUtils.b(stack);
                     condition = this.villagerSettingWarp8.g().contains(registryKey);
                  }
               }

               if (condition) {
                  int number = tradeOffer.getOriginalFirstBuyItem().getCount();
                  int number2 = number + tradeOffer.getSpecialPrice();
                  if (tradeOffer.getDemandBonus() > 0) {
                     number2 = (int)(number2 + number * tradeOffer.getPriceMultiplier() * tradeOffer.getDemandBonus());
                  }

                  this.a("priceMultiplier : " + tradeOffer.getPriceMultiplier());
                  this.a("demandBonus : " + tradeOffer.getDemandBonus());
                  this.a("firstBuyItemCount : " + tradedItem.count());
                  this.a("originCount : " + number);
                  this.a("specialPrice : " + tradeOffer.getSpecialPrice());
                  this.a("sellCount : " + number2);
                  if (number2 <= this.villagerSettingWarp8.f()) {
                     if (this.D()) {
                        this.b(Steps.GOTO_PUT_ITEM);
                        return;
                     }

                     merchantScreenHandler.setRecipeIndex(this.tradeOfferIndex);
                     merchantScreenHandler.switchTo(this.tradeOfferIndex);
                     MinecraftClient.getInstance().getNetworkHandler().sendPacket(new SelectMerchantTradeC2SPacket(this.tradeOfferIndex));
                     InvUtils.shiftClick().slotId(2);
                     this.l();
                     return;
                  }

                  this.warning("价格超过设定上限, 不交易", new Object[0]);
               }
            }
         }

         this.villagerEntityWarp.a(this.i());
         this.tradeOfferIndex = 0;
         this.b(Steps.NEXT);
      }
   }

   private void F() {
      VillagerEntity villagerEntity = this.villagerEntityWarp.b();
      if (villagerEntity == null) {
         this.villagerEntityWarp.a(this.i());
         this.G();
      } else {
         Vec3d position = villagerEntity.getEntityPos();
         Vec3d position2 = this.mc.player.getEntityPos();
         double distance = position.distanceTo(position2);
         if (distance > ((Integer)this.interactionRange.get()).intValue() + 0.5) {
            this.a("distance false");
            this.villagerEntityWarp.b(this.i());
            this.G();
         } else if (!villagerEntity.isAlive()) {
            this.info("村民挂了?", new Object[0]);
            this.villagerEntityWarp.a(this.i());
            this.G();
         } else {
            this.a("openTrade");
            EntityHitResult entityHitResult = ProjectileUtil.raycast(this.mc.player, position2, position, villagerEntity.getBoundingBox(), Entity::canHit, position2.squaredDistanceTo(position));
            if (entityHitResult == null) {
               if ((Boolean)this.debugMode.get()) {
                  this.info("射线检测不通过", new Object[0]);
               }

               HeRotationUtils.a(villagerEntity.getEyePos(), () -> {
                  this.mc.interactionManager.interactEntity(this.mc.player, villagerEntity, Hand.MAIN_HAND);
                  this.currentStep = Steps.EXECUTE_TRADE;
               });
            } else {
               if ((Boolean)this.debugMode.get()) {
                  this.info("射线检测通过", new Object[0]);
               }

               HeRotationUtils.a(entityHitResult.getPos(), () -> {
                  ActionResult actionResult = this.mc.interactionManager.interactEntityAtLocation(this.mc.player, villagerEntity, entityHitResult, Hand.MAIN_HAND);
                  if (!actionResult.isAccepted()) {
                     this.mc.interactionManager.interactEntity(this.mc.player, villagerEntity, Hand.MAIN_HAND);
                     this.currentStep = Steps.EXECUTE_TRADE;
                  } else {
                     ChatUtils.error("无法打开交易界面，重试中...", new Object[0]);
                  }
               });
            }

            this.c((Integer)this.delayTicks.get() * 2);
         }
      }
   }

   private void G() {
      int number = this.C();
      if (number != this.R) {
         this.R = number;
         this.warning("已进入" + f(number) + "，开始下一轮交易", new Object[0]);
      }

      if (this.D()) {
         boolean condition = this.K();
         if (condition) {
            return;
         }
      }

      long longValue = this.i();
      long longValue2 = longValue % 24000L;
      long longValue3 = longValue / 24000L;
      this.a("day : " + longValue3);
      this.a("timeOfDay : " + longValue2);
      List<VillagerEntityWarp> villagerEntityWarpList2;
      if (longValue2 > 9000L) {
         villagerEntityWarpList2 = this.villagerEntityWarpList.stream().filter(villagerEntityWarp2 -> villagerEntityWarp2.i() < longValue3 || villagerEntityWarp2.h() < 8900L).filter(villagerEntityWarp3 -> villagerEntityWarp3.g() < longValue - 100L).collect(Collectors.toList());
      } else if (longValue2 > 2020L) {
         villagerEntityWarpList2 = this.villagerEntityWarpList.stream().filter(villagerEntityWarp4 -> villagerEntityWarp4.i() < longValue3 || villagerEntityWarp4.h() < 2000L).filter(villagerEntityWarp5 -> villagerEntityWarp5.g() < longValue - 100L).collect(Collectors.toList());
      } else {
         villagerEntityWarpList2 = this.villagerEntityWarpList.stream().filter(villagerEntityWarp6 -> villagerEntityWarp6.i() < longValue3 && villagerEntityWarp6.h() < 8900L).filter(villagerEntityWarp7 -> villagerEntityWarp7.g() < longValue - 100L).collect(Collectors.toList());
      }

      Map<VillagerType, List<VillagerEntityWarp>> villagerEntityWarpListByVillagerType = villagerEntityWarpList2.stream().collect(Collectors.groupingBy(VillagerEntityWarp::c));
      VillagerSettingWarp villagerSettingWarp9 = null;

      for (Entry entry : this.villagerSettingWarpByVillagerType.entrySet()) {
         if (villagerEntityWarpListByVillagerType.containsKey(entry.getKey())) {
            villagerEntityWarpList2 = villagerEntityWarpListByVillagerType.get(entry.getKey());
            villagerSettingWarp9 = (VillagerSettingWarp)entry.getValue();
            break;
         }
      }

      if (villagerSettingWarp9 != null) {
         this.villagerSettingWarp8 = villagerSettingWarp9;
      } else {
         villagerEntityWarpList2 = villagerEntityWarpListByVillagerType.getOrDefault(this.villagerSettingWarp7.c(), Collections.emptyList());
         if (!villagerEntityWarpList2.isEmpty()) {
            this.villagerSettingWarp8 = this.villagerSettingWarp7;
         }
      }

      VillagerEntityWarp villagerEntityWarp8 = null;
      Vec3d position = this.mc.player.getEntityPos();
      double decimalValue = Double.MAX_VALUE;

      for (VillagerEntityWarp villagerEntityWarp9 : villagerEntityWarpList2) {
         this.a("warpDay : {}, timeOfDay : {}", villagerEntityWarp9.i(), villagerEntityWarp9.h());
         double decimalValue2 = villagerEntityWarp9.e().distanceTo(position);
         if (decimalValue2 < decimalValue) {
            villagerEntityWarp8 = villagerEntityWarp9;
            decimalValue = decimalValue2;
         }
      }

      if (villagerEntityWarp8 == null) {
         this.warning("所有村民已交易完，等待下一次" + f(number == 1 ? 2 : 1), new Object[0]);
         this.tradeScheduleTime = this.i();
         this.currentStep = Steps.GOTO_PUT_ITEM;
      } else {
         this.a("find next : {}", villagerEntityWarp8.e());
         this.villagerEntityWarp = villagerEntityWarp8;
         BlockPos blockPos5 = this.villagerEntityWarp.d();
         if (!blockPos5.isWithinDistance(this.mc.player.getEntityPos(), 300.0)) {
            this.warning("寻路距离过远", new Object[0]);
            this.toggle();
         } else {
            this.a(blockPos5, 0, Steps.OPEN_TRADE, null);
         }
      }
   }

   private void H() {
      this.currentStep = this.tradeScheduleTime > 0L ? Steps.WAIT : Steps.NEXT;
   }

   private void I() {
      this.a(this.blockPos4, value -> {
         FindItemResult findResult = InvUtils.find(new Item[]{this.item});
         int number = this.item == Items.BOOK ? 1 : this.villagerSettingWarp8.e();
         if (findResult.found() && findResult.count() >= 64 * number) {
            HeInvUtils.a();
            if (this.item == Items.EMERALD) {
               this.J();
            } else {
               this.H();
            }
         } else {
            ItemStack stack = this.d(value2 -> value2.getItem() == this.item);
            if (stack.isEmpty()) {
               this.warning("无法补给", new Object[0]);
               this.B();
               this.a_();
            } else {
               this.info("拿取:" + Names.get(this.item), new Object[0]);
               InvUtils.shiftClick().slotId(this.v());
               this.l();
            }
         }
      });
   }

   private void J() {
      FindItemResult findResult = InvUtils.find(new Item[]{Items.EMERALD});
      if (findResult.found() && findResult.count() >= 64 * this.villagerSettingWarp8.e()) {
         boolean condition = this.villagerSettingWarp8.a();
         if (condition) {
            FindItemResult findResult2 = InvUtils.find(new Item[]{Items.BOOK});
            if (!findResult2.found() || findResult2.count() < 64) {
               this.blockPos4 = this.blockPos2;
               this.item = Items.BOOK;
               this.a(this.blockPos2, (Integer)this.interactionRange.get(), Steps.TAKE_ITEM, "补给书");
               return;
            }
         }

         this.H();
      } else {
         this.blockPos4 = this.blockPos;
         this.item = Items.EMERALD;
         this.a(this.blockPos, (Integer)this.interactionRange.get(), Steps.TAKE_ITEM, "补给绿宝石");
      }
   }

   private boolean K() {
      Vec3d position = this.mc.player.getEntityPos();
      ItemBo itemBo2 = null;
      double decimalValue = Double.MAX_VALUE;

      for (ItemBo itemBo3 : this.itemBoList) {
         ItemStack stack = this.b((java.util.function.Predicate<ItemStack>) itemBo3::b);
         if (!stack.isEmpty()) {
            BlockPos blockPos5 = this.blockPosByItemBo.get(itemBo3);
            double decimalValue2 = blockPos5.toCenterPos().distanceTo(position);
            if (decimalValue2 < decimalValue) {
               itemBo2 = itemBo3;
               decimalValue = decimalValue2;
            }
         }
      }

      if (itemBo2 != null) {
         this.blockPos3 = this.blockPosByItemBo.get(itemBo2);
         this.itemBo = itemBo2;
         this.a(this.blockPos3, (Integer)this.interactionRange.get() + 1, Steps.PUT_ITEM, "前往卸货");
         return true;
      } else {
         return false;
      }
   }

   private void L() {
      if (!this.a(this.blockPos3)) {
         this.b("指定位置不是盒子, 等待自动补盒");
         this.l();
      } else {
         this.a(this.blockPos3, value -> {
            ItemStack stack = this.b((java.util.function.Predicate<ItemStack>) value2 -> this.itemBo.b(value2));
            if (stack.isEmpty()) {
               FindItemResult findResult = InvUtils.findEmpty();
               if (findResult.found()) {
                  HeInvUtils.a();
                  this.M();
               } else {
                  HeInvUtils.a();
                  this.warning("无法清空背包", new Object[0]);
                  this.B();
                  this.a_();
               }
            } else if (this.a(value)) {
               HeInvUtils.a();
               this.b("盒子已满, 等待自动补盒");
               this.c(20);
            } else {
               InvUtils.shiftClick().slot(this.t());
               this.l();
            }
         });
      }
   }

   private boolean a(BlockPos blockPos5) {
      BlockState blockState = this.mc.world.getBlockState(blockPos5);
      return HeItemUtils.a(blockState.getBlock().asItem());
   }

   private boolean a(ScreenHandler screenHandler) {
      int number = this.o();

      for (int slotIndex = 0; slotIndex < number; slotIndex++) {
         ItemStack stack = screenHandler.getSlot(slotIndex).getStack();
         if (stack.isEmpty()) {
            return false;
         }

         if (this.itemBo.b(stack) && stack.getCount() < stack.getMaxCount()) {
            return false;
         }
      }

      return true;
   }

   private void b(String text) {
      long timestampMillis = System.currentTimeMillis();
      if (timestampMillis - this.lastStatusLogMillis >= 3000L) {
         this.lastStatusLogMillis = timestampMillis;
         this.info(text + " : " + this.blockPos3.toShortString(), new Object[0]);
      }
   }

   private void M() {
      boolean condition = this.K();
      if (!condition) {
         this.J();
      }
   }

   private List<VillagerEntityWarp> N() {
      ArrayList items = new ArrayList();

      for (Entity entity : this.mc.world.getEntities()) {
         if (EntityType.VILLAGER.equals(entity.getType())) {
            double y2 = entity.getEntityPos().getY() - this.mc.player.getY();
            if (y2 >= -2.0 && y2 <= 2.0) {
               VillagerEntity villagerEntity = (VillagerEntity)entity;
               VillagerType villagerType = VillagerType.a(villagerEntity.getVillagerData().profession());
               if (villagerType != null) {
                  VillagerSettingWarp villagerSettingWarp9 = this.villagerSettingWarpByVillagerType.getOrDefault(villagerType, this.villagerSettingWarp7);
                  if (villagerSettingWarp9.b() && villagerType == villagerSettingWarp9.c()) {
                     BlockPos blockPos5 = this.a(villagerEntity, villagerType, Direction.EAST);
                     if (blockPos5 == null) {
                        blockPos5 = this.a(villagerEntity, villagerType, Direction.SOUTH);
                     }

                     if (blockPos5 == null) {
                        blockPos5 = this.a(villagerEntity, villagerType, Direction.WEST);
                     }

                     if (blockPos5 == null) {
                        blockPos5 = this.a(villagerEntity, villagerType, Direction.NORTH);
                     }

                     if (blockPos5 != null) {
                        items.add(new VillagerEntityWarp(villagerType, villagerEntity.getUuid(), blockPos5));
                     }
                  }
               }
            }
         }
      }

      return items;
   }

   private BlockPos a(VillagerEntity villagerEntity, VillagerType villagerType, Direction direction) {
      BlockPos blockPos5 = villagerEntity.getBlockPos().offset(direction);
      BlockState blockState = this.mc.world.getBlockState(blockPos5);
      if (blockState.getBlock().asItem() == villagerType.a()) {
         BlockPos blockPos6 = blockPos5.offset(direction);
         BlockPos blockPos7 = blockPos6.add(0, 1, 0);
         if (this.mc.world.getBlockState(blockPos7).isAir()) {
            return blockPos6;
         }
      }

      return null;
   }

   private void a(String text, Object value) {
      if ((Boolean)this.debugMode.get()) {
         LOGGER.info(text, value);
      }
   }

   private void a(String text, Object... values) {
      if ((Boolean)this.debugMode.get()) {
         LOGGER.info(text, values);
      }
   }
}

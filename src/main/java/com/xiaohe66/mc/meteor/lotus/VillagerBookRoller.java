package com.xiaohe66.mc.meteor.lotus;

import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.EnchantmentListSetting.Builder;
import meteordevelopment.meteorclient.utils.misc.Names;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.meteorclient.utils.world.BlockUtils;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LecternBlock;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.SelectMerchantTradeC2SPacket;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.screen.MerchantScreenHandler;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Direction.Type;
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;
import net.minecraft.village.VillagerProfession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VillagerBookRoller extends WalkModule {
   private static final Logger LOGGER = LoggerFactory.getLogger(VillagerBookRoller.class);
   private final SettingGroup defaultSettingGroup2 = this.settings.getDefaultGroup();
   private final Setting<Set<RegistryKey<Enchantment>>> targetEnchantments = this.defaultSettingGroup2
      .add(
         ((Builder)((Builder)new Builder().name("目标附魔")).description("想要刷取的附魔书类型（等级自动使用最高等级），默认排除消失诅咒、绑定诅咒、冰霜行者"))
            .defaultValue(
               new RegistryKey[]{
                  Enchantments.PROTECTION,
                  Enchantments.FEATHER_FALLING,
                  Enchantments.BLAST_PROTECTION,
                  Enchantments.RESPIRATION,
                  Enchantments.AQUA_AFFINITY,
                  Enchantments.DEPTH_STRIDER,
                  Enchantments.THORNS,
                  Enchantments.SHARPNESS,
                  Enchantments.KNOCKBACK,
                  Enchantments.FIRE_ASPECT,
                  Enchantments.LOOTING,
                  Enchantments.SWEEPING_EDGE,
                  Enchantments.EFFICIENCY,
                  Enchantments.SILK_TOUCH,
                  Enchantments.FORTUNE,
                  Enchantments.MENDING,
                  Enchantments.UNBREAKING
               }
            )
            .build()
      );
   private final Setting<Integer> maxPrice = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("价格上限"))
                  .description("可接受的最高价格（绿宝石数量）"))
               .range(1, 64)
               .sliderRange(1, 64)
               .defaultValue(26))
            .build()
      );
   private final Setting<Integer> searchRange = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("搜索范围"))
                  .description("搜索村民和岩浆块的范围"))
               .range(8, 64)
               .sliderRange(8, 64)
               .defaultValue(32))
            .build()
      );
   private final Setting<Integer> professionTimeout = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("职业获取超时"))
                  .description("等待村民获得职业的毫秒数"))
               .range(1000, 10000)
               .sliderRange(1000, 10000)
               .defaultValue(5000))
            .build()
      );
   private final Setting<Boolean> removeFoundEnchantment = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("找到后移除"))
                  .description("找到目标附魔书后从列表中移除，继续刷其他附魔"))
               .defaultValue(false))
            .build()
      );
   private final Setting<Boolean> playAlertSound = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("播放提示音"))
                  .description("找到目标附魔书时播放提示音"))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> debugMode = this.defaultSettingGroup2
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("调试模式"))
                  .description("输出调试信息到日志"))
               .defaultValue(false))
            .build()
      );
   public static final Set<Item> items = Set.of(Items.NETHERITE_AXE, Items.DIAMOND_AXE, Items.IRON_AXE, Items.GOLDEN_AXE, Items.STONE_AXE, Items.WOODEN_AXE);
   private VillagerEntityWarp villagerEntityWarp;
   private long z;
   private long A;
   private int B;

   public VillagerBookRoller() {
      super("A刷附魔书", "自动寻找失业村民，放置讲台刷取指定附魔书. (村民旁边是岩浆块且上方未放置工作方块)");
      this.a(Steps.FINDING_TARGET, this::w);
      this.a(Steps.GOTO_TARGET, this::x);
      this.a(Steps.PLACE_LECTERN, this::C);
      this.a(Steps.WAIT_PROFESSION, this::D);
      this.a(Steps.OPEN_TRADE, this::E);
      this.a(Steps.CHECK_TRADES, this::F);
      this.a(Steps.EXECUTE_TRADE, this::G);
      this.a(Steps.BREAK_LECTERN, this::H);
      this.a(Steps.WAIT_PROFESSION_CLEAR, this::I);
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
      if (((Set)this.targetEnchantments.get()).isEmpty()) {
         this.warning("未设置目标附魔", new Object[0]);
         this.toggle();
      } else {
         this.currentStep = Steps.FINDING_TARGET;
         this.info("开始刷附魔书", new Object[0]);
      }
   }

   private void w() {
      if (((Set)this.targetEnchantments.get()).isEmpty()) {
         this.info("§a所有目标附魔书已找到！", new Object[0]);
         this.toggle();
      } else {
         this.villagerEntityWarp = this.J();
         if (this.villagerEntityWarp == null) {
            this.warning("附近没有符合条件的失业村民", new Object[0]);
            this.toggle();
         } else {
            this.b("找到目标村民: " + this.villagerEntityWarp.a() + " 朝向: " + this.villagerEntityWarp.j());
            this.c(Steps.GOTO_TARGET);
         }
      }
   }

   private void x() {
      if (this.villagerEntityWarp == null) {
         this.currentStep = Steps.FINDING_TARGET;
      } else {
         double decimalValue = this.mc.player.getEntityPos().distanceTo(this.villagerEntityWarp.d().toCenterPos());
         if (decimalValue <= 1.5) {
            this.c(Steps.PLACE_LECTERN);
         } else {
            this.a(this.villagerEntityWarp.d(), 0, Steps.PLACE_LECTERN, "前往目标村民");
         }
      }
   }

   private void C() {
      if (this.villagerEntityWarp != null && this.villagerEntityWarp.k() != null) {
         BlockState blockState = this.mc.world.getBlockState(this.villagerEntityWarp.k());
         if (!blockState.isAir()) {
            if (blockState.getBlock() instanceof LecternBlock) {
               this.currentStep = Steps.WAIT_PROFESSION;
            } else {
               this.a("<讲台位置>被占用");
            }
         } else {
            HeInvUtils.c(Items.LECTERN);
            boolean condition = HeBlockUtils.d(this.villagerEntityWarp.k());
            if (condition) {
               this.b("放置讲台成功");
               this.z = System.currentTimeMillis();
               this.currentStep = Steps.WAIT_PROFESSION;
            } else {
               this.warning("放置讲台失败，重试中...", new Object[0]);
            }

            this.l();
         }
      } else {
         this.currentStep = Steps.FINDING_TARGET;
      }
   }

   private void D() {
      if (this.villagerEntityWarp == null) {
         this.currentStep = Steps.FINDING_TARGET;
      } else {
         VillagerEntity villagerEntity = this.villagerEntityWarp.b();
         if (villagerEntity == null) {
            this.currentStep = Steps.FINDING_TARGET;
         } else if (System.currentTimeMillis() - this.z > ((Integer)this.professionTimeout.get()).intValue()) {
            this.warning("等待村民获得职业超时，挖掉讲台重试", new Object[0]);
            this.c(Steps.BREAK_LECTERN);
         } else {
            Optional optionalValue = villagerEntity.getVillagerData().profession().getKey();
            if (optionalValue.isPresent() && optionalValue.get() == VillagerProfession.LIBRARIAN) {
               this.b("村民已成为图书管理员");
               this.c(Steps.OPEN_TRADE);
            } else {
               this.l();
            }
         }
      }
   }

   private void E() {
      if (this.villagerEntityWarp == null) {
         this.currentStep = Steps.FINDING_TARGET;
      } else {
         VillagerEntity villagerEntity = this.villagerEntityWarp.b();
         if (villagerEntity == null) {
            this.currentStep = Steps.FINDING_TARGET;
         } else if (!villagerEntity.isAlive()) {
            this.warning("村民已死亡", new Object[0]);
            this.b(Steps.FINDING_TARGET);
         } else {
            Vec3d position = this.mc.player.getEyePos();
            Vec3d position2 = villagerEntity.getEyePos();
            EntityHitResult entityHitResult = ProjectileUtil.raycast(this.mc.player, position, position2, villagerEntity.getBoundingBox(), Entity::canHit, position.squaredDistanceTo(position2));
            if (entityHitResult == null) {
               HeRotationUtils.a(villagerEntity.getEyePos(), () -> {
                  this.mc.interactionManager.interactEntity(this.mc.player, villagerEntity, Hand.MAIN_HAND);
                  this.currentStep = Steps.CHECK_TRADES;
               });
            } else {
               HeRotationUtils.a(entityHitResult.getPos(), () -> {
                  ActionResult actionResult = this.mc.interactionManager.interactEntityAtLocation(this.mc.player, villagerEntity, entityHitResult, Hand.MAIN_HAND);
                  if (!actionResult.isAccepted()) {
                     this.mc.interactionManager.interactEntity(this.mc.player, villagerEntity, Hand.MAIN_HAND);
                  }

                  this.currentStep = Steps.CHECK_TRADES;
               });
            }
         }
      }
   }

   private void F() {
      if (!(this.mc.player.currentScreenHandler instanceof MerchantScreenHandler merchantScreenHandler)) {
         this.c(Steps.OPEN_TRADE);
      } else {
         TradeOfferList tradeOfferList = merchantScreenHandler.getRecipes();
         Set elements = (Set)this.targetEnchantments.get();

         for (int index = 0; index < tradeOfferList.size(); index++) {
            TradeOffer tradeOffer = (TradeOffer)tradeOfferList.get(index);
            ItemStack stack = tradeOffer.getSellItem();
            if (stack.isOf(Items.ENCHANTED_BOOK) && tradeOffer.getUses() < tradeOffer.getMaxUses()) {
               ItemEnchantmentsComponent itemEnchantmentsComponent = (ItemEnchantmentsComponent)stack.get(DataComponentTypes.STORED_ENCHANTMENTS);
               if (itemEnchantmentsComponent != null) {
                  for (Entry entry : itemEnchantmentsComponent.getEnchantmentEntries()) {
                     RegistryEntry registryEntry = (RegistryEntry)entry.getKey();
                     int number = entry.getIntValue();
                     Optional key = registryEntry.getKey();
                     if (!key.isEmpty()) {
                        RegistryKey registryKey = (RegistryKey)key.get();
                        if (elements.contains(registryKey)) {
                           int number2 = ((Enchantment)registryEntry.value()).getMaxLevel();
                           if (number < number2) {
                              this.b("找到附魔但等级不足: " + registryKey.getValue() + " " + number + "/" + number2);
                           } else {
                              int number3 = tradeOffer.getOriginalFirstBuyItem().getCount();
                              if (number3 <= (Integer)this.maxPrice.get()) {
                                 String text = Names.get(registryKey);
                                 this.info("§a找到目标附魔书: §f" + text + " §a价格: §f" + number3, new Object[0]);
                                 if ((Boolean)this.playAlertSound.get()) {
                                    this.mc.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, 1.0F, 1.0F));
                                 }

                                 if ((Boolean)this.removeFoundEnchantment.get()) {
                                    elements.remove(registryKey);
                                    this.b("已从目标列表中移除: " + text);
                                 }

                                 this.B = index;
                                 this.c(Steps.EXECUTE_TRADE);
                                 return;
                              }

                              this.b("找到附魔但价格过高: " + number3 + " > " + this.maxPrice.get());
                           }
                        }
                     }
                  }
               }
            }
         }

         this.b("未找到目标附魔书，挖掉讲台重试");
         this.b(Steps.BREAK_LECTERN);
      }
   }

   private void G() {
      if (this.mc.player.currentScreenHandler instanceof MerchantScreenHandler merchantScreenHandler) {
         TradeOfferList tradeOfferList = merchantScreenHandler.getRecipes();
         if (this.B >= tradeOfferList.size()) {
            this.b(Steps.BREAK_LECTERN);
         } else {
            TradeOffer tradeOffer = (TradeOffer)tradeOfferList.get(this.B);
            FindItemResult findResult = InvUtils.find(new Item[]{Items.EMERALD});
            int number = tradeOffer.getOriginalFirstBuyItem().getCount();
            int count = findResult.found() ? findResult.count() : 0;
            ItemStack stack = merchantScreenHandler.getSlot(0).getStack();
            if (stack.isOf(Items.EMERALD)) {
               count += stack.getCount();
            }

            if (count < number) {
               this.warning("绿宝石不足，需要 " + number + " 个", new Object[0]);
               this.toggle();
            } else {
               if (tradeOffer.getSecondBuyItem().isPresent()) {
                  ItemStack stack2 = ((TradedItem)tradeOffer.getSecondBuyItem().get()).itemStack();
                  if (stack2.isOf(Items.BOOK)) {
                     FindItemResult findResult2 = InvUtils.find(new Item[]{Items.BOOK});
                     if (!findResult2.found()) {
                        this.warning("需要书作为交易材料，但背包中没有", new Object[0]);
                        this.toggle();
                        return;
                     }
                  }
               }

               merchantScreenHandler.setRecipeIndex(this.B);
               merchantScreenHandler.switchTo(this.B);
               this.mc.getNetworkHandler().sendPacket(new SelectMerchantTradeC2SPacket(this.B));
               FindItemResult findResult3 = InvUtils.findEmpty();
               if (!findResult3.found()) {
                  this.warning("背包没有格子了", new Object[0]);
                  this.toggle();
               } else {
                  InvUtils.move().fromId(2).to(findResult3.slot());
                  this.info("§a已锁定交易！", new Object[0]);
                  this.b(Steps.FINDING_TARGET);
               }
            }
         }
      } else {
         this.c(Steps.OPEN_TRADE);
      }
   }

   private void H() {
      if (this.villagerEntityWarp != null && this.villagerEntityWarp.k() != null) {
         BlockPos blockPos = this.villagerEntityWarp.k();
         BlockState blockState = this.mc.world.getBlockState(blockPos);
         if (!blockState.isOf(Blocks.LECTERN)) {
            this.A = System.currentTimeMillis();
            this.c(Steps.WAIT_PROFESSION_CLEAR);
         } else {
            boolean condition = this.a(value -> items.contains(value.getItem()), "未找到<斧头>");
            if (condition) {
               HeRotationUtils.a(blockPos, (Runnable)(() -> BlockUtils.breakBlock(blockPos, true)));
            }
         }
      } else {
         this.b(Steps.FINDING_TARGET);
      }
   }

   private void I() {
      if (this.villagerEntityWarp == null) {
         this.b(Steps.FINDING_TARGET);
      } else {
         VillagerEntity villagerEntity = this.villagerEntityWarp.b();
         if (villagerEntity == null) {
            this.b(Steps.FINDING_TARGET);
         } else if (System.currentTimeMillis() - this.A > ((Integer)this.professionTimeout.get()).intValue()) {
            this.b("等待失业超时，继续下一步");
            this.b(Steps.FINDING_TARGET);
         } else {
            Optional optionalValue = villagerEntity.getVillagerData().profession().getKey();
            if (optionalValue.isPresent() && optionalValue.get() == VillagerProfession.NONE) {
               this.b("村民已失业，继续刷取");
               this.c(Steps.PLACE_LECTERN);
            } else {
               this.l();
            }
         }
      }
   }

   private VillagerEntityWarp J() {
      VillagerEntityWarp villagerEntityWarp2 = null;
      double decimalValue = Double.MAX_VALUE;

      for (VillagerEntity villagerEntity : this.mc
         .world
         .getEntitiesByClass(VillagerEntity.class, this.mc.player.getBoundingBox().expand(((Integer)this.searchRange.get()).intValue()), value -> true)) {
         Optional optionalValue = villagerEntity.getVillagerData().profession().getKey();
         if (!optionalValue.isEmpty() && optionalValue.get() == VillagerProfession.NONE) {
            BlockPos blockPos = villagerEntity.getBlockPos();
            Direction direction = null;
            BlockPos blockPos2 = null;

            for (Direction direction2 : Type.HORIZONTAL) {
               BlockPos blockPos3 = blockPos.offset(direction2);
               BlockPos blockPos4 = blockPos3.down();
               BlockState blockState = this.mc.world.getBlockState(blockPos4);
               if (blockState.isOf(Blocks.MAGMA_BLOCK)) {
                  BlockState blockState2 = this.mc.world.getBlockState(blockPos3);
                  if (blockState2.isAir()) {
                     BlockPos blockPos5 = blockPos3.offset(direction2);
                     BlockState blockState3 = this.mc.world.getBlockState(blockPos5.up());
                     if (blockState3.isAir()) {
                        direction = direction2;
                        blockPos2 = blockPos3;
                        break;
                     }
                  }
               }
            }

            if (direction != null) {
               double decimalValue2 = this.mc.player.getEntityPos().distanceTo(blockPos.toCenterPos());
               if (decimalValue2 < decimalValue) {
                  decimalValue = decimalValue2;
                  BlockPos blockPos6 = blockPos2.offset(direction);
                  villagerEntityWarp2 = new VillagerEntityWarp(VillagerType.f, villagerEntity.getUuid(), blockPos6, direction, blockPos2);
               }
            }
         }
      }

      return villagerEntityWarp2;
   }

   private boolean K() {
      FindItemResult findResult = InvUtils.find(new Item[]{Items.LECTERN});
      if (!findResult.found()) {
         this.error("缺少<讲台>", new Object[0]);
         this.toggle();
         return false;
      } else if (!findResult.isMainHand()) {
         HeInvUtils.a(findResult.slot(), this.g());
         return false;
      } else {
         return true;
      }
   }

   private boolean L() {
      List<Item> items2 = List.of(Items.NETHERITE_AXE, Items.DIAMOND_AXE, Items.IRON_AXE, Items.GOLDEN_AXE, Items.STONE_AXE, Items.WOODEN_AXE);

      for (Item item : items2) {
         FindItemResult findResult = InvUtils.findInHotbar(new Item[]{item});
         if (findResult.found()) {
            InvUtils.swap(findResult.slot(), false);
            return false;
         }
      }

      for (Item item2 : items2) {
         FindItemResult findResult2 = InvUtils.find(new Item[]{item2});
         if (findResult2.found()) {
            InvUtils.move().from(findResult2.slot()).to(HeInvUtils.f());
            return false;
         }
      }

      return true;
   }

   private void b(String text) {
      if ((Boolean)this.debugMode.get()) {
         LOGGER.info(text);
      }
   }

   @Override
   public void onDeactivate() {
      super.onDeactivate();
      this.villagerEntityWarp = null;
   }

   public String getInfoString() {
      return this.villagerEntityWarp != null ? "刷取中" : "搜索中";
   }
}

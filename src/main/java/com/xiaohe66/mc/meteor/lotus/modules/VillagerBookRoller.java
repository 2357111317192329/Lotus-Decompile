package com.xiaohe66.mc.meteor.lotus.modules;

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
import net.minecraft.village.TradeOffer;
import net.minecraft.village.TradeOfferList;
import net.minecraft.village.TradedItem;
import net.minecraft.village.VillagerProfession;
import com.xiaohe66.mc.meteor.lotus.modules.step.Steps;
import com.xiaohe66.mc.meteor.lotus.modules.villager.VillagerEntityWarp;
import com.xiaohe66.mc.meteor.lotus.modules.villager.VillagerType;
import com.xiaohe66.mc.meteor.lotus.util.HeBlockUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeInvUtils;
import com.xiaohe66.mc.meteor.lotus.util.HeRotationUtils;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class VillagerBookRoller extends WalkModule {
   private static final Logger log = LoggerFactory.getLogger(VillagerBookRoller.class);
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Set<RegistryKey<Enchantment>>> targetEnchants = this.sgGeneral
      .add(
         new Builder()
            .name("目标附魔")
            .description("想要刷取的附魔书类型（等级自动使用最高等级），默认排除消失诅咒、绑定诅咒、冰霜行者")
            .defaultValue(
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
            )
            .build()
      );
   private final Setting<Integer> maxCost = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.IntSetting.Builder()
            .name("价格上限")
            .description("可接受的最高价格（绿宝石数量）")
            .range(1, 64)
            .sliderRange(1, 64)
            .defaultValue(26)
            .build()
      );
   private final Setting<Integer> searchRange = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.IntSetting.Builder()
            .name("搜索范围")
            .description("搜索村民和岩浆块的范围")
            .range(8, 64)
            .sliderRange(8, 64)
            .defaultValue(32)
            .build()
      );
   private final Setting<Integer> professionTimeout = this.sgGeneral
      .add(
         new meteordevelopment.meteorclient.settings.IntSetting.Builder()
            .name("职业获取超时")
            .description("等待村民获得职业的毫秒数")
            .range(1000, 10000)
            .sliderRange(1000, 10000)
            .defaultValue(5000)
            .build()
      );
   private final Setting<Boolean> removeWhenFound = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.BoolSetting.Builder().name("找到后移除").description("找到目标附魔书后从列表中移除，继续刷其他附魔").defaultValue(false).build());
   private final Setting<Boolean> playSound = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.BoolSetting.Builder().name("播放提示音").description("找到目标附魔书时播放提示音").defaultValue(true).build());
   private final Setting<Boolean> debug = this.sgGeneral
      .add(new meteordevelopment.meteorclient.settings.BoolSetting.Builder().name("调试模式").description("输出调试信息到日志").defaultValue(false).build());
   public static final Set<Item> axeTypes = Set.of(
      Items.NETHERITE_AXE, Items.DIAMOND_AXE, Items.IRON_AXE, Items.GOLDEN_AXE, Items.STONE_AXE, Items.WOODEN_AXE
   );
   private VillagerEntityWarp currentTarget;
   private long professionWaitStartTime;
   private long clearProfessionWaitStartTime;
   private int tradeIndex;

   public VillagerBookRoller() {
      super("A刷附魔书", "自动寻找失业村民，放置讲台刷取指定附魔书. (村民旁边是岩浆块且上方未放置工作方块)");
      this.addStep(Steps.FINDING_TARGET, this::findingTarget);
      this.addStep(Steps.GOTO_TARGET, this::gotoTarget);
      this.addStep(Steps.PLACE_LECTERN, this::placeLectern);
      this.addStep(Steps.WAIT_PROFESSION, this::waitProfession);
      this.addStep(Steps.OPEN_TRADE, this::openTrade);
      this.addStep(Steps.CHECK_TRADES, this::checkTrades);
      this.addStep(Steps.EXECUTE_TRADE, this::executeTrade);
      this.addStep(Steps.BREAK_LECTERN, this::breakLectern);
      this.addStep(Steps.WAIT_PROFESSION_CLEAR, this::waitProfessionClear);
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
      if (this.targetEnchants.get().isEmpty()) {
         this.warning("未设置目标附魔");
         this.toggle();
      } else {
         this.step = Steps.FINDING_TARGET;
         this.info("开始刷附魔书");
      }
   }

   private void findingTarget() {
      if (this.targetEnchants.get().isEmpty()) {
         this.info("§a所有目标附魔书已找到！");
         this.toggle();
      } else {
         this.currentTarget = this.findNearestValidVillager();
         if (this.currentTarget == null) {
            this.warning("附近没有符合条件的失业村民");
            this.toggle();
         } else {
            this.printLog("找到目标村民: " + this.currentTarget.getUuid() + " 朝向: " + this.currentTarget.getFacing());
            this.delayNext(Steps.GOTO_TARGET);
         }
      }
   }

   private void gotoTarget() {
      if (this.currentTarget == null) {
         this.step = Steps.FINDING_TARGET;
      } else {
         double var1 = this.mc.player.getEntityPos().distanceTo(this.currentTarget.getOperatePos().toCenterPos());
         if (var1 <= 1.5) {
            this.delayNext(Steps.PLACE_LECTERN);
         } else {
            this.gotoTargetIfNeed(this.currentTarget.getOperatePos(), 0, Steps.PLACE_LECTERN, "前往目标村民");
         }
      }
   }

   private void placeLectern() {
      if (this.currentTarget != null && this.currentTarget.getWorkPos() != null) {
         BlockState var1 = this.mc.world.getBlockState(this.currentTarget.getWorkPos());
         if (!var1.isAir()) {
            if (var1.getBlock() instanceof LecternBlock) {
               this.step = Steps.WAIT_PROFESSION;
            } else {
               this.breakStep("<讲台位置>被占用");
            }
         } else {
            HeInvUtils.swapTo(Items.LECTERN);
            boolean var2 = HeBlockUtils.isContainer(this.currentTarget.getWorkPos());
            if (var2) {
               this.printLog("放置讲台成功");
               this.professionWaitStartTime = System.currentTimeMillis();
               this.step = Steps.WAIT_PROFESSION;
            } else {
               this.warning("放置讲台失败，重试中...");
            }

            this.setDelay();
         }
      } else {
         this.step = Steps.FINDING_TARGET;
      }
   }

   private void waitProfession() {
      if (this.currentTarget == null) {
         this.step = Steps.FINDING_TARGET;
      } else {
         VillagerEntity var1 = this.currentTarget.getVillager();
         if (var1 == null) {
            this.step = Steps.FINDING_TARGET;
         } else if (System.currentTimeMillis() - this.professionWaitStartTime > this.professionTimeout.get().intValue()) {
            this.warning("等待村民获得职业超时，挖掉讲台重试");
            this.delayNext(Steps.BREAK_LECTERN);
         } else {
            Optional var2 = var1.getVillagerData().profession().getKey();
            if (var2.isPresent() && var2.get() == VillagerProfession.LIBRARIAN) {
               this.printLog("村民已成为图书管理员");
               this.delayNext(Steps.OPEN_TRADE);
            } else {
               this.setDelay();
            }
         }
      }
   }

   private void openTrade() {
      if (this.currentTarget == null) {
         this.step = Steps.FINDING_TARGET;
      } else {
         VillagerEntity var1 = this.currentTarget.getVillager();
         if (var1 == null) {
            this.step = Steps.FINDING_TARGET;
         } else if (!var1.isAlive()) {
            this.warning("村民已死亡");
            this.delayCloseNext(Steps.FINDING_TARGET);
         } else {
            Vec3d var2 = this.mc.player.getEyePos();
            Vec3d var3 = var1.getEyePos();
            EntityHitResult var4 = ProjectileUtil.raycast(this.mc.player, var2, var3, var1.getBoundingBox(), Entity::canHit, var2.squaredDistanceTo(var3));
            if (var4 == null) {
               HeRotationUtils.rotate(var1.getEyePos(), () -> {
                  this.mc.interactionManager.interactEntity(this.mc.player, var1, Hand.MAIN_HAND);
                  this.step = Steps.CHECK_TRADES;
               });
            } else {
               HeRotationUtils.rotate(var4.getPos(), () -> {
                  ActionResult var3x = this.mc.interactionManager.interactEntityAtLocation(this.mc.player, var1, var4, Hand.MAIN_HAND);
                  if (!var3x.isAccepted()) {
                     this.mc.interactionManager.interactEntity(this.mc.player, var1, Hand.MAIN_HAND);
                  }

                  this.step = Steps.CHECK_TRADES;
               });
            }
         }
      }
   }

   private void checkTrades() {
      if (!(this.mc.player.currentScreenHandler instanceof MerchantScreenHandler var1)) {
         this.delayNext(Steps.OPEN_TRADE);
      } else {
         TradeOfferList var17 = var1.getRecipes();
         Set var3 = this.targetEnchants.get();

         for (int var4 = 0; var4 < var17.size(); var4++) {
            TradeOffer var5 = (TradeOffer)var17.get(var4);
            ItemStack var6 = var5.getSellItem();
            if (var6.isOf(Items.ENCHANTED_BOOK) && var5.getUses() < var5.getMaxUses()) {
               ItemEnchantmentsComponent var7 = (ItemEnchantmentsComponent)var6.get(DataComponentTypes.STORED_ENCHANTMENTS);
               if (var7 != null) {
                  for (Entry var9 : var7.getEnchantmentEntries()) {
                     RegistryEntry var10 = (RegistryEntry)var9.getKey();
                     int var11 = var9.getIntValue();
                     Optional var12 = var10.getKey();
                     if (!var12.isEmpty()) {
                        RegistryKey var13 = (RegistryKey)var12.get();
                        if (var3.contains(var13)) {
                           int var14 = ((Enchantment)var10.value()).getMaxLevel();
                           if (var11 < var14) {
                              this.printLog("找到附魔但等级不足: " + var13.getValue() + " " + var11 + "/" + var14);
                           } else {
                              int var15 = var5.getOriginalFirstBuyItem().getCount();
                              if (var15 <= this.maxCost.get()) {
                                 String var16 = Names.get(var13);
                                 this.info("§a找到目标附魔书: §f" + var16 + " §a价格: §f" + var15);
                                 if (this.playSound.get()) {
                                    this.mc.getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, 1.0F, 1.0F));
                                 }

                                 if (this.removeWhenFound.get()) {
                                    var3.remove(var13);
                                    this.printLog("已从目标列表中移除: " + var16);
                                 }

                                 this.tradeIndex = var4;
                                 this.delayNext(Steps.EXECUTE_TRADE);
                                 return;
                              }

                              this.printLog("找到附魔但价格过高: " + var15 + " > " + this.maxCost.get());
                           }
                        }
                     }
                  }
               }
            }
         }

         this.printLog("未找到目标附魔书，挖掉讲台重试");
         this.delayCloseNext(Steps.BREAK_LECTERN);
      }
   }

   private void executeTrade() {
      if (this.mc.player.currentScreenHandler instanceof MerchantScreenHandler var1) {
         TradeOfferList var10 = var1.getRecipes();
         if (this.tradeIndex >= var10.size()) {
            this.delayCloseNext(Steps.BREAK_LECTERN);
         } else {
            TradeOffer var3 = (TradeOffer)var10.get(this.tradeIndex);
            FindItemResult var4 = InvUtils.find(Items.EMERALD);
            int var5 = var3.getOriginalFirstBuyItem().getCount();
            int var6 = var4.found() ? var4.count() : 0;
            ItemStack var7 = var1.getSlot(0).getStack();
            if (var7.isOf(Items.EMERALD)) {
               var6 += var7.getCount();
            }

            if (var6 < var5) {
               this.warning("绿宝石不足，需要 " + var5 + " 个");
               this.toggle();
            } else {
               if (var3.getSecondBuyItem().isPresent()) {
                  ItemStack var8 = ((TradedItem)var3.getSecondBuyItem().get()).itemStack();
                  if (var8.isOf(Items.BOOK)) {
                     FindItemResult var9 = InvUtils.find(Items.BOOK);
                     if (!var9.found()) {
                        this.warning("需要书作为交易材料，但背包中没有");
                        this.toggle();
                        return;
                     }
                  }
               }

               var1.setRecipeIndex(this.tradeIndex);
               var1.switchTo(this.tradeIndex);
               this.mc.getNetworkHandler().sendPacket(new SelectMerchantTradeC2SPacket(this.tradeIndex));
               FindItemResult var11 = InvUtils.findEmpty();
               if (!var11.found()) {
                  this.warning("背包没有格子了");
                  this.toggle();
               } else {
                  InvUtils.move().fromId(2).to(var11.slot());
                  this.info("§a已锁定交易！");
                  this.delayCloseNext(Steps.FINDING_TARGET);
               }
            }
         }
      } else {
         this.delayNext(Steps.OPEN_TRADE);
      }
   }

   private void breakLectern() {
      if (this.currentTarget != null && this.currentTarget.getWorkPos() != null) {
         BlockPos var1 = this.currentTarget.getWorkPos();
         BlockState var2 = this.mc.world.getBlockState(var1);
         if (!var2.isOf(Blocks.LECTERN)) {
            this.clearProfessionWaitStartTime = System.currentTimeMillis();
            this.delayNext(Steps.WAIT_PROFESSION_CLEAR);
         } else {
            boolean var3 = this.ensureItemInMainHand(var0 -> axeTypes.contains(var0.getItem()), "未找到<斧头>");
            if (var3) {
               HeRotationUtils.rotate(var1, () -> BlockUtils.breakBlock(var1, true));
            }
         }
      } else {
         this.delayCloseNext(Steps.FINDING_TARGET);
      }
   }

   private void waitProfessionClear() {
      if (this.currentTarget == null) {
         this.delayCloseNext(Steps.FINDING_TARGET);
      } else {
         VillagerEntity var1 = this.currentTarget.getVillager();
         if (var1 == null) {
            this.delayCloseNext(Steps.FINDING_TARGET);
         } else if (System.currentTimeMillis() - this.clearProfessionWaitStartTime > this.professionTimeout.get().intValue()) {
            this.printLog("等待失业超时，继续下一步");
            this.delayCloseNext(Steps.FINDING_TARGET);
         } else {
            Optional var2 = var1.getVillagerData().profession().getKey();
            if (var2.isPresent() && var2.get() == VillagerProfession.NONE) {
               this.printLog("村民已失业，继续刷取");
               this.delayNext(Steps.PLACE_LECTERN);
            } else {
               this.setDelay();
            }
         }
      }
   }

   private VillagerEntityWarp findNearestValidVillager() {
      VillagerEntityWarp var1 = null;
      double var2 = 1.7976931348623157E308;

      for (VillagerEntity var6 : this.mc
         .world
         .getEntitiesByClass(VillagerEntity.class, this.mc.player.getBoundingBox().expand(this.searchRange.get().intValue()), var0 -> true)) {
         Optional var7 = var6.getVillagerData().profession().getKey();
         if (!var7.isEmpty() && var7.get() == VillagerProfession.NONE) {
            BlockPos var8 = var6.getBlockPos();
            Direction var9 = null;
            BlockPos var10 = null;

            for (Direction var12 : Direction.Type.HORIZONTAL) {
               BlockPos var13 = var8.offset(var12);
               BlockPos var14 = var13.down();
               BlockState var15 = this.mc.world.getBlockState(var14);
               if (var15.isOf(Blocks.MAGMA_BLOCK)) {
                  BlockState var16 = this.mc.world.getBlockState(var13);
                  if (var16.isAir()) {
                     BlockPos var17 = var13.offset(var12);
                     BlockState var18 = this.mc.world.getBlockState(var17.up());
                     if (var18.isAir()) {
                        var9 = var12;
                        var10 = var13;
                        break;
                     }
                  }
               }
            }

            if (var9 != null) {
               double var19 = this.mc.player.getEntityPos().distanceTo(var8.toCenterPos());
               if (var19 < var2) {
                  var2 = var19;
                  BlockPos var20 = var10.offset(var9);
                  var1 = new VillagerEntityWarp(VillagerType.图书管理员, var6.getUuid(), var20, var9, var10);
               }
            }
         }
      }

      return var1;
   }

   private boolean checkLecternReady() {
      FindItemResult var1 = InvUtils.find(Items.LECTERN);
      if (!var1.found()) {
         this.error("缺少<讲台>");
         this.toggle();
         return false;
      } else if (!var1.isMainHand()) {
         HeInvUtils.swap(var1.slot(), this.getMainSlot());
         return false;
      } else {
         return true;
      }
   }

   private boolean checkAxeReady() {
      List<Item> var1 = List.of(
         Items.NETHERITE_AXE, Items.DIAMOND_AXE, Items.IRON_AXE, Items.GOLDEN_AXE, Items.STONE_AXE, Items.WOODEN_AXE
      );

      for (Item var3 : var1) {
         FindItemResult var4 = InvUtils.findInHotbar(var3);
         if (var4.found()) {
            InvUtils.swap(var4.slot(), false);
            return false;
         }
      }

      for (Item var6 : var1) {
         FindItemResult var7 = InvUtils.find(var6);
         if (var7.found()) {
            InvUtils.move().from(var7.slot()).to(HeInvUtils.getMainSlot());
            return false;
         }
      }

      return true;
   }

   private void printLog(String message) {
      if (this.debug.get()) {
         log.info(message);
      }
   }

   @Override
   public void onDeactivate() {
      super.onDeactivate();
      this.currentTarget = null;
   }

   @Override
   public String getInfoString() {
      return this.currentTarget != null ? "刷取中" : "搜索中";
   }
}
